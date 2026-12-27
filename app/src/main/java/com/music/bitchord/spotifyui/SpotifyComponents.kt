package com.music.bitchord.spotifyui

import android.graphics.Bitmap
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.DownloadForOffline
import androidx.compose.material.icons.outlined.Equalizer
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import androidx.palette.graphics.Palette
import coil3.SingletonImageLoader
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import com.music.bitchord.auth.GoogleAccountSession
import com.music.bitchord.data.OfflinePlaylist
import com.music.bitchord.data.model.Account
import com.music.bitchord.data.model.AccountChannel
import com.music.bitchord.data.model.CARD_ART_PX
import com.music.bitchord.data.model.PlaylistPrivacy
import com.music.bitchord.data.model.ROW_ART_PX
import com.music.bitchord.data.model.ShelfItem
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.UserPlaylist
import com.music.bitchord.data.model.artworkAt
import com.music.bitchord.playback.PlaybackPosition
import com.music.bitchord.playback.PlayerState
import com.music.bitchord.playback.SleepTimer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

enum class SpTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    HOME("Home", Icons.Rounded.Home, Icons.Outlined.Home),
    SEARCH("Search", Icons.Rounded.Search, Icons.Outlined.Search),
    LIBRARY("Your Library", Icons.Rounded.LibraryMusic, Icons.Outlined.LibraryMusic),
}

object SpFormat {
    fun duration(ms: Long): String {
        val totalSec = (ms.coerceAtLeast(0L)) / 1000L
        val h = totalSec / 3600L
        val m = (totalSec % 3600L) / 60L
        val s = totalSec % 60L
        return if (h > 0) {
            String.format(Locale.US, "%d:%02d:%02d", h, m, s)
        } else {
            String.format(Locale.US, "%d:%02d", m, s)
        }
    }
}

private val artworkColorCache = object : LinkedHashMap<String, Color>(48, 0.75f, true) {
    override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Color>?): Boolean = size > 64
}

@Composable
fun rememberSpArtworkColor(url: String?, fallback: Color = Color(0xFF282828)): Color {
    val context = LocalContext.current
    var target by remember(url, fallback) {
        mutableStateOf(url?.let { artworkColorCache[it] } ?: fallback)
    }

    LaunchedEffect(url) {
        if (url.isNullOrBlank()) {
            target = fallback
            return@LaunchedEffect
        }
        artworkColorCache[url]?.let {
            target = it
            return@LaunchedEffect
        }
        val extracted = withContext(Dispatchers.IO) {
            runCatching {
                val request = ImageRequest.Builder(context)
                    .data(url.artworkAt(160))
                    .size(120)
                    .allowHardware(false)
                    .build()
                val bitmap: Bitmap = (SingletonImageLoader.get(context).execute(request) as? SuccessResult)
                    ?.image?.toBitmap() ?: return@runCatching null
                val palette = Palette.from(bitmap).maximumColorCount(16).generate()
                val swatch = palette.vibrantSwatch
                    ?: palette.mutedSwatch
                    ?: palette.darkVibrantSwatch
                    ?: palette.dominantSwatch
                swatch?.rgb?.let { rgb ->
                    val raw = Color(rgb)
                    // Clamp brightness so white typography stays crisp over every cover.
                    lerp(raw, SpColors.Background, 0.30f)
                }
            }.getOrNull()
        }
        if (extracted != null) {
            artworkColorCache[url] = extracted
            target = extracted
        }
    }

    val animated by animateColorAsState(
        targetValue = target,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "spArtworkTint",
    )
    return animated
}

