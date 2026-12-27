package com.music.bitchord.spotifyui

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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NorthWest
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.bitchord.R
import com.music.bitchord.data.model.Account
import com.music.bitchord.data.model.BrowseItem
import com.music.bitchord.data.model.BrowseType
import com.music.bitchord.data.model.CARD_ART_PX
import com.music.bitchord.data.model.EntityType
import com.music.bitchord.data.model.ROW_ART_PX
import com.music.bitchord.data.model.SearchFilter
import com.music.bitchord.data.model.SearchHistoryEntity
import com.music.bitchord.data.model.SearchResult
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.UiState
import com.music.bitchord.data.model.toSong

private data class SpBrowseCard(
    val title: String,
    val query: String,
    val color: Color,
    val artRes: Int,
)

private val SpBrowseCards = listOf(
    SpBrowseCard("Bollywood", "Bollywood top hits", Color(0xFFDC148C), R.drawable.genre_bollywood),
    SpBrowseCard("Punjabi", "Punjabi hits", Color(0xFF006450), R.drawable.genre_punjabi),
    SpBrowseCard("Pop", "Pop hits", Color(0xFF148A08), R.drawable.genre_pop),
    SpBrowseCard("Hip-Hop", "Hip Hop India rap", Color(0xFFBC5900), R.drawable.genre_hiphop),
    SpBrowseCard("Romantic", "Romantic love songs Hindi", Color(0xFFE8115B), R.drawable.genre_romantic),
    SpBrowseCard("90s Classics", "90s Bollywood hits", Color(0xFF777777), R.drawable.genre_90s),
    SpBrowseCard("Chill", "Chill lofi Hindi", Color(0xFF477D95), R.drawable.genre_chill),
    SpBrowseCard("Workout", "Workout gym music", Color(0xFFE91429), R.drawable.genre_workout),
    SpBrowseCard("Party", "Party dance songs Bollywood", Color(0xFF8D67AB), R.drawable.genre_party),
    SpBrowseCard("Devotional", "Devotional bhajan songs", Color(0xFFB45309), R.drawable.genre_devotional),
)

