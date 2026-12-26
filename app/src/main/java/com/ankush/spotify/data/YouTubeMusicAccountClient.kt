package com.ankush.spotify.data

import com.ankush.spotify.model.BrowseItem
import com.ankush.spotify.model.BrowseType
import com.ankush.spotify.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class YtAccountSyncResult(
    val displayName: String?,
    val likedSongs: List<Song>,
    val playlists: List<BrowseItem>,
)

class YouTubeMusicAccountClient(
    private val auth: YouTubeMusicAuthManager,
) {
    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    suspend fun fetchAccountName(): String? = withContext(Dispatchers.IO) {
        val res = postInnerTube("account/account_menu", JSONObject()) ?: return@withContext null
        val header = res.optJSONArray("actions")
            ?.optJSONObject(0)
            ?.optJSONObject("openPopupAction")
            ?.optJSONObject("popup")
            ?.optJSONObject("multiPageMenuRenderer")
            ?.optJSONObject("header")
            ?.optJSONObject("activeAccountHeaderRenderer")
            ?: return@withContext null
        val name = extractRunsText(header.optJSONObject("accountName"))
        val handle = extractRunsText(header.optJSONObject("channelHandle"))
        if (!name.isNullOrBlank()) {
            auth.updateProfile(name, handle.orEmpty())
        }
        name
    }

    suspend fun syncLibrary(): YtAccountSyncResult = withContext(Dispatchers.IO) {
        val displayName = runCatching { fetchAccountName() }.getOrNull()
        val likedSongs = runCatching { fetchLikedSongs() }.getOrDefault(emptyList())
        val playlists = runCatching { fetchPlaylists() }.getOrDefault(emptyList())
        YtAccountSyncResult(
            displayName = displayName,
            likedSongs = likedSongs,
            playlists = playlists,
        )
    }

    suspend fun fetchLikedSongs(): List<Song> = withContext(Dispatchers.IO) {
        val body = JSONObject().put("browseId", "FEmusic_liked_videos")
        val res = postInnerTube("browse", body) ?: return@withContext emptyList()
        val items = mutableListOf<Song>()
        collectSongs(res, items, "YouTube Music Likes")
        items.distinctBy { it.id }
    }

    suspend fun fetchPlaylists(): List<BrowseItem> = withContext(Dispatchers.IO) {
        val body = JSONObject().put("browseId", "FEmusic_liked_playlists")
        val res = postInnerTube("browse", body) ?: return@withContext emptyList()
        val items = mutableListOf<BrowseItem>()
        collectPlaylists(res, items)
        items.distinctBy { it.id }
    }

    suspend fun setLikeStatus(videoId: String, liked: Boolean): Boolean = withContext(Dispatchers.IO) {
        if (!auth.isSignedIn || videoId.isBlank()) return@withContext false
        val endpoint = if (liked) "like/like" else "like/removelike"
        val body = JSONObject().put(
            "target",
            JSONObject().put("videoId", videoId),
        )
        postInnerTube(endpoint, body) != null
    }

    private fun postInnerTube(endpoint: String, extraBody: JSONObject): JSONObject? {
        val cookie = auth.cookie ?: return null
        val authHeader = auth.buildAuthorizationHeader() ?: return null
        val contextObj = JSONObject().put(
            "client",
            JSONObject()
                .put("clientName", "WEB_REMIX")
                .put("clientVersion", "1.20250101.01.00")
                .put("hl", "en")
                .put("gl", "IN"),
        )
        val payload = JSONObject(extraBody.toString()).put("context", contextObj)

        val req = Request.Builder()
            .url("https://music.youtube.com/youtubei/v1/$endpoint?prettyPrint=false")
            .post(payload.toString().toRequestBody(jsonMedia))
            .header("Content-Type", "application/json")
            .header("Origin", YouTubeMusicAuthManager.ORIGIN)
            .header("Referer", "${YouTubeMusicAuthManager.ORIGIN}/")
            .header("X-Origin", YouTubeMusicAuthManager.ORIGIN)
            .header("X-YouTube-Client-Name", "67")
            .header("X-YouTube-Client-Version", "1.20250101.01.00")
            .header("Cookie", cookie)
            .header("Authorization", authHeader)
            .header(
                "User-Agent",
                "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36",
            )
            .build()

        return runCatching {
            http.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val text = resp.body?.string().orEmpty()
                if (text.isBlank()) null else JSONObject(text)
            }
        }.getOrNull()
    }

    private fun collectSongs(node: Any?, out: MutableList<Song>, sourceLabel: String) {
        when (node) {
            is JSONObject -> {
                val renderer = node.optJSONObject("musicResponsiveListItemRenderer")
                if (renderer != null) {
                    parseListItemSong(renderer, sourceLabel)?.let { out += it }
                }
                val keys = node.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    collectSongs(node.opt(k), out, sourceLabel)
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    collectSongs(node.opt(i), out, sourceLabel)
                }
            }
        }
    }

    private fun parseListItemSong(renderer: JSONObject, sourceLabel: String): Song? {
        val videoId = renderer.optJSONObject("playlistItemData")?.optString("videoId")?.takeIf { it.isNotBlank() }
            ?: renderer.optJSONObject("overlay")
                ?.optJSONObject("musicItemThumbnailOverlayRenderer")
                ?.optJSONObject("content")
                ?.optJSONObject("musicPlayButtonRenderer")
                ?.optJSONObject("playNavigationEndpoint")
                ?.optJSONObject("watchEndpoint")
                ?.optString("videoId")
                ?.takeIf { it.isNotBlank() }
            ?: return null

        val flexCols = renderer.optJSONArray("flexColumns") ?: return null
        val title = extractRunsText(
            flexCols.optJSONObject(0)
                ?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
                ?.optJSONObject("text"),
        )?.takeIf { it.isNotBlank() } ?: return null

        val artistText = extractRunsText(
            flexCols.optJSONObject(1)
                ?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
                ?.optJSONObject("text"),
        ).orEmpty()
        val artist = artistText.split("•", "·").firstOrNull()?.trim()?.ifBlank { "YouTube Music" } ?: "YouTube Music"

        val art = renderer.optJSONObject("thumbnail")
            ?.optJSONObject("musicThumbnailRenderer")
            ?.optJSONObject("thumbnail")
            ?.optJSONArray("thumbnails")
            ?.let { arr ->
                if (arr.length() > 0) arr.optJSONObject(arr.length() - 1)?.optString("url") else null
            }

        return Song(
            id = videoId,
            title = title,
            artist = artist,
            artworkUrl = art,
            sourceLabel = sourceLabel,
        )
    }

    private fun collectPlaylists(node: Any?, out: MutableList<BrowseItem>) {
        when (node) {
            is JSONObject -> {
                val twoRow = node.optJSONObject("musicTwoRowItemRenderer")
                if (twoRow != null) {
                    parseTwoRowPlaylist(twoRow)?.let { out += it }
                }
                val keys = node.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    collectPlaylists(node.opt(k), out)
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    collectPlaylists(node.opt(i), out)
                }
            }
        }
    }

    private fun parseTwoRowPlaylist(renderer: JSONObject): BrowseItem? {
        val nav = renderer.optJSONObject("navigationEndpoint")?.optJSONObject("browseEndpoint") ?: return null
        val browseId = nav.optString("browseId").takeIf { it.isNotBlank() } ?: return null
        if (!browseId.startsWith("VL") && !browseId.startsWith("PL")) return null
        val playlistId = browseId.removePrefix("VL")
        val title = extractRunsText(renderer.optJSONObject("title"))?.takeIf { it.isNotBlank() } ?: return null
        val subtitle = extractRunsText(renderer.optJSONObject("subtitle")) ?: "YouTube Music Playlist"
        val art = renderer.optJSONObject("thumbnailRenderer")
            ?.optJSONObject("musicThumbnailRenderer")
            ?.optJSONObject("thumbnail")
            ?.optJSONArray("thumbnails")
            ?.let { arr ->
                if (arr.length() > 0) arr.optJSONObject(arr.length() - 1)?.optString("url") else null
            }
        return BrowseItem(
            id = playlistId,
            title = title,
            subtitle = subtitle,
            artworkUrl = art,
            type = BrowseType.PLAYLIST,
            url = "https://music.youtube.com/playlist?list=$playlistId",
        )
    }

    private fun extractRunsText(obj: JSONObject?): String? {
        val runs = obj?.optJSONArray("runs") ?: return obj?.optString("simpleText")?.takeIf { it.isNotBlank() }
        val sb = StringBuilder()
        for (i in 0 until runs.length()) {
            sb.append(runs.optJSONObject(i)?.optString("text").orEmpty())
        }
        return sb.toString().trim().takeIf { it.isNotBlank() }
    }
}
