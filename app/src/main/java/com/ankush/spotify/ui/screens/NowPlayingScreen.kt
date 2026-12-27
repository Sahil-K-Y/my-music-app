package com.ankush.spotify.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ankush.spotify.core.model.LyricsData
import com.ankush.spotify.core.model.RepeatMode
import com.ankush.spotify.core.model.Track
import com.ankush.spotify.core.playback.PlayerState
import com.ankush.spotify.ui.components.ArtworkImage
import com.ankush.spotify.ui.components.PlayingBars
import com.ankush.spotify.ui.components.formatTimeMs
import com.ankush.spotify.ui.components.rememberArtworkAccent
import com.ankush.spotify.ui.theme.FigtreeFamily
import com.ankush.spotify.ui.theme.SpColors
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun NowPlayingScreen(
    state: PlayerState,
    isLiked: Boolean,
    lyrics: LyricsData?,
    lyricsLoading: Boolean,
    aodEnabled: Boolean,
    onDismiss: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleLike: () -> Unit,
    onDoubleTapLike: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onSpeedChange: (Float) -> Unit,
    onSleepTimer: (Int?) -> Unit,
    onSkipQueueIndex: (Int) -> Unit,
    onRemoveQueueIndex: (Int) -> Unit,
    onOpenArtist: (() -> Unit)?,
    onShare: () -> Unit,
    onMore: () -> Unit,
) {
    val track = state.currentTrack ?: return
    val accent = rememberArtworkAccent(track.displayArtwork, Color(0xFF1F1F1F))

    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var scrubbing by remember { mutableStateOf(false) }
    var scrubPos by remember { mutableFloatStateOf(0f) }
    var showQueue by remember { mutableStateOf(false) }
    var showLyricsFull by remember { mutableStateOf(false) }
    var showOptions by remember { mutableStateOf(false) }
    var aodMode by remember { mutableStateOf(false) }

    if (aodMode) {
        AodClockPlayer(
            track = track,
            isPlaying = state.isPlaying,
            onPlayPause = onPlayPause,
            onNext = onNext,
            onPrev = onPrev,
            onExit = { aodMode = false },
        )
        return
    }

    val artScale by animateFloatAsState(
        targetValue = if (state.isPlaying) 1f else 0.89f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow),
        label = "artBreath",
    )

    val displayPosMs = if (scrubbing) scrubPos.toLong() else state.positionMs
    val maxDur = state.durationMs.coerceAtLeast(1L)

    // True opaque AMOLED black base prevents any home/library bleed-through.
    Box(
        modifier = Modifier
            .fillMaxSize()
            .offset { IntOffset(0, dragOffsetY.roundToInt().coerceAtLeast(0)) }
            .background(SpColors.Black)
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        if (dragOffsetY > 220f) onDismiss()
                        dragOffsetY = 0f
                    },
                    onDragCancel = { dragOffsetY = 0f },
                    onVerticalDrag = { _, delta ->
                        if (delta > 0 || dragOffsetY > 0) dragOffsetY = (dragOffsetY + delta).coerceAtLeast(0f)
                    },
                )
            },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            accent.copy(alpha = 0.68f),
                            accent.copy(alpha = 0.22f),
                            SpColors.Black,
                            SpColors.Black,
                        ),
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.KeyboardArrowDown, "Close", tint = SpColors.White, modifier = Modifier.size(30.dp))
                }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("PLAYING FROM", color = SpColors.TextSecondary, fontSize = 10.sp, letterSpacing = 1.sp)
                    Text(
                        track.album?.ifBlank { "YouTube Music" } ?: "YouTube Music",
                        color = SpColors.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (aodEnabled) {
                    IconButton(onClick = { aodMode = true }) {
                        Icon(Icons.Rounded.Bedtime, "AOD mode", tint = SpColors.White, modifier = Modifier.size(22.dp))
                    }
                }
                IconButton(onClick = onMore) {
                    Icon(Icons.Rounded.MoreVert, "More", tint = SpColors.White)
                }
            }

            Spacer(Modifier.weight(1f))

            // Crossfading album artwork with double-tap to Like.
            AnimatedContent(
                targetState = track.displayArtwork,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "artCrossfade",
            ) { artUrl ->
                ArtworkImage(
                    url = artUrl,
                    cornerRadius = 10.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .scale(artScale)
                        .pointerInput(track.id) {
                            detectTapGestures(onDoubleTap = { onDoubleTapLike() })
                        },
                )
            }

            Spacer(Modifier.weight(1f))

            // Title, Artist, Heart
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        color = SpColors.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = track.artist,
                        color = SpColors.TextSecondary,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clickable(enabled = onOpenArtist != null) { onOpenArtist?.invoke() },
                    )
                }
                IconButton(onClick = onToggleLike) {
                    Icon(
                        if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        "Like",
                        tint = if (isLiked) SpColors.Green else SpColors.White,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // Seekbar + tabular timestamps
            Slider(
                value = displayPosMs.toFloat().coerceIn(0f, maxDur.toFloat()),
                onValueChange = {
                    scrubbing = true
                    scrubPos = it
                },
                onValueChangeFinished = {
                    scrubbing = false
                    onSeek(scrubPos.toLong())
                },
                valueRange = 0f..maxDur.toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = SpColors.White,
                    activeTrackColor = SpColors.White,
                    inactiveTrackColor = Color.White.copy(alpha = 0.24f),
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(Modifier.fillMaxWidth()) {
                Text(
                    formatTimeMs(displayPosMs),
                    style = TextStyle(fontFamily = FigtreeFamily, fontSize = 11.5.sp, color = SpColors.TextSecondary, fontFeatureSettings = "tnum"),
                )
                Spacer(Modifier.weight(1f))
                Text(
                    formatTimeMs(state.durationMs),
                    style = TextStyle(fontFamily = FigtreeFamily, fontSize = 11.5.sp, color = SpColors.TextSecondary, fontFeatureSettings = "tnum"),
                )
            }

            Spacer(Modifier.height(8.dp))

            // Playback controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onToggleShuffle) {
                    Icon(
                        Icons.Rounded.Shuffle,
                        "Shuffle",
                        tint = if (state.shuffleEnabled) SpColors.Green else SpColors.TextSecondary,
                        modifier = Modifier.size(24.dp),
                    )
                }
                IconButton(onClick = onPrev, modifier = Modifier.size(52.dp)) {
                    Icon(Icons.Rounded.SkipPrevious, "Previous", tint = SpColors.White, modifier = Modifier.size(40.dp))
                }
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .background(SpColors.White)
                        .clickable(onClick = onPlayPause),
                    contentAlignment = Alignment.Center,
                ) {
                    if (state.isBuffering) {
                        CircularProgressIndicator(Modifier.size(28.dp), color = Color.Black, strokeWidth = 3.dp)
                    } else {
                        Icon(
                            if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            "Play/Pause",
                            tint = Color.Black,
                            modifier = Modifier.size(40.dp),
                        )
                    }
                }
                IconButton(onClick = onNext, modifier = Modifier.size(52.dp)) {
                    Icon(Icons.Rounded.SkipNext, "Next", tint = SpColors.White, modifier = Modifier.size(40.dp))
                }
                IconButton(onClick = onCycleRepeat) {
                    Icon(
                        if (state.repeatMode == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        "Repeat",
                        tint = if (state.repeatMode != RepeatMode.OFF) SpColors.Green else SpColors.TextSecondary,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }

            state.error?.let {
                Spacer(Modifier.height(6.dp))
                Text(it, color = Color(0xFFFF6B6B), fontSize = 11.5.sp, maxLines = 2, textAlign = TextAlign.Center)
            }

            Spacer(Modifier.height(10.dp))

            // Bottom utility row: Speed/Sleep, Lyrics, Share, Queue
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { showOptions = true }) {
                    Icon(
                        Icons.Rounded.Speed,
                        "Speed & Timer",
                        tint = if (state.sleepTimerRemainingSec != null || state.speed != 1f) SpColors.Green else SpColors.TextSecondary,
                        modifier = Modifier.size(22.dp),
                    )
                }
                IconButton(onClick = { showLyricsFull = true }) {
                    Icon(
                        Icons.Rounded.Lyrics,
                        "Lyrics",
                        tint = if (lyrics != null) SpColors.Green else SpColors.TextSecondary,
                        modifier = Modifier.size(22.dp),
                    )
                }
                IconButton(onClick = onShare) {
                    Icon(Icons.Rounded.Share, "Share", tint = SpColors.TextSecondary, modifier = Modifier.size(21.dp))
                }
                IconButton(onClick = { showQueue = true }) {
                    Icon(Icons.Rounded.QueueMusic, "Queue", tint = SpColors.TextSecondary, modifier = Modifier.size(24.dp))
                }
            }
        }
    }

    if (showLyricsFull) {
        LyricsFullscreenDialog(
            track = track,
            lyrics = lyrics,
            loading = lyricsLoading,
            positionMs = state.positionMs,
            accent = accent,
            onSeek = onSeek,
            onDismiss = { showLyricsFull = false },
        )
    }

    if (showQueue) {
        QueueBottomSheet(
            queue = state.queue,
            currentIndex = state.currentIndex,
            onJump = onSkipQueueIndex,
            onRemove = onRemoveQueueIndex,
            onDismiss = { showQueue = false },
        )
    }

    if (showOptions) {
        PlaybackOptionsSheet(
            speed = state.speed,
            sleepRemainingSec = state.sleepTimerRemainingSec,
            onSpeed = onSpeedChange,
            onSleep = onSleepTimer,
            onDismiss = { showOptions = false },
        )
    }
}

