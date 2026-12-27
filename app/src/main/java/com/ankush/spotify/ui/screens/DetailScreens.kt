package com.ankush.spotify.ui.screens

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.ankush.spotify.core.model.ArtistDetail
import com.ankush.spotify.core.model.BrowseCard
import com.ankush.spotify.core.model.ItemKind
import com.ankush.spotify.core.model.PlaylistDetail
import com.ankush.spotify.core.model.Track
import com.ankush.spotify.ui.components.ArtworkImage
import com.ankush.spotify.ui.components.TrackRow
import com.ankush.spotify.ui.components.rememberArtworkAccent
import com.ankush.spotify.ui.theme.SpColors

@Composable
fun PlaylistDetailScreen(
    detail: PlaylistDetail,
    loading: Boolean,
    error: String?,
    currentTrackId: String?,
    likedIds: Set<String>,
    downloadedIds: Set<String>,
    downloadingIds: Set<String>,
    onBack: () -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onShufflePlay: (List<Track>) -> Unit,
    onTrackMore: (Track) -> Unit,
    onToggleSave: () -> Unit,
    onRenameLocal: () -> Unit,
    onDeleteLocal: () -> Unit,
    onImportSpotify: () -> Unit,
    bottomPadding: Dp,
) {
    val accent = rememberArtworkAccent(
        detail.artworkUrl,
        when (detail.kind) {
            ItemKind.LIKED_SONGS -> Color(0xFF450AF5)
            ItemKind.DOWNLOADS -> Color(0xFF0A4D2E)
            else -> Color(0xFF2E2E2E)
        },
    )
    val isSpotify = detail.kind == ItemKind.SPOTIFY_PLAYLIST || detail.kind == ItemKind.SPOTIFY_LIKED

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SpColors.Black),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = bottomPadding + 28.dp),
        ) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(accent.copy(alpha = 0.78f), accent.copy(alpha = 0.25f), SpColors.Black),
                            ),
                        )
                        .statusBarsPadding()
                        .padding(bottom = 12.dp),
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.padding(start = 4.dp)) {
                        Icon(Icons.Rounded.ArrowBack, "Back", tint = SpColors.White)
                    }
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        when (detail.kind) {
                            ItemKind.LIKED_SONGS -> Box(
                                Modifier
                                    .size(216.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Brush.linearGradient(listOf(Color(0xFF450AF5), Color(0xFFC4EFD9)))),
                                contentAlignment = Alignment.Center,
                            ) { Icon(Icons.Rounded.Favorite, null, tint = Color.White, modifier = Modifier.size(84.dp)) }

                            ItemKind.DOWNLOADS -> Box(
                                Modifier
                                    .size(216.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF0A4D2E)),
                                contentAlignment = Alignment.Center,
                            ) { Icon(Icons.Rounded.DownloadDone, null, tint = SpColors.Green, modifier = Modifier.size(84.dp)) }

                            else -> ArtworkImage(detail.artworkUrl, Modifier.size(216.dp), cornerRadius = 8.dp)
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    Column(Modifier.padding(horizontal = 16.dp)) {
                        Text(detail.title, style = MaterialTheme.typography.headlineMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        if (detail.subtitle.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(detail.subtitle, style = MaterialTheme.typography.bodyMedium)
                        }
                        if (detail.description.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(detail.description, color = SpColors.TextSecondary, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (detail.kind == ItemKind.PLAYLIST || detail.kind == ItemKind.ALBUM) {
                            IconButton(onClick = onToggleSave) {
                                Icon(
                                    if (detail.isSaved) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    "Save",
                                    tint = if (detail.isSaved) SpColors.Green else SpColors.White,
                                )
                            }
                        }
                        if (detail.kind == ItemKind.LOCAL_PLAYLIST) {
                            IconButton(onClick = onRenameLocal) {
                                Icon(Icons.Rounded.Edit, "Rename", tint = SpColors.TextSecondary)
                            }
                            IconButton(onClick = onDeleteLocal) {
                                Icon(Icons.Rounded.DeleteOutline, "Delete", tint = SpColors.TextSecondary)
                            }
                        }
                        if (isSpotify && detail.tracks.isNotEmpty()) {
                            Button(
                                onClick = onImportSpotify,
                                colors = ButtonDefaults.buttonColors(containerColor = SpColors.CardActive, contentColor = SpColors.White),
                                shape = RoundedCornerShape(50),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Icon(Icons.Rounded.LibraryAdd, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Import", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        IconButton(onClick = { if (detail.tracks.isNotEmpty()) onShufflePlay(detail.tracks) }) {
                            Icon(Icons.Rounded.Shuffle, "Shuffle", tint = SpColors.Green, modifier = Modifier.size(26.dp))
                        }
                        Spacer(Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(SpColors.Green)
                                .clickable { if (detail.tracks.isNotEmpty()) onPlayTrack(detail.tracks.first(), detail.tracks) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.PlayArrow, "Play", tint = Color.Black, modifier = Modifier.size(34.dp))
                        }
                    }
                }
            }

            if (loading && detail.tracks.isEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = SpColors.Green)
                    }
                }
            } else if (error != null && detail.tracks.isEmpty()) {
                item {
                    Text(error, color = SpColors.Error, modifier = Modifier.padding(24.dp))
                }
            } else if (detail.tracks.isEmpty()) {
                item {
                    Text("No songs yet", color = SpColors.TextSecondary, modifier = Modifier.padding(24.dp))
                }
            } else {
                itemsIndexed(detail.tracks) { index, track ->
                    TrackRow(
                        track = track,
                        isCurrent = track.id == currentTrackId,
                        isLiked = track.id in likedIds,
                        isDownloaded = track.id in downloadedIds,
                        isDownloading = track.id in downloadingIds,
                        onClick = { onPlayTrack(track, detail.tracks) },
                        onMore = { onTrackMore(track) },
                        indexLabel = if (detail.kind == ItemKind.ALBUM) "${index + 1}" else null,
                    )
                }
            }
        }
    }
}

