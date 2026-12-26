package com.ankush.spotify.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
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
import com.ankush.spotify.model.BrowseItem
import com.ankush.spotify.model.BrowseType
import com.ankush.spotify.model.SearchFilter
import com.ankush.spotify.model.SearchResult
import com.ankush.spotify.model.Song
import com.ankush.spotify.ui.components.AppAvatar
import com.ankush.spotify.ui.components.ShimmerSongRows
import com.ankush.spotify.ui.components.SongListRow
import com.ankush.spotify.ui.components.SpotifyArtwork
import com.ankush.spotify.ui.components.pressScale
import com.ankush.spotify.ui.theme.SpotifyTokens

private data class BrowseTile(
    val label: String,
    val query: String,
    val color: Color,
    @DrawableRes val artRes: Int,
)

private val BrowseTiles = listOf(
    BrowseTile("Punjabi", "punjabi hits 2026", Color(0xFFE13300), R.drawable.genre_punjabi),
    BrowseTile("Bollywood", "bollywood trending songs", Color(0xFF8D67AB), R.drawable.genre_bollywood),
    BrowseTile("Pop", "english pop hits", Color(0xFF1E3264), R.drawable.genre_pop),
    BrowseTile("Hip-Hop", "desi hip hop rap", Color(0xFFDC148C), R.drawable.genre_hiphop),
    BrowseTile("Romantic", "hindi romantic songs", Color(0xFFBA5D07), R.drawable.genre_romantic),
    BrowseTile("Chill", "lofi chill beats india", Color(0xFF006450), R.drawable.genre_chill),
    BrowseTile("Workout", "gym workout songs", Color(0xFF477D95), R.drawable.genre_workout),
    BrowseTile("90s Gold", "90s bollywood classic songs", Color(0xFF503750), R.drawable.genre_90s),
    BrowseTile("Party", "party dance songs hindi punjabi", Color(0xFF27856A), R.drawable.genre_party),
    BrowseTile("Devotional", "bhajan devotional songs", Color(0xFFAF2896), R.drawable.genre_devotional),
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
            AppAvatar(size = 33.dp, onClick = onAvatarClick)
            Spacer(Modifier.width(12.dp))
            Text("Search", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp)
        }

        // Authentic pure white Spotify Search bar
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
            Icon(Icons.Rounded.Search, "Search", tint = Color(0xFF121212), modifier = Modifier.size(25.dp))
            Spacer(Modifier.width(10.dp))
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (query.isEmpty()) {
                    Text(
                        "What do you want to listen to?",
                        color = Color(0xFF535353),
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(color = Color(0xFF121212), fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold),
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
                        Text(item.label, color = if (selected) Color.Black else Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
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
                            Text("Recent searches", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            Text(
                                "Clear",
                                color = SpotifyTokens.TextSecondary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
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
                    item { Spacer(Modifier.height(12.dp)) }
                }

                item {
                    Text(
                        "Browse all",
                        color = Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = SpotifyTokens.Gutter, vertical = 8.dp),
                    )
                }
                items(BrowseTiles.chunked(2), key = { "tile_${it.first().label}" }) { pair ->
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = SpotifyTokens.Gutter, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        pair.forEach { tile ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(100.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(tile.color)
                                    .pressScale(0.95f)
                                    .clickable { onSubmit(tile.query) },
                            ) {
                                Text(
                                    text = tile.label,
                                    color = Color.White,
                                    fontSize = 16.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(start = 12.dp, top = 12.dp),
                                )
                                Image(
                                    painter = painterResource(tile.artRes),
                                    contentDescription = tile.label,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .offset(x = 12.dp, y = 8.dp)
                                        .size(72.dp)
                                        .rotate(24f)
                                        .shadow(6.dp, RoundedCornerShape(4.dp))
                                        .clip(RoundedCornerShape(4.dp)),
                                )
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            } else if (isLoading) {
                item { ShimmerSongRows(8) }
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

                // Authentic Spotify "Top result" hero card on ALL filter
                val topTrack = if (filter == SearchFilter.ALL) {
                    results.firstOrNull() as? SearchResult.Track
                } else null
                if (topTrack != null) {
                    item(key = "top_result") {
                        val s = topTrack.song
                        Column(Modifier.padding(horizontal = SpotifyTokens.Gutter, vertical = 6.dp)) {
                            Text("Top result", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 10.dp))
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(SpotifyTokens.Elevated)
                                    .pressScale(0.97f)
                                    .clickable { onSongClick(s) }
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                SpotifyArtwork(s.artworkUrl, cornerRadius = 6.dp, modifier = Modifier.size(74.dp))
                                Spacer(Modifier.width(14.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(s.title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Spacer(Modifier.height(4.dp))
                                    Text("Song • ${s.artist}", color = SpotifyTokens.TextSecondary, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Box(
                                    Modifier.size(44.dp).clip(CircleShape).background(SpotifyTokens.Green).clickable { onSongClick(s) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, "Play", tint = Color.Black, modifier = Modifier.size(26.dp))
                                }
                            }
                        }
                    }
                }

                val listStart = if (topTrack != null) 1 else 0
                items(
                    count = (results.size - listStart).coerceAtLeast(0),
                    key = { offset ->
                        val idx = offset + listStart
                        when (val r = results[idx]) {
                            is SearchResult.Track -> "tr_${r.song.id}_$idx"
                            is SearchResult.Collection -> "col_${r.item.id}_$idx"
                        }
                    },
                ) { offset ->
                    when (val r = results[offset + listStart]) {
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
                                .pressScale(0.985f)
                                .clickable { onCollectionClick(r.item) }
                                .padding(horizontal = SpotifyTokens.Gutter, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SpotifyArtwork(
                                url = r.item.artworkUrl,
                                cornerRadius = if (r.item.type == BrowseType.ARTIST) 999.dp else 4.dp,
                                modifier = Modifier.size(54.dp),
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(r.item.title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(r.item.subtitle, color = SpotifyTokens.TextSecondary, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }
}
