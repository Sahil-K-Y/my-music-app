package com.ankush.spotify.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ankush.spotify.SpotifyApp
import com.ankush.spotify.core.data.SettingsSnapshot
import com.ankush.spotify.core.model.AccountChannel
import com.ankush.spotify.core.model.ArtistDetail
import com.ankush.spotify.core.model.AudioQuality
import com.ankush.spotify.core.model.BrowseCard
import com.ankush.spotify.core.model.HomeChip
import com.ankush.spotify.core.model.HomeShelf
import com.ankush.spotify.core.model.ItemKind
import com.ankush.spotify.core.model.LibrarySort
import com.ankush.spotify.core.model.LyricsData
import com.ankush.spotify.core.model.PlaylistDetail
import com.ankush.spotify.core.model.SearchEntry
import com.ankush.spotify.core.model.SearchFilter
import com.ankush.spotify.core.model.SpotifyPlaylist
import com.ankush.spotify.core.model.SpotifyTrack
import com.ankush.spotify.core.model.Track
import com.ankush.spotify.core.playback.PlayerState
import com.ankush.spotify.core.spotify.SpotifyClient
import com.ankush.spotify.core.spotify.SpotifySessionState
import com.ankush.spotify.core.ytmusic.YtCapturedSession
import com.ankush.spotify.core.ytmusic.YtSessionSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.net.URI

enum class AppTab { HOME, SEARCH, LIBRARY }

sealed interface DetailRoute {
    data class RemotePlaylist(val browseId: String, val kind: ItemKind, val titleHint: String, val artworkHint: String?) : DetailRoute
    data class LocalPlaylist(val localId: Long, val titleHint: String) : DetailRoute
    data class Artist(val channelId: String, val nameHint: String, val artworkHint: String?) : DetailRoute
    data object LikedSongs : DetailRoute
    data object Downloads : DetailRoute
    data object History : DetailRoute
    data class SpotifyList(val playlist: SpotifyPlaylist) : DetailRoute
}

data class HomeUiState(
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val chips: List<HomeChip> = emptyList(),
    val selectedChip: String? = null,
    val shelves: List<HomeShelf> = emptyList(),
    val quickPicks: List<BrowseCard> = emptyList(),
    val error: String? = null,
)

data class SearchUiState(
    val query: String = "",
    val filter: SearchFilter = SearchFilter.ALL,
    val loading: Boolean = false,
    val suggestions: List<String> = emptyList(),
    val results: List<SearchEntry> = emptyList(),
    val continuation: String? = null,
    val history: List<String> = emptyList(),
    val detectedUrl: String? = null,
)

