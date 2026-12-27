package com.ankush.spotify.core.model

import kotlinx.serialization.Serializable

@Serializable
data class ArtistRef(
    val name: String,
    val browseId: String? = null,
)

@Serializable
data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val artistId: String? = null,
    val artists: List<ArtistRef> = emptyList(),
    val album: String? = null,
    val albumId: String? = null,
    val durationMs: Long = 0L,
    val artworkUrl: String? = null,
    val isExplicit: Boolean = false,
    val isVideo: Boolean = false,
    val setVideoId: String? = null,
    val localUri: String? = null,
    val addedAtMs: Long = 0L,
) {
    val displayArtwork: String?
        get() = artworkUrl?.let(::upgradeArtworkUrl)
}

fun upgradeArtworkUrl(url: String): String {
    if (url.contains("googleusercontent.com") || url.contains("ggpht.com")) {
        return url
            .replace(Regex("=w\\d+-h\\d+[^&]*"), "=w544-h544-l90-rj")
            .replace(Regex("=s\\d+[^&]*"), "=s544-c-k-c0x00ffffff-no-rj")
    }
    return url
}

enum class ItemKind {
    SONG,
    ALBUM,
    PLAYLIST,
    ARTIST,
    LOCAL_PLAYLIST,
    LIKED_SONGS,
    DOWNLOADS,
    HISTORY,
    SPOTIFY_PLAYLIST,
    SPOTIFY_LIKED,
}

data class BrowseCard(
    val id: String,
    val title: String,
    val subtitle: String,
    val artworkUrl: String?,
    val kind: ItemKind,
    val playlistId: String? = null,
    val trackCount: Int = 0,
    val owner: String? = null,
)

data class HomeChip(
    val title: String,
    val params: String,
)

data class HomeShelf(
    val title: String,
    val subtitle: String? = null,
    val cards: List<BrowseCard> = emptyList(),
    val tracks: List<Track> = emptyList(),
)

data class HomeFeed(
    val chips: List<HomeChip> = emptyList(),
    val shelves: List<HomeShelf> = emptyList(),
    val continuation: String? = null,
)

data class PlaylistDetail(
    val id: String,
    val title: String,
    val subtitle: String = "",
    val description: String = "",
    val artworkUrl: String? = null,
    val tracks: List<Track> = emptyList(),
    val kind: ItemKind = ItemKind.PLAYLIST,
    val isEditable: Boolean = false,
    val isSaved: Boolean = false,
    val remotePlaylistId: String? = null,
    val continuation: String? = null,
)

data class ArtistDetail(
    val id: String,
    val name: String,
    val description: String = "",
    val subscribers: String = "",
    val artworkUrl: String? = null,
    val isSubscribed: Boolean = false,
    val topTracks: List<Track> = emptyList(),
    val albums: List<BrowseCard> = emptyList(),
    val singles: List<BrowseCard> = emptyList(),
    val relatedArtists: List<BrowseCard> = emptyList(),
    val shufflePlaylistId: String? = null,
    val radioPlaylistId: String? = null,
)

enum class SearchFilter(val label: String, val params: String?) {
    ALL("All", null),
    SONGS("Songs", "EgWKAQIIAWoKEAkQBRAKEAMQBA%3D%3D"),
    ALBUMS("Albums", "EgWKAQIYAWoKEAkQBRAKEAMQBA%3D%3D"),
    ARTISTS("Artists", "EgWKAQIgAWoKEAkQBRAKEAMQBA%3D%3D"),
    PLAYLISTS("Playlists", "EgeKAQQoAEABagoQAxAEEAkQChAF"),
    VIDEOS("Videos", "EgWKAQIQAWoKEAkQBRAKEAMQBA%3D%3D"),
}

sealed interface SearchEntry {
    data class SongRow(val track: Track, val isTopResult: Boolean = false) : SearchEntry
    data class CardRow(val card: BrowseCard, val isTopResult: Boolean = false) : SearchEntry
}

data class AccountChannel(
    val name: String,
    val handle: String?,
    val avatarUrl: String?,
    val pageId: String?,
    val dataSyncId: String?,
    val authUser: String?,
    val isSelected: Boolean = false,
)

data class AccountProfile(
    val displayName: String,
    val handle: String? = null,
    val avatarUrl: String? = null,
    val isSignedIn: Boolean = false,
)

data class LyricLine(
    val timeMs: Long,
    val text: String,
)

data class LyricsData(
    val lines: List<LyricLine>,
    val isSynced: Boolean,
    val source: String,
)

enum class AudioQuality(val label: String, val maxKbps: Int) {
    LOW("Data Saver · 64 kbps", 64),
    NORMAL("Normal · 128 kbps", 128),
    HIGH("High · 160–256 kbps", 320),
    AUTO("Automatic", Int.MAX_VALUE),
}

enum class RepeatMode {
    OFF,
    ALL,
    ONE,
}

enum class LibrarySort(val label: String) {
    RECENTS("Recents"),
    ALPHABETICAL("Alphabetical"),
    CREATOR("Creator"),
}

data class SpotifyPlaylist(
    val id: String,
    val name: String,
    val owner: String?,
    val imageUrl: String?,
    val isLikedCollection: Boolean = false,
)

data class SpotifyTrack(
    val id: String,
    val title: String,
    val artist: String,
    val album: String? = null,
    val durationMs: Long = 0L,
    val imageUrl: String? = null,
)