@Composable
fun ArtistDetailScreen(
    artist: ArtistDetail,
    loading: Boolean,
    currentTrackId: String?,
    likedIds: Set<String>,
    downloadedIds: Set<String>,
    downloadingIds: Set<String>,
    onBack: () -> Unit,
    onToggleFollow: () -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onOpenCard: (BrowseCard) -> Unit,
    onTrackMore: (Track) -> Unit,
    bottomPadding: Dp,
) {
    val accent = rememberArtworkAccent(artist.artworkUrl, Color(0xFF282828))
    Box(Modifier.fillMaxSize().background(SpColors.Black)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = bottomPadding + 28.dp),
        ) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp),
                ) {
                    ArtworkImage(artist.artworkUrl, Modifier.fillMaxSize(), cornerRadius = 0.dp)
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0x55000000), Color.Transparent, accent.copy(alpha = 0.45f), SpColors.Black),
                                ),
                            ),
                    )
                    IconButton(onClick = onBack, modifier = Modifier.statusBarsPadding().padding(4.dp)) {
                        Icon(Icons.Rounded.ArrowBack, "Back", tint = Color.White)
                    }
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(16.dp),
                    ) {
                        Text(artist.name, style = MaterialTheme.typography.displaySmall, maxLines = 2)
                        if (artist.subscribers.isNotBlank()) {
                            Text(artist.subscribers, color = SpColors.TextSecondary, fontSize = 13.sp)
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = onToggleFollow,
                        shape = RoundedCornerShape(50),
                    ) {
                        Text(
                            if (artist.isSubscribed) "Following" else "Follow",
                            color = if (artist.isSubscribed) SpColors.Green else SpColors.White,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(SpColors.Green)
                            .clickable {
                                if (artist.topTracks.isNotEmpty()) onPlayTrack(artist.topTracks.first(), artist.topTracks)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.PlayArrow, "Play", tint = Color.Black, modifier = Modifier.size(32.dp))
                    }
                }
            }

            if (loading && artist.topTracks.isEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = SpColors.Green)
                    }
                }
            }

            if (artist.topTracks.isNotEmpty()) {
                item {
                    Text("Popular", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                }
                itemsIndexed(artist.topTracks.take(10)) { idx, track ->
                    TrackRow(
                        track = track,
                        isCurrent = track.id == currentTrackId,
                        isLiked = track.id in likedIds,
                        isDownloaded = track.id in downloadedIds,
                        isDownloading = track.id in downloadingIds,
                        onClick = { onPlayTrack(track, artist.topTracks) },
                        onMore = { onTrackMore(track) },
                        indexLabel = "${idx + 1}",
                    )
                }
            }

            if (artist.albums.isNotEmpty()) {
                item { ArtistShelf("Albums", artist.albums, onOpenCard) }
            }
            if (artist.singles.isNotEmpty()) {
                item { ArtistShelf("Singles & EPs", artist.singles, onOpenCard) }
            }
            if (artist.relatedArtists.isNotEmpty()) {
                item { ArtistShelf("Fans also like", artist.relatedArtists, onOpenCard) }
            }
        }
    }
}

@Composable
private fun ArtistShelf(title: String, cards: List<BrowseCard>, onOpen: (BrowseCard) -> Unit) {
    Column(Modifier.padding(top = 20.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(cards) { c ->
                Column(Modifier.width(140.dp).clickable { onOpen(c) }) {
                    ArtworkImage(
                        c.artworkUrl,
                        Modifier.fillMaxWidth().aspectRatio(1f),
                        cornerRadius = if (c.kind == ItemKind.ARTIST) 70.dp else 6.dp,
                        isCircle = c.kind == ItemKind.ARTIST,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(c.title, color = SpColors.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (c.subtitle.isNotBlank()) {
                        Text(c.subtitle, color = SpColors.TextSecondary, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}
