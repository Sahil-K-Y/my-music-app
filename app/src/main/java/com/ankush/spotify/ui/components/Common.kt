package com.ankush.spotify.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.rounded.Check
import androidx.compose.foundation.border
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Link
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.ankush.spotify.R
import com.ankush.spotify.model.DownloadState
import com.ankush.spotify.model.EqBand
import com.ankush.spotify.model.EqPreset
import com.ankush.spotify.model.Playlist
import com.ankush.spotify.model.RootTab
import com.ankush.spotify.model.SleepTimerOption
import com.ankush.spotify.model.Song
import com.ankush.spotify.ui.theme.SpotifyTokens
import com.ankush.spotify.ui.theme.rememberDominantColor
import kotlinx.coroutines.launch
import kotlin.math.abs

/** Subtle tactile shrink on press matching real Spotify mobile controls. */
fun Modifier.pressScale(target: Float = 0.96f): Modifier = composed {
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) target else 1f,
        animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium),
        label = "pressScale",
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }.pointerInput(Unit) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false)
            pressed = true
            waitForUpOrCancellation()
            pressed = false
        }
    }
}

@Composable
fun AnimatedPlayIcon(isPlaying: Boolean, content: @Composable (Boolean) -> Unit) {
    AnimatedContent(
        targetState = isPlaying,
        transitionSpec = {
            (fadeIn(tween(150)) + scaleIn(tween(180), initialScale = 0.65f)) togetherWith
                (fadeOut(tween(90)) + scaleOut(tween(90), targetScale = 0.65f))
        },
        label = "playIcon",
    ) { playing -> content(playing) }
}

/** Authentic thin Spotify progress scrubber (3dp bar, growing thumb while dragging). */
@Composable
fun SpotifyThinScrubber(
    fraction: Float,
    onDragStart: () -> Unit,
    onDragChange: (Float) -> Unit,
    onDragEnd: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    var dragging by remember { mutableStateOf(false) }
    var localFrac by remember { mutableFloatStateOf(fraction) }
    val shown = if (dragging) localFrac else fraction.coerceIn(0f, 1f)
    val thumbRadius by animateDpAsState(if (dragging) 7.5.dp else 5.5.dp, label = "thumbR")
    val trackHeight by animateDpAsState(if (dragging) 4.dp else 2.8.dp, label = "trackH")

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(28.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val f = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                    onDragEnd(f)
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        dragging = true
                        localFrac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                        onDragStart()
                        onDragChange(localFrac)
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        localFrac = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                        onDragChange(localFrac)
                    },
                    onDragEnd = {
                        dragging = false
                        onDragEnd(localFrac)
                    },
                    onDragCancel = { dragging = false },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxWidth().height(18.dp)) {
            val cy = size.height / 2f
            val h = trackHeight.toPx()
            val r = CornerRadius(h / 2f, h / 2f)
            val fillW = size.width * shown
            drawRoundRect(
                color = Color.White.copy(alpha = 0.24f),
                topLeft = Offset(0f, cy - h / 2f),
                size = Size(size.width, h),
                cornerRadius = r,
            )
            if (fillW > 0f) {
                drawRoundRect(
                    color = if (dragging) SpotifyTokens.Green else Color.White,
                    topLeft = Offset(0f, cy - h / 2f),
                    size = Size(fillW, h),
                    cornerRadius = r,
                )
            }
            drawCircle(
                color = Color.White,
                radius = thumbRadius.toPx(),
                center = Offset(fillW.coerceIn(0f, size.width), cy),
            )
        }
    }
}

@Composable
fun ShimmerSongRows(count: Int = 6) {
    val pulse by rememberInfiniteTransition(label = "skel").animateFloat(
        initialValue = 0.05f,
        targetValue = 0.14f,
        animationSpec = infiniteRepeatable(tween(780), RepeatMode.Reverse),
        label = "skelA",
    )
    val c = Color.White.copy(alpha = pulse)
    Column(Modifier.fillMaxWidth().padding(horizontal = SpotifyTokens.Gutter)) {
        repeat(count) {
            Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(50.dp).clip(SpotifyTokens.ArtShape).background(c))
                Spacer(Modifier.width(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.width(190.dp).height(13.dp).clip(SpotifyTokens.ArtShape).background(c))
                    Box(Modifier.width(115.dp).height(11.dp).clip(SpotifyTokens.ArtShape).background(c))
                }
            }
        }
    }
}

