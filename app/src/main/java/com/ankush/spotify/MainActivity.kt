package com.ankush.spotify

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ankush.spotify.data.YouTubeMusicEngine
import com.ankush.spotify.model.AudioQuality
import com.ankush.spotify.model.BrowseType
import com.ankush.spotify.model.DetailTarget
import com.ankush.spotify.model.RootTab
import com.ankush.spotify.model.Song
import com.ankush.spotify.ui.MainViewModel
import com.ankush.spotify.ui.components.AddToPlaylistSheet
import com.ankush.spotify.ui.components.CreatePlaylistDialog
import com.ankush.spotify.ui.components.CreateSheet
import com.ankush.spotify.ui.components.EqualizerSheet
import com.ankush.spotify.ui.components.ProfileDrawer
import com.ankush.spotify.ui.components.SleepTimerSheet
import com.ankush.spotify.ui.components.SongMenuSheet
import com.ankush.spotify.ui.components.SpeedSheet
import com.ankush.spotify.ui.components.SpotifyBottomNavBar
import com.ankush.spotify.ui.components.SpotifyMiniPlayer
import com.ankush.spotify.ui.components.YouTubeLinkDialog
import com.ankush.spotify.ui.screens.ArtistScreen
import com.ankush.spotify.ui.screens.DetailScreen
import com.ankush.spotify.ui.screens.HomeScreen
import com.ankush.spotify.ui.screens.LibraryScreen
import com.ankush.spotify.ui.screens.NowPlayingScreen
import com.ankush.spotify.ui.screens.SearchScreen
import com.ankush.spotify.ui.screens.SettingsScreen
import com.ankush.spotify.ui.theme.SpotifyTheme
import com.ankush.spotify.ui.theme.SpotifyTokens
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {
    private val incomingLink = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        captureLinkIntent(intent)
        setContent {
            SpotifyTheme {
                SpotifyRootApp(
                    incomingLinkFlow = incomingLink,
                    onConsumeIncomingLink = { incomingLink.value = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        captureLinkIntent(intent)
    }

    private fun captureLinkIntent(intent: Intent?) {
        if (intent == null) return
        val raw = when (intent.action) {
            Intent.ACTION_VIEW -> intent.dataString
            Intent.ACTION_SEND -> if (intent.type?.startsWith("text/") == true) {
                intent.getStringExtra(Intent.EXTRA_TEXT)
            } else null
            else -> null
        }
        if (
            !raw.isNullOrBlank() &&
            (YouTubeMusicEngine.isYouTubeUrl(raw) || com.ankush.spotify.data.SpotifyImportClient.isSpotifyUrl(raw))
        ) {
            incomingLink.value = raw
        }
    }
}

@Composable
private fun SpotifyRootApp(
    incomingLinkFlow: MutableStateFlow<String?>,
    onConsumeIncomingLink: () -> Unit,
    vm: MainViewModel = viewModel(),
) {
    val context = LocalContext.current
    val pendingLink by incomingLinkFlow.collectAsState()

    val selectedTab by vm.selectedTab.collectAsState()
    val detailStack by vm.detailStack.collectAsState()
    val detailSongs by vm.detailSongs.collectAsState()
    val artistPage by vm.artistPage.collectAsState()
    val detailLoading by vm.detailLoading.collectAsState()
    val showPlayer by vm.showPlayer.collectAsState()

    val homeChip by vm.homeChip.collectAsState()
    val homeShelves by vm.homeShelves.collectAsState()
    val homeLoading by vm.homeLoading.collectAsState()
    val homeError by vm.homeError.collectAsState()

    val searchQuery by vm.searchQuery.collectAsState()
    val searchFilter by vm.searchFilter.collectAsState()
    val searchResults by vm.searchResults.collectAsState()
    val searchSuggestions by vm.searchSuggestions.collectAsState()
    val recentSearches by vm.recentSearches.collectAsState()
    val searchLoading by vm.searchLoading.collectAsState()

    val likedSongs by vm.likedSongs.collectAsState()
    val likedIds by vm.likedIds.collectAsState()
    val playlists by vm.playlists.collectAsState()
    val downloadedSongs by vm.downloadedSongs.collectAsState()
    val downloadedIds by vm.downloads.downloadedIds.collectAsState()
    val activeDownloads by vm.downloads.active.collectAsState()
    val localSongs by vm.localSongs.collectAsState()
    val history by vm.history.collectAsState()
    val savedCollections by vm.savedCollections.collectAsState()

    val currentSong by vm.currentSong.collectAsState()
    val currentArtistCard by vm.currentArtistCard.collectAsState()
    val isPlaying by vm.isPlaying.collectAsState()
    val isBuffering by vm.isBuffering.collectAsState()
    val positionMs by vm.positionMs.collectAsState()
    val durationMs by vm.durationMs.collectAsState()
    val queue by vm.queue.collectAsState()
    val queueIndex by vm.queueIndex.collectAsState()
    val shuffleEnabled by vm.shuffleEnabled.collectAsState()
    val repeatMode by vm.repeatMode.collectAsState()

    val lyrics by vm.lyrics.collectAsState()
    val lyricsLoading by vm.lyricsLoading.collectAsState()
    val sleepRemaining by vm.sleepRemainingText.collectAsState()
    val notice by vm.notice.collectAsState()

    val quality by vm.settings.audioQuality.collectAsState()
    val autoplay by vm.settings.autoplay.collectAsState()
    val speed by vm.settings.playbackSpeed.collectAsState()
    val eqEnabled by vm.equalizer.enabled.collectAsState()
    val eqPreset by vm.equalizer.preset.collectAsState()
    val eqBands by vm.equalizer.bands.collectAsState()
    val bassBoost by vm.equalizer.bassBoostStrength.collectAsState()
    val loudnessGain by vm.equalizer.loudnessGain.collectAsState()
    val ytAccountState by vm.ytAccountState.collectAsState()
    val ytSyncing by vm.ytSyncing.collectAsState()

    var showDrawer by remember { mutableStateOf(false) }
    var showYtLogin by remember { mutableStateOf(false) }
    var showSpotifyLogin by remember { mutableStateOf(false) }
    var showCreateSheet by remember { mutableStateOf(false) }
    var showCreatePlaylist by remember { mutableStateOf(false) }
    var showLinkDialog by remember { mutableStateOf(false) }
    var showEqualizer by remember { mutableStateOf(false) }
    var showSpeed by remember { mutableStateOf(false) }
    var showSleepTimer by remember { mutableStateOf(false) }
    var menuSong by remember { mutableStateOf<Song?>(null) }
    var playlistTargetSong by remember { mutableStateOf<Song?>(null) }

    val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    val audioPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) vm.scanLocalFiles() else vm.showNotice("Storage permission needed for local files")
    }
    val notifPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { _ -> }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        if (ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED) {
            vm.scanLocalFiles()
        }
    }

    LaunchedEffect(pendingLink) {
        val raw = pendingLink ?: return@LaunchedEffect
        onConsumeIncomingLink()
        vm.openYouTubeLink(raw, importPlaylist = false)
    }

    LaunchedEffect(notice) {
        val msg = notice ?: return@LaunchedEffect
        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        vm.clearNotice()
    }

    val openLocalFiles: () -> Unit = {
        if (ContextCompat.checkSelfPermission(context, audioPermission) != PackageManager.PERMISSION_GRANTED) {
            audioPermLauncher.launch(audioPermission)
        }
        vm.openDetail(DetailTarget.LocalFiles)
    }

    val activeDetail = detailStack.lastOrNull()
    BackHandler(enabled = !showPlayer && !showDrawer && !showYtLogin && !showSpotifyLogin && (activeDetail != null || selectedTab != RootTab.HOME)) {
        if (!vm.popDetail()) vm.selectTab(RootTab.HOME)
    }

    val bottomPadding = if (currentSong != null) 146.dp else 82.dp

    Box(Modifier.fillMaxSize().background(SpotifyTokens.Bg)) {
        // Base tab content with smooth crossfade
        AnimatedContent(
            targetState = selectedTab,
            transitionSpec = {
                (fadeIn(tween(180, easing = FastOutSlowInEasing))) togetherWith
                    (fadeOut(tween(120, easing = FastOutSlowInEasing)))
            },
            label = "rootTab",
        ) { tab ->
            when (tab) {
                RootTab.HOME -> HomeScreen(
                    selectedChip = homeChip,
                    shelves = homeShelves,
                    history = history,
                    isLoading = homeLoading,
                    error = homeError,
                    currentSong = currentSong,
                    isPlaying = isPlaying,
                    bottomPadding = bottomPadding,
                    onChipSelect = { vm.loadHome(it, force = false) },
                    onRefresh = { vm.loadHome(homeChip, force = true) },
                    onAvatarClick = { showDrawer = true },
                    onSongClick = vm::playQueue,
                    onCollectionClick = { vm.openDetail(DetailTarget.RemoteCollection(it)) },
                    onSongMenu = { menuSong = it },
                )
                RootTab.SEARCH -> SearchScreen(
                    query = searchQuery,
                    filter = searchFilter,
                    results = searchResults,
                    suggestions = searchSuggestions,
                    recentSearches = recentSearches,
                    isLoading = searchLoading,
                    currentSong = currentSong,
                    isPlaying = isPlaying,
                    downloadedIds = downloadedIds,
                    bottomPadding = bottomPadding,
                    onQueryChange = vm::onSearchQueryChange,
                    onSubmit = vm::submitSearch,
                    onFilterChange = vm::setSearchFilter,
                    onRemoveRecent = vm::removeRecentSearch,
                    onClearRecent = vm::clearRecentSearches,
                    onSongClick = { vm.playSingleAndRadio(it, "Search") },
                    onSongMenu = { menuSong = it },
                    onCollectionClick = { vm.openDetail(DetailTarget.RemoteCollection(it)) },
                    onAvatarClick = { showDrawer = true },
                    onOpenLinkDialog = { showLinkDialog = true },
                    onOpenYouTubeLink = vm::openYouTubeLink,
                )
                RootTab.LIBRARY -> LibraryScreen(
                    likedCount = likedSongs.size,
                    downloadsCount = downloadedSongs.size,
                    localCount = localSongs.size,
                    historyCount = history.size,
                    playlists = playlists,
                    savedCollections = savedCollections,
                    ytAccountState = ytAccountState,
                    ytSyncing = ytSyncing,
                    bottomPadding = bottomPadding,
                    onAvatarClick = { showDrawer = true },
                    onOpenYtLogin = { showYtLogin = true },
                    onOpenSpotifyLogin = { showSpotifyLogin = true },
                    onSyncYt = { vm.syncYouTubeAccount(showSuccessToast = true) },
                    onOpenLinkDialog = { showLinkDialog = true },
                    onSearchClick = { vm.selectTab(RootTab.SEARCH) },
                    onCreatePlaylist = { showCreatePlaylist = true },
                    onOpenTarget = { target ->
                        if (target == DetailTarget.LocalFiles) openLocalFiles() else vm.openDetail(target)
                    },
                )
                RootTab.SETTINGS -> SettingsScreen(
                    quality = quality,
                    autoplay = autoplay,
                    speed = speed,
                    offlineSizeLabel = vm.offlineStorageMb(),
                    cacheSizeLabel = vm.streamCacheMb(),
                    sleepRemaining = sleepRemaining,
                    ytAccountState = ytAccountState,
                    ytSyncing = ytSyncing,
                    bottomPadding = bottomPadding,
                    onBack = { vm.selectTab(RootTab.HOME) },
                    onOpenYtLogin = { showYtLogin = true },
                    onOpenSpotifyLogin = { showSpotifyLogin = true },
                    onSyncYt = { vm.syncYouTubeAccount(showSuccessToast = true) },
                    onSignOutYt = vm::signOutYouTube,
                    onOpenLinkDialog = { showLinkDialog = true },
                    onCycleQuality = {
                        val entries = AudioQuality.entries
                        vm.setAudioQuality(entries[(quality.ordinal + 1) % entries.size])
                    },
                    onToggleAutoplay = vm::setAutoplay,
                    onOpenSpeed = { showSpeed = true },
                    onOpenEqualizer = { showEqualizer = true },
                    onOpenSleepTimer = { showSleepTimer = true },
                    onScanLocal = {
                        if (ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED) {
                            vm.scanLocalFiles()
                        } else {
                            audioPermLauncher.launch(audioPermission)
                        }
                    },
                    onClearCache = vm::clearStreamCache,
                    onClearDownloads = vm::clearAllDownloads,
                    onClearHistory = vm::clearHistory,
                    onExportBackup = {
                        val json = vm.exportLibraryBackup()
                        context.startActivity(
                            Intent.createChooser(
                                Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "Spotify Library Backup")
                                    putExtra(Intent.EXTRA_TEXT, json)
                                },
                                "Export library backup",
                            ),
                        )
                    },
                )
            }
        }

        // Opaque horizontal slide-over Detail / Artist pages on top of tabs
        AnimatedContent(
            targetState = activeDetail,
            transitionSpec = {
                if (targetState != null && initialState == null) {
                    slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { it } togetherWith
                        fadeOut(tween(120))
                } else if (targetState == null && initialState != null) {
                    fadeIn(tween(120)) togetherWith
                        slideOutHorizontally(tween(220, easing = FastOutSlowInEasing)) { it }
                } else if (targetState != null && initialState != null) {
                    slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { it / 2 } togetherWith
                        slideOutHorizontally(tween(180, easing = FastOutSlowInEasing)) { -it / 4 }
                } else {
                    fadeIn(tween(1)) togetherWith fadeOut(tween(1))
                }
            },
            label = "detailSlide",
        ) { detail ->
            if (detail is DetailTarget.RemoteCollection && detail.item.type == BrowseType.ARTIST) {
                val isFollowing = savedCollections.any { it.id == detail.item.id }
                ArtistScreen(
                    data = artistPage,
                    fallbackTitle = detail.item.title,
                    fallbackArt = detail.item.artworkUrl,
                    isLoading = detailLoading,
                    isFollowing = isFollowing,
                    currentSong = currentSong,
                    isPlaying = isPlaying,
                    downloadedIds = downloadedIds,
                    bottomPadding = bottomPadding,
                    onBack = { vm.popDetail() },
                    onToggleFollow = { vm.toggleSaveCollection(detail.item) },
                    onPlayTop = vm::playQueue,
                    onSongMenu = { menuSong = it },
                    onOpenAlbum = { album -> vm.openDetail(DetailTarget.RemoteCollection(album)) },
                )
            } else if (detail != null) {
                val isSaved = if (detail is DetailTarget.RemoteCollection) {
                    savedCollections.any { it.id == detail.item.id }
                } else false
                DetailScreen(
                    target = detail,
                    songs = detailSongs,
                    isLoading = detailLoading,
                    isSaved = isSaved,
                    currentSong = currentSong,
                    isPlaying = isPlaying,
                    downloadedIds = downloadedIds,
                    activeDownloads = activeDownloads,
                    bottomPadding = bottomPadding,
                    onBack = { vm.popDetail() },
                    onPlayAll = vm::playQueue,
                    onSongMenu = { menuSong = it },
                    onToggleSave = if (detail is DetailTarget.RemoteCollection) {
                        { vm.toggleSaveCollection(detail.item) }
                    } else null,
                    onDownloadAll = {
                        val toGet = detailSongs.filter { !it.isLocal && it.id !in downloadedIds }
                        if (toGet.isEmpty()) {
                            vm.showNotice("All songs already offline")
                        } else {
                            toGet.take(10).forEach { vm.downloadSong(it) }
                            vm.showNotice("Downloading ${toGet.take(10).size} songs…")
                        }
                    },
                    onDeletePlaylist = if (detail is DetailTarget.UserPlaylist) {
                        { vm.deletePlaylist(detail.playlistId) }
                    } else null,
                    onScanLocal = if (detail == DetailTarget.LocalFiles) {
                        {
                            if (ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED) {
                                vm.scanLocalFiles()
                            } else {
                                audioPermLauncher.launch(audioPermission)
                            }
                        }
                    } else null,
                )
            }
        }

        // Bottom flush Spotify MiniPlayer + 4-tab navigation bar
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
            currentSong?.let { song ->
                val frac = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
                SpotifyMiniPlayer(
                    song = song,
                    isPlaying = isPlaying,
                    isBuffering = isBuffering,
                    isLiked = song.id in likedIds,
                    progress = frac,
                    onPlayPause = vm::togglePlayPause,
                    onNext = vm::next,
                    onPrevious = vm::previous,
                    onToggleLike = { vm.toggleLike(song) },
                    onOpenEq = { showEqualizer = true },
                    onExpand = { vm.setPlayerVisible(true) },
                )
                Spacer(Modifier.height(4.dp))
            }
            SpotifyBottomNavBar(
                selectedTab = selectedTab,
                onSelectTab = vm::selectTab,
                onOpenCreate = { showCreateSheet = true },
            )
        }

        // Slide-in Profile Drawer
        ProfileDrawer(
            visible = showDrawer,
            ytAccountState = ytAccountState,
            ytSyncing = ytSyncing,
            onDismiss = { showDrawer = false },
            onOpenYtLogin = { showYtLogin = true },
            onOpenSpotifyLogin = { showSpotifyLogin = true },
            onSyncYt = { vm.syncYouTubeAccount(showSuccessToast = true) },
            onSignOutYt = vm::signOutYouTube,
            onOpenLink = { showLinkDialog = true },
            onOpenHistory = { vm.openDetail(DetailTarget.History) },
            onOpenDownloads = { vm.openDetail(DetailTarget.Downloads) },
            onOpenLocalFiles = openLocalFiles,
            onOpenEqualizer = { showEqualizer = true },
            onOpenSettings = { vm.selectTab(RootTab.SETTINGS) },
        )

        // Fullscreen Scrollable Now Playing Sheet (solid opaque slide-up, zero bleed-through)
        AnimatedVisibility(
            visible = showPlayer && currentSong != null,
            enter = slideInVertically(
                animationSpec = tween(
                    durationMillis = 280,
                    easing = FastOutSlowInEasing,
                ),
                initialOffsetY = { it },
            ),
            exit = slideOutVertically(
                animationSpec = tween(
                    durationMillis = 240,
                    easing = FastOutSlowInEasing,
                ),
                targetOffsetY = { it },
            ),
        ) {
            currentSong?.let { song ->
                NowPlayingScreen(
                    song = song,
                    artistCard = currentArtistCard,
                    isPlaying = isPlaying,
                    isBuffering = isBuffering,
                    positionMs = positionMs,
                    durationMs = durationMs,
                    queue = queue,
                    queueIndex = queueIndex,
                    shuffleEnabled = shuffleEnabled,
                    repeatMode = repeatMode,
                    isLiked = song.id in likedIds,
                    isDownloaded = song.id in downloadedIds,
                    lyricsResult = lyrics,
                    lyricsLoading = lyricsLoading,
                    sleepRemaining = sleepRemaining,
                    onClose = { vm.setPlayerVisible(false) },
                    onPlayPause = vm::togglePlayPause,
                    onNext = vm::next,
                    onPrevious = vm::previous,
                    onSeekFraction = vm::seekToFraction,
                    onSeekMs = vm::seekToMs,
                    onToggleLike = { vm.toggleLike(song) },
                    onEnsureLiked = { vm.ensureLiked(song) },
                    onDownload = { vm.downloadSong(song) },
                    onToggleShuffle = vm::toggleShuffle,
                    onCycleRepeat = vm::cycleRepeat,
                    onJumpToQueue = vm::jumpToQueueIndex,
                    onClearQueue = vm::clearUpcomingQueue,
                    onOpenMenu = { menuSong = song },
                    onOpenArtist = { name -> vm.openArtistByName(name) },
                    onOpenEqualizer = { showEqualizer = true },
                    onOpenSleepTimer = { showSleepTimer = true },
                )
            }
        }

        // In-App YouTube Music Sign-In overlay
        AnimatedVisibility(
            visible = showYtLogin,
            enter = slideInVertically(tween(260, easing = FastOutSlowInEasing)) { it },
            exit = slideOutVertically(tween(220, easing = FastOutSlowInEasing)) { it },
        ) {
            com.ankush.spotify.ui.screens.YouTubeMusicLoginScreen(
                onSignedIn = { session ->
                    showYtLogin = false
                    vm.onYouTubeSignedIn(session)
                },
                onClose = { showYtLogin = false },
            )
        }

        // In-App Spotify Login & Playlist/Likes Importer overlay
        AnimatedVisibility(
            visible = showSpotifyLogin,
            enter = slideInVertically(tween(260, easing = FastOutSlowInEasing)) { it },
            exit = slideOutVertically(tween(220, easing = FastOutSlowInEasing)) { it },
        ) {
            com.ankush.spotify.ui.screens.SpotifyWebImportScreen(
                onImportLink = { url ->
                    showSpotifyLogin = false
                    vm.importSpotifyLink(url)
                },
                onImportScrapedTracks = { title, tracks, intoLiked ->
                    showSpotifyLogin = false
                    vm.importSpotifyTracks(title, tracks, intoLiked)
                },
                onClose = { showSpotifyLogin = false },
            )
        }
    }

    if (showCreateSheet) {
        CreateSheet(
            onDismiss = { showCreateSheet = false },
            onCreatePlaylist = { showCreatePlaylist = true },
            onOpenSpotifyLogin = { showSpotifyLogin = true },
            onOpenLink = { showLinkDialog = true },
            onOpenLocalFiles = openLocalFiles,
            onOpenDownloads = { vm.openDetail(DetailTarget.Downloads) },
        )
    }

    if (showCreatePlaylist) {
        CreatePlaylistDialog(
            onDismiss = { showCreatePlaylist = false },
            onCreate = { vm.createPlaylist(it) },
        )
    }

    if (showLinkDialog) {
        YouTubeLinkDialog(
            onDismiss = { showLinkDialog = false },
            onOpenSongOrPlaylist = { raw, importPl -> vm.openYouTubeLink(raw, importPlaylist = importPl) },
            onOpenSpotifyLogin = { showSpotifyLogin = true },
        )
    }

    menuSong?.let { s ->
        val plTarget = activeDetail as? DetailTarget.UserPlaylist
        SongMenuSheet(
            song = s,
            isLiked = s.id in likedIds,
            isDownloaded = s.id in downloadedIds,
            sleepRemaining = sleepRemaining,
            speed = speed,
            onDismiss = { menuSong = null },
            onToggleLike = { vm.toggleLike(s) },
            onAddToPlaylist = { playlistTargetSong = s },
            onRemoveFromPlaylist = if (plTarget != null) {
                { vm.removeSongFromPlaylist(plTarget.playlistId, s) }
            } else null,
            onPlayNext = { vm.addToQueueNext(s) },
            onAddToQueue = { vm.addToQueueEnd(s) },
            onStartRadio = { vm.startRadioFromSong(s) },
            onOpenArtist = { vm.openArtistByName(s.artist) },
            onDownload = { vm.downloadSong(s) },
            onOpenEqualizer = { showEqualizer = true },
            onOpenSpeed = { showSpeed = true },
            onOpenSleepTimer = { showSleepTimer = true },
            onShare = {
                val link = if (!s.isLocal) "https://music.youtube.com/watch?v=${s.id}" else s.title
                context.startActivity(
                    Intent.createChooser(
                        Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, "${s.title} — ${s.artist}\n$link")
                        },
                        "Share song",
                    ),
                )
            },
        )
    }

    playlistTargetSong?.let { s ->
        AddToPlaylistSheet(
            playlists = playlists,
            onDismiss = { playlistTargetSong = null },
            onCreateNew = { showCreatePlaylist = true },
            onPick = { pl -> vm.addSongToPlaylist(pl.id, s) },
        )
    }

    if (showEqualizer) {
        EqualizerSheet(
            enabled = eqEnabled,
            preset = eqPreset,
            bands = eqBands,
            bassBoost = bassBoost,
            loudnessGain = loudnessGain,
            onToggleEnabled = vm::setEqEnabled,
            onSelectPreset = vm::setEqPreset,
            onBandChange = vm::setEqBand,
            onBassChange = vm::setBassBoost,
            onLoudnessChange = vm::setLoudnessBoost,
            onDismiss = { showEqualizer = false },
        )
    }

    if (showSpeed) {
        SpeedSheet(
            currentSpeed = speed,
            onSelect = vm::setPlaybackSpeed,
            onDismiss = { showSpeed = false },
        )
    }

    if (showSleepTimer) {
        SleepTimerSheet(
            remaining = sleepRemaining,
            onSelect = vm::setSleepTimer,
            onDismiss = { showSleepTimer = false },
        )
    }
}
