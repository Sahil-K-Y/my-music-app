package com.ankush.spotify.ui.components

import android.graphics.drawable.BitmapDrawable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.palette.graphics.Palette
import coil3.ImageLoader
import coil3.asDrawable
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.allowHardware
import com.ankush.spotify.core.model.AccountChannel
import com.ankush.spotify.core.model.BrowseCard
import com.ankush.spotify.core.model.ItemKind
import com.ankush.spotify.core.model.Track
import com.ankush.spotify.core.playback.PlayerState
import com.ankush.spotify.ui.AppTab
import com.ankush.spotify.ui.theme.SpColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun rememberArtworkAccent(url: String?, fallback: Color = Color(0xFF282828)): Color {
    val context = LocalContext.current
    var accent by remember(url) { mutableStateOf(fallback) }
    LaunchedEffect(url) {
        if (url.isNullOrBlank()) {
            accent = fallback
            return@LaunchedEffect
        }
        val color = withContext(Dispatchers.IO) {
            runCatching {
                val req = ImageRequest.Builder(context)
                    .data(url)
                    .size(96)
                    .allowHardware(false)
                    .build()
                val res = ImageLoader(context).execute(req)
                val bmp = (res.image?.asDrawable(context.resources) as? BitmapDrawable)?.bitmap ?: return@runCatching null
                val pal = Palette.from(bmp).clearFilters().maximumColorCount(12).generate()
                val swatch = pal.vibrantSwatch ?: pal.darkVibrantSwatch ?: pal.mutedSwatch ?: pal.dominantSwatch
                swatch?.rgb?.let { rgb ->
                    val hsv = FloatArray(3)
                    android.graphics.Color.colorToHSV(rgb, hsv)
                    hsv[1] = hsv[1].coerceIn(0.32f, 0.78f)
                    hsv[2] = hsv[2].coerceIn(0.28f, 0.62f)
                    Color(android.graphics.Color.HSVToColor(hsv))
                }
            }.getOrNull()
        }
        if (color != null) accent = color
    }
    return accent
}

