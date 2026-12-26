package com.ankush.spotify.data

import com.ankush.spotify.model.BrowseItem
import com.ankush.spotify.model.BrowseType
import com.ankush.spotify.model.HomeShelf
import com.ankush.spotify.model.ShelfStyle
import com.ankush.spotify.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class YtAccountSyncResult(
    val displayName: String?,
    val likedSongs: List<Song>,
    val playlists: List<BrowseItem>,
    val albums: List<BrowseItem>,
    val artists: List<BrowseItem>,
    val error: String? = null,
)

class YouTubeMusicAccountClient(
    private val auth: YouTubeMusicAuthManager,
) {
    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()
    @Volatile private var lastHttpError: String? = null

    suspend fun ensureClientConfig() = withContext(Dispatchers.IO) {
        if (!auth.isSignedIn) return@withContext
        if (!auth.visitorData.isNullOrBlank() && auth.clientVersion != YouTubeMusicAuthManager.DEFAULT_CLIENT_VERSION) {
            return@withContext
        }
        val cookie = auth.cookie ?: return@withContext
        val req = Request.Builder()
            .url("${YouTubeMusicAuthManager.ORIGIN}/")
            .header("Cookie", cookie)
            .header("User-Agent", WEB_UA)
            .header("Accept-Language", "en-IN,en;q=0.9")
            .build()
        runCatching {
            http.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return@use
                val html = res.body?.string().orEmpty()
                val version = CLIENT_VER_REGEX.find(html)?.groupValues?.getOrNull(1)
                val visitor = VISITOR_REGEX.find(html)?.groupValues?.getOrNull(1)
                val syncId = DATASYNC_REGEX.find(html)?.groupValues?.getOrNull(1)
                val pageId = PAGE_ID_REGEX.find(html)?.groupValues?.getOrNull(1)
                auth.updateClientConfig(
                    visitorData = visitor,
                    dataSyncId = syncId,
                    clientVersion = version,
                    pageId = pageId,
                )
            }
        }
    }

    suspend fun fetchAccountProfile(): String? = withContext(Dispatchers.IO) {
        ensureClientConfig()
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
        val avatar = header.optJSONObject("accountPhoto")
            ?.optJSONArray("thumbnails")
            ?.let { arr -> if (arr.length() > 0) arr.optJSONObject(arr.length() - 1)?.optString("url") else null }
        if (!name.isNullOrBlank()) {
            auth.updateProfile(name, handle.orEmpty(), avatar.orEmpty())
        }
        name
    }

    suspend fun syncFullLibrary(): YtAccountSyncResult = withContext(Dispatchers.IO) {
        lastHttpError = null
        ensureClientConfig()
        val displayName = runCatching { fetchAccountProfile() }.getOrNull()
        val likedSongs = runCatching { fetchLikedSongs(maxPages = 5) }.getOrDefault(emptyList())
        val playlists = runCatching { fetchPlaylists(maxPages = 3) }.getOrDefault(emptyList())
        val albums = runCatching { fetchLibraryAlbums(maxPages = 3) }.getOrDefault(emptyList())
        val artists = runCatching { fetchSubscribedArtists(maxPages = 3) }.getOrDefault(emptyList())
        val err = if (displayName == null && likedSongs.isEmpty() && playlists.isEmpty()) lastHttpError else null
        YtAccountSyncResult(
            displayName = displayName,
            likedSongs = likedSongs,
            playlists = playlists,
            albums = albums,
            artists = artists,
            error = err,
        )
    }

    suspend fun fetchHomeFeed(): List<HomeShelf> = withContext(Dispatchers.IO) {
        ensureClientConfig()
        val body = JSONObject().put("browseId", "FEmusic_home")
        val res = postInnerTube("browse", body) ?: return@withContext emptyList()
        val shelves = mutableListOf<HomeShelf>()
        collectHomeShelves(res, shelves)
        shelves.distinctBy { it.title }.filter { it.songs.isNotEmpty() || it.collections.isNotEmpty() }
    }

    suspend fun fetchLikedSongs(maxPages: Int = 5): List<Song> = withContext(Dispatchers.IO) {
        fetchPagedSongs("FEmusic_liked_videos", "YouTube Music Likes", maxPages)
    }

    suspend fun fetchHistory(maxPages: Int = 2): List<Song> = withContext(Dispatchers.IO) {
        fetchPagedSongs("FEmusic_history", "YouTube Music History", maxPages)
    }

    suspend fun fetchPlaylists(maxPages: Int = 3): List<BrowseItem> = withContext(Dispatchers.IO) {
        fetchPagedCollections("FEmusic_liked_playlists", BrowseType.PLAYLIST, maxPages)
            .filterNot { it.id == "LM" || it.id == "SE" }
    }

    suspend fun fetchLibraryAlbums(maxPages: Int = 3): List<BrowseItem> = withContext(Dispatchers.IO) {
        fetchPagedCollections("FEmusic_liked_albums", BrowseType.ALBUM, maxPages)
    }

    suspend fun fetchSubscribedArtists(maxPages: Int = 3): List<BrowseItem> = withContext(Dispatchers.IO) {
        val out = mutableListOf<BrowseItem>()
        var page = postInnerTube("browse", JSONObject().put("browseId", "FEmusic_library_corpus_track_artists")) ?: return@withContext out
        var pageNum = 0
        while (pageNum < maxPages) {
            collectArtistRows(page, out)
            val cont = findContinuation(page) ?: break
            page = postInnerTube(
                "browse",
                JSONObject(),
                queryParams = "ctoken=${urlEnc(cont)}&continuation=${urlEnc(cont)}&type=next",
            ) ?: break
            pageNum += 1
        }
        out.distinctBy { it.id }
    }

    suspend fun fetchWatchRadio(videoId: String, limit: Int = 18): List<Song> = withContext(Dispatchers.IO) {
        if (videoId.isBlank()) return@withContext emptyList()
        val body = JSONObject()
            .put("videoId", videoId)
            .put("playlistId", "RDAMVM$videoId")
            .put("isAudioOnly", true)
            .put("enablePersistentPlaylistPanel", true)
        val res = postInnerTube("next", body) ?: return@withContext emptyList()
        val songs = mutableListOf<Song>()
        collectPlaylistPanelSongs(res, songs, "YouTube Music Radio")
        songs.filter { it.id != videoId }.distinctBy { it.id }.take(limit)
    }

    // ---- Two-way Write Actions ----
    suspend fun setLikeStatus(videoId: String, liked: Boolean): Boolean = withContext(Dispatchers.IO) {
        if (!auth.isSignedIn || videoId.isBlank()) return@withContext false
        val endpoint = if (liked) "like/like" else "like/removelike"
        val body = JSONObject().put("target", JSONObject().put("videoId", videoId))
        postInnerTube(endpoint, body) != null
    }

    suspend fun createPlaylist(title: String, description: String = ""): String? = withContext(Dispatchers.IO) {
        if (!auth.isSignedIn || title.isBlank()) return@withContext null
        val body = JSONObject()
            .put("title", title.trim())
            .put("description", description.trim())
            .put("privacyStatus", "PRIVATE")
        val res = postInnerTube("playlist/create", body) ?: return@withContext null
        res.optString("playlistId").takeIf { it.isNotBlank() }
    }

    suspend fun deletePlaylist(remotePlaylistId: String): Boolean = withContext(Dispatchers.IO) {
        if (!auth.isSignedIn || remotePlaylistId.isBlank()) return@withContext false
        val body = JSONObject().put("playlistId", remotePlaylistId.removePrefix("VL"))
        postInnerTube("playlist/delete", body) != null
    }

    suspend fun renamePlaylist(remotePlaylistId: String, newTitle: String): Boolean = withContext(Dispatchers.IO) {
        if (!auth.isSignedIn || remotePlaylistId.isBlank() || newTitle.isBlank()) return@withContext false
        val actions = JSONArray().put(
            JSONObject()
                .put("action", "ACTION_SET_PLAYLIST_NAME")
                .put("playlistName", newTitle.trim()),
        )
        val body = JSONObject()
            .put("playlistId", remotePlaylistId.removePrefix("VL"))
            .put("actions", actions)
        postInnerTube("browse/edit_playlist", body) != null
    }

    suspend fun addSongToPlaylist(remotePlaylistId: String, videoId: String): Boolean = withContext(Dispatchers.IO) {
        if (!auth.isSignedIn || remotePlaylistId.isBlank() || videoId.isBlank()) return@withContext false
        val actions = JSONArray().put(
            JSONObject()
                .put("action", "ACTION_ADD_VIDEO")
                .put("addedVideoId", videoId),
        )
        val body = JSONObject()
            .put("playlistId", remotePlaylistId.removePrefix("VL"))
            .put("actions", actions)
        postInnerTube("browse/edit_playlist", body) != null
    }

    suspend fun removeSongFromPlaylist(remotePlaylistId: String, videoId: String): Boolean = withContext(Dispatchers.IO) {
        if (!auth.isSignedIn || remotePlaylistId.isBlank() || videoId.isBlank()) return@withContext false
        val setId = findSetVideoId(remotePlaylistId, videoId)
        val actionObj = JSONObject()
            .put("action", "ACTION_REMOVE_VIDEO")
            .put("removedVideoId", videoId)
        if (!setId.isNullOrBlank()) actionObj.put("setVideoId", setId)
        val body = JSONObject()
            .put("playlistId", remotePlaylistId.removePrefix("VL"))
            .put("actions", JSONArray().put(actionObj))
        postInnerTube("browse/edit_playlist", body) != null
    }

    suspend fun setArtistSubscribed(channelId: String, subscribe: Boolean): Boolean = withContext(Dispatchers.IO) {
        if (!auth.isSignedIn || channelId.isBlank() || !channelId.startsWith("UC")) return@withContext false
        val endpoint = if (subscribe) "subscription/subscribe" else "subscription/unsubscribe"
        val body = JSONObject().put("channelIds", JSONArray().put(channelId))
        postInnerTube(endpoint, body) != null
    }

    private fun findSetVideoId(remotePlaylistId: String, videoId: String): String? {
        val browseId = if (remotePlaylistId.startsWith("VL")) remotePlaylistId else "VL$remotePlaylistId"
        val res = postInnerTube("browse", JSONObject().put("browseId", browseId)) ?: return null
        return findSetVideoIdInNode(res, videoId)
    }

    private fun findSetVideoIdInNode(node: Any?, videoId: String): String? {
        when (node) {
            is JSONObject -> {
                val itemData = node.optJSONObject("playlistItemData")
                if (itemData != null && itemData.optString("videoId") == videoId) {
                    val sv = itemData.optString("playlistSetVideoId")
                    if (sv.isNotBlank()) return sv
                }
                val keys = node.keys()
                while (keys.hasNext()) {
                    findSetVideoIdInNode(node.opt(keys.next()), videoId)?.let { return it }
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    findSetVideoIdInNode(node.opt(i), videoId)?.let { return it }
                }
            }
        }
        return null
    }

    private fun fetchPagedSongs(browseId: String, sourceLabel: String, maxPages: Int): List<Song> {
        val out = mutableListOf<Song>()
        var page = postInnerTube("browse", JSONObject().put("browseId", browseId)) ?: return out
        var pageNum = 0
        while (pageNum < maxPages) {
            collectSongs(page, out, sourceLabel)
            val cont = findContinuation(page) ?: break
            page = postInnerTube(
                "browse",
                JSONObject(),
                queryParams = "ctoken=${urlEnc(cont)}&continuation=${urlEnc(cont)}&type=next",
            ) ?: break
            pageNum += 1
        }
        return out.distinctBy { it.id }
    }

    private fun fetchPagedCollections(browseId: String, defaultType: BrowseType, maxPages: Int): List<BrowseItem> {
        val out = mutableListOf<BrowseItem>()
        var page = postInnerTube("browse", JSONObject().put("browseId", browseId)) ?: return out
        var pageNum = 0
        while (pageNum < maxPages) {
            collectTwoRowCollections(page, defaultType, out)
            val cont = findContinuation(page) ?: break
            page = postInnerTube(
                "browse",
                JSONObject(),
                queryParams = "ctoken=${urlEnc(cont)}&continuation=${urlEnc(cont)}&type=next",
            ) ?: break
            pageNum += 1
        }
        return out.distinctBy { it.id }
    }

    private fun postInnerTube(endpoint: String, extraBody: JSONObject, queryParams: String = ""): JSONObject? {
        val cookie = auth.cookie ?: return null
        val authHeader = auth.buildAuthorizationHeader() ?: return null
        val clientVer = auth.clientVersion
        val visitor = auth.visitorData
        val dataSyncId = auth.dataSyncId
        val pageId = auth.pageId
        val authUser = auth.authUser

        val clientObj = JSONObject()
            .put("clientName", "WEB_REMIX")
            .put("clientVersion", clientVer)
            .put("hl", "en")
            .put("gl", "IN")
        if (!visitor.isNullOrBlank()) clientObj.put("visitorData", visitor)

        val userObj = JSONObject().put("lockedSafetyMode", false)
        if (!dataSyncId.isNullOrBlank()) {
            userObj.put("onBehalfOfUser", dataSyncId.substringBefore("||"))
        } else if (!pageId.isNullOrBlank()) {
            userObj.put("onBehalfOfUser", pageId)
        }

        val contextObj = JSONObject()
            .put("client", clientObj)
            .put("user", userObj)
        val payload = JSONObject(extraBody.toString()).put("context", contextObj)

        val fullQuery = buildString {
            append("prettyPrint=false")
            if (queryParams.isNotBlank()) {
                append("&")
                append(queryParams)
            }
        }

        val reqBuilder = Request.Builder()
            .url("https://music.youtube.com/youtubei/v1/$endpoint?$fullQuery")
            .post(payload.toString().toRequestBody(jsonMedia))
            .header("Content-Type", "application/json")
            .header("Origin", YouTubeMusicAuthManager.ORIGIN)
            .header("Referer", "${YouTubeMusicAuthManager.ORIGIN}/")
            .header("X-Origin", YouTubeMusicAuthManager.ORIGIN)
            .header("X-YouTube-Client-Name", "67")
            .header("X-YouTube-Client-Version", clientVer)
            .header("X-Goog-AuthUser", authUser)
            .header("Cookie", cookie)
            .header("Authorization", authHeader)
            .header("User-Agent", WEB_UA)
        if (!visitor.isNullOrBlank()) reqBuilder.header("X-Goog-Visitor-Id", visitor)
        if (!pageId.isNullOrBlank()) reqBuilder.header("X-Goog-PageId", pageId)

        return runCatching {
            http.newCall(reqBuilder.build()).execute().use { resp ->
                if (!resp.isSuccessful) {
                    lastHttpError = when (resp.code) {
                        401, 403 -> "Session expired (${resp.code}) — sign in again"
                        else -> "YouTube Music error (HTTP ${resp.code})"
                    }
                    if (resp.code == 401) auth.setLastError(lastHttpError)
                    return@use null
                }
                val text = resp.body?.string().orEmpty()
                if (text.isBlank()) null else JSONObject(text)
            }
        }.onFailure {
            lastHttpError = "Network error — check internet"
        }.getOrNull()
    }

    private fun collectHomeShelves(node: Any?, out: MutableList<HomeShelf>) {
        when (node) {
            is JSONObject -> {
                val shelf = node.optJSONObject("musicCarouselShelfRenderer")
                if (shelf != null) {
                    val title = extractRunsText(
                        shelf.optJSONObject("header")
                            ?.optJSONObject("musicCarouselShelfBasicHeaderRenderer")
                            ?.optJSONObject("title"),
                    ).orEmpty()
                    val contents = shelf.optJSONArray("contents")
                    if (title.isNotBlank() && contents != null) {
                        val songs = mutableListOf<Song>()
                        val cols = mutableListOf<BrowseItem>()
                        val artists = mutableListOf<BrowseItem>()
                        for (i in 0 until contents.length()) {
                            val item = contents.optJSONObject(i) ?: continue
                            item.optJSONObject("musicResponsiveListItemRenderer")?.let { r ->
                                parseListItemSong(r, title)?.let { songs += it }
                            }
                            item.optJSONObject("musicTwoRowItemRenderer")?.let { r ->
                                val vid = r.optJSONObject("navigationEndpoint")
                                    ?.optJSONObject("watchEndpoint")
                                    ?.optString("videoId")
                                    ?.takeIf { it.isNotBlank() }
                                if (vid != null) {
                                    val t = extractRunsText(r.optJSONObject("title")) ?: return@let
                                    val sub = extractRunsText(r.optJSONObject("subtitle"))
                                        ?.split("•", "·")?.firstOrNull()?.trim().orEmpty()
                                        .ifBlank { "YouTube Music" }
                                    val art = extractThumbUrl(r.optJSONObject("thumbnailRenderer"))
                                    songs += Song(id = vid, title = t, artist = sub, artworkUrl = art, sourceLabel = title)
                                } else {
                                    val col = parseTwoRowItem(r, null) ?: return@let
                                    if (col.type == BrowseType.ARTIST) artists += col else cols += col
                                }
                            }
                        }
                        when {
                            songs.isNotEmpty() && songs.size >= cols.size ->
                                out += HomeShelf(title = title, style = ShelfStyle.SONGS, songs = songs.distinctBy { it.id })
                            artists.isNotEmpty() ->
                                out += HomeShelf(title = title, style = ShelfStyle.ARTISTS, collections = artists.distinctBy { it.id })
                            cols.isNotEmpty() ->
                                out += HomeShelf(title = title, style = ShelfStyle.COLLECTIONS, collections = cols.distinctBy { it.id })
                        }
                    }
                }
                val keys = node.keys()
                while (keys.hasNext()) collectHomeShelves(node.opt(keys.next()), out)
            }
            is JSONArray -> {
                for (i in 0 until node.length()) collectHomeShelves(node.opt(i), out)
            }
        }
    }

    private fun collectSongs(node: Any?, out: MutableList<Song>, sourceLabel: String) {
        when (node) {
            is JSONObject -> {
                node.optJSONObject("musicResponsiveListItemRenderer")?.let {
                    parseListItemSong(it, sourceLabel)?.let { s -> out += s }
                }
                val keys = node.keys()
                while (keys.hasNext()) collectSongs(node.opt(keys.next()), out, sourceLabel)
            }
            is JSONArray -> {
                for (i in 0 until node.length()) collectSongs(node.opt(i), out, sourceLabel)
            }
        }
    }

    private fun collectPlaylistPanelSongs(node: Any?, out: MutableList<Song>, sourceLabel: String) {
        when (node) {
            is JSONObject -> {
                node.optJSONObject("playlistPanelVideoRenderer")?.let { r ->
                    val vid = r.optString("videoId").takeIf { it.isNotBlank() } ?: return@let
                    val title = extractRunsText(r.optJSONObject("title"))?.takeIf { it.isNotBlank() } ?: return@let
                    val sub = extractRunsText(r.optJSONObject("shortBylineText"))
                        ?.split("•", "·")?.firstOrNull()?.trim().orEmpty()
                        .ifBlank { "YouTube Music" }
                    val art = r.optJSONObject("thumbnail")?.optJSONArray("thumbnails")
                        ?.let { arr -> if (arr.length() > 0) arr.optJSONObject(arr.length() - 1)?.optString("url") else null }
                    out += Song(id = vid, title = title, artist = sub, artworkUrl = art, sourceLabel = sourceLabel)
                }
                val keys = node.keys()
                while (keys.hasNext()) collectPlaylistPanelSongs(node.opt(keys.next()), out, sourceLabel)
            }
            is JSONArray -> {
                for (i in 0 until node.length()) collectPlaylistPanelSongs(node.opt(i), out, sourceLabel)
            }
        }
    }

    private fun collectTwoRowCollections(node: Any?, forceType: BrowseType?, out: MutableList<BrowseItem>) {
        when (node) {
            is JSONObject -> {
                node.optJSONObject("musicTwoRowItemRenderer")?.let {
                    parseTwoRowItem(it, forceType)?.let { item -> out += item }
                }
                val keys = node.keys()
                while (keys.hasNext()) collectTwoRowCollections(node.opt(keys.next()), forceType, out)
            }
            is JSONArray -> {
                for (i in 0 until node.length()) collectTwoRowCollections(node.opt(i), forceType, out)
            }
        }
    }

    private fun collectArtistRows(node: Any?, out: MutableList<BrowseItem>) {
        when (node) {
            is JSONObject -> {
                node.optJSONObject("musicResponsiveListItemRenderer")?.let { r ->
                    val browseId = r.optJSONObject("navigationEndpoint")
                        ?.optJSONObject("browseEndpoint")
                        ?.optString("browseId")
                        ?.takeIf { it.startsWith("UC") || it.startsWith("MPLA") } ?: return@let
                    val cleanId = browseId.removePrefix("MPLA")
                    val flexCols = r.optJSONArray("flexColumns") ?: return@let
                    val title = extractRunsText(
                        flexCols.optJSONObject(0)?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")?.optJSONObject("text"),
                    )?.takeIf { it.isNotBlank() } ?: return@let
                    val subtitle = extractRunsText(
                        flexCols.optJSONObject(1)?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")?.optJSONObject("text"),
                    ) ?: "Artist"
                    val art = extractThumbUrl(r.optJSONObject("thumbnail"))
                    out += BrowseItem(
                        id = cleanId,
                        title = title,
                        subtitle = subtitle,
                        artworkUrl = art,
                        type = BrowseType.ARTIST,
                        url = "https://music.youtube.com/channel/$cleanId",
                    )
                }
                val keys = node.keys()
                while (keys.hasNext()) collectArtistRows(node.opt(keys.next()), out)
            }
            is JSONArray -> {
                for (i in 0 until node.length()) collectArtistRows(node.opt(i), out)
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
        val art = extractThumbUrl(renderer.optJSONObject("thumbnail"))
        return Song(id = videoId, title = title, artist = artist, artworkUrl = art, sourceLabel = sourceLabel)
    }

    private fun parseTwoRowItem(renderer: JSONObject, forceType: BrowseType?): BrowseItem? {
        val nav = renderer.optJSONObject("navigationEndpoint")?.optJSONObject("browseEndpoint") ?: return null
        val browseId = nav.optString("browseId").takeIf { it.isNotBlank() } ?: return null
        val detectedType = forceType ?: when {
            browseId.startsWith("UC") -> BrowseType.ARTIST
            browseId.startsWith("MPREb_") -> BrowseType.ALBUM
            browseId.startsWith("VL") || browseId.startsWith("PL") || browseId.startsWith("RD") -> BrowseType.PLAYLIST
            else -> return null
        }
        val cleanId = browseId.removePrefix("VL")
        val title = extractRunsText(renderer.optJSONObject("title"))?.takeIf { it.isNotBlank() } ?: return null
        val subtitle = extractRunsText(renderer.optJSONObject("subtitle")) ?: when (detectedType) {
            BrowseType.ARTIST -> "Artist"
            BrowseType.ALBUM -> "Album"
            BrowseType.PLAYLIST -> "YouTube Music Playlist"
        }
        val url = when (detectedType) {
            BrowseType.ARTIST -> "https://music.youtube.com/channel/$cleanId"
            BrowseType.ALBUM -> "https://music.youtube.com/browse/$cleanId"
            BrowseType.PLAYLIST -> "https://music.youtube.com/playlist?list=$cleanId"
        }
        return BrowseItem(
            id = cleanId,
            title = title,
            subtitle = subtitle,
            artworkUrl = extractThumbUrl(renderer.optJSONObject("thumbnailRenderer")),
            type = detectedType,
            url = url,
        )
    }

    private fun findContinuation(node: Any?): String? {
        when (node) {
            is JSONObject -> {
                node.optJSONObject("nextContinuationData")?.optString("continuation")?.takeIf { it.isNotBlank() }?.let { return it }
                val keys = node.keys()
                while (keys.hasNext()) {
                    findContinuation(node.opt(keys.next()))?.let { return it }
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    findContinuation(node.opt(i))?.let { return it }
                }
            }
        }
        return null
    }

    private fun extractThumbUrl(thumbWrapper: JSONObject?): String? {
        val arr = thumbWrapper?.optJSONObject("musicThumbnailRenderer")
            ?.optJSONObject("thumbnail")
            ?.optJSONArray("thumbnails")
            ?: return null
        if (arr.length() == 0) return null
        return arr.optJSONObject(arr.length() - 1)?.optString("url")
            ?.replace("=w60-h60", "=w544-h544")
            ?.replace("=w120-h120", "=w544-h544")
    }

    private fun extractRunsText(obj: JSONObject?): String? {
        val runs = obj?.optJSONArray("runs") ?: return obj?.optString("simpleText")?.takeIf { it.isNotBlank() }
        val sb = StringBuilder()
        for (i in 0 until runs.length()) {
            sb.append(runs.optJSONObject(i)?.optString("text").orEmpty())
        }
        return sb.toString().trim().takeIf { it.isNotBlank() }
    }

    private fun urlEnc(value: String): String = URLEncoder.encode(value, "UTF-8")

    companion object {
        private const val WEB_UA =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
        private val CLIENT_VER_REGEX = Regex(""""INNERTUBE_CLIENT_VERSION"\s*:\s*"([^"]+)"""")
        private val VISITOR_REGEX = Regex(""""VISITOR_DATA"\s*:\s*"([^"]+)"""")
        private val DATASYNC_REGEX = Regex(""""DATASYNC_ID"\s*:\s*"([^"]+)"""")
        private val PAGE_ID_REGEX = Regex(""""DELEGATED_SESSION_ID"\s*:\s*"([^"]+)"""")
    }
}