@Composable
fun SpotifySearchScreen(
    account: Account?,
    signedIn: Boolean,
    query: String,
    filter: SearchFilter,
    resultsState: UiState<List<SearchResult>>?,
    suggestions: List<String>,
    typeaheadResults: List<SearchResult>,
    history: List<SearchHistoryEntity>,
    isLoadingMore: Boolean,
    currentSong: Song?,
    isPlaying: Boolean,
    likedIds: Set<String>,
    downloadedIds: Set<String>,
    bottomPadding: Dp,
    onOpenDrawer: () -> Unit,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onSelectFilter: (SearchFilter) -> Unit,
    onSearchTerm: (String) -> Unit,
    onLoadMore: () -> Unit,
    onPlaySong: (Song) -> Unit,
    onSongMenu: (Song) -> Unit,
    onOpenBrowse: (BrowseItem) -> Unit,
    onOpenHistoryEntity: (SearchHistoryEntity) -> Unit,
    onRemoveHistory: (String) -> Unit,
    onClearHistory: () -> Unit,
    onOpenMusicUrl: (String) -> Unit,
) {
    val keyboard = LocalSoftwareKeyboardController.current
    val listState = rememberLazyListState()
    val looksLikeUrl = remember(query) {
        val trimmed = query.trim().lowercase()
        trimmed.contains("youtube.com/") || trimmed.contains("youtu.be/") || trimmed.contains("open.spotify.com/")
    }

    val nearBottom by remember {
        derivedStateOf {
            val total = listState.layoutInfo.totalItemsCount
            val last = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 0 && last >= total - 3
        }
    }
    LaunchedEffect(nearBottom, isLoadingMore, resultsState) {
        if (nearBottom && !isLoadingMore && resultsState is UiState.Success && resultsState.data.isNotEmpty()) {
            onLoadMore()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SpColors.Background)
            .statusBarsPadding(),
    ) {
        // Header: Avatar + bold "Search"
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SpProfileAvatar(account = account, onClick = onOpenDrawer, size = 32.dp)
            Spacer(Modifier.width(12.dp))
            Text(
                text = "Search",
                color = SpColors.White,
                fontFamily = SpotifyMixTitleFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 25.sp,
                letterSpacing = (-0.6).sp,
            )
        }

        // Iconic SOLID WHITE Spotify search bar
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
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = Color(0xFF121212),
                modifier = Modifier.size(24.dp),
            )
            Spacer(Modifier.width(10.dp))
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (query.isEmpty()) {
                    Text(
                        text = "What do you want to listen to?",
                        color = Color(0xFF535353),
                        fontFamily = FigtreeFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    cursorBrush = SolidColor(SpColors.GreenDark),
                    textStyle = TextStyle(
                        color = Color(0xFF121212),
                        fontFamily = FigtreeFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            keyboard?.hide()
                            if (looksLikeUrl) onOpenMusicUrl(query.trim()) else onSubmit()
                        },
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear",
                        tint = Color(0xFF121212),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        // URL quick-open banner for pasted YouTube Music / Spotify links
        if (looksLikeUrl) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(SpColors.Green.copy(alpha = 0.16f))
                    .clickable {
                        keyboard?.hide()
                        onOpenMusicUrl(query.trim())
                    }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Link, contentDescription = null, tint = SpColors.Green, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Open this YouTube / Spotify link",
                    color = SpColors.Green,
                    fontFamily = FigtreeFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // Filter pills when showing search results
        if (resultsState != null && query.isNotBlank()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 10.dp),
            ) {
                items(SearchFilter.entries.filter { signedIn || !it.requiresAuth }) { chip ->
                    SpFilterPill(
                        label = chip.label,
                        selected = filter == chip,
                        onClick = { onSelectFilter(chip) },
                    )
                }
            }
        }

        // Body content
        when {
            query.isBlank() -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp).let {
                        PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = bottomPadding)
                    },
                ) {
                    if (history.isNotEmpty()) {
                        item(key = "recent_hdr") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "Recent searches",
                                    color = SpColors.White,
                                    fontFamily = FigtreeFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                )
                                TextButton(onClick = onClearHistory) {
                                    Text("Clear all", color = SpColors.TextSecondary, fontFamily = FigtreeFamily, fontSize = 12.5.sp)
                                }
                            }
                        }
                        items(history.take(6), key = { "hist_${it.id}" }) { entry ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenHistoryEntity(entry) }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (entry.id.startsWith("q:")) {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(CircleShape)
                                            .background(SpColors.Card),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.Rounded.History, contentDescription = null, tint = SpColors.TextSecondary, modifier = Modifier.size(22.dp))
                                    }
                                } else {
                                    SpCoverArt(
                                        url = entry.artworkUrl,
                                        contentDescription = entry.title,
                                        circular = entry.entityType == EntityType.ARTIST,
                                        cornerRadius = 4.dp,
                                        modifier = Modifier.size(46.dp),
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(entry.title, color = SpColors.White, fontFamily = FigtreeFamily, fontWeight = FontWeight.Medium, fontSize = 14.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (entry.subtitle.isNotBlank()) {
                                        Text(entry.subtitle, color = SpColors.TextSecondary, fontFamily = FigtreeFamily, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                IconButton(onClick = { onRemoveHistory(entry.id) }, modifier = Modifier.size(34.dp)) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Remove", tint = SpColors.TextTertiary, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                        item { Spacer(Modifier.height(14.dp)) }
                    }

                    // Iconic "Browse all" 2-column rotated-art colorful Spotify grid!
                    item(key = "browse_hdr") {
                        Text(
                            text = "Browse all",
                            color = SpColors.White,
                            fontFamily = SpotifyMixTitleFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            modifier = Modifier.padding(top = 6.dp, bottom = 12.dp),
                        )
                    }
                    items(SpBrowseCards.chunked(2)) { pair ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            pair.forEach { card ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(100.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(card.color)
                                        .clickable {
                                            keyboard?.hide()
                                            onSearchTerm(card.query)
                                        },
                                ) {
                                    Text(
                                        text = card.title,
                                        color = SpColors.White,
                                        fontFamily = SpotifyMixTitleFamily,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 16.sp,
                                        maxLines = 2,
                                        modifier = Modifier
                                            .padding(start = 12.dp, top = 12.dp, end = 64.dp),
                                    )
                                    Image(
                                        painter = painterResource(card.artRes),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .offset(x = 12.dp, y = 4.dp)
                                            .size(70.dp)
                                            .rotate(25f)
                                            .clip(RoundedCornerShape(6.dp)),
                                    )
                                }
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }

            resultsState == null -> {
                // Live typeahead + autocomplete suggestions
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = bottomPadding),
                ) {
                    items(suggestions.take(6)) { term ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    keyboard?.hide()
                                    onSearchTerm(term)
                                }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = null, tint = SpColors.TextSecondary, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(14.dp))
                            Text(term, color = SpColors.White, fontFamily = FigtreeFamily, fontWeight = FontWeight.Medium, fontSize = 15.sp, modifier = Modifier.weight(1f))
                            Icon(Icons.Rounded.NorthWest, contentDescription = null, tint = SpColors.TextTertiary, modifier = Modifier.size(18.dp))
                        }
                    }
                    items(typeaheadResults) { item ->
                        SearchResultRow(
                            result = item,
                            currentVideoId = currentSong?.videoId,
                            isPlaying = isPlaying,
                            likedIds = likedIds,
                            downloadedIds = downloadedIds,
                            onPlaySong = { keyboard?.hide(); onPlaySong(it) },
                            onSongMenu = onSongMenu,
                            onOpenBrowse = { keyboard?.hide(); onOpenBrowse(it) },
                        )
                    }
                }
            }

            resultsState is UiState.Loading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = SpColors.Green, strokeWidth = 2.5.dp)
                }
            }

            resultsState is UiState.Error -> {
                Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                    Text(resultsState.message, color = SpColors.TextSecondary, fontFamily = FigtreeFamily)
                }
            }

            resultsState is UiState.Success -> {
                val rows = resultsState.data
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = bottomPadding),
                ) {
                    if (rows.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(48.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text("No results found for \"$query\"", color = SpColors.TextSecondary, fontFamily = FigtreeFamily)
                            }
                        }
                    } else {
                        items(rows) { res ->
                            when (res) {
                                is SearchResult.TopTrack -> SpotifyTopResultCard(
                                    song = res.song,
                                    isCurrent = res.song.videoId == currentSong?.videoId,
                                    onPlay = { onPlaySong(res.song) },
                                    onMore = { onSongMenu(res.song) },
                                )
                                else -> SearchResultRow(
                                    result = res,
                                    currentVideoId = currentSong?.videoId,
                                    isPlaying = isPlaying,
                                    likedIds = likedIds,
                                    downloadedIds = downloadedIds,
                                    onPlaySong = onPlaySong,
                                    onSongMenu = onSongMenu,
                                    onOpenBrowse = onOpenBrowse,
                                )
                            }
                        }
                    }
                    if (isLoadingMore) {
                        item {
                            Box(Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = SpColors.Green, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpotifyTopResultCard(
    song: Song,
    isCurrent: Boolean,
    onPlay: () -> Unit,
    onMore: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF181818))
            .clickable(onClick = onPlay)
            .padding(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            SpCoverArt(
                url = song.thumbnailUrl,
                contentDescription = song.title,
                sizePx = CARD_ART_PX,
                cornerRadius = 6.dp,
                modifier = Modifier.size(88.dp),
            )
            IconButton(onClick = onMore, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Rounded.MoreVert, contentDescription = "More", tint = SpColors.TextSecondary)
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    color = if (isCurrent) SpColors.Green else SpColors.White,
                    fontFamily = FigtreeFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 22.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "Song • ${song.artist}",
                    color = SpColors.TextSecondary,
                    fontFamily = FigtreeFamily,
                    fontSize = 13.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(12.dp))
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(SpColors.Green)
                    .clickable(onClick = onPlay),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = "Play", tint = SpColors.Background, modifier = Modifier.size(28.dp))
            }
        }
    }
}

