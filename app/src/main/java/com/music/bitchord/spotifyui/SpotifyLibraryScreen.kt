package com.music.bitchord.spotifyui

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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.bitchord.R
import com.music.bitchord.data.OfflinePlaylist
import com.music.bitchord.data.model.Account
import com.music.bitchord.data.model.BrowseType
import com.music.bitchord.data.model.CARD_ART_PX
import com.music.bitchord.data.model.LibraryPage
import com.music.bitchord.data.model.ROW_ART_PX
import com.music.bitchord.data.model.UiState
import com.music.bitchord.data.spotify.SPOTIFY_PAGE_PREFIX
import com.music.bitchord.data.spotify.SpotifyLibrary
import com.music.bitchord.data.spotify.SpotifyPlaylist

private enum class SpLibraryFilter(val label: String) {
    ALL("All"),
    PLAYLISTS("Playlists"),
    ARTISTS("Artists"),
    ALBUMS("Albums"),
    SPOTIFY("Spotify"),
    DOWNLOADED("Downloaded"),
}

private data class SpLibraryEntry(
    val id: String,
    val title: String,
    val subtitle: String,
    val thumbnailUrl: String?,
    val type: BrowseType,
    val pinned: Boolean = false,
    val specialKind: String? = null, // "liked", "downloads", "history"
)

