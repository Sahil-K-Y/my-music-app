package com.ankush.spotify.data

import android.net.Uri
import android.util.LruCache
import com.ankush.spotify.model.AudioQuality
import com.ankush.spotify.model.BrowseItem
import com.ankush.spotify.model.BrowseType
import com.ankush.spotify.model.HomeShelf
import com.ankush.spotify.model.SearchFilter
import com.ankush.spotify.model.SearchResult
import com.ankush.spotify.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.InfoItem
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.channel.ChannelInfo
import org.schabi.newpipe.extractor.channel.ChannelInfoItem
import org.schabi.newpipe.extractor.playlist.PlaylistInfo
import org.schabi.newpipe.extractor.playlist.PlaylistInfoItem
import org.schabi.newpipe.extractor.services.youtube.linkHandler.YoutubeSearchQueryHandlerFactory
import org.schabi.newpipe.extractor.stream.AudioStream
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamInfoItem

data class ResolvedStream(
    val url: String,
    val mimeType: String,
    val durationMs: Long,
    val expiresAtMs: Long,
    val bitrateKbps: Int,
)

class YouTubeMusicEngine {

    private val streamCache = LruCache<String, ResolvedStream>(64)

    suspend fun loadHomeShelves(chip: String?): List<HomeShelf> = withContext(Dispatchers.IO) {
        val queries: List<Pair<String, String>> = when (chip) {
            "Punjabi" -> listOf(
                "Trending Punjabi Hits" to "latest punjabi hit songs 2026",
                "Diljit & Karan Aujla" to "diljit dosanjh karan aujla songs",
                "Punjabi Chill" to "punjabi romantic chill songs",
                "Bhangra Party" to "punjabi party dance songs",
            )
            "Bollywood" -> listOf(
                "Bollywood Hits" to "latest bollywood songs 2026",
                "Romantic Melodies" to "hindi romantic songs arijit singh",
                "90s & 2000s Gold" to "old bollywood evergreen songs",
                "Bollywood Party" to "bollywood dance party songs",
            )
            "Chill" -> listOf(
                "Late Night Lo-Fi" to "hindi lofi chill beats songs",
                "Acoustic Unplugged" to "unplugged acoustic songs india",
                "Focus & Study" to "instrumental chill study music",
            )
            "Workout" -> listOf(
                "Gym Beast Mode" to "workout gym motivation songs punjabi hindi",
                "High Energy Hip-Hop" to "desi hip hop energetic songs",
                "Global Pump" to "english workout electronic hits",
            )
            "Global" -> listOf(
                "Global Top Hits" to "top english pop hits 2026",
                "Hip-Hop & Rap" to "trending hip hop rap songs 2026",
                "Chill Pop" to "chill english pop acoustic songs",
            )
            else -> listOf(
                "Made For You" to "trending songs india 2026",
                "Punjabi Hits" to "latest punjabi songs 2026",
                "Bollywood Trending" to "top bollywood romantic songs",
                "Global Pop" to "top english pop songs 2026",
                "Desi Hip-Hop" to "desi hip hop trending songs",
            )
        }

        coroutineScope {
            queries.map { (title, query) ->
                async {
                    val songs = runCatching { searchSongsOnly(query, 12) }.getOrDefault(emptyList())
                    HomeShelf(title = title, songs = songs)
                }
            }.awaitAll().filter { it.songs.isNotEmpty() }
        }
    }

    suspend fun search(query: String, filter: SearchFilter): List<SearchResult> = withContext(Dispatchers.IO) {
        val q = query.trim()
        if (q.isEmpty()) return@withContext emptyList()
        val contentFilters = when (filter) {
            SearchFilter.SONGS -> listOf(YoutubeSearchQueryHandlerFactory.MUSIC_SONGS)
            SearchFilter.PLAYLISTS -> listOf(YoutubeSearchQueryHandlerFactory.MUSIC_PLAYLISTS)
            SearchFilter.ARTISTS -> listOf(YoutubeSearchQueryHandlerFactory.MUSIC_ARTISTS)
            SearchFilter.ALL -> listOf(YoutubeSearchQueryHandlerFactory.ALL)
        }

        val items = runCatching {
            val extractor = ServiceList.YouTube.getSearchExtractor(q, contentFilters, "")
            extractor.fetchPage()
            extractor.initialPage.items
        }.getOrElse {
            // Fallback to general YouTube search if music filter fails
            runCatching {
                val extractor = ServiceList.YouTube.getSearchExtractor(q, listOf(YoutubeSearchQueryHandlerFactory.VIDEOS), "")
                extractor.fetchPage()
                extractor.initialPage.items
            }.getOrDefault(emptyList())
        }

        mapSearchItems(items, filter)
    }

