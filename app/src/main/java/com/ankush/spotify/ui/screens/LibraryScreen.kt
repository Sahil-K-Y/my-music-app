package com.ankush.spotify.ui.screens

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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Sync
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ankush.spotify.core.model.BrowseCard
import com.ankush.spotify.core.model.ItemKind
import com.ankush.spotify.core.model.LibrarySort
import com.ankush.spotify.core.spotify.SpotifySessionState
import com.ankush.spotify.core.ytmusic.YtSessionSnapshot
import com.ankush.spotify.ui.LibraryUiState
import com.ankush.spotify.ui.components.ArtworkImage
import com.ankush.spotify.ui.theme.SpColors

@Composable
fun LibraryScreen(
    state: LibraryUiState,
    ytState: YtSessionSnapshot,
    spState: SpotifySessionState,
    onOpenCard: (BrowseCard) -> Unit,
    onCreatePlaylist: () -> Unit,
    onCycleSort: () -> Unit,
    onSelectFilter: (String) -> Unit,
    onOpenYtLogin: () -> Unit,
    onSyncYt: () -> Unit,
    onOpenSpotifyLogin: () -> Unit,
    onSyncSpotify: () -> Unit,
    onOpenSettings: () -> Unit,
    bottomPadding: Dp,
) {
    val filters = listOf("All", "Playlists", "Spotify", "Artists", "Albums")

    val allItems = buildList {
        add(
            BrowseCard("liked", "Liked Songs", "Playlist • ${state.likedTracks.size} songs", null, ItemKind.LIKED_SONGS),
        )
        if (state.downloads.isNotEmpty()) {
            add(
                BrowseCard("downloads", "Downloads", "Offline • ${state.downloads.size} songs", null, ItemKind.DOWNLOADS),
            )
        }
        add(
            BrowseCard("history", "Recently Played", "Listening history", null, ItemKind.HISTORY),
        )
        addAll(state.localPlaylists)
        addAll(state.savedCards)
        state.spotifyPlaylists.forEach { sp ->
            add(
                BrowseCard(
                    id = sp.id,
                    title = sp.name,
                    subtitle = if (sp.isLikedCollection) "Spotify • Liked Songs" else "Spotify • ${sp.owner ?: "Playlist"}",
                    artworkUrl = sp.imageUrl,
                    kind = if (sp.isLikedCollection) ItemKind.SPOTIFY_LIKED else ItemKind.SPOTIFY_PLAYLIST,
                    owner = sp.owner,
                ),
            )
        }
    }

    val filtered = when (state.selectedFilter) {
        "Playlists" -> allItems.filter { it.kind == ItemKind.LOCAL_PLAYLIST || it.kind == ItemKind.PLAYLIST || it.kind == ItemKind.LIKED_SONGS || it.kind == ItemKind.DOWNLOADS }
        "Spotify" -> allItems.filter { it.kind == ItemKind.SPOTIFY_PLAYLIST || it.kind == ItemKind.SPOTIFY_LIKED }
        "Artists" -> allItems.filter { it.kind == ItemKind.ARTIST }
        "Albums" -> allItems.filter { it.kind == ItemKind.ALBUM }
        else -> allItems
    }

    val sorted = when (state.sort) {
        LibrarySort.ALPHABETICAL -> filtered.sortedBy { it.title.lowercase() }
        LibrarySort.CREATOR -> filtered.sortedBy { (it.owner ?: it.subtitle).lowercase() }
        LibrarySort.RECENTS -> filtered
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SpColors.Black)
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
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
                    Icon(Icons.Rounded.Person, null, tint = if (ytState.isSignedIn) Color.Black else SpColors.White, modifier = Modifier.size(20.dp))
                }
            }
            Spacer(Modifier.width(12.dp))
            Text("Your Library", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
            IconButton(onClick = onCreatePlaylist) {
                Icon(Icons.Rounded.Add, "Create playlist", tint = SpColors.White, modifier = Modifier.size(28.dp))
            }
        }

        // Compact dual account cards: YouTube Music + Spotify
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AccountStripCard(
                title = if (ytState.isSignedIn) (ytState.activeChannelName ?: ytState.displayName.ifBlank { "YT Music" }) else "YouTube Music",
                subtitle = if (ytState.isSignedIn) "${ytState.likedCount} likes • ${ytState.playlistCount} lists" else "Tap to sign in",
                connected = ytState.isSignedIn,
                busy = state.syncing,
                accent = Color(0xFFFF3D3D),
                modifier = Modifier.weight(1f),
                onClick = { if (ytState.isSignedIn) onSyncYt() else onOpenYtLogin() },
            )
            AccountStripCard(
                title = if (spState.isConnected) "Spotify Synced" else "Spotify Login",
                subtitle = if (spState.isConnected) "${spState.playlistCount} playlists + Likes" else "Browse & play ad-free",
                connected = spState.isConnected,
                busy = state.spotifyLoading,
                accent = SpColors.Green,
                modifier = Modifier.weight(1f),
                onClick = { if (spState.isConnected) onSyncSpotify() else onOpenSpotifyLogin() },
            )
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(filters) { f ->
                val active = state.selectedFilter == f
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (active) SpColors.Green else SpColors.Card)
                        .clickable { onSelectFilter(f) }
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                ) {
                    Text(f, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = if (active) Color.Black else SpColors.White)
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onCycleSort)
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.SwapVert, null, tint = SpColors.TextSecondary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(state.sort.label, color = SpColors.White, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = bottomPadding + 24.dp),
        ) {
            if (sorted.isEmpty()) {
                item {
                    Column(
                        Modifier.fillMaxWidth().padding(40.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(Icons.Rounded.LibraryMusic, null, tint = SpColors.TextMuted, modifier = Modifier.size(48.dp))
                        Spacer(Modifier.height(10.dp))
                        Text("Nothing here yet", style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (state.selectedFilter == "Spotify") "Connect Spotify above to see all your playlists & Liked Songs."
                            else "Sign in to YouTube Music or create a playlist.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
            items(sorted) { card ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenCard(card) }
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    when (card.kind) {
                        ItemKind.LIKED_SONGS -> Box(
                            Modifier
                                .size(58.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Brush.linearGradient(listOf(Color(0xFF450AF5), Color(0xFFC4EFD9)))),
                            contentAlignment = Alignment.Center,
                        ) { Icon(Icons.Rounded.Favorite, null, tint = Color.White, modifier = Modifier.size(26.dp)) }

                        ItemKind.DOWNLOADS -> Box(
                            Modifier
                                .size(58.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFF0A4D2E)),
                            contentAlignment = Alignment.Center,
                        ) { Icon(Icons.Rounded.DownloadDone, null, tint = SpColors.Green, modifier = Modifier.size(26.dp)) }

                        ItemKind.HISTORY -> Box(
                            Modifier
                                .size(58.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(SpColors.CardActive),
                            contentAlignment = Alignment.Center,
                        ) { Icon(Icons.Rounded.History, null, tint = SpColors.White, modifier = Modifier.size(26.dp)) }

                        else -> ArtworkImage(
                            card.artworkUrl,
                            Modifier.size(58.dp),
                            cornerRadius = if (card.kind == ItemKind.ARTIST) 29.dp else 4.dp,
                            isCircle = card.kind == ItemKind.ARTIST,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(card.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (card.kind == ItemKind.SPOTIFY_PLAYLIST || card.kind == ItemKind.SPOTIFY_LIKED) {
                                Box(Modifier.size(7.dp).background(SpColors.Green, CircleShape))
                                Spacer(Modifier.width(6.dp))
                            }
                            Text(card.subtitle, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AccountStripCard(
    title: String,
    subtitle: String,
    connected: Boolean,
    busy: Boolean,
    accent: Color,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(SpColors.Elevated)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(10.dp).background(if (connected) accent else SpColors.TextMuted, CircleShape))
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = SpColors.White, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, color = SpColors.TextSecondary, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (busy) {
            CircularProgressIndicator(Modifier.size(15.dp), strokeWidth = 1.8.dp, color = accent)
        } else if (connected) {
            Icon(Icons.Rounded.Sync, null, tint = SpColors.TextSecondary, modifier = Modifier.size(16.dp))
        }
    }
}
