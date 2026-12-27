package com.ankush.spotify.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ankush.spotify.core.model.BrowseCard
import com.ankush.spotify.core.model.ItemKind
import com.ankush.spotify.core.model.Track
import com.ankush.spotify.core.ytmusic.YtSessionSnapshot
import com.ankush.spotify.ui.HomeUiState
import com.ankush.spotify.ui.components.ArtworkImage
import com.ankush.spotify.ui.components.rememberArtworkAccent
import com.ankush.spotify.ui.theme.SpColors

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    state: HomeUiState,
    ytState: YtSessionSnapshot,
    currentTrackId: String?,
    onSelectChip: (String?) -> Unit,
    onRefresh: () -> Unit,
    onOpenCard: (BrowseCard) -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onOpenSettings: () -> Unit,
    onTrackMore: (Track) -> Unit,
    bottomPadding: androidx.compose.ui.unit.Dp,
) {
    val glowColor = rememberArtworkAccent(
        state.quickPicks.firstOrNull { !it.artworkUrl.isNullOrBlank() }?.artworkUrl,
        Color(0xFF1DB954).copy(alpha = 0.55f),
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SpColors.Black),
    ) {
        // Dual-layer subtle Spotify ambient glow behind the quick-pick grid.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            glowColor.copy(alpha = 0.42f),
                            glowColor.copy(alpha = 0.14f),
                            Color.Transparent,
                        ),
                    ),
                ),
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = bottomPadding + 24.dp),
        ) {
            stickyHeader {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xD9000000))
                        .statusBarsPadding()
                        .padding(top = 8.dp, bottom = 10.dp),
                ) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        item {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(if (ytState.isSignedIn) SpColors.Green else SpColors.CardActive)
                                    .clickable(onClick = onOpenSettings),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (!ytState.avatarUrl.isNullOrBlank()) {
                                    ArtworkImage(ytState.avatarUrl, Modifier.size(34.dp), isCircle = true)
                                } else {
                                    Icon(
                                        Icons.Rounded.Person,
                                        contentDescription = "Account",
                                        tint = if (ytState.isSignedIn) Color.Black else SpColors.White,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                        item {
                            FilterPill(
                                label = "All",
                                selected = state.selectedChip == null,
                                onClick = { onSelectChip(null) },
                            )
                        }
                        items(state.chips.take(6)) { chip ->
                            FilterPill(
                                label = chip.title,
                                selected = state.selectedChip == chip.params,
                                onClick = { onSelectChip(chip.params) },
                            )
                        }
                        item {
                            IconButton(onClick = onRefresh, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Rounded.Refresh, "Refresh", tint = SpColors.TextSecondary, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }

            if (state.loading) {
                item {
                    Box(Modifier.fillMaxWidth().padding(vertical = 120.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = SpColors.Green)
                    }
                }
            } else if (state.error != null && state.shelves.isEmpty()) {
                item {
                    Column(
                        Modifier.fillMaxWidth().padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text("Couldn't reach YouTube Music", style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(6.dp))
                        Text(state.error, style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = onRefresh,
                            colors = ButtonDefaults.buttonColors(containerColor = SpColors.White, contentColor = Color.Black),
                            shape = RoundedCornerShape(50),
                        ) {
                            Text("Retry", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                // Classic Spotify 2x4 frosted quick-pick grid.
                if (state.quickPicks.isNotEmpty()) {
                    item {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            state.quickPicks.chunked(2).forEach { pair ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    pair.forEach { card ->
                                        QuickPickTile(
                                            card = card,
                                            modifier = Modifier.weight(1f),
                                            onClick = {
                                                if (card.kind == ItemKind.SONG) {
                                                    val t = Track(card.id, card.title, card.subtitle, artworkUrl = card.artworkUrl)
                                                    onPlayTrack(t, listOf(t))
                                                } else {
                                                    onOpenCard(card)
                                                }
                                            },
                                        )
                                    }
                                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                // Direct YouTube Music shelves.
                items(state.shelves) { shelf ->
                    Column(Modifier.padding(top = 22.dp)) {
                        Column(Modifier.padding(horizontal = 16.dp)) {
                            shelf.subtitle?.let {
                                Text(it.uppercase(), color = SpColors.TextSecondary, fontSize = 10.sp, letterSpacing = 0.8.sp)
                            }
                            Text(shelf.title, style = MaterialTheme.typography.headlineMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Spacer(Modifier.height(12.dp))

                        if (shelf.cards.isNotEmpty()) {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                items(shelf.cards) { card ->
                                    Column(
                                        modifier = Modifier
                                            .width(152.dp)
                                            .clickable { onOpenCard(card) },
                                    ) {
                                        ArtworkImage(
                                            url = card.artworkUrl,
                                            modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                                            cornerRadius = if (card.kind == ItemKind.ARTIST) 76.dp else 6.dp,
                                            isCircle = card.kind == ItemKind.ARTIST,
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            text = card.title,
                                            color = SpColors.White,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (card.subtitle.isNotBlank()) {
                                            Text(
                                                text = card.subtitle,
                                                color = SpColors.TextSecondary,
                                                fontSize = 12.sp,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (shelf.tracks.isNotEmpty()) {
                            if (shelf.cards.isNotEmpty()) Spacer(Modifier.height(10.dp))
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                items(shelf.tracks) { track ->
                                    val isCurrent = track.id == currentTrackId
                                    Column(
                                        modifier = Modifier
                                            .width(148.dp)
                                            .clickable { onPlayTrack(track, shelf.tracks) },
                                    ) {
                                        ArtworkImage(
                                            url = track.displayArtwork,
                                            modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                                            cornerRadius = 6.dp,
                                        )
                                        Spacer(Modifier.height(7.dp))
                                        Text(
                                            text = track.title,
                                            color = if (isCurrent) SpColors.Green else SpColors.White,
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
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterPill(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) SpColors.Green else SpColors.Card.copy(alpha = 0.9f))
            .clickable(onClick = onClick)
            .padding(horizontal = 15.dp, vertical = 7.dp),
    ) {
        Text(
            text = label,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) Color.Black else SpColors.White,
        )
    }
}

@Composable
private fun QuickPickTile(card: BrowseCard, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier = modifier
            .height(54.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(Color(0xB3282828))
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (card.kind == ItemKind.LIKED_SONGS) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .background(Brush.linearGradient(listOf(Color(0xFF450AF5), Color(0xFFC4EFD9)))),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Favorite, null, tint = Color.White, modifier = Modifier.size(22.dp))
            }
        } else {
            ArtworkImage(card.artworkUrl, Modifier.size(54.dp), cornerRadius = 0.dp)
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = card.title,
            color = SpColors.White,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(end = 8.dp),
        )
    }
}