    suspend fun searchSongsOnly(query: String, limit: Int = 15): List<Song> = withContext(Dispatchers.IO) {
        val primary = runCatching {
            val extractor = ServiceList.YouTube.getSearchExtractor(
                query,
                listOf(YoutubeSearchQueryHandlerFactory.MUSIC_SONGS),
                "",
            )
            extractor.fetchPage()
            extractor.initialPage.items
        }.getOrDefault(emptyList())

        val mapped = mapSearchItems(primary, SearchFilter.SONGS)
            .filterIsInstance<SearchResult.Track>()
            .map { it.song }
            .distinctBy { it.id }

        if (mapped.size >= 4) return@withContext mapped.take(limit)

        val fallback = runCatching {
            val extractor = ServiceList.YouTube.getSearchExtractor(
                query,
                listOf(YoutubeSearchQueryHandlerFactory.VIDEOS),
                "",
            )
            extractor.fetchPage()
            extractor.initialPage.items
        }.getOrDefault(emptyList())

        (mapped + mapSearchItems(fallback, SearchFilter.SONGS)
            .filterIsInstance<SearchResult.Track>()
            .map { it.song })
            .distinctBy { it.id }
            .take(limit)
    }

    suspend fun getSuggestions(query: String): List<String> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()
        runCatching {
            ServiceList.YouTube.suggestionExtractor.suggestionList(query.trim()).take(8)
        }.getOrDefault(emptyList())
    }

    suspend fun loadCollectionSongs(item: BrowseItem): List<Song> = withContext(Dispatchers.IO) {
        val targetUrl = item.url.ifBlank {
            when (item.type) {
                BrowseType.ARTIST -> "https://www.youtube.com/channel/${item.id}"
                BrowseType.PLAYLIST, BrowseType.ALBUM -> "https://www.youtube.com/playlist?list=${item.id}"
            }
        }
        when (item.type) {
            BrowseType.ARTIST -> runCatching {
                val info = ChannelInfo.getInfo(ServiceList.YouTube, targetUrl)
                val tab = info.tabs.firstOrNull()
                if (tab != null) {
                    val tabExt = ServiceList.YouTube.getChannelTabExtractor(tab)
                    tabExt.fetchPage()
                    tabExt.initialPage.items.filterIsInstance<StreamInfoItem>()
                        .mapNotNull { it.toSong(item.title) }
                } else {
                    searchSongsOnly("${item.title} top songs", 20)
                }
            }.getOrElse {
                searchSongsOnly("${item.title} top songs", 20)
            }
            BrowseType.PLAYLIST, BrowseType.ALBUM -> runCatching {
                val info = PlaylistInfo.getInfo(ServiceList.YouTube, targetUrl)
                info.relatedItems.filterIsInstance<StreamInfoItem>()
                    .mapNotNull { it.toSong(info.name ?: item.title) }
            }.getOrDefault(emptyList())
        }
    }

    suspend fun getRelatedSongs(song: Song, limit: Int = 10): List<Song> = withContext(Dispatchers.IO) {
        val videoId = song.id
        if (videoId.isBlank() || song.isLocal) return@withContext emptyList()
        val related = runCatching {
            val info = StreamInfo.getInfo(ServiceList.YouTube, watchUrl(videoId))
            info.relatedItems.filterIsInstance<StreamInfoItem>()
                .mapNotNull { it.toSong("Up Next") }
                .filter { it.id != videoId }
                .distinctBy { it.id }
                .take(limit)
        }.getOrDefault(emptyList())
        if (related.isNotEmpty()) return@withContext related
        searchSongsOnly("${song.artist} songs", limit).filter { it.id != videoId }
    }

    suspend fun resolveAudioStream(
        videoId: String,
        quality: AudioQuality = AudioQuality.HIGH,
    ): ResolvedStream = withContext(Dispatchers.IO) {
        val cached = streamCache.get(videoId)
        if (cached != null && System.currentTimeMillis() < cached.expiresAtMs - 120_000L) {
            return@withContext cached
        }

        val info = StreamInfo.getInfo(ServiceList.YouTube, watchUrl(videoId))
        val audioStreams = info.audioStreams.filter { !it.content.isNullOrBlank() }
        val chosen = pickBestAudio(audioStreams, quality)
            ?: throw IllegalStateException("No playable audio stream found for $videoId")

        val streamUrl = chosen.content
        val expiryMs = extractExpiryMs(streamUrl) ?: (System.currentTimeMillis() + 3_600_000L)
        val mime = chosen.format?.mimeType ?: "audio/mp4"
        val durMs = (info.duration.takeIf { it > 0 } ?: 0L) * 1000L
        val resolved = ResolvedStream(
            url = streamUrl,
            mimeType = mime,
            durationMs = durMs,
            expiresAtMs = expiryMs,
            bitrateKbps = chosen.averageBitrate.coerceAtLeast(0),
        )
        streamCache.put(videoId, resolved)
        resolved
    }

    private fun pickBestAudio(streams: List<AudioStream>, quality: AudioQuality): AudioStream? {
        if (streams.isEmpty()) return null
        // Prefer M4A (AAC) for universal hardware decoding + fast seek, fall back to WEBM/Opus
        val m4a = streams.filter { it.format?.mimeType?.contains("mp4", ignoreCase = true) == true }
        val pool = if (m4a.isNotEmpty()) m4a else streams
        return when (quality) {
            AudioQuality.LOW -> pool.minByOrNull { it.averageBitrate.takeIf { b -> b > 0 } ?: 9999 }
            AudioQuality.NORMAL -> pool.minByOrNull { kotlin.math.abs((it.averageBitrate.takeIf { b -> b > 0 } ?: 128) - 128) }
            AudioQuality.HIGH -> pool.maxByOrNull { it.averageBitrate }
        } ?: streams.firstOrNull()
    }

    private fun mapSearchItems(items: List<InfoItem>, filter: SearchFilter): List<SearchResult> {
        val out = ArrayList<SearchResult>()
        for (item in items) {
            when (item) {
                is StreamInfoItem -> {
                    if (filter == SearchFilter.ALL || filter == SearchFilter.SONGS) {
                        item.toSong("Search")?.let { out += SearchResult.Track(it) }
                    }
                }
                is PlaylistInfoItem -> {
                    if (filter == SearchFilter.ALL || filter == SearchFilter.PLAYLISTS) {
                        val id = extractPlaylistId(item.url) ?: item.url
                        val art = item.thumbnails.maxByOrNull { it.height }?.url
                        val countText = if (item.streamCount > 0) "${item.streamCount} tracks" else "Playlist"
                        out += SearchResult.Collection(
                            BrowseItem(
                                id = id,
                                title = item.name ?: "Playlist",
                                subtitle = listOfNotNull(item.uploaderName?.takeIf { it.isNotBlank() }, countText).joinToString(" • "),
                                artworkUrl = art,
                                type = BrowseType.PLAYLIST,
                                url = item.url,
                            ),
                        )
                    }
                }
                is ChannelInfoItem -> {
                    if (filter == SearchFilter.ALL || filter == SearchFilter.ARTISTS) {
                        val id = extractChannelId(item.url) ?: item.url
                        val art = item.thumbnails.maxByOrNull { it.height }?.url
                        out += SearchResult.Collection(
                            BrowseItem(
                                id = id,
                                title = item.name ?: "Artist",
                                subtitle = "Artist",
                                artworkUrl = art,
                                type = BrowseType.ARTIST,
                                url = item.url,
                            ),
                        )
                    }
                }
            }
        }
        return out
    }

    private fun StreamInfoItem.toSong(sourceLabel: String): Song? {
        val vid = extractVideoId(url) ?: return null
        val thumb = thumbnails.maxByOrNull { it.height }?.url
            ?: "https://i.ytimg.com/vi/$vid/hqdefault.jpg"
        return Song(
            id = vid,
            title = (name ?: "Unknown Title").trim(),
            artist = (uploaderName ?: "Unknown Artist").removeSuffix(" - Topic").trim(),
            artworkUrl = upscaleThumb(thumb),
            durationMs = (duration.takeIf { it > 0 } ?: 0L) * 1000L,
            sourceLabel = sourceLabel,
            isLocal = false,
        )
    }

    private fun upscaleThumb(url: String): String {
        return url
            .replace("=w60-h60", "=w544-h544")
            .replace("=w120-h120", "=w544-h544")
            .replace("=w226-h226", "=w544-h544")
            .replace("=s60-", "=s544-")
            .replace("=s120-", "=s544-")
            .replace("=s176-", "=s544-")
    }

    private fun extractExpiryMs(url: String): Long? {
        return runCatching {
            val exp = Uri.parse(url).getQueryParameter("expire")?.toLongOrNull() ?: return null
            exp * 1000L
        }.getOrNull()
    }

    companion object {
        fun watchUrl(videoId: String): String = "https://www.youtube.com/watch?v=$videoId"

        fun extractVideoId(url: String?): String? {
            if (url.isNullOrBlank()) return null
            val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return null
            uri.getQueryParameter("v")?.takeIf { it.isNotBlank() }?.let { return it }
            if (uri.host?.contains("youtu.be") == true) {
                return uri.lastPathSegment?.takeIf { it.isNotBlank() }
            }
            val segs = uri.pathSegments
            val shortsIdx = segs.indexOf("shorts")
            if (shortsIdx >= 0 && shortsIdx + 1 < segs.size) return segs[shortsIdx + 1]
            return null
        }

        private fun extractPlaylistId(url: String?): String? {
            if (url.isNullOrBlank()) return null
            return runCatching { Uri.parse(url).getQueryParameter("list") }.getOrNull()
        }

        private fun extractChannelId(url: String?): String? {
            if (url.isNullOrBlank()) return null
            return runCatching { Uri.parse(url).lastPathSegment }.getOrNull()
        }
    }
}
