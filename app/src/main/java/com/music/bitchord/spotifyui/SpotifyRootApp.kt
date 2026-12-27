package com.music.bitchord.spotifyui

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.Player
import com.music.bitchord.auth.SpotifyLoginScreen
import com.music.bitchord.auth.WebSessionMode
import com.music.bitchord.auth.YtMusicLoginScreen
import com.music.bitchord.data.OfflinePlaylists
import com.music.bitchord.data.model.BrowseItem
import com.music.bitchord.data.model.BrowseType
import com.music.bitchord.data.model.DetailPage
import com.music.bitchord.data.model.EntityType
import com.music.bitchord.data.model.LikeStatus
import com.music.bitchord.data.model.PlaybackSourceType
import com.music.bitchord.data.model.SearchHistoryEntity
import com.music.bitchord.data.model.ShelfItem
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.UiState
import com.music.bitchord.data.model.UserPlaylist
import com.music.bitchord.data.model.toSong
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.data.settings.SearchHistory
import com.music.bitchord.download.Downloads
import com.music.bitchord.playback.LinkRequest
import com.music.bitchord.playback.MusicLink
import com.music.bitchord.playback.QueueCoordinator
import com.music.bitchord.playback.QueueShuffle
import com.music.bitchord.playback.QueueSource
import com.music.bitchord.playback.SleepTimer
import com.music.bitchord.playback.clearUserQueueWithUndo
import com.music.bitchord.playback.playBoundedContext
import com.music.bitchord.playback.playSongs
import com.music.bitchord.playback.rememberMediaController
import com.music.bitchord.playback.rememberPlayerState
import com.music.bitchord.playback.removeQueueItemWithUndo
import com.music.bitchord.playback.toMediaItem
import com.music.bitchord.playback.toSong
import com.music.bitchord.playback.toggleAutoplay
import com.music.bitchord.playback.toggleShuffle
import com.music.bitchord.ui.MainViewModel
import com.music.bitchord.ui.screens.EqualizerScreen
import kotlinx.coroutines.launch

/**
 * Full standalone Spotify Android AMOLED shell wired directly onto BitChord's full backend engine
 * (`MainViewModel`, `PlaybackService`, `InnerTubeX`, `SpotifyLibrary`, `Downloads`, `Automix`, `EQ`).
 */
