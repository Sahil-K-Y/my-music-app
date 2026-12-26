package com.ankush.spotify.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.DownloadForOffline
import androidx.compose.material.icons.outlined.Equalizer
import androidx.compose.material.icons.outlined.NightlightRound
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Favorite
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
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.ankush.spotify.model.BrowseItem
import com.ankush.spotify.model.LyricLine
import com.ankush.spotify.model.LyricsResult
import com.ankush.spotify.model.RepeatModeState
import com.ankush.spotify.model.Song
import com.ankush.spotify.ui.components.AnimatedPlayIcon
import com.ankush.spotify.ui.components.PlayingBars
import com.ankush.spotify.ui.components.SpotifyArtwork
import com.ankush.spotify.ui.components.SpotifyThinScrubber
import com.ankush.spotify.ui.components.pressScale
import com.ankush.spotify.ui.theme.SpotifyTokens
import com.ankush.spotify.ui.theme.formatTime
import com.ankush.spotify.ui.theme.rememberDominantColor
import com.ankush.spotify.ui.theme.vibrantLyricsTint
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NowPlayingScreen(
    song: Song,
    artistCard: BrowseItem?,
    isPlaying: Boolean,
    isBuffering: Boolean,
    positionMs: Long,
    durationMs: Long,
    queue: List<Song>,
    queueIndex: Int,
    shuffleEnabled: Boolean,
    repeatMode: RepeatModeState,
    isLiked: Boolean,
    isDownloaded: Boolean,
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
    onEnsureLiked: () -> Unit,
    onDownload: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onJumpToQueue: (Int) -> Unit,
    onClearQueue: () -> Unit,
    onOpenMenu: () -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenSleepTimer: () -> Unit,
) {
    BackHandler(onBack = onClose)
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val dismissThresholdPx = with(LocalDensity.current) { 125.dp.toPx() }
    val dragOffsetY = remember { Animatable(0f) }

    val dominantTarget = rememberDominantColor(song.artworkUrl, fallback = Color(0xFF282828))
    val dominant by animateColorAsState(
        targetValue = dominantTarget,
        animationSpec = tween(600),
        label = "npDominant",
    )
    val lyricsCardTarget = remember(dominantTarget) {
        vibrantLyricsTint(dominantTarget)
    }
    val lyricsCardColor by animateColorAsState(
        targetValue = lyricsCardTarget,
        animationSpec = tween(600),
        label = "npLyricsBg",
    )
    val artScale by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0.91f,
        animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow),
        label = "artBreath",
    )
    val glowAlpha by animateFloatAsState(
        targetValue = if (isPlaying) 0.46f else 0.16f,
        animationSpec = tween(520),
        label = "artGlow",
    )

    var dragging by remember { mutableStateOf(false) }
    var dragFrac by remember { mutableFloatStateOf(0f) }
    var showFullLyrics by remember { mutableStateOf(false) }
    var showQueue by remember { mutableStateOf(false) }
    var showHeartPop by remember { mutableStateOf(false) }
    val swipeOffset = remember(song.id) { Animatable(0f) }

    LaunchedEffect(showHeartPop) {
        if (showHeartPop) {
            delay(650L)
            showHeartPop = false
        }
    }

    val safeDur = durationMs.coerceAtLeast(1L)
    val liveFrac = (positionMs.toFloat() / safeDur.toFloat()).coerceIn(0f, 1f)
    val shownFrac = if (dragging) dragFrac else liveFrac

    val shareTrack: () -> Unit = {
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

    val shareLyrics: (String) -> Unit = { text ->
        context.startActivity(
            Intent.createChooser(
                Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, "$text\n\n— ${song.title} (${song.artist})")
                },
                "Share lyrics",
            ),
        )
    }

    val tabularStyle = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                val dy = dragOffsetY.value.coerceAtLeast(0f)
                translationY = dy
                if (dy > 2f) {
                    shape = RoundedCornerShape((dy / 14f).coerceIn(0f, 24f).dp)
                    clip = true
                }
            }
            .background(Color.Black)
            .pointerInput(Unit) {
                detectTapGestures { }
            }
            .background(
                Brush.verticalGradient(
                    0f to dominant.copy(alpha = 0.96f),
                    0.34f to dominant.copy(alpha = 0.54f),
                    0.68f to Color(0xFF0A0A0A),
                    1f to Color.Black,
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
            // Grab handle + draggable top header to pull down and dismiss
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragEnd = {
                                if (dragOffsetY.value > dismissThresholdPx) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onClose()
                                    scope.launch { dragOffsetY.snapTo(0f) }
                                } else {
                                    scope.launch { dragOffsetY.animateTo(0f, spring(Spring.DampingRatioMediumBouncy)) }
                                }
                            },
                            onDragCancel = {
                                scope.launch { dragOffsetY.animateTo(0f, spring(Spring.DampingRatioMediumBouncy)) }
                            },
                            onVerticalDrag = { change, dragAmount ->
                                if (dragAmount > 0f || dragOffsetY.value > 0f) {
                                    change.consume()
                                    scope.launch {
                                        dragOffsetY.snapTo((dragOffsetY.value + dragAmount).coerceAtLeast(0f))
                                    }
                                }
                            },
                        )
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.height(8.dp))
                Box(
                    Modifier
                        .width(38.dp)
                        .height(4.dp)
                        .clip(SpotifyTokens.PillShape)
                        .background(Color.White.copy(alpha = 0.34f)),
                )
                Row(
                    Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onClose()
                        },
                        modifier = Modifier.size(38.dp).pressScale(0.9f),
                    ) {
                        Icon(Icons.Rounded.KeyboardArrowDown, "Minimize", tint = Color.White, modifier = Modifier.size(32.dp))
                    }
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "PLAYING FROM PLAYLIST",
                            color = Color.White.copy(alpha = 0.72f),
                            fontSize = 9.5.sp,
                            letterSpacing = 1.2.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            song.sourceLabel,
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenMenu()
                        },
                        modifier = Modifier.size(38.dp).pressScale(0.9f),
                    ) {
                        Icon(Icons.Rounded.MoreVert, "Menu", tint = Color.White)
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Large square album art w/ ambient glow, breathing scale, crossfade switch, drag tracking & double-tap always-like
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .fillMaxSize(0.98f)
                        .graphicsLayer {
                            scaleX = artScale * 1.15f
                            scaleY = artScale * 1.15f
                            alpha = glowAlpha
                        }
                        .background(
                            Brush.radialGradient(
                                listOf(dominant.copy(alpha = 0.92f), Color.Transparent),
                            ),
                        ),
                )
                AnimatedContent(
                    targetState = song.artworkUrl,
                    transitionSpec = {
                        (fadeIn(tween(260)) + scaleIn(tween(280), initialScale = 0.94f)) togetherWith
                            (fadeOut(tween(180)) + scaleOut(tween(180), targetScale = 1.03f))
                    },
                    label = "artSwap",
                ) { artUrl ->
                    SpotifyArtwork(
                        url = artUrl,
                        cornerRadius = 10.dp,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = artScale
                                scaleY = artScale
                                translationX = swipeOffset.value
                                rotationZ = swipeOffset.value / 70f
                                alpha = 1f - (abs(swipeOffset.value) / (size.width * 2.1f)).coerceIn(0f, 0.45f)
                            }
                            .shadow(26.dp, RoundedCornerShape(10.dp))
                            .pointerInput(song.id) {
                                detectTapGestures(
                                    onDoubleTap = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onEnsureLiked()
                                        showHeartPop = true
                                    },
                                )
                            }
                            .pointerInput(song.id) {
                                detectHorizontalDragGestures(
                                    onDragEnd = {
                                        if (abs(swipeOffset.value) > size.width / 4f) {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            if (swipeOffset.value < 0f) onNext() else onPrevious()
                                        }
                                        scope.launch { swipeOffset.animateTo(0f, spring(Spring.DampingRatioMediumBouncy)) }
                                    },
                                    onDragCancel = {
                                        scope.launch { swipeOffset.animateTo(0f, spring(Spring.DampingRatioMediumBouncy)) }
                                    },
                                    onHorizontalDrag = { change, delta ->
                                        change.consume()
                                        scope.launch { swipeOffset.snapTo(swipeOffset.value + delta) }
                                    },
                                )
                            },
                    )
                }
                androidx.compose.animation.AnimatedVisibility(
                    visible = showHeartPop,
                    enter = scaleIn(spring(Spring.DampingRatioMediumBouncy)) + fadeIn(tween(120)),
                    exit = scaleOut(tween(180)) + fadeOut(tween(180)),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = null,
                        tint = SpotifyTokens.Green,
                        modifier = Modifier.size(96.dp),
                    )
                }
            }

            Spacer(Modifier.height(28.dp))

            // Title + clickable artist + Download + Like
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        song.title,
                        color = Color.White,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE),
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        song.artist,
                        color = Color.White.copy(alpha = 0.78f),
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clickable { onOpenArtist(song.artist) },
                    )
                }
                if (!song.isLocal) {
                    IconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onDownload()
                        },
                        modifier = Modifier.size(38.dp).pressScale(0.88f),
                    ) {
                        Icon(
                            if (isDownloaded) Icons.Rounded.DownloadDone else Icons.Outlined.DownloadForOffline,
                            "Download",
                            tint = if (isDownloaded) SpotifyTokens.Green else Color.White.copy(alpha = 0.88f),
                            modifier = Modifier.size(23.dp),
                        )
                    }
                }
                IconButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleLike()
                    },
                    modifier = Modifier.size(42.dp).pressScale(0.86f),
                ) {
                    AnimatedContent(
                        targetState = isLiked,
                        transitionSpec = {
                            (scaleIn(spring(Spring.DampingRatioMediumBouncy), initialScale = 0.55f) + fadeIn(tween(120))) togetherWith
                                (scaleOut(tween(90), targetScale = 0.65f) + fadeOut(tween(90)))
                        },
                        label = "npLike",
                    ) { liked ->
                        Icon(
                            if (liked) Icons.Rounded.CheckCircle else Icons.Outlined.AddCircleOutline,
                            "Like",
                            tint = if (liked) SpotifyTokens.Green else Color.White,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Authentic thin Spotify scrubber
            SpotifyThinScrubber(
                fraction = shownFrac,
                onDragStart = { dragging = true },
                onDragChange = { dragFrac = it },
                onDragEnd = { f ->
                    dragging = false
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSeekFraction(f)
                },
            )
            Row(Modifier.fillMaxWidth()) {
                Text(
                    formatTime(if (dragging) (dragFrac * safeDur).toLong() else positionMs),
                    color = SpotifyTokens.TextSecondary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    style = tabularStyle,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    formatTime(durationMs),
                    color = SpotifyTokens.TextSecondary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    style = tabularStyle,
                )
            }

            Spacer(Modifier.height(10.dp))

            // Exact 5-button Spotify transport
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleShuffle()
                    },
                    modifier = Modifier.pressScale(0.88f),
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.Shuffle, "Shuffle", tint = if (shuffleEnabled) SpotifyTokens.Green else Color.White, modifier = Modifier.size(24.dp))
                        if (shuffleEnabled) {
                            Spacer(Modifier.height(2.dp))
                            Box(Modifier.size(4.dp).clip(CircleShape).background(SpotifyTokens.Green))
                        }
                    }
                }
                IconButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onPrevious()
                    },
                    modifier = Modifier.size(52.dp).pressScale(0.88f),
                ) {
                    Icon(Icons.Rounded.SkipPrevious, "Previous", tint = Color.White, modifier = Modifier.size(40.dp))
                }
                Box(
                    Modifier
                        .size(66.dp)
                        .shadow(10.dp, CircleShape)
                        .clip(CircleShape)
                        .background(Color.White)
                        .pressScale(0.90f)
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onPlayPause()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    if (isBuffering) {
                        CircularProgressIndicator(color = Color.Black, strokeWidth = 2.5.dp, modifier = Modifier.size(28.dp))
                    } else {
                        AnimatedPlayIcon(isPlaying) { playing ->
                            Icon(
                                if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                if (playing) "Pause" else "Play",
                                tint = Color.Black,
                                modifier = Modifier.size(38.dp),
                            )
                        }
                    }
                }
                IconButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onNext()
                    },
                    modifier = Modifier.size(52.dp).pressScale(0.88f),
                ) {
                    Icon(Icons.Rounded.SkipNext, "Next", tint = Color.White, modifier = Modifier.size(40.dp))
                }
                val repeatActive = repeatMode != RepeatModeState.OFF
                IconButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onCycleRepeat()
                    },
                    modifier = Modifier.pressScale(0.88f),
                ) {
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

            Spacer(Modifier.height(14.dp))

            // Utility bar: Equalizer · Sleep Timer · Share · Queue
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onOpenEqualizer, modifier = Modifier.pressScale(0.9f)) {
                    Icon(Icons.Outlined.Equalizer, "Equalizer", tint = Color.White.copy(alpha = 0.88f), modifier = Modifier.size(22.dp))
                }
                IconButton(onClick = onOpenSleepTimer, modifier = Modifier.pressScale(0.9f)) {
                    Icon(
                        Icons.Outlined.NightlightRound,
                        "Sleep timer",
                        tint = if (sleepRemaining != null) SpotifyTokens.Green else Color.White.copy(alpha = 0.88f),
                        modifier = Modifier.size(21.dp),
                    )
                }
                if (sleepRemaining != null) {
                    Text(sleepRemaining, color = SpotifyTokens.Green, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, style = tabularStyle)
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = shareTrack, modifier = Modifier.pressScale(0.9f)) {
                    Icon(Icons.Outlined.Share, "Share", tint = Color.White.copy(alpha = 0.88f), modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = { showQueue = true }, modifier = Modifier.pressScale(0.9f)) {
                    Icon(Icons.AutoMirrored.Rounded.QueueMusic, "Queue", tint = Color.White.copy(alpha = 0.88f), modifier = Modifier.size(22.dp))
                }
            }

            Spacer(Modifier.height(20.dp))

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
                        Text("Lyrics", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        if (lines.isNotEmpty()) {
                            Box(
                                Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.32f))
                                    .clickable { shareLyrics(preview.joinToString("\n") { it.text }) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Outlined.Share, "Share lyrics", tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                            Spacer(Modifier.width(8.dp))
                            Box(
                                Modifier.size(32.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.32f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.OpenInFull, "Expand lyrics", tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                    if (lyricsLoading) {
                        val shimmerAlpha by rememberInfiniteTransition(label = "lyrSkel").animateFloat(
                            initialValue = 0.14f,
                            targetValue = 0.32f,
                            animationSpec = infiniteRepeatable(tween(720), RepeatMode.Reverse),
                            label = "lyrSkelA",
                        )
                        val barColor = Color.White.copy(alpha = shimmerAlpha)
                        listOf(0.82f, 0.94f, 0.68f, 0.76f).forEach { frac ->
                            Box(
                                Modifier
                                    .fillMaxWidth(frac)
                                    .height(17.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(barColor),
                            )
                        }
                    } else {
                        preview.forEachIndexed { offset, line ->
                            val isCurrent = lyricsResult?.synced == true && (startIdx + offset == activeIdx)
                            val lineColor by animateColorAsState(
                                targetValue = if (isCurrent || lyricsResult?.synced == false) Color.White else Color.Black.copy(alpha = 0.56f),
                                animationSpec = tween(220),
                                label = "lyrPrevC",
                            )
                            Text(
                                text = line.text.ifBlank { "♪" },
                                color = lineColor,
                                fontSize = 19.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                lineHeight = 25.sp,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }

            // Scrollable Card 2: About the artist
            if (!song.isLocal) {
                val artistImg = artistCard?.artworkUrl ?: song.artworkUrl
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(SpotifyTokens.LyricsCardShape)
                        .background(SpotifyTokens.Sheet)
                        .pressScale(0.98f)
                        .clickable { onOpenArtist(song.artist) },
                ) {
                    Box(Modifier.fillMaxWidth().height(190.dp)) {
                        if (!artistImg.isNullOrBlank()) {
                            AsyncImage(
                                model = artistImg,
                                contentDescription = song.artist,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        Box(
                            Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        0f to Color.Black.copy(alpha = 0.45f),
                                        0.6f to Color.Transparent,
                                        1f to SpotifyTokens.Sheet,
                                    ),
                                ),
                        )
                        Text(
                            "About the artist",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.align(Alignment.TopStart).padding(16.dp),
                        )
                    }
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(song.artist, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("Tap to open artist page & top tracks", color = SpotifyTokens.TextSecondary, fontSize = 12.5.sp)
                        }
                        Box(
                            Modifier
                                .clip(SpotifyTokens.PillShape)
                                .background(SpotifyTokens.CardActive)
                                .padding(horizontal = 14.dp, vertical = 7.dp),
                        ) {
                            Text("Explore", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }

            // Scrollable Card 3: Credits
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(SpotifyTokens.LyricsCardShape)
                    .background(SpotifyTokens.Sheet)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Credits", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Column(Modifier.clickable { onOpenArtist(song.artist) }) {
                    Text(song.artist, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text("Main Artist", color = SpotifyTokens.TextSecondary, fontSize = 12.5.sp)
                }
                if (song.album.isNotBlank()) {
                    Column {
                        Text(song.album, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Text("Album", color = SpotifyTokens.TextSecondary, fontSize = 12.5.sp)
                    }
                }
                Column {
                    Text(
                        when {
                            isDownloaded -> "Offline Download • Saved on device"
                            song.isLocal -> "Local Storage • Device file"
                            else -> "YouTube Music • Live cached stream"
                        },
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text("Audio Source", color = SpotifyTokens.TextSecondary, fontSize = 12.5.sp)
                }
            }

            Spacer(Modifier.height(36.dp))
        }

        // Fullscreen Synced Lyrics overlay
        AnimatedVisibility(
            visible = showFullLyrics && lyricsResult != null && lyricsResult.lines.isNotEmpty(),
            enter = slideInVertically(tween(260)) { it },
            exit = slideOutVertically(tween(220)) { it },
        ) {
            lyricsResult?.let { lr ->
                FullscreenLyrics(
                    song = song,
                    lines = lr.lines,
                    synced = lr.synced,
                    positionMs = positionMs,
                    durationMs = safeDur,
                    isPlaying = isPlaying,
                    bgColor = lyricsCardColor,
                    onSeekMs = onSeekMs,
                    onSeekFraction = onSeekFraction,
                    onPlayPause = onPlayPause,
                    onShare = {
                        val active = if (lr.synced) lr.lines.indexOfLast { it.timeMs <= positionMs + 250L }.coerceAtLeast(0) else 0
                        val chunk = lr.lines.subList(active, (active + 4).coerceAtMost(lr.lines.size))
                        shareLyrics(chunk.joinToString("\n") { it.text })
                    },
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
                    Text("Queue", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    TextButton(onClick = onClearQueue) { Text("Clear upcoming", color = SpotifyTokens.Green, fontWeight = FontWeight.Bold) }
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
                            SpotifyArtwork(item.artworkUrl, cornerRadius = 4.dp, modifier = Modifier.size(46.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(item.title, color = if (isCur) SpotifyTokens.Green else Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(item.artist, color = SpotifyTokens.TextSecondary, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            if (isCur && isPlaying) {
                                Spacer(Modifier.width(8.dp))
                                PlayingBars()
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
    durationMs: Long,
    isPlaying: Boolean,
    bgColor: Color,
    onSeekMs: (Long) -> Unit,
    onSeekFraction: (Float) -> Unit,
    onPlayPause: () -> Unit,
    onShare: () -> Unit,
    onClose: () -> Unit,
) {
    BackHandler(onBack = onClose)
    val haptics = LocalHapticFeedback.current
    val tabularStyle = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
    val activeIdx = if (synced) lines.indexOfLast { it.timeMs <= positionMs + 250L }.coerceAtLeast(0) else -1
    val listState = rememberLazyListState()
    LaunchedEffect(activeIdx) {
        if (synced && activeIdx >= 0) {
            listState.animateScrollToItem((activeIdx - 2).coerceAtLeast(0))
        }
    }

    var dragging by remember { mutableStateOf(false) }
    var dragFrac by remember { mutableFloatStateOf(0f) }
    val liveFrac = (positionMs.toFloat() / durationMs.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)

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
                Text(song.title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(song.artist, color = Color.White.copy(alpha = 0.78f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            IconButton(onClick = onShare) {
                Box(Modifier.size(34.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.32f)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Share, "Share lyrics", tint = Color.White, modifier = Modifier.size(17.dp))
                }
            }
            IconButton(onClick = onClose) {
                Box(Modifier.size(34.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.32f)), contentAlignment = Alignment.Center) {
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
                val lineColor by animateColorAsState(
                    targetValue = if (isCurrent) Color.White else Color.Black.copy(alpha = 0.62f),
                    animationSpec = tween(220),
                    label = "lyrFullC",
                )
                Text(
                    text = line.text.ifBlank { "♪" },
                    color = lineColor,
                    fontSize = if (isCurrent) 25.5.sp else 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 32.sp,
                    textAlign = TextAlign.Start,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(remember { MutableInteractionSource() }, null) {
                            if (synced) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSeekMs(line.timeMs)
                            }
                        },
                )
            }
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            SpotifyThinScrubber(
                fraction = if (dragging) dragFrac else liveFrac,
                onDragStart = { dragging = true },
                onDragChange = { dragFrac = it },
                onDragEnd = { f ->
                    dragging = false
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSeekFraction(f)
                },
            )
            Row(Modifier.fillMaxWidth()) {
                Text(
                    formatTime(if (dragging) (dragFrac * durationMs).toLong() else positionMs),
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 11.5.sp,
                    style = tabularStyle,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    formatTime(durationMs),
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 11.5.sp,
                    style = tabularStyle,
                )
            }
            Spacer(Modifier.height(6.dp))
            Box(
                Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .pressScale(0.90f)
                    .clickable {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onPlayPause()
                    },
                contentAlignment = Alignment.Center,
            ) {
                AnimatedPlayIcon(isPlaying) { playing ->
                    Icon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "Play/Pause", tint = Color.Black, modifier = Modifier.size(34.dp))
                }
            }
        }
    }
}
