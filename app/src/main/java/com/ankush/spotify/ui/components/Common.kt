package com.ankush.spotify.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.DownloadForOffline
import androidx.compose.material.icons.outlined.Equalizer
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.NightlightRound
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.ankush.spotify.R
import com.ankush.spotify.model.EqBand
import com.ankush.spotify.model.EqPreset
import com.ankush.spotify.model.Playlist
import com.ankush.spotify.model.RootTab
import com.ankush.spotify.model.SleepTimerOption
import com.ankush.spotify.model.Song
import com.ankush.spotify.ui.theme.SpotifyTokens
import com.ankush.spotify.ui.theme.rememberDominantColor

@Composable
fun AppAvatar(
    size: Dp = 32.dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Image(
        painter = painterResource(R.drawable.ic_launcher_photo),
        contentDescription = "Profile",
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .clickable(onClick = onClick),
    )
}

@Composable
fun SpotifyArtwork(
    url: String?,
    cornerRadius: Dp = 4.dp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(SpotifyTokens.Card),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.MusicNote,
            contentDescription = null,
            tint = SpotifyTokens.TextSecondary.copy(alpha = 0.55f),
            modifier = Modifier.size(22.dp),
        )
        if (!url.isNullOrBlank()) {
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
fun PlayingBars(
    color: Color = SpotifyTokens.Green,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "bars")
    val h1 by transition.animateFloat(0.25f, 1f, infiniteRepeatable(tween(420, easing = LinearEasing), RepeatMode.Reverse), label = "b1")
    val h2 by transition.animateFloat(0.95f, 0.2f, infiniteRepeatable(tween(380, easing = LinearEasing), RepeatMode.Reverse), label = "b2")
    val h3 by transition.animateFloat(0.4f, 0.9f, infiniteRepeatable(tween(500, easing = LinearEasing), RepeatMode.Reverse), label = "b3")

    Row(
        modifier = modifier.height(14.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        listOf(h1, h2, h3).forEach { frac ->
            Box(
                Modifier
                    .width(3.dp)
                    .fillMaxHeight(frac)
                    .clip(RoundedCornerShape(1.5.dp))
                    .background(color),
            )
        }
    }
}

@Composable
fun SongListRow(
    song: Song,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isDownloaded: Boolean,
    onClick: () -> Unit,
    onMenuClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = SpotifyTokens.Gutter, end = 4.dp, top = 7.dp, bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SpotifyArtwork(
            url = song.artworkUrl,
            cornerRadius = 4.dp,
            modifier = Modifier.size(50.dp),
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = song.title,
                color = if (isCurrent) SpotifyTokens.Green else Color.White,
                fontSize = 15.sp,
                fontWeight = if (isCurrent) FontWeight.W700 else FontWeight.W500,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isDownloaded) {
                    Icon(
                        imageVector = Icons.Rounded.DownloadDone,
                        contentDescription = "Downloaded",
                        tint = SpotifyTokens.Green,
                        modifier = Modifier.size(14.dp).padding(end = 3.dp),
                    )
                }
                Text(
                    text = song.artist,
                    color = SpotifyTokens.TextSecondary,
                    fontSize = 12.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (isCurrent && isPlaying) {
            PlayingBars(modifier = Modifier.padding(end = 4.dp))
        }
        IconButton(onClick = onMenuClick) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = "Options",
                tint = SpotifyTokens.TextSecondary,
            )
        }
    }
}

