package com.ankush.spotify.core.ytmusic

import com.ankush.spotify.core.model.AccountChannel
import com.ankush.spotify.core.model.AccountProfile
import com.ankush.spotify.core.model.ArtistDetail
import com.ankush.spotify.core.model.BrowseCard
import com.ankush.spotify.core.model.HomeFeed
import com.ankush.spotify.core.model.ItemKind
import com.ankush.spotify.core.model.LyricLine
import com.ankush.spotify.core.model.LyricsData
import com.ankush.spotify.core.model.PlaylistDetail
import com.ankush.spotify.core.model.SearchEntry
import com.ankush.spotify.core.model.SearchFilter
import com.ankush.spotify.core.model.Track
import com.ankush.spotify.core.network.HttpStack
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonArrayBuilder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import java.security.MessageDigest
import java.util.Locale

data class PlaybackTrackingInfo(
    val playbackUrl: String,
    val watchtimeUrl: String?,
    val atrUrl: String?,
    val atrDelaySeconds: Long = 5L,
)

data class FullLibrarySync(
    val profile: AccountProfile?,
    val likedTracks: List<Track>,
    val playlists: List<BrowseCard>,
    val albums: List<BrowseCard>,
    val artists: List<BrowseCard>,
)

/**
 * Direct YouTube Music InnerTube API client. Uses WEB_REMIX (67) for browse,
 * search, library, playlists, account switching, and writes, and anonymous
 * ANDROID_MUSIC (21) for timed lyrics.
 */
class YtMusicEngine(val session: YtSessionStore) {

    private val scopeMutex = Mutex()
    @Volatile private var shellCheckedForCookie: String? = null
    @Volatile private var cachedSignatureTimestamp: Int? = null
    @Volatile private var lastSigTsFetchMs: Long = 0L

    private val language: String
        get() = Locale.getDefault().language.ifBlank { "en" }

    private val region: String
        get() = Locale.getDefault().country.takeIf { it.length == 2 } ?: "IN"

    private val webRemixVersion: String
        get() = session.clientVersion ?: DEFAULT_WEB_REMIX_VERSION

    // ---- Session bootstrap & auth -------------------------------------------

    suspend fun ensureVisitorData(forceRefresh: Boolean = false): String? = withContext(Dispatchers.IO) {
        if (!forceRefresh && !session.visitorData.isNullOrBlank()) {
            return@withContext session.visitorData
        }
        runCatching {
            val raw = HttpStack.ktor.get("https://www.youtube.com/sw.js_data") {
                header("User-Agent", HttpStack.DESKTOP_CHROME_UA)
            }.bodyAsText()
            val cleaned = raw.substringAfter('\n', raw.drop(5))
            val parsed = HttpStack.json.parseToJsonElement(cleaned)
            findVisitorToken(parsed)
        }.getOrNull()?.let { id ->
            session.saveAnonymousVisitorData(id)
        }
        session.visitorData
    }

