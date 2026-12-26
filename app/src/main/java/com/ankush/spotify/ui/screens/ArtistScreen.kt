package com.ankush.spotify.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.ankush.spotify.model.ArtistPageData
import com.ankush.spotify.model.BrowseItem
import com.ankush.spotify.model.Song
import com.ankush.spotify.ui.components.ShimmerSongRows
import com.ankush.spotify.ui.components.SongListRow
import com.ankush.spotify.ui.components.SpotifyArtwork
import com.ankush.spotify.ui.components.pressScale
import com.ankush.spotify.ui.theme.SpotifyTokens

@Composable
fun ArtistScreen(
    data: ArtistPageData?,
    fallbackTitle: String,
    fallbackArt: String?,
    isLoading: Boolean,
    isFollowing: Boolean,
    currentSong: Song?,
    isPlaying: Boolean,
    downloadedIds: Set<String>,
    bottomPadding: Dp,
    onBack: () -> Unit,
    onToggleFollow: () -> Unit,
    onPlayTop: (List<Song>, Int, String) -> Unit,
    onSongMenu: (Song) -> Unit,
    onOpenAlbum: (BrowseItem) -> Unit,
) {
    val hero = data?.bannerUrl ?: data?.avatarUrl ?: fallbackArt
    val name = data?.item?.title ?: fallbackTitle
    val audience = data?.audienceText ?: "Artist"
    val songs = data?.topSongs.orEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(SpotifyTokens.Bg),
        contentPadding = PaddingValues(bottom = bottomPadding + 28.dp),
    ) {
        item(key = "artist-hero") {
            Box(Modifier.fillMaxWidth().height(320.dp)) {
                if (!hero.isNullOrBlank()) {
                    AsyncImage(
                        model = hero,
                        contentDescription = name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Box(Modifier.fillMaxSize().background(Color(0xFF282828)))
                }
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Black.copy(alpha = 0.35f),
                                0.55f to Color.Black.copy(alpha = 0.25f),
                                1f to SpotifyTokens.Bg,
                            ),
                        ),
                )
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(6.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f)),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = Color.White)
                }
                Text(
                    text = name,
                    color = Color.White,
                    fontSize = 36.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-1).sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = SpotifyTokens.Gutter, vertical = 14.dp),
                )
            }
        }

        item(key = "artist-controls") {
            Column(Modifier.padding(horizontal = SpotifyTokens.Gutter)) {
                Text(audience, color = SpotifyTokens.TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .clip(SpotifyTokens.PillShape)
                            .border(
                                1.dp,
                                if (isFollowing) SpotifyTokens.Green else SpotifyTokens.TextSecondary,
                                SpotifyTokens.PillShape,
                            )
                            .pressScale(0.94f)
                            .clickable(onClick = onToggleFollow)
                            .padding(horizontal = 18.dp, vertical = 7.dp),
                    ) {
                        Text(
                            if (isFollowing) "Following" else "Follow",
                            color = if (isFollowing) SpotifyTokens.Green else Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = { if (songs.isNotEmpty()) onPlayTop(songs.shuffled(), 0, name) }) {
                        Icon(Icons.Rounded.Shuffle, "Shuffle", tint = Color.White, modifier = Modifier.size(26.dp))
                    }
                    Spacer(Modifier.width(6.dp))
                    Box(
                        Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(SpotifyTokens.Green)
                            .pressScale(0.92f)
                            .clickable { if (songs.isNotEmpty()) onPlayTop(songs, 0, name) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.PlayArrow, "Play", tint = Color.Black, modifier = Modifier.size(34.dp))
                    }
                }
                Spacer(Modifier.height(18.dp))
                Text("Popular", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
            }
        }

        if (isLoading && songs.isEmpty()) {
            item { ShimmerSongRows(6) }
        } else {
            itemsIndexed(songs.take(10), key = { i, s -> "ap_${s.id}_$i" }) { idx, song ->
                SongListRow(
                    song = song,
                    isCurrent = currentSong?.id == song.id,
                    isPlaying = isPlaying,
                    isDownloaded = song.id in downloadedIds,
                    indexNumber = idx + 1,
                    onClick = { onPlayTop(songs, idx, name) },
                    onMenuClick = { onSongMenu(song) },
                )
            }
        }

        val related = data?.relatedItems.orEmpty()
        if (related.isNotEmpty()) {
            item(key = "artist-albums") {
                Column(Modifier.padding(top = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "Albums & releases",
                        color = Color.White,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = SpotifyTokens.Gutter),
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = SpotifyTokens.Gutter),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(related, key = { it.id }) { item ->
                            Column(
                                Modifier.width(142.dp).pressScale(0.95f).clickable { onOpenAlbum(item) },
                            ) {
                                SpotifyArtwork(item.artworkUrl, cornerRadius = 6.dp, modifier = Modifier.size(142.dp))
                                Spacer(Modifier.height(7.dp))
                                Text(item.title, color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(item.subtitle, color = SpotifyTokens.TextSecondary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }

        val bio = data?.bioText.orEmpty()
        if (bio.isNotBlank()) {
            item(key = "artist-about") {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = SpotifyTokens.Gutter, vertical = 22.dp)
                        .clip(SpotifyTokens.LyricsCardShape)
                        .background(SpotifyTokens.Sheet)
                        .padding(16.dp),
                ) {
                    Text("About", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Text(bio, color = SpotifyTokens.TextSecondary, fontSize = 13.5.sp, lineHeight = 19.sp)
                }
            }
        }
    }
}