@Composable
fun SpotifyRootApp(
    viewModel: MainViewModel = viewModel(),
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val controller = rememberMediaController()
    val playerState = rememberPlayerState(controller)

    // Backend StateFlows
    val signedIn by viewModel.signedIn.collectAsStateWithLifecycle()
    val account by viewModel.account.collectAsStateWithLifecycle()
    val channels by viewModel.channels.collectAsStateWithLifecycle()
    val selectedChannelKey by viewModel.selectedChannelKey.collectAsStateWithLifecycle()
    val googleAccounts by viewModel.googleAccounts.collectAsStateWithLifecycle()
    val activeAccountId by viewModel.activeAccountId.collectAsStateWithLifecycle()

    val homeState by viewModel.home.collectAsStateWithLifecycle()
    val homeChips by viewModel.homeChips.collectAsStateWithLifecycle()
    val selectedChip by viewModel.selectedHomeChip.collectAsStateWithLifecycle()
    val chipFeedState by viewModel.homeChipFeed.collectAsStateWithLifecycle()
    val homeLoadingMore by viewModel.homeLoadingMore.collectAsStateWithLifecycle()
    val chipLoadingMore by viewModel.homeChipLoadingMore.collectAsStateWithLifecycle()
    val refreshing by viewModel.refreshing.collectAsStateWithLifecycle()

    val query by viewModel.query.collectAsStateWithLifecycle()
    val searchFilter by viewModel.filter.collectAsStateWithLifecycle()
    val searchResults by viewModel.results.collectAsStateWithLifecycle()
    val searchSuggestions by viewModel.suggestions.collectAsStateWithLifecycle()
    val typeaheadResults by viewModel.typeaheadResults.collectAsStateWithLifecycle()
    val searchLoadingMore by viewModel.searchLoadingMore.collectAsStateWithLifecycle()
    val searchHistory by SearchHistory.recent.collectAsStateWithLifecycle()

    val libraryState by viewModel.library.collectAsStateWithLifecycle()
    val historyState by viewModel.history.collectAsStateWithLifecycle()
    val ytPlaylists by viewModel.playlists.collectAsStateWithLifecycle()
    val detailStack by viewModel.detailStack.collectAsStateWithLifecycle()
    val likeStatuses by viewModel.likeStatuses.collectAsStateWithLifecycle()
    val lyrics by viewModel.lyrics.collectAsStateWithLifecycle()
    val lyricsChecked by viewModel.lyricsChecked.collectAsStateWithLifecycle()

    val offlinePlaylists by OfflinePlaylists.playlists.collectAsStateWithLifecycle()
    val offlineLiked by OfflinePlaylists.liked.collectAsStateWithLifecycle()
    val savedDownloads by Downloads.saved.collectAsStateWithLifecycle()
    val spotifyToken by AppSettings.spotifySpdcToken.collectAsStateWithLifecycle()
    val shuffleEnabled by QueueShuffle.enabled.collectAsStateWithLifecycle()
    val autoplayEnabled by AppSettings.autoplay.collectAsStateWithLifecycle()
    val sleepMinutes by SleepTimer.minutes.collectAsStateWithLifecycle()
    val sleepAfterTrack by SleepTimer.afterTrack.collectAsStateWithLifecycle()
    val pendingLink by MusicLink.pending.collectAsStateWithLifecycle()

    // Navigation & Overlay UI state
    var currentTab by remember { mutableStateOf(SpTab.HOME) }
    var drawerOpen by remember { mutableStateOf(false) }
    var showNowPlaying by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showEqualizer by remember { mutableStateOf(false) }
    var showQueue by remember { mutableStateOf(false) }
    var showSleepTimer by remember { mutableStateOf(false) }
    var showYtLogin by remember { mutableStateOf(false) }
    var showSpotifyLogin by remember { mutableStateOf(false) }

    // Local pseudo-pages for Liked Songs / Downloads / History
    var specialPage by remember { mutableStateOf<String?>(null) } // "liked", "downloads", "history"

    // Sheets / Dialogs
    var menuSong by remember { mutableStateOf<Pair<Song, Boolean>?>(null) }
    var pickerSong by remember { mutableStateOf<Song?>(null) }
    var showCreatePlaylist by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<UserPlaylist?>(null) }
    var deleteTarget by remember { mutableStateOf<UserPlaylist?>(null) }

    val likedIds = remember(likeStatuses, offlineLiked) {
        buildSet {
            likeStatuses.forEach { (id, status) -> if (status == LikeStatus.LIKE) add(id) }
            addAll(offlineLiked)
        }
    }
    val downloadedIds = remember(savedDownloads) { savedDownloads.keys }

    // Initial feed loading
    LaunchedEffect(Unit) {
        viewModel.onHomeShown()
        viewModel.onLibraryShown()
    }
    LaunchedEffect(currentTab) {
        when (currentTab) {
            SpTab.HOME -> viewModel.onHomeShown()
            SpTab.LIBRARY -> {
                viewModel.onLibraryShown()
                viewModel.loadHistory()
                if (signedIn) viewModel.loadPlaylists()
            }
            SpTab.SEARCH -> Unit
        }
    }
    // Load synced lyrics whenever current track changes
    LaunchedEffect(playerState.song?.videoId) {
        val song = playerState.song ?: return@LaunchedEffect
        viewModel.loadLyrics(
            videoId = song.videoId,
            title = song.title,
            artist = song.artist,
            durationMs = playerState.durationMs,
            album = song.albumName,
        )
    }

    // Playback helpers
    val playSongsList: (List<Song>, Int, QueueSource, Boolean) -> Unit = { songs, index, source, shuffle ->
        val c = controller
        if (c != null && songs.isNotEmpty()) {
            scope.launch {
                val safeIdx = index.coerceIn(0, songs.lastIndex)
                if (shuffle) {
                    val order = QueueShuffle.startingOrder(songs, safeIdx)
                    c.playBoundedContext(order, 0, source, null, shuffle = true)
                } else if (songs.size > 1) {
                    c.playBoundedContext(songs, safeIdx, source, null, shuffle = false)
                } else {
                    val currentTimeline = playerState.queue.takeIf { it.size == c.mediaItemCount }
                        ?: (0 until c.mediaItemCount).map {
                            c.getMediaItemAt(it).toSong()
                        }
                    val oneOff = QueueCoordinator.buildOneOffQueue(
                        currentTimeline = currentTimeline,
                        currentIndex = c.currentMediaItemIndex,
                        tappedSong = songs[safeIdx],
                        source = source,
                    )
                    c.playSongs(oneOff, 0)
                }
            }
        }
    }

    val playSingleSong: (Song, PlaybackSourceType, String) -> Unit = { song, type, label ->
        playSongsList(listOf(song), 0, QueueSource(label, type, song.videoId), false)
    }

    val isSongLiked: (Song) -> Boolean = { song ->
        song.videoId in likedIds || OfflinePlaylists.isLiked(song)
    }

    val toggleSongLike: (Song) -> Unit = { song ->
        if (signedIn && song.localUri == null) {
            viewModel.toggleLike(song.videoId)
        } else {
            OfflinePlaylists.toggleLike(song)
        }
    }

    val shareSong: (Song) -> Unit = { song ->
        val shareText = "${song.title} — ${song.artist}\nhttps://music.youtube.com/watch?v=${song.videoId}"
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        context.startActivity(Intent.createChooser(intent, "Share song"))
    }

    val handleOpenDetail: (String, String, String, String?, BrowseType) -> Unit = { id, title, subtitle, art, type ->
        specialPage = null
        viewModel.openDetail(id, title, subtitle, art, type)
    }

    // Deep links (YouTube / Spotify links & audio files)
    LaunchedEffect(pendingLink, controller) {
        val req = pendingLink ?: return@LaunchedEffect
        val c = controller ?: return@LaunchedEffect
        when (req) {
            is LinkRequest.Track -> {
                val stub = Song(req.videoId, "Loading track…", "", null)
                playSingleSong(stub, PlaybackSourceType.SHARED_LINK, "Shared Link")
                showNowPlaying = true
                MusicLink.handled()
            }
            is LinkRequest.Page -> {
                handleOpenDetail(req.browseId, "Loading…", "", null, BrowseType.OTHER)
                MusicLink.handled()
            }
            is LinkRequest.Search -> {
                currentTab = SpTab.SEARCH
                viewModel.searchFor(req.query)
                MusicLink.handled()
            }
            is LinkRequest.Resume -> {
                c.play()
                MusicLink.handled()
            }
            is LinkRequest.LocalFile -> {
                Toast.makeText(context, "Opening local audio file…", Toast.LENGTH_SHORT).show()
                MusicLink.handled()
            }
        }
    }

    val openMusicUrl: (String) -> Unit = { url ->
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        if (!MusicLink.consume(intent)) {
            Toast.makeText(context, "Paste a YouTube Music or Spotify track/playlist URL", Toast.LENGTH_SHORT).show()
        }
    }

    // Back stack handling
    val hasBackTarget = showYtLogin || showSpotifyLogin || showEqualizer || showSettings ||
        showNowPlaying || drawerOpen || detailStack.isNotEmpty() || specialPage != null || currentTab != SpTab.HOME
    BackHandler(enabled = hasBackTarget) {
        when {
            showYtLogin -> showYtLogin = false
            showSpotifyLogin -> showSpotifyLogin = false
            showEqualizer -> showEqualizer = false
            showSettings -> showSettings = false
            showNowPlaying -> showNowPlaying = false
            drawerOpen -> drawerOpen = false
            detailStack.isNotEmpty() -> viewModel.closeDetail()
            specialPage != null -> specialPage = null
            currentTab != SpTab.HOME -> currentTab = SpTab.HOME
        }
    }

    val bottomPadding = if (playerState.song != null) 142.dp else 78.dp
    val openDetailTop = detailStack.lastOrNull()

    // Synthetic DetailPage for Liked Songs / Downloads / History
    val syntheticPage: DetailPage? = remember(specialPage, libraryState, historyState, savedDownloads) {
        when (specialPage) {
            "liked" -> {
                val likedSongs = (libraryState as? UiState.Success)?.data?.likedSongs.orEmpty()
                DetailPage(
                    browseId = "sp:liked",
                    title = "Liked Songs",
                    subtitle = "Your saved favorites",
                    thumbnailUrl = null,
                    songs = UiState.Success(likedSongs),
                    type = BrowseType.PLAYLIST,
                )
            }
            "history" -> {
                val hist = historyState
                DetailPage(
                    browseId = "local:history",
                    title = "Recents",
                    subtitle = "Recently played tracks",
                    thumbnailUrl = (hist as? UiState.Success)?.data?.firstOrNull()?.thumbnailUrl,
                    songs = hist,
                    type = BrowseType.PLAYLIST,
                )
            }
            else -> null
        }
    }

    var downloadsPage by remember { mutableStateOf<List<Song>>(emptyList()) }
    LaunchedEffect(specialPage, savedDownloads) {
        if (specialPage == "downloads") {
            downloadsPage = Downloads.getDownloadedSongs(context)
        }
    }
    val effectiveDownloadsPage: DetailPage? = if (specialPage == "downloads") {
        DetailPage(
            browseId = "local:downloads",
            title = "Downloads",
            subtitle = "Available offline",
            thumbnailUrl = downloadsPage.firstOrNull()?.thumbnailUrl,
            songs = UiState.Success(downloadsPage),
            type = BrowseType.PLAYLIST,
        )
    } else null

    val activeDetail = openDetailTop ?: effectiveDownloadsPage ?: syntheticPage

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SpColors.Background),
    ) {
        // Main 3-Tab Content
        when {
            activeDetail != null -> {
                val editable = viewModel.editablePlaylist(activeDetail.browseId)
                SpotifyDetailScreen(
                    page = activeDetail,
                    currentSong = playerState.song,
                    isPlaying = playerState.isPlaying,
                    likedIds = likedIds,
                    downloadedIds = downloadedIds,
                    isEditablePlaylist = editable != null,
                    isLikedCollection = activeDetail.browseId == "sp:liked",
                    isDownloadsCollection = activeDetail.browseId == "local:downloads",
                    bottomPadding = bottomPadding,
                    onBack = {
                        if (detailStack.isNotEmpty()) viewModel.closeDetail() else specialPage = null
                    },
                    onPlayTrack = { songs, idx, shuffle ->
                        playSongsList(
                            songs,
                            idx,
                            QueueSource(activeDetail.title, PlaybackSourceType.BROWSE, activeDetail.browseId),
                            shuffle,
                        )
                    },
                    onSongMenu = { song, canRemove -> menuSong = song to canRemove },
                    onToggleSaveLibrary = { viewModel.toggleLibrary(activeDetail.browseId) },
                    onToggleSubscribeArtist = { viewModel.toggleSubscription(activeDetail.browseId) },
                    onDownloadAll = { songs ->
                        songs.forEach { Downloads.enqueue(context, it, activeDetail.title) }
                        Toast.makeText(context, "Downloading ${songs.size} tracks…", Toast.LENGTH_SHORT).show()
                    },
                    onRenamePlaylist = editable?.let { pl -> { renameTarget = pl } },
                    onDeletePlaylist = editable?.let { pl -> { deleteTarget = pl } },
                    onOpenShelfItem = { item ->
                        if (item.browseId != null) {
                            handleOpenDetail(item.browseId!!, item.title, item.subtitle, item.thumbnailUrl, BrowseType.OTHER)
                        } else if (item.videoId != null) {
                            playSingleSong(
                                Song(item.videoId!!, item.title, item.subtitle, item.thumbnailUrl),
                                PlaybackSourceType.BROWSE,
                                activeDetail.title,
                            )
                        }
                    },
                )
            }

            currentTab == SpTab.HOME -> {
                SpotifyHomeScreen(
                    account = account,
                    homeState = homeState,
                    homeChips = homeChips,
                    selectedChip = selectedChip,
                    chipFeedState = chipFeedState,
                    isRefreshing = MainViewModel.Feed.HOME in refreshing,
                    isLoadingMore = if (selectedChip == null) homeLoadingMore else chipLoadingMore,
                    currentSong = playerState.song,
                    isPlaying = playerState.isPlaying,
                    bottomPadding = bottomPadding,
                    onOpenDrawer = { drawerOpen = true },
                    onSelectChip = viewModel::selectHomeChip,
                    onRefresh = { viewModel.refresh(MainViewModel.Feed.HOME) },
                    onLoadMore = { if (selectedChip == null) viewModel.loadMoreHome() else viewModel.loadMoreHomeChip() },
                    onItemClick = { item ->
                        if (item.browseId != null) {
                            handleOpenDetail(item.browseId!!, item.title, item.subtitle, item.thumbnailUrl, BrowseType.OTHER)
                        } else if (item.videoId != null) {
                            playSingleSong(
                                Song(item.videoId!!, item.title, item.subtitle, item.thumbnailUrl, isVideo = item.isVideo),
                                PlaybackSourceType.HOME,
                                "Home",
                            )
                        }
                    },
                    onItemMenu = { item ->
                        val vid = item.videoId ?: return@SpotifyHomeScreen
                        menuSong = Song(vid, item.title, item.subtitle, item.thumbnailUrl, isVideo = item.isVideo) to false
                    },
                )
            }

            currentTab == SpTab.SEARCH -> {
                SpotifySearchScreen(
                    account = account,
                    signedIn = signedIn,
                    query = query,
                    filter = searchFilter,
                    resultsState = searchResults,
                    suggestions = searchSuggestions,
                    typeaheadResults = typeaheadResults,
                    history = searchHistory,
                    isLoadingMore = searchLoadingMore,
                    currentSong = playerState.song,
                    isPlaying = playerState.isPlaying,
                    likedIds = likedIds,
                    downloadedIds = downloadedIds,
                    bottomPadding = bottomPadding,
                    onOpenDrawer = { drawerOpen = true },
                    onQueryChange = viewModel::onQueryChange,
                    onSubmit = viewModel::submitSearch,
                    onSelectFilter = viewModel::onFilterChange,
                    onSearchTerm = viewModel::searchFor,
                    onLoadMore = viewModel::loadMoreSearchResults,
                    onPlaySong = { song ->
                        SearchHistory.record(
                            SearchHistoryEntity(
                                id = song.videoId,
                                title = song.title,
                                subtitle = "Song • ${song.artist}",
                                artworkUrl = song.thumbnailUrl,
                                entityType = EntityType.TRACK,
                            ),
                        )
                        playSingleSong(song, PlaybackSourceType.SEARCH, "Search")
                    },
                    onSongMenu = { song -> menuSong = song to false },
                    onOpenBrowse = { item ->
                        SearchHistory.record(
                            SearchHistoryEntity(
                                id = item.browseId,
                                title = item.title,
                                subtitle = item.subtitle,
                                artworkUrl = item.thumbnailUrl,
                                entityType = when (item.type) {
                                    BrowseType.ALBUM -> EntityType.ALBUM
                                    BrowseType.ARTIST -> EntityType.ARTIST
                                    BrowseType.PLAYLIST -> EntityType.PLAYLIST
                                    BrowseType.OTHER -> EntityType.OTHER
                                },
                            ),
                        )
                        handleOpenDetail(item.browseId, item.title, item.subtitle, item.thumbnailUrl, item.type)
                    },
                    onOpenHistoryEntity = { entity ->
                        when {
                            entity.id.startsWith("q:") -> viewModel.searchFor(entity.id.removePrefix("q:"))
                            entity.entityType == EntityType.TRACK -> {
                                entity.toSong()?.let { playSingleSong(it, PlaybackSourceType.SEARCH, "Recent Search") }
                            }
                            else -> handleOpenDetail(
                                entity.id,
                                entity.title,
                                entity.subtitle,
                                entity.artworkUrl,
                                when (entity.entityType) {
                                    EntityType.ALBUM -> BrowseType.ALBUM
                                    EntityType.ARTIST -> BrowseType.ARTIST
                                    EntityType.PLAYLIST -> BrowseType.PLAYLIST
                                    else -> BrowseType.OTHER
                                },
                            )
                        }
                    },
                    onRemoveHistory = viewModel::removeSearch,
                    onClearHistory = viewModel::clearSearchHistory,
                    onOpenMusicUrl = openMusicUrl,
                )
            }

            currentTab == SpTab.LIBRARY -> {
                SpotifyLibraryScreen(
                    account = account,
                    signedIn = signedIn,
                    spotifyToken = spotifyToken,
                    libraryState = libraryState,
                    offlinePlaylists = offlinePlaylists,
                    downloadedCount = savedDownloads.size,
                    historyCount = (historyState as? UiState.Success)?.data?.size ?: 0,
                    bottomPadding = bottomPadding,
                    onOpenDrawer = { drawerOpen = true },
                    onJumpToSearch = { currentTab = SpTab.SEARCH },
                    onCreatePlaylist = { showCreatePlaylist = true },
                    onSignInYouTube = { showYtLogin = true },
                    onConnectSpotify = { showSpotifyLogin = true },
                    onOpenDetail = handleOpenDetail,
                    onOpenLikedSongs = { specialPage = "liked" },
                    onOpenDownloads = { specialPage = "downloads" },
                    onOpenHistory = {
                        viewModel.loadHistory()
                        specialPage = "history"
                    },
                )
            }
        }

        // Translucent Spotify Gradient Fade + Mini-Player + Bottom Bar OVER scrolling content
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.32f to Color(0xCC000000),
                        0.72f to Color(0xF2000000),
                        1f to SpColors.Background,
                    ),
                ),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Spacer(Modifier.height(14.dp))
                if (playerState.song != null) {
                    SpotifyMiniPlayer(
                        playerState = playerState,
                        liked = isSongLiked(playerState.song),
                        onToggleLike = { toggleSongLike(playerState.song) },
                        onTogglePlay = { controller?.let { if (it.isPlaying) it.pause() else it.play() } },
                        onNext = { controller?.seekToNextMediaItem() },
                        onPrevious = { controller?.seekToPreviousMediaItem() },
                        onExpand = { showNowPlaying = true },
                    )
                    Spacer(Modifier.height(2.dp))
                }
                SpotifyBottomBar(
                    currentTab = currentTab,
                    onSelectTab = { tab ->
                        currentTab = tab
                        specialPage = null
                        if (detailStack.isNotEmpty()) viewModel.clearDetail()
                    },
                )
            }
        }

        // Left Slide-In Spotify Account Drawer
        AnimatedVisibility(
            visible = drawerOpen,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.6f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { drawerOpen = false },
                    ),
            )
        }
        AnimatedVisibility(
            visible = drawerOpen,
            enter = slideInHorizontally { -it },
            exit = slideOutHorizontally { -it },
        ) {
            SpotifyAccountDrawer(
                account = account,
                signedIn = signedIn,
                spotifyConnected = spotifyToken.isNotBlank(),
                channels = channels,
                selectedChannelKey = selectedChannelKey,
                googleAccounts = googleAccounts,
                activeAccountId = activeAccountId,
                onClose = { drawerOpen = false },
                onSignInYouTube = { showYtLogin = true },
                onSelectChannel = viewModel::selectChannel,
                onSwitchGoogleAccount = viewModel::switchAccount,
                onSignOutYouTube = viewModel::signOut,
                onConnectSpotify = { showSpotifyLogin = true },
                onOpenHistory = {
                    viewModel.loadHistory()
                    specialPage = "history"
                },
                onOpenDownloads = { specialPage = "downloads" },
                onOpenEqualizer = { showEqualizer = true },
                onOpenSettings = { showSettings = true },
            )
        }

        // Settings Screen Overlay
        AnimatedVisibility(
            visible = showSettings,
            enter = slideInHorizontally { it },
            exit = slideOutHorizontally { it },
        ) {
            SpotifySettingsScreen(
                account = account,
                signedIn = signedIn,
                downloadedCount = savedDownloads.size,
                onBack = { showSettings = false },
                onSignInYouTube = { showYtLogin = true },
                onSignOutYouTube = viewModel::signOut,
                onConnectSpotify = { showSpotifyLogin = true },
                onOpenEqualizer = { showEqualizer = true },
                onOpenSleepTimer = { showSleepTimer = true },
                onOpenDownloads = {
                    showSettings = false
                    specialPage = "downloads"
                },
            )
        }

        // Equalizer Overlay (reuses BitChord's full DSP EqualizerScreen on Spotify AMOLED base)
        AnimatedVisibility(
            visible = showEqualizer,
            enter = slideInVertically { it },
            exit = slideOutVertically { it },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(SpColors.Background)
                    .statusBarsPadding()
                    .navigationBarsPadding(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { showEqualizer = false }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = SpColors.White)
                    }
                    Text("Equalizer", color = SpColors.White, fontFamily = FigtreeFamily, fontWeight = FontWeight.Bold, fontSize = 19.sp)
                }
                EqualizerScreen(contentPadding = PaddingValues(bottom = 32.dp))
            }
        }

        // Fullscreen Spotify Now Playing Sheet
        AnimatedVisibility(
            visible = showNowPlaying && playerState.song != null,
            enter = slideInVertically { it },
            exit = slideOutVertically { it },
        ) {
            SpotifyNowPlayingScreen(
                playerState = playerState,
                liked = playerState.song?.let(isSongLiked) == true,
                shuffleEnabled = shuffleEnabled,
                lyrics = lyrics,
                lyricsChecked = lyricsChecked,
                onDismiss = { showNowPlaying = false },
                onTogglePlay = { controller?.let { if (it.isPlaying) it.pause() else it.play() } },
                onNext = { controller?.seekToNextMediaItem() },
                onPrevious = { controller?.seekToPreviousMediaItem() },
                onSeekTo = { controller?.seekTo(it) },
                onToggleLike = { playerState.song?.let(toggleSongLike) },
                onToggleShuffle = { controller?.toggleShuffle() },
                onCycleRepeat = {
                    controller?.let { c ->
                        c.repeatMode = when (c.repeatMode) {
                            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                            else -> Player.REPEAT_MODE_OFF
                        }
                    }
                },
                onOpenQueue = { showQueue = true },
                onOpenEqualizer = { showEqualizer = true },
                onOpenSleepTimer = { showSleepTimer = true },
                onOpenArtist = { song ->
                    val ref = song.artists.firstOrNull { it.browseId != null }
                    val id = ref?.browseId ?: song.artistId
                    if (id != null) {
                        showNowPlaying = false
                        handleOpenDetail(id, ref?.name ?: song.artist, "", null, BrowseType.ARTIST)
                    }
                },
                onOpenMenu = { song -> menuSong = song to false },
                onShare = shareSong,
            )
        }

        // Root overlay: YouTube Music Google WebView Login (never inside Haze layer!)
        if (showYtLogin) {
            var captureSeq by remember { mutableIntStateOf(0) }
            var pageReady by remember { mutableStateOf(false) }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(SpColors.Surface)
                    .statusBarsPadding()
                    .navigationBarsPadding(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { showYtLogin = false }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Close", tint = SpColors.White)
                    }
                    Text(
                        "YouTube Music Sign In",
                        color = SpColors.White,
                        fontFamily = FigtreeFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        modifier = Modifier.weight(1f),
                    )
                    if (pageReady) {
                        Button(
                            onClick = { captureSeq++ },
                            colors = ButtonDefaults.buttonColors(containerColor = SpColors.Green, contentColor = SpColors.Background),
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        ) {
                            Text("Confirm", fontFamily = FigtreeFamily, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                YtMusicLoginScreen(
                    mode = WebSessionMode.SIGN_IN,
                    captureRequest = captureSeq,
                    onPageReady = { ready -> pageReady = ready },
                    onCaptured = { session ->
                        viewModel.onWebSession(session, WebSessionMode.SIGN_IN) { ok ->
                            Toast.makeText(
                                context,
                                if (ok) "YouTube Music connected!" else "Couldn't verify account, try again",
                                Toast.LENGTH_SHORT,
                            ).show()
                            if (ok) showYtLogin = false
                        }
                    },
                    onCaptureUnavailable = {
                        Toast.makeText(context, "Sign in on YouTube Music first, then tap Confirm", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Root overlay: Spotify WebView Login (captures sp_dc cookie!)
        if (showSpotifyLogin) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(SpColors.Surface)
                    .statusBarsPadding()
                    .navigationBarsPadding(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { showSpotifyLogin = false }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Close", tint = SpColors.White)
                    }
                    Text(
                        "Connect Spotify Account",
                        color = SpColors.White,
                        fontFamily = FigtreeFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                    )
                }
                SpotifyLoginScreen(
                    onConnected = { spDc ->
                        AppSettings.setSpotifySpdcToken(spDc)
                        showSpotifyLogin = false
                        Toast.makeText(context, "Spotify connected! Your playlists are syncing.", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }

    // Bottom Sheets & Dialogs
    menuSong?.let { (song, canRemove) ->
        SpotifySongMenuSheet(
            song = song,
            isLiked = isSongLiked(song),
            isDownloaded = song.videoId in downloadedIds,
            canRemoveFromPlaylist = canRemove,
            onDismiss = { menuSong = null },
            onToggleLike = { toggleSongLike(song) },
            onAddToPlaylist = { pickerSong = song },
            onStartRadio = {
                playSingleSong(song.copy(radioName = song.title), PlaybackSourceType.SHARED_LINK, "${song.title} Radio")
            },
            onPlayNext = {
                controller?.let { c ->
                    val idx = QueueCoordinator.findUserQueueInsertionIndex(playerState.queue, c.currentMediaItemIndex, isNext = true)
                    c.addMediaItem(idx.coerceIn(0, c.mediaItemCount), song.toMediaItem())
                    Toast.makeText(context, "Playing next", Toast.LENGTH_SHORT).show()
                }
            },
            onAddToQueue = {
                controller?.let { c ->
                    c.addMediaItem(song.toMediaItem())
                    Toast.makeText(context, "Added to queue", Toast.LENGTH_SHORT).show()
                }
            },
            onToggleDownload = {
                if (song.videoId in downloadedIds) {
                    scope.launch {
                        Downloads.delete(context, song.videoId)
                        Toast.makeText(context, "Removed download", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    Downloads.enqueue(context, song, song.playbackSource)
                    Toast.makeText(context, "Downloading…", Toast.LENGTH_SHORT).show()
                }
            },
            onGoToArtist = {
                val ref = song.artists.firstOrNull { it.browseId != null }
                val id = ref?.browseId ?: song.artistId
                if (id != null) handleOpenDetail(id, ref?.name ?: song.artist, "", null, BrowseType.ARTIST)
            },
            onGoToAlbum = song.albumId?.let { aId ->
                { handleOpenDetail(aId, song.albumName ?: song.title, song.artist, song.thumbnailUrl, BrowseType.ALBUM) }
            },
            onRemoveFromPlaylist = activeDetail?.browseId?.let { bId ->
                { viewModel.removeFromPlaylist(bId, song) }
            },
            onShare = { shareSong(song) },
        )
    }

    pickerSong?.let { song ->
        SpotifyPlaylistPickerSheet(
            ytPlaylists = ytPlaylists,
            offlinePlaylists = offlinePlaylists,
            signedIn = signedIn,
            onDismiss = { pickerSong = null },
            onCreateNew = { showCreatePlaylist = true },
            onPickYtPlaylist = { pl ->
                viewModel.addToPlaylists(listOf(pl), song)
                Toast.makeText(context, "Added to ${pl.title}", Toast.LENGTH_SHORT).show()
            },
            onPickOfflinePlaylist = { pl ->
                OfflinePlaylists.add(listOf(pl.id), listOf(song))
                Toast.makeText(context, "Added to ${pl.title}", Toast.LENGTH_SHORT).show()
            },
        )
    }

    if (showCreatePlaylist) {
        SpotifyCreatePlaylistDialog(
            signedIn = signedIn,
            onDismiss = { showCreatePlaylist = false },
            onCreate = { title, privacy, syncYt ->
                if (syncYt) {
                    viewModel.createPlaylist(title, privacy, pickerSong)
                } else {
                    OfflinePlaylists.create(title, listOfNotNull(pickerSong))
                }
                Toast.makeText(context, "Created \"$title\"", Toast.LENGTH_SHORT).show()
            },
        )
    }

    if (showQueue) {
        SpotifyQueueSheet(
            playerState = playerState,
            shuffleEnabled = shuffleEnabled,
            autoplayEnabled = autoplayEnabled,
            onDismiss = { showQueue = false },
            onToggleShuffle = { controller?.toggleShuffle() },
            onCycleRepeat = {
                controller?.let { c ->
                    c.repeatMode = when (c.repeatMode) {
                        Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                        Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                        else -> Player.REPEAT_MODE_OFF
                    }
                }
            },
            onToggleAutoplay = { controller?.toggleAutoplay() },
            onJumpTo = { idx -> controller?.seekTo(idx, 0L) },
            onRemove = { idx, song ->
                scope.launch { controller?.removeQueueItemWithUndo(idx, song) }
            },
            onClearUserQueue = {
                scope.launch { controller?.clearUserQueueWithUndo() }
            },
        )
    }

    if (showSleepTimer) {
        SpotifySleepTimerSheet(
            activeMinutes = sleepMinutes,
            afterTrack = sleepAfterTrack,
            onDismiss = { showSleepTimer = false },
        )
    }

    renameTarget?.let { pl ->
        var newName by remember(pl.playlistId) { mutableStateOf(pl.title) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = SpColors.Card,
            titleContentColor = SpColors.White,
            title = { Text("Rename playlist", fontFamily = FigtreeFamily, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SpColors.Green,
                        unfocusedBorderColor = SpColors.TextTertiary,
                        focusedTextColor = SpColors.White,
                        unfocusedTextColor = SpColors.White,
                    ),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newName.isNotBlank()) viewModel.renamePlaylist(pl, newName.trim())
                        renameTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SpColors.Green, contentColor = SpColors.Background),
                    shape = CircleShape,
                ) { Text("Save", fontFamily = FigtreeFamily, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Cancel", color = SpColors.TextSecondary) }
            },
        )
    }

    deleteTarget?.let { pl ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = SpColors.Card,
            titleContentColor = SpColors.White,
            title = { Text("Delete \"${pl.title}\"?", fontFamily = FigtreeFamily, fontWeight = FontWeight.Bold) },
            text = { Text("This removes the playlist from your library.", color = SpColors.TextSecondary, fontFamily = FigtreeFamily) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deletePlaylist(pl)
                        deleteTarget = null
                        viewModel.closeDetail()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SpColors.Danger, contentColor = SpColors.White),
                    shape = CircleShape,
                ) { Text("Delete", fontFamily = FigtreeFamily, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Cancel", color = SpColors.TextSecondary) }
            },
        )
    }
}