@Composable
fun SpotifyLibraryScreen(
    account: Account?,
    signedIn: Boolean,
    spotifyToken: String,
    libraryState: UiState<LibraryPage>,
    offlinePlaylists: List<OfflinePlaylist>,
    downloadedCount: Int,
    historyCount: Int,
    bottomPadding: Dp,
    onOpenDrawer: () -> Unit,
    onJumpToSearch: () -> Unit,
    onCreatePlaylist: () -> Unit,
    onSignInYouTube: () -> Unit,
    onConnectSpotify: () -> Unit,
    onOpenDetail: (browseId: String, title: String, subtitle: String, art: String?, type: BrowseType) -> Unit,
    onOpenLikedSongs: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenHistory: () -> Unit,
) {
    var activeFilter by remember { mutableStateOf(SpLibraryFilter.ALL) }
    var sortAlpha by remember { mutableStateOf(false) }
    var gridMode by remember { mutableStateOf(false) }
    var showLibSearch by remember { mutableStateOf(false) }
    var libQuery by remember { mutableStateOf("") }

    var spotifyPlaylists by remember { mutableStateOf<List<SpotifyPlaylist>>(emptyList()) }
    var spotifyLoading by remember { mutableStateOf(false) }
    var spotifyError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(spotifyToken) {
        if (spotifyToken.isBlank()) {
            spotifyPlaylists = emptyList()
            spotifyError = null
            return@LaunchedEffect
        }
        spotifyLoading = true
        spotifyError = null
        runCatching { SpotifyLibrary.playlists() }
            .onSuccess { spotifyPlaylists = it }
            .onFailure { spotifyError = it.message ?: "Reconnect Spotify to refresh" }
        spotifyLoading = false
    }

    val libraryPage = (libraryState as? UiState.Success)?.data
    val entries = remember(libraryPage, offlinePlaylists, downloadedCount, historyCount, spotifyPlaylists, activeFilter, sortAlpha, libQuery) {
        val list = mutableListOf<SpLibraryEntry>()
        val likedCount = libraryPage?.likedSongs?.size ?: 0
        if (activeFilter == SpLibraryFilter.ALL || activeFilter == SpLibraryFilter.PLAYLISTS) {
            list += SpLibraryEntry(
                id = "sp:liked",
                title = "Liked Songs",
                subtitle = "Playlist • $likedCount songs",
                thumbnailUrl = null,
                type = BrowseType.PLAYLIST,
                pinned = true,
                specialKind = "liked",
            )
        }
        if (activeFilter == SpLibraryFilter.ALL || activeFilter == SpLibraryFilter.DOWNLOADED) {
            list += SpLibraryEntry(
                id = "local:downloads",
                title = "Downloads",
                subtitle = "Offline • $downloadedCount songs",
                thumbnailUrl = null,
                type = BrowseType.PLAYLIST,
                pinned = activeFilter == SpLibraryFilter.ALL,
                specialKind = "downloads",
            )
        }
        if (activeFilter == SpLibraryFilter.ALL) {
            list += SpLibraryEntry(
                id = "local:history",
                title = "Recents",
                subtitle = "History • $historyCount tracks",
                thumbnailUrl = null,
                type = BrowseType.PLAYLIST,
                specialKind = "history",
            )
        }

        // Spotify synced playlists
        if (activeFilter == SpLibraryFilter.ALL || activeFilter == SpLibraryFilter.SPOTIFY || activeFilter == SpLibraryFilter.PLAYLISTS) {
            spotifyPlaylists.forEach { pl ->
                list += SpLibraryEntry(
                    id = SPOTIFY_PAGE_PREFIX + pl.id,
                    title = pl.name,
                    subtitle = "Spotify${pl.owner?.let { " • $it" }.orEmpty()}",
                    thumbnailUrl = pl.imageUrl,
                    type = BrowseType.PLAYLIST,
                )
            }
        }

        // Device offline playlists
        if (activeFilter == SpLibraryFilter.ALL || activeFilter == SpLibraryFilter.PLAYLISTS || activeFilter == SpLibraryFilter.DOWNLOADED) {
            offlinePlaylists.filterNot { it.isLiked }.forEach { pl ->
                list += SpLibraryEntry(
                    id = pl.browseId,
                    title = pl.title,
                    subtitle = "Playlist • ${pl.songs.size} songs",
                    thumbnailUrl = pl.songs.firstOrNull()?.thumbnailUrl,
                    type = BrowseType.PLAYLIST,
                )
            }
        }

        // YouTube Music shelves
        libraryPage?.shelves.orEmpty().forEach { shelf ->
            val kind = when {
                shelf.title.contains("artist", ignoreCase = true) || shelf.title.contains("subscription", ignoreCase = true) -> BrowseType.ARTIST
                shelf.title.contains("album", ignoreCase = true) -> BrowseType.ALBUM
                else -> BrowseType.PLAYLIST
            }
            val matches = when (activeFilter) {
                SpLibraryFilter.ALL -> true
                SpLibraryFilter.PLAYLISTS -> kind == BrowseType.PLAYLIST
                SpLibraryFilter.ARTISTS -> kind == BrowseType.ARTIST
                SpLibraryFilter.ALBUMS -> kind == BrowseType.ALBUM
                SpLibraryFilter.SPOTIFY, SpLibraryFilter.DOWNLOADED -> false
            }
            if (matches) {
                shelf.items.forEach { item ->
                    val bId = item.browseId ?: return@forEach
                    if (list.none { it.id == bId }) {
                        list += SpLibraryEntry(
                            id = bId,
                            title = item.title,
                            subtitle = item.subtitle.ifBlank { kind.name.lowercase().replaceFirstChar(Char::uppercase) },
                            thumbnailUrl = item.thumbnailUrl,
                            type = kind,
                        )
                    }
                }
            }
        }

        val needle = libQuery.trim()
        val filtered = if (needle.isEmpty()) list else list.filter {
            it.title.contains(needle, ignoreCase = true) || it.subtitle.contains(needle, ignoreCase = true)
        }
        val pinned = filtered.filter { it.pinned }
        val rest = filtered.filterNot { it.pinned }
        pinned + (if (sortAlpha) rest.sortedBy { it.title.lowercase() } else rest)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SpColors.Background)
            .statusBarsPadding(),
    ) {
        // Header: Avatar + "Your Library" + Search + "+"
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SpProfileAvatar(account = account, onClick = onOpenDrawer, size = 32.dp)
            Spacer(Modifier.width(12.dp))
            Text(
                text = "Your Library",
                color = SpColors.White,
                fontFamily = SpotifyMixTitleFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 23.sp,
                letterSpacing = (-0.5).sp,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { showLibSearch = !showLibSearch; if (!showLibSearch) libQuery = "" }) {
                Icon(
                    painter = painterResource(R.drawable.sp_ic_search),
                    contentDescription = "Filter library",
                    tint = SpColors.White,
                    modifier = Modifier.size(21.dp),
                )
            }
            IconButton(onClick = onCreatePlaylist) {
                Icon(Icons.Rounded.Add, contentDescription = "Create playlist", tint = SpColors.White, modifier = Modifier.size(28.dp))
            }
        }

        if (showLibSearch) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .height(40.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF252525))
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(R.drawable.sp_ic_search),
                    contentDescription = null,
                    tint = Color(0xFF888888),
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(8.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (libQuery.isEmpty()) {
                        Text("Filter your library…", color = Color(0xFF888888), fontFamily = SpotifyMixFamily, fontSize = 14.sp)
                    }
                    BasicTextField(
                        value = libQuery,
                        onValueChange = { libQuery = it },
                        singleLine = true,
                        cursorBrush = SolidColor(SpColors.Green),
                        textStyle = TextStyle(color = SpColors.White, fontFamily = SpotifyMixFamily, fontSize = 14.sp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (libQuery.isNotEmpty()) {
                    IconButton(onClick = { libQuery = "" }, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = Color(0xFF888888), modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        // Filter pills
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(vertical = 8.dp),
        ) {
            items(SpLibraryFilter.entries.filter { it != SpLibraryFilter.ALL }) { pill ->
                val selected = activeFilter == pill
                SpFilterPill(
                    label = pill.label,
                    selected = selected,
                    onClick = { activeFilter = if (selected) SpLibraryFilter.ALL else pill },
                )
            }
        }

        // Sort + Grid toggle bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .clickable { sortAlpha = !sortAlpha }
                    .padding(vertical = 4.dp, horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.SwapVert, contentDescription = null, tint = SpColors.White, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (sortAlpha) "Alphabetical" else "Recents",
                    color = SpColors.White,
                    fontFamily = SpotifyMixFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                )
            }
            IconButton(onClick = { gridMode = !gridMode }, modifier = Modifier.size(32.dp)) {
                Icon(
                    painter = painterResource(if (gridMode) R.drawable.sp_ic_view_list else R.drawable.sp_ic_view_grid),
                    contentDescription = "Toggle layout",
                    tint = SpColors.White,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        // Compact connect banners if signed out
        if (!signedIn || spotifyToken.isBlank()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 8.dp),
            ) {
                if (!signedIn) {
                    item {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(SpColors.Card)
                                .clickable(onClick = onSignInYouTube)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                        ) {
                            Text("Sign in to YouTube Music", color = SpColors.Green, fontFamily = FigtreeFamily, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                        }
                    }
                }
                if (spotifyToken.isBlank()) {
                    item {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(SpColors.Card)
                                .clickable(onClick = onConnectSpotify)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                        ) {
                            Text("Connect Spotify", color = SpColors.Green, fontFamily = FigtreeFamily, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                        }
                    }
                }
            }
        }

        if (spotifyLoading && activeFilter == SpLibraryFilter.SPOTIFY) {
            Box(Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = SpColors.Green, strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
            }
        }
        if (spotifyError != null && activeFilter == SpLibraryFilter.SPOTIFY) {
            Text(
                text = spotifyError!!,
                color = SpColors.TextSecondary,
                fontFamily = FigtreeFamily,
                fontSize = 13.sp,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }

        val openEntry: (SpLibraryEntry) -> Unit = { entry ->
            when (entry.specialKind) {
                "liked" -> onOpenLikedSongs()
                "downloads" -> onOpenDownloads()
                "history" -> onOpenHistory()
                else -> onOpenDetail(entry.id, entry.title, entry.subtitle, entry.thumbnailUrl, entry.type)
            }
        }

        if (gridMode) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = bottomPadding),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                items(entries, key = { it.id }) { entry ->
                    Column(
                        modifier = Modifier.clickable { openEntry(entry) },
                        horizontalAlignment = if (entry.type == BrowseType.ARTIST) Alignment.CenterHorizontally else Alignment.Start,
                    ) {
                        SpLibraryArtwork(
                            entry = entry,
                            sizePx = CARD_ART_PX,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f),
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(entry.title, color = SpColors.White, fontFamily = FigtreeFamily, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(entry.subtitle, color = SpColors.TextSecondary, fontFamily = FigtreeFamily, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = bottomPadding),
            ) {
                items(entries, key = { it.id }) { entry ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { openEntry(entry) }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SpLibraryArtwork(
                            entry = entry,
                            sizePx = ROW_ART_PX,
                            modifier = Modifier.size(60.dp),
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.title,
                                color = SpColors.White,
                                fontFamily = FigtreeFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 15.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(2.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (entry.pinned) {
                                    Icon(
                                        Icons.Rounded.PushPin,
                                        contentDescription = "Pinned",
                                        tint = SpColors.Green,
                                        modifier = Modifier
                                            .size(13.dp)
                                            .padding(end = 3.dp),
                                    )
                                }
                                Text(
                                    text = entry.subtitle,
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
        }
    }
}

@Composable
private fun SpLibraryArtwork(
    entry: SpLibraryEntry,
    sizePx: Int,
    modifier: Modifier = Modifier,
) {
    when (entry.specialKind) {
        "liked" -> Box(
            modifier = modifier
                .clip(RoundedCornerShape(4.dp))
                .background(
                    Brush.linearGradient(
                        listOf(SpColors.LikedStart, SpColors.LikedEnd, SpColors.LikedMint),
                    ),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Favorite, contentDescription = null, tint = SpColors.White, modifier = Modifier.fillMaxSize(0.45f))
        }
        "downloads" -> Box(
            modifier = modifier
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xFF006450)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.DownloadDone, contentDescription = null, tint = SpColors.Green, modifier = Modifier.fillMaxSize(0.45f))
        }
        "history" -> Box(
            modifier = modifier
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xFF282828)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.History, contentDescription = null, tint = SpColors.White, modifier = Modifier.fillMaxSize(0.45f))
        }
        else -> SpCoverArt(
            url = entry.thumbnailUrl,
            contentDescription = entry.title,
            sizePx = sizePx,
            cornerRadius = 4.dp,
            circular = entry.type == BrowseType.ARTIST,
            modifier = modifier,
        )
    }
}
