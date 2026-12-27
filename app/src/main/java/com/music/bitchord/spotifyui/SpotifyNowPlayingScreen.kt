package com.music.bitchord.spotifyui

import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Equalizer
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import com.music.bitchord.data.lyrics.LyricLine
import com.music.bitchord.data.model.PLAYER_ART_PX
import com.music.bitchord.data.model.Song
import com.music.bitchord.playback.PlaybackPosition
import com.music.bitchord.playback.PlayerState
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * 100% authentic Spotify Android AMOLED Now Playing screen:
 * - Pure opaque #000000 base + subtle vertical dominant-color wash (NO mesh blobs, NO Liquid Glass!)
 * - Scrollable layout with large rounded square cover, bold title, green check toggle,
 *   slim white seekbar, BIG white circular play/pause button, and solid palette-tinted Lyrics Card right below
 * - Fullscreen synced Lyrics overlay + burn-in-safe pure black AOD clock mode (Moon icon)
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SpotifyNowPlayingScreen(
    playerState: PlayerState,
    liked: Boolean,
    shuffleEnabled: Boolean,
    lyrics: List<LyricLine>?,
    lyricsChecked: Boolean,
    aodModeInitial: Boolean = false,
    onDismiss: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleLike: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenArtist: (Song) -> Unit,
    onOpenMenu: (Song) -> Unit,
    onShare: (Song) -> Unit,
) {
    val song = playerState.song ?: return
    val baseColor = rememberSpArtworkColor(song.thumbnailUrl, fallback = Color(0xFF282828))
    val lyricsCardColor = remember(baseColor) { lerp(baseColor, Color(0xFF1A1A1A), 0.20f) }

    var showFullscreenLyrics by remember { mutableStateOf(false) }
    var aodActive by remember { mutableStateOf(aodModeInitial) }
    var showLikeFlash by remember { mutableStateOf(false) }
    var dragDownY by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(showLikeFlash) {
        if (showLikeFlash) {
            delay(750)
            showLikeFlash = false
        }
    }

    BackHandler(enabled = showFullscreenLyrics || aodActive) {
        when {
            aodActive -> aodActive = false
            showFullscreenLyrics -> showFullscreenLyrics = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SpColors.Background)
            .offset { IntOffset(0, dragDownY.roundToInt().coerceAtLeast(0)) },
    ) {
        // Pure vertical Spotify dominant-color gradient fading into true #000000 AMOLED black
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to baseColor.copy(alpha = 0.88f),
                        0.48f to baseColor.copy(alpha = 0.34f),
                        0.82f to SpColors.Background,
                        1f to SpColors.Background,
                    ),
                ),
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(bottom = 32.dp),
        ) {
            // Top bar: down arrow, "PLAYING FROM ...", Moon (AOD), Menu
            item(key = "topbar") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(Unit) {
                            detectVerticalDragGestures(
                                onVerticalDrag = { _, delta -> dragDownY = (dragDownY + delta).coerceAtLeast(0f) },
                                onDragEnd = {
                                    if (dragDownY > 180f) onDismiss()
                                    dragDownY = 0f
                                },
                                onDragCancel = { dragDownY = 0f },
                            )
                        }
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Minimize",
                            tint = SpColors.White,
                            modifier = Modifier.size(30.dp),
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "PLAYING FROM",
                            color = SpColors.White.copy(alpha = 0.72f),
                            fontFamily = FigtreeFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 10.sp,
                            letterSpacing = 1.0.sp,
                        )
                        Text(
                            text = song.playbackSource?.takeIf { it.isNotBlank() }
                                ?: song.albumName?.takeIf { it.isNotBlank() }
                                ?: "Spotify",
                            color = SpColors.White,
                            fontFamily = FigtreeFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(onClick = { aodActive = true }) {
                        Icon(
                            Icons.Outlined.Bedtime,
                            contentDescription = "Always On Display mode",
                            tint = SpColors.White,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    IconButton(onClick = { onOpenMenu(song) }) {
                        Icon(
                            Icons.Rounded.MoreVert,
                            contentDescription = "More options",
                            tint = SpColors.White,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }

            // Large crisp rounded square cover art (swipe left/right to skip, double-tap to like)
            item(key = "artwork") {
                var horizDrag by remember { mutableFloatStateOf(0f) }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 18.dp)
                        .aspectRatio(1f)
                        .shadow(24.dp, RoundedCornerShape(8.dp))
                        .clip(RoundedCornerShape(8.dp))
                        .pointerInput(song.videoId) {
                            detectHorizontalDragGestures(
                                onDragStart = { horizDrag = 0f },
                                onHorizontalDrag = { _, d -> horizDrag += d },
                                onDragEnd = {
                                    when {
                                        horizDrag < -120f -> onNext()
                                        horizDrag > 120f -> onPrevious()
                                    }
                                    horizDrag = 0f
                                },
                                onDragCancel = { horizDrag = 0f },
                            )
                        }
                        .pointerInput(song.videoId, liked) {
                            detectTapGestures(
                                onDoubleTap = {
                                    if (!liked) onToggleLike()
                                    showLikeFlash = true
                                },
                            )
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    SpCoverArt(
                        url = song.thumbnailUrl,
                        contentDescription = song.title,
                        sizePx = PLAYER_ART_PX,
                        cornerRadius = 8.dp,
                        modifier = Modifier.fillMaxSize(),
                    )
                    androidx.compose.animation.AnimatedVisibility(
                        visible = showLikeFlash,
                        enter = fadeIn(),
                        exit = fadeOut(),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.65f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = SpColors.Green,
                                modifier = Modifier.size(44.dp),
                            )
                        }
                    }
                }
            }

            // Title + Artist + Green CheckCircle button
            item(key = "metadata") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 24.dp, end = 16.dp, top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(enabled = song.artistId != null || song.artists.any { it.browseId != null }) {
                                onOpenArtist(song)
                            },
                    ) {
                        Text(
                            text = song.title,
                            color = SpColors.White,
                            fontFamily = FigtreeFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 22.sp,
                            letterSpacing = (-0.5).sp,
                            maxLines = 1,
                            modifier = Modifier.basicMarquee(),
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = song.artist,
                            color = SpColors.White.copy(alpha = 0.72f),
                            fontFamily = FigtreeFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    IconButton(onClick = onToggleLike, modifier = Modifier.size(46.dp)) {
                        Icon(
                            imageVector = if (liked) Icons.Rounded.CheckCircle else Icons.Outlined.AddCircleOutline,
                            contentDescription = if (liked) "Liked" else "Like song",
                            tint = if (liked) SpColors.Green else SpColors.White,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }
            }

            // Slim white seekbar + tabular timestamps
            item(key = "scrubber") {
                SpScrubber(
                    position = playerState.position,
                    durationMs = playerState.durationMs,
                    onSeekTo = onSeekTo,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 10.dp),
                )
            }

            // Transport controls: Shuffle | Prev | BIG solid WHITE circle Play/Pause | Next | Repeat
            item(key = "transport") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        IconButton(onClick = onToggleShuffle) {
                            Icon(
                                Icons.Rounded.Shuffle,
                                contentDescription = "Shuffle",
                                tint = if (shuffleEnabled) SpColors.Green else SpColors.White,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(4.dp)
                                .clip(CircleShape)
                                .background(if (shuffleEnabled) SpColors.Green else Color.Transparent),
                        )
                    }
                    IconButton(onClick = onPrevious, modifier = Modifier.size(52.dp)) {
                        Icon(
                            Icons.Rounded.SkipPrevious,
                            contentDescription = "Previous",
                            tint = SpColors.White,
                            modifier = Modifier.size(38.dp),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .clip(CircleShape)
                            .background(SpColors.White)
                            .clickable(onClick = onTogglePlay),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (playerState.isLoading) {
                            CircularProgressIndicator(
                                color = SpColors.Background,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(28.dp),
                            )
                        } else {
                            Icon(
                                imageVector = if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (playerState.isPlaying) "Pause" else "Play",
                                tint = SpColors.Background,
                                modifier = Modifier.size(40.dp),
                            )
                        }
                    }
                    IconButton(onClick = onNext, modifier = Modifier.size(52.dp)) {
                        Icon(
                            Icons.Rounded.SkipNext,
                            contentDescription = "Next",
                            tint = SpColors.White,
                            modifier = Modifier.size(38.dp),
                        )
                    }
                    val repeatActive = playerState.repeatMode != Player.REPEAT_MODE_OFF
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        IconButton(onClick = onCycleRepeat) {
                            Icon(
                                imageVector = if (playerState.repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                                contentDescription = "Repeat",
                                tint = if (repeatActive) SpColors.Green else SpColors.White,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(4.dp)
                                .clip(CircleShape)
                                .background(if (repeatActive) SpColors.Green else Color.Transparent),
                        )
                    }
                }
            }

            // Utility row: EQ / Audio quality badge | Timer, Share, Queue
            item(key = "utility") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onOpenEqualizer)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Outlined.Equalizer,
                            contentDescription = "Equalizer",
                            tint = SpColors.Green,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (playerState.isQualityUpgraded) "Lossless Audio" else "Audio & EQ",
                            color = SpColors.Green,
                            fontFamily = FigtreeFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.5.sp,
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = onOpenSleepTimer, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Outlined.Timer, contentDescription = "Sleep timer", tint = SpColors.White, modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = { onShare(song) }, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Rounded.Share, contentDescription = "Share", tint = SpColors.White, modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = onOpenQueue, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Rounded.QueueMusic, contentDescription = "Queue", tint = SpColors.White, modifier = Modifier.size(22.dp))
                    }
                }
            }

            // Iconic Spotify scroll-down Lyrics Card right underneath controls!
            item(key = "lyrics_card") {
                SpInlineLyricsCard(
                    lyrics = lyrics,
                    lyricsChecked = lyricsChecked,
                    position = playerState.position,
                    cardColor = lyricsCardColor,
                    onExpand = { showFullscreenLyrics = true },
                    onSeekTo = onSeekTo,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                )
            }
        }

        // Fullscreen Spotify Lyrics overlay
        AnimatedVisibility(
            visible = showFullscreenLyrics,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
        ) {
            SpFullscreenLyricsView(
                song = song,
                lyrics = lyrics,
                lyricsChecked = lyricsChecked,
                playerState = playerState,
                cardColor = lyricsCardColor,
                onClose = { showFullscreenLyrics = false },
                onTogglePlay = onTogglePlay,
                onSeekTo = onSeekTo,
            )
        }

        // Burn-in-safe pure AMOLED black AOD Clock Mode
        AnimatedVisibility(
            visible = aodActive,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            SpAodClockOverlay(
                song = song,
                isPlaying = playerState.isPlaying,
                onDismiss = { aodActive = false },
                onTogglePlay = onTogglePlay,
                onPrevious = onPrevious,
                onNext = onNext,
            )
        }
    }
}

