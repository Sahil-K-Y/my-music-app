package com.ankush.spotify.ui

import android.app.Application
import android.content.ComponentName
import android.net.Uri
import android.os.Bundle
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.ankush.spotify.SpotifyApp
import com.ankush.spotify.model.ArtistPageData
import com.ankush.spotify.model.AudioQuality
import com.ankush.spotify.model.BrowseItem
import com.ankush.spotify.model.BrowseType
import com.ankush.spotify.model.DetailTarget
import com.ankush.spotify.model.EqPreset
import com.ankush.spotify.model.HomeShelf
import com.ankush.spotify.model.LyricsResult
import com.ankush.spotify.model.Playlist
import com.ankush.spotify.model.RepeatModeState
import com.ankush.spotify.model.RootTab
import com.ankush.spotify.model.SearchFilter
import com.ankush.spotify.model.SearchResult
import com.ankush.spotify.model.SleepTimerOption
import com.ankush.spotify.model.Song
import com.ankush.spotify.playback.PlaybackService
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as SpotifyApp
    private val db = app.database
    private val engine = app.engine
    private val lyricsRepo = app.lyrics
    val ytAuth = app.ytAuth
    val ytAccount = app.ytAccount
    val ytAccountState = ytAuth.state
    private val spotifyImport = app.spotifyImport
    val downloads = app.downloads
    val equalizer = app.equalizer
    val settings = app.settings

    private val _ytSyncing = MutableStateFlow(false)
    val ytSyncing: StateFlow<Boolean> = _ytSyncing.asStateFlow()

    private var controller: MediaController? = null
    private var songMap = mutableMapOf<String, Song>()

    // ---- Navigation ----
    private val _selectedTab = MutableStateFlow(RootTab.HOME)
    val selectedTab: StateFlow<RootTab> = _selectedTab.asStateFlow()

    private val _detailStack = MutableStateFlow<List<DetailTarget>>(emptyList())
    val detailStack: StateFlow<List<DetailTarget>> = _detailStack.asStateFlow()

    private val _detailSongs = MutableStateFlow<List<Song>>(emptyList())
    val detailSongs: StateFlow<List<Song>> = _detailSongs.asStateFlow()

    private val _artistPage = MutableStateFlow<ArtistPageData?>(null)
    val artistPage: StateFlow<ArtistPageData?> = _artistPage.asStateFlow()

    private val _detailLoading = MutableStateFlow(false)
    val detailLoading: StateFlow<Boolean> = _detailLoading.asStateFlow()

    private val _showPlayer = MutableStateFlow(false)
    val showPlayer: StateFlow<Boolean> = _showPlayer.asStateFlow()

    // ---- Home ----
    private val _homeChip = MutableStateFlow("All")
    val homeChip: StateFlow<String> = _homeChip.asStateFlow()

    private val _homeShelves = MutableStateFlow<List<HomeShelf>>(emptyList())
    val homeShelves: StateFlow<List<HomeShelf>> = _homeShelves.asStateFlow()

    private val _homeLoading = MutableStateFlow(false)
    val homeLoading: StateFlow<Boolean> = _homeLoading.asStateFlow()

    private val _homeError = MutableStateFlow<String?>(null)
    val homeError: StateFlow<String?> = _homeError.asStateFlow()

    // ---- Search ----
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchFilter = MutableStateFlow(SearchFilter.ALL)
    val searchFilter: StateFlow<SearchFilter> = _searchFilter.asStateFlow()

    private val _searchResults = MutableStateFlow<List<SearchResult>>(emptyList())
    val searchResults: StateFlow<List<SearchResult>> = _searchResults.asStateFlow()

    private val _searchLoading = MutableStateFlow(false)
    val searchLoading: StateFlow<Boolean> = _searchLoading.asStateFlow()

    private val _searchSuggestions = MutableStateFlow<List<String>>(emptyList())
    val searchSuggestions: StateFlow<List<String>> = _searchSuggestions.asStateFlow()

    private val _recentSearches = MutableStateFlow<List<String>>(emptyList())
    val recentSearches: StateFlow<List<String>> = _recentSearches.asStateFlow()

    // ---- Library ----
    private val _likedSongs = MutableStateFlow<List<Song>>(emptyList())
    val likedSongs: StateFlow<List<Song>> = _likedSongs.asStateFlow()

    private val _likedIds = MutableStateFlow<Set<String>>(emptySet())
    val likedIds: StateFlow<Set<String>> = _likedIds.asStateFlow()

    private val _playlists = MutableStateFlow<List<Playlist>>(emptyList())
    val playlists: StateFlow<List<Playlist>> = _playlists.asStateFlow()

    private val _downloadedSongs = MutableStateFlow<List<Song>>(emptyList())
    val downloadedSongs: StateFlow<List<Song>> = _downloadedSongs.asStateFlow()

    private val _localSongs = MutableStateFlow<List<Song>>(emptyList())
    val localSongs: StateFlow<List<Song>> = _localSongs.asStateFlow()

    private val _history = MutableStateFlow<List<Song>>(emptyList())
    val history: StateFlow<List<Song>> = _history.asStateFlow()

    private val _savedCollections = MutableStateFlow<List<BrowseItem>>(emptyList())
    val savedCollections: StateFlow<List<BrowseItem>> = _savedCollections.asStateFlow()

    // ---- Playback ----
    private val _currentSong = MutableStateFlow<Song?>(null)
    val currentSong: StateFlow<Song?> = _currentSong.asStateFlow()

    private val _currentArtistCard = MutableStateFlow<BrowseItem?>(null)
    val currentArtistCard: StateFlow<BrowseItem?> = _currentArtistCard.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _isBuffering = MutableStateFlow(false)
    val isBuffering: StateFlow<Boolean> = _isBuffering.asStateFlow()

    private val _positionMs = MutableStateFlow(0L)
    val positionMs: StateFlow<Long> = _positionMs.asStateFlow()

    private val _durationMs = MutableStateFlow(0L)
    val durationMs: StateFlow<Long> = _durationMs.asStateFlow()

    private val _queue = MutableStateFlow<List<Song>>(emptyList())
    val queue: StateFlow<List<Song>> = _queue.asStateFlow()

    private val _queueIndex = MutableStateFlow(0)
    val queueIndex: StateFlow<Int> = _queueIndex.asStateFlow()

    private val _shuffleEnabled = MutableStateFlow(false)
    val shuffleEnabled: StateFlow<Boolean> = _shuffleEnabled.asStateFlow()

    private val _repeatMode = MutableStateFlow(RepeatModeState.OFF)
    val repeatMode: StateFlow<RepeatModeState> = _repeatMode.asStateFlow()

    // ---- Lyrics ----
    private val _lyrics = MutableStateFlow<LyricsResult?>(null)
    val lyrics: StateFlow<LyricsResult?> = _lyrics.asStateFlow()

    private val _lyricsLoading = MutableStateFlow(false)
    val lyricsLoading: StateFlow<Boolean> = _lyricsLoading.asStateFlow()

    // ---- Sleep Timer ----
    private val _sleepEndMs = MutableStateFlow<Long?>(null)
    val sleepEndMs: StateFlow<Long?> = _sleepEndMs.asStateFlow()

    private val _sleepRemainingText = MutableStateFlow<String?>(null)
    val sleepRemainingText: StateFlow<String?> = _sleepRemainingText.asStateFlow()

    // ---- Notices ----
    private val _notice = MutableStateFlow<String?>(null)
    val notice: StateFlow<String?> = _notice.asStateFlow()

    private var suggestionJob: Job? = null
    private var lyricsJob: Job? = null
    private var artistLookupJob: Job? = null
    private var autoplayJob: Job? = null
    private val homeCache = mutableMapOf<String, List<HomeShelf>>()

    init {
        refreshLibraryState()
        loadHome("All", force = false)
        connectMediaController()
        startTicker()
        if (ytAuth.isSignedIn) {
            syncYouTubeAccount(showSuccessToast = false)
        }
    }

    private fun connectMediaController() {
        val token = SessionToken(app, ComponentName(app, PlaybackService::class.java))
        val future = MediaController.Builder(app, token).buildAsync()
        future.addListener(
            {
                runCatching {
                    val c = future.get()
                    controller = c
                    attachListener(c)
                    syncFromController(c)
                }
            },
            MoreExecutors.directExecutor(),
        )
    }

    private fun attachListener(c: MediaController) {
        c.addListener(
            object : Player.Listener {
                override fun onIsPlayingChanged(playing: Boolean) {
                    _isPlaying.value = playing
                }

                override fun onPlaybackStateChanged(state: Int) {
                    _isBuffering.value = state == Player.STATE_BUFFERING
                    if (state == Player.STATE_READY) {
                        val d = c.duration
                        if (d > 0) _durationMs.value = d
                    }
                    syncQueue(c)
                }

                override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                    val song = mediaItem?.let { songFromMediaItem(it) }
                    _currentSong.value = song
                    _positionMs.value = 0L
                    _durationMs.value = (c.duration.takeIf { it > 0 } ?: song?.durationMs ?: 0L)
                    syncQueue(c)
                    if (song != null) {
                        onTrackStarted(song)
                        maybeExtendQueue(c, song)
                    }
                }

                override fun onShuffleModeEnabledChanged(enabled: Boolean) {
                    _shuffleEnabled.value = enabled
                }

                override fun onRepeatModeChanged(mode: Int) {
                    _repeatMode.value = when (mode) {
                        Player.REPEAT_MODE_ALL -> RepeatModeState.ALL
                        Player.REPEAT_MODE_ONE -> RepeatModeState.ONE
                        else -> RepeatModeState.OFF
                    }
                }

                override fun onPlayerError(error: PlaybackException) {
                    showNotice("Could not play track — skipping")
                    if (c.hasNextMediaItem()) {
                        c.seekToNextMediaItem()
                        c.prepare()
                        c.play()
                    }
                }
            },
        )
    }

    private fun syncFromController(c: MediaController) {
        _isPlaying.value = c.isPlaying
        _isBuffering.value = c.playbackState == Player.STATE_BUFFERING
        _shuffleEnabled.value = c.shuffleModeEnabled
        _repeatMode.value = when (c.repeatMode) {
            Player.REPEAT_MODE_ALL -> RepeatModeState.ALL
            Player.REPEAT_MODE_ONE -> RepeatModeState.ONE
            else -> RepeatModeState.OFF
        }
        val item = c.currentMediaItem
        if (item != null) {
            val s = songFromMediaItem(item)
            _currentSong.value = s
            _durationMs.value = c.duration.takeIf { it > 0 } ?: s.durationMs
            _positionMs.value = c.currentPosition.coerceAtLeast(0L)
            fetchLyrics(s)
            lookupArtistPreview(s)
        }
        syncQueue(c)
    }

    private fun syncQueue(c: MediaController) {
        val list = ArrayList<Song>(c.mediaItemCount)
        for (i in 0 until c.mediaItemCount) {
            list += songFromMediaItem(c.getMediaItemAt(i))
        }
        _queue.value = list
        _queueIndex.value = c.currentMediaItemIndex.coerceAtLeast(0)
    }

    private fun startTicker() {
        viewModelScope.launch {
            while (true) {
                delay(280L)
                val c = controller
                if (c != null) {
                    _positionMs.value = c.currentPosition.coerceAtLeast(0L)
                    val d = c.duration
                    if (d > 0) _durationMs.value = d
                }
                val end = _sleepEndMs.value
                if (end != null) {
                    val left = end - System.currentTimeMillis()
                    if (left <= 0L) {
                        _sleepEndMs.value = null
                        _sleepRemainingText.value = null
                        controller?.pause()
                        showNotice("Sleep timer finished — paused playback")
                    } else {
                        val totalSec = left / 1000L
                        val min = totalSec / 60L
                        val sec = totalSec % 60L
                        _sleepRemainingText.value = "%d:%02d".format(min, sec)
                    }
                }
            }
        }
    }

    private fun onTrackStarted(song: Song) {
        viewModelScope.launch(Dispatchers.IO) {
            db.recordPlay(song)
            _history.value = db.getHistory()
        }
        fetchLyrics(song)
        lookupArtistPreview(song)
    }

    private fun lookupArtistPreview(song: Song) {
        artistLookupJob?.cancel()
        _currentArtistCard.value = null
        if (song.isLocal || song.artist.isBlank()) return
        artistLookupJob = viewModelScope.launch {
            _currentArtistCard.value = runCatching { engine.findArtistByName(song.artist) }.getOrNull()
        }
    }

    private fun fetchLyrics(song: Song) {
        lyricsJob?.cancel()
        _lyrics.value = null
        _lyricsLoading.value = true
        lyricsJob = viewModelScope.launch {
            val res = runCatching { lyricsRepo.fetchLyrics(song) }.getOrNull()
            _lyrics.value = res
            _lyricsLoading.value = false
        }
    }

    private fun maybeExtendQueue(c: MediaController, song: Song) {
        if (!settings.autoplay.value || song.isLocal) return
        val remaining = c.mediaItemCount - 1 - c.currentMediaItemIndex
        if (remaining >= 3) return
        autoplayJob?.cancel()
        autoplayJob = viewModelScope.launch {
            val existingIds = _queue.value.map { it.id }.toSet()
            val more = engine.getRelatedSongs(song, 10).filter { it.id !in existingIds }
            if (more.isNotEmpty()) {
                more.forEach { songMap[it.id] = it }
                c.addMediaItems(more.map(::toMediaItem))
                syncQueue(c)
            }
        }
    }

    // ---- Navigation ----
    fun selectTab(tab: RootTab) {
        _detailStack.value = emptyList()
        _artistPage.value = null
        _selectedTab.value = tab
    }

    fun openDetail(target: DetailTarget) {
        _showPlayer.value = false
        _detailStack.value = _detailStack.value + target
        loadDetailContent(target)
    }

    fun openArtistByName(name: String) {
        val cached = _currentArtistCard.value
        if (cached != null && cached.title.contains(name.split(",", "&").first().trim(), true)) {
            openDetail(DetailTarget.RemoteCollection(cached))
            return
        }
        viewModelScope.launch {
            showNotice("Opening $name…")
            val found = engine.findArtistByName(name)
            if (found != null) {
                openDetail(DetailTarget.RemoteCollection(found))
            } else {
                _showPlayer.value = false
                selectTab(RootTab.SEARCH)
                submitSearch(name)
            }
        }
    }

    fun popDetail(): Boolean {
        val stack = _detailStack.value
        if (stack.isEmpty()) return false
        val newStack = stack.dropLast(1)
        _detailStack.value = newStack
        _artistPage.value = null
        newStack.lastOrNull()?.let(::loadDetailContent)
        return true
    }

    fun setPlayerVisible(visible: Boolean) {
        _showPlayer.value = visible
    }

    private fun loadDetailContent(target: DetailTarget) {
        viewModelScope.launch {
            _detailLoading.value = true
            _artistPage.value = null
            if (target is DetailTarget.RemoteCollection && target.item.type == BrowseType.ARTIST) {
                val data = withContext(Dispatchers.IO) { engine.loadArtistPage(target.item) }
                _artistPage.value = data
                _detailSongs.value = data.topSongs
            } else {
                val list = withContext(Dispatchers.IO) {
                    when (target) {
                        DetailTarget.LikedSongs -> db.getLikedSongs()
                        DetailTarget.Downloads -> db.getDownloads().map { it.first }
                        DetailTarget.LocalFiles -> app.localScanner.scanAudioFiles()
                        DetailTarget.History -> {
                            val local = db.getHistory(100)
                            if (ytAuth.isSignedIn) {
                                val remote = runCatching { ytAccount.fetchHistory(maxPages = 2) }.getOrDefault(emptyList())
                                (remote + local).distinctBy { it.id }
                            } else local
                        }
                        is DetailTarget.UserPlaylist -> db.getPlaylistSongs(target.playlistId, target.name)
                        is DetailTarget.RemoteCollection -> engine.loadCollectionSongs(target.item)
                    }
                }
                if (target == DetailTarget.LocalFiles) _localSongs.value = list
                _detailSongs.value = list
            }
            _detailLoading.value = false
        }
    }

    // ---- Home ----
    fun loadHome(chip: String = _homeChip.value, force: Boolean = false) {
        _homeChip.value = chip
        if (!force && homeCache.containsKey(chip)) {
            _homeShelves.value = homeCache[chip].orEmpty()
            _homeError.value = null
            return
        }
        viewModelScope.launch {
            _homeLoading.value = true
            _homeError.value = null
            runCatching {
                val personalized = if (chip == "All" && ytAuth.isSignedIn) {
                    runCatching { ytAccount.fetchHomeFeed() }.getOrDefault(emptyList())
                } else emptyList()
                if (personalized.isNotEmpty()) personalized
                else engine.loadHomeShelves(chip.takeIf { it != "All" })
            }
                .onSuccess { shelves ->
                    homeCache[chip] = shelves
                    _homeShelves.value = shelves
                    if (shelves.isEmpty()) _homeError.value = "No songs loaded — check internet connection"
                }
                .onFailure { _homeError.value = "Could not load YouTube Music feed" }
            _homeLoading.value = false
        }
    }

    // ---- Search ----
    fun onSearchQueryChange(newQuery: String) {
        _searchQuery.value = newQuery
        suggestionJob?.cancel()
        if (newQuery.isBlank()) {
            _searchSuggestions.value = emptyList()
            _searchResults.value = emptyList()
            return
        }
        suggestionJob = viewModelScope.launch {
            delay(250L)
            _searchSuggestions.value = engine.getSuggestions(newQuery)
        }
    }

    fun setSearchFilter(filter: SearchFilter) {
        _searchFilter.value = filter
        if (_searchQuery.value.isNotBlank()) submitSearch(_searchQuery.value)
    }

    fun submitSearch(query: String = _searchQuery.value) {
        val q = query.trim()
        if (q.isEmpty()) return
        if (
            com.ankush.spotify.data.YouTubeMusicEngine.isYouTubeUrl(q) ||
            com.ankush.spotify.data.SpotifyImportClient.isSpotifyUrl(q)
        ) {
            openYouTubeLink(q, importPlaylist = false)
            return
        }
        _searchQuery.value = q
        _searchSuggestions.value = emptyList()
        viewModelScope.launch {
            _searchLoading.value = true
            withContext(Dispatchers.IO) { db.addRecentSearch(q) }
            _recentSearches.value = withContext(Dispatchers.IO) { db.getRecentSearches() }
            _searchResults.value = runCatching { engine.search(q, _searchFilter.value) }.getOrDefault(emptyList())
            _searchLoading.value = false
        }
    }

    fun openYouTubeLink(rawInput: String, importPlaylist: Boolean = false) {
        if (com.ankush.spotify.data.SpotifyImportClient.isSpotifyUrl(rawInput)) {
            importSpotifyLink(rawInput)
            return
        }
        val parsed = com.ankush.spotify.data.YouTubeMusicEngine.parseYouTubeLink(rawInput)
        if (parsed == null) {
            showNotice("Invalid YouTube Music or Spotify link")
            return
        }
        viewModelScope.launch {
            when (parsed) {
                is com.ankush.spotify.data.YouTubeMusicEngine.ParsedYouTubeLink.Video -> {
                    showNotice("Loading song from link…")
                    val song = engine.loadSongById(parsed.videoId)
                    if (song != null) {
                        playSingleAndRadio(song, "YouTube Music Link")
                        _showPlayer.value = true
                        _searchQuery.value = ""
                    } else {
                        showNotice("Could not load song from link")
                    }
                }
                is com.ankush.spotify.data.YouTubeMusicEngine.ParsedYouTubeLink.Playlist -> {
                    showNotice(if (importPlaylist) "Importing playlist…" else "Opening playlist…")
                    val loaded = engine.loadPlaylistDetails(parsed.playlistId, parsed.url)
                    if (loaded == null || loaded.second.isEmpty()) {
                        showNotice("Could not load playlist (check link or privacy)")
                        return@launch
                    }
                    val (item, tracks) = loaded
                    if (importPlaylist) {
                        val plId = withContext(Dispatchers.IO) {
                            val id = db.createPlaylist(item.title, "Imported from YouTube Music")
                            tracks.forEach { db.addSongToPlaylist(id, it) }
                            id
                        }
                        refreshLibraryState()
                        _searchQuery.value = ""
                        showNotice("Imported \"${item.title}\" (${tracks.size} songs)")
                        openDetail(DetailTarget.UserPlaylist(plId, item.title))
                    } else {
                        _searchQuery.value = ""
                        openDetail(DetailTarget.RemoteCollection(item))
                    }
                }
                is com.ankush.spotify.data.YouTubeMusicEngine.ParsedYouTubeLink.Artist -> {
                    val artistItem = BrowseItem(
                        id = parsed.channelId,
                        title = "Artist",
                        subtitle = "Artist",
                        type = BrowseType.ARTIST,
                        url = parsed.url,
                    )
                    _searchQuery.value = ""
                    openDetail(DetailTarget.RemoteCollection(artistItem))
                }
            }
        }
    }

    fun importSpotifyLink(rawUrl: String) {
        viewModelScope.launch {
            showNotice("Reading Spotify link…")
            val fetched = spotifyImport.fetchFromLink(rawUrl)
            if (fetched == null || fetched.tracks.isEmpty()) {
                showNotice("Could not read Spotify link — try opening it in Spotify Login & Import")
                return@launch
            }
            _searchQuery.value = ""
            if (fetched.isSingleTrack) {
                val matched = spotifyImport.matchTracksOnYouTube(fetched.tracks, "Spotify Link")
                val first = matched.firstOrNull()
                if (first != null) {
                    playSingleAndRadio(first, "Spotify Link")
                    _showPlayer.value = true
                    showNotice("Playing \"${first.title}\" ad-free via YouTube Music")
                } else {
                    showNotice("Could not find track on YouTube Music")
                }
            } else {
                importSpotifyTracks(fetched.title, fetched.tracks, intoLiked = false)
            }
        }
    }

    fun importSpotifyTracks(
        title: String,
        seeds: List<com.ankush.spotify.data.SpotifyTrackSeed>,
        intoLiked: Boolean,
    ) {
        viewModelScope.launch {
            if (seeds.isEmpty()) {
                showNotice("No visible Spotify tracks found — scroll list slightly and tap Import again")
                return@launch
            }
            val capped = seeds.take(80)
            showNotice("Matching ${capped.size} Spotify songs on YouTube Music…")
            val label = if (intoLiked) "Spotify Likes" else title
            var lastTick = 0
            val matched = spotifyImport.matchTracksOnYouTube(capped, label) { done, total ->
                if (done == total || done - lastTick >= 8) {
                    lastTick = done
                    showNotice("Importing \"$title\"… ($done/$total)")
                }
            }
            if (matched.isEmpty()) {
                showNotice("No matching songs found on YouTube Music")
                return@launch
            }
            if (intoLiked) {
                withContext(Dispatchers.IO) {
                    val now = System.currentTimeMillis()
                    matched.forEachIndexed { idx, s ->
                        db.upsertLikedSong(s, likedAtMs = now - idx * 10L)
                    }
                }
                refreshLibraryState()
                showNotice("Imported ${matched.size} Spotify Likes (ad-free)")
                openDetail(DetailTarget.LikedSongs)
            } else {
                val plId = withContext(Dispatchers.IO) {
                    val id = db.createPlaylist(title, "Imported from Spotify (${matched.size} songs)")
                    matched.forEach { db.addSongToPlaylist(id, it) }
                    id
                }
                refreshLibraryState()
                showNotice("Imported \"$title\" (${matched.size} songs)")
                openDetail(DetailTarget.UserPlaylist(plId, title))
            }
        }
    }

    fun startRadioFromSong(song: Song) {
        if (song.isLocal) return
        viewModelScope.launch {
            showNotice("Starting radio for \"${song.title}\"…")
            val radio = if (ytAuth.isSignedIn) {
                runCatching { ytAccount.fetchWatchRadio(song.id, 18) }.getOrDefault(emptyList())
                    .ifEmpty { engine.getRelatedSongs(song, 15) }
            } else {
                engine.getRelatedSongs(song, 15)
            }
            val queueList = (listOf(song) + radio).distinctBy { it.id }
            playQueue(queueList, 0, "${song.title} Radio")
            _showPlayer.value = true
        }
    }

    fun ensureLiked(song: Song) {
        if (song.id in _likedIds.value) return
        toggleLike(song)
    }

    fun removeRecentSearch(query: String) {
        viewModelScope.launch(Dispatchers.IO) {
            db.removeRecentSearch(query)
            _recentSearches.value = db.getRecentSearches()
        }
    }

    fun clearRecentSearches() {
        viewModelScope.launch(Dispatchers.IO) {
            db.clearRecentSearches()
            _recentSearches.value = emptyList()
        }
    }

    // ---- Library ----
    fun refreshLibraryState() {
        viewModelScope.launch(Dispatchers.IO) {
            downloads.refreshDownloadedIds()
            _likedSongs.value = db.getLikedSongs()
            _likedIds.value = db.getLikedIds()
            _playlists.value = db.getPlaylists()
            _downloadedSongs.value = db.getDownloads().map { it.first }
            _history.value = db.getHistory()
            _recentSearches.value = db.getRecentSearches()
            _savedCollections.value = db.getSavedCollections()
        }
    }

    fun scanLocalFiles() {
        viewModelScope.launch {
            val songs = app.localScanner.scanAudioFiles()
            _localSongs.value = songs
            if (_detailStack.value.lastOrNull() == DetailTarget.LocalFiles) _detailSongs.value = songs
            showNotice("Found ${songs.size} local audio files")
        }
    }

    fun toggleLike(song: Song) {
        viewModelScope.launch(Dispatchers.IO) {
            val liked = db.toggleLike(song)
            _likedSongs.value = db.getLikedSongs()
            _likedIds.value = db.getLikedIds()
            if (_detailStack.value.lastOrNull() == DetailTarget.LikedSongs) _detailSongs.value = _likedSongs.value
            val synced = if (!song.isLocal && ytAuth.isSignedIn) {
                runCatching { ytAccount.setLikeStatus(song.id, liked) }.getOrDefault(false)
            } else false
            val suffix = if (synced) " • YouTube Music" else ""
            showNotice((if (liked) "Added to Liked Songs" else "Removed from Liked Songs") + suffix)
        }
    }

    fun onYouTubeSignedIn(session: com.ankush.spotify.ui.screens.YtSessionPayload) {
        ytAuth.saveSession(
            rawCookie = session.cookie,
            visitorData = session.visitorData,
            dataSyncId = session.dataSyncId,
            clientVersion = session.clientVersion,
            authUser = session.authUser,
            pageId = session.pageId,
        )
        showNotice("Connected! Syncing YouTube Music…")
        homeCache.remove("All")
        syncYouTubeAccount(showSuccessToast = true)
    }

    fun syncYouTubeAccount(showSuccessToast: Boolean = true) {
        if (!ytAuth.isSignedIn || _ytSyncing.value) return
        viewModelScope.launch {
            _ytSyncing.value = true
            runCatching {
                val res = ytAccount.syncFullLibrary()
                withContext(Dispatchers.IO) {
                    val now = System.currentTimeMillis()
                    res.likedSongs.forEachIndexed { idx, song ->
                        db.upsertLikedSong(song, likedAtMs = now - idx * 10L)
                    }
                    res.playlists.forEachIndexed { idx, col ->
                        db.upsertSavedCollection(col, savedAtMs = now - idx * 10L)
                    }
                    res.albums.forEachIndexed { idx, col ->
                        db.upsertSavedCollection(col, savedAtMs = now - (1000 + idx) * 10L)
                    }
                    res.artists.forEachIndexed { idx, col ->
                        db.upsertSavedCollection(col, savedAtMs = now - (2000 + idx) * 10L)
                    }
                }
                ytAuth.recordSync(
                    likedCount = res.likedSongs.size,
                    playlistCount = res.playlists.size,
                    albumCount = res.albums.size,
                    artistCount = res.artists.size,
                    error = res.error,
                )
                refreshLibraryState()
                if (_homeChip.value == "All") loadHome("All", force = true)
                if (showSuccessToast) {
                    if (res.error != null) {
                        showNotice(res.error)
                    } else {
                        showNotice("Synced ${res.likedSongs.size} likes, ${res.playlists.size} playlists, ${res.albums.size} albums")
                    }
                }
            }.onFailure {
                ytAuth.setLastError("Sync failed — check internet or sign in again")
                if (showSuccessToast) showNotice("Could not sync YouTube Music — try signing in again")
            }
            _ytSyncing.value = false
        }
    }

    fun signOutYouTube() {
        ytAuth.signOut()
        homeCache.remove("All")
        loadHome("All", force = true)
        showNotice("Disconnected YouTube Music account")
    }

    fun toggleSaveCollection(item: BrowseItem) {
        viewModelScope.launch(Dispatchers.IO) {
            val saved = db.toggleSaveCollection(item)
            _savedCollections.value = db.getSavedCollections()
            val synced = if (item.type == BrowseType.ARTIST && ytAuth.isSignedIn) {
                runCatching { ytAccount.setArtistSubscribed(item.id, saved) }.getOrDefault(false)
            } else false
            val suffix = if (synced) " • YouTube Music" else ""
            showNotice((if (saved) "Saved to Your Library" else "Removed from Your Library") + suffix)
        }
    }

    fun createPlaylist(name: String, description: String = "") {
        if (name.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val localId = db.createPlaylist(name, description)
            var synced = false
            if (ytAuth.isSignedIn) {
                val remoteId = runCatching { ytAccount.createPlaylist(name, description) }.getOrNull()
                if (!remoteId.isNullOrBlank()) {
                    db.setRemotePlaylistId(localId, remoteId)
                    synced = true
                }
            }
            _playlists.value = db.getPlaylists()
            showNotice("Playlist \"$name\" created" + if (synced) " • YouTube Music" else "")
        }
    }

    fun renamePlaylist(playlistId: Long, newName: String) {
        if (newName.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            db.renamePlaylist(playlistId, newName)
            val remoteId = db.getRemotePlaylistId(playlistId)
            val synced = if (!remoteId.isNullOrBlank() && ytAuth.isSignedIn) {
                runCatching { ytAccount.renamePlaylist(remoteId, newName) }.getOrDefault(false)
            } else false
            _playlists.value = db.getPlaylists()
            _detailStack.value = _detailStack.value.map {
                if (it is DetailTarget.UserPlaylist && it.playlistId == playlistId) {
                    it.copy(name = newName.trim())
                } else it
            }
            showNotice("Renamed to \"$newName\"" + if (synced) " • YouTube Music" else "")
        }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            val remoteId = db.getRemotePlaylistId(playlistId)
            if (!remoteId.isNullOrBlank() && ytAuth.isSignedIn) {
                runCatching { ytAccount.deletePlaylist(remoteId) }
            }
            db.deleteRemotePlaylistMap(playlistId)
            db.deletePlaylist(playlistId)
            _playlists.value = db.getPlaylists()
            if ((_detailStack.value.lastOrNull() as? DetailTarget.UserPlaylist)?.playlistId == playlistId) popDetail()
            showNotice("Playlist deleted")
        }
    }

    fun addSongToPlaylist(playlistId: Long, song: Song) {
        viewModelScope.launch(Dispatchers.IO) {
            db.addSongToPlaylist(playlistId, song)
            val remoteId = db.getRemotePlaylistId(playlistId)
            val synced = if (!song.isLocal && !remoteId.isNullOrBlank() && ytAuth.isSignedIn) {
                runCatching { ytAccount.addSongToPlaylist(remoteId, song.id) }.getOrDefault(false)
            } else false
            _playlists.value = db.getPlaylists()
            val cur = _detailStack.value.lastOrNull()
            if (cur is DetailTarget.UserPlaylist && cur.playlistId == playlistId) {
                _detailSongs.value = db.getPlaylistSongs(playlistId, cur.name)
            }
            showNotice("Added to playlist" + if (synced) " • YouTube Music" else "")
        }
    }

    fun removeSongFromPlaylist(playlistId: Long, song: Song) {
        viewModelScope.launch(Dispatchers.IO) {
            db.removeSongFromPlaylist(playlistId, song.id)
            val remoteId = db.getRemotePlaylistId(playlistId)
            if (!song.isLocal && !remoteId.isNullOrBlank() && ytAuth.isSignedIn) {
                runCatching { ytAccount.removeSongFromPlaylist(remoteId, song.id) }
            }
            _playlists.value = db.getPlaylists()
            val cur = _detailStack.value.lastOrNull()
            if (cur is DetailTarget.UserPlaylist && cur.playlistId == playlistId) {
                _detailSongs.value = db.getPlaylistSongs(playlistId, cur.name)
            }
            showNotice("Removed from playlist")
        }
    }

    fun downloadSong(song: Song) {
        if (song.isLocal) return
        if (downloads.getLocalFileFor(song.id) != null) {
            downloads.deleteDownload(song.id)
            refreshLibraryState()
            showNotice("Removed download")
        } else {
            showNotice("Downloading \"${song.title}\"…")
            downloads.startDownload(song) {
                refreshLibraryState()
                showNotice("Downloaded \"${song.title}\"")
            }
        }
    }

    fun clearAllDownloads() {
        viewModelScope.launch(Dispatchers.IO) {
            downloads.clearAllDownloads()
            refreshLibraryState()
            showNotice("Cleared all downloads")
        }
    }

    fun clearStreamCache() {
        viewModelScope.launch(Dispatchers.IO) {
            val dir = File(app.cacheDir, "audio_stream_cache")
            runCatching { dir.deleteRecursively() }
            showNotice("Cleared streaming cache")
        }
    }

    fun exportLibraryBackup(): String {
        val root = JSONObject()
        val likedArr = JSONArray()
        _likedSongs.value.forEach { s ->
            likedArr.put(
                JSONObject().put("id", s.id).put("title", s.title).put("artist", s.artist).put("art", s.artworkUrl),
            )
        }
        val plArr = JSONArray()
        _playlists.value.forEach { p ->
            val obj = JSONObject().put("name", p.name)
            val sArr = JSONArray()
            db.getPlaylistSongs(p.id, p.name).forEach { s ->
                sArr.put(JSONObject().put("id", s.id).put("title", s.title).put("artist", s.artist))
            }
            obj.put("songs", sArr)
            plArr.put(obj)
        }
        root.put("liked", likedArr).put("playlists", plArr)
        return root.toString(2)
    }

    fun clearHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            db.clearHistory()
            _history.value = emptyList()
            if (_detailStack.value.lastOrNull() == DetailTarget.History) _detailSongs.value = emptyList()
            showNotice("Listening history cleared")
        }
    }

    fun offlineStorageMb(): String {
        val bytes = downloads.totalOfflineSizeBytes()
        return "%.1f MB".format(bytes / (1024.0 * 1024.0))
    }

    fun streamCacheMb(): String {
        val dir = File(app.cacheDir, "audio_stream_cache")
        val bytes = if (dir.exists()) dir.walkTopDown().filter { it.isFile }.sumOf { it.length() } else 0L
        return "%.1f MB".format(bytes / (1024.0 * 1024.0))
    }

    // ---- Playback ----
    fun playQueue(songs: List<Song>, startIndex: Int = 0, sourceLabel: String? = null) {
        if (songs.isEmpty()) return
        val normalized = if (sourceLabel != null) songs.map { it.copy(sourceLabel = sourceLabel) } else songs
        normalized.forEach { songMap[it.id] = it }
        val safeIdx = startIndex.coerceIn(0, normalized.lastIndex)
        val c = controller ?: run {
            showNotice("Player starting, please tap again")
            return
        }
        c.setMediaItems(normalized.map(::toMediaItem), safeIdx, 0L)
        c.prepare()
        c.play()
        val chosen = normalized[safeIdx]
        _currentSong.value = chosen
        _durationMs.value = chosen.durationMs
        _positionMs.value = 0L
        onTrackStarted(chosen)
        maybeExtendQueue(c, chosen)
    }

    fun playSingleAndRadio(song: Song, sourceLabel: String = song.sourceLabel) {
        playQueue(listOf(song.copy(sourceLabel = sourceLabel)), 0)
    }

    fun addToQueueNext(song: Song) {
        songMap[song.id] = song
        val c = controller ?: return
        val idx = (c.currentMediaItemIndex + 1).coerceAtMost(c.mediaItemCount)
        c.addMediaItem(idx, toMediaItem(song))
        syncQueue(c)
        showNotice("Playing next: ${song.title}")
    }

    fun addToQueueEnd(song: Song) {
        songMap[song.id] = song
        val c = controller ?: return
        c.addMediaItem(toMediaItem(song))
        syncQueue(c)
        showNotice("Added to queue")
    }

    fun togglePlayPause() {
        val c = controller ?: return
        if (c.isPlaying) c.pause() else c.play()
    }

    fun next() {
        controller?.let {
            if (it.hasNextMediaItem()) {
                it.seekToNextMediaItem()
                it.play()
            }
        }
    }

    fun previous() {
        controller?.let {
            if (it.currentPosition > 3000L || !it.hasPreviousMediaItem()) it.seekTo(0L) else it.seekToPreviousMediaItem()
        }
    }

    fun seekToFraction(fraction: Float) {
        val c = controller ?: return
        val dur = c.duration
        if (dur > 0L) c.seekTo((fraction.coerceIn(0f, 1f) * dur).toLong())
    }

    fun seekToMs(ms: Long) {
        controller?.seekTo(ms.coerceAtLeast(0L))
    }

    fun toggleShuffle() {
        val c = controller ?: return
        c.shuffleModeEnabled = !c.shuffleModeEnabled
    }

    fun cycleRepeat() {
        val c = controller ?: return
        c.repeatMode = when (c.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        settings.setPlaybackSpeed(speed)
        controller?.setPlaybackSpeed(speed)
        showNotice("Speed: ${"%.2f".format(speed).trimEnd('0').trimEnd('.')}x")
    }

    fun jumpToQueueIndex(index: Int) {
        val c = controller ?: return
        if (index in 0 until c.mediaItemCount) {
            c.seekTo(index, 0L)
            c.play()
        }
    }

    fun clearUpcomingQueue() {
        val c = controller ?: return
        val cur = c.currentMediaItemIndex
        if (cur + 1 < c.mediaItemCount) c.removeMediaItems(cur + 1, c.mediaItemCount)
        syncQueue(c)
        showNotice("Cleared upcoming queue")
    }

    fun setSleepTimer(option: SleepTimerOption) {
        if (option == SleepTimerOption.OFF) {
            _sleepEndMs.value = null
            _sleepRemainingText.value = null
            showNotice("Sleep timer off")
        } else {
            _sleepEndMs.value = System.currentTimeMillis() + option.minutes * 60_000L
            showNotice("Sleep timer: ${option.label}")
        }
    }

    fun setAudioQuality(q: AudioQuality) {
        settings.setAudioQuality(q)
        showNotice("Quality: ${q.label}")
    }

    fun setAutoplay(enabled: Boolean) = settings.setAutoplay(enabled)
    fun setEqEnabled(enabled: Boolean) = equalizer.setEnabled(enabled)
    fun setEqPreset(preset: EqPreset) = equalizer.applyPreset(preset)
    fun setEqBand(index: Int, levelMb: Int) = equalizer.setBandLevel(index, levelMb)
    fun setBassBoost(strength: Int) = equalizer.setBassBoost(strength)
    fun setLoudnessBoost(gainMb: Int) = equalizer.setLoudnessGain(gainMb)

    fun showNotice(message: String) { _notice.value = message }
    fun clearNotice() { _notice.value = null }

    private fun toMediaItem(song: Song): MediaItem {
        val uri = when {
            !song.localUri.isNullOrBlank() -> Uri.parse(song.localUri)
            else -> Uri.parse("${PlaybackService.SCHEME_YTMUSIC}://${song.id}")
        }
        val extras = Bundle().apply {
            putString("song_id", song.id)
            putString("source_label", song.sourceLabel)
            putLong("duration_ms", song.durationMs)
            putBoolean("is_local", song.isLocal)
            putString("local_uri", song.localUri)
        }
        val metadata = MediaMetadata.Builder()
            .setTitle(song.title)
            .setDisplayTitle(song.title)
            .setArtist(song.artist)
            .setSubtitle(song.artist)
            .setAlbumTitle(song.album)
            .setArtworkUri(song.artworkUrl?.let(Uri::parse))
            .setExtras(extras)
            .build()
        return MediaItem.Builder()
            .setMediaId(song.id)
            .setUri(uri)
            .setMediaMetadata(metadata)
            .build()
    }

    private fun songFromMediaItem(item: MediaItem): Song {
        songMap[item.mediaId]?.let { return it }
        val meta = item.mediaMetadata
        val extras = meta.extras
        return Song(
            id = item.mediaId,
            title = meta.title?.toString().orEmpty().ifBlank { "Unknown Track" },
            artist = meta.artist?.toString().orEmpty().ifBlank { "Unknown Artist" },
            album = meta.albumTitle?.toString().orEmpty(),
            artworkUrl = meta.artworkUri?.toString(),
            durationMs = extras?.getLong("duration_ms") ?: 0L,
            localUri = extras?.getString("local_uri"),
            sourceLabel = extras?.getString("source_label") ?: "YouTube Music",
            isLocal = extras?.getBoolean("is_local") ?: false,
        )
    }

    override fun onCleared() {
        controller?.release()
        controller = null
        super.onCleared()
    }
}
