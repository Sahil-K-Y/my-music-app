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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import com.ankush.spotify.ui.screens.ArtistScreen
import com.ankush.spotify.ui.screens.DetailScreen
import com.ankush.spotify.ui.screens.HomeScreen
import com.ankush.spotify.ui.screens.LibraryScreen
import com.ankush.spotify.ui.screens.NowPlayingScreen
import com.ankush.spotify.ui.screens.SearchScreen
import com.ankush.spotify.ui.screens.SettingsScreen
import com.ankush.spotify.ui.theme.SpotifyTheme
import com.ankush.spotify.ui.theme.SpotifyTokens

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SpotifyTheme {
                SpotifyRootApp()
            }
        }
    }
}

@Composable
private fun SpotifyRootApp(vm: MainViewModel = viewModel()) {
    val context = LocalContext.current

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

    var showDrawer by remember { mutableStateOf(false) }
    var showCreateSheet by remember { mutableStateOf(false) }
    var showCreatePlaylist by remember { mutableStateOf(false) }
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
    BackHandler(enabled = !showPlayer && !showDrawer && (activeDetail != null || selectedTab != RootTab.HOME)) {
        if (!vm.popDetail()) vm.selectTab(RootTab.HOME)
    }

    val bottomPadding = if (currentSong != null) 146.dp else 82.dp

    Box(Modifier.fillMaxSize().background(SpotifyTokens.Bg)) {
        if (activeDetail is DetailTarget.RemoteCollection && activeDetail.item.type == BrowseType.ARTIST) {
            val isFollowing = savedCollections.any { it.id == activeDetail.item.id }
            ArtistScreen(
                data = artistPage,
                fallbackTitle = activeDetail.item.title,
                fallbackArt = activeDetail.item.artworkUrl,
                isLoading = detailLoading,
                isFollowing = isFollowing,
                currentSong = currentSong,
                isPlaying = isPlaying,
                downloadedIds = downloadedIds,
                bottomPadding = bottomPadding,
                onBack = { vm.popDetail() },
                onToggleFollow = { vm.toggleSaveCollection(activeDetail.item) },
                onPlayTop = vm::playQueue,
                onSongMenu = { menuSong = it },
                onOpenAlbum = { album -> vm.openDetail(DetailTarget.RemoteCollection(album)) },
            )
        } else if (activeDetail != null) {
            val isSaved = if (activeDetail is DetailTarget.RemoteCollection) {
                savedCollections.any { it.id == activeDetail.item.id }
            } else false
            DetailScreen(
                target = activeDetail,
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
                onToggleSave = if (activeDetail is DetailTarget.RemoteCollection) {
                    { vm.toggleSaveCollection(activeDetail.item) }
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
                onDeletePlaylist = if (activeDetail is DetailTarget.UserPlaylist) {
                    { vm.deletePlaylist(activeDetail.playlistId) }
                } else null,
                onScanLocal = if (activeDetail == DetailTarget.LocalFiles) {
                    {
                        if (ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED) {
                            vm.scanLocalFiles()
                        } else {
                            audioPermLauncher.launch(audioPermission)
                        }
                    }
                } else null,
            )
        } else {
            when (selectedTab) {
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
                )
                RootTab.LIBRARY -> LibraryScreen(
                    likedCount = likedSongs.size,
                    downloadsCount = downloadedSongs.size,
                    localCount = localSongs.size,
                    historyCount = history.size,
                    playlists = playlists,
                    savedCollections = savedCollections,
                    bottomPadding = bottomPadding,
                    onAvatarClick = { showDrawer = true },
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
                    bottomPadding = bottomPadding,
                    onBack = { vm.selectTab(RootTab.HOME) },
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
            onDismiss = { showDrawer = false },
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
                animationSpec = androidx.compose.animation.core.tween(
                    durationMillis = 280,
                    easing = androidx.compose.animation.core.FastOutSlowInEasing,
                ),
                initialOffsetY = { it },
            ),
            exit = slideOutVertically(
                animationSpec = androidx.compose.animation.core.tween(
                    durationMillis = 240,
                    easing = androidx.compose.animation.core.FastOutSlowInEasing,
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
    }

    if (showCreateSheet) {
        CreateSheet(
            onDismiss = { showCreateSheet = false },
            onCreatePlaylist = { showCreatePlaylist = true },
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

    menuSong?.let { s ->
        SongMenuSheet(
            song = s,
            isLiked = s.id in likedIds,
            isDownloaded = s.id in downloadedIds,
            sleepRemaining = sleepRemaining,
            speed = speed,
            onDismiss = { menuSong = null },
            onToggleLike = { vm.toggleLike(s) },
            onAddToPlaylist = { playlistTargetSong = s },
            onPlayNext = { vm.addToQueueNext(s) },
            onAddToQueue = { vm.addToQueueEnd(s) },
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
