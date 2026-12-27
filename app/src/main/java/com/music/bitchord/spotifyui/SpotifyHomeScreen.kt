package com.music.bitchord.spotifyui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.bitchord.data.model.Account
import com.music.bitchord.data.model.HomeChip
import com.music.bitchord.data.model.HomeShelf
import com.music.bitchord.data.model.ROW_ART_PX
import com.music.bitchord.data.model.ShelfItem
import com.music.bitchord.data.model.ShelfLayout
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.UiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpotifyHomeScreen(
    account: Account?,
    homeState: UiState<List<HomeShelf>>,
    homeChips: List<HomeChip>,
    selectedChip: HomeChip?,
    chipFeedState: UiState<List<HomeShelf>>,
    isRefreshing: Boolean,
    isLoadingMore: Boolean,
    currentSong: Song?,
    isPlaying: Boolean,
    bottomPadding: Dp,
    onOpenDrawer: () -> Unit,
    onSelectChip: (HomeChip?) -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onItemClick: (ShelfItem) -> Unit,
    onItemMenu: (ShelfItem) -> Unit,
) {
    val activeState = if (selectedChip == null) homeState else chipFeedState
    val shelves = (activeState as? UiState.Success)?.data.orEmpty()

    val quickPicks = remember(shelves) {
        shelves.flatMap { it.items }
            .distinctBy { it.videoId ?: it.browseId ?: it.title }
            .take(8)
    }
    val heroArtUrl = remember(quickPicks, currentSong?.thumbnailUrl) {
        quickPicks.firstOrNull()?.thumbnailUrl ?: currentSong?.thumbnailUrl
    }
    val heroTint = rememberSpArtworkColor(heroArtUrl, fallback = Color(0xFF1F3828))
    val listState = rememberLazyListState()

    val nearBottom by remember {
        derivedStateOf {
            val total = listState.layoutInfo.totalItemsCount
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 0 && lastVisible >= total - 2
        }
    }
    LaunchedEffect(nearBottom, isLoadingMore, activeState) {
        if (nearBottom && !isLoadingMore && activeState is UiState.Success && shelves.isNotEmpty()) {
            onLoadMore()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SpColors.Background),
    ) {
        // Authentic Spotify subtle top vertical wash fading quickly to pure AMOLED black
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
                .background(
                    Brush.verticalGradient(
                        0f to heroTint.copy(alpha = 0.52f),
                        0.45f to heroTint.copy(alpha = 0.16f),
                        1f to SpColors.Background,
                    ),
                ),
        )

        Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
            // Sticky Spotify top bar: Profile avatar + horizontal category pills
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 10.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                item(key = "avatar") {
                    SpProfileAvatar(account = account, onClick = onOpenDrawer, size = 34.dp)
                    Spacer(Modifier.width(4.dp))
                }
                item(key = "chip_all") {
                    SpFilterPill(
                        label = "All",
                        selected = selectedChip == null,
                        onClick = { onSelectChip(null) },
                    )
                }
                items(homeChips, key = { it.params }) { chip ->
                    SpFilterPill(
                        label = chip.title,
                        selected = selectedChip?.params == chip.params,
                        onClick = {
                            if (selectedChip?.params == chip.params) onSelectChip(null)
                            else onSelectChip(chip)
                        },
                    )
                }
            }

            PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = onRefresh,
                modifier = Modifier.fillMaxSize(),
            ) {
                when (activeState) {
                    is UiState.Loading -> {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = SpColors.Green, strokeWidth = 2.5.dp)
                        }
                    }

                    is UiState.Error -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = "Couldn't load your feed",
                                color = SpColors.White,
                                fontFamily = FigtreeFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = activeState.message,
                                color = SpColors.TextSecondary,
                                fontFamily = FigtreeFamily,
                                fontSize = 13.sp,
                            )
                            Spacer(Modifier.height(16.dp))
                            Button(
                                onClick = onRefresh,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SpColors.White,
                                    contentColor = SpColors.Background,
                                ),
                                shape = androidx.compose.foundation.shape.CircleShape,
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Try again", fontFamily = FigtreeFamily, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    is UiState.Success -> {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = bottomPadding),
                        ) {
                            // 2×4 Quick-Pick Grid at the top — signature Spotify Home!
                            if (quickPicks.size >= 4) {
                                item(key = "quick_grid") {
                                    SpQuickPicksGrid(
                                        items = quickPicks,
                                        currentVideoId = currentSong?.videoId,
                                        isPlaying = isPlaying,
                                        onItemClick = onItemClick,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                                    )
                                    Spacer(Modifier.height(18.dp))
                                }
                            }

                            // Shelves
                            items(
                                items = shelves,
                                key = { "${it.title}_${it.moreBrowseId.orEmpty()}_${it.items.firstOrNull()?.title.orEmpty()}" },
                            ) { shelf ->
                                SpotifyShelfSection(
                                    shelf = shelf,
                                    currentVideoId = currentSong?.videoId,
                                    isPlaying = isPlaying,
                                    onItemClick = onItemClick,
                                    onItemMenu = onItemMenu,
                                )
                                Spacer(Modifier.height(24.dp))
                            }

                            if (isLoadingMore) {
                                item(key = "loading_more") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 20.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        CircularProgressIndicator(
                                            color = SpColors.Green,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(24.dp),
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
private fun SpQuickPicksGrid(
    items: List<ShelfItem>,
    currentVideoId: String?,
    isPlaying: Boolean,
    onItemClick: (ShelfItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val rows = remember(items) { items.chunked(2) }
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        rows.forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                pair.forEach { item ->
                    val isCurrent = item.videoId != null && item.videoId == currentVideoId
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(SpColors.Card)
                            .clickable { onItemClick(item) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SpCoverArt(
                            url = item.thumbnailUrl,
                            contentDescription = item.title,
                            sizePx = ROW_ART_PX,
                            cornerRadius = 0.dp,
                            modifier = Modifier
                                .size(50.dp)
                                .fillMaxHeight(),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = item.title,
                            color = if (isCurrent) SpColors.Green else SpColors.White,
                            fontFamily = SpotifyMixFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            lineHeight = 14.5.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 6.dp),
                        )
                        if (isCurrent) {
                            SpEqualizerBars(
                                isPlaying = isPlaying,
                                modifier = Modifier
                                    .padding(end = 8.dp)
                                    .size(12.dp),
                            )
                        }
                    }
                }
                if (pair.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun SpotifyShelfSection(
    shelf: HomeShelf,
    currentVideoId: String?,
    isPlaying: Boolean,
    onItemClick: (ShelfItem) -> Unit,
    onItemMenu: (ShelfItem) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            if (shelf.subtitle.isNotBlank()) {
                Text(
                    text = shelf.subtitle.uppercase(),
                    color = SpColors.TextSecondary,
                    fontFamily = SpotifyMixFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 10.5.sp,
                    letterSpacing = 0.6.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = shelf.title,
                color = SpColors.White,
                fontFamily = SpotifyMixTitleFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                letterSpacing = (-0.5).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(12.dp))

        when (shelf.layout) {
            ShelfLayout.LIST -> {
                val pages = remember(shelf.items) { shelf.items.chunked(4) }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    items(pages) { columnItems ->
                        Column(
                            modifier = Modifier.width(300.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            columnItems.forEach { item ->
                                val isCurrent = item.videoId != null && item.videoId == currentVideoId
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(4.dp))
                                        .clickable { onItemClick(item) }
                                        .padding(vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    SpCoverArt(
                                        url = item.thumbnailUrl,
                                        contentDescription = item.title,
                                        sizePx = ROW_ART_PX,
                                        cornerRadius = 4.dp,
                                        modifier = Modifier.size(48.dp),
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (isCurrent) {
                                                SpEqualizerBars(isPlaying = isPlaying, modifier = Modifier.size(12.dp))
                                                Spacer(Modifier.width(5.dp))
                                            }
                                            Text(
                                                text = item.title,
                                                color = if (isCurrent) SpColors.Green else SpColors.White,
                                                fontFamily = FigtreeFamily,
                                                fontWeight = FontWeight.Medium,
                                                fontSize = 14.5.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        Text(
                                            text = item.subtitle,
                                            color = SpColors.TextSecondary,
                                            fontFamily = FigtreeFamily,
                                            fontSize = 12.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    if (item.videoId != null) {
                                        IconButton(onClick = { onItemMenu(item) }, modifier = Modifier.size(34.dp)) {
                                            Icon(
                                                Icons.Rounded.MoreVert,
                                                contentDescription = "More",
                                                tint = SpColors.TextSecondary,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            ShelfLayout.VIDEO -> {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(shelf.items, key = { it.videoId ?: it.browseId ?: it.title }) { item ->
                        SpotifyShelfCard(
                            item = item,
                            isVideo = true,
                            onClick = { onItemClick(item) },
                        )
                    }
                }
            }

            ShelfLayout.CARDS -> {
                val likelyArtists = remember(shelf.title, shelf.items) {
                    shelf.title.contains("artist", ignoreCase = true) ||
                        shelf.items.all { it.browseId?.startsWith("UC") == true }
                }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    items(shelf.items, key = { it.videoId ?: it.browseId ?: it.title }) { item ->
                        SpotifyShelfCard(
                            item = item,
                            isArtist = likelyArtists || item.browseId?.startsWith("UC") == true,
                            onClick = { onItemClick(item) },
                        )
                    }
                }
            }
        }
    }
}
