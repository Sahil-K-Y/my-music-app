package com.ankush.spotify.data

import android.net.Uri
import android.util.LruCache
import com.ankush.spotify.model.ArtistPageData
import com.ankush.spotify.model.AudioQuality
import com.ankush.spotify.model.BrowseItem
import com.ankush.spotify.model.BrowseType
import com.ankush.spotify.model.HomeShelf
import com.ankush.spotify.model.SearchFilter
import com.ankush.spotify.model.SearchResult
import com.ankush.spotify.model.ShelfStyle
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
import kotlin.math.abs

data class ResolvedStream(
    val url: String,
    val mimeType: String,
    val durationMs: Long,
    val expiresAtMs: Long,
    val bitrateKbps: Int,
)

class YouTubeMusicEngine {

    private val streamCache = LruCache<String, ResolvedStream>(64)
    private val artistCache = LruCache<String, BrowseItem>(40)

    suspend fun loadHomeShelves(chip: String?): List<HomeShelf> = withContext(Dispatchers.IO) {
        coroutineScope {
            when (chip) {
                "Punjabi" -> listOf(
                    async { songShelf("Trending Punjabi Hits", "latest punjabi hit songs 2026") },
                    async { artistShelf("Popular Punjabi Artists", "punjabi singers") },
                    async { collectionShelf("Punjabi Mixes & Playlists", "punjabi hits playlist") },
                    async { songShelf("Diljit & Karan Aujla", "diljit dosanjh karan aujla songs") },
                    async { songShelf("Punjabi Chill & Romantic", "punjabi romantic chill songs") },
                )
                "Bollywood" -> listOf(
                    async { songShelf("Bollywood Top Hits", "latest bollywood songs 2026") },
                    async { artistShelf("Top Bollywood Artists", "bollywood singers") },
                    async { collectionShelf("Bollywood Playlists", "bollywood romantic playlist") },
                    async { songShelf("Romantic Melodies", "hindi romantic songs arijit singh") },
                    async { songShelf("90s & 2000s Gold", "old bollywood evergreen songs") },
                )
                "Chill" -> listOf(
                    async { songShelf("Late Night Lo-Fi", "hindi lofi chill beats songs") },
                    async { collectionShelf("Chill Mixes", "lofi chill playlist india") },
                    async { songShelf("Acoustic Unplugged", "unplugged acoustic songs india") },
                    async { songShelf("Focus & Study", "instrumental chill study music") },
                )
                "Workout" -> listOf(
                    async { songShelf("Gym Beast Mode", "workout gym motivation songs punjabi hindi") },
                    async { collectionShelf("Workout Playlists", "gym workout music playlist") },
                    async { songShelf("Desi Hip-Hop Pump", "desi hip hop energetic songs") },
                    async { songShelf("Global Energy", "english workout electronic hits") },
                )
                "Global" -> listOf(
                    async { songShelf("Global Top Hits", "top english pop hits 2026") },
                    async { artistShelf("Global Artists", "popular pop singers") },
                    async { collectionShelf("Today's Mixes", "top pop hits playlist") },
                    async { songShelf("Hip-Hop & Rap", "trending hip hop rap songs 2026") },
                )
                else -> listOf(
                    async { songShelf("Jump back in", "trending songs india 2026") },
                    async { collectionShelf("Your top mixes", "indian hits mix playlist") },
                    async { artistShelf("Popular artists", "top indian music artists") },
                    async { songShelf("Punjabi hits", "latest punjabi songs 2026") },
                    async { songShelf("Bollywood trending", "top bollywood romantic songs") },
                    async { songShelf("Desi Hip-Hop", "desi hip hop trending songs") },
                    async { songShelf("Global pop hits", "top english pop songs 2026") },
                )
            }.awaitAll().filter { it.songs.isNotEmpty() || it.collections.isNotEmpty() }
        }
    }

