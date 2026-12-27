package com.ankush.spotify

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.ankush.spotify.core.model.ItemKind
import com.ankush.spotify.core.model.Track
import com.ankush.spotify.ui.AppTab
import com.ankush.spotify.ui.DetailRoute
import com.ankush.spotify.ui.MainViewModel
import com.ankush.spotify.ui.components.ChannelPickerDialog
import com.ankush.spotify.ui.components.MiniPlayer
import com.ankush.spotify.ui.components.PlaylistPickerSheet
import com.ankush.spotify.ui.components.SongActionsSheet
import com.ankush.spotify.ui.components.SpotifyBottomNav
import com.ankush.spotify.ui.components.TextInputDialog
import com.ankush.spotify.ui.screens.ArtistDetailScreen
import com.ankush.spotify.ui.screens.HomeScreen
import com.ankush.spotify.ui.screens.LibraryScreen
import com.ankush.spotify.ui.screens.NowPlayingScreen
import com.ankush.spotify.ui.screens.PlaylistDetailScreen
import com.ankush.spotify.ui.screens.SearchScreen
import com.ankush.spotify.ui.screens.SettingsScreen
import com.ankush.spotify.ui.screens.SpotifyLoginScreen
import com.ankush.spotify.ui.screens.YtMusicLoginScreen
import com.ankush.spotify.ui.theme.SpColors
import com.ankush.spotify.ui.theme.SpotifyTheme

class MainActivity : ComponentActivity() {

    private val vm: MainViewModel by viewModels()

    private val notifPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.BLACK),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.BLACK),
        )
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        handleIncomingIntent(intent)

        setContent {
            SpotifyTheme {
                SpotifyRootApp(vm)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        val link = when (intent.action) {
            Intent.ACTION_VIEW -> intent.dataString
            Intent.ACTION_SEND -> intent.getStringExtra(Intent.EXTRA_TEXT)
            else -> null
        } ?: return
        vm.openExternalUrl(link)
    }
}

