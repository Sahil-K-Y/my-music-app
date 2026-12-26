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
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ankush.spotify.model.BrowseItem
import com.ankush.spotify.model.BrowseType
import com.ankush.spotify.model.DetailTarget
import com.ankush.spotify.model.Playlist
import com.ankush.spotify.ui.components.AppAvatar
import com.ankush.spotify.ui.components.SpotifyArtwork
import com.ankush.spotify.ui.components.pressScale
import com.ankush.spotify.ui.theme.SpotifyTokens

private data class LibraryTile(
    val id: String,
    val title: String,
    val subtitle: String,
    val target: DetailTarget,
    val category: String,
    val pinned: Boolean = false,
    val artworkUrl: String? = null,
    val isArtist: Boolean = false,
    val gradient: Brush? = null,
    val icon: ImageVector? = null,
)

@Composable
fun LibraryScreen(
    likedCount: Int,
    downloadsCount: Int,
    localCount: Int,
    historyCount: Int,
    playlists: List<Playlist>,
    savedCollections: List<BrowseItem>,
    bottomPadding: Dp,
    onAvatarClick: () -> Unit,
    onSearchClick: () -> Unit,
    onCreatePlaylist: () -> Unit,
    onOpenTarget: (DetailTarget) -> Unit,
) {
    var activeFilter by remember { mutableStateOf("All") }
    var sortAlpha by remember { mutableStateOf(false) }
    var gridMode by remember { mutableStateOf(false) }

    val entries = remember(likedCount, downloadsCount, localCount, historyCount, playlists, savedCollections, activeFilter, sortAlpha) {
        val list = mutableListOf<LibraryTile>()
        list += LibraryTile(
            id = "liked",
            title = "Liked Songs",
            subtitle = "Playlist • $likedCount songs",
            target = DetailTarget.LikedSongs,
            category = "Playlists",
            pinned = true,
            gradient = SpotifyTokens.LikedGradient,
            icon = Icons.Rounded.Favorite,
        )
        list += LibraryTile(
            id = "downloads",
            title = "Downloads",
            subtitle = "Offline • $downloadsCount songs",
            target = DetailTarget.Downloads,
            category = "Downloaded",
            gradient = SpotifyTokens.DownloadsGradient,
            icon = Icons.Rounded.DownloadDone,
        )
        list += LibraryTile(
            id = "local",
            title = "Local Files",
            subtitle = "Phone audio • $localCount songs",
            target = DetailTarget.LocalFiles,
            category = "Downloaded",
            gradient = SpotifyTokens.LocalGradient,
            icon = Icons.Rounded.Folder,
        )
        if (historyCount > 0) {
            list += LibraryTile(
                id = "history",
                title = "Recently Played",
                subtitle = "History • $historyCount songs",
                target = DetailTarget.History,
                category = "Playlists",
                gradient = SpotifyTokens.HistoryGradient,
                icon = Icons.Rounded.History,
            )
        }
        playlists.forEach { pl ->
            list += LibraryTile(
                id = "pl_${pl.id}",
                title = pl.name,
                subtitle = "Playlist • ${pl.songCount} songs",
                target = DetailTarget.UserPlaylist(pl.id, pl.name),
                category = "Playlists",
                artworkUrl = pl.artworkUrl,
            )
        }
        savedCollections.forEach { col ->
            list += LibraryTile(
                id = "col_${col.id}",
                title = col.title,
                subtitle = col.subtitle,
                target = DetailTarget.RemoteCollection(col),
                category = when (col.type) {
                    BrowseType.ARTIST -> "Artists"
                    BrowseType.ALBUM -> "Albums"
                    BrowseType.PLAYLIST -> "Playlists"
                },
                artworkUrl = col.artworkUrl,
                isArtist = col.type == BrowseType.ARTIST,
            )
        }

        val filtered = if (activeFilter == "All") list else list.filter { it.category == activeFilter }
        val pinned = filtered.filter { it.pinned }
        val rest = filtered.filterNot { it.pinned }
        pinned + if (sortAlpha) rest.sortedBy { it.title.lowercase() } else rest
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(SpotifyTokens.Bg)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = SpotifyTokens.Gutter, end = 6.dp, top = 10.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppAvatar(size = 33.dp, onClick = onAvatarClick)
            Spacer(Modifier.width(12.dp))
            Text("Your Library", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
            IconButton(onClick = onSearchClick) { Icon(Icons.Outlined.Search, "Search", tint = Color.White) }
            IconButton(onClick = onCreatePlaylist) { Icon(Icons.Outlined.Add, "Create", tint = Color.White, modifier = Modifier.size(28.dp)) }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = SpotifyTokens.Gutter),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(listOf("All", "Playlists", "Artists", "Albums", "Downloaded")) { chip ->
                val selected = activeFilter == chip
                Box(
                    Modifier
                        .clip(SpotifyTokens.PillShape)
                        .background(if (selected) SpotifyTokens.Green else SpotifyTokens.Card)
                        .pressScale(0.94f)
                        .clickable { activeFilter = chip }
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                ) {
                    Text(chip, color = if (selected) Color.Black else Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Row(
            Modifier.fillMaxWidth().padding(start = SpotifyTokens.Gutter, end = 6.dp, top = 8.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                Modifier.clip(RoundedCornerShape(4.dp)).clickable { sortAlpha = !sortAlpha }.padding(vertical = 6.dp, horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Outlined.SwapVert, "Sort", tint = Color.White, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (sortAlpha) "Alphabetical" else "Recents", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { gridMode = !gridMode }) {
                Icon(
                    if (gridMode) Icons.AutoMirrored.Rounded.FormatListBulleted else Icons.Outlined.GridView,
                    "Toggle layout",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 4.dp, bottom = bottomPadding + 24.dp),
        ) {
            if (gridMode) {
                items(entries.chunked(2), key = { "g_${it.first().id}" }) { pair ->
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = SpotifyTokens.Gutter, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        pair.forEach { entry ->
                            Column(Modifier.weight(1f).pressScale(0.95f).clickable { onOpenTarget(entry.target) }) {
                                LibraryTileArt(entry, Modifier.fillMaxWidth().aspectRatio(1f))
                                Spacer(Modifier.height(6.dp))
                                Text(entry.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(entry.subtitle, color = SpotifyTokens.TextSecondary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            } else {
                items(entries, key = { it.id }) { entry ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .pressScale(0.985f)
                            .clickable { onOpenTarget(entry.target) }
                            .padding(horizontal = SpotifyTokens.Gutter, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        LibraryTileArt(entry, Modifier.size(64.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(entry.title, color = Color.White, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (entry.pinned) {
                                    Icon(Icons.Rounded.PushPin, "Pinned", tint = SpotifyTokens.Green, modifier = Modifier.size(14.dp).padding(end = 3.dp))
                                }
                                Text(entry.subtitle, color = SpotifyTokens.TextSecondary, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
                item {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onSearchClick)
                            .padding(horizontal = SpotifyTokens.Gutter, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(64.dp).clip(CircleShape).background(SpotifyTokens.Card), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Add, null, tint = SpotifyTokens.TextSecondary, modifier = Modifier.size(28.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Text("Add artists", color = Color.White, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onCreatePlaylist)
                            .padding(horizontal = SpotifyTokens.Gutter, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(64.dp).clip(RoundedCornerShape(4.dp)).background(SpotifyTokens.Card), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Add, null, tint = SpotifyTokens.TextSecondary, modifier = Modifier.size(28.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Text("Create playlist", color = Color.White, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryTileArt(entry: LibraryTile, modifier: Modifier) {
    val shape = if (entry.isArtist) CircleShape else RoundedCornerShape(4.dp)
    if (entry.gradient != null && entry.icon != null) {
        Box(modifier.clip(shape).background(entry.gradient), contentAlignment = Alignment.Center) {
            Icon(entry.icon, null, tint = Color.White, modifier = Modifier.size(28.dp))
        }
    } else {
        SpotifyArtwork(entry.artworkUrl, cornerRadius = if (entry.isArtist) 999.dp else 4.dp, modifier = modifier)
    }
}