    private fun songShelf(title: String, query: String): HomeShelf {
        val songs = runCatching { searchSongsSync(query, 12) }.getOrDefault(emptyList())
        return HomeShelf(title = title, style = ShelfStyle.SONGS, songs = songs)
    }

    private fun collectionShelf(title: String, query: String): HomeShelf {
        val items = runCatching {
            val ext = ServiceList.YouTube.getSearchExtractor(
                query,
                listOf(YoutubeSearchQueryHandlerFactory.MUSIC_PLAYLISTS),
                "",
            )
            ext.fetchPage()
            mapSearchItems(ext.initialPage.items, SearchFilter.PLAYLISTS)
                .filterIsInstance<SearchResult.Collection>()
                .map { it.item }
                .distinctBy { it.id }
                .take(10)
        }.getOrDefault(emptyList())
        return HomeShelf(title = title, style = ShelfStyle.COLLECTIONS, collections = items)
    }

    private fun artistShelf(title: String, query: String): HomeShelf {
        val items = runCatching {
            val ext = ServiceList.YouTube.getSearchExtractor(
                query,
                listOf(YoutubeSearchQueryHandlerFactory.MUSIC_ARTISTS),
                "",
            )
            ext.fetchPage()
            mapSearchItems(ext.initialPage.items, SearchFilter.ARTISTS)
                .filterIsInstance<SearchResult.Collection>()
                .map { it.item }
                .distinctBy { it.id }
                .take(10)
        }.getOrDefault(emptyList())
        return HomeShelf(title = title, style = ShelfStyle.ARTISTS, collections = items)
    }

    suspend fun search(query: String, filter: SearchFilter): List<SearchResult> = withContext(Dispatchers.IO) {
        val q = query.trim()
        if (q.isEmpty()) return@withContext emptyList()
        val contentFilters = when (filter) {
            SearchFilter.SONGS -> listOf(YoutubeSearchQueryHandlerFactory.MUSIC_SONGS)
            SearchFilter.ALBUMS -> listOf(YoutubeSearchQueryHandlerFactory.MUSIC_ALBUMS)
            SearchFilter.PLAYLISTS -> listOf(YoutubeSearchQueryHandlerFactory.MUSIC_PLAYLISTS)
            SearchFilter.ARTISTS -> listOf(YoutubeSearchQueryHandlerFactory.MUSIC_ARTISTS)
            SearchFilter.ALL -> listOf(YoutubeSearchQueryHandlerFactory.ALL)
        }

        val items = runCatching {
            val extractor = ServiceList.YouTube.getSearchExtractor(q, contentFilters, "")
            extractor.fetchPage()
            extractor.initialPage.items
        }.getOrElse {
            runCatching {
                val extractor = ServiceList.YouTube.getSearchExtractor(
                    q,
                    listOf(YoutubeSearchQueryHandlerFactory.VIDEOS),
                    "",
                )
                extractor.fetchPage()
                extractor.initialPage.items
            }.getOrDefault(emptyList())
        }

        val mapped = mapSearchItems(items, filter)
        if (mapped.isNotEmpty() || filter != SearchFilter.ALL) return@withContext mapped

        // Fallback to songs if ALL returns empty
        searchSongsSync(q, 20).map { SearchResult.Track(it) }
    }