@Composable
fun ArtworkImage(
    url: String?,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 6.dp,
    isCircle: Boolean = false,
    fallbackIcon: @Composable (() -> Unit)? = null,
) {
    val shape = if (isCircle) CircleShape else RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .clip(shape)
            .background(SpColors.Card),
        contentAlignment = Alignment.Center,
    ) {
        if (!url.isNullOrBlank()) {
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
        } else {
            if (fallbackIcon != null) fallbackIcon()
            else Icon(Icons.Rounded.MusicNote, null, tint = SpColors.TextMuted, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
fun PlayingBars(modifier: Modifier = Modifier, color: Color = SpColors.Green) {
    val transition = rememberInfiniteTransition(label = "bars")
    val b1 by transition.animateFloat(0.25f, 1f, infiniteRepeatable(tween(420, easing = LinearEasing), RepeatMode.Reverse), label = "b1")
    val b2 by transition.animateFloat(1f, 0.3f, infiniteRepeatable(tween(340, easing = LinearEasing), RepeatMode.Reverse), label = "b2")
    val b3 by transition.animateFloat(0.4f, 0.9f, infiniteRepeatable(tween(480, easing = LinearEasing), RepeatMode.Reverse), label = "b3")
    Row(modifier = modifier.height(14.dp), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.Bottom) {
        listOf(b1, b2, b3).forEach { frac ->
            Box(Modifier.width(3.dp).height((14 * frac).dp).background(color, RoundedCornerShape(2.dp)))
        }
    }
}

@Composable
fun TrackRow(
    track: Track,
    isCurrent: Boolean,
    isLiked: Boolean,
    isDownloaded: Boolean,
    isDownloading: Boolean,
    onClick: () -> Unit,
    onMore: () -> Unit,
    indexLabel: String? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (indexLabel != null) {
            Box(Modifier.width(26.dp), contentAlignment = Alignment.CenterStart) {
                if (isCurrent) PlayingBars()
                else Text(indexLabel, color = SpColors.TextSecondary, fontSize = 13.sp)
            }
        } else {
            ArtworkImage(url = track.displayArtwork, modifier = Modifier.size(50.dp), cornerRadius = 4.dp)
            Spacer(Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                color = if (isCurrent) SpColors.Green else SpColors.White,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isDownloading) {
                    CircularProgressIndicator(Modifier.size(12.dp), strokeWidth = 1.5.dp, color = SpColors.Green)
                    Spacer(Modifier.width(6.dp))
                } else if (isDownloaded) {
                    Icon(Icons.Rounded.CheckCircle, null, tint = SpColors.Green, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(5.dp))
                }
                if (track.isExplicit) {
                    Box(
                        Modifier
                            .padding(end = 5.dp)
                            .background(Color(0xFF9A9A9A), RoundedCornerShape(2.dp))
                            .padding(horizontal = 4.dp, vertical = 0.5.dp),
                    ) {
                        Text("E", color = Color.Black, fontSize = 8.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
                Text(
                    text = track.artist,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (isLiked) {
            Icon(Icons.Rounded.Favorite, null, tint = SpColors.Green, modifier = Modifier.size(16.dp).padding(end = 2.dp))
        }
        IconButton(onClick = onMore) {
            Icon(Icons.Rounded.MoreVert, contentDescription = "More", tint = SpColors.TextSecondary)
        }
    }
}

@Composable
fun MiniPlayer(
    state: PlayerState,
    isLiked: Boolean,
    onOpen: () -> Unit,
    onPlayPause: () -> Unit,
    onLike: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val track = state.currentTrack ?: return
    val accent = rememberArtworkAccent(track.displayArtwork, Color(0xFF232323))
    val progress = if (state.durationMs > 0L) (state.positionMs.toFloat() / state.durationMs).coerceIn(0f, 1f) else 0f
    var dragX by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color(accent.toArgb()).copy(alpha = 0.45f))
            .background(Color(0xCC121212))
            .pointerInput(track.id) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (dragX < -90f) onNext() else if (dragX > 90f) onPrev()
                        dragX = 0f
                    },
                    onDragCancel = { dragX = 0f },
                    onHorizontalDrag = { _, delta -> dragX += delta },
                )
            }
            .clickable(onClick = onOpen),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 4.dp, top = 7.dp, bottom = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ArtworkImage(url = track.displayArtwork, modifier = Modifier.size(42.dp), cornerRadius = 5.dp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        color = SpColors.White,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = track.artist,
                        color = SpColors.TextSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = onLike, modifier = Modifier.size(38.dp)) {
                    Icon(
                        imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Like",
                        tint = if (isLiked) SpColors.Green else SpColors.White,
                        modifier = Modifier.size(21.dp),
                    )
                }
                IconButton(onClick = onPlayPause, modifier = Modifier.size(38.dp)) {
                    if (state.isBuffering) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = SpColors.White)
                    } else {
                        Icon(
                            imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = "Play/Pause",
                            tint = SpColors.White,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
                    .height(2.dp)
                    .background(Color.White.copy(alpha = 0.18f), RoundedCornerShape(1.dp)),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(progress)
                        .height(2.dp)
                        .background(SpColors.White, RoundedCornerShape(1.dp)),
                )
            }
            Spacer(Modifier.height(1.dp))
        }
    }
}