@Composable
private fun SpScrubber(
    position: PlaybackPosition,
    durationMs: Long,
    onSeekTo: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }

    val rawFraction = if (durationMs > 0L) {
        (position.positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val shownFraction = if (dragging) dragFraction else rawFraction
    val shownMs = if (dragging && durationMs > 0L) (dragFraction * durationMs).toLong() else position.positionMs

    Column(modifier = modifier) {
        Slider(
            value = shownFraction,
            onValueChange = {
                dragging = true
                dragFraction = it
            },
            onValueChangeFinished = {
                dragging = false
                if (durationMs > 0L) onSeekTo((dragFraction * durationMs).toLong())
            },
            colors = SliderDefaults.colors(
                thumbColor = SpColors.White,
                activeTrackColor = SpColors.White,
                inactiveTrackColor = SpColors.White.copy(alpha = 0.24f),
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = SpFormat.duration(shownMs),
                color = SpColors.White.copy(alpha = 0.72f),
                fontFamily = FigtreeFamily,
                fontSize = 11.5.sp,
                style = TextStyle(fontFeatureSettings = "tnum"),
            )
            Text(
                text = SpFormat.duration(durationMs),
                color = SpColors.White.copy(alpha = 0.72f),
                fontFamily = FigtreeFamily,
                fontSize = 11.5.sp,
                style = TextStyle(fontFeatureSettings = "tnum"),
            )
        }
    }
}

@Composable
private fun SpInlineLyricsCard(
    lyrics: List<LyricLine>?,
    lyricsChecked: Boolean,
    position: PlaybackPosition,
    cardColor: Color,
    onExpand: () -> Unit,
    onSeekTo: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val lines = lyrics.orEmpty().filterNot { it.isGap }
    val posMs = position.positionMs
    val activeIdx = remember(lines, posMs) {
        lines.indexOfLast { it.timeMs <= posMs }.coerceAtLeast(0)
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(cardColor)
            .clickable(enabled = lines.isNotEmpty(), onClick = onExpand)
            .padding(18.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Lyrics",
                color = SpColors.White,
                fontFamily = FigtreeFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
            )
            if (lines.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.28f))
                        .clickable(onClick = onExpand),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.OpenInFull, contentDescription = "Expand lyrics", tint = SpColors.White, modifier = Modifier.size(16.dp))
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        when {
            !lyricsChecked && lines.isEmpty() -> {
                Text(
                    "Loading lyrics…",
                    color = SpColors.White.copy(alpha = 0.72f),
                    fontFamily = FigtreeFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                )
            }
            lines.isEmpty() -> {
                Text(
                    "Couldn't find lyrics for this track.",
                    color = SpColors.White.copy(alpha = 0.72f),
                    fontFamily = FigtreeFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 15.sp,
                )
            }
            else -> {
                val start = (activeIdx - 1).coerceAtLeast(0)
                val end = (activeIdx + 4).coerceAtMost(lines.size)
                lines.subList(start, end).forEachIndexed { offset, line ->
                    val realIdx = start + offset
                    val isCurrent = realIdx == activeIdx
                    Text(
                        text = line.text,
                        color = if (isCurrent) SpColors.White else Color.Black.copy(alpha = 0.56f),
                        fontFamily = FigtreeFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 20.sp,
                        lineHeight = 26.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { if (line.timeMs > 0L) onSeekTo(line.timeMs) }
                            .padding(vertical = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SpFullscreenLyricsView(
    song: Song,
    lyrics: List<LyricLine>?,
    lyricsChecked: Boolean,
    playerState: PlayerState,
    cardColor: Color,
    onClose: () -> Unit,
    onTogglePlay: () -> Unit,
    onSeekTo: (Long) -> Unit,
) {
    val lines = remember(lyrics) { lyrics.orEmpty().filterNot { it.isGap } }
    val posMs = playerState.position.positionMs
    val activeIdx = remember(lines, posMs) {
        lines.indexOfLast { it.timeMs <= posMs }.coerceAtLeast(0)
    }
    val listState = rememberLazyListState()

    LaunchedEffect(activeIdx) {
        if (lines.isNotEmpty() && activeIdx in lines.indices) {
            listState.animateScrollToItem((activeIdx - 2).coerceAtLeast(0))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(cardColor)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.CloseFullscreen, contentDescription = "Close lyrics", tint = SpColors.White)
            }
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(song.title, color = SpColors.White, fontFamily = FigtreeFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(song.artist, color = SpColors.White.copy(alpha = 0.72f), fontFamily = FigtreeFamily, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.size(48.dp))
        }

        if (lines.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(
                    if (lyricsChecked) "No lyrics available" else "Loading lyrics…",
                    color = SpColors.White.copy(alpha = 0.8f),
                    fontFamily = FigtreeFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                )
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                itemsIndexed(lines) { index, line ->
                    val isCurrent = index == activeIdx
                    Text(
                        text = line.text,
                        color = if (isCurrent) SpColors.White else Color.Black.copy(alpha = 0.45f),
                        fontFamily = FigtreeFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 25.sp,
                        lineHeight = 32.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { if (line.timeMs > 0L) onSeekTo(line.timeMs) },
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.4f to cardColor,
                    ),
                )
                .padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            SpScrubber(
                position = playerState.position,
                durationMs = playerState.durationMs,
                onSeekTo = onSeekTo,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(SpColors.White)
                    .clickable(onClick = onTogglePlay),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (playerState.isPlaying) "Pause" else "Play",
                    tint = SpColors.Background,
                    modifier = Modifier.size(34.dp),
                )
            }
        }
    }
}

/** Pure #000000 AMOLED burn-in-safe Always-On Display clock mode. */
@Composable
private fun SpAodClockOverlay(
    song: Song,
    isPlaying: Boolean,
    onDismiss: () -> Unit,
    onTogglePlay: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    val context = LocalContext.current
    var nowText by remember { mutableStateOf("") }
    var dateText by remember { mutableStateOf("") }
    var driftIndex by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        val timeFmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        val dateFmt = SimpleDateFormat("EEE, d MMM", Locale.getDefault())
        while (true) {
            val now = Date()
            nowText = timeFmt.format(now)
            dateText = dateFmt.format(now)
            driftIndex = (driftIndex + 1) % 6
            delay(30_000L)
        }
    }

    DisposableEffect(Unit) {
        val activity = context as? android.app.Activity
        val prevKeep = activity?.window?.attributes?.flags?.and(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) ?: 0
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            if (prevKeep == 0) activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    val driftOffsets = listOf(0 to 0, 8 to -6, -8 to 8, 6 to 10, -6 to -10, 4 to -4)
    val (dx, dy) = driftOffsets[driftIndex]

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(Unit) {
                detectTapGestures(onDoubleTap = { onDismiss() })
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .offset(x = dx.dp, y = dy.dp)
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = nowText,
                color = Color.White.copy(alpha = 0.80f),
                fontFamily = FigtreeFamily,
                fontWeight = FontWeight.Light,
                fontSize = 72.sp,
                style = TextStyle(fontFeatureSettings = "tnum"),
            )
            Text(
                text = dateText,
                color = Color.White.copy(alpha = 0.45f),
                fontFamily = FigtreeFamily,
                fontSize = 15.sp,
            )
            Spacer(Modifier.height(42.dp))
            SpCoverArt(
                url = song.thumbnailUrl,
                contentDescription = song.title,
                cornerRadius = 10.dp,
                modifier = Modifier.size(92.dp),
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = song.title,
                color = Color.White.copy(alpha = 0.86f),
                fontFamily = FigtreeFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = song.artist,
                color = SpColors.Green.copy(alpha = 0.80f),
                fontFamily = FigtreeFamily,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(28.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(26.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onPrevious) {
                    Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = Color.White.copy(alpha = 0.65f), modifier = Modifier.size(32.dp))
                }
                IconButton(onClick = onTogglePlay) {
                    Icon(
                        if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = "Play/Pause",
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(38.dp),
                    )
                }
                IconButton(onClick = onNext) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = Color.White.copy(alpha = 0.65f), modifier = Modifier.size(32.dp))
                }
            }
            Spacer(Modifier.height(28.dp))
            Text(
                text = "Double-tap to exit AOD",
                color = Color.White.copy(alpha = 0.28f),
                fontFamily = FigtreeFamily,
                fontSize = 11.5.sp,
            )
        }
    }
}