    suspend fun ensureSessionScope(forceRefresh: Boolean = false) = withContext(Dispatchers.IO) {
        val cookie = session.cookie ?: return@withContext
        if (!forceRefresh && shellCheckedForCookie == cookie && !session.clientVersion.isNullOrBlank()) {
            return@withContext
        }
        scopeMutex.withLock {
            if (!forceRefresh && shellCheckedForCookie == cookie && !session.clientVersion.isNullOrBlank()) {
                return@withContext
            }
            val html = runCatching {
                HttpStack.ktor.get("$MUSIC_ORIGIN/") {
                    header("User-Agent", HttpStack.DESKTOP_CHROME_UA)
                    header("Accept-Language", "$language-$region,$language;q=0.9")
                    header("Cookie", cookie)
                    authHeader(cookie, MUSIC_ORIGIN)?.let { header("Authorization", it) }
                }.bodyAsText()
            }.getOrNull() ?: return@withLock

            val signedIn = REGEX_LOGGED_IN.find(html)?.groupValues?.get(1) == "true"
            val clientVer = REGEX_CLIENT_VERSION.find(html)?.groupValues?.get(1)
            val sts = REGEX_STS.find(html)?.groupValues?.get(1)?.toIntOrNull()
            if (sts != null) {
                cachedSignatureTimestamp = sts
                lastSigTsFetchMs = System.currentTimeMillis()
            }
            if (signedIn) {
                val pageId = REGEX_PAGE_ID.find(html)?.groupValues?.get(1)?.takeIf { it.isNotBlank() }
                val dataSyncId = pageId ?: normalizeDataSyncId(REGEX_DATASYNC_ID.find(html)?.groupValues?.get(1))
                val authUser = REGEX_SESSION_INDEX.find(html)?.groupValues?.get(1)
                val visitor = REGEX_VISITOR_DATA.find(html)?.groupValues?.get(1)
                session.updateShellScope(dataSyncId, pageId, authUser, visitor, clientVer)
                shellCheckedForCookie = cookie
            } else {
                session.updateShellScope(null, null, null, null, clientVer)
                shellCheckedForCookie = cookie
                if (session.isSignedIn) {
                    session.setError("Google session expired — sign in again to sync.")
                }
            }
        }
    }