@Composable
fun SpotifyBottomNav(
    current: AppTab,
    onSelect: (AppTab) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xE6000000), SpColors.Black, SpColors.Black),
                ),
            )
            .navigationBarsPadding()
            .padding(top = 6.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val items = listOf(
            Triple(AppTab.HOME, "Home", Icons.Rounded.Home to Icons.Outlined.Home),
            Triple(AppTab.SEARCH, "Search", Icons.Rounded.Search to Icons.Outlined.Search),
            Triple(AppTab.LIBRARY, "Your Library", Icons.Rounded.LibraryMusic to Icons.Outlined.LibraryMusic),
        )
        items.forEach { (tab, label, icons) ->
            val selected = current == tab
            val scale by animateFloatAsState(
                targetValue = if (selected) 1.06f else 1f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                label = "navScale",
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelect(tab)
                    }
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    imageVector = if (selected) icons.first else icons.second,
                    contentDescription = label,
                    tint = if (selected) SpColors.White else SpColors.TextSecondary,
                    modifier = Modifier.size(26.dp).scale(scale),
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = label,
                    fontSize = 10.5.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) SpColors.White else SpColors.TextSecondary,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongActionsSheet(
    track: Track,
    isLiked: Boolean,
    isDownloaded: Boolean,
    showRemoveFromPlaylist: Boolean,
    onDismiss: () -> Unit,
    onLike: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onPlayNext: () -> Unit,
    onStartRadio: () -> Unit,
    onDownload: () -> Unit,
    onRemoveDownload: () -> Unit,
    onOpenArtist: (() -> Unit)?,
    onRemoveFromPlaylist: () -> Unit,
    onShare: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = SpColors.Sheet,
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ArtworkImage(track.displayArtwork, Modifier.size(52.dp), 6.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(track.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(track.artist, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.height(8.dp))
        SheetRow(if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, if (isLiked) "Liked" else "Add to Liked Songs", if (isLiked) SpColors.Green else SpColors.White) { onLike(); onDismiss() }
        SheetRow(Icons.Rounded.PlaylistAdd, "Add to playlist") { onDismiss(); onAddToPlaylist() }
        SheetRow(Icons.Rounded.QueueMusic, "Play next") { onPlayNext(); onDismiss() }
        SheetRow(Icons.Rounded.Radio, "Go to song radio") { onStartRadio(); onDismiss() }
        if (isDownloaded) {
            SheetRow(Icons.Rounded.DownloadDone, "Remove download", SpColors.Green) { onRemoveDownload(); onDismiss() }
        } else {
            SheetRow(Icons.Rounded.Download, "Download offline") { onDownload(); onDismiss() }
        }
        if (onOpenArtist != null) {
            SheetRow(Icons.Rounded.Person, "Go to artist") { onOpenArtist(); onDismiss() }
        }
        if (showRemoveFromPlaylist) {
            SheetRow(Icons.Rounded.DeleteOutline, "Remove from this playlist", Color(0xFFFF6B6B)) { onRemoveFromPlaylist(); onDismiss() }
        }
        SheetRow(Icons.Rounded.Share, "Share link") { onShare(); onDismiss() }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun SheetRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color = SpColors.White,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(16.dp))
        Text(label, color = SpColors.White, style = MaterialTheme.typography.bodyLarge)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistPickerSheet(
    playlists: List<BrowseCard>,
    onDismiss: () -> Unit,
    onSelect: (Long) -> Unit,
    onCreateNew: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = SpColors.Sheet) {
        Text("Add to playlist", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
        SheetRow(Icons.Rounded.AddCircleOutline, "Create new playlist", SpColors.Green) {
            onDismiss()
            onCreateNew()
        }
        playlists.forEach { card ->
            val id = card.id.removePrefix("local:").toLongOrNull() ?: return@forEach
            SheetRow(Icons.Rounded.PlaylistPlay, card.title) {
                onSelect(id)
                onDismiss()
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
fun TextInputDialog(
    title: String,
    placeholder: String,
    initialValue: String = "",
    confirmLabel: String = "Save",
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var text by remember { mutableStateOf(initialValue) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SpColors.Sheet,
        title = { Text(title, color = SpColors.White) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text(placeholder, color = SpColors.TextMuted) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(text.trim()); onDismiss() },
                colors = ButtonDefaults.buttonColors(containerColor = SpColors.Green, contentColor = Color.Black),
                enabled = text.isNotBlank(),
            ) { Text(confirmLabel, fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = SpColors.TextSecondary) }
        },
    )
}

@Composable
fun ChannelPickerDialog(
    channels: List<AccountChannel>,
    onDismiss: () -> Unit,
    onPick: (AccountChannel) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SpColors.Sheet,
        title = { Text("Choose YouTube Music Channel", color = SpColors.White) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (channels.isEmpty()) {
                    Text("No extra brand channels returned. Try signing in again inside YouTube Music Login to pick directly from Google's switcher.", color = SpColors.TextSecondary)
                }
                channels.forEach { ch ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (ch.isSelected) SpColors.CardActive else SpColors.Card)
                            .clickable { onPick(ch); onDismiss() }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ArtworkImage(ch.avatarUrl, Modifier.size(38.dp), isCircle = true)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(ch.name, color = SpColors.White, fontWeight = FontWeight.SemiBold)
                            ch.handle?.let { Text(it, color = SpColors.TextSecondary, fontSize = 12.sp) }
                        }
                        if (ch.isSelected) Icon(Icons.Rounded.CheckCircle, null, tint = SpColors.Green)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = SpColors.Green) }
        },
    )
}

fun formatTimeMs(ms: Long): String {
    val total = (ms.coerceAtLeast(0L) / 1000L)
    val m = total / 60L
    val s = total % 60L
    return "%d:%02d".format(m, s)
}
