package com.music.bitchord.spotifyui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.DownloadForOffline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.music.bitchord.R
import com.music.bitchord.data.model.BrowseType
import com.music.bitchord.data.model.DetailPage
import com.music.bitchord.data.model.HEADER_ART_PX
import com.music.bitchord.data.model.ShelfItem
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.UiState
import com.music.bitchord.data.model.artworkAt

@Composable
fun SpotifyDetailScreen(
    page: DetailPage,
    currentSong: Song?,
    isPlaying: Boolean,
    likedIds: Set<String>,
    downloadedIds: Set<String>,
    isEditablePlaylist: Boolean,
    isLikedCollection: Boolean = false,
    isDownloadsCollection: Boolean = false,
    bottomPadding: Dp,
    onBack: () -> Unit,
    onPlayTrack: (songs: List<Song>, index: Int, shuffle: Boolean) -> Unit,
    onSongMenu: (Song, canRemove: Boolean) -> Unit,
    onToggleSaveLibrary: () -> Unit,
    onToggleSubscribeArtist: () -> Unit,
    onDownloadAll: (List<Song>) -> Unit,
    onRenamePlaylist: (() -> Unit)? = null,
    onDeletePlaylist: (() -> Unit)? = null,
    onOpenShelfItem: (ShelfItem) -> Unit,
) {
    val isArtist = page.type == BrowseType.ARTIST
    val isAlbum = page.type == BrowseType.ALBUM
    val songs = (page.songs as? UiState.Success)?.data.orEmpty()
    val tint = if (isLikedCollection) SpColors.LikedStart else rememberSpArtworkColor(page.thumbnailUrl, fallback = Color(0xFF282828))
    var expandPopular by remember(page.browseId) { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SpColors.Background),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = bottomPadding),
        ) {
            if (isArtist) {
                // Authentic Spotify Artist Hero Header
                item(key = "artist_hero") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(340.dp),
                    ) {
                        if (!page.thumbnailUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = page.thumbnailUrl.artworkAt(HEADER_ART_PX),
                                contentDescription = page.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Box(Modifier.fillMaxSize().background(tint))
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        0f to Color.Black.copy(alpha = 0.25f),
                                        0.55f to Color.Black.copy(alpha = 0.15f),
                                        1f to SpColors.Background,
                                    ),
                                ),
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                        ) {
                            Text(
                                text = page.title,
                                color = SpColors.White,
                                fontFamily = SpotifyMixTitleFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 38.sp,
                                lineHeight = 42.sp,
                                letterSpacing = (-1.2).sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val stats = listOfNotNull(page.monthlyListenerCount, page.subscriberCountText).firstOrNull()
                            if (!stats.isNullOrBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text(stats, color = SpColors.TextSecondary, fontFamily = SpotifyMixFamily, fontSize = 13.5.sp)
                            }
                        }
                    }
                }
            } else {
                // Authentic Spotify Playlist / Album Gradient Header
                item(key = "release_hero") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    0f to tint.copy(alpha = 0.90f),
                                    0.65f to tint.copy(alpha = 0.30f),
                                    1f to SpColors.Background,
                                ),
                            )
                            .statusBarsPadding()
                            .padding(top = 52.dp, start = 16.dp, end = 16.dp, bottom = 12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center,
                        ) {
                            when {
                                isLikedCollection -> Box(
                                    modifier = Modifier
                                        .size(216.dp)
                                        .shadow(20.dp, RoundedCornerShape(6.dp))
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Brush.linearGradient(listOf(SpColors.LikedStart, SpColors.LikedEnd, SpColors.LikedMint))),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Rounded.Favorite, contentDescription = null, tint = SpColors.White, modifier = Modifier.size(84.dp))
                                }
                                isDownloadsCollection -> Box(
                                    modifier = Modifier
                                        .size(216.dp)
                                        .shadow(20.dp, RoundedCornerShape(6.dp))
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color(0xFF006450)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Rounded.DownloadDone, contentDescription = null, tint = SpColors.Green, modifier = Modifier.size(84.dp))
                                }
                                else -> SpCoverArt(
                                    url = page.thumbnailUrl,
                                    contentDescription = page.title,
                                    sizePx = HEADER_ART_PX,
                                    cornerRadius = 6.dp,
                                    modifier = Modifier
                                        .size(216.dp)
                                        .shadow(20.dp, RoundedCornerShape(6.dp)),
                                )
                            }
                        }
                        Spacer(Modifier.height(22.dp))
                        Text(
                            text = page.title,
                            color = SpColors.White,
                            fontFamily = SpotifyMixTitleFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 25.sp,
                            letterSpacing = (-0.6).sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (page.subtitle.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = page.subtitle,
                                color = SpColors.TextSecondary,
                                fontFamily = SpotifyMixFamily,
                                fontWeight = FontWeight.Normal,
                                fontSize = 13.5.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (songs.isNotEmpty()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "${songs.size} songs",
                                color = SpColors.TextSecondary,
                                fontFamily = SpotifyMixFamily,
                                fontSize = 12.5.sp,
                            )
                        }
                    }
                }
            }

            // Action Controls Row (Left: Save / Follow / Download / Edit | Right: Shuffle + BIG Green Play)
            item(key = "actions") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (isArtist) {
                        val sub = page.subscription
                        if (sub != null) {
                            Box(
                                modifier = Modifier
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .border(
                                        1.dp,
                                        if (sub.subscribed) SpColors.Green else SpColors.White.copy(alpha = 0.6f),
                                        RoundedCornerShape(4.dp),
                                    )
                                    .clickable(onClick = onToggleSubscribeArtist)
                                    .padding(horizontal = 16.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = if (sub.subscribed) "Following" else "Follow",
                                    color = if (sub.subscribed) SpColors.Green else SpColors.White,
                                    fontFamily = SpotifyMixFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                )
                            }
                        }
                    } else {
                        if (page.library != null) {
                            IconButton(onClick = onToggleSaveLibrary) {
                                Icon(
                                    painter = painterResource(if (page.library!!.saved) R.drawable.sp_ic_added else R.drawable.sp_ic_add),
                                    contentDescription = "Save to Library",
                                    tint = if (page.library!!.saved) SpColors.Green else SpColors.TextSecondary,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                        }
                        if (songs.isNotEmpty() && !isDownloadsCollection) {
                            IconButton(onClick = { onDownloadAll(songs) }) {
                                Icon(
                                    painter = painterResource(R.drawable.sp_ic_download),
                                    contentDescription = "Download all",
                                    tint = SpColors.TextSecondary,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                        if (isEditablePlaylist && onRenamePlaylist != null) {
                            IconButton(onClick = onRenamePlaylist) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Rename", tint = SpColors.TextSecondary, modifier = Modifier.size(22.dp))
                            }
                        }
                        if (isEditablePlaylist && onDeletePlaylist != null) {
                            IconButton(onClick = onDeletePlaylist) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = SpColors.TextSecondary, modifier = Modifier.size(23.dp))
                            }
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    if (songs.isNotEmpty()) {
                        IconButton(onClick = { onPlayTrack(songs, 0, true) }) {
                            Icon(
                                painter = painterResource(R.drawable.sp_ic_player_shuffle),
                                contentDescription = "Shuffle play",
                                tint = SpColors.Green,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(SpColors.Green)
                                .clickable { onPlayTrack(songs, 0, false) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.sp_ic_play_triangle),
                                contentDescription = "Play",
                                tint = SpColors.Background,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                }
            }

            // Track List States
            when (page.songs) {
                is UiState.Loading -> item(key = "loading") {
                    Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = SpColors.Green, strokeWidth = 2.5.dp)
                    }
                }
                is UiState.Error -> item(key = "error") {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        Text((page.songs as UiState.Error).message, color = SpColors.TextSecondary, fontFamily = FigtreeFamily)
                    }
                }
                is UiState.Success -> {
                    val displayedSongs = if (isArtist && !expandPopular && songs.size > 5) songs.take(5) else songs
                    if (isArtist && displayedSongs.isNotEmpty()) {
                        item(key = "popular_hdr") {
                            Text(
                                text = "Popular",
                                color = SpColors.White,
                                fontFamily = FigtreeFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 19.sp,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            )
                        }
                    }
                    itemsIndexed(
                        items = displayedSongs,
                        key = { idx, song -> "${page.browseId}_${idx}_${song.setVideoId ?: song.videoId}" },
                    ) { index, song ->
                        SpotifyTrackRow(
                            song = song,
                            indexNumber = if (isAlbum || isArtist) index + 1 else null,
                            showArtwork = !isAlbum,
                            isCurrent = song.videoId == currentSong?.videoId,
                            isPlaying = isPlaying,
                            isLiked = song.videoId in likedIds,
                            isDownloaded = song.videoId in downloadedIds,
                            onClick = { onPlayTrack(songs, index, false) },
                            onMoreClick = { onSongMenu(song, isEditablePlaylist) },
                        )
                    }
                    if (isArtist && songs.size > 5) {
                        item(key = "see_more_pop") {
                            TextButton(
                                onClick = { expandPopular = !expandPopular },
                                modifier = Modifier.padding(horizontal = 12.dp),
                            ) {
                                Text(
                                    if (expandPopular) "Show less" else "See more",
                                    color = SpColors.TextSecondary,
                                    fontFamily = FigtreeFamily,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }

            // Artist Sections (Albums / Singles / Fans also like)
            items(page.sections, key = { "sec_${it.title}" }) { section ->
                Column(modifier = Modifier.padding(top = 22.dp)) {
                    Text(
                        text = section.title,
                        color = SpColors.White,
                        fontFamily = FigtreeFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        items(section.items) { item ->
                            SpotifyShelfCard(
                                item = item,
                                isArtist = item.browseId?.startsWith("UC") == true,
                                onClick = { onOpenShelfItem(item) },
                            )
                        }
                    }
                }
            }

            // Artist / Album About card
            if (!page.description.isNullOrBlank()) {
                item(key = "about") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 22.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF1A1A1A))
                            .padding(16.dp),
                    ) {
                        Text("About", color = SpColors.White, fontFamily = FigtreeFamily, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        Spacer(Modifier.height(8.dp))
                        Text(page.description!!, color = SpColors.TextSecondary, fontFamily = FigtreeFamily, fontSize = 13.5.sp, lineHeight = 19.sp)
                    }
                }
            }
        }

        // Fixed clean back arrow pinned at top-left
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .statusBarsPadding()
                .padding(start = 8.dp, top = 6.dp)
                .size(40.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.42f)),
        ) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = SpColors.White)
        }
    }
}
