package com.ankush.spotify.model

import androidx.compose.runtime.Immutable

@Immutable
data class Song(
    val id: String,
    val title: String,
    val artist: String,
    val album: String = "",
    val artworkUrl: String? = null,
    val durationMs: Long = 0L,
    val localUri: String? = null,
    val sourceLabel: String = "YouTube Music",
    val isLocal: Boolean = false,
)

@Immutable
data class BrowseItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val artworkUrl: String? = null,
    val type: BrowseType,
    val url: String = "",
)

enum class BrowseType {
    PLAYLIST,
    ALBUM,
    ARTIST,
}

enum class ShelfStyle {
    SONGS,
    COLLECTIONS,
    ARTISTS,
}

@Immutable
data class HomeShelf(
    val title: String,
    val style: ShelfStyle = ShelfStyle.SONGS,
    val songs: List<Song> = emptyList(),
    val collections: List<BrowseItem> = emptyList(),
)

@Immutable
data class ArtistPageData(
    val item: BrowseItem,
    val bannerUrl: String? = null,
    val avatarUrl: String? = null,
    val audienceText: String = "Artist",
    val bioText: String = "",
    val topSongs: List<Song> = emptyList(),
    val relatedItems: List<BrowseItem> = emptyList(),
)

@Immutable
data class Playlist(
    val id: Long,
    val name: String,
    val description: String = "",
    val artworkUrl: String? = null,
    val songCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
)

@Immutable
data class LyricLine(
    val timeMs: Long,
    val text: String,
)

@Immutable
data class LyricsResult(
    val lines: List<LyricLine>,
    val synced: Boolean,
    val source: String = "LRCLIB",
)

enum class SearchFilter(val label: String) {
    ALL("All"),
    SONGS("Songs"),
    ALBUMS("Albums"),
    PLAYLISTS("Playlists"),
    ARTISTS("Artists"),
}

sealed class SearchResult {
    data class Track(val song: Song) : SearchResult()
    data class Collection(val item: BrowseItem) : SearchResult()
}

@Immutable
data class DownloadState(
    val songId: String,
    val progress: Float,
    val inProgress: Boolean,
    val error: String? = null,
)

@Immutable
data class EqBand(
    val index: Int,
    val centerFreqHz: Int,
    val levelMb: Int,
    val minMb: Int,
    val maxMb: Int,
)

enum class EqPreset(val label: String, val ratios: List<Float>) {
    FLAT("Flat", listOf(0f, 0f, 0f, 0f, 0f)),
    BASS_BOOST("Bass Boost", listOf(0.85f, 0.55f, 0.1f, 0.05f, 0.15f)),
    POP("Pop", listOf(-0.1f, 0.35f, 0.6f, 0.4f, -0.05f)),
    ROCK("Rock", listOf(0.55f, 0.25f, -0.15f, 0.3f, 0.6f)),
    HIP_HOP("Hip-Hop", listOf(0.78f, 0.4f, -0.1f, 0.2f, 0.35f)),
    VOCAL("Vocal", listOf(-0.2f, 0.15f, 0.68f, 0.45f, 0.05f)),
    JAZZ("Jazz", listOf(0.35f, 0.2f, -0.1f, 0.25f, 0.45f)),
    CUSTOM("Custom", listOf(0f, 0f, 0f, 0f, 0f)),
}

enum class AudioQuality(val label: String, val targetKbps: Int) {
    LOW("Low (64 kbps)", 64),
    NORMAL("Normal (128 kbps)", 128),
    HIGH("High (Best available)", 320),
}

enum class RepeatModeState {
    OFF,
    ALL,
    ONE,
}

enum class SleepTimerOption(val label: String, val minutes: Int) {
    OFF("Off", 0),
    M15("15 min", 15),
    M30("30 min", 30),
    M45("45 min", 45),
    M60("1 hour", 60),
    M90("1.5 hours", 90),
}

sealed class DetailTarget {
    data object LikedSongs : DetailTarget()
    data object Downloads : DetailTarget()
    data object LocalFiles : DetailTarget()
    data object History : DetailTarget()
    data class UserPlaylist(val playlistId: Long, val name: String) : DetailTarget()
    data class RemoteCollection(val item: BrowseItem) : DetailTarget()
}

enum class RootTab(val label: String) {
    HOME("Home"),
    SEARCH("Search"),
    LIBRARY("Your Library"),
    SETTINGS("Settings"),
}
