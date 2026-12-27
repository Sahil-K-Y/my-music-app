package com.ankush.spotify.core.spotify

import com.ankush.spotify.core.model.SpotifyPlaylist
import com.ankush.spotify.core.model.SpotifyTrack
import com.ankush.spotify.core.network.HttpStack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URI

data class SpotifyEmbedResult(
    val title: String,
    val imageUrl: String?,
    val tracks: List<SpotifyTrack>,
)

/**
 * Fetches the signed-in user's Spotify playlists and Liked Songs via Spotify's
 * Web Player GraphQL endpoint, plus zero-auth public embed parsing for pasted links.
 */
class SpotifyClient(
    private val authStore: SpotifyAuthStore,
    private val tokenProvider: SpotifyWebTokenProvider,
) {
    suspend fun fetchLibraryPlaylists(): List<SpotifyPlaylist> = withContext(Dispatchers.IO) {
        val headers = authenticatedHeaders()
        val list = mutableListOf<SpotifyPlaylist>()
        var offset = 0
        while (true) {
            val vars = buildJsonObject {
                putJsonArray("filters") { add("Playlists") }
                put("order", null as String?)
                put("textFilter", "")
                putJsonArray("features") {
                    add("LIKED_SONGS")
                    add("YOUR_EPISODES_V2")
                    add("PRERELEASES")
                    add("EVENTS")
                }
                put("limit", 50)
                put("offset", offset)
                put("flatten", true)
                putJsonArray("expandedFolders") {}
                put("folderUri", null as String?)
                put("includeFoldersWhenFlattening", false)
            }
            val root = queryGql("libraryV3", HASH_LIBRARY, vars, headers)
            val lib = root.obj("data")?.obj("me")?.obj("libraryV3")
                ?: error("Spotify library returned empty data")
            val raw = lib.arr("items").orEmpty()
            raw.forEach { el ->
                val wrapper = el.jsonObject.obj("item") ?: return@forEach
                val typeName = wrapper.str("__typename").orEmpty()
                if (!typeName.contains("Playlist", ignoreCase = true)) return@forEach
                val data = wrapper.obj("data") ?: return@forEach
                val uri = wrapper.str("_uri") ?: return@forEach
                val name = data.str("name").orEmpty()
                if (name.isBlank()) return@forEach
                list += SpotifyPlaylist(
                    id = uri.substringAfterLast(":"),
                    name = name,
                    owner = data.obj("ownerV2")?.obj("data")?.str("name"),
                    imageUrl = largestCover(data.obj("images")),
                )
            }
            offset += raw.size
            val total = lib.int("totalCount") ?: offset
            if (raw.isEmpty() || offset >= total) break
        }
        val likedFirst = SpotifyPlaylist(
            id = LIKED_ID,
            name = "Liked Songs",
            owner = "Spotify",
            imageUrl = LIKED_COVER,
            isLikedCollection = true,
        )
        val combined = listOf(likedFirst) + list
        authStore.setSyncMeta(list.size)
        combined
    }

    suspend fun fetchPlaylistTracks(
        playlistId: String,
        onProgress: (List<SpotifyTrack>) -> Unit = {},
    ): List<SpotifyTrack> = withContext(Dispatchers.IO) {
        val headers = authenticatedHeaders()
        val collected = mutableListOf<SpotifyTrack>()
        var offset = 0
        while (offset < 1000) {
            val (items, total, rawCount) = if (playlistId == LIKED_ID) {
                val vars = buildJsonObject {
                    put("offset", offset)
                    put("limit", 100)
                }
                parseLiked(queryGql("fetchLibraryTracks", HASH_LIKED, vars, headers))
            } else {
                val vars = buildJsonObject {
                    put("uri", "spotify:playlist:$playlistId")
                    put("offset", offset)
                    put("limit", 100)
                    put("enableWatchFeedEntrypoint", false)
                }
                parsePlaylistTracks(queryGql("fetchPlaylist", HASH_PLAYLIST, vars, headers))
            }
            collected += items
            onProgress(collected.toList())
            offset += rawCount
            if (rawCount == 0 || offset >= total) break
        }
        collected
    }

    suspend fun fetchPublicEmbedLink(urlOrUri: String): SpotifyEmbedResult = withContext(Dispatchers.IO) {
        val parsed = parseSpotifyLink(urlOrUri)
            ?: error("Not a valid Spotify track, album, or playlist link")
        val embedUrl = "https://open.spotify.com/embed/${parsed.first}/${parsed.second}"
        val req = Request.Builder()
            .url(embedUrl)
            .header("User-Agent", SpotifyWebTokenProvider.SPOTIFY_UA)
            .build()
        val html = HttpStack.okHttp.newCall(req).execute().use { res ->
            if (!res.isSuccessful) error("Could not load Spotify link (HTTP ${res.code})")
            res.body?.string().orEmpty()
        }
        val match = Regex("""<script id="__NEXT_DATA__" type="application/json">(.*?)</script>""", RegexOption.DOT_MATCHES_ALL)
            .find(html) ?: error("Spotify metadata unavailable — make sure it is public or sign in.")
        val root = HttpStack.json.parseToJsonElement(match.groupValues[1]).jsonObject
        val pageProps = root.obj("props")?.obj("pageProps")
        val entity = pageProps?.obj("state")?.obj("data")?.obj("entity")
            ?: pageProps?.obj("entity")
            ?: error("Spotify item missing or private")

        val title = entity.str("name") ?: entity.str("title") ?: "Spotify Import"
        val cover = entity.obj("visualIdentity")?.arr("image")
            ?.mapNotNull { (it as? JsonObject)?.str("url") }?.lastOrNull()
            ?: entity.obj("coverArt")?.arr("sources")
                ?.mapNotNull { (it as? JsonObject)?.str("url") }?.lastOrNull()

        val tracks = if (parsed.first == "track") {
            val artist = entity.arr("artists")?.mapNotNull { (it as? JsonObject)?.str("name") }?.joinToString(", ").orEmpty()
            listOf(
                SpotifyTrack(
                    id = parsed.second,
                    title = title,
                    artist = artist,
                    durationMs = (entity.int("duration") ?: 0).toLong(),
                    imageUrl = cover,
                ),
            )
        } else {
            entity.arr("trackList").orEmpty().mapNotNull { el ->
                val obj = el as? JsonObject ?: return@mapNotNull null
                val name = obj.str("title") ?: obj.str("name") ?: return@mapNotNull null
                val subtitle = obj.str("subtitle")
                    ?: obj.arr("artists")?.mapNotNull { (it as? JsonObject)?.str("name") }?.joinToString(", ").orEmpty()
                SpotifyTrack(
                    id = obj.str("uri")?.substringAfterLast(":").orEmpty().ifBlank { name },
                    title = name.trim(),
                    artist = subtitle.trim(),
                    durationMs = (obj.int("duration") ?: 0).toLong(),
                    imageUrl = cover,
                )
            }
        }
        if (tracks.isEmpty()) error("No tracks found in Spotify link")
        SpotifyEmbedResult(title = title, imageUrl = cover, tracks = tracks)
    }

    private suspend fun authenticatedHeaders(): Map<String, String> {
        val tokens = tokenProvider.getTokens()
            ?: error("Spotify session expired — sign in to Spotify again.")
        return buildMap {
            put("Authorization", "Bearer ${tokens.bearer}")
            put("Accept", "application/json")
            put("app-platform", "WebPlayer")
            put("Origin", "https://open.spotify.com")
            put("Referer", "https://open.spotify.com/")
            put("User-Agent", SpotifyWebTokenProvider.SPOTIFY_UA)
            tokens.clientToken?.let { put("Client-Token", it) }
        }
    }

    private fun queryGql(
        operation: String,
        hash: String,
        variables: JsonObject,
        headers: Map<String, String>,
    ): JsonObject {
        val body = buildJsonObject {
            put("variables", variables)
            put("operationName", operation)
            putJsonObject("extensions") {
                putJsonObject("persistedQuery") {
                    put("version", 1)
                    put("sha256Hash", hash)
                }
            }
        }
        val req = Request.Builder()
            .url(GQL_ENDPOINT)
            .post(body.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .apply { headers.forEach { (k, v) -> header(k, v) } }
            .build()
        val payload = HttpStack.okHttp.newCall(req).execute().use { res ->
            val text = res.body?.string().orEmpty()
            if (!res.isSuccessful) {
                if (res.code == 401) {
                    tokenProvider.invalidate()
                    authStore.setError("Spotify session expired — sign in again.")
                }
                error("Spotify $operation failed (HTTP ${res.code})")
            }
            text
        }
        val root = HttpStack.json.parseToJsonElement(payload).jsonObject
        val gqlErr = root.arr("errors")?.firstOrNull()?.let { (it as? JsonObject)?.str("message") }
        if (!gqlErr.isNullOrBlank()) error(gqlErr)
        return root
    }

    private fun parsePlaylistTracks(root: JsonObject): Triple<List<SpotifyTrack>, Int, Int> {
        val content = root.obj("data")?.obj("playlistV2")?.obj("content")
            ?: error("Spotify playlist response was empty")
        val raw = content.arr("items").orEmpty()
        val items = raw.mapNotNull { el ->
            val data = (el as? JsonObject)?.obj("itemV2")?.obj("data") ?: return@mapNotNull null
            extractTrack(data, data.str("uri") ?: data.str("_uri"))
        }
        return Triple(items, content.int("totalCount") ?: raw.size, raw.size)
    }

    private fun parseLiked(root: JsonObject): Triple<List<SpotifyTrack>, Int, Int> {
        val block = root.obj("data")?.obj("me")?.obj("library")?.obj("tracks")
            ?: error("Spotify Liked Songs response was empty")
        val raw = block.arr("items").orEmpty()
        val items = raw.mapNotNull { el ->
            val wrapper = (el as? JsonObject)?.obj("track") ?: return@mapNotNull null
            val data = wrapper.obj("data") ?: return@mapNotNull null
            extractTrack(data, wrapper.str("_uri") ?: data.str("uri"))
        }
        return Triple(items, block.int("totalCount") ?: raw.size, raw.size)
    }

    private fun extractTrack(data: JsonObject, uri: String?): SpotifyTrack? {
        val title = data.str("name").orEmpty()
        if (title.isBlank() || uri.isNullOrBlank()) return null
        val artists = data.obj("artists")?.arr("items").orEmpty().mapNotNull {
            (it as? JsonObject)?.obj("profile")?.str("name")?.takeIf { n -> n.isNotBlank() }
        }.joinToString(", ")
        val album = data.obj("albumOfTrack")
        val duration = (data.obj("trackDuration") ?: data.obj("duration"))?.int("totalMilliseconds")?.toLong() ?: 0L
        val cover = album?.obj("coverArt")?.arr("sources")?.mapNotNull { (it as? JsonObject)?.str("url") }?.lastOrNull()
        return SpotifyTrack(
            id = uri.substringAfterLast(":"),
            title = title,
            artist = artists,
            album = album?.str("name"),
            durationMs = duration,
            imageUrl = cover,
        )
    }

    private fun largestCover(images: JsonObject?): String? =
        images?.arr("items")?.firstOrNull()?.let { it as? JsonObject }?.arr("sources")
            ?.mapNotNull { el ->
                val obj = el as? JsonObject ?: return@mapNotNull null
                val url = obj.str("url") ?: return@mapNotNull null
                url to (obj.int("width") ?: 0)
            }?.maxByOrNull { it.second }?.first

    private fun JsonObject.obj(key: String): JsonObject? =
        this[key]?.takeIf { it !is JsonNull }?.let { runCatching { it.jsonObject }.getOrNull() }

    private fun JsonObject.arr(key: String): JsonArray? =
        this[key]?.takeIf { it !is JsonNull }?.let { runCatching { it.jsonArray }.getOrNull() }

    private fun JsonObject.str(key: String): String? =
        this[key]?.takeIf { it !is JsonNull }?.jsonPrimitive?.contentOrNull

    private fun JsonObject.int(key: String): Int? =
        this[key]?.takeIf { it !is JsonNull }?.jsonPrimitive?.intOrNull

    companion object {
        const val LIKED_ID = "liked"
        const val LIKED_COVER = "https://misc.scdn.co/liked-songs/liked-songs-640.png"
        private const val GQL_ENDPOINT = "https://api-partner.spotify.com/pathfinder/v2/query"
        private const val HASH_LIBRARY = "973e511ca44261fda7eebac8b653155e7caee3675abb4fb110cc1b8c78b091c3"
        private const val HASH_PLAYLIST = "346811f856fb0b7e4f6c59f8ebea78dd081c6e2fb01b77c954b26259d5fc6763"
        private const val HASH_LIKED = "087278b20b743578a6262c2b0b4bcd20d879c503cc359a2285baf083ef944240"

        fun isSpotifyUrl(text: String): Boolean {
            val t = text.trim().lowercase()
            return t.contains("open.spotify.com/") || t.contains("spotify.link/") || t.startsWith("spotify:")
        }

        fun parseSpotifyLink(input: String): Pair<String, String>? {
            val s = input.trim()
            if (s.startsWith("spotify:")) {
                val parts = s.split(":")
                if (parts.size >= 3 && parts[1] in setOf("track", "playlist", "album")) {
                    val id = parts[2].substringBefore("?").substringBefore("/")
                    if (id.matches(Regex("[A-Za-z0-9]{22}"))) return parts[1] to id
                }
                return null
            }
            val uri = runCatching { URI(s) }.getOrNull() ?: return null
            val segs = uri.path.orEmpty().split("/").filter { it.isNotBlank() }
                .filterNot { it.startsWith("intl-") }
            for (kind in listOf("track", "playlist", "album")) {
                val idx = segs.indexOf(kind)
                if (idx >= 0 && idx + 1 < segs.size) {
                    val id = segs[idx + 1]
                    if (id.matches(Regex("[A-Za-z0-9]{22}"))) return kind to id
                }
            }
            return null
        }
    }
}