@Composable
private fun LyricsFullscreenDialog(
    track: Track,
    lyrics: LyricsData?,
    loading: Boolean,
    positionMs: Long,
    accent: Color,
    onSeek: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val activeIdx = remember(lyrics, positionMs) {
        if (lyrics == null || !lyrics.isSynced) -1
        else lyrics.lines.indexOfLast { it.timeMs <= positionMs }
    }
    val listState = rememberLazyListState()
    LaunchedEffect(activeIdx) {
        if (activeIdx >= 0) {
            listState.animateScrollToItem((activeIdx - 2).coerceAtLeast(0))
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(accent.copy(alpha = 0.85f), SpColors.Black)))
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(start = 8.dp)) {
                    Text(track.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(lyrics?.source ?: "Lyrics", color = SpColors.TextSecondary, fontSize = 12.sp)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, "Close", tint = SpColors.White)
                }
            }
            if (loading) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = SpColors.White)
                }
            } else if (lyrics == null || lyrics.lines.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No lyrics available for this song yet.", color = SpColors.TextSecondary)
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    item { Spacer(Modifier.height(24.dp)) }
                    itemsIndexed(lyrics.lines) { idx, line ->
                        val isActive = idx == activeIdx
                        Text(
                            text = line.text,
                            fontSize = if (isActive) 24.sp else 20.sp,
                            fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.SemiBold,
                            color = when {
                                !lyrics.isSynced -> SpColors.White
                                isActive -> SpColors.White
                                idx < activeIdx -> Color.White.copy(alpha = 0.45f)
                                else -> Color.White.copy(alpha = 0.65f)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = lyrics.isSynced) { onSeek(line.timeMs) },
                        )
                    }
                    item { Spacer(Modifier.height(80.dp)) }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QueueBottomSheet(
    queue: List<Track>,
    currentIndex: Int,
    onJump: (Int) -> Unit,
    onRemove: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = SpColors.Sheet,
    ) {
        Text("Up Next (${queue.size})", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
        LazyColumn(Modifier.fillMaxWidth().height(420.dp)) {
            itemsIndexed(queue) { idx, t ->
                val isCurrent = idx == currentIndex
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { onJump(idx) }
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (isCurrent) {
                        PlayingBars(Modifier.width(24.dp))
                        Spacer(Modifier.width(8.dp))
                    } else {
                        ArtworkImage(t.displayArtwork, Modifier.size(40.dp), 4.dp)
                        Spacer(Modifier.width(10.dp))
                    }
                    Column(Modifier.weight(1f)) {
                        Text(t.title, color = if (isCurrent) SpColors.Green else SpColors.White, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(t.artist, color = SpColors.TextSecondary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (!isCurrent) {
                        IconButton(onClick = { onRemove(idx) }) {
                            Icon(Icons.Rounded.Close, "Remove", tint = SpColors.TextMuted, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlaybackOptionsSheet(
    speed: Float,
    sleepRemainingSec: Int?,
    onSpeed: (Float) -> Unit,
    onSleep: (Int?) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = SpColors.Sheet) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
            Text("Playback Speed", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { s ->
                    val selected = speed == s
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (selected) SpColors.Green else SpColors.Card)
                            .clickable { onSpeed(s) }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                    ) {
                        Text("${s}x", color = if (selected) Color.Black else SpColors.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
            Text(
                if (sleepRemainingSec != null) "Sleep Timer (${sleepRemainingSec / 60}m ${sleepRemainingSec % 60}s left)"
                else "Sleep Timer",
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(null to "Off", 15 to "15m", 30 to "30m", 45 to "45m", 60 to "60m").forEach { (mins, label) ->
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(SpColors.Card)
                            .clickable { onSleep(mins); onDismiss() }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                    ) {
                        Text(label, color = SpColors.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            Spacer(Modifier.height(28.dp))
        }
    }
}

/** Pure #000000 OLED Always-On Display clock player with subtle burn-in drift. */
@Composable
private fun AodClockPlayer(
    track: Track,
    isPlaying: Boolean,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onExit: () -> Unit,
) {
    var timeText by remember { mutableStateOf("") }
    var shift by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        while (true) {
            timeText = fmt.format(Date())
            shift = ((shift + 1) % 3) - 1
            delay(15_000L)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(onClick = onExit),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.offset(y = (shift * 14).dp).padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                timeText,
                fontSize = 68.sp,
                fontWeight = FontWeight.Light,
                color = Color.White.copy(alpha = 0.85f),
            )
            Spacer(Modifier.height(28.dp))
            Text(
                track.title,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = SpColors.Green.copy(alpha = 0.9f),
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                track.artist,
                fontSize = 14.sp,
                color = Color.White.copy(alpha = 0.55f),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(30.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onPrev) {
                    Icon(Icons.Rounded.SkipPrevious, "Prev", tint = Color.White.copy(alpha = 0.65f), modifier = Modifier.size(34.dp))
                }
                IconButton(onClick = onPlayPause) {
                    Icon(
                        if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        "Play/Pause",
                        tint = Color.White.copy(alpha = 0.8f),
                        modifier = Modifier.size(40.dp),
                    )
                }
                IconButton(onClick = onNext) {
                    Icon(Icons.Rounded.SkipNext, "Next", tint = Color.White.copy(alpha = 0.65f), modifier = Modifier.size(34.dp))
                }
            }
            Spacer(Modifier.height(36.dp))
            Text("Tap anywhere to exit AOD", fontSize = 11.sp, color = Color.White.copy(alpha = 0.3f))
        }
    }
}