data class LibraryUiState(
    val likedTracks: List<Track> = emptyList(),
    val localPlaylists: List<BrowseCard> = emptyList(),
    val savedCards: List<BrowseCard> = emptyList(),
    val downloads: List<Track> = emptyList(),
    val history: List<Track> = emptyList(),
    val spotifyPlaylists: List<SpotifyPlaylist> = emptyList(),
    val spotifyLoading: Boolean = false,
    val selectedFilter: String = "All",
    val sort: LibrarySort = LibrarySort.RECENTS,
    val syncing: Boolean = false,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as SpotifyApp

    val playerState: StateFlow<PlayerState> = app.playerController.state
    val settingsState: StateFlow<SettingsSnapshot> = app.settings.state
    val ytState: StateFlow<YtSessionSnapshot> = app.ytSession.state
    val spotifyState: StateFlow<SpotifySessionState> = app.spotifyAuth.state
    val activeDownloads: StateFlow<Set<String>> = app.offlineDownloader.activeIds

    private val _tab = MutableStateFlow(AppTab.HOME)
    val tab: StateFlow<AppTab> = _tab.asStateFlow()

    private val _backStack = MutableStateFlow<List<DetailRoute>>(emptyList())
    val backStack: StateFlow<List<DetailRoute>> = _backStack.asStateFlow()

    private val _home = MutableStateFlow(HomeUiState())
    val home: StateFlow<HomeUiState> = _home.asStateFlow()

    private val _search = MutableStateFlow(SearchUiState())
    val search: StateFlow<SearchUiState> = _search.asStateFlow()

    private val _library = MutableStateFlow(LibraryUiState())
    val library: StateFlow<LibraryUiState> = _library.asStateFlow()

    private val _likedIds = MutableStateFlow<Set<String>>(emptySet())
    val likedIds: StateFlow<Set<String>> = _likedIds.asStateFlow()

    private val _playlistDetail = MutableStateFlow<PlaylistDetail?>(null)
    val playlistDetail: StateFlow<PlaylistDetail?> = _playlistDetail.asStateFlow()

    private val _artistDetail = MutableStateFlow<ArtistDetail?>(null)
    val artistDetail: StateFlow<ArtistDetail?> = _artistDetail.asStateFlow()

    private val _detailLoading = MutableStateFlow(false)
    val detailLoading: StateFlow<Boolean> = _detailLoading.asStateFlow()

    private val _detailError = MutableStateFlow<String?>(null)
    val detailError: StateFlow<String?> = _detailError.asStateFlow()

    private val _lyrics = MutableStateFlow<LyricsData?>(null)
    val lyrics: StateFlow<LyricsData?> = _lyrics.asStateFlow()

    private val _lyricsLoading = MutableStateFlow(false)
    val lyricsLoading: StateFlow<Boolean> = _lyricsLoading.asStateFlow()

    private val _channels = MutableStateFlow<List<AccountChannel>>(emptyList())
    val channels: StateFlow<List<AccountChannel>> = _channels.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val _spotifyTrackCache = mutableMapOf<String, List<SpotifyTrack>>()
    private var lastLyricsTrackId: String? = null
    private var searchDebounceJob: Job? = null
    private var searchJob: Job? = null

    init {
        reloadLocalLibrary()
        loadHome(null)
        viewModelScope.launch {
            if (app.ytSession.isSignedIn) syncYouTubeAccount(silent = true)
            if (app.spotifyAuth.isConnected) refreshSpotifyLibrary(silent = true)
        }
        viewModelScope.launch {
            playerState.collect { st ->
                val track = st.currentTrack
                if (track != null && track.id != lastLyricsTrackId) {
                    lastLyricsTrackId = track.id
                    loadLyrics(track)
                }
            }
        }
    }

    // ---- Navigation ---------------------------------------------------------

    fun selectTab(tab: AppTab) {
        _tab.value = tab
        if (tab == AppTab.SEARCH && _search.value.history.isEmpty()) {
            viewModelScope.launch(Dispatchers.IO) {
                _search.update { it.copy(history = app.db.getSearchHistory()) }
            }
        }
    }

    fun openRoute(route: DetailRoute) {
        _backStack.update { it + route }
        loadDetail(route)
    }

    fun popRoute(): Boolean {
        val current = _backStack.value
        if (current.isEmpty()) return false
        val next = current.dropLast(1)
        _backStack.value = next
        next.lastOrNull()?.let(::loadDetail)
        return true
    }

    fun openCard(card: BrowseCard) {
        when (card.kind) {
            ItemKind.ARTIST -> openRoute(DetailRoute.Artist(card.id, card.title, card.artworkUrl))
            ItemKind.ALBUM -> openRoute(DetailRoute.RemotePlaylist(card.id, ItemKind.ALBUM, card.title, card.artworkUrl))
            ItemKind.PLAYLIST -> openRoute(DetailRoute.RemotePlaylist(card.id, ItemKind.PLAYLIST, card.title, card.artworkUrl))
            ItemKind.LOCAL_PLAYLIST -> {
                val id = card.id.removePrefix("local:").toLongOrNull() ?: return
                openRoute(DetailRoute.LocalPlaylist(id, card.title))
            }
            ItemKind.LIKED_SONGS -> openRoute(DetailRoute.LikedSongs)
            ItemKind.DOWNLOADS -> openRoute(DetailRoute.Downloads)
            ItemKind.HISTORY -> openRoute(DetailRoute.History)
            ItemKind.SPOTIFY_PLAYLIST -> openRoute(
                DetailRoute.SpotifyList(
                    SpotifyPlaylist(card.id, card.title, card.owner, card.artworkUrl),
                ),
            )
            ItemKind.SPOTIFY_LIKED -> openRoute(
                DetailRoute.SpotifyList(
                    SpotifyPlaylist(SpotifyClient.LIKED_ID, "Liked Songs", "Spotify", SpotifyClient.LIKED_COVER, isLikedCollection = true),
                ),
            )
            ItemKind.SONG -> Unit
        }
    }

    // ---- Home ---------------------------------------------------------------

    fun loadHome(params: String?, isRefresh: Boolean = false) {
        viewModelScope.launch {
            _home.update {
                it.copy(
                    loading = !isRefresh && it.shelves.isEmpty(),
                    refreshing = isRefresh,
                    selectedChip = params,
                    error = null,
                )
            }
            runCatching { app.ytEngine.fetchHome(params) }
                .onSuccess { feed ->
                    val picks = buildQuickPicks(feed.shelves)
                    _home.update {
                        it.copy(
                            loading = false,
                            refreshing = false,
                            chips = if (params == null && feed.chips.isNotEmpty()) feed.chips else it.chips,
                            shelves = feed.shelves,
                            quickPicks = picks,
                            error = null,
                        )
                    }
                }
                .onFailure { err ->
                    _home.update {
                        it.copy(
                            loading = false,
                            refreshing = false,
                            error = err.message ?: "Could not load YouTube Music home",
                        )
                    }
                }
        }
    }

    private fun buildQuickPicks(shelves: List<HomeShelf>): List<BrowseCard> {
        val out = mutableListOf<BrowseCard>()
        val lib = _library.value
        if (lib.likedTracks.isNotEmpty()) {
            out += BrowseCard("liked", "Liked Songs", "${lib.likedTracks.size} songs", null, ItemKind.LIKED_SONGS)
        }
        shelves.flatMap { it.cards }.distinctBy { it.id }.take(8 - out.size).forEach { out += it }
        if (out.size < 6) {
            shelves.flatMap { it.tracks }.distinctBy { it.id }.take(8 - out.size).forEach {
                out += BrowseCard(it.id, it.title, it.artist, it.displayArtwork, ItemKind.SONG)
            }
        }
        return out.take(8)
    }

    // ---- Search -------------------------------------------------------------

    fun onSearchQueryChange(raw: String) {
        val url = extractSupportedUrl(raw)
        _search.update { it.copy(query = raw, detectedUrl = url) }
        searchDebounceJob?.cancel()
        if (raw.isBlank()) {
            _search.update { it.copy(suggestions = emptyList(), results = emptyList(), continuation = null, loading = false) }
            return
        }
        searchDebounceJob = viewModelScope.launch {
            delay(260L)
            val sugg = app.ytEngine.fetchSearchSuggestions(raw)
            _search.update { it.copy(suggestions = sugg) }
            if (url == null && raw.trim().length >= 2) {
                executeSearch(raw.trim(), _search.value.filter, saveHistory = false)
            }
        }
    }

    fun submitSearch(query: String = _search.value.query) {
        val clean = query.trim()
        if (clean.isEmpty()) return
        val url = extractSupportedUrl(clean)
        if (url != null) {
            openExternalUrl(url)
            return
        }
        _search.update { it.copy(query = clean, suggestions = emptyList(), detectedUrl = null) }
        executeSearch(clean, _search.value.filter, saveHistory = true)
    }

    fun selectSearchFilter(filter: SearchFilter) {
        _search.update { it.copy(filter = filter) }
        val q = _search.value.query.trim()
        if (q.isNotEmpty() && extractSupportedUrl(q) == null) {
            executeSearch(q, filter, saveHistory = false)
        }
    }

    fun removeSearchHistory(q: String) {
        viewModelScope.launch(Dispatchers.IO) {
            app.db.removeSearchQuery(q)
            _search.update { it.copy(history = app.db.getSearchHistory()) }
        }
    }

    fun clearSearchHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            app.db.clearSearchHistory()
            _search.update { it.copy(history = emptyList()) }
        }
    }

    private fun executeSearch(query: String, filter: SearchFilter, saveHistory: Boolean) {
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            _search.update { it.copy(loading = true) }
            if (saveHistory) {
                withContext(Dispatchers.IO) { app.db.addSearchQuery(query) }
                _search.update { it.copy(history = withContext(Dispatchers.IO) { app.db.getSearchHistory() }) }
            }
            runCatching { app.ytEngine.search(query, filter) }
                .onSuccess { (entries, cont) ->
                    _search.update { it.copy(loading = false, results = entries, continuation = cont) }
                }
                .onFailure {
                    _search.update { it.copy(loading = false) }
                    toast(it.message ?: "Search failed")
                }
        }
    }

    fun loadMoreSearch() {
        val cont = _search.value.continuation ?: return
        if (_search.value.loading) return
        viewModelScope.launch {
            _search.update { it.copy(loading = true) }
            runCatching { app.ytEngine.searchContinuation(cont, _search.value.filter == SearchFilter.VIDEOS) }
                .onSuccess { (more, nextCont) ->
                    _search.update { it.copy(loading = false, results = it.results + more, continuation = nextCont) }
                }
                .onFailure { _search.update { it.copy(loading = false) } }
        }
    }

    // ---- Detail Loading -----------------------------------------------------

    private fun loadDetail(route: DetailRoute) {
        _detailError.value = null
        when (route) {
            DetailRoute.LikedSongs -> {
                val tracks = _library.value.likedTracks
                _playlistDetail.value = PlaylistDetail("liked", "Liked Songs", "${tracks.size} songs", kind = ItemKind.LIKED_SONGS, tracks = tracks)
                _detailLoading.value = false
            }
            DetailRoute.Downloads -> {
                val tracks = _library.value.downloads
                _playlistDetail.value = PlaylistDetail("downloads", "Downloads", "${tracks.size} offline songs", kind = ItemKind.DOWNLOADS, tracks = tracks)
                _detailLoading.value = false
            }
            DetailRoute.History -> {
                _detailLoading.value = true
                viewModelScope.launch {
                    val local = withContext(Dispatchers.IO) { app.db.getHistory(60) }
                    val remote = if (app.ytSession.isSignedIn) {
                        runCatching { app.ytEngine.fetchHistory(2) }.getOrDefault(emptyList())
                    } else emptyList()
                    val merged = (remote + local).distinctBy { it.id }
                    _playlistDetail.value = PlaylistDetail("history", "Recently Played", "${merged.size} songs", kind = ItemKind.HISTORY, tracks = merged)
                    _detailLoading.value = false
                }
            }
            is DetailRoute.LocalPlaylist -> {
                val tracks = app.db.getPlaylistTracks(route.localId)
                val card = _library.value.localPlaylists.firstOrNull { it.id == "local:${route.localId}" }
                _playlistDetail.value = PlaylistDetail(
                    id = "local:${route.localId}",
                    title = card?.title ?: route.titleHint,
                    subtitle = "Playlist • ${tracks.size} songs",
                    artworkUrl = card?.artworkUrl ?: tracks.firstOrNull()?.displayArtwork,
                    tracks = tracks,
                    kind = ItemKind.LOCAL_PLAYLIST,
                    isEditable = true,
                    remotePlaylistId = app.db.getRemotePlaylistId(route.localId),
                )
                _detailLoading.value = false
            }
            is DetailRoute.RemotePlaylist -> {
                _detailLoading.value = true
                _playlistDetail.value = PlaylistDetail(route.browseId, route.titleHint, artworkUrl = route.artworkHint, kind = route.kind)
                viewModelScope.launch {
                    runCatching { app.ytEngine.fetchPlaylistOrAlbum(route.browseId, route.kind) }
                        .onSuccess { detail ->
                            val isSaved = _library.value.savedCards.any { it.id == route.browseId || it.id == detail.id }
                            _playlistDetail.value = detail.copy(isSaved = isSaved)
                            _detailLoading.value = false
                        }
                        .onFailure {
                            _detailError.value = it.message ?: "Failed to load"
                            _detailLoading.value = false
                        }
                }
            }
            is DetailRoute.Artist -> {
                _detailLoading.value = true
                _artistDetail.value = ArtistDetail(route.channelId, route.nameHint, artworkUrl = route.artworkHint)
                viewModelScope.launch {
                    runCatching { app.ytEngine.fetchArtist(route.channelId) }
                        .onSuccess {
                            _artistDetail.value = it
                            _detailLoading.value = false
                        }
                        .onFailure {
                            _detailError.value = it.message ?: "Failed to load artist"
                            _detailLoading.value = false
                        }
                }
            }
            is DetailRoute.SpotifyList -> {
                _detailLoading.value = true
                _playlistDetail.value = PlaylistDetail(
                    id = "sp:${route.playlist.id}",
                    title = route.playlist.name,
                    subtitle = route.playlist.owner ?: "Spotify",
                    artworkUrl = route.playlist.imageUrl,
                    kind = if (route.playlist.isLikedCollection) ItemKind.SPOTIFY_LIKED else ItemKind.SPOTIFY_PLAYLIST,
                )
                viewModelScope.launch {
                    runCatching {
                        app.spotifyClient.fetchPlaylistTracks(route.playlist.id) { partial ->
                            _spotifyTrackCache[route.playlist.id] = partial
                            val preview = partial.map(::spotifyTrackAsPreview)
                            _playlistDetail.update {
                                it?.copy(
                                    tracks = preview,
                                    subtitle = "Spotify • ${preview.size} songs (plays ad-free via YouTube Music)",
                                )
                            }
                        }
                    }.onSuccess { full ->
                        _spotifyTrackCache[route.playlist.id] = full
                        val preview = full.map(::spotifyTrackAsPreview)
                        _playlistDetail.update {
                            it?.copy(
                                tracks = preview,
                                subtitle = "Spotify • ${preview.size} songs (plays ad-free via YouTube Music)",
                            )
                        }
                        _detailLoading.value = false
                    }.onFailure { err ->
                        _detailError.value = err.message ?: "Could not load Spotify playlist"
                        _detailLoading.value = false
                    }
                }
            }
        }
    }

    private fun spotifyTrackAsPreview(t: SpotifyTrack): Track = Track(
        id = "sp:${t.id}",
        title = t.title,
        artist = t.artist,
        album = t.album,
        durationMs = t.durationMs,
        artworkUrl = t.imageUrl,
    )

    // ---- Playback & Spotify track matching ---------------------------------

    fun playTrack(track: Track, context: List<Track> = listOf(track)) {
        if (track.id.startsWith("sp:")) {
            playSpotifyTrack(track, context)
            return
        }
        val cleanList = context.filterNot { it.id.startsWith("sp:") }.ifEmpty { listOf(track) }
        val idx = cleanList.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        app.playerController.playTracks(cleanList, idx)
    }

    private fun playSpotifyTrack(track: Track, context: List<Track>) {
        viewModelScope.launch {
            toast("Matching \"${track.title}\" on YouTube Music…")
            val sp = SpotifyTrack(
                id = track.id.removePrefix("sp:"),
                title = track.title,
                artist = track.artist,
                album = track.album,
                durationMs = track.durationMs,
                imageUrl = track.artworkUrl,
            )
            val matched = app.spotifyMatcher.match(sp)
            if (matched == null) {
                toast("Could not find a match on YouTube Music")
                return@launch
            }
            app.playerController.playTracks(listOf(matched), 0)
            // Resolve next few tracks from the Spotify playlist in the background.
            val startIdx = context.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
            val upcoming = context.drop(startIdx + 1).take(12).filter { it.id.startsWith("sp:") }
            if (upcoming.isNotEmpty()) {
                val sem = Semaphore(2)
                val resolvedNext = coroutineScope {
                    upcoming.map { t ->
                        async {
                            sem.withPermit {
                                app.spotifyMatcher.match(
                                    SpotifyTrack(t.id.removePrefix("sp:"), t.title, t.artist, t.album, t.durationMs, t.artworkUrl),
                                )
                            }
                        }
                    }.awaitAll().filterNotNull()
                }
                app.playerController.appendToQueue(resolvedNext)
            }
        }
    }

    fun startRadio(track: Track) {
        viewModelScope.launch {
            val real = if (track.id.startsWith("sp:")) {
                app.spotifyMatcher.match(SpotifyTrack(track.id.removePrefix("sp:"), track.title, track.artist, track.album, track.durationMs, track.artworkUrl))
                    ?: return@launch toast("Could not start radio")
            } else track
            toast("Starting radio…")
            val radio = app.ytEngine.fetchWatchRadio(real.id)
            if (radio.isEmpty()) app.playerController.playTracks(listOf(real), 0)
            else app.playerController.playTracks(radio, 0)
        }
    }

    fun playAllSpotifyImported(title: String, tracks: List<SpotifyTrack>) {
        if (tracks.isEmpty()) return
        viewModelScope.launch {
            toast("Matching ${tracks.size.coerceAtMost(60)} Spotify tracks on YouTube Music…")
            val sem = Semaphore(3)
            val matched = coroutineScope {
                tracks.take(60).map { t ->
                    async { sem.withPermit { app.spotifyMatcher.match(t) } }
                }.awaitAll().filterNotNull()
            }
            if (matched.isEmpty()) {
                toast("No matches found on YouTube Music")
                return@launch
            }
            val localId = withContext(Dispatchers.IO) {
                val id = app.db.createPlaylist(title, artworkUrl = matched.firstOrNull()?.displayArtwork)
                matched.forEach { app.db.addTrackToPlaylist(id, it) }
                id
            }
            reloadLocalLibrary()
            toast("Imported ${matched.size} songs to \"$title\"")
            openRoute(DetailRoute.LocalPlaylist(localId, title))
        }
    }

    // ---- External Links (YouTube & Spotify) --------------------------------

    fun openExternalUrl(rawInput: String) {
        val url = extractSupportedUrl(rawInput) ?: rawInput.trim()
        if (SpotifyClient.isSpotifyUrl(url)) {
            viewModelScope.launch {
                toast("Loading Spotify link…")
                runCatching { app.spotifyClient.fetchPublicEmbedLink(url) }
                    .onSuccess { embed ->
                        if (embed.tracks.size == 1) {
                            val match = app.spotifyMatcher.match(embed.tracks.first())
                            if (match != null) {
                                app.playerController.playTracks(listOf(match), 0)
                                toast("Playing \"${match.title}\" ad-free")
                            } else toast("No YouTube Music match found")
                        } else {
                            playAllSpotifyImported(embed.title, embed.tracks)
                        }
                    }
                    .onFailure { toast(it.message ?: "Failed to load Spotify link") }
            }
            return
        }

        val listId = extractYouTubePlaylistId(url)
        val videoId = extractYouTubeVideoId(url)
        if (listId != null && videoId == null) {
            openRoute(DetailRoute.RemotePlaylist("VL$listId", ItemKind.PLAYLIST, "YouTube Playlist", null))
        } else if (videoId != null) {
            viewModelScope.launch {
                toast("Opening YouTube Music track…")
                val queue = app.ytEngine.fetchWatchRadio(videoId)
                if (queue.isNotEmpty()) {
                    val idx = queue.indexOfFirst { it.id == videoId }.coerceAtLeast(0)
                    app.playerController.playTracks(queue, idx)
                } else {
                    app.playerController.playTracks(
                        listOf(Track(id = videoId, title = "YouTube Track", artist = "YouTube Music")),
                        0,
                    )
                }
            }
        } else {
            toast("Paste a valid YouTube, YouTube Music, or Spotify link")
        }
    }

    // ---- Likes, Playlists, Follows, Downloads -------------------------------

    fun toggleLike(track: Track) {
        if (track.id.startsWith("sp:")) {
            viewModelScope.launch {
                val match = app.spotifyMatcher.match(SpotifyTrack(track.id.removePrefix("sp:"), track.title, track.artist, track.album, track.durationMs, track.artworkUrl))
                    ?: return@launch toast("Could not match song")
                toggleLike(match)
            }
            return
        }
        val currentlyLiked = track.id in _likedIds.value
        val next = !currentlyLiked
        viewModelScope.launch {
            withContext(Dispatchers.IO) { app.db.setLiked(track, next) }
            reloadLocalLibrary()
            if (app.ytSession.isSignedIn) {
                runCatching { app.ytEngine.setLiked(track.id, next) }
                    .onFailure { toast("Saved locally; YT sync failed: ${it.message}") }
            }
            toast(if (next) "Added to Liked Songs" else "Removed from Liked Songs")
        }
    }

    fun ensureLiked(track: Track) {
        if (track.id !in _likedIds.value) toggleLike(track)
    }

    fun createPlaylist(name: String, seedTrack: Track? = null) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val remoteId = if (app.ytSession.isSignedIn) {
                runCatching {
                    app.ytEngine.createPlaylist(clean, videoIds = listOfNotNull(seedTrack?.id?.takeUnless { it.startsWith("sp:") }))
                }.getOrNull()
            } else null
            val localId = withContext(Dispatchers.IO) {
                val id = app.db.createPlaylist(clean, remoteId = remoteId, artworkUrl = seedTrack?.displayArtwork)
                if (seedTrack != null && !seedTrack.id.startsWith("sp:")) {
                    app.db.addTrackToPlaylist(id, seedTrack)
                }
                id
            }
            reloadLocalLibrary()
            toast(if (remoteId != null) "Created & synced \"$clean\"" else "Created \"$clean\"")
            if (_tab.value == AppTab.LIBRARY) openRoute(DetailRoute.LocalPlaylist(localId, clean))
        }
    }

    fun renamePlaylist(localId: Long, newName: String) {
        val clean = newName.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val remoteId = withContext(Dispatchers.IO) {
                app.db.renamePlaylist(localId, clean)
                app.db.getRemotePlaylistId(localId)
            }
            if (remoteId != null && app.ytSession.isSignedIn) {
                runCatching { app.ytEngine.renamePlaylist(remoteId, clean) }
                    .onFailure { toast("Renamed locally; YT sync failed") }
            }
            reloadLocalLibrary()
            _playlistDetail.update { it?.copy(title = clean) }
            toast("Renamed to \"$clean\"")
        }
    }

    fun deletePlaylist(localId: Long) {
        viewModelScope.launch {
            val remoteId = withContext(Dispatchers.IO) {
                val r = app.db.getRemotePlaylistId(localId)
                app.db.deletePlaylist(localId)
                r
            }
            if (remoteId != null && app.ytSession.isSignedIn) {
                runCatching { app.ytEngine.deletePlaylist(remoteId) }
            }
            reloadLocalLibrary()
            popRoute()
            toast("Playlist deleted")
        }
    }

    fun addTrackToPlaylist(localId: Long, track: Track) {
        viewModelScope.launch {
            val resolved = if (track.id.startsWith("sp:")) {
                app.spotifyMatcher.match(SpotifyTrack(track.id.removePrefix("sp:"), track.title, track.artist, track.album, track.durationMs, track.artworkUrl))
                    ?: return@launch toast("Could not match song")
            } else track
            val remoteId = withContext(Dispatchers.IO) { app.db.getRemotePlaylistId(localId) }
            val setId = if (remoteId != null && app.ytSession.isSignedIn) {
                runCatching { app.ytEngine.addSongsToPlaylist(remoteId, listOf(resolved.id))[resolved.id] }.getOrNull()
            } else null
            withContext(Dispatchers.IO) { app.db.addTrackToPlaylist(localId, resolved, setId) }
            reloadLocalLibrary()
            toast("Added to playlist")
        }
    }

    fun removeTrackFromPlaylist(localId: Long, track: Track) {
        viewModelScope.launch {
            val remoteId = withContext(Dispatchers.IO) { app.db.getRemotePlaylistId(localId) }
            withContext(Dispatchers.IO) { app.db.removeTrackFromPlaylist(localId, track.id) }
            if (remoteId != null && app.ytSession.isSignedIn) {
                runCatching { app.ytEngine.removeSongFromPlaylist(remoteId, track.id, track.setVideoId) }
            }
            reloadLocalLibrary()
            _playlistDetail.update { d -> d?.copy(tracks = d.tracks.filterNot { it.id == track.id }) }
            toast("Removed from playlist")
        }
    }

    fun toggleSaveRemotePlaylistOrAlbum(detail: PlaylistDetail) {
        val next = !detail.isSaved
        viewModelScope.launch {
            val card = BrowseCard(detail.id, detail.title, detail.subtitle, detail.artworkUrl, detail.kind, detail.remotePlaylistId)
            withContext(Dispatchers.IO) {
                if (next) app.db.upsertSavedCard(card) else app.db.deleteSavedCard(detail.id)
            }
            _playlistDetail.update { it?.copy(isSaved = next) }
            reloadLocalLibrary()
            val pid = detail.remotePlaylistId
            if (pid != null && app.ytSession.isSignedIn) {
                runCatching { app.ytEngine.setSavedPlaylistOrAlbum(pid, next) }
                    .onFailure { toast("Updated locally; YT sync failed") }
            }
            toast(if (next) "Saved to Library" else "Removed from Library")
        }
    }

    fun toggleArtistFollow(artist: ArtistDetail) {
        val next = !artist.isSubscribed
        viewModelScope.launch {
            val card = BrowseCard(artist.id, artist.name, "Artist", artist.artworkUrl, ItemKind.ARTIST)
            withContext(Dispatchers.IO) {
                if (next) app.db.upsertSavedCard(card) else app.db.deleteSavedCard(artist.id)
            }
            _artistDetail.update { it?.copy(isSubscribed = next) }
            reloadLocalLibrary()
            if (app.ytSession.isSignedIn) {
                runCatching { app.ytEngine.setArtistSubscribed(artist.id, next) }
                    .onFailure { toast("Updated locally; YT sync failed") }
            }
            toast(if (next) "Following ${artist.name}" else "Unfollowed ${artist.name}")
        }
    }

    fun downloadTrack(track: Track) {
        if (track.id.startsWith("sp:")) return toast("Play or import this Spotify track first")
        viewModelScope.launch {
            toast("Downloading \"${track.title}\"…")
            app.offlineDownloader.download(track)
                .onSuccess {
                    reloadLocalLibrary()
                    toast("Downloaded \"${track.title}\"")
                }
                .onFailure { toast("Download failed: ${it.message}") }
        }
    }

    fun removeDownload(trackId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            app.offlineDownloader.remove(trackId)
            reloadLocalLibrary()
            toast("Removed download")
        }
    }

    fun clearAllDownloads() {
        viewModelScope.launch(Dispatchers.IO) {
            app.offlineDownloader.clearAll()
            reloadLocalLibrary()
            toast("Cleared all downloads")
        }
    }

    // ---- Library Filters & Sync --------------------------------------------

    fun setLibraryFilter(filter: String) {
        _library.update { it.copy(selectedFilter = filter) }
    }

    fun cycleLibrarySort() {
        val all = LibrarySort.entries
        val next = all[(all.indexOf(_library.value.sort) + 1) % all.size]
        _library.update { it.copy(sort = next) }
    }

    fun reloadLocalLibrary() {
        viewModelScope.launch(Dispatchers.IO) {
            val liked = app.db.getLikedTracks()
            val localP = app.db.getLocalPlaylists()
            val saved = app.db.getSavedCards()
            val dl = app.db.getDownloads()
            val hist = app.db.getHistory(40)
            _likedIds.value = liked.map { it.id }.toSet()
            _library.update {
                it.copy(
                    likedTracks = liked,
                    localPlaylists = localP,
                    savedCards = saved,
                    downloads = dl,
                    history = hist,
                )
            }
        }
    }

    // ---- YouTube Music Account ---------------------------------------------

    fun onYouTubeSignedIn(captured: YtCapturedSession) {
        app.ytSession.saveSession(captured)
        app.ytEngine.onSessionChanged()
        app.streamEngine.onAccountChanged()
        syncYouTubeAccount(silent = false)
        loadHome(null, isRefresh = true)
    }

    fun syncYouTubeAccount(silent: Boolean = false) {
        if (!app.ytSession.isSignedIn) {
            if (!silent) toast("Sign in to YouTube Music first")
            return
        }
        viewModelScope.launch {
            _library.update { it.copy(syncing = true) }
            runCatching { app.ytEngine.syncFullLibrary() }
                .onSuccess { sync ->
                    withContext(Dispatchers.IO) {
                        app.db.replaceLikedTracks(sync.likedTracks)
                        app.db.replaceSavedCards(ItemKind.PLAYLIST, sync.playlists)
                        app.db.replaceSavedCards(ItemKind.ALBUM, sync.albums)
                        app.db.replaceSavedCards(ItemKind.ARTIST, sync.artists)
                    }
                    reloadLocalLibrary()
                    _library.update { it.copy(syncing = false) }
                    if (!silent) toast("Synced ${sync.likedTracks.size} likes & ${sync.playlists.size} playlists")
                }
                .onFailure { err ->
                    app.ytSession.setError(err.message)
                    _library.update { it.copy(syncing = false) }
                    if (!silent) toast("YT sync failed: ${err.message}")
                }
        }
    }

    fun loadAccountChannels() {
        viewModelScope.launch {
            _channels.value = app.ytEngine.fetchChannels()
        }
    }

    fun selectBrandChannel(channel: AccountChannel) {
        app.ytSession.selectChannel(channel.name, channel.pageId, channel.dataSyncId, channel.authUser)
        app.ytEngine.onSessionChanged()
        app.streamEngine.onAccountChanged()
        syncYouTubeAccount(silent = false)
        loadHome(null, isRefresh = true)
        toast("Switched to ${channel.name}")
    }

    fun signOutYouTube() {
        app.ytSession.clear()
        app.ytEngine.onSessionChanged()
        app.streamEngine.onAccountChanged()
        _channels.value = emptyList()
        loadHome(null, isRefresh = true)
        toast("Signed out of YouTube Music")
    }

    // ---- Spotify Account ---------------------------------------------------

    fun onSpotifyTokenCaptured(spDc: String) {
        app.spotifyAuth.saveSpDc(spDc)
        app.spotifyTokens.invalidate()
        refreshSpotifyLibrary(silent = false)
    }

    fun refreshSpotifyLibrary(silent: Boolean = false) {
        if (!app.spotifyAuth.isConnected) return
        viewModelScope.launch {
            _library.update { it.copy(spotifyLoading = true) }
            runCatching { app.spotifyClient.fetchLibraryPlaylists() }
                .onSuccess { list ->
                    _library.update { it.copy(spotifyPlaylists = list, spotifyLoading = false) }
                    if (!silent) toast("Loaded ${list.size - 1} Spotify playlists + Liked Songs")
                }
                .onFailure { err ->
                    app.spotifyAuth.setError(err.message)
                    _library.update { it.copy(spotifyLoading = false) }
                    if (!silent) toast("Spotify sync failed: ${err.message}")
                }
        }
    }

    fun signOutSpotify() {
        app.spotifyAuth.clear()
        app.spotifyTokens.invalidate()
        _spotifyTrackCache.clear()
        _library.update { it.copy(spotifyPlaylists = emptyList()) }
        toast("Disconnected Spotify")
    }

    fun getSpotifyTracksFor(playlistId: String): List<SpotifyTrack> = _spotifyTrackCache[playlistId].orEmpty()

    // ---- Lyrics & Settings -------------------------------------------------

    private fun loadLyrics(track: Track) {
        if (track.id.startsWith("sp:")) return
        viewModelScope.launch {
            _lyricsLoading.value = true
            _lyrics.value = app.lyricsEngine.fetchLyrics(track)
            _lyricsLoading.value = false
        }
    }

    fun setQuality(q: AudioQuality) = app.settings.setQuality(q)
    fun setAutoPlay(enabled: Boolean) = app.settings.setAutoPlay(enabled)
    fun setPreferIpv4(enabled: Boolean) = app.settings.setPreferIpv4(enabled)
    fun setLoudnessBoost(mb: Int) = app.settings.setLoudnessBoostMb(mb)
    fun setEqEnabled(enabled: Boolean) = app.settings.setEqEnabled(enabled)
    fun setBassBoost(level: Int) = app.settings.setBassBoostLevel(level)
    fun setAodEnabled(enabled: Boolean) = app.settings.setAodEnabled(enabled)
    fun clearStreamCaches() {
        app.streamEngine.clearCaches()
        toast("Stream cache cleared")
    }

    fun toast(message: String) {
        _messages.tryEmit(message)
    }

    // ---- URL Helpers -------------------------------------------------------

    private fun extractSupportedUrl(text: String): String? {
        val m = Regex("""https?://\S+""").find(text) ?: return null
        val url = m.value.trimEnd('.', ',', ')')
        return if (url.contains("youtube.com", true) || url.contains("youtu.be", true) || SpotifyClient.isSpotifyUrl(url)) {
            url
        } else null
    }

    private fun extractYouTubeVideoId(url: String): String? {
        val uri = runCatching { URI(url) }.getOrNull() ?: return null
        val host = uri.host?.lowercase().orEmpty()
        if (host.contains("youtu.be")) {
            return uri.path?.trim('/')?.substringBefore('/')?.takeIf { it.length >= 10 }
        }
        val path = uri.path.orEmpty()
        if (path.startsWith("/shorts/")) {
            return path.removePrefix("/shorts/").substringBefore('/').takeIf { it.length >= 10 }
        }
        return uri.query?.split('&')?.firstOrNull { it.startsWith("v=") }?.removePrefix("v=")
            ?.takeIf { it.length >= 10 }
    }

    private fun extractYouTubePlaylistId(url: String): String? {
        val uri = runCatching { URI(url) }.getOrNull() ?: return null
        return uri.query?.split('&')?.firstOrNull { it.startsWith("list=") }?.removePrefix("list=")
            ?.takeIf { it.isNotBlank() }
    }
}
