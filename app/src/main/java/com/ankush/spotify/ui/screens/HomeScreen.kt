package com.ankush.spotify.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ankush.spotify.model.HomeShelf
import com.ankush.spotify.model.Song
import com.ankush.spotify.ui.components.AppAvatar
import com.ankush.spotify.ui.components.PlayingBars
import com.ankush.spotify.ui.components.SpotifyArtwork
import com.ankush.spotify.ui.theme.SpotifyTokens
import com.ankush.spotify.ui.theme.rememberDominantColor

private val HomeChips = listOf("All", "Punjabi", "Bollywood", "Chill", "Workout", "Global")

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
    bottomPadding: androidx.compose.ui.unit.Dp,
    onChipSelect: (String) -> Unit,
    onRefresh: () -> Unit,
    onAvatarClick: () -> Unit,
    onSongClick: (List<Song>, Int, String) -> Unit,
    onSongMenu: (Song) -> Unit,
) {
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
    val topArt = quickItems.firstOrNull()?.artworkUrl ?: shelves.firstOrNull()?.songs?.firstOrNull()?.artworkUrl
    val topTint = rememberDominantColor(topArt, fallback = Color(0xFF1F3B2B))

    Box(Modifier.fillMaxSize().background(SpotifyTokens.Bg)) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(260.dp)
                .background(
                    Brush.verticalGradient(
                        0f to topTint.copy(alpha = 0.58f),
                        0.45f to topTint.copy(alpha = 0.16f),
                        1f to Color.Transparent,
                    ),
                ),
        )

        PullToRefreshBox(
            isRefreshing = isLoading && shelves.isNotEmpty(),
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize(),
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = bottomPadding + 20.dp),
                verticalArrangement = Arrangement.spacedBy(22.dp),
            ) {
                item(key = "header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .padding(top = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Spacer(Modifier.width(SpotifyTokens.Gutter))
                        AppAvatar(size = 32.dp, onClick = onAvatarClick)
                        Spacer(Modifier.width(10.dp))
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(end = SpotifyTokens.Gutter),
                        ) {
                            items(HomeChips) { chip ->
                                val selected = chip == selectedChip
                                Box(
                                    modifier = Modifier
                                        .clip(SpotifyTokens.PillShape)
                                        .background(if (selected) SpotifyTokens.Green else SpotifyTokens.Card)
                                        .clickable { onChipSelect(chip) }
                                        .padding(horizontal = 14.dp, vertical = 7.dp),
                                ) {
                                    Text(
                                        text = chip,
                                        color = if (selected) Color.Black else Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.W600,
                                    )
                                }
                            }
                        }
                    }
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
                                                .clip(SpotifyTokens.CardShape)
                                                .background(SpotifyTokens.Card.copy(alpha = 0.88f))
                                                .combinedClickable(
                                                    onClick = {
                                                        val idx = quickItems.indexOf(song).coerceAtLeast(0)
                                                        onSongClick(quickItems, idx, "Quick Picks")
                                                    },
                                                    onLongClick = { onSongMenu(song) },
                                                ),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            SpotifyArtwork(song.artworkUrl, cornerRadius = 4.dp, modifier = Modifier.size(56.dp))
                                            Text(
                                                text = song.title,
                                                color = if (isCur) SpotifyTokens.Green else Color.White,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.W700,
                                                maxLines = 2,
                                                lineHeight = 15.sp,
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
                    item {
                        Box(Modifier.fillMaxWidth().height(260.dp), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                CircularProgressIndicator(color = SpotifyTokens.Green)
                                Text("Loading live music from YouTube Music…", color = SpotifyTokens.TextSecondary, fontSize = 13.sp)
                            }
                        }
                    }
                } else if (error != null && shelves.isEmpty()) {
                    item {
                        Column(
                            Modifier.fillMaxWidth().padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(error, color = SpotifyTokens.TextSecondary, fontSize = 14.sp)
                            Button(
                                onClick = onRefresh,
                                colors = ButtonDefaults.buttonColors(containerColor = SpotifyTokens.Green, contentColor = Color.Black),
                                shape = SpotifyTokens.PillShape,
                            ) { Text("Retry", fontWeight = FontWeight.W700) }
                        }
                    }
                }

                items(shelves, key = { it.title }) { shelf ->
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = shelf.title,
                            color = Color.White,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.W700,
                            letterSpacing = (-0.3).sp,
                            modifier = Modifier.padding(horizontal = SpotifyTokens.Gutter),
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = SpotifyTokens.Gutter),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(shelf.songs, key = { "${shelf.title}_${it.id}" }) { song ->
                                val isCur = currentSong?.id == song.id
                                Column(
                                    modifier = Modifier
                                        .width(150.dp)
                                        .combinedClickable(
                                            onClick = {
                                                val idx = shelf.songs.indexOf(song).coerceAtLeast(0)
                                                onSongClick(shelf.songs, idx, shelf.title)
                                            },
                                            onLongClick = { onSongMenu(song) },
                                        ),
                                ) {
                                    SpotifyArtwork(
                                        url = song.artworkUrl,
                                        cornerRadius = 6.dp,
                                        modifier = Modifier.size(150.dp),
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = song.title,
                                        color = if (isCur) SpotifyTokens.Green else Color.White,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.W600,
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
}