    private fun searchSongsSync(query: String, limit: Int = 15): List<Song> {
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

        if (mapped.size >= 4) return mapped.take(limit)

        val fallback = runCatching {
            val extractor = ServiceList.YouTube.getSearchExtractor(
                query,
                listOf(YoutubeSearchQueryHandlerFactory.VIDEOS),
                "",
            )
            extractor.fetchPage()
            extractor.initialPage.items
        }.getOrDefault(emptyList())

        return (mapped + mapSearchItems(fallback, SearchFilter.SONGS)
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

    suspend fun findArtistByName(name: String): BrowseItem? = withContext(Dispatchers.IO) {
        val clean = name.split(",", "&", "feat.", "ft.", " x ").firstOrNull()?.trim().orEmpty()
        if (clean.isBlank()) return@withContext null
        artistCache.get(clean.lowercase())?.let { return@withContext it }
        val found = runCatching {
            val ext = ServiceList.YouTube.getSearchExtractor(
                clean,
                listOf(YoutubeSearchQueryHandlerFactory.MUSIC_ARTISTS),
                "",
            )
            ext.fetchPage()
            mapSearchItems(ext.initialPage.items, SearchFilter.ARTISTS)
                .filterIsInstance<SearchResult.Collection>()
                .firstOrNull()?.item
        }.getOrNull()
        if (found != null) artistCache.put(clean.lowercase(), found)
        found
    }

    suspend fun loadArtistPage(item: BrowseItem): ArtistPageData = withContext(Dispatchers.IO) {
        val url = item.url.ifBlank { "https://www.youtube.com/channel/${item.id}" }
        runCatching {
            val info = ChannelInfo.getInfo(ServiceList.YouTube, url)
            val banner = info.banners.maxByOrNull { it.width }?.url
            val avatar = info.avatars.maxByOrNull { it.height }?.url ?: item.artworkUrl
            val subs = info.subscriberCount
            val audience = when {
                subs >= 1_000_000 -> "%.1fM monthly listeners".format(subs / 1_000_000.0)
                subs >= 1_000 -> "%,d subscribers".format(subs)
                else -> "Artist"
            }
            val topTracks = runCatching {
                val tab = info.tabs.firstOrNull()
                if (tab != null) {
                    val tabExt = ServiceList.YouTube.getChannelTabExtractor(tab)
                    tabExt.fetchPage()
                    tabExt.initialPage.items.filterIsInstance<StreamInfoItem>()
                        .mapNotNull { it.toSong(info.name ?: item.title) }
                        .take(15)
                } else emptyList()
            }.getOrDefault(emptyList())
                .ifEmpty { searchSongsSync("${item.title} popular songs", 15) }

            val relatedAlbums = runCatching {
                val ext = ServiceList.YouTube.getSearchExtractor(
                    item.title,
                    listOf(YoutubeSearchQueryHandlerFactory.MUSIC_ALBUMS),
                    "",
                )
                ext.fetchPage()
                mapSearchItems(ext.initialPage.items, SearchFilter.ALBUMS)
                    .filterIsInstance<SearchResult.Collection>()
                    .map { it.item }
                    .take(10)
            }.getOrDefault(emptyList())

            ArtistPageData(
                item = item.copy(artworkUrl = avatar),
                bannerUrl = banner ?: avatar,
                avatarUrl = avatar,
                audienceText = audience,
                bioText = info.description.orEmpty().trim().take(280),
                topSongs = topTracks,
                relatedItems = relatedAlbums,
            )
        }.getOrElse {
            ArtistPageData(
                item = item,
                bannerUrl = item.artworkUrl,
                avatarUrl = item.artworkUrl,
                audienceText = "Artist",
                topSongs = runCatching { searchSongsSync("${item.title} songs", 15) }.getOrDefault(emptyList()),
            )
        }
    }

    suspend fun loadCollectionSongs(item: BrowseItem): List<Song> = withContext(Dispatchers.IO) {
        if (item.type == BrowseType.ARTIST) {
            return@withContext loadArtistPage(item).topSongs
        }
        val targetUrl = item.url.ifBlank { "https://www.youtube.com/playlist?list=${item.id}" }
        runCatching {
            val info = PlaylistInfo.getInfo(ServiceList.YouTube, targetUrl)
            info.relatedItems.filterIsInstance<StreamInfoItem>()
                .mapNotNull { it.toSong(info.name ?: item.title) }
        }.getOrDefault(emptyList())
    }

    suspend fun getRelatedSongs(song: Song, limit: Int = 10): List<Song> = withContext(Dispatchers.IO) {
        val videoId = song.id
        if (videoId.isBlank() || song.isLocal) return@withContext emptyList()
        val related = runCatching {
            val info = StreamInfo.getInfo(ServiceList.YouTube, watchUrl(videoId))
            info.relatedItems.filterIsInstance<StreamInfoItem>()
                .mapNotNull { it.toSong("Radio") }
                .filter { it.id != videoId }
                .distinctBy { it.id }
                .take(limit)
        }.getOrDefault(emptyList())
        if (related.isNotEmpty()) return@withContext related
        runCatching { searchSongsSync("${song.artist} songs", limit).filter { it.id != videoId } }.getOrDefault(emptyList())
    }

    suspend fun resolveAudioStream(
        videoId: String,
        quality: AudioQuality = AudioQuality.HIGH,
    ): ResolvedStream = withContext(Dispatchers.IO) {
        val cacheKey = "$videoId:${quality.name}"
        val cached = streamCache.get(cacheKey)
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
        streamCache.put(cacheKey, resolved)
        resolved
    }

    private fun pickBestAudio(streams: List<AudioStream>, quality: AudioQuality): AudioStream? {
        if (streams.isEmpty()) return null
        val m4a = streams.filter { it.format?.mimeType?.contains("mp4", ignoreCase = true) == true }
        val pool = if (m4a.isNotEmpty()) m4a else streams
        return when (quality) {
            AudioQuality.LOW -> pool.minByOrNull { it.averageBitrate.takeIf { b -> b > 0 } ?: 9999 }
            AudioQuality.NORMAL -> pool.minByOrNull { abs((it.averageBitrate.takeIf { b -> b > 0 } ?: 128) - 128) }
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
                    if (filter == SearchFilter.ALL || filter == SearchFilter.PLAYLISTS || filter == SearchFilter.ALBUMS) {
                        val id = extractPlaylistId(item.url) ?: item.url
                        val art = item.thumbnails.maxByOrNull { it.height }?.url?.let(::upscaleThumb)
                        val isAlbum = filter == SearchFilter.ALBUMS
                        val countText = if (item.streamCount > 0) "${item.streamCount} tracks" else if (isAlbum) "Album" else "Playlist"
                        out += SearchResult.Collection(
                            BrowseItem(
                                id = id,
                                title = item.name ?: if (isAlbum) "Album" else "Playlist",
                                subtitle = listOfNotNull(
                                    if (isAlbum) "Album" else "Playlist",
                                    item.uploaderName?.takeIf { it.isNotBlank() },
                                    countText.takeIf { !it.equals("Playlist", true) && !it.equals("Album", true) },
                                ).joinToString(" • "),
                                artworkUrl = art,
                                type = if (isAlbum) BrowseType.ALBUM else BrowseType.PLAYLIST,
                                url = item.url,
                            ),
                        )
                    }
                }
                is ChannelInfoItem -> {
                    if (filter == SearchFilter.ALL || filter == SearchFilter.ARTISTS) {
                        val id = extractChannelId(item.url) ?: item.url
                        val art = item.thumbnails.maxByOrNull { it.height }?.url?.let(::upscaleThumb)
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

    suspend fun loadSongById(videoId: String): Song? = withContext(Dispatchers.IO) {
        runCatching {
            val info = StreamInfo.getInfo(ServiceList.YouTube, watchUrl(videoId))
            val thumb = info.thumbnails.maxByOrNull { it.height }?.url
                ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
            Song(
                id = videoId,
                title = (info.name ?: "Unknown Title").trim(),
                artist = (info.uploaderName ?: "Unknown Artist").removeSuffix(" - Topic").trim(),
                artworkUrl = upscaleThumb(thumb),
                durationMs = (info.duration.takeIf { it > 0 } ?: 0L) * 1000L,
                sourceLabel = "YouTube Link",
                isLocal = false,
            )
        }.getOrNull()
    }

    suspend fun loadPlaylistDetails(playlistId: String, rawUrl: String? = null): Pair<BrowseItem, List<Song>>? =
        withContext(Dispatchers.IO) {
            runCatching {
                val targetUrl = rawUrl?.takeIf { it.isNotBlank() }
                    ?: "https://www.youtube.com/playlist?list=$playlistId"
                val info = PlaylistInfo.getInfo(ServiceList.YouTube, targetUrl)
                val title = (info.name ?: "Imported Playlist").trim()
                val songs = info.relatedItems.filterIsInstance<StreamInfoItem>()
                    .mapNotNull { it.toSong(title) }
                val art = info.thumbnails.maxByOrNull { it.height }?.url?.let(::upscaleThumb)
                    ?: songs.firstOrNull()?.artworkUrl
                val item = BrowseItem(
                    id = playlistId,
                    title = title,
                    subtitle = listOfNotNull(
                        "Playlist",
                        info.uploaderName?.takeIf { it.isNotBlank() },
                        "${songs.size} songs",
                    ).joinToString(" • "),
                    artworkUrl = art,
                    type = BrowseType.PLAYLIST,
                    url = targetUrl,
                )
                item to songs
            }.getOrNull()
        }

    private fun extractExpiryMs(url: String): Long? {
        return runCatching {
            val exp = Uri.parse(url).getQueryParameter("expire")?.toLongOrNull() ?: return null
            exp * 1000L
        }.getOrNull()
    }

    sealed class ParsedYouTubeLink {
        data class Video(val videoId: String, val playlistId: String? = null, val url: String) : ParsedYouTubeLink()
        data class Playlist(val playlistId: String, val url: String) : ParsedYouTubeLink()
        data class Artist(val channelId: String, val url: String) : ParsedYouTubeLink()
    }

    companion object {
        private val URL_REGEX = Regex("""https?://[^\s<>"']+""", RegexOption.IGNORE_CASE)

        fun watchUrl(videoId: String): String = "https://www.youtube.com/watch?v=$videoId"

        fun isYouTubeUrl(raw: String?): Boolean = parseYouTubeLink(raw) != null

        fun parseYouTubeLink(raw: String?): ParsedYouTubeLink? {
            if (raw.isNullOrBlank()) return null
            val candidate = URL_REGEX.find(raw)?.value?.trimEnd('.', ',', ';', ')') ?: raw.trim()
            val normalized = if (candidate.startsWith("http://", true) || candidate.startsWith("https://", true)) {
                candidate
            } else if (candidate.contains("youtube.com", true) || candidate.contains("youtu.be", true)) {
                "https://$candidate"
            } else {
                return null
            }

            val uri = runCatching { Uri.parse(normalized) }.getOrNull() ?: return null
            val host = uri.host?.lowercase().orEmpty()
            if (!host.contains("youtube.com") && !host.contains("youtu.be")) return null

            val listId = uri.getQueryParameter("list")?.takeIf { it.isNotBlank() }
            val videoId = extractVideoId(normalized)
            val path = uri.path.orEmpty()

            return when {
                !videoId.isNullOrBlank() -> ParsedYouTubeLink.Video(videoId, listId, normalized)
                path.contains("/playlist") && !listId.isNullOrBlank() -> ParsedYouTubeLink.Playlist(listId, normalized)
                !listId.isNullOrBlank() -> ParsedYouTubeLink.Playlist(listId, "https://www.youtube.com/playlist?list=$listId")
                path.contains("/channel/") -> {
                    val cid = path.substringAfter("/channel/").substringBefore("/").takeIf { it.isNotBlank() } ?: return null
                    ParsedYouTubeLink.Artist(cid, normalized)
                }
                path.startsWith("/@") -> {
                    val handle = path.substringAfter("/").substringBefore("/").takeIf { it.isNotBlank() } ?: return null
                    ParsedYouTubeLink.Artist(handle, normalized)
                }
                else -> null
            }
        }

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
            val liveIdx = segs.indexOf("live")
            if (liveIdx >= 0 && liveIdx + 1 < segs.size) return segs[liveIdx + 1]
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
