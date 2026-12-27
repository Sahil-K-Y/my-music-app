package com.ankush.spotify.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.NorthWest
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ankush.spotify.R
import com.ankush.spotify.core.model.BrowseCard
import com.ankush.spotify.core.model.ItemKind
import com.ankush.spotify.core.model.SearchEntry
import com.ankush.spotify.core.model.SearchFilter
import com.ankush.spotify.core.model.Track
import com.ankush.spotify.core.spotify.SpotifyClient
import com.ankush.spotify.ui.SearchUiState
import com.ankush.spotify.ui.components.ArtworkImage
import com.ankush.spotify.ui.components.TrackRow
import com.ankush.spotify.ui.theme.FigtreeFamily
import com.ankush.spotify.ui.theme.SpColors

private data class BrowseTile(val title: String, val query: String, val color: Color, val artRes: Int)

private val BROWSE_TILES = listOf(
    BrowseTile("Bollywood", "Bollywood hits", Color(0xFFE13300), R.drawable.genre_bollywood),
    BrowseTile("Punjabi", "Punjabi trending songs", Color(0xFF8D67AB), R.drawable.genre_punjabi),
    BrowseTile("Pop", "Pop hits", Color(0xFF148A08), R.drawable.genre_pop),
    BrowseTile("Hip-Hop", "Hip Hop Rap India", Color(0xFFBA5D07), R.drawable.genre_hiphop),
    BrowseTile("Romantic", "Romantic Hindi songs", Color(0xFFE91E63), R.drawable.genre_romantic),
    BrowseTile("Chill", "Chill lofi Hindi", Color(0xFF27856A), R.drawable.genre_chill),
    BrowseTile("Party", "Party dance songs", Color(0xFF1E3264), R.drawable.genre_party),
    BrowseTile("Workout", "Workout gym hits", Color(0xFFDC148C), R.drawable.genre_workout),
    BrowseTile("90s Retro", "90s Bollywood classics", Color(0xFF7D4B32), R.drawable.genre_90s),
    BrowseTile("Devotional", "Bhakti devotional songs", Color(0xFFD84315), R.drawable.genre_devotional),
)