@Composable
private fun SpotifyRootApp(vm: MainViewModel) {
    val context = LocalContext.current
    val tab by vm.tab.collectAsState()
    val backStack by vm.backStack.collectAsState()
    val home by vm.home.collectAsState()
    val search by vm.search.collectAsState()
    val library by vm.library.collectAsState()
    val player by vm.playerState.collectAsState()
    val settings by vm.settingsState.collectAsState()
    val ytState by vm.ytState.collectAsState()
    val spState by vm.spotifyState.collectAsState()
    val likedIds by vm.likedIds.collectAsState()
    val activeDownloads by vm.activeDownloads.collectAsState()
    val playlistDetail by vm.playlistDetail.collectAsState()
    val artistDetail by vm.artistDetail.collectAsState()
    val detailLoading by vm.detailLoading.collectAsState()
    val detailError by vm.detailError.collectAsState()
    val lyrics by vm.lyrics.collectAsState()
    val lyricsLoading by vm.lyricsLoading.collectAsState()
    val channels by vm.channels.collectAsState()

    val downloadedIds = remember(library.downloads) { library.downloads.map { it.id }.toSet() }
    val snackbarHost = remember { SnackbarHostState() }

    var showNowPlaying by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showYtLogin by remember { mutableStateOf(false) }
    var showSpotifyLogin by remember { mutableStateOf(false) }
    var showCreatePlaylist by remember { mutableStateOf(false) }
    var createSeedTrack by remember { mutableStateOf<Track?>(null) }
    var showRenameLocalId by remember { mutableStateOf<Long?>(null) }
    var showPasteSpDc by remember { mutableStateOf(false) }
    var showChannelPicker by remember { mutableStateOf(false) }
    var menuTrack by remember { mutableStateOf<Track?>(null) }
    var pickerTrack by remember { mutableStateOf<Track?>(null) }

    LaunchedEffect(Unit) {
        vm.messages.collect { msg -> snackbarHost.showSnackbar(msg) }
    }

    BackHandler(enabled = showNowPlaying || showSettings || showYtLogin || showSpotifyLogin || backStack.isNotEmpty()) {
        when {
            showYtLogin -> showYtLogin = false
            showSpotifyLogin -> showSpotifyLogin = false
            showNowPlaying -> showNowPlaying = false
            showSettings -> showSettings = false
            else -> vm.popRoute()
        }
    }

    val shareTrack: (Track) -> Unit = { t ->
        val url = if (t.id.startsWith("sp:")) "https://open.spotify.com/track/${t.id.removePrefix("sp:")}"
        else "https://music.youtube.com/watch?v=${t.id}"
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "${t.title} - ${t.artist}\n$url")
        }
        context.startActivity(Intent.createChooser(intent, "Share song"))
    }

    val bottomContentPad = if (player.currentTrack != null) 142.dp else 74.dp

    Box(Modifier.fillMaxSize().background(SpColors.Black)) {
        val topRoute = backStack.lastOrNull()
        AnimatedContent(
            targetState = topRoute ?: tab,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "mainNav",
        ) { target ->
            when (target) {
                is DetailRoute.Artist -> {
                    val artist = artistDetail ?: return@AnimatedContent
                    ArtistDetailScreen(
                        artist = artist,
                        loading = detailLoading,
                        currentTrackId = player.currentTrack?.id,
                        likedIds = likedIds,
                        downloadedIds = downloadedIds,
                        downloadingIds = activeDownloads,
                        onBack = { vm.popRoute() },
                        onToggleFollow = { vm.toggleArtistFollow(artist) },
                        onPlayTrack = { t, ctx -> vm.playTrack(t, ctx) },
                        onOpenCard = { vm.openCard(it) },
                        onTrackMore = { menuTrack = it },
                        bottomPadding = bottomContentPad,
                    )
                }
                is DetailRoute -> {
                    val detail = playlistDetail ?: return@AnimatedContent
                    PlaylistDetailScreen(
                        detail = detail,
                        loading = detailLoading,
                        error = detailError,
                        currentTrackId = player.currentTrack?.id,
                        likedIds = likedIds,
                        downloadedIds = downloadedIds,
                        downloadingIds = activeDownloads,
                        onBack = { vm.popRoute() },
                        onPlayTrack = { t, ctx -> vm.playTrack(t, ctx) },
                        onShufflePlay = { list ->
                            val shuffled = list.shuffled()
                            if (shuffled.isNotEmpty()) vm.playTrack(shuffled.first(), shuffled)
                        },
                        onTrackMore = { menuTrack = it },
                        onToggleSave = { vm.toggleSaveRemotePlaylistOrAlbum(detail) },
                        onRenameLocal = {
                            if (target is DetailRoute.LocalPlaylist) showRenameLocalId = target.localId
                        },
                        onDeleteLocal = {
                            if (target is DetailRoute.LocalPlaylist) vm.deletePlaylist(target.localId)
                        },
                        onImportSpotify = {
                            if (target is DetailRoute.SpotifyList) {
                                vm.playAllSpotifyImported(target.playlist.name, vm.getSpotifyTracksFor(target.playlist.id))
                            }
                        },
                        bottomPadding = bottomContentPad,
                    )
                }
                AppTab.HOME -> HomeScreen(
                    state = home,
                    ytState = ytState,
                    currentTrackId = player.currentTrack?.id,
                    onSelectChip = { vm.loadHome(it) },
                    onRefresh = { vm.loadHome(home.selectedChip, isRefresh = true) },
                    onOpenCard = { vm.openCard(it) },
                    onPlayTrack = { t, ctx -> vm.playTrack(t, ctx) },
                    onOpenSettings = { showSettings = true },
                    onTrackMore = { menuTrack = it },
                    bottomPadding = bottomContentPad,
                )
                AppTab.SEARCH -> SearchScreen(
                    state = search,
                    currentTrackId = player.currentTrack?.id,
                    likedIds = likedIds,
                    downloadedIds = downloadedIds,
                    downloadingIds = activeDownloads,
                    onQueryChange = { vm.onSearchQueryChange(it) },
                    onSubmit = { vm.submitSearch(it) },
                    onSelectFilter = { vm.selectSearchFilter(it) },
                    onPlayTrack = { t, ctx -> vm.playTrack(t, ctx) },
                    onOpenCard = { vm.openCard(it) },
                    onTrackMore = { menuTrack = it },
                    onRemoveHistory = { vm.removeSearchHistory(it) },
                    onClearHistory = { vm.clearSearchHistory() },
                    onOpenDetectedUrl = { vm.openExternalUrl(it) },
                    onLoadMore = { vm.loadMoreSearch() },
                    bottomPadding = bottomContentPad,
                )
                AppTab.LIBRARY -> LibraryScreen(
                    state = library,
                    ytState = ytState,
                    spState = spState,
                    onOpenCard = { vm.openCard(it) },
                    onCreatePlaylist = { createSeedTrack = null; showCreatePlaylist = true },
                    onCycleSort = { vm.cycleLibrarySort() },
                    onSelectFilter = { vm.setLibraryFilter(it) },
                    onOpenYtLogin = { showYtLogin = true },
                    onSyncYt = { vm.syncYouTubeAccount(false) },
                    onOpenSpotifyLogin = { showSpotifyLogin = true },
                    onSyncSpotify = { vm.refreshSpotifyLibrary(false) },
                    onOpenSettings = { showSettings = true },
                    bottomPadding = bottomContentPad,
                )
            }
        }

        // Bottom Mini-Player + Spotify Nav
        Column(Modifier.align(Alignment.BottomCenter)) {
            if (player.currentTrack != null && !showSettings && !showYtLogin && !showSpotifyLogin) {
                MiniPlayer(
                    state = player,
                    isLiked = player.currentTrack!!.id in likedIds,
                    onOpen = { showNowPlaying = true },
                    onPlayPause = { SpotifyApp.instance.playerController.togglePlayPause() },
                    onLike = { vm.toggleLike(player.currentTrack!!) },
                    onNext = { SpotifyApp.instance.playerController.skipNext() },
                    onPrev = { SpotifyApp.instance.playerController.skipPrevious() },
                )
            }
            if (!showSettings && !showYtLogin && !showSpotifyLogin) {
                SpotifyBottomNav(
                    current = tab,
                    onSelect = { selected ->
                        while (vm.popRoute()) Unit
                        vm.selectTab(selected)
                    },
                )
            }
        }

        // Settings overlay
        AnimatedVisibility(showSettings, enter = slideInVertically { it }, exit = slideOutVertically { it }) {
            SettingsScreen(
                settings = settings,
                ytState = ytState,
                spState = spState,
                onBack = { showSettings = false },
                onOpenYtLogin = { showYtLogin = true },
                onSyncYt = { vm.syncYouTubeAccount(false) },
                onPickChannel = {
                    vm.loadAccountChannels()
                    showChannelPicker = true
                },
                onSignOutYt = { vm.signOutYouTube() },
                onOpenSpotifyLogin = { showSpotifyLogin = true },
                onPasteSpotifyToken = { showPasteSpDc = true },
                onSyncSpotify = { vm.refreshSpotifyLibrary(false) },
                onSignOutSpotify = { vm.signOutSpotify() },
                onSelectQuality = { vm.setQuality(it) },
                onToggleAutoPlay = { vm.setAutoPlay(it) },
                onToggleIpv4 = { vm.setPreferIpv4(it) },
                onToggleEq = { vm.setEqEnabled(it) },
                onBassChange = { vm.setBassBoost(it) },
                onLoudnessChange = { vm.setLoudnessBoost(it) },
                onToggleAod = { vm.setAodEnabled(it) },
                onClearCache = { vm.clearStreamCaches() },
                onClearDownloads = { vm.clearAllDownloads() },
                onClearSearchHistory = { vm.clearSearchHistory() },
            )
        }

        // Opaque Full-screen Now Playing Player
        AnimatedVisibility(showNowPlaying, enter = slideInVertically { it }, exit = slideOutVertically { it }) {
            NowPlayingScreen(
                state = player,
                isLiked = player.currentTrack?.id in likedIds,
                lyrics = lyrics,
                lyricsLoading = lyricsLoading,
                aodEnabled = settings.aodEnabled,
                onDismiss = { showNowPlaying = false },
                onPlayPause = { SpotifyApp.instance.playerController.togglePlayPause() },
                onNext = { SpotifyApp.instance.playerController.skipNext() },
                onPrev = { SpotifyApp.instance.playerController.skipPrevious() },
                onSeek = { SpotifyApp.instance.playerController.seekTo(it) },
                onToggleLike = { player.currentTrack?.let { vm.toggleLike(it) } },
                onDoubleTapLike = { player.currentTrack?.let { vm.ensureLiked(it) } },
                onToggleShuffle = { SpotifyApp.instance.playerController.toggleShuffle() },
                onCycleRepeat = { SpotifyApp.instance.playerController.cycleRepeat() },
                onSpeedChange = { SpotifyApp.instance.playerController.setSpeed(it) },
                onSleepTimer = { SpotifyApp.instance.playerController.setSleepTimer(it) },
                onSkipQueueIndex = { SpotifyApp.instance.playerController.skipToQueueIndex(it) },
                onRemoveQueueIndex = { SpotifyApp.instance.playerController.removeFromQueue(it) },
                onOpenArtist = player.currentTrack?.artistId?.let { aid ->
                    {
                        showNowPlaying = false
                        vm.openRoute(DetailRoute.Artist(aid, player.currentTrack?.artist.orEmpty(), null))
                    }
                },
                onShare = { player.currentTrack?.let(shareTrack) },
                onMore = { menuTrack = player.currentTrack },
            )
        }

        // WebView auth screens
        if (showYtLogin) {
            YtMusicLoginScreen(
                onCaptured = { session ->
                    showYtLogin = false
                    vm.onYouTubeSignedIn(session)
                },
                onClose = { showYtLogin = false },
            )
        }
        if (showSpotifyLogin) {
            SpotifyLoginScreen(
                onCaptured = { spDc ->
                    showSpotifyLogin = false
                    vm.onSpotifyTokenCaptured(spDc)
                },
                onClose = { showSpotifyLogin = false },
            )
        }

        SnackbarHost(
            hostState = snackbarHost,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = if (showNowPlaying) 70.dp else bottomContentPad),
        )
    }

    // Dialogs & bottom sheets
    menuTrack?.let { track ->
        val localRoute = backStack.lastOrNull() as? DetailRoute.LocalPlaylist
        SongActionsSheet(
            track = track,
            isLiked = track.id in likedIds,
            isDownloaded = track.id in downloadedIds,
            showRemoveFromPlaylist = localRoute != null,
            onDismiss = { menuTrack = null },
            onLike = { vm.toggleLike(track) },
            onAddToPlaylist = { pickerTrack = track },
            onPlayNext = { SpotifyApp.instance.playerController.addNext(track) },
            onStartRadio = { vm.startRadio(track) },
            onDownload = { vm.downloadTrack(track) },
            onRemoveDownload = { vm.removeDownload(track.id) },
            onOpenArtist = track.artistId?.let { aid ->
                { vm.openRoute(DetailRoute.Artist(aid, track.artist, null)) }
            },
            onRemoveFromPlaylist = {
                localRoute?.let { vm.removeTrackFromPlaylist(it.localId, track) }
            },
            onShare = { shareTrack(track) },
        )
    }

    pickerTrack?.let { track ->
        PlaylistPickerSheet(
            playlists = library.localPlaylists,
            onDismiss = { pickerTrack = null },
            onSelect = { id -> vm.addTrackToPlaylist(id, track) },
            onCreateNew = {
                createSeedTrack = track
                showCreatePlaylist = true
            },
        )
    }

    if (showCreatePlaylist) {
        TextInputDialog(
            title = "New playlist",
            placeholder = "Playlist name",
            confirmLabel = "Create",
            onDismiss = { showCreatePlaylist = false },
            onConfirm = { name -> vm.createPlaylist(name, createSeedTrack) },
        )
    }

    showRenameLocalId?.let { id ->
        TextInputDialog(
            title = "Rename playlist",
            placeholder = "New name",
            initialValue = playlistDetail?.title.orEmpty(),
            confirmLabel = "Rename",
            onDismiss = { showRenameLocalId = null },
            onConfirm = { name -> vm.renamePlaylist(id, name) },
        )
    }

    if (showPasteSpDc) {
        TextInputDialog(
            title = "Paste Spotify sp_dc cookie",
            placeholder = "AQD...",
            confirmLabel = "Connect",
            onDismiss = { showPasteSpDc = false },
            onConfirm = { token -> vm.onSpotifyTokenCaptured(token) },
        )
    }

    if (showChannelPicker) {
        ChannelPickerDialog(
            channels = channels,
            onDismiss = { showChannelPicker = false },
            onPick = { ch -> vm.selectBrandChannel(ch) },
        )
    }
}