    suspend fun getSignatureTimestamp(): Int? = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        cachedSignatureTimestamp?.let { if (now - lastSigTsFetchMs < 6 * 3_600_000L) return@withContext it }
        runCatching {
            val shell = HttpStack.ktor.get("$MUSIC_ORIGIN/") {
                header("User-Agent", HttpStack.DESKTOP_CHROME_UA)
            }.bodyAsText()
            REGEX_STS.find(shell)?.groupValues?.get(1)?.toIntOrNull()?.let { sts ->
                cachedSignatureTimestamp = sts
                lastSigTsFetchMs = now
                return@withContext sts
            }
            val jsPath = REGEX_PLAYER_JS.find(shell)?.groupValues?.get(1) ?: return@runCatching null
            val jsUrl = if (jsPath.startsWith("http")) jsPath else "https://music.youtube.com$jsPath"
            val js = HttpStack.ktor.get(jsUrl) {
                header("User-Agent", HttpStack.DESKTOP_CHROME_UA)
            }.bodyAsText()
            REGEX_PLAYER_STS.find(js)?.groupValues?.get(1)?.toIntOrNull()?.also {
                cachedSignatureTimestamp = it
                lastSigTsFetchMs = now
            }
        }.getOrNull()
    }

    fun onSessionChanged() {
        shellCheckedForCookie = null
    }

    // ---- Account & channels -------------------------------------------------

    suspend fun fetchAccountProfile(): AccountProfile? = runCatching {
        if (!session.isSignedIn) return null
        val json = postMusic("account/account_menu") {}
        YtMusicParsers.parseAccountProfile(json)?.also { session.updateProfile(it) }
    }.getOrNull()

    suspend fun fetchChannels(): List<AccountChannel> = withContext(Dispatchers.IO) {
        if (!session.isSignedIn) return@withContext emptyList()
        val fromList = runCatching {
            val json = postMusic("account/accounts_list") {}
            YtMusicParsers.parseAccountsList(json, session.pageId)
        }.getOrDefault(emptyList())
        if (fromList.isNotEmpty()) return@withContext fromList

        runCatching {
            val cookie = session.cookie ?: return@withContext emptyList()
            val raw = HttpStack.ktor.get("https://www.youtube.com/getAccountSwitcherEndpoint") {
                header("User-Agent", HttpStack.DESKTOP_CHROME_UA)
                header("X-Origin", YOUTUBE_ORIGIN)
                header("Referer", "$YOUTUBE_ORIGIN/")
                header("Cookie", cookie)
                header("X-Goog-AuthUser", session.authUser)
                authHeader(cookie, YOUTUBE_ORIGIN)?.let { header("Authorization", it) }
            }.bodyAsText()
            val cleaned = raw.substringAfter(")]}'", raw).trim()
            val obj = HttpStack.json.parseToJsonElement(cleaned).jsonObject
            YtMusicParsers.parseAccountsList(obj, session.pageId)
        }.getOrDefault(emptyList())
    }

    // ---- Browse, Home, Search, Radio ---------------------------------------

    suspend fun fetchHome(params: String? = null): HomeFeed {
        val json = postMusic("browse") {
            put("browseId", "FEmusic_home")
            params?.let { put("params", it) }
        }
        return YtMusicParsers.parseHomeFeed(json)
    }

    suspend fun fetchHomeContinuation(token: String): HomeFeed {
        val json = browseContinuation(token)
        return YtMusicParsers.parseHomeFeed(json)
    }

    suspend fun fetchSearchSuggestions(query: String): List<String> {
        if (query.isBlank()) return emptyList()
        return runCatching {
            val json = postMusic("music/get_search_suggestions", anonymous = true) {
                put("input", query)
            }
            YtMusicParsers.parseSearchSuggestions(json)
        }.getOrDefault(emptyList())
    }

    suspend fun search(query: String, filter: SearchFilter = SearchFilter.ALL): Pair<List<SearchEntry>, String?> {
        // Keep search unauthenticated during browsing so intermediate typing doesn't spam history.
        val json = postMusic("search", anonymous = true) {
            put("query", query)
            filter.params?.let { put("params", it) }
        }
        return YtMusicParsers.parseSearch(json, includeVideos = filter == SearchFilter.VIDEOS)
    }

    suspend fun searchContinuation(token: String, includeVideos: Boolean = false): Pair<List<SearchEntry>, String?> {
        val json = postMusic(
            endpoint = "search",
            query = mapOf("ctoken" to token, "continuation" to token, "type" to "next"),
            anonymous = true,
        ) {
            put("continuation", token)
        }
        return YtMusicParsers.parseSearch(json, includeVideos = includeVideos)
    }

    suspend fun fetchPlaylistOrAlbum(browseId: String, kind: ItemKind = ItemKind.PLAYLIST): PlaylistDetail {
        val normalized = when {
            kind == ItemKind.PLAYLIST && !browseId.startsWith("VL") && !browseId.startsWith("MPRE") && !browseId.startsWith("FEmusic") ->
                "VL$browseId"
            else -> browseId
        }
        val json = postMusic("browse") {
            put("browseId", normalized)
        }
        return YtMusicParsers.parsePlaylistDetail(json, normalized, kind)
    }

    suspend fun fetchPlaylistContinuation(token: String): Pair<List<Track>, String?> {
        val json = browseContinuation(token)
        return YtMusicParsers.parseTracksAndContinuation(json)
    }

    suspend fun fetchArtist(channelId: String): ArtistDetail {
        val json = postMusic("browse") {
            put("browseId", channelId)
        }
        return YtMusicParsers.parseArtistDetail(json, channelId)
    }

    suspend fun fetchWatchRadio(videoId: String): List<Track> = runCatching {
        val json = postMusic("next") {
            put("videoId", videoId)
            put("playlistId", "RDAMVM$videoId")
            put("isAudioOnly", true)
        }
        YtMusicParsers.parseWatchQueue(json)
    }.getOrDefault(emptyList())

    suspend fun fetchPlaylistRadio(playlistId: String, seedVideoId: String? = null): List<Track> = runCatching {
        val json = postMusic("next") {
            seedVideoId?.let { put("videoId", it) }
            put("playlistId", playlistId)
            put("isAudioOnly", true)
        }
        YtMusicParsers.parseWatchQueue(json)
    }.getOrDefault(emptyList())

    // ---- Signed-in Library Sync (paginated) ---------------------------------

    suspend fun fetchLikedSongs(maxPages: Int = 5): List<Track> =
        fetchPagedTracks("FEmusic_liked_videos", maxPages)

    suspend fun fetchHistory(maxPages: Int = 2): List<Track> =
        fetchPagedTracks("FEmusic_history", maxPages)

    suspend fun fetchLibraryPlaylists(maxPages: Int = 3): List<BrowseCard> =
        fetchPagedCards("FEmusic_liked_playlists", ItemKind.PLAYLIST, maxPages)

    suspend fun fetchLibraryAlbums(maxPages: Int = 3): List<BrowseCard> =
        fetchPagedCards("FEmusic_liked_albums", ItemKind.ALBUM, maxPages)

    suspend fun fetchSubscribedArtists(maxPages: Int = 3): List<BrowseCard> =
        fetchPagedCards("FEmusic_library_corpus_track_artists", ItemKind.ARTIST, maxPages)

    suspend fun syncFullLibrary(): FullLibrarySync {
        val profile = fetchAccountProfile()
        val liked = fetchLikedSongs(5)
        val playlists = fetchLibraryPlaylists(3)
        val albums = fetchLibraryAlbums(3)
        val artists = fetchSubscribedArtists(3)
        session.updateSyncCounts(liked.size, playlists.size, albums.size, artists.size)
        return FullLibrarySync(profile, liked, playlists, albums, artists)
    }

    private suspend fun fetchPagedTracks(browseId: String, maxPages: Int): List<Track> {
        val all = mutableListOf<Track>()
        val seen = HashSet<String>()
        val first = postMusic("browse") { put("browseId", browseId) }
        var (tracks, token) = YtMusicParsers.parseTracksAndContinuation(first)
        tracks.forEach { if (seen.add(it.id)) all += it }
        var page = 1
        while (!token.isNullOrBlank() && page < maxPages) {
            val next = runCatching { browseContinuation(token!!) }.getOrNull() ?: break
            val parsed = YtMusicParsers.parseTracksAndContinuation(next)
            parsed.first.forEach { if (seen.add(it.id)) all += it }
            token = parsed.second
            page++
        }
        return all
    }

    private suspend fun fetchPagedCards(browseId: String, kind: ItemKind, maxPages: Int): List<BrowseCard> {
        val all = mutableListOf<BrowseCard>()
        val seen = HashSet<String>()
        val first = postMusic("browse") { put("browseId", browseId) }
        var (cards, token) = YtMusicParsers.parseCardsAndContinuation(first, kind)
        cards.forEach { if (seen.add(it.id)) all += it }
        var page = 1
        while (!token.isNullOrBlank() && page < maxPages) {
            val next = runCatching { browseContinuation(token!!) }.getOrNull() ?: break
            val parsed = YtMusicParsers.parseCardsAndContinuation(next, kind)
            parsed.first.forEach { if (seen.add(it.id)) all += it }
            token = parsed.second
            page++
        }
        return all
    }

    // ---- Lyrics (ANDROID_MUSIC timed lyrics first) -------------------------

    suspend fun fetchYouTubeLyrics(videoId: String): LyricsData? = runCatching {
        val next = postMusic("next", anonymous = true) {
            put("videoId", videoId)
            put("isAudioOnly", true)
        }
        val lyricsBrowseId = YtMusicParsers.findLyricsBrowseId(next) ?: return null

        // ANDROID_MUSIC returns timed lyrics lines where WEB_REMIX only gives plain text.
        val mobile = runCatching {
            postMusic(
                endpoint = "browse",
                anonymous = true,
                clientId = ANDROID_MUSIC_CLIENT_ID,
                clientName = "ANDROID_MUSIC",
                clientVersion = ANDROID_MUSIC_VERSION,
            ) {
                put("browseId", lyricsBrowseId)
            }
        }.getOrNull()
        mobile?.let { YtMusicParsers.parseTimedLyrics(it) }?.takeIf { it.lines.isNotEmpty() }?.let {
            return it
        }

        val web = postMusic("browse", anonymous = true) { put("browseId", lyricsBrowseId) }
        val plain = YtMusicParsers.parsePlainLyrics(web) ?: return null
        val lines = plain.lines().map { it.trim() }.filter { it.isNotEmpty() }.map { LyricLine(0L, it) }
        if (lines.isEmpty()) null else LyricsData(lines = lines, isSynced = false, source = "YouTube Music")
    }.getOrNull()

    // ---- Two-way Account Writes --------------------------------------------

    suspend fun setLiked(videoId: String, liked: Boolean) {
        requireSignedIn()
        val endpoint = if (liked) "like/like" else "like/removelike"
        val res = postMusic(endpoint) {
            putJsonObject("target") { put("videoId", videoId) }
        }
        ensureNoInnerTubeError(res, "update like status")
    }

    suspend fun setSavedPlaylistOrAlbum(playlistId: String, saved: Boolean) {
        requireSignedIn()
        val endpoint = if (saved) "like/like" else "like/removelike"
        val res = postMusic(endpoint) {
            putJsonObject("target") { put("playlistId", playlistId.removePrefix("VL")) }
        }
        ensureNoInnerTubeError(res, "save playlist/album")
    }

    suspend fun setArtistSubscribed(channelId: String, subscribed: Boolean) {
        requireSignedIn()
        val endpoint = if (subscribed) "subscription/subscribe" else "subscription/unsubscribe"
        val res = postMusic(endpoint) {
            putJsonArray("channelIds") { add(channelId) }
        }
        ensureNoInnerTubeError(res, "update artist subscription")
    }

    suspend fun createPlaylist(title: String, description: String = "", videoIds: List<String> = emptyList()): String {
        requireSignedIn()
        val res = postMusic("playlist/create") {
            put("title", title)
            put("description", description)
            put("privacyStatus", "PRIVATE")
            if (videoIds.isNotEmpty()) {
                putJsonArray("videoIds") { videoIds.forEach { add(it) } }
            }
        }
        ensureNoInnerTubeError(res, "create playlist")
        return res["playlistId"]?.jsonPrimitive?.contentOrNull
            ?: findStringDeep(res, "playlistId")
            ?: error("Playlist created but ID missing")
    }

    suspend fun deletePlaylist(playlistId: String) {
        requireSignedIn()
        val res = postMusic("playlist/delete") {
            put("playlistId", playlistId.removePrefix("VL"))
        }
        ensureNoInnerTubeError(res, "delete playlist")
    }

    suspend fun renamePlaylist(playlistId: String, newTitle: String) {
        editPlaylist(playlistId) {
            addJsonObject {
                put("action", "ACTION_SET_PLAYLIST_NAME")
                put("playlistName", newTitle)
            }
        }
    }

    suspend fun addSongsToPlaylist(playlistId: String, videoIds: List<String>): Map<String, String> {
        val res = editPlaylist(playlistId) {
            videoIds.forEach { vid ->
                addJsonObject {
                    put("action", "ACTION_ADD_VIDEO")
                    put("addedVideoId", vid)
                }
            }
        }
        return (res["playlistEditResults"] as? JsonArray).orEmpty().mapNotNull { entry ->
            val added = (entry as? JsonObject)
                ?.get("playlistEditVideoAddedResultData") as? JsonObject ?: return@mapNotNull null
            val vid = added["videoId"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
            val setId = added["setVideoId"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
            vid to setId
        }.toMap()
    }

    suspend fun removeSongFromPlaylist(playlistId: String, videoId: String, setVideoId: String?) {
        val resolvedSetId = setVideoId ?: findSetVideoId(playlistId, videoId)
            ?: error("Could not locate track entry in YouTube Music playlist")
        editPlaylist(playlistId) {
            addJsonObject {
                put("action", "ACTION_REMOVE_VIDEO")
                put("setVideoId", resolvedSetId)
                put("removedVideoId", videoId)
            }
        }
    }

    private suspend fun findSetVideoId(playlistId: String, videoId: String): String? {
        val detail = runCatching { fetchPlaylistOrAlbum(playlistId, ItemKind.PLAYLIST) }.getOrNull() ?: return null
        return detail.tracks.firstOrNull { it.id == videoId }?.setVideoId
    }

    private suspend fun editPlaylist(playlistId: String, actions: JsonArrayBuilder.() -> Unit): JsonObject {
        requireSignedIn()
        val res = postMusic("browse/edit_playlist") {
            put("playlistId", playlistId.removePrefix("VL"))
            putJsonArray("actions", actions)
        }
        ensureNoInnerTubeError(res, "edit playlist")
        val status = res["status"]?.jsonPrimitive?.contentOrNull
        if (status != null && status != "STATUS_SUCCEEDED") {
            error("YouTube Music refused edit ($status)")
        }
        return res
    }

    // ---- Playback history pings --------------------------------------------

    suspend fun fetchPlaybackTracking(videoId: String): PlaybackTrackingInfo? {
        if (!session.isSignedIn) return null
        val sts = getSignatureTimestamp()
        val res = runCatching {
            postMusic("player") {
                put("videoId", videoId)
                put("contentCheckOk", true)
                put("racyCheckOk", true)
                putJsonObject("playbackContext") {
                    putJsonObject("contentPlaybackContext") {
                        put("html5Preference", "HTML5_PREF_WANTS")
                        put("referer", "$MUSIC_ORIGIN/watch?v=$videoId")
                        sts?.let { put("signatureTimestamp", it) }
                    }
                }
            }
        }.getOrNull() ?: return null
        val block = res["playbackTracking"]?.jsonObject ?: return null
        val playbackUrl = block["videostatsPlaybackUrl"]?.jsonObject?.get("baseUrl")?.jsonPrimitive?.contentOrNull
            ?: return null
        return PlaybackTrackingInfo(
            playbackUrl = playbackUrl,
            watchtimeUrl = block["videostatsWatchtimeUrl"]?.jsonObject?.get("baseUrl")?.jsonPrimitive?.contentOrNull,
            atrUrl = block["atrUrl"]?.jsonObject?.get("baseUrl")?.jsonPrimitive?.contentOrNull,
            atrDelaySeconds = block["atrUrl"]?.jsonObject?.get("elapsedMediaTimeSeconds")?.jsonPrimitive?.contentOrNull
                ?.toLongOrNull() ?: 5L,
        )
    }

    suspend fun pingPlayback(url: String, cpn: String): Boolean = pingStats(url, cpn) {}

    suspend fun pingAtr(url: String, cpn: String): Boolean = runCatching {
        if (session.isSignedIn) ensureSessionScope()
        val status = HttpStack.ktor.get(url) {
            parameter("cpn", cpn)
            applyStatsHeaders()
        }.status.value
        status in 200..299
    }.getOrDefault(false)

    suspend fun pingWatchtime(url: String, cpn: String, seconds: Long, final: Boolean): Boolean =
        pingStats(url, cpn) {
            parameter("st", "0")
            parameter("et", seconds.toString())
            parameter("cmt", seconds.toString())
            parameter("state", if (final) "paused" else "playing")
            if (final) parameter("final", "1")
        }

    private suspend fun pingStats(url: String, cpn: String, extra: HttpRequestBuilder.() -> Unit): Boolean =
        runCatching {
            if (session.isSignedIn) ensureSessionScope()
            val status = HttpStack.ktor.get(url) {
                parameter("ver", "2")
                parameter("c", "WEB_REMIX")
                parameter("cver", webRemixVersion)
                parameter("cpn", cpn)
                parameter("cplayer", "UNIPLAYER")
                parameter("cbr", "Chrome")
                parameter("cbrver", "141.0.0.0")
                parameter("cos", "Windows")
                parameter("cosver", "10.0")
                parameter("hl", language)
                parameter("cr", region)
                extra()
                applyStatsHeaders()
            }.status.value
            status in 200..299
        }.getOrDefault(false)

    private fun HttpRequestBuilder.applyStatsHeaders() {
        header("Origin", MUSIC_ORIGIN)
        header("X-Origin", MUSIC_ORIGIN)
        header("Referer", "$MUSIC_ORIGIN/")
        header("User-Agent", HttpStack.DESKTOP_CHROME_UA)
        session.visitorData?.let { header("X-Goog-Visitor-Id", it) }
        session.cookie?.let { cookie ->
            header("Cookie", cookie)
            header("X-Goog-AuthUser", session.authUser)
            session.pageId?.let { header("X-Goog-PageId", it) }
            authHeader(cookie, MUSIC_ORIGIN)?.let { header("Authorization", it) }
        }
    }

    // ---- Core HTTP request builder -----------------------------------------

    private suspend fun browseContinuation(token: String): JsonObject = postMusic(
        endpoint = "browse",
        query = mapOf("ctoken" to token, "continuation" to token, "type" to "next"),
    ) {
        put("continuation", token)
    }

    private suspend fun postMusic(
        endpoint: String,
        query: Map<String, String> = emptyMap(),
        anonymous: Boolean = false,
        clientId: String = WEB_REMIX_CLIENT_ID,
        clientName: String = "WEB_REMIX",
        clientVersion: String = webRemixVersion,
        bodyExtras: JsonObjectBuilder.() -> Unit,
    ): JsonObject = withContext(Dispatchers.IO) {
        val cookie = if (anonymous) null else session.cookie
        if (cookie != null) ensureSessionScope()
        if (session.visitorData.isNullOrBlank()) ensureVisitorData()

        var retriedAfterRefresh = false
        while (true) {
            val response = HttpStack.ktor.post("$MUSIC_BASE/$endpoint") {
                contentType(ContentType.Application.Json)
                parameter("prettyPrint", "false")
                parameter("hl", language)
                query.forEach { (k, v) -> parameter(k, v) }
                header("User-Agent", HttpStack.DESKTOP_CHROME_UA)
                header("Accept-Language", "$language-$region,$language;q=0.9")
                header("Origin", MUSIC_ORIGIN)
                header("X-Origin", MUSIC_ORIGIN)
                header("Referer", "$MUSIC_ORIGIN/")
                header("X-YouTube-Client-Name", clientId)
                header("X-YouTube-Client-Version", clientVersion)
                session.visitorData?.let { header("X-Goog-Visitor-Id", it) }
                if (cookie != null) {
                    header("Cookie", cookie)
                    header("X-Goog-AuthUser", session.authUser)
                    session.pageId?.let { header("X-Goog-PageId", it) }
                    authHeader(cookie, MUSIC_ORIGIN)?.let { header("Authorization", it) }
                }
                setBody(
                    buildJsonObject {
                        putJsonObject("context") {
                            putJsonObject("client") {
                                put("clientName", clientName)
                                put("clientVersion", clientVersion)
                                put("hl", language)
                                put("gl", region)
                                session.visitorData?.let { put("visitorData", it) }
                            }
                            putJsonObject("user") {
                                put("lockedSafetyMode", false)
                                if (cookie != null) {
                                    session.dataSyncId?.let { put("onBehalfOfUser", it) }
                                }
                            }
                            putJsonObject("request") { put("useSsl", true) }
                        }
                        bodyExtras()
                    },
                )
            }

            if ((response.status.value == 401 || response.status.value == 403) && cookie != null && !retriedAfterRefresh) {
                retriedAfterRefresh = true
                ensureSessionScope(forceRefresh = true)
                continue
            }

            val text = response.bodyAsText()
            if (response.status.value !in 200..299) {
                if (cookie != null && (response.status.value == 401 || response.status.value == 403)) {
                    session.setError("YouTube Music returned HTTP ${response.status.value} — try re-login.")
                }
                error("YouTube Music $endpoint failed (HTTP ${response.status.value})")
            }

            val root = HttpStack.json.parseToJsonElement(text).jsonObject
            if (session.visitorData.isNullOrBlank()) {
                root["responseContext"]?.jsonObject?.get("visitorData")?.jsonPrimitive?.contentOrNull?.let {
                    session.saveAnonymousVisitorData(it)
                }
            }
            return@withContext root
        }
        @Suppress("UNREACHABLE_CODE")
        error("Unreachable")
    }

    private fun requireSignedIn() {
        if (!session.isSignedIn) error("Sign in to YouTube Music first")
    }

    private fun ensureNoInnerTubeError(root: JsonObject, action: String) {
        val err = root["error"]?.jsonObject ?: return
        val msg = err["message"]?.jsonPrimitive?.contentOrNull ?: err.toString()
        error("Failed to $action: $msg")
    }

    private fun authHeader(cookieHeader: String, origin: String): String? {
        val jar = cookieHeader.split(';')
            .mapNotNull { entry ->
                val name = entry.substringBefore('=').trim()
                val value = entry.substringAfter('=', "").trim()
                if (name.isEmpty() || value.isEmpty()) null else name to value
            }.toMap()
        val ts = System.currentTimeMillis() / 1000L
        val parts = mutableListOf<String>()
        jar["SAPISID"]?.let { parts += "SAPISIDHASH ${ts}_${sha1("$ts $it $origin")}" }
        jar["__Secure-1PAPISID"]?.let { parts += "SAPISID1PHASH ${ts}_${sha1("$ts $it $origin")}" }
        jar["__Secure-3PAPISID"]?.let { parts += "SAPISID3PHASH ${ts}_${sha1("$ts $it $origin")}" }
        if (parts.isEmpty()) {
            extractSapisid(cookieHeader)?.let { parts += "SAPISIDHASH ${ts}_${sha1("$ts $it $origin")}" }
        }
        return parts.takeIf { it.isNotEmpty() }?.joinToString(" ")
    }

    private fun sha1(value: String): String =
        MessageDigest.getInstance("SHA-1")
            .digest(value.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(Locale.ROOT, it) }

    private fun findVisitorToken(el: JsonElement): String? = when (el) {
        is JsonArray -> el.firstNotNullOfOrNull(::findVisitorToken)
        is JsonPrimitive -> el.contentOrNull?.takeIf { REGEX_VISITOR_TOKEN.matches(it) }
        else -> null
    }

    private fun findStringDeep(el: JsonElement, key: String): String? = when (el) {
        is JsonObject -> (el[key] as? JsonPrimitive)?.contentOrNull
            ?: el.values.firstNotNullOfOrNull { findStringDeep(it, key) }
        is JsonArray -> el.firstNotNullOfOrNull { findStringDeep(it, key) }
        else -> null
    }

    fun newCpn(): String = (1..16).map { CPN_CHARS.random() }.joinToString("")

    private companion object {
        const val MUSIC_BASE = "https://music.youtube.com/youtubei/v1"
        const val MUSIC_ORIGIN = "https://music.youtube.com"
        const val YOUTUBE_ORIGIN = "https://www.youtube.com"
        const val WEB_REMIX_CLIENT_ID = "67"
        const val DEFAULT_WEB_REMIX_VERSION = "1.20261201.01.00"
        const val ANDROID_MUSIC_CLIENT_ID = "21"
        const val ANDROID_MUSIC_VERSION = "7.21.50"
        const val CPN_CHARS = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789-_"

        val REGEX_VISITOR_TOKEN = Regex("""Cg[A-Za-z0-9_%-]{40,}""")
        val REGEX_LOGGED_IN = Regex(""""LOGGED_IN"\s*:\s*(true|false)""")
        val REGEX_DATASYNC_ID = Regex(""""DATASYNC_ID"\s*:\s*"([^"]+)"""")
        val REGEX_PAGE_ID = Regex(""""DELEGATED_SESSION_ID"\s*:\s*"([^"]+)"""")
        val REGEX_SESSION_INDEX = Regex(""""SESSION_INDEX"\s*:\s*"?(\d+)""")
        val REGEX_VISITOR_DATA = Regex(""""VISITOR_DATA"\s*:\s*"([^"]+)"""")
        val REGEX_CLIENT_VERSION = Regex(""""INNERTUBE_CLIENT_VERSION"\s*:\s*"([^"]+)"""")
        val REGEX_STS = Regex(""""STS"\s*:\s*(\d+)""")
        val REGEX_PLAYER_JS = Regex("""/s/player/[A-Za-z0-9_-]+/[^"']+base\.js""")
        val REGEX_PLAYER_STS = Regex("""signatureTimestamp\s*[:=]\s*(\d+)""")
    }
}
