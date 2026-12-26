package com.ankush.spotify.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ankush.spotify.model.BrowseItem
import com.ankush.spotify.model.HomeShelf
import com.ankush.spotify.model.ShelfStyle
import com.ankush.spotify.model.Song
import com.ankush.spotify.ui.components.AppAvatar
import com.ankush.spotify.ui.components.PlayingBars
import com.ankush.spotify.ui.components.ShimmerHomeFeed
import com.ankush.spotify.ui.components.SpotifyArtwork
import com.ankush.spotify.ui.components.pressScale
import com.ankush.spotify.ui.theme.SpotifyTokens
import com.ankush.spotify.ui.theme.rememberDominantColor

private val HomeChips = listOf("All", "Punjabi", "Bollywood", "Chill", "Workout", "Global")
private val MixStripeColors = listOf(
    Color(0xFF1ED760),
    Color(0xFFE91429),
    Color(0xFFFFBC42),
    Color(0xFF509BF5),
    Color(0xFFAF2896),
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    selectedChip: String,
    shelves: List<HomeShelf>,
    history: List<Song>,
    isLoading: Boolean,
    error: String?,
    currentSong: Song?,
    isPlaying: Boolean,
    bottomPadding: Dp,
    onChipSelect: (String) -> Unit,
    onRefresh: () -> Unit,
    onAvatarClick: () -> Unit,
    onSongClick: (List<Song>, Int, String) -> Unit,
    onCollectionClick: (BrowseItem) -> Unit,
    onSongMenu: (Song) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val listState = rememberLazyListState()
    val headerScrolled by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 28 }
    }
    val headerBg by animateColorAsState(
        targetValue = if (headerScrolled) Color(0xF0000000) else Color.Transparent,
        animationSpec = tween(220),
        label = "homeHeaderBg",
    )

    val quickItems = remember(history, shelves) {
        val out = mutableListOf<Song>()
        val seen = mutableSetOf<String>()
        for (s in history + shelves.flatMap { it.songs }) {
            if (seen.add(s.id)) {
                out += s
                if (out.size >= 8) break
            }
        }
        out
    }
    val topArt = currentSong?.artworkUrl
        ?: quickItems.firstOrNull()?.artworkUrl
        ?: shelves.firstOrNull { it.songs.isNotEmpty() }?.songs?.firstOrNull()?.artworkUrl
    val rawTint = rememberDominantColor(topArt, fallback = Color(0xFF1A4D2E))
    val topTint by animateColorAsState(targetValue = rawTint, animationSpec = tween(680), label = "homeTopTint")

    Box(Modifier.fillMaxSize().background(SpotifyTokens.Bg)) {
        // Authentic Spotify dual-layer ambient color wash melting smoothly into pure AMOLED #000000
        Box(
            Modifier
                .fillMaxWidth()
                .height(360.dp)
                .background(
                    Brush.verticalGradient(
                        0f to topTint.copy(alpha = 0.78f),
                        0.34f to topTint.copy(alpha = 0.34f),
                        0.72f to topTint.copy(alpha = 0.08f),
                        1f to Color.Transparent,
                    ),
                )
                .background(
                    Brush.radialGradient(
                        colors = listOf(topTint.copy(alpha = 0.48f), Color.Transparent),
                        center = Offset(120f, 80f),
                        radius = 680f,
                    ),
                ),
        )

        PullToRefreshBox(
            isRefreshing = isLoading && shelves.isEmpty(),
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize(),
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 64.dp, bottom = bottomPadding + 24.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                item(key = "top-spacer") {
                    Spacer(Modifier.windowInsetsPadding(WindowInsets.statusBars).height(2.dp))
                }

                if (quickItems.isNotEmpty()) {
                    item(key = "quick-grid") {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = SpotifyTokens.Gutter),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            quickItems.chunked(2).forEach { pair ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    pair.forEach { song ->
                                        val isCur = currentSong?.id == song.id
                                        Row(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(56.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(
                                                    if (isCur) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.085f),
                                                )
                                                .border(
                                                    0.5.dp,
                                                    Color.White.copy(alpha = if (isCur) 0.14f else 0.055f),
                                                    RoundedCornerShape(4.dp),
                                                )
                                                .pressScale(0.95f)
                                                .combinedClickable(
                                                    onClick = {
                                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        val idx = quickItems.indexOf(song).coerceAtLeast(0)
                                                        onSongClick(quickItems, idx, "Quick Picks")
                                                    },
                                                    onLongClick = {
                                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        onSongMenu(song)
                                                    },
                                                ),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            SpotifyArtwork(song.artworkUrl, cornerRadius = 4.dp, modifier = Modifier.size(56.dp))
                                            Text(
                                                text = song.title,
                                                color = if (isCur) SpotifyTokens.Green else Color.White,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 2,
                                                lineHeight = 14.5.sp,
                                                letterSpacing = (-0.15).sp,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                                            )
                                            if (isCur && isPlaying) {
                                                PlayingBars(modifier = Modifier.padding(end = 8.dp))
                                            }
                                        }
                                    }
                                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                if (isLoading && shelves.isEmpty()) {
                    item { ShimmerHomeFeed() }
                } else if (error != null && shelves.isEmpty()) {
                    item {
                        Column(
                            Modifier.fillMaxWidth().padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(error, color = SpotifyTokens.TextSecondary, fontSize = 14.sp, textAlign = TextAlign.Center)
                            Button(
                                onClick = onRefresh,
                                colors = ButtonDefaults.buttonColors(containerColor = SpotifyTokens.Green, contentColor = Color.Black),
                                shape = SpotifyTokens.PillShape,
                            ) { Text("Retry", fontWeight = FontWeight.Bold) }
                        }
                    }
                }

                items(shelves, key = { it.title }) { shelf ->
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = shelf.title,
                            color = Color.White,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.5).sp,
                            modifier = Modifier.padding(horizontal = SpotifyTokens.Gutter),
                        )
                        when (shelf.style) {
                            ShelfStyle.ARTISTS -> LazyRow(
                                contentPadding = PaddingValues(horizontal = SpotifyTokens.Gutter),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                items(shelf.collections, key = { "${shelf.title}_${it.id}" }) { artist ->
                                    Column(
                                        modifier = Modifier
                                            .width(138.dp)
                                            .pressScale(0.95f)
                                            .clickable {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onCollectionClick(artist)
                                            },
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        SpotifyArtwork(
                                            url = artist.artworkUrl,
                                            cornerRadius = 999.dp,
                                            modifier = Modifier
                                                .size(138.dp)
                                                .border(0.6.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(999.dp)),
                                        )
                                        Spacer(Modifier.height(9.dp))
                                        Text(
                                            text = artist.title,
                                            color = Color.White,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center,
                                        )
                                    }
                                }
                            }
                            ShelfStyle.COLLECTIONS -> LazyRow(
                                contentPadding = PaddingValues(horizontal = SpotifyTokens.Gutter),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                items(shelf.collections.size, key = { "${shelf.title}_${shelf.collections[it].id}_$it" }) { idx ->
                                    val col = shelf.collections[idx]
                                    val stripe = MixStripeColors[idx % MixStripeColors.size]
                                    Column(
                                        modifier = Modifier
                                            .width(154.dp)
                                            .pressScale(0.95f)
                                            .clickable {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onCollectionClick(col)
                                            },
                                    ) {
                                        Box(Modifier.size(154.dp).clip(RoundedCornerShape(4.dp))) {
                                            SpotifyArtwork(col.artworkUrl, cornerRadius = 4.dp, modifier = Modifier.fillMaxSize())
                                            Box(
                                                Modifier
                                                    .fillMaxSize()
                                                    .background(
                                                        Brush.verticalGradient(
                                                            0.55f to Color.Transparent,
                                                            1f to Color.Black.copy(alpha = 0.55f),
                                                        ),
                                                    ),
                                            )
                                            Box(
                                                Modifier
                                                    .align(Alignment.BottomCenter)
                                                    .fillMaxWidth()
                                                    .height(4.dp)
                                                    .background(stripe),
                                            )
                                            Box(
                                                Modifier
                                                    .align(Alignment.TopStart)
                                                    .padding(8.dp)
                                                    .size(7.dp)
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .background(stripe),
                                            )
                                        }
                                        Spacer(Modifier.height(8.dp))
                                        Text(col.title, color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(col.subtitle, color = SpotifyTokens.TextSecondary, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 15.sp)
                                    }
                                }
                            }
                            ShelfStyle.SONGS -> LazyRow(
                                contentPadding = PaddingValues(horizontal = SpotifyTokens.Gutter),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                items(shelf.songs, key = { "${shelf.title}_${it.id}" }) { song ->
                                    val isCur = currentSong?.id == song.id
                                    Column(
                                        modifier = Modifier
                                            .width(152.dp)
                                            .pressScale(0.95f)
                                            .combinedClickable(
                                                onClick = {
                                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    val idx = shelf.songs.indexOf(song).coerceAtLeast(0)
                                                    onSongClick(shelf.songs, idx, shelf.title)
                                                },
                                                onLongClick = {
                                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    onSongMenu(song)
                                                },
                                            ),
                                    ) {
                                        Box(Modifier.size(152.dp)) {
                                            SpotifyArtwork(
                                                url = song.artworkUrl,
                                                cornerRadius = 4.dp,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                            if (isCur && isPlaying) {
                                                Box(
                                                    Modifier
                                                        .align(Alignment.BottomEnd)
                                                        .padding(7.dp)
                                                        .clip(RoundedCornerShape(999.dp))
                                                        .background(Color.Black.copy(alpha = 0.72f))
                                                        .padding(horizontal = 7.dp, vertical = 4.dp),
                                                ) {
                                                    PlayingBars()
                                                }
                                            }
                                        }
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            text = song.title,
                                            color = if (isCur) SpotifyTokens.Green else Color.White,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = song.artist,
                                            color = SpotifyTokens.TextSecondary,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Sticky Spotify Home header ([Avatar] + translucent filter chips)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(headerBg)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Spacer(Modifier.width(SpotifyTokens.Gutter))
            AppAvatar(size = 33.dp, onClick = onAvatarClick)
            Spacer(Modifier.width(10.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(end = SpotifyTokens.Gutter),
            ) {
                items(HomeChips) { chip ->
                    val selected = chip == selectedChip
                    val chipBg by animateColorAsState(
                        if (selected) SpotifyTokens.Green else Color(0xCC2A2A2A),
                        tween(180),
                        label = "chipBg",
                    )
                    val chipFg by animateColorAsState(
                        if (selected) Color.Black else Color.White,
                        tween(180),
                        label = "chipFg",
                    )
                    Box(
                        modifier = Modifier
                            .clip(SpotifyTokens.PillShape)
                            .background(chipBg)
                            .border(
                                0.5.dp,
                                if (selected) Color.Transparent else Color.White.copy(alpha = 0.08f),
                                SpotifyTokens.PillShape,
                            )
                            .pressScale(0.93f)
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onChipSelect(chip)
                            }
                            .padding(horizontal = 15.dp, vertical = 7.5.dp),
                    ) {
                        Text(
                            text = chip,
                            color = chipFg,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}