/** Crisp Spotify rounded cover image with dark placeholder. */
@Composable
fun SpCoverArt(
    url: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    sizePx: Int = ROW_ART_PX,
    cornerRadius: Dp = 4.dp,
    circular: Boolean = false,
) {
    val shape = if (circular) CircleShape else RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .clip(shape)
            .background(SpColors.Card),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = if (circular) Icons.Rounded.Person else Icons.Rounded.MusicNote,
            contentDescription = null,
            tint = SpColors.TextTertiary,
            modifier = Modifier.fillMaxSize(0.42f),
        )
        if (!url.isNullOrBlank()) {
            AsyncImage(
                model = url.artworkAt(sizePx),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/** Circular user avatar shown in top-left of Home, Search, and Your Library. */
@Composable
fun SpProfileAvatar(
    account: Account?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(if (account != null) SpColors.Green else Color(0xFF535353))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        val url = account?.thumbnailUrl
        if (!url.isNullOrBlank()) {
            AsyncImage(
                model = url.artworkAt(120),
                contentDescription = "Account",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            val initial = account?.name?.firstOrNull()?.uppercaseChar()?.toString()
            if (initial != null) {
                Text(
                    text = initial,
                    color = SpColors.Background,
                    fontFamily = FigtreeFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp,
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Person,
                    contentDescription = "Account",
                    tint = SpColors.White,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

/** Iconic flat Spotify filter pill (green active w/ black text, dark grey unselected). */
@Composable
fun SpFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg by animateColorAsState(
        targetValue = if (selected) SpColors.Green else SpColors.Chip,
        animationSpec = tween(160),
        label = "pillBg",
    )
    val fg by animateColorAsState(
        targetValue = if (selected) SpColors.Background else SpColors.White,
        animationSpec = tween(160),
        label = "pillFg",
    )
    Box(
        modifier = modifier
            .height(34.dp)
            .clip(CircleShape)
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = fg,
            fontFamily = FigtreeFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 13.sp,
            maxLines = 1,
        )
    }
}

/** Animated 3-bar Spotify green equalizer indicator for the active playing row. */
@Composable
fun SpEqualizerBars(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    color: Color = SpColors.Green,
) {
    val transition = rememberInfiniteTransition(label = "spEq")
    val b1 by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(420, easing = LinearEasing), RepeatMode.Reverse),
        label = "b1",
    )
    val b2 by transition.animateFloat(
        initialValue = 0.85f,
        targetValue = 0.22f,
        animationSpec = infiniteRepeatable(tween(340, easing = LinearEasing), RepeatMode.Reverse),
        label = "b2",
    )
    val b3 by transition.animateFloat(
        initialValue = 0.40f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(500, easing = LinearEasing), RepeatMode.Reverse),
        label = "b3",
    )
    Canvas(modifier = modifier.size(14.dp)) {
        val barWidth = size.width * 0.22f
        val gap = (size.width - barWidth * 3f) / 2f
        val heights = if (isPlaying) listOf(b1, b2, b3) else listOf(0.32f, 0.55f, 0.28f)
        heights.forEachIndexed { idx, frac ->
            val h = size.height * frac
            val x = idx * (barWidth + gap)
            drawRoundRect(
                color = color,
                topLeft = Offset(x, size.height - h),
                size = Size(barWidth, h),
                cornerRadius = CornerRadius(1.5f, 1.5f),
            )
        }
    }
}

/** Flat Spotify bottom bar — 3 authentic tabs over a smooth AMOLED fade. */
@Composable
fun SpotifyBottomBar(
    currentTab: SpTab,
    onSelectTab: (SpTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    0f to SpColors.Background.copy(alpha = 0.72f),
                    0.35f to SpColors.Background.copy(alpha = 0.96f),
                    1f to SpColors.Background,
                ),
            )
            .navigationBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SpTab.entries.forEach { tab ->
                val selected = tab == currentTab
                val tint = if (selected) SpColors.White else SpColors.TextSecondary
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onSelectTab(tab) },
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = tab.label,
                        tint = tint,
                        modifier = Modifier.size(25.dp),
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = tab.label,
                        color = tint,
                        fontFamily = FigtreeFamily,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 11.sp,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * Iconic Spotify Android mini-player:
 * - Tinted rounded card (8.dp radius) floating cleanly above bottom nav
 * - 42.dp square cover, 2-line title + artist, green CheckCircle like button, white Play/Pause
 * - 2.dp crisp white progress hairline along the bottom
 * - Horizontal swipe for Previous / Next track
 */
@Composable
fun SpotifyMiniPlayer(
    playerState: PlayerState,
    liked: Boolean,
    onToggleLike: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val song = playerState.song ?: return
    val artColor = rememberSpArtworkColor(song.thumbnailUrl, fallback = Color(0xFF282828))
    val cardColor = lerp(artColor, Color(0xFF1A1A1A), 0.38f)
    var dragAccum by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(cardColor)
            .pointerInput(song.videoId) {
                detectHorizontalDragGestures(
                    onDragStart = { dragAccum = 0f },
                    onHorizontalDrag = { _, delta -> dragAccum += delta },
                    onDragEnd = {
                        when {
                            dragAccum < -110f -> onNext()
                            dragAccum > 110f -> onPrevious()
                        }
                        dragAccum = 0f
                    },
                    onDragCancel = { dragAccum = 0f },
                )
            }
            .clickable(onClick = onExpand),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .padding(start = 8.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SpCoverArt(
                    url = song.thumbnailUrl,
                    contentDescription = song.title,
                    sizePx = ROW_ART_PX,
                    cornerRadius = 4.dp,
                    modifier = Modifier.size(42.dp),
                )
                Spacer(Modifier.width(12.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = song.title,
                        color = SpColors.White,
                        fontFamily = FigtreeFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = song.artist,
                        color = SpColors.White.copy(alpha = 0.72f),
                        fontFamily = FigtreeFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = onToggleLike, modifier = Modifier.size(40.dp)) {
                    Icon(
                        imageVector = if (liked) Icons.Rounded.CheckCircle else Icons.Outlined.AddCircleOutline,
                        contentDescription = if (liked) "Remove from Liked Songs" else "Like song",
                        tint = if (liked) SpColors.Green else SpColors.White,
                        modifier = Modifier.size(23.dp),
                    )
                }
                IconButton(onClick = onTogglePlay, modifier = Modifier.size(44.dp)) {
                    if (playerState.isLoading) {
                        CircularProgressIndicator(
                            color = SpColors.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp),
                        )
                    } else {
                        Icon(
                            imageVector = if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (playerState.isPlaying) "Pause" else "Play",
                            tint = SpColors.White,
                            modifier = Modifier.size(29.dp),
                        )
                    }
                }
            }
            SpMiniProgressBar(
                position = playerState.position,
                durationMs = playerState.durationMs,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
            )
        }
    }
}