@Composable
fun SpotifyMiniPlayer(
    song: Song,
    isPlaying: Boolean,
    isBuffering: Boolean,
    isLiked: Boolean,
    progress: Float,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onToggleLike: () -> Unit,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dominant = rememberDominantColor(song.artworkUrl, fallback = Color(0xFF282828))
    val containerColor by animateColorAsState(
        targetValue = Color(
            red = dominant.red * 0.72f,
            green = dominant.green * 0.72f,
            blue = dominant.blue * 0.72f,
            alpha = 1f,
        ),
        animationSpec = tween(320),
        label = "miniBg",
    )
    var dragAccum by remember { mutableFloatStateOf(0f) }

    Column(
        modifier = modifier
            .padding(horizontal = 8.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(containerColor)
            .clickable(onClick = onExpand)
            .pointerInput(song.id) {
                detectHorizontalDragGestures(
                    onDragStart = { dragAccum = 0f },
                    onDragEnd = {
                        if (dragAccum < -90f) onNext()
                        else if (dragAccum > 90f) onPrevious()
                        dragAccum = 0f
                    },
                    onHorizontalDrag = { _, dragAmount -> dragAccum += dragAmount },
                )
            },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(start = 8.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SpotifyArtwork(
                url = song.artworkUrl,
                cornerRadius = 4.dp,
                modifier = Modifier.size(40.dp),
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    color = Color.White,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.W700,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = song.artist,
                    color = Color.White.copy(alpha = 0.76f),
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onToggleLike, modifier = Modifier.size(38.dp)) {
                Icon(
                    imageVector = if (isLiked) Icons.Rounded.CheckCircle else Icons.Outlined.AddCircleOutline,
                    contentDescription = "Like",
                    tint = if (isLiked) SpotifyTokens.Green else Color.White,
                    modifier = Modifier.size(22.dp),
                )
            }
            IconButton(onClick = onPlayPause, modifier = Modifier.size(40.dp)) {
                if (isBuffering) {
                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                } else {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
                .height(2.dp),
        ) {
            val frac = progress.coerceIn(0f, 1f)
            val r = CornerRadius(size.height / 2f, size.height / 2f)
            drawRoundRect(color = Color.White.copy(alpha = 0.25f), cornerRadius = r)
            if (frac > 0f) {
                drawRoundRect(color = Color.White, size = Size(size.width * frac, size.height), cornerRadius = r)
            }
        }
    }
}

@Composable
fun SpotifyBottomNavBar(
    selectedTab: RootTab,
    onSelectTab: (RootTab) -> Unit,
    onOpenCreate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val brush = remember {
        Brush.verticalGradient(
            0f to Color.Transparent,
            0.22f to Color(0xE6000000),
            0.55f to Color(0xFA000000),
            1f to Color.Black,
        )
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(brush)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(top = 10.dp, bottom = 6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NavItem("Home", selectedTab == RootTab.HOME, if (selectedTab == RootTab.HOME) Icons.Rounded.Home else Icons.Outlined.Home, Modifier.weight(1f)) {
                onSelectTab(RootTab.HOME)
            }
            NavItem("Search", selectedTab == RootTab.SEARCH, if (selectedTab == RootTab.SEARCH) Icons.Rounded.Search else Icons.Outlined.Search, Modifier.weight(1f)) {
                onSelectTab(RootTab.SEARCH)
            }
            NavItem("Your Library", selectedTab == RootTab.LIBRARY, if (selectedTab == RootTab.LIBRARY) Icons.Rounded.LibraryMusic else Icons.Outlined.LibraryMusic, Modifier.weight(1f)) {
                onSelectTab(RootTab.LIBRARY)
            }
            NavItem("Create", false, Icons.Outlined.Add, Modifier.weight(1f), onOpenCreate)
        }
    }
}

@Composable
private fun NavItem(
    label: String,
    selected: Boolean,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val tint by animateColorAsState(if (selected) Color.White else SpotifyTokens.TextSecondary, tween(140), label = "nav")
    Column(
        modifier = modifier
            .clickable(remember { MutableInteractionSource() }, null, onClick = onClick)
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Icon(icon, label, tint = tint, modifier = Modifier.size(25.dp))
        Text(
            text = label,
            color = tint,
            fontSize = 10.5.sp,
            fontWeight = if (selected) FontWeight.W700 else FontWeight.W400,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun ProfileDrawer(
    visible: Boolean,
    onDismiss: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenLocalFiles: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    BackHandler(enabled = visible, onBack = onDismiss)
    Box(Modifier.fillMaxSize()) {
        AnimatedVisibility(visible, enter = fadeIn(), exit = fadeOut()) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.65f))
                    .clickable(remember { MutableInteractionSource() }, null, onClick = onDismiss),
            )
        }
        AnimatedVisibility(visible, enter = slideInHorizontally { -it }, exit = slideOutHorizontally { -it }) {
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(0.82f)
                    .background(SpotifyTokens.Sheet)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(top = 18.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppAvatar(size = 48.dp, onClick = {})
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text("Spotify", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.W700)
                        Text("Personal standalone player", color = SpotifyTokens.TextSecondary, fontSize = 12.5.sp)
                    }
                }
                HorizontalDivider(color = SpotifyTokens.Divider)
                Spacer(Modifier.height(8.dp))
                SheetRow(Icons.Outlined.History, "Recently played", "Your listening history") { onDismiss(); onOpenHistory() }
                SheetRow(Icons.Outlined.DownloadForOffline, "Downloads", "Saved offline songs") { onDismiss(); onOpenDownloads() }
                SheetRow(Icons.Outlined.FolderOpen, "Local files", "Audio stored on this phone") { onDismiss(); onOpenLocalFiles() }
                SheetRow(Icons.Outlined.Equalizer, "Equalizer", "Presets and bass boost") { onDismiss(); onOpenEqualizer() }
                SheetRow(Icons.Outlined.Settings, "Settings and privacy", "Audio quality, storage & info") { onDismiss(); onOpenSettings() }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateSheet(
    onDismiss: () -> Unit,
    onCreatePlaylist: () -> Unit,
    onOpenLocalFiles: () -> Unit,
    onOpenDownloads: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = SpotifyTokens.Sheet,
        shape = SpotifyTokens.SheetShape,
    ) {
        Column(Modifier.fillMaxWidth().padding(bottom = 28.dp)) {
            SheetRow(Icons.AutoMirrored.Rounded.PlaylistAdd, "Playlist", "Build a playlist with songs") {
                onDismiss(); onCreatePlaylist()
            }
            SheetRow(Icons.Outlined.DownloadForOffline, "Downloads", "Listen offline without internet") {
                onDismiss(); onOpenDownloads()
            }
            SheetRow(Icons.Outlined.FolderOpen, "Local files", "Play MP3/M4A files from phone") {
                onDismiss(); onOpenLocalFiles()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongMenuSheet(
    song: Song,
    isLiked: Boolean,
    isDownloaded: Boolean,
    sleepRemaining: String?,
    onDismiss: () -> Unit,
    onToggleLike: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onDownload: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onShare: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = SpotifyTokens.Sheet,
        shape = SpotifyTokens.SheetShape,
    ) {
        Column(Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SpotifyArtwork(song.artworkUrl, cornerRadius = 4.dp, modifier = Modifier.size(48.dp))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(song.title, color = Color.White, fontSize = 15.5.sp, fontWeight = FontWeight.W700, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(song.artist, color = SpotifyTokens.TextSecondary, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            HorizontalDivider(color = SpotifyTokens.Divider, modifier = Modifier.padding(vertical = 6.dp))
            SheetRow(if (isLiked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder, if (isLiked) "Remove from Liked Songs" else "Add to Liked Songs", null, if (isLiked) SpotifyTokens.Green else Color.White) {
                onToggleLike(); onDismiss()
            }
            SheetRow(Icons.AutoMirrored.Rounded.PlaylistAdd, "Add to playlist", null) {
                onDismiss(); onAddToPlaylist()
            }
            SheetRow(Icons.AutoMirrored.Rounded.PlaylistPlay, "Play next", null) {
                onPlayNext(); onDismiss()
            }
            SheetRow(Icons.AutoMirrored.Rounded.QueueMusic, "Add to queue", null) {
                onAddToQueue(); onDismiss()
            }
            if (!song.isLocal) {
                SheetRow(
                    if (isDownloaded) Icons.Rounded.DeleteOutline else Icons.Outlined.DownloadForOffline,
                    if (isDownloaded) "Remove download" else "Download offline",
                    null,
                    if (isDownloaded) SpotifyTokens.Green else Color.White,
                ) { onDownload(); onDismiss() }
            }
            SheetRow(Icons.Outlined.Equalizer, "Equalizer", null) { onDismiss(); onOpenEqualizer() }
            SheetRow(Icons.Outlined.NightlightRound, "Sleep timer", sleepRemaining) { onDismiss(); onOpenSleepTimer() }
            SheetRow(Icons.Rounded.Share, "Share", null) { onShare(); onDismiss() }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddToPlaylistSheet(
    playlists: List<Playlist>,
    onDismiss: () -> Unit,
    onCreateNew: () -> Unit,
    onPick: (Playlist) -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = SpotifyTokens.Sheet,
        shape = SpotifyTokens.SheetShape,
    ) {
        Column(Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
            Text(
                "Add to playlist",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.W700,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            )
            SheetRow(Icons.Outlined.Add, "New playlist", null, SpotifyTokens.Green) {
                onDismiss(); onCreateNew()
            }
            HorizontalDivider(color = SpotifyTokens.Divider)
            LazyColumn(Modifier.height(260.dp)) {
                items(playlists, key = { it.id }) { pl ->
                    SheetRow(Icons.Rounded.MusicNote, pl.name, "${pl.songCount} songs") {
                        onPick(pl); onDismiss()
                    }
                }
            }
        }
    }
}

@Composable
fun CreatePlaylistDialog(
    onDismiss: () -> Unit,
    onCreate: (String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SpotifyTokens.Sheet,
        title = { Text("New playlist", color = Color.White, fontWeight = FontWeight.W700) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                placeholder = { Text("Playlist name", color = SpotifyTokens.TextSecondary) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = SpotifyTokens.Green,
                    unfocusedBorderColor = SpotifyTokens.TextSecondary,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    cursorColor = SpotifyTokens.Green,
                ),
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (name.isNotBlank()) {
                        onCreate(name.trim())
                        onDismiss()
                    }
                },
            ) { Text("Create", color = SpotifyTokens.Green, fontWeight = FontWeight.W700) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = SpotifyTokens.TextSecondary) }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EqualizerSheet(
    enabled: Boolean,
    preset: EqPreset,
    bands: List<EqBand>,
    bassBoost: Int,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectPreset: (EqPreset) -> Unit,
    onBandChange: (Int, Int) -> Unit,
    onBassChange: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = SpotifyTokens.Sheet,
        shape = SpotifyTokens.SheetShape,
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 28.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Equalizer", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.W700, modifier = Modifier.weight(1f))
                Switch(
                    checked = enabled,
                    onCheckedChange = onToggleEnabled,
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = SpotifyTokens.Green),
                )
            }
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(EqPreset.entries) { item ->
                    val selected = item == preset
                    Box(
                        Modifier
                            .clip(SpotifyTokens.PillShape)
                            .background(if (selected) SpotifyTokens.Green else SpotifyTokens.Card)
                            .clickable { onSelectPreset(item) }
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                    ) {
                        Text(item.label, color = if (selected) Color.Black else Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.W600)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            if (bands.isEmpty()) {
                Text(
                    "Start playing a song to activate hardware equalizer bands.",
                    color = SpotifyTokens.TextSecondary,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            } else {
                bands.forEach { band ->
                    val freqLabel = if (band.centerFreqHz >= 1000) "${band.centerFreqHz / 1000} kHz" else "${band.centerFreqHz} Hz"
                    val db = band.levelMb / 100f
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(freqLabel, color = SpotifyTokens.TextSecondary, fontSize = 12.sp, modifier = Modifier.width(56.dp))
                        Slider(
                            value = band.levelMb.toFloat(),
                            onValueChange = { onBandChange(band.index, it.toInt()) },
                            valueRange = band.minMb.toFloat()..band.maxMb.toFloat(),
                            enabled = enabled,
                            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = SpotifyTokens.Green),
                            modifier = Modifier.weight(1f),
                        )
                        Text("%+.1f".format(db), color = Color.White, fontSize = 11.5.sp, modifier = Modifier.width(42.dp))
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Bass", color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.W600, modifier = Modifier.width(56.dp))
                Slider(
                    value = bassBoost.toFloat(),
                    onValueChange = { onBassChange(it.toInt()) },
                    valueRange = 0f..1000f,
                    enabled = enabled,
                    colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = SpotifyTokens.Green),
                    modifier = Modifier.weight(1f),
                )
                Text("${bassBoost / 10}%", color = SpotifyTokens.TextSecondary, fontSize = 12.sp, modifier = Modifier.width(42.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SleepTimerSheet(
    remaining: String?,
    onSelect: (SleepTimerOption) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = SpotifyTokens.Sheet,
        shape = SpotifyTokens.SheetShape,
    ) {
        Column(Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Sleep timer", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.W700, modifier = Modifier.weight(1f))
                if (remaining != null) {
                    Text(remaining, color = SpotifyTokens.Green, fontSize = 14.sp, fontWeight = FontWeight.W700)
                }
            }
            HorizontalDivider(color = SpotifyTokens.Divider)
            SleepTimerOption.entries.forEach { opt ->
                SheetRow(Icons.Outlined.NightlightRound, opt.label, null) {
                    onSelect(opt)
                    onDismiss()
                }
            }
        }
    }
}

@Composable
fun SheetRow(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    tint: Color = Color.White,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = if (tint == SpotifyTokens.Green) SpotifyTokens.Green else Color.White, fontSize = 15.5.sp, fontWeight = FontWeight.W500)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, color = SpotifyTokens.TextSecondary, fontSize = 12.5.sp)
            }
        }
    }
}
