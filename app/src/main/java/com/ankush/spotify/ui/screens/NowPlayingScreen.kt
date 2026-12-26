package com.ankush.spotify.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Equalizer
import androidx.compose.material.icons.outlined.NightlightRound
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ankush.spotify.model.LyricLine
import com.ankush.spotify.model.LyricsResult
import com.ankush.spotify.model.RepeatModeState
import com.ankush.spotify.model.Song
import com.ankush.spotify.ui.components.SpotifyArtwork
import com.ankush.spotify.ui.theme.SpotifyTokens
import com.ankush.spotify.ui.theme.formatTime
import com.ankush.spotify.ui.theme.rememberDominantColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NowPlayingScreen(
    song: Song,
    isPlaying: Boolean,
    isBuffering: Boolean,
    positionMs: Long,
    durationMs: Long,
    queue: List<Song>,
    queueIndex: Int,
    shuffleEnabled: Boolean,
    repeatMode: RepeatModeState,
    isLiked: Boolean,
    lyricsResult: LyricsResult?,
    lyricsLoading: Boolean,
    sleepRemaining: String?,
    onClose: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeekFraction: (Float) -> Unit,
    onSeekMs: (Long) -> Unit,
    onToggleLike: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onJumpToQueue: (Int) -> Unit,
    onClearQueue: () -> Unit,
    onOpenMenu: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenSleepTimer: () -> Unit,
) {
    BackHandler(onBack = onClose)
    val context = LocalContext.current
    val dominant = rememberDominantColor(song.artworkUrl, fallback = Color(0xFF282828))
    val lyricsCardColor = remember(dominant) {
        Color(
            red = (dominant.red * 0.92f).coerceIn(0.18f, 0.72f),
            green = (dominant.green * 0.92f).coerceIn(0.18f, 0.72f),
            blue = (dominant.blue * 0.92f).coerceIn(0.18f, 0.72f),
            alpha = 1f,
        )
    }

    var dragging by remember { mutableStateOf(false) }
    var dragFrac by remember { mutableFloatStateOf(0f) }
    var showFullLyrics by remember { mutableStateOf(false) }
    var showQueue by remember { mutableStateOf(false) }
    var artSwipe by remember { mutableFloatStateOf(0f) }

    val safeDur = durationMs.coerceAtLeast(1L)
    val liveFrac = (positionMs.toFloat() / safeDur.toFloat()).coerceIn(0f, 1f)
    val shownFrac = if (dragging) dragFrac else liveFrac

    val shareTrack = {
        val url = if (!song.isLocal) "https://music.youtube.com/watch?v=${song.id}" else song.title
        context.startActivity(
            Intent.createChooser(
                Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, "${song.title} — ${song.artist}\n$url")
                },
                "Share song",
            ),
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0f to dominant.copy(alpha = 0.95f),
                    0.46f to dominant.copy(alpha = 0.35f),
                    0.78f to SpotifyTokens.Bg,
                    1f to SpotifyTokens.Bg,
                ),
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.statusBars)
                .navigationBarsPadding()
                .padding(horizontal = 22.dp),
        ) {
            // Header
            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onClose, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Rounded.KeyboardArrowDown, "Minimize", tint = Color.White, modifier = Modifier.size(30.dp))
                }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("PLAYING FROM", color = Color.White.copy(alpha = 0.72f), fontSize = 10.sp, letterSpacing = 1.1.sp, fontWeight = FontWeight.W600)
                    Text(song.sourceLabel, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.W700, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconButton(onClick = onOpenMenu, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Rounded.MoreVert, "Menu", tint = Color.White)
                }
            }

            Spacer(Modifier.height(10.dp))

            // Large square album art w/ swipe skip & double-tap like
            SpotifyArtwork(
                url = song.artworkUrl,
                cornerRadius = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .pointerInput(song.id) {
                        detectTapGestures(onDoubleTap = { onToggleLike() })
                    }
                    .pointerInput(song.id) {
                        detectHorizontalDragGestures(
                            onDragStart = { artSwipe = 0f },
                            onDragEnd = {
                                if (artSwipe < -100f) onNext()
                                else if (artSwipe > 100f) onPrevious()
                                artSwipe = 0f
                            },
                            onHorizontalDrag = { _, d -> artSwipe += d },
                        )
                    },
            )

            Spacer(Modifier.height(28.dp))

            // Title + artist + like toggle
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(song.title, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.W800, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(2.dp))
                    Text(song.artist, color = Color.White.copy(alpha = 0.74f), fontSize = 15.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconButton(onClick = onToggleLike) {
                    Icon(
                        if (isLiked) Icons.Rounded.CheckCircle else Icons.Outlined.AddCircleOutline,
                        "Like",
                        tint = if (isLiked) SpotifyTokens.Green else Color.White,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // Scrubber
            Slider(
                value = shownFrac,
                onValueChange = {
                    dragging = true
                    dragFrac = it
                },
                onValueChangeFinished = {
                    onSeekFraction(dragFrac)
                    dragging = false
                },
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = Color.White,
                    inactiveTrackColor = Color.White.copy(alpha = 0.25f),
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(Modifier.fillMaxWidth()) {
                Text(
                    formatTime(if (dragging) (dragFrac * safeDur).toLong() else positionMs),
                    color = SpotifyTokens.TextSecondary,
                    fontSize = 12.sp,
                )
                Spacer(Modifier.weight(1f))
                Text(formatTime(durationMs), color = SpotifyTokens.TextSecondary, fontSize = 12.sp)
            }

            Spacer(Modifier.height(10.dp))

            // 5-button Spotify transport
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onToggleShuffle) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.Shuffle, "Shuffle", tint = if (shuffleEnabled) SpotifyTokens.Green else Color.White, modifier = Modifier.size(24.dp))
                        if (shuffleEnabled) {
                            Spacer(Modifier.height(2.dp))
                            Box(Modifier.size(4.dp).clip(CircleShape).background(SpotifyTokens.Green))
                        }
                    }
                }
                IconButton(onClick = onPrevious, modifier = Modifier.size(50.dp)) {
                    Icon(Icons.Rounded.SkipPrevious, "Previous", tint = Color.White, modifier = Modifier.size(38.dp))
                }
                Box(
                    Modifier
                        .size(66.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .clickable(onClick = onPlayPause),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isBuffering) {
                        CircularProgressIndicator(color = Color.Black, strokeWidth = 2.5.dp, modifier = Modifier.size(28.dp))
                    } else {
                        Icon(
                            if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            if (isPlaying) "Pause" else "Play",
                            tint = Color.Black,
                            modifier = Modifier.size(38.dp),
                        )
                    }
                }
                IconButton(onClick = onNext, modifier = Modifier.size(50.dp)) {
                    Icon(Icons.Rounded.SkipNext, "Next", tint = Color.White, modifier = Modifier.size(38.dp))
                }
                val repeatActive = repeatMode != RepeatModeState.OFF
                IconButton(onClick = onCycleRepeat) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            if (repeatMode == RepeatModeState.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                            "Repeat",
                            tint = if (repeatActive) SpotifyTokens.Green else Color.White,
                            modifier = Modifier.size(24.dp),
                        )
                        if (repeatActive) {
                            Spacer(Modifier.height(2.dp))
                            Box(Modifier.size(4.dp).clip(CircleShape).background(SpotifyTokens.Green))
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Utility bar: Equalizer · Sleep Timer · Share · Queue
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onOpenEqualizer) {
                    Icon(Icons.Outlined.Equalizer, "Equalizer", tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(22.dp))
                }
                IconButton(onClick = onOpenSleepTimer) {
                    Icon(
                        Icons.Outlined.NightlightRound,
                        "Sleep timer",
                        tint = if (sleepRemaining != null) SpotifyTokens.Green else Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(21.dp),
                    )
                }
                if (sleepRemaining != null) {
                    Text(sleepRemaining, color = SpotifyTokens.Green, fontSize = 11.5.sp, fontWeight = FontWeight.W700)
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = shareTrack) {
                    Icon(Icons.Outlined.Share, "Share", tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = { showQueue = true }) {
                    Icon(Icons.AutoMirrored.Rounded.QueueMusic, "Queue", tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(22.dp))
                }
            }

            Spacer(Modifier.height(18.dp))

            // Scrollable Card 1: Live Synced Lyrics Preview
            val lines = lyricsResult?.lines.orEmpty()
            if (lyricsLoading || lines.isNotEmpty()) {
                val activeIdx = if (lyricsResult?.synced == true) {
                    lines.indexOfLast { it.timeMs <= positionMs + 250L }.coerceAtLeast(0)
                } else 0
                val startIdx = (activeIdx - 1).coerceAtLeast(0)
                val preview = lines.subList(startIdx, (startIdx + 5).coerceAtMost(lines.size))

                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(SpotifyTokens.LyricsCardShape)
                        .background(lyricsCardColor)
                        .clickable(enabled = lines.isNotEmpty()) { showFullLyrics = true }
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Lyrics", color = Color.White, fontSize = 15.5.sp, fontWeight = FontWeight.W700, modifier = Modifier.weight(1f))
                        if (lines.isNotEmpty()) {
                            Box(
                                Modifier.size(30.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.35f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.OpenInFull, "Expand lyrics", tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                    if (lyricsLoading) {
                        Text("Searching synced lyrics…", color = Color.White.copy(alpha = 0.78f), fontSize = 14.sp)
                    } else {
                        preview.forEachIndexed { offset, line ->
                            val isCurrent = lyricsResult?.synced == true && (startIdx + offset == activeIdx)
                            Text(
                                text = line.text.ifBlank { "♪" },
                                color = if (isCurrent || lyricsResult?.synced == false) Color.White else Color.Black.copy(alpha = 0.58f),
                                fontSize = 19.sp,
                                fontWeight = FontWeight.W800,
                                lineHeight = 25.sp,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }

            // Scrollable Card 2: Song Credits
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(SpotifyTokens.LyricsCardShape)
                    .background(SpotifyTokens.Sheet)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Credits", color = Color.White, fontSize = 15.5.sp, fontWeight = FontWeight.W700)
                Column {
                    Text(song.artist, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.W600)
                    Text("Main Artist", color = SpotifyTokens.TextSecondary, fontSize = 12.5.sp)
                }
                if (song.album.isNotBlank()) {
                    Column {
                        Text(song.album, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.W600)
                        Text("Album", color = SpotifyTokens.TextSecondary, fontSize = 12.5.sp)
                    }
                }
                Column {
                    Text(if (song.isLocal) "Offline / Device Storage" else "YouTube Music", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.W600)
                    Text("Audio Source", color = SpotifyTokens.TextSecondary, fontSize = 12.5.sp)
                }
            }

            Spacer(Modifier.height(34.dp))
        }

        // Fullscreen Synced Lyrics overlay
        AnimatedVisibility(
            visible = showFullLyrics && lyricsResult != null && lyricsResult.lines.isNotEmpty(),
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
        ) {
            lyricsResult?.let { lr ->
                FullscreenLyrics(
                    song = song,
                    lines = lr.lines,
                    synced = lr.synced,
                    positionMs = positionMs,
                    isPlaying = isPlaying,
                    bgColor = lyricsCardColor,
                    onSeekMs = onSeekMs,
                    onPlayPause = onPlayPause,
                    onClose = { showFullLyrics = false },
                )
            }
        }
    }

    if (showQueue) {
        ModalBottomSheet(
            onDismissRequest = { showQueue = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = SpotifyTokens.Sheet,
            shape = SpotifyTokens.SheetShape,
        ) {
            Column(Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Queue", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.W700, modifier = Modifier.weight(1f))
                    TextButton(onClick = onClearQueue) { Text("Clear upcoming", color = SpotifyTokens.Green) }
                }
                LazyColumn(Modifier.height(360.dp)) {
                    itemsIndexed(queue, key = { i, s -> "q_${s.id}_$i" }) { idx, item ->
                        val isCur = idx == queueIndex
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onJumpToQueue(idx)
                                    showQueue = false
                                }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SpotifyArtwork(item.artworkUrl, cornerRadius = 4.dp, modifier = Modifier.size(44.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(item.title, color = if (isCur) SpotifyTokens.Green else Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.W600, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(item.artist, color = SpotifyTokens.TextSecondary, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FullscreenLyrics(
    song: Song,
    lines: List<LyricLine>,
    synced: Boolean,
    positionMs: Long,
    isPlaying: Boolean,
    bgColor: Color,
    onSeekMs: (Long) -> Unit,
    onPlayPause: () -> Unit,
    onClose: () -> Unit,
) {
    BackHandler(onBack = onClose)
    val activeIdx = if (synced) lines.indexOfLast { it.timeMs <= positionMs + 250L }.coerceAtLeast(0) else -1
    val listState = rememberLazyListState()
    LaunchedEffect(activeIdx) {
        if (synced && activeIdx >= 0) {
            listState.animateScrollToItem((activeIdx - 2).coerceAtLeast(0))
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(bgColor)
            .windowInsetsPadding(WindowInsets.statusBars)
            .navigationBarsPadding(),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f).padding(start = 8.dp)) {
                Text(song.title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.W700, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(song.artist, color = Color.White.copy(alpha = 0.78f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            IconButton(onClick = onClose) {
                Box(Modifier.size(34.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.35f)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Close, "Close lyrics", tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }
        }
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 22.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            itemsIndexed(lines) { idx, line ->
                val isCurrent = !synced || idx == activeIdx
                Text(
                    text = line.text.ifBlank { "♪" },
                    color = if (isCurrent) Color.White else Color.Black.copy(alpha = 0.62f),
                    fontSize = if (isCurrent) 25.sp else 22.sp,
                    fontWeight = FontWeight.W800,
                    lineHeight = 31.sp,
                    textAlign = TextAlign.Start,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(remember { MutableInteractionSource() }, null) {
                            if (synced) onSeekMs(line.timeMs)
                        },
                )
            }
        }
        Box(Modifier.fillMaxWidth().padding(bottom = 20.dp), contentAlignment = Alignment.Center) {
            Box(
                Modifier.size(56.dp).clip(CircleShape).background(Color.White).clickable(onClick = onPlayPause),
                contentAlignment = Alignment.Center,
            ) {
                Icon(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "Play/Pause", tint = Color.Black, modifier = Modifier.size(32.dp))
            }
        }
    }
}