@Composable
private fun SearchResultRow(
    result: SearchResult,
    currentVideoId: String?,
    isPlaying: Boolean,
    likedIds: Set<String>,
    downloadedIds: Set<String>,
    onPlaySong: (Song) -> Unit,
    onSongMenu: (Song) -> Unit,
    onOpenBrowse: (BrowseItem) -> Unit,
) {
    when (result) {
        is SearchResult.TopTrack -> SpotifyTrackRow(
            song = result.song,
            isCurrent = result.song.videoId == currentVideoId,
            isPlaying = isPlaying,
            isLiked = result.song.videoId in likedIds,
            isDownloaded = result.song.videoId in downloadedIds,
            onClick = { onPlaySong(result.song) },
            onMoreClick = { onSongMenu(result.song) },
        )
        is SearchResult.Track -> SpotifyTrackRow(
            song = result.song,
            isCurrent = result.song.videoId == currentVideoId,
            isPlaying = isPlaying,
            isLiked = result.song.videoId in likedIds,
            isDownloaded = result.song.videoId in downloadedIds,
            onClick = { onPlaySong(result.song) },
            onMoreClick = { onSongMenu(result.song) },
        )
        is SearchResult.Browse -> {
            val item = result.item
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenBrowse(item) }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SpCoverArt(
                    url = item.thumbnailUrl,
                    contentDescription = item.title,
                    sizePx = ROW_ART_PX,
                    cornerRadius = 4.dp,
                    circular = item.type == BrowseType.ARTIST,
                    modifier = Modifier.size(48.dp),
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        color = SpColors.White,
                        fontFamily = FigtreeFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = item.subtitle.ifBlank { item.type.name.lowercase().replaceFirstChar(Char::uppercase) },
                        color = SpColors.TextSecondary,
                        fontFamily = FigtreeFamily,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