@Composable
fun ShimmerHomeFeed() {
    val pulse by rememberInfiniteTransition(label = "skelHome").animateFloat(
        initialValue = 0.05f,
        targetValue = 0.14f,
        animationSpec = infiniteRepeatable(tween(780), RepeatMode.Reverse),
        label = "skelHA",
    )
    val c = Color.White.copy(alpha = pulse)
    Column(Modifier.fillMaxWidth().padding(horizontal = SpotifyTokens.Gutter), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(4) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.weight(1f).height(56.dp).clip(SpotifyTokens.CardShape).background(c))
                    Box(Modifier.weight(1f).height(56.dp).clip(SpotifyTokens.CardShape).background(c))
                }
            }
        }
        repeat(2) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.width(140.dp).height(18.dp).clip(SpotifyTokens.ArtShape).background(c))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    repeat(3) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(Modifier.size(144.dp).clip(SpotifyTokens.CardShape).background(c))
                            Box(Modifier.width(110.dp).height(12.dp).clip(SpotifyTokens.ArtShape).background(c))
                        }
                    }
                }
            }
        }
    }
}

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
            .pressScale(0.92f)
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
            tint = SpotifyTokens.TextSecondary.copy(alpha = 0.45f),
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
    val h1 by transition.animateFloat(0.22f, 1f, infiniteRepeatable(tween(420, easing = LinearEasing), RepeatMode.Reverse), label = "b1")
    val h2 by transition.animateFloat(0.95f, 0.2f, infiniteRepeatable(tween(370, easing = LinearEasing), RepeatMode.Reverse), label = "b2")
    val h3 by transition.animateFloat(0.35f, 0.9f, infiniteRepeatable(tween(490, easing = LinearEasing), RepeatMode.Reverse), label = "b3")

    Row(
        modifier = modifier.height(14.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        listOf(h1, h2, h3).forEach { frac ->
            Box(
                Modifier
                    .width(2.8.dp)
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
    downloadState: DownloadState? = null,
    indexNumber: Int? = null,
    onClick: () -> Unit,
    onMenuClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .pressScale(0.985f)
            .clickable(onClick = onClick)
            .padding(start = SpotifyTokens.Gutter, end = 4.dp, top = 7.dp, bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (indexNumber != null) {
            Text(
                text = indexNumber.toString(),
                color = if (isCurrent) SpotifyTokens.Green else SpotifyTokens.TextSecondary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.width(24.dp),
            )
        }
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
                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (downloadState?.inProgress == true) {
                    CircularProgressIndicator(
                        progress = { downloadState.progress.coerceIn(0.05f, 1f) },
                        color = SpotifyTokens.Green,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(13.dp).padding(end = 4.dp),
                    )
                } else if (isDownloaded) {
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
    onOpenEq: () -> Unit,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val dominant = rememberDominantColor(song.artworkUrl, fallback = Color(0xFF282828))
    val containerColor by animateColorAsState(
        targetValue = Color(
            red = (dominant.red * 0.78f).coerceIn(0.08f, 0.78f),
            green = (dominant.green * 0.78f).coerceIn(0.08f, 0.78f),
            blue = (dominant.blue * 0.78f).coerceIn(0.08f, 0.78f),
            alpha = 1f,
        ),
        animationSpec = tween(460),
        label = "miniBg",
    )
    val smoothProgress = remember(song.id) { Animatable(progress.coerceIn(0f, 1f)) }
    androidx.compose.runtime.LaunchedEffect(progress, song.id) {
        val target = progress.coerceIn(0f, 1f)
        if (target < smoothProgress.value - 0.02f || abs(target - smoothProgress.value) > 0.12f) {
            smoothProgress.snapTo(target)
        } else {
            smoothProgress.animateTo(target, tween(240, easing = LinearEasing))
        }
    }
    val swipeOffset = remember(song.id) { Animatable(0f) }
    val scope = rememberCoroutineScope()

    Column(
        modifier = modifier
            .padding(horizontal = 8.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(containerColor)
            .border(0.5.dp, Color.White.copy(alpha = 0.09f), RoundedCornerShape(8.dp))
            .clickable(onClick = onExpand)
            .pointerInput(song.id) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (abs(swipeOffset.value) > size.width * 0.22f) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (swipeOffset.value < 0f) onNext() else onPrevious()
                        }
                        scope.launch { swipeOffset.animateTo(0f, spring(Spring.DampingRatioMediumBouncy)) }
                    },
                    onDragCancel = {
                        scope.launch { swipeOffset.animateTo(0f, spring(Spring.DampingRatioMediumBouncy)) }
                    },
                    onHorizontalDrag = { _, delta ->
                        scope.launch { swipeOffset.snapTo((swipeOffset.value + delta).coerceIn(-220f, 220f)) }
                    },
                )
            },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .padding(start = 8.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SpotifyArtwork(
                url = song.artworkUrl,
                cornerRadius = 5.dp,
                modifier = Modifier.size(42.dp),
            )
            Spacer(Modifier.width(10.dp))
            Column(
                Modifier
                    .weight(1f)
                    .graphicsLayer {
                        translationX = swipeOffset.value * 0.45f
                        alpha = 1f - (abs(swipeOffset.value) / 360f).coerceIn(0f, 0.45f)
                    },
            ) {
                Text(
                    text = song.title,
                    color = Color.White,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE),
                )
                Text(
                    text = song.artist,
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onOpenEq()
                },
                modifier = Modifier.size(36.dp).pressScale(0.88f),
            ) {
                Icon(Icons.Outlined.Equalizer, "Audio EQ", tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(20.dp))
            }
            IconButton(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggleLike()
                },
                modifier = Modifier.size(36.dp).pressScale(0.86f),
            ) {
                AnimatedContent(
                    targetState = isLiked,
                    transitionSpec = {
                        (scaleIn(spring(Spring.DampingRatioMediumBouncy), initialScale = 0.55f) + fadeIn(tween(120))) togetherWith
                            (scaleOut(tween(90), targetScale = 0.65f) + fadeOut(tween(90)))
                    },
                    label = "miniLike",
                ) { liked ->
                    Icon(
                        imageVector = if (liked) Icons.Rounded.CheckCircle else Icons.Outlined.AddCircleOutline,
                        contentDescription = "Like",
                        tint = if (liked) SpotifyTokens.Green else Color.White,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            IconButton(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onPlayPause()
                },
                modifier = Modifier.size(40.dp).pressScale(0.88f),
            ) {
                if (isBuffering) {
                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                } else {
                    AnimatedPlayIcon(isPlaying) { playing ->
                        Icon(
                            imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (playing) "Pause" else "Play",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }
            }
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
                .height(2.dp),
        ) {
            val frac = smoothProgress.value.coerceIn(0f, 1f)
            val r = CornerRadius(size.height / 2f, size.height / 2f)
            drawRoundRect(color = Color.White.copy(alpha = 0.22f), cornerRadius = r)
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
            0.22f to Color(0xE8000000),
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
    val haptics = LocalHapticFeedback.current
    val tint by animateColorAsState(if (selected) Color.White else SpotifyTokens.TextSecondary, tween(160), label = "nav")
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.12f else 1f,
        animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium),
        label = "navScale",
    )
    Column(
        modifier = modifier
            .pressScale(0.90f)
            .clickable(remember { MutableInteractionSource() }, null) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Icon(
            icon,
            label,
            tint = tint,
            modifier = Modifier
                .size(25.dp)
                .graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                },
        )
        Text(
            text = label,
            color = tint,
            fontSize = 10.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun ProfileDrawer(
    visible: Boolean,
    ytAccountState: com.ankush.spotify.data.YtAccountState,
    ytSyncing: Boolean,
    onDismiss: () -> Unit,
    onOpenYtLogin: () -> Unit,
    onOpenSpotifyLogin: () -> Unit,
    onSyncYt: () -> Unit,
    onSignOutYt: () -> Unit,
    onOpenLink: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenLocalFiles: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    BackHandler(enabled = visible, onBack = onDismiss)
    Box(Modifier.fillMaxSize()) {
        AnimatedVisibility(visible, enter = fadeIn(tween(200)), exit = fadeOut(tween(180))) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.68f))
                    .clickable(remember { MutableInteractionSource() }, null, onClick = onDismiss),
            )
        }
        AnimatedVisibility(
            visible,
            enter = slideInHorizontally(tween(240, easing = androidx.compose.animation.core.FastOutSlowInEasing)) { -it },
            exit = slideOutHorizontally(tween(200, easing = androidx.compose.animation.core.FastOutSlowInEasing)) { -it },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(0.84f)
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
                        Text("Spotify", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Text(
                            if (ytAccountState.isSignedIn) ytAccountState.displayName else "View library & settings",
                            color = if (ytAccountState.isSignedIn) SpotifyTokens.Green else SpotifyTokens.TextSecondary,
                            fontSize = 12.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                // YouTube Music Account card
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (ytAccountState.isSignedIn) Color(0xFF0E1D13) else Color(0xFF222222))
                        .border(
                            0.7.dp,
                            if (ytAccountState.lastError != null) SpotifyTokens.Error.copy(alpha = 0.65f)
                            else if (ytAccountState.isSignedIn) SpotifyTokens.Green.copy(alpha = 0.5f)
                            else Color.White.copy(alpha = 0.08f),
                            RoundedCornerShape(10.dp),
                        )
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (ytAccountState.isSignedIn) {
                        Text(
                            if (ytAccountState.lastError != null) "YouTube Music Needs Re-Login" else "YouTube Music Connected",
                            color = if (ytAccountState.lastError != null) SpotifyTokens.Error else SpotifyTokens.Green,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            ytAccountState.lastError
                                ?: "${ytAccountState.syncedLikedCount} likes • ${ytAccountState.syncedPlaylistCount} playlists • ${ytAccountState.syncedAlbumCount} albums • ${ytAccountState.syncedArtistCount} artists",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 11.5.sp,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                Modifier
                                    .clip(SpotifyTokens.PillShape)
                                    .background(SpotifyTokens.Green)
                                    .pressScale(0.93f)
                                    .clickable {
                                        if (ytAccountState.lastError != null) {
                                            onDismiss(); onOpenYtLogin()
                                        } else if (!ytSyncing) {
                                            onSyncYt()
                                        }
                                    }
                                    .padding(horizontal = 14.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    when {
                                        ytAccountState.lastError != null -> "Re-login"
                                        ytSyncing -> "Syncing…"
                                        else -> "Sync now"
                                    },
                                    color = Color.Black,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Box(
                                Modifier
                                    .clip(SpotifyTokens.PillShape)
                                    .border(0.8.dp, Color.White.copy(alpha = 0.3f), SpotifyTokens.PillShape)
                                    .pressScale(0.93f)
                                    .clickable { onSignOutYt() }
                                    .padding(horizontal = 14.dp, vertical = 6.dp),
                            ) {
                                Text("Sign out", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    } else {
                        Text(
                            "Connect your YouTube Music ID",
                            color = Color.White,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            "Sync feed, Likes, Playlists, Albums, Artists, History & live writes.",
                            color = SpotifyTokens.TextSecondary,
                            fontSize = 11.5.sp,
                        )
                        Box(
                            Modifier
                                .clip(SpotifyTokens.PillShape)
                                .background(SpotifyTokens.Green)
                                .pressScale(0.93f)
                                .clickable { onDismiss(); onOpenYtLogin() }
                                .padding(horizontal = 16.dp, vertical = 7.dp),
                        ) {
                            Text("Sign in", color = Color.Black, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                // Spotify Login & Import card
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF1F1F1F))
                        .border(0.6.dp, SpotifyTokens.Green.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
                        .pressScale(0.98f)
                        .clickable { onDismiss(); onOpenSpotifyLogin() }
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text("Spotify Login & Import", color = SpotifyTokens.Green, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "Import playlists & likes from Spotify (plays ad-free via YT Music).",
                        color = SpotifyTokens.TextSecondary,
                        fontSize = 11.sp,
                    )
                }
                Spacer(Modifier.height(6.dp))
                HorizontalDivider(color = SpotifyTokens.Divider)
                Spacer(Modifier.height(6.dp))
                SheetRow(Icons.Rounded.Link, "Paste YT Music / Spotify link", "Play song or import playlist", SpotifyTokens.Green) { onDismiss(); onOpenLink() }
                SheetRow(Icons.Outlined.History, "Recents", "Your listening history") { onDismiss(); onOpenHistory() }
                SheetRow(Icons.Outlined.DownloadForOffline, "Downloads", "Saved offline songs") { onDismiss(); onOpenDownloads() }
                SheetRow(Icons.Outlined.FolderOpen, "Local files", "Audio stored on this phone") { onDismiss(); onOpenLocalFiles() }
                SheetRow(Icons.Outlined.Equalizer, "Equalizer & audio", "Presets, bass & loudness") { onDismiss(); onOpenEqualizer() }
                SheetRow(Icons.Outlined.Settings, "Settings and privacy", "Playback, storage & backup") { onDismiss(); onOpenSettings() }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateSheet(
    onDismiss: () -> Unit,
    onCreatePlaylist: () -> Unit,
    onOpenSpotifyLogin: () -> Unit,
    onOpenLink: () -> Unit,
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
            Text(
                "Create",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
            )
            SheetRow(Icons.AutoMirrored.Rounded.PlaylistAdd, "Playlist", "Syncs with YouTube Music when signed in") {
                onDismiss(); onCreatePlaylist()
            }
            SheetRow(Icons.Rounded.Link, "Import link (YT Music or Spotify)", "Paste a song, album, or playlist URL", SpotifyTokens.Green) {
                onDismiss(); onOpenLink()
            }
            SheetRow(Icons.Rounded.Share, "Spotify Login & Import", "Sign in to import Spotify playlists & likes", SpotifyTokens.Green) {
                onDismiss(); onOpenSpotifyLogin()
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
    speed: Float,
    onDismiss: () -> Unit,
    onToggleLike: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onRemoveFromPlaylist: (() -> Unit)? = null,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onStartRadio: (() -> Unit)? = null,
    onOpenArtist: () -> Unit,
    onDownload: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenSpeed: () -> Unit,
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
                    Text(song.title, color = Color.White, fontSize = 15.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(song.artist, color = SpotifyTokens.TextSecondary, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            HorizontalDivider(color = SpotifyTokens.Divider, modifier = Modifier.padding(vertical = 6.dp))
            SheetRow(if (isLiked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder, if (isLiked) "Remove from Liked Songs" else "Add to Liked Songs", null, if (isLiked) SpotifyTokens.Green else Color.White) {
                onToggleLike(); onDismiss()
            }
            SheetRow(Icons.AutoMirrored.Rounded.PlaylistAdd, "Add to playlist", null) { onDismiss(); onAddToPlaylist() }
            if (onRemoveFromPlaylist != null) {
                SheetRow(Icons.Rounded.DeleteOutline, "Remove from this playlist", null, SpotifyTokens.Error) { onRemoveFromPlaylist(); onDismiss() }
            }
            SheetRow(Icons.AutoMirrored.Rounded.PlaylistPlay, "Play next", null) { onPlayNext(); onDismiss() }
            SheetRow(Icons.AutoMirrored.Rounded.QueueMusic, "Add to queue", null) { onAddToQueue(); onDismiss() }
            if (!song.isLocal && onStartRadio != null) {
                SheetRow(Icons.Outlined.Equalizer, "Start song radio", "Auto-queue similar tracks", SpotifyTokens.Green) { onStartRadio(); onDismiss() }
            }
            if (!song.isLocal) {
                SheetRow(Icons.Rounded.Search, "View artist", song.artist) { onDismiss(); onOpenArtist() }
                SheetRow(
                    if (isDownloaded) Icons.Rounded.DeleteOutline else Icons.Outlined.DownloadForOffline,
                    if (isDownloaded) "Remove download" else "Download offline",
                    null,
                    if (isDownloaded) SpotifyTokens.Green else Color.White,
                ) { onDownload(); onDismiss() }
            }
            SheetRow(Icons.Outlined.Equalizer, "Equalizer & bass boost", null) { onDismiss(); onOpenEqualizer() }
            SheetRow(Icons.Outlined.Speed, "Playback speed", "${"%.2f".format(speed).trimEnd('0').trimEnd('.')}x") { onDismiss(); onOpenSpeed() }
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
            Text("Add to playlist", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp))
            SheetRow(Icons.Outlined.Add, "New playlist", null, SpotifyTokens.Green) { onDismiss(); onCreateNew() }
            HorizontalDivider(color = SpotifyTokens.Divider)
            LazyColumn(Modifier.height(260.dp)) {
                items(playlists, key = { it.id }) { pl ->
                    SheetRow(Icons.Rounded.MusicNote, pl.name, "${pl.songCount} songs") { onPick(pl); onDismiss() }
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
        title = { Text("Give your playlist a name", color = Color.White, fontWeight = FontWeight.Bold) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                placeholder = { Text("My playlist", color = SpotifyTokens.TextSecondary) },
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
            TextButton(onClick = { if (name.isNotBlank()) { onCreate(name.trim()); onDismiss() } }) {
                Text("Create", color = SpotifyTokens.Green, fontWeight = FontWeight.Bold)
            }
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
    loudnessGain: Int,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectPreset: (EqPreset) -> Unit,
    onBandChange: (Int, Int) -> Unit,
    onBassChange: (Int) -> Unit,
    onLoudnessChange: (Int) -> Unit,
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
                Text("Equalizer", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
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
                        Text(item.label, color = if (selected) Color.Black else Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            if (bands.isEmpty()) {
                Text(
                    "Play a song first to unlock live hardware EQ bands.",
                    color = SpotifyTokens.TextSecondary,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(vertical = 10.dp),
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
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Bass", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(56.dp))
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
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Boost", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(56.dp))
                Slider(
                    value = loudnessGain.toFloat(),
                    onValueChange = { onLoudnessChange(it.toInt()) },
                    valueRange = 0f..1000f,
                    enabled = enabled,
                    colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = SpotifyTokens.Green),
                    modifier = Modifier.weight(1f),
                )
                Text("+${loudnessGain / 100}dB", color = SpotifyTokens.TextSecondary, fontSize = 12.sp, modifier = Modifier.width(42.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpeedSheet(
    currentSpeed: Float,
    onSelect: (Float) -> Unit,
    onDismiss: () -> Unit,
) {
    val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = SpotifyTokens.Sheet,
        shape = SpotifyTokens.SheetShape,
    ) {
        Column(Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
            Text("Playback speed", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp))
            HorizontalDivider(color = SpotifyTokens.Divider)
            speeds.forEach { sp ->
                val selected = abs(sp - currentSpeed) < 0.01f
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(sp); onDismiss() }
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "${"%.2f".format(sp).trimEnd('0').trimEnd('.')}x${if (sp == 1.0f) " (Normal)" else ""}",
                        color = if (selected) SpotifyTokens.Green else Color.White,
                        fontSize = 16.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        modifier = Modifier.weight(1f),
                    )
                    if (selected) Icon(Icons.Rounded.Check, null, tint = SpotifyTokens.Green)
                }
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
            Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Sleep timer", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                if (remaining != null) Text(remaining, color = SpotifyTokens.Green, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
            HorizontalDivider(color = SpotifyTokens.Divider)
            SleepTimerOption.entries.forEach { opt ->
                SheetRow(Icons.Outlined.NightlightRound, opt.label, null) { onSelect(opt); onDismiss() }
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
            Text(title, color = if (tint == SpotifyTokens.Green) SpotifyTokens.Green else if (tint == SpotifyTokens.Error) SpotifyTokens.Error else Color.White, fontSize = 15.5.sp, fontWeight = FontWeight.Medium)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, color = SpotifyTokens.TextSecondary, fontSize = 12.5.sp)
            }
        }
    }
}

@Composable
fun YouTubeLinkDialog(
    onDismiss: () -> Unit,
    onOpenSongOrPlaylist: (String, Boolean) -> Unit,
    onOpenSpotifyLogin: () -> Unit = {},
) {
    val clipboard = LocalClipboardManager.current
    val haptics = LocalHapticFeedback.current
    var urlText by remember { mutableStateOf("") }
    val parsedYt = remember(urlText) { com.ankush.spotify.data.YouTubeMusicEngine.parseYouTubeLink(urlText) }
    val parsedSpotify = remember(urlText) { com.ankush.spotify.data.SpotifyImportClient.parseSpotifyLink(urlText) }
    val hasValid = parsedYt != null || parsedSpotify != null

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SpotifyTokens.Sheet,
        titleContentColor = Color.White,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Link, null, tint = SpotifyTokens.Green, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Text("YT Music / Spotify Link", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Paste any YouTube Music or Spotify song, playlist, album, or artist link. Spotify tracks play ad-free via YouTube Music.",
                    color = SpotifyTokens.TextSecondary,
                    fontSize = 13.sp,
                )
                OutlinedTextField(
                    value = urlText,
                    onValueChange = { urlText = it },
                    placeholder = { Text("https://music.youtube.com/... or open.spotify.com/...", color = SpotifyTokens.TextMuted, fontSize = 12.5.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SpotifyTokens.Green,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        cursorColor = SpotifyTokens.Green,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        Modifier
                            .clip(SpotifyTokens.PillShape)
                            .background(SpotifyTokens.Card)
                            .border(0.5.dp, Color.White.copy(alpha = 0.14f), SpotifyTokens.PillShape)
                            .pressScale(0.93f)
                            .clickable {
                                val clip = clipboard.getText()?.text?.trim().orEmpty()
                                if (clip.isNotEmpty()) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    urlText = clip
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.ContentPaste, null, tint = Color.White, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Paste", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                    if (hasValid) {
                        val badge = when {
                            parsedYt is com.ankush.spotify.data.YouTubeMusicEngine.ParsedYouTubeLink.Video -> "YT song"
                            parsedYt is com.ankush.spotify.data.YouTubeMusicEngine.ParsedYouTubeLink.Playlist -> "YT playlist"
                            parsedYt is com.ankush.spotify.data.YouTubeMusicEngine.ParsedYouTubeLink.Artist -> "YT artist"
                            parsedSpotify is com.ankush.spotify.data.ParsedSpotifyLink.Track -> "Spotify song"
                            parsedSpotify is com.ankush.spotify.data.ParsedSpotifyLink.Playlist -> "Spotify playlist"
                            parsedSpotify is com.ankush.spotify.data.ParsedSpotifyLink.Album -> "Spotify album"
                            else -> "Valid link"
                        }
                        Box(
                            Modifier
                                .clip(SpotifyTokens.PillShape)
                                .background(Color(0xFF0E1D13))
                                .border(0.6.dp, SpotifyTokens.Green.copy(alpha = 0.65f), SpotifyTokens.PillShape)
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text(badge, color = SpotifyTokens.Green, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                if (parsedYt is com.ankush.spotify.data.YouTubeMusicEngine.ParsedYouTubeLink.Playlist) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .clip(SpotifyTokens.PillShape)
                            .border(1.dp, SpotifyTokens.Green, SpotifyTokens.PillShape)
                            .pressScale(0.96f)
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenSongOrPlaylist(urlText, true)
                                onDismiss()
                            }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("Import Playlist to Library", color = SpotifyTokens.Green, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(SpotifyTokens.PillShape)
                        .background(SpotifyTokens.Card)
                        .pressScale(0.96f)
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onDismiss()
                            onOpenSpotifyLogin()
                        }
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Or open Spotify Login & Import", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = hasValid,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onOpenSongOrPlaylist(urlText, false)
                    onDismiss()
                },
            ) {
                Text(
                    when {
                        parsedYt is com.ankush.spotify.data.YouTubeMusicEngine.ParsedYouTubeLink.Video -> "Play"
                        parsedSpotify is com.ankush.spotify.data.ParsedSpotifyLink.Track -> "Play ad-free"
                        parsedSpotify != null -> "Import"
                        else -> "Open"
                    },
                    color = if (hasValid) SpotifyTokens.Green else SpotifyTokens.TextMuted,
                    fontWeight = FontWeight.Bold,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = SpotifyTokens.TextSecondary)
            }
        },
    )
}

