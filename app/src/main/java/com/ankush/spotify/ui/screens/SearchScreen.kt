package com.ankush.spotify.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ankush.spotify.model.BrowseItem
import com.ankush.spotify.model.BrowseType
import com.ankush.spotify.model.SearchFilter
import com.ankush.spotify.model.SearchResult
import com.ankush.spotify.model.Song
import com.ankush.spotify.ui.components.AppAvatar
import com.ankush.spotify.ui.components.SongListRow
import com.ankush.spotify.ui.components.SpotifyArtwork
import com.ankush.spotify.ui.theme.SpotifyTokens

private data class BrowseTile(val label: String, val query: String, val color: Color)

private val BrowseTiles = listOf(
    BrowseTile("Punjabi", "punjabi hits 2026", Color(0xFFE13300)),
    BrowseTile("Bollywood", "bollywood trending songs", Color(0xFF8D67AB)),
    BrowseTile("Pop", "english pop hits", Color(0xFF1E3264)),
    BrowseTile("Hip-Hop", "desi hip hop rap", Color(0xFFDC148C)),
    BrowseTile("Romantic", "hindi romantic songs", Color(0xFFBA5D07)),
    BrowseTile("Lo-Fi & Chill", "lofi chill beats india", Color(0xFF006450)),
    BrowseTile("Workout", "gym workout songs", Color(0xFF477D95)),
    BrowseTile("90s Gold", "90s bollywood classic songs", Color(0xFF503750)),
    BrowseTile("Party", "party dance songs hindi punjabi", Color(0xFF27856A)),
    BrowseTile("Devotional", "bhajan devotional songs", Color(0xFFAF2896)),
)

@Composable
fun SearchScreen(
    query: String,
    filter: SearchFilter,
    results: List<SearchResult>,
    suggestions: List<String>,
    recentSearches: List<String>,
    isLoading: Boolean,
    currentSong: Song?,
    isPlaying: Boolean,
    downloadedIds: Set<String>,
    bottomPadding: Dp,
    onQueryChange: (String) -> Unit,
    onSubmit: (String) -> Unit,
    onFilterChange: (SearchFilter) -> Unit,
    onRemoveRecent: (String) -> Unit,
    onClearRecent: () -> Unit,
    onSongClick: (Song) -> Unit,
    onSongMenu: (Song) -> Unit,
    onCollectionClick: (BrowseItem) -> Unit,
    onAvatarClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SpotifyTokens.Bg)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = SpotifyTokens.Gutter, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppAvatar(size = 32.dp, onClick = onAvatarClick)
            Spacer(Modifier.width(12.dp))
            Text("Search", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.W700, letterSpacing = (-0.4).sp)
        }

        // Crisp white Spotify search field
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SpotifyTokens.Gutter)
                .height(48.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color.White)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Search, "Search", tint = Color(0xFF121212), modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(10.dp))
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (query.isEmpty()) {
                    Text(
                        "What do you want to listen to?",
                        color = Color(0xFF535353),
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.W500,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(color = Color(0xFF121212), fontSize = 15.5.sp, fontWeight = FontWeight.W500),
                    cursorBrush = SolidColor(SpotifyTokens.GreenDeep),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSubmit(query) }),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.Close, "Clear", tint = Color(0xFF535353), modifier = Modifier.size(20.dp))
                }
            }
        }

        if (query.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = SpotifyTokens.Gutter),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(SearchFilter.entries) { item ->
                    val selected = item == filter
                    Box(
                        Modifier
                            .clip(SpotifyTokens.PillShape)
                            .background(if (selected) SpotifyTokens.Green else SpotifyTokens.Card)
                            .clickable { onFilterChange(item) }
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                    ) {
                        Text(item.label, color = if (selected) Color.Black else Color.White, fontSize = 13.sp, fontWeight = FontWeight.W600)
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = bottomPadding + 24.dp),
        ) {
            if (query.isBlank()) {
                if (recentSearches.isNotEmpty()) {
                    item {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = SpotifyTokens.Gutter, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Recent searches", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.W700, modifier = Modifier.weight(1f))
                            Text(
                                "Clear",
                                color = SpotifyTokens.TextSecondary,
                                fontSize = 13.sp,
                                modifier = Modifier.clickable(onClick = onClearRecent).padding(4.dp),
                            )
                        }
                    }
                    items(recentSearches, key = { "rec_$it" }) { term ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable { onSubmit(term) }
                                .padding(start = SpotifyTokens.Gutter, end = 6.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Outlined.History, null, tint = SpotifyTokens.TextSecondary, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(12.dp))
                            Text(term, color = Color.White, fontSize = 15.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            IconButton(onClick = { onRemoveRecent(term) }) {
                                Icon(Icons.Rounded.Close, "Remove", tint = SpotifyTokens.TextSecondary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    item { Spacer(Modifier.height(14.dp)) }
                }

                item {
                    Text(
                        "Browse all",
                        color = Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.W700,
                        modifier = Modifier.padding(horizontal = SpotifyTokens.Gutter, vertical = 8.dp),
                    )
                }
                items(BrowseTiles.chunked(2), key = { "tile_${it.first().label}" }) { pair ->
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = SpotifyTokens.Gutter, vertical = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        pair.forEach { tile ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(94.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(tile.color)
                                    .clickable { onSubmit(tile.query) },
                            ) {
                                Text(
                                    text = tile.label,
                                    color = Color.White,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.W700,
                                    modifier = Modifier.padding(12.dp),
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .offset(x = 10.dp, y = 8.dp)
                                        .size(62.dp)
                                        .rotate(24f)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color.Black.copy(alpha = 0.24f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Rounded.MusicNote, null, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(28.dp))
                                }
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            } else if (isLoading) {
                item {
                    Box(Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = SpotifyTokens.Green)
                    }
                }
            } else {
                if (suggestions.isNotEmpty() && results.isEmpty()) {
                    items(suggestions, key = { "sug_$it" }) { sug ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable { onSubmit(sug) }
                                .padding(horizontal = SpotifyTokens.Gutter, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Search, null, tint = SpotifyTokens.TextSecondary, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(12.dp))
                            Text(sug, color = Color.White, fontSize = 15.sp)
                        }
                    }
                }
                items(results.size, key = { idx ->
                    when (val r = results[idx]) {
                        is SearchResult.Track -> "tr_${r.song.id}_$idx"
                        is SearchResult.Collection -> "col_${r.item.id}_$idx"
                    }
                }) { idx ->
                    when (val r = results[idx]) {
                        is SearchResult.Track -> SongListRow(
                            song = r.song,
                            isCurrent = currentSong?.id == r.song.id,
                            isPlaying = isPlaying,
                            isDownloaded = r.song.id in downloadedIds,
                            onClick = { onSongClick(r.song) },
                            onMenuClick = { onSongMenu(r.song) },
                        )
                        is SearchResult.Collection -> Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable { onCollectionClick(r.item) }
                                .padding(horizontal = SpotifyTokens.Gutter, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SpotifyArtwork(
                                url = r.item.artworkUrl,
                                cornerRadius = if (r.item.type == BrowseType.ARTIST) 999.dp else 4.dp,
                                modifier = Modifier.size(52.dp),
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(r.item.title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.W600, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(r.item.subtitle, color = SpotifyTokens.TextSecondary, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }
}