@Composable
fun SearchScreen(
    state: SearchUiState,
    currentTrackId: String?,
    likedIds: Set<String>,
    downloadedIds: Set<String>,
    downloadingIds: Set<String>,
    onQueryChange: (String) -> Unit,
    onSubmit: (String) -> Unit,
    onSelectFilter: (SearchFilter) -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onOpenCard: (BrowseCard) -> Unit,
    onTrackMore: (Track) -> Unit,
    onRemoveHistory: (String) -> Unit,
    onClearHistory: () -> Unit,
    onOpenDetectedUrl: (String) -> Unit,
    onLoadMore: () -> Unit,
    bottomPadding: Dp,
) {
    val allSongs = state.results.filterIsInstance<SearchEntry.SongRow>().map { it.track }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SpColors.Black)
            .statusBarsPadding(),
    ) {
        Text(
            text = "Search",
            style = MaterialTheme.typography.displaySmall,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        )

        // Classic bright white Spotify Search pill.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(48.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(SpColors.White)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Search, null, tint = Color(0xFF121212), modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(10.dp))
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (state.query.isEmpty()) {
                    Text(
                        "Songs, artists, or paste YT / Spotify link",
                        color = Color(0xFF555555),
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = state.query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        fontFamily = FigtreeFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.Black,
                    ),
                    cursorBrush = SolidColor(Color.Black),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSubmit(state.query) }),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (state.query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Rounded.Close, "Clear", tint = Color.Black, modifier = Modifier.size(20.dp))
                }
            }
        }

        // URL Auto-detect Banner.
        state.detectedUrl?.let { url ->
            val isSpotify = SpotifyClient.isSpotifyUrl(url)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(SpColors.Card)
                    .clickable { onOpenDetectedUrl(url) }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Link, null, tint = SpColors.Green, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        if (isSpotify) "Spotify link detected" else "YouTube Music link detected",
                        color = SpColors.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                    )
                    Text(
                        if (isSpotify) "Tap to import & play ad-free via YT Music" else "Tap to open & play immediately",
                        color = SpColors.TextSecondary,
                        fontSize = 12.sp,
                    )
                }
                Button(
                    onClick = { onOpenDetectedUrl(url) },
                    colors = ButtonDefaults.buttonColors(containerColor = SpColors.Green, contentColor = Color.Black),
                    shape = RoundedCornerShape(50),
                ) { Text("Open", fontWeight = FontWeight.Bold) }
            }
        }

        if (state.query.isNotBlank() && state.detectedUrl == null) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(SearchFilter.entries) { filter ->
                    val active = state.filter == filter
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (active) SpColors.Green else SpColors.Card)
                            .clickable { onSelectFilter(filter) }
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                    ) {
                        Text(
                            filter.label,
                            color = if (active) Color.Black else SpColors.White,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        } else {
            Spacer(Modifier.height(10.dp))
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = bottomPadding + 24.dp),
        ) {
            if (state.query.isBlank()) {
                if (state.history.isNotEmpty()) {
                    item {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Recent searches", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            TextButton(onClick = onClearHistory) {
                                Text("Clear", color = SpColors.TextSecondary, fontSize = 12.sp)
                            }
                        }
                    }
                    items(state.history.take(5)) { q ->
                        Row(
                            Modifier.fillMaxWidth().clickable { onSubmit(q) }.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.History, null, tint = SpColors.TextSecondary, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(12.dp))
                            Text(q, color = SpColors.White, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            IconButton(onClick = { onRemoveHistory(q) }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Rounded.Close, "Remove", tint = SpColors.TextMuted, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                item {
                    Text(
                        "Browse all",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    )
                }
                items(BROWSE_TILES.chunked(2)) { pair ->
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        pair.forEach { tile ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(98.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(tile.color)
                                    .clickable { onSubmit(tile.query) },
                            ) {
                                Text(
                                    text = tile.title,
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 16.sp,
                                    modifier = Modifier.padding(12.dp).align(Alignment.TopStart),
                                )
                                Image(
                                    painter = painterResource(tile.artRes),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(72.dp)
                                        .align(Alignment.BottomEnd)
                                        .offset(x = 12.dp, y = 8.dp)
                                        .rotate(24f)
                                        .clip(RoundedCornerShape(6.dp)),
                                )
                            }
                        }
                    }
                }
            } else {
                // Typeahead suggestions when typing.
                if (state.suggestions.isNotEmpty() && state.results.isEmpty()) {
                    items(state.suggestions) { sugg ->
                        Row(
                            Modifier.fillMaxWidth().clickable { onSubmit(sugg) }.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Search, null, tint = SpColors.TextSecondary, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(12.dp))
                            Text(sugg, color = SpColors.White, modifier = Modifier.weight(1f))
                            Icon(Icons.Rounded.NorthWest, null, tint = SpColors.TextMuted, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                items(state.results) { entry ->
                    when (entry) {
                        is SearchEntry.SongRow -> {
                            TrackRow(
                                track = entry.track,
                                isCurrent = entry.track.id == currentTrackId,
                                isLiked = entry.track.id in likedIds,
                                isDownloaded = entry.track.id in downloadedIds,
                                isDownloading = entry.track.id in downloadingIds,
                                onClick = { onPlayTrack(entry.track, allSongs) },
                                onMore = { onTrackMore(entry.track) },
                            )
                        }
                        is SearchEntry.CardRow -> {
                            val c = entry.card
                            Row(
                                Modifier.fillMaxWidth().clickable { onOpenCard(c) }.padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                ArtworkImage(
                                    c.artworkUrl,
                                    Modifier.size(54.dp),
                                    cornerRadius = if (c.kind == ItemKind.ARTIST) 27.dp else 4.dp,
                                    isCircle = c.kind == ItemKind.ARTIST,
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(c.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        c.subtitle.ifBlank { c.kind.name.lowercase().replaceFirstChar { it.uppercase() } },
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }

                if (state.loading) {
                    item {
                        Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = SpColors.Green, modifier = Modifier.size(28.dp))
                        }
                    }
                } else if (state.continuation != null && state.results.isNotEmpty()) {
                    item {
                        Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                            TextButton(onClick = onLoadMore) {
                                Text("Load more results", color = SpColors.Green, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
