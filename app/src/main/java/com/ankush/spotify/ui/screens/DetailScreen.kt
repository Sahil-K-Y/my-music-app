package com.ankush.spotify.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DownloadForOffline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ankush.spotify.model.DetailTarget
import com.ankush.spotify.model.DownloadState
import com.ankush.spotify.model.Song
import com.ankush.spotify.ui.components.AppAvatar
import com.ankush.spotify.ui.components.ShimmerSongRows
import com.ankush.spotify.ui.components.SongListRow
import com.ankush.spotify.ui.components.SpotifyArtwork
import com.ankush.spotify.ui.components.pressScale
import com.ankush.spotify.ui.theme.SpotifyTokens
import com.ankush.spotify.ui.theme.rememberDominantColor

@Composable
fun DetailScreen(
    target: DetailTarget,
    songs: List<Song>,
    isLoading: Boolean,
    isSaved: Boolean,
    currentSong: Song?,
    isPlaying: Boolean,
    downloadedIds: Set<String>,
    activeDownloads: Map<String, DownloadState>,
    bottomPadding: Dp,
    onBack: () -> Unit,
    onPlayAll: (List<Song>, Int, String) -> Unit,
    onSongMenu: (Song) -> Unit,
    onToggleSave: (() -> Unit)?,
    onDownloadAll: (() -> Unit)?,
    onDeletePlaylist: (() -> Unit)?,
    onScanLocal: (() -> Unit)?,
) {
    val haptics = LocalHapticFeedback.current
    val listState = rememberLazyListState()
    val collapse by remember {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) 1f
            else (listState.firstVisibleItemScrollOffset / 520f).coerceIn(0f, 1f)
        }
    }

    val title = when (target) {
        DetailTarget.LikedSongs -> "Liked Songs"
        DetailTarget.Downloads -> "Downloads"
        DetailTarget.LocalFiles -> "Local Files"
        DetailTarget.History -> "Recently Played"
        is DetailTarget.UserPlaylist -> target.name
        is DetailTarget.RemoteCollection -> target.item.title
    }
    val coverUrl = when (target) {
        is DetailTarget.RemoteCollection -> target.item.artworkUrl
        else -> songs.firstOrNull { !it.artworkUrl.isNullOrBlank() }?.artworkUrl
    }
    val rawTint = rememberDominantColor(
        coverUrl,
        fallback = when (target) {
            DetailTarget.LikedSongs -> Color(0xFF450AF5)
            DetailTarget.Downloads -> Color(0xFF045143)
            DetailTarget.LocalFiles -> Color(0xFF943615)
            else -> Color(0xFF2E3757)
        },
    )
    val headerTint by animateColorAsState(rawTint, tween(500), label = "detailTint")
    val topBarAlpha = ((collapse - 0.42f) / 0.42f).coerceIn(0f, 1f)

    Box(Modifier.fillMaxSize().background(SpotifyTokens.Bg)) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = bottomPadding + 28.dp),
        ) {
            item(key = "detail-header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                0f to headerTint.copy(alpha = 0.94f),
                                0.56f to headerTint.copy(alpha = 0.40f),
                                0.88f to Color(0xFF080808),
                                1f to SpotifyTokens.Bg,
                            ),
                        )
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(top = 56.dp, bottom = 12.dp),
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                val s = 1f - collapse * 0.36f
                                scaleX = s
                                scaleY = s
                                translationY = collapse * 48f
                                alpha = (1f - collapse * 1.1f).coerceIn(0f, 1f)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        val mod = Modifier.size(214.dp).shadow(20.dp, RoundedCornerShape(6.dp))
                        when (target) {
                            DetailTarget.LikedSongs -> Box(
                                mod.clip(RoundedCornerShape(6.dp)).background(SpotifyTokens.LikedGradient),
                                contentAlignment = Alignment.Center,
                            ) { Icon(Icons.Rounded.Favorite, null, tint = Color.White, modifier = Modifier.size(72.dp)) }
                            DetailTarget.Downloads -> Box(
                                mod.clip(RoundedCornerShape(6.dp)).background(SpotifyTokens.DownloadsGradient),
                                contentAlignment = Alignment.Center,
                            ) { Icon(Icons.Rounded.DownloadDone, null, tint = Color.White, modifier = Modifier.size(72.dp)) }
                            DetailTarget.LocalFiles -> Box(
                                mod.clip(RoundedCornerShape(6.dp)).background(SpotifyTokens.LocalGradient),
                                contentAlignment = Alignment.Center,
                            ) { Icon(Icons.Rounded.Folder, null, tint = Color.White, modifier = Modifier.size(72.dp)) }
                            DetailTarget.History -> Box(
                                mod.clip(RoundedCornerShape(6.dp)).background(SpotifyTokens.HistoryGradient),
                                contentAlignment = Alignment.Center,
                            ) { Icon(Icons.Rounded.History, null, tint = Color.White, modifier = Modifier.size(72.dp)) }
                            else -> SpotifyArtwork(coverUrl, cornerRadius = 6.dp, modifier = mod)
                        }
                    }
                    Spacer(Modifier.height(22.dp))
                    Column(Modifier.padding(horizontal = SpotifyTokens.Gutter)) {
                        Text(
                            title,
                            color = Color.White,
                            fontSize = 25.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.6).sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AppAvatar(size = 22.dp, onClick = {})
                            Spacer(Modifier.width(8.dp))
                            Text("Spotify • ${songs.size} songs", color = SpotifyTokens.TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            if (onToggleSave != null) {
                                IconButton(
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onToggleSave()
                                    },
                                    modifier = Modifier.pressScale(0.9f),
                                ) {
                                    Icon(
                                        if (isSaved) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                                        "Save",
                                        tint = if (isSaved) SpotifyTokens.Green else Color.White,
                                    )
                                }
                            }
                            if (onDownloadAll != null && songs.any { !it.isLocal }) {
                                IconButton(
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onDownloadAll()
                                    },
                                    modifier = Modifier.pressScale(0.9f),
                                ) {
                                    Icon(Icons.Outlined.DownloadForOffline, "Download all", tint = Color.White)
                                }
                            }
                            if (onScanLocal != null) {
                                Text(
                                    "Rescan",
                                    color = SpotifyTokens.Green,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .clip(SpotifyTokens.PillShape)
                                        .clickable(onClick = onScanLocal)
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                )
                            }
                            Spacer(Modifier.weight(1f))
                            IconButton(
                                onClick = {
                                    if (songs.isNotEmpty()) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onPlayAll(songs.shuffled(), 0, title)
                                    }
                                },
                                modifier = Modifier.pressScale(0.9f),
                            ) {
                                Icon(Icons.Rounded.Shuffle, "Shuffle", tint = SpotifyTokens.TextSecondary, modifier = Modifier.size(25.dp))
                            }
                            Spacer(Modifier.width(6.dp))
                            Box(
                                Modifier
                                    .size(54.dp)
                                    .shadow(12.dp, CircleShape)
                                    .clip(CircleShape)
                                    .background(SpotifyTokens.Green)
                                    .pressScale(0.90f)
                                    .clickable {
                                        if (songs.isNotEmpty()) {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onPlayAll(songs, 0, title)
                                        }
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.PlayArrow, "Play", tint = Color.Black, modifier = Modifier.size(34.dp))
                            }
                        }
                    }
                }
            }

            if (isLoading) {
                item { ShimmerSongRows(8) }
            } else if (songs.isEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        Text(
                            when (target) {
                                DetailTarget.LocalFiles -> "No local songs found. Grant audio permission and tap Rescan."
                                DetailTarget.Downloads -> "No offline downloads yet. Tap ⋮ on any song → Download offline."
                                DetailTarget.LikedSongs -> "Tap + on any song to save it here."
                                else -> "No songs yet."
                            },
                            color = SpotifyTokens.TextSecondary,
                            fontSize = 14.sp,
                        )
                    }
                }
            } else {
                itemsIndexed(songs, key = { idx, s -> "${s.id}_$idx" }) { idx, song ->
                    SongListRow(
                        song = song,
                        isCurrent = currentSong?.id == song.id,
                        isPlaying = isPlaying,
                        isDownloaded = song.id in downloadedIds,
                        downloadState = activeDownloads[song.id],
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onPlayAll(songs, idx, title)
                        },
                        onMenuClick = { onSongMenu(song) },
                    )
                }
            }
        }

        // Sticky collapsing Spotify top bar fading into tinted AMOLED surface
        Row(
            Modifier
                .fillMaxWidth()
                .background(
                    Color(
                        red = headerTint.red * 0.58f,
                        green = headerTint.green * 0.58f,
                        blue = headerTint.blue * 0.58f,
                        alpha = topBarAlpha * 0.96f,
                    ),
                )
                .windowInsetsPadding(WindowInsets.statusBars)
                .height(56.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack, modifier = Modifier.pressScale(0.9f)) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = Color.White)
            }
            Text(
                title,
                color = Color.White.copy(alpha = topBarAlpha),
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(horizontal = 6.dp),
            )
            if (onDeletePlaylist != null) {
                IconButton(onClick = onDeletePlaylist) {
                    Icon(Icons.Outlined.DeleteOutline, "Delete playlist", tint = Color.White)
                }
            }
        }
    }
}