/** Isolated composable so playhead ticks only recompose this 2.dp bar. */
@Composable
private fun SpMiniProgressBar(
    position: PlaybackPosition,
    durationMs: Long,
    modifier: Modifier = Modifier,
) {
    val progress = if (durationMs > 0L) {
        (position.positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f
    Box(
        modifier = modifier
            .height(2.dp)
            .clip(CircleShape)
            .background(SpColors.White.copy(alpha = 0.28f)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(progress)
                .background(SpColors.White),
        )
    }
}

/** Standard Spotify flat track row used across Detail, Search, History, and Library. */
@Composable
fun SpotifyTrackRow(
    song: Song,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier,
    indexNumber: Int? = null,
    showArtwork: Boolean = true,
    isLiked: Boolean = false,
    isDownloaded: Boolean = false,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (indexNumber != null) {
            Box(
                modifier = Modifier.width(28.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (isCurrent) {
                    SpEqualizerBars(isPlaying = isPlaying)
                } else {
                    Text(
                        text = indexNumber.toString(),
                        color = SpColors.TextSecondary,
                        fontFamily = FigtreeFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp,
                        style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum"),
                    )
                }
            }
        }
        if (showArtwork) {
            SpCoverArt(
                url = song.thumbnailUrl,
                contentDescription = song.title,
                sizePx = ROW_ART_PX,
                cornerRadius = 4.dp,
                modifier = Modifier.size(48.dp),
            )
            Spacer(Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isCurrent && indexNumber == null) {
                    SpEqualizerBars(isPlaying = isPlaying)
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    text = song.title,
                    color = if (isCurrent) SpColors.Green else SpColors.White,
                    fontFamily = FigtreeFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isDownloaded) {
                    Icon(
                        imageVector = Icons.Rounded.DownloadDone,
                        contentDescription = "Downloaded",
                        tint = SpColors.Green,
                        modifier = Modifier
                            .size(14.dp)
                            .padding(end = 3.dp),
                    )
                }
                if (song.isExplicit == true) {
                    Box(
                        modifier = Modifier
                            .padding(end = 5.dp)
                            .size(14.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(SpColors.TextSecondary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "E",
                            color = SpColors.Background,
                            fontFamily = FigtreeFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 9.sp,
                        )
                    }
                }
                Text(
                    text = song.artist,
                    color = SpColors.TextSecondary,
                    fontFamily = FigtreeFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (isLiked) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = "Liked",
                tint = SpColors.Green,
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .size(18.dp),
            )
        }
        IconButton(onClick = onMoreClick, modifier = Modifier.size(40.dp)) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = "More options",
                tint = SpColors.TextSecondary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/** Spotify home carousel card (square, circular artist, or 16:9 video). */
@Composable
fun SpotifyShelfCard(
    item: ShelfItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isArtist: Boolean = false,
    isVideo: Boolean = item.isVideo,
) {
    val width = if (isVideo) 210.dp else 150.dp
    Column(
        modifier = modifier
            .width(width)
            .clickable(onClick = onClick),
        horizontalAlignment = if (isArtist) Alignment.CenterHorizontally else Alignment.Start,
    ) {
        if (isVideo) {
            SpCoverArt(
                url = item.thumbnailUrl,
                contentDescription = item.title,
                sizePx = CARD_ART_PX,
                cornerRadius = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f),
            )
        } else {
            SpCoverArt(
                url = item.thumbnailUrl,
                contentDescription = item.title,
                sizePx = CARD_ART_PX,
                cornerRadius = 4.dp,
                circular = isArtist,
                modifier = Modifier.size(if (isArtist) 144.dp else 150.dp),
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = item.title,
            color = SpColors.White,
            fontFamily = FigtreeFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.5.sp,
            maxLines = if (item.subtitle.isBlank()) 2 else 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (item.subtitle.isNotBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = item.subtitle,
                color = SpColors.TextSecondary,
                fontFamily = FigtreeFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Authentic Spotify left slide-in profile/account drawer. */
@Composable
fun SpotifyAccountDrawer(
    account: Account?,
    signedIn: Boolean,
    spotifyConnected: Boolean,
    channels: List<AccountChannel>,
    selectedChannelKey: String?,
    googleAccounts: List<GoogleAccountSession>,
    activeAccountId: String?,
    onClose: () -> Unit,
    onSignInYouTube: () -> Unit,
    onSelectChannel: (AccountChannel) -> Unit,
    onSwitchGoogleAccount: (String) -> Unit,
    onSignOutYouTube: () -> Unit,
    onConnectSpotify: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .widthIn(min = 290.dp, max = 330.dp)
            .background(Color(0xFF1F1F1F))
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState()),
    ) {
        // Profile Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SpProfileAvatar(account = account, onClick = {}, size = 48.dp)
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = account?.name ?: "Spotify Listener",
                    color = SpColors.White,
                    fontFamily = FigtreeFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = when {
                        signedIn && !account?.email.isNullOrBlank() -> account!!.email
                        signedIn -> "YouTube Music connected"
                        else -> "Sign in to sync library & likes"
                    },
                    color = SpColors.TextSecondary,
                    fontFamily = FigtreeFamily,
                    fontSize = 12.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = SpColors.TextSecondary)
            }
        }
        HorizontalDivider(color = Color(0xFF333333))
        Spacer(Modifier.height(8.dp))

        // YouTube Music Account Section
        if (!signedIn) {
            SpDrawerRow(
                icon = Icons.Rounded.AccountCircle,
                title = "Sign in to YouTube Music",
                subtitle = "Sync likes, playlists & recommendations",
                iconTint = SpColors.Green,
                onClick = { onClose(); onSignInYouTube() },
            )
        } else {
            Text(
                text = "YOUTUBE MUSIC",
                color = SpColors.TextTertiary,
                fontFamily = FigtreeFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
            )
            if (channels.size > 1) {
                channels.forEach { channel ->
                    val isCurrent = channel.key == selectedChannelKey || (selectedChannelKey == null && channel.activeOnWeb)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectChannel(channel); onClose() }
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SpCoverArt(
                            url = channel.thumbnailUrl,
                            contentDescription = channel.name,
                            circular = true,
                            sizePx = 120,
                            modifier = Modifier.size(30.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(channel.name, color = SpColors.White, fontFamily = FigtreeFamily, fontWeight = FontWeight.Medium, fontSize = 14.sp, maxLines = 1)
                            if (channel.subtitle.isNotBlank()) {
                                Text(channel.subtitle, color = SpColors.TextSecondary, fontFamily = FigtreeFamily, fontSize = 11.5.sp, maxLines = 1)
                            }
                        }
                        if (isCurrent) {
                            Icon(Icons.Rounded.Check, contentDescription = "Active", tint = SpColors.Green, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
            if (googleAccounts.size > 1) {
                googleAccounts.filter { it.accountId != activeAccountId }.forEach { other ->
                    SpDrawerRow(
                        icon = Icons.Rounded.SwapHoriz,
                        title = "Switch to ${other.name.ifBlank { other.email.ifBlank { "Account" } }}",
                        onClick = { onSwitchGoogleAccount(other.accountId); onClose() },
                    )
                }
            }
            SpDrawerRow(
                icon = Icons.Outlined.PersonOutline,
                title = "Add / Switch Google Account",
                onClick = { onClose(); onSignInYouTube() },
            )
        }

        // Spotify Sync Row
        SpDrawerRow(
            icon = Icons.Rounded.AutoAwesome,
            title = if (spotifyConnected) "Spotify Account Connected" else "Connect Spotify Account",
            subtitle = if (spotifyConnected) "Sync playlists & Liked Songs active" else "Import & browse your Spotify playlists",
            iconTint = if (spotifyConnected) SpColors.Green else SpColors.White,
            onClick = { onClose(); onConnectSpotify() },
        )

        Spacer(Modifier.height(6.dp))
        HorizontalDivider(color = Color(0xFF333333))
        Spacer(Modifier.height(6.dp))

        SpDrawerRow(icon = Icons.Outlined.History, title = "Recents", onClick = { onClose(); onOpenHistory() })
        SpDrawerRow(icon = Icons.Outlined.DownloadForOffline, title = "Downloads", onClick = { onClose(); onOpenDownloads() })
        SpDrawerRow(icon = Icons.Outlined.Equalizer, title = "Equalizer", onClick = { onClose(); onOpenEqualizer() })
        SpDrawerRow(icon = Icons.Outlined.Settings, title = "Settings and privacy", onClick = { onClose(); onOpenSettings() })

        if (signedIn) {
            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = Color(0xFF333333))
            Spacer(Modifier.height(6.dp))
            SpDrawerRow(
                icon = Icons.Rounded.Logout,
                title = "Log out of YouTube Music",
                iconTint = SpColors.TextSecondary,
                onClick = { onClose(); onSignOutYouTube() },
            )
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun SpDrawerRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    iconTint: Color = SpColors.White,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(23.dp))
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = SpColors.White,
                fontFamily = FigtreeFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 15.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    color = SpColors.TextSecondary,
                    fontFamily = FigtreeFamily,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = SpColors.TextTertiary, modifier = Modifier.size(18.dp))
    }
}

/** Spotify song overflow bottom sheet. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpotifySongMenuSheet(
    song: Song,
    isLiked: Boolean,
    isDownloaded: Boolean,
    canRemoveFromPlaylist: Boolean,
    onDismiss: () -> Unit,
    onToggleLike: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onStartRadio: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onToggleDownload: () -> Unit,
    onGoToArtist: () -> Unit,
    onGoToAlbum: (() -> Unit)?,
    onRemoveFromPlaylist: (() -> Unit)?,
    onShare: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SpColors.Sheet,
        contentColor = SpColors.White,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .size(width = 36.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(SpColors.TextTertiary),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 16.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SpCoverArt(
                    url = song.thumbnailUrl,
                    contentDescription = song.title,
                    cornerRadius = 4.dp,
                    modifier = Modifier.size(50.dp),
                )
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(song.title, color = SpColors.White, fontFamily = FigtreeFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(song.artist, color = SpColors.TextSecondary, fontFamily = FigtreeFamily, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            HorizontalDivider(color = Color(0xFF333333))
            Spacer(Modifier.height(4.dp))

            SpSheetAction(
                icon = if (isLiked) Icons.Rounded.CheckCircle else Icons.Outlined.AddCircleOutline,
                label = if (isLiked) "Liked — remove from Liked Songs" else "Add to Liked Songs",
                tint = if (isLiked) SpColors.Green else SpColors.White,
                onClick = { onToggleLike(); onDismiss() },
            )
            SpSheetAction(Icons.Rounded.PlaylistAdd, "Add to playlist", onClick = { onDismiss(); onAddToPlaylist() })
            SpSheetAction(Icons.Rounded.Radio, "Go to song radio", onClick = { onStartRadio(); onDismiss() })
            SpSheetAction(Icons.Rounded.PlaylistPlay, "Play next", onClick = { onPlayNext(); onDismiss() })
            SpSheetAction(Icons.Rounded.QueueMusic, "Add to queue", onClick = { onAddToQueue(); onDismiss() })
            SpSheetAction(
                icon = if (isDownloaded) Icons.Rounded.DownloadDone else Icons.Rounded.DownloadForOffline,
                label = if (isDownloaded) "Remove download" else "Download offline",
                tint = if (isDownloaded) SpColors.Green else SpColors.White,
                onClick = { onToggleDownload(); onDismiss() },
            )
            if (song.artistId != null || song.artists.any { it.browseId != null }) {
                SpSheetAction(Icons.Rounded.Person, "View artist", onClick = { onDismiss(); onGoToArtist() })
            }
            if (onGoToAlbum != null && !song.albumId.isNullOrBlank()) {
                SpSheetAction(Icons.Rounded.Album, "View album", onClick = { onDismiss(); onGoToAlbum() })
            }
            if (canRemoveFromPlaylist && onRemoveFromPlaylist != null) {
                SpSheetAction(Icons.Rounded.DeleteOutline, "Remove from this playlist", tint = SpColors.Danger, onClick = { onRemoveFromPlaylist(); onDismiss() })
            }
            SpSheetAction(Icons.Rounded.Share, "Share", onClick = { onShare(); onDismiss() })
        }
    }
}

@Composable
private fun SpSheetAction(
    icon: ImageVector,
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
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(23.dp))
        Spacer(Modifier.width(18.dp))
        Text(
            text = label,
            color = SpColors.White,
            fontFamily = FigtreeFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 15.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Spotify playlist picker sheet (YouTube Music playlists + offline playlists). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpotifyPlaylistPickerSheet(
    ytPlaylists: List<UserPlaylist>,
    offlinePlaylists: List<OfflinePlaylist>,
    signedIn: Boolean,
    onDismiss: () -> Unit,
    onCreateNew: () -> Unit,
    onPickYtPlaylist: (UserPlaylist) -> Unit,
    onPickOfflinePlaylist: (OfflinePlaylist) -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = SpColors.Sheet,
        contentColor = SpColors.White,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 20.dp),
        ) {
            Text(
                text = "Add to playlist",
                color = SpColors.White,
                fontFamily = FigtreeFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Button(
                    onClick = { onDismiss(); onCreateNew() },
                    colors = ButtonDefaults.buttonColors(containerColor = SpColors.Green, contentColor = SpColors.Background),
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 28.dp, vertical = 12.dp),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("New playlist", fontFamily = FigtreeFamily, fontWeight = FontWeight.Bold)
                }
            }
            LazyColumn(modifier = Modifier.height(340.dp)) {
                if (signedIn && ytPlaylists.isNotEmpty()) {
                    item {
                        Text(
                            "YouTube Music",
                            color = SpColors.TextTertiary,
                            fontFamily = FigtreeFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                        )
                    }
                    items(ytPlaylists, key = { it.playlistId }) { pl ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onPickYtPlaylist(pl); onDismiss() }
                                .padding(horizontal = 20.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SpCoverArt(pl.thumbnailUrl, pl.title, cornerRadius = 4.dp, modifier = Modifier.size(48.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pl.title, color = SpColors.White, fontFamily = FigtreeFamily, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(pl.subtitle, color = SpColors.TextSecondary, fontFamily = FigtreeFamily, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
                val deviceLists = offlinePlaylists.filterNot { it.isLiked }
                if (deviceLists.isNotEmpty()) {
                    item {
                        Text(
                            "On this device",
                            color = SpColors.TextTertiary,
                            fontFamily = FigtreeFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                        )
                    }
                    items(deviceLists, key = { "off_${it.id}" }) { pl ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onPickOfflinePlaylist(pl); onDismiss() }
                                .padding(horizontal = 20.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SpCoverArt(pl.songs.firstOrNull()?.thumbnailUrl, pl.title, cornerRadius = 4.dp, modifier = Modifier.size(48.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pl.title, color = SpColors.White, fontFamily = FigtreeFamily, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, maxLines = 1)
                                Text("${pl.songs.size} songs", color = SpColors.TextSecondary, fontFamily = FigtreeFamily, fontSize = 12.5.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Spotify-styled Create Playlist dialog. */
@Composable
fun SpotifyCreatePlaylistDialog(
    signedIn: Boolean,
    onDismiss: () -> Unit,
    onCreate: (title: String, privacy: PlaylistPrivacy, syncToYouTube: Boolean) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var privacy by remember { mutableStateOf(PlaylistPrivacy.PRIVATE) }
    var syncYt by remember(signedIn) { mutableStateOf(signedIn) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SpColors.Card,
        titleContentColor = SpColors.White,
        title = {
            Text(
                text = "Give your playlist a name",
                fontFamily = FigtreeFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp,
            )
        },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    placeholder = { Text("My playlist", color = SpColors.TextTertiary) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SpColors.Green,
                        unfocusedBorderColor = SpColors.TextTertiary,
                        focusedTextColor = SpColors.White,
                        unfocusedTextColor = SpColors.White,
                        cursorColor = SpColors.Green,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (signedIn) {
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SpFilterPill("YouTube", syncYt, { syncYt = true })
                        SpFilterPill("Device only", !syncYt, { syncYt = false })
                    }
                    if (syncYt) {
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            PlaylistPrivacy.entries.forEach { p ->
                                SpFilterPill(p.label, privacy == p, { privacy = p })
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isNotEmpty()) {
                        onCreate(trimmed, privacy, syncYt && signedIn)
                        onDismiss()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = SpColors.Green, contentColor = SpColors.Background),
                shape = CircleShape,
            ) {
                Text("Create", fontFamily = FigtreeFamily, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = SpColors.TextSecondary, fontFamily = FigtreeFamily)
            }
        },
    )
}

/** Spotify Queue Bottom Sheet. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpotifyQueueSheet(
    playerState: PlayerState,
    shuffleEnabled: Boolean,
    autoplayEnabled: Boolean,
    onDismiss: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleAutoplay: () -> Unit,
    onJumpTo: (Int) -> Unit,
    onRemove: (Int, Song) -> Unit,
    onClearUserQueue: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = SpColors.Surface,
        contentColor = SpColors.White,
    ) {
        val current = playerState.song
        val upcoming = remember(playerState.queue, playerState.queueIndex) {
            if (playerState.queueIndex + 1 < playerState.queue.size) {
                playerState.queue.drop(playerState.queueIndex + 1).mapIndexed { offset, song ->
                    (playerState.queueIndex + 1 + offset) to song
                }
            } else emptyList()
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 16.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Queue", color = SpColors.White, fontFamily = FigtreeFamily, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                TextButton(onClick = onClearUserQueue) {
                    Text("Clear", color = SpColors.TextSecondary, fontFamily = FigtreeFamily, fontWeight = FontWeight.SemiBold)
                }
            }
            // Quick toggles matching Spotify queue header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SpToggleChip(
                    icon = Icons.Rounded.Shuffle,
                    label = "Shuffle",
                    active = shuffleEnabled,
                    onClick = onToggleShuffle,
                )
                val repeatIcon = if (playerState.repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat
                val repeatLabel = when (playerState.repeatMode) {
                    Player.REPEAT_MODE_ONE -> "One"
                    Player.REPEAT_MODE_ALL -> "All"
                    else -> "Repeat"
                }
                SpToggleChip(
                    icon = repeatIcon,
                    label = repeatLabel,
                    active = playerState.repeatMode != Player.REPEAT_MODE_OFF,
                    onClick = onCycleRepeat,
                )
                SpToggleChip(
                    icon = Icons.Rounded.GraphicEq,
                    label = "Autoplay",
                    active = autoplayEnabled,
                    onClick = onToggleAutoplay,
                )
            }
            if (current != null) {
                Text(
                    "Now playing",
                    color = SpColors.TextSecondary,
                    fontFamily = FigtreeFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SpCoverArt(current.thumbnailUrl, current.title, cornerRadius = 4.dp, modifier = Modifier.size(46.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(current.title, color = SpColors.Green, fontFamily = FigtreeFamily, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(current.artist, color = SpColors.TextSecondary, fontFamily = FigtreeFamily, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    SpEqualizerBars(isPlaying = playerState.isPlaying)
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "Next up",
                color = SpColors.TextSecondary,
                fontFamily = FigtreeFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
            )
            if (upcoming.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("No upcoming tracks yet", color = SpColors.TextTertiary, fontFamily = FigtreeFamily)
                }
            } else {
                LazyColumn(modifier = Modifier.height(320.dp)) {
                    itemsIndexed(upcoming, key = { _, pair -> "${pair.first}_${pair.second.queueEntryId ?: pair.second.videoId}" }) { _, (absIdx, song) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onJumpTo(absIdx) }
                                .padding(start = 20.dp, end = 6.dp, top = 7.dp, bottom = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SpCoverArt(song.thumbnailUrl, song.title, cornerRadius = 4.dp, modifier = Modifier.size(44.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(song.title, color = SpColors.White, fontFamily = FigtreeFamily, fontWeight = FontWeight.Medium, fontSize = 14.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(song.artist, color = SpColors.TextSecondary, fontFamily = FigtreeFamily, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            IconButton(onClick = { onRemove(absIdx, song) }, modifier = Modifier.size(38.dp)) {
                                Icon(Icons.Rounded.Close, contentDescription = "Remove", tint = SpColors.TextTertiary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpToggleChip(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .height(34.dp)
            .clip(CircleShape)
            .background(if (active) SpColors.Green.copy(alpha = 0.16f) else SpColors.Card)
            .border(1.dp, if (active) SpColors.Green else Color.Transparent, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = if (active) SpColors.Green else SpColors.TextSecondary, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, color = if (active) SpColors.Green else SpColors.White, fontFamily = FigtreeFamily, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
    }
}

/** Spotify-styled Sleep Timer sheet. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpotifySleepTimerSheet(
    activeMinutes: Int?,
    afterTrack: Boolean,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = SpColors.Sheet,
        contentColor = SpColors.White,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 20.dp),
        ) {
            Text(
                text = "Sleep timer",
                color = SpColors.White,
                fontFamily = FigtreeFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
            )
            SleepTimer.PRESETS.forEach { mins ->
                val selected = activeMinutes == mins && !afterTrack
                SpSheetAction(
                    icon = Icons.Outlined.Timer,
                    label = "$mins minutes",
                    tint = if (selected) SpColors.Green else SpColors.White,
                    onClick = { SleepTimer.start(mins); onDismiss() },
                )
            }
            SpSheetAction(
                icon = Icons.Rounded.MusicNote,
                label = "End of track",
                tint = if (afterTrack) SpColors.Green else SpColors.White,
                onClick = { SleepTimer.startAfterTrack(); onDismiss() },
            )
            if (activeMinutes != null || afterTrack) {
                SpSheetAction(
                    icon = Icons.Rounded.Close,
                    label = "Turn off timer",
                    tint = SpColors.Danger,
                    onClick = { SleepTimer.cancel(); onDismiss() },
                )
            }
        }
    }
}
