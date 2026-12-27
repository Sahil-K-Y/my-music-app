package com.ankush.spotify.core.ytmusic

import com.ankush.spotify.core.model.AccountChannel
import com.ankush.spotify.core.model.AccountProfile
import com.ankush.spotify.core.model.ArtistDetail
import com.ankush.spotify.core.model.ArtistRef
import com.ankush.spotify.core.model.BrowseCard
import com.ankush.spotify.core.model.HomeChip
import com.ankush.spotify.core.model.HomeFeed
import com.ankush.spotify.core.model.HomeShelf
import com.ankush.spotify.core.model.ItemKind
import com.ankush.spotify.core.model.LyricLine
import com.ankush.spotify.core.model.LyricsData
import com.ankush.spotify.core.model.PlaylistDetail
import com.ankush.spotify.core.model.SearchEntry
import com.ankush.spotify.core.model.Track
import com.ankush.spotify.core.model.upgradeArtworkUrl
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.longOrNull
import java.util.Locale

/**
 * Parses YouTube Music InnerTube JSON payloads into domain models using
 * resilient renderer scans so minor YouTube layout shifts don't break lists.
 */
object YtMusicParsers {

    fun parseAccountProfile(root: JsonObject): AccountProfile? {
        val header = findObjects(root, "activeAccountHeaderRenderer").firstOrNull() ?: return null
        val name = header["accountName"]?.runsText()?.takeIf { it.isNotBlank() } ?: return null
        val handle = header["channelHandle"]?.runsText()?.takeIf { it.isNotBlank() }
            ?: header["email"]?.runsText()?.takeIf { it.isNotBlank() }
        val avatar = header["accountPhoto"]?.bestThumbnail()
        return AccountProfile(displayName = name, handle = handle, avatarUrl = avatar, isSignedIn = true)
    }

    fun parseAccountsList(root: JsonObject, currentPageId: String?): List<AccountChannel> {
        val items = findObjects(root, "accountItem")
        return items.mapNotNull { item ->
            val name = item["accountName"]?.runsText()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val handle = item["channelHandle"]?.runsText()?.takeIf { it.isNotBlank() }
                ?: item["accountByline"]?.runsText()?.takeIf { it.isNotBlank() }
            val avatar = item["accountPhoto"]?.bestThumbnail()
            val tokens = item["serviceEndpoint"]?.obj("selectActiveIdentityEndpoint")
                ?.get("supportedTokens") as? JsonArray
            val pageId = tokens?.firstNotNullOfOrNull {
                (it as? JsonObject)?.obj("pageIdToken")?.str("pageId")
            }
            val dataSyncId = tokens?.firstNotNullOfOrNull {
                (it as? JsonObject)?.obj("datasyncIdToken")?.str("datasyncIdToken")
            }?.let(::normalizeDataSyncId)
            val isSelected = item["isSelected"]?.let { (it as? JsonPrimitive)?.booleanOrNull }
                ?: (pageId != null && pageId == currentPageId)
            AccountChannel(
                name = name,
                handle = handle,
                avatarUrl = avatar,
                pageId = pageId,
                dataSyncId = dataSyncId,
                authUser = null,
                isSelected = isSelected,
            )
        }
    }

    fun parseHomeFeed(root: JsonObject): HomeFeed {
        val chips = findObjects(root, "chipCloudChipRenderer").mapNotNull { chip ->
            val title = chip["text"]?.runsText()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val params = chip["navigationEndpoint"]?.obj("browseEndpoint")?.str("params")
                ?: return@mapNotNull null
            HomeChip(title = title, params = params)
        }.distinctBy { it.title }

        val shelves = findObjects(root, "musicCarouselShelfRenderer").mapNotNull { shelf ->
            val title = shelf["header"]?.obj("musicCarouselShelfBasicHeaderRenderer")
                ?.get("title")?.runsText()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val subtitle = shelf["header"]?.obj("musicCarouselShelfBasicHeaderRenderer")
                ?.get("strapline")?.runsText()?.takeIf { it.isNotBlank() }
            val contents = shelf["contents"] as? JsonArray ?: return@mapNotNull null

            val cards = mutableListOf<BrowseCard>()
            val tracks = mutableListOf<Track>()
            for (el in contents) {
                val obj = el as? JsonObject ?: continue
                obj.obj("musicTwoRowItemRenderer")?.let { row ->
                    parseTwoRowCard(row)?.let { card ->
                        if (card.kind == ItemKind.SONG) {
                            tracks += Track(
                                id = card.id,
                                title = card.title,
                                artist = card.subtitle.substringBefore(" • ").ifBlank { "YouTube Music" },
                                artworkUrl = card.artworkUrl,
                            )
                        } else {
                            cards += card
                        }
                    }
                }
                obj.obj("musicResponsiveListItemRenderer")?.let { row ->
                    parseListTrack(row)?.let { tracks += it }
                }
            }
            if (cards.isEmpty() && tracks.isEmpty()) null
            else HomeShelf(title = title, subtitle = subtitle, cards = cards, tracks = tracks)
        }
        return HomeFeed(chips = chips, shelves = shelves, continuation = findContinuation(root))
    }

    fun parseSearchSuggestions(root: JsonObject): List<String> =
        findObjects(root, "searchSuggestionRenderer")
            .mapNotNull { it["suggestion"]?.runsText()?.takeIf { s -> s.isNotBlank() } }
            .distinct()
            .take(8)

    fun parseSearch(root: JsonObject, includeVideos: Boolean): Pair<List<SearchEntry>, String?> {
        val out = mutableListOf<SearchEntry>()
        val seen = HashSet<String>()

        if (!includeVideos) {
            findObjects(root, "musicCardShelfRenderer").forEach { card ->
                parseCardShelfSong(card)?.takeIf { !it.isVideo && seen.add("v:${it.id}") }?.let {
                    out += SearchEntry.SongRow(it, isTopResult = true)
                } ?: parseCardShelfBrowse(card)?.takeIf { seen.add("b:${it.id}") }?.let {
                    out += SearchEntry.CardRow(it, isTopResult = true)
                }
            }
        }

        findObjects(root, "musicResponsiveListItemRenderer").forEach { row ->
            val browse = parseListCard(row, null)
            if (browse != null) {
                if (seen.add("b:${browse.id}")) out += SearchEntry.CardRow(browse)
            } else {
                parseListTrack(row)?.let { track ->
                    val accept = if (includeVideos) true else !track.isVideo || out.isEmpty()
                    if (accept && seen.add("v:${track.id}")) {
                        out += SearchEntry.SongRow(track)
                    }
                }
            }
        }
        return out to findContinuation(root)
    }

    fun parsePlaylistDetail(root: JsonObject, browseId: String, kind: ItemKind): PlaylistDetail {
        val header = findObjects(root, "musicResponsiveHeaderRenderer").firstOrNull()
            ?: findObjects(root, "musicDetailHeaderRenderer").firstOrNull()
            ?: findObjects(root, "musicEditablePlaylistDetailHeaderRenderer").firstOrNull()?.obj("header")
                ?.obj("musicDetailHeaderRenderer")

        val title = header?.get("title")?.runsText()?.takeIf { it.isNotBlank() } ?: "Playlist"
        val subtitle = header?.get("subtitle")?.runsText().orEmpty()
        val description = header?.get("description")?.runsText()
            ?: header?.get("description")?.obj("musicDescriptionShelfRenderer")?.get("description")?.runsText()
            .orEmpty()
        val artwork = header?.get("thumbnail")?.bestThumbnail()
        val editable = findObjects(root, "musicEditablePlaylistDetailHeaderRenderer").isNotEmpty()
        val (tracks, cont) = parseTracksAndContinuation(root)
        val albumArt = if (artwork == null) tracks.firstOrNull()?.displayArtwork else artwork
        val finalTracks = if (kind == ItemKind.ALBUM && albumArt != null) {
            tracks.map { if (it.artworkUrl.isNullOrBlank()) it.copy(artworkUrl = albumArt) else it }
        } else tracks

        return PlaylistDetail(
            id = browseId,
            title = title,
            subtitle = subtitle,
            description = description,
            artworkUrl = albumArt,
            tracks = finalTracks,
            kind = kind,
            isEditable = editable,
            remotePlaylistId = browseId.removePrefix("VL").takeIf { it.isNotBlank() },
            continuation = cont,
        )
    }

    fun parseArtistDetail(root: JsonObject, channelId: String): ArtistDetail {
        val header = findObjects(root, "musicImmersiveHeaderRenderer").firstOrNull()
            ?: findObjects(root, "musicVisualHeaderRenderer").firstOrNull()
        val name = header?.get("title")?.runsText()?.takeIf { it.isNotBlank() } ?: "Artist"
        val desc = header?.get("description")?.runsText().orEmpty()
        val subs = header?.get("subscriptionButton")?.obj("subscribeButtonRenderer")
            ?.get("subscriberCountText")?.runsText()
            ?: header?.get("subscriptionButton")?.obj("subscribeButtonRenderer")
                ?.get("longSubscriberCountText")?.runsText().orEmpty()
        val isSubscribed = header?.get("subscriptionButton")?.obj("subscribeButtonRenderer")
            ?.get("subscribed")?.let { (it as? JsonPrimitive)?.booleanOrNull } ?: false
        val art = header?.get("thumbnail")?.bestThumbnail()
            ?: header?.get("foregroundThumbnail")?.bestThumbnail()

        val shufflePlaylistId = header?.get("startRadioButton")?.obj("buttonRenderer")
            ?.obj("navigationEndpoint")?.obj("watchEndpoint")?.str("playlistId")
            ?: header?.get("playButton")?.obj("buttonRenderer")
                ?.obj("navigationEndpoint")?.obj("watchEndpoint")?.str("playlistId")

        val topTracks = mutableListOf<Track>()
        val albums = mutableListOf<BrowseCard>()
        val singles = mutableListOf<BrowseCard>()
        val related = mutableListOf<BrowseCard>()

        findObjects(root, "musicShelfRenderer").forEach { shelf ->
            val rows = (shelf["contents"] as? JsonArray).orEmpty()
            rows.forEach { el ->
                (el as? JsonObject)?.obj("musicResponsiveListItemRenderer")?.let { row ->
                    parseListTrack(row)?.let { topTracks += it }
                }
            }
        }

        findObjects(root, "musicCarouselShelfRenderer").forEach { shelf ->
            val shelfTitle = shelf["header"]?.obj("musicCarouselShelfBasicHeaderRenderer")
                ?.get("title")?.runsText().orEmpty().lowercase(Locale.ROOT)
            val cards = (shelf["contents"] as? JsonArray).orEmpty().mapNotNull { el ->
                (el as? JsonObject)?.obj("musicTwoRowItemRenderer")?.let(::parseTwoRowCard)
            }
            when {
                "single" in shelfTitle -> singles += cards
                "album" in shelfTitle -> albums += cards
                "fan" in shelfTitle || "similar" in shelfTitle || "like" in shelfTitle -> related += cards
                cards.any { it.kind == ItemKind.ALBUM } -> albums += cards
                cards.any { it.kind == ItemKind.ARTIST } -> related += cards
            }
        }

        return ArtistDetail(
            id = channelId,
            name = name,
            description = desc,
            subscribers = subs,
            artworkUrl = art,
            isSubscribed = isSubscribed,
            topTracks = topTracks.distinctBy { it.id },
            albums = albums.distinctBy { it.id },
            singles = singles.distinctBy { it.id },
            relatedArtists = related.distinctBy { it.id },
            shufflePlaylistId = shufflePlaylistId,
        )
    }

    fun parseTracksAndContinuation(root: JsonObject): Pair<List<Track>, String?> {
        val tracks = findObjects(root, "musicResponsiveListItemRenderer")
            .mapNotNull(::parseListTrack)
            .distinctBy { it.setVideoId ?: it.id }
        return tracks to findContinuation(root)
    }

    fun parseCardsAndContinuation(root: JsonObject, fallbackKind: ItemKind): Pair<List<BrowseCard>, String?> {
        val fromTwoRow = findObjects(root, "musicTwoRowItemRenderer")
            .mapNotNull(::parseTwoRowCard)
            .filter { it.kind == fallbackKind || it.id.startsWith("VL") || it.id.startsWith("MPRE") || it.id.startsWith("UC") }
        val fromList = findObjects(root, "musicResponsiveListItemRenderer")
            .mapNotNull { parseListCard(it, fallbackKind) }
        val combined = (fromTwoRow + fromList).distinctBy { it.id }
        return combined to findContinuation(root)
    }

    fun parseWatchQueue(root: JsonObject): List<Track> =
        findObjects(root, "playlistPanelVideoRenderer").mapNotNull { row ->
            val videoId = row.str("videoId")?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val title = row["title"]?.runsText()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val byline = row["shortBylineText"]?.runsText().orEmpty()
                .ifBlank { row["longBylineText"]?.runsText().orEmpty() }
            val parts = byline.split(" • ").map { it.trim() }.filter { it.isNotEmpty() }
            val artist = parts.firstOrNull().orEmpty().ifBlank { "Unknown artist" }
            val durationMs = parseDurationMs(row["lengthText"]?.runsText())
            val artistId = findFirstBrowseId(row["shortBylineText"], "UC")
            Track(
                id = videoId,
                title = title,
                artist = artist,
                artistId = artistId,
                durationMs = durationMs,
                artworkUrl = row["thumbnail"]?.bestThumbnail(),
            )
        }.distinctBy { it.id }

    fun findLyricsBrowseId(nextRoot: JsonObject): String? {
        return findObjects(nextRoot, "tabRenderer").firstNotNullOfOrNull { tab ->
            val title = tab.str("title")?.lowercase(Locale.ROOT).orEmpty()
            if ("lyric" in title) {
                tab["endpoint"]?.obj("browseEndpoint")?.str("browseId")
            } else null
        }
    }

    fun parseTimedLyrics(root: JsonObject): LyricsData? {
        val timedLines = mutableListOf<LyricLine>()
        findObjects(root, "timedLyricsData").forEach { block ->
            val arr = block["lyricsData"] as? JsonArray ?: return@forEach
            arr.forEach { el ->
                val obj = el as? JsonObject ?: return@forEach
                val text = obj.str("lyricLine")?.trim().orEmpty()
                val startMs = obj["cueRange"]?.obj("startTimeMilliseconds")?.let {
                    (it as? JsonPrimitive)?.contentOrNull?.toLongOrNull()
                } ?: return@forEach
                if (text.isNotEmpty()) timedLines += LyricLine(startMs, text)
            }
        }
        if (timedLines.isNotEmpty()) {
            return LyricsData(timedLines.sortedBy { it.timeMs }, isSynced = true, source = "YouTube Music")
        }
        // Alternate schema: timedLyricsModel -> lyricsData
        findObjects(root, "lyricsLine").forEach { obj ->
            val text = obj.str("text")?.trim().orEmpty()
            val ms = obj["startTimeMs"]?.let { (it as? JsonPrimitive)?.longOrNull } ?: return@forEach
            if (text.isNotEmpty()) timedLines += LyricLine(ms, text)
        }
        return if (timedLines.isNotEmpty()) {
            LyricsData(timedLines.sortedBy { it.timeMs }, isSynced = true, source = "YouTube Music")
        } else null
    }

    fun parsePlainLyrics(root: JsonObject): String? =
        findObjects(root, "musicDescriptionShelfRenderer")
            .firstNotNullOfOrNull { it["description"]?.runsText()?.takeIf { s -> s.isNotBlank() } }

    // ---- Row parsers --------------------------------------------------------

    private fun parseCardShelfSong(card: JsonObject): Track? {
        val watch = card["title"]?.obj("runs")?.let { null }
            ?: card["onTap"]?.obj("watchEndpoint")
        val videoId = watch?.str("videoId")?.takeIf { it.isNotBlank() } ?: return null
        val title = card["title"]?.runsText()?.takeIf { it.isNotBlank() } ?: return null
        val subtitle = card["subtitle"]?.runsText().orEmpty()
        val parts = subtitle.split(" • ").map { it.trim() }.filter { it.isNotEmpty() }
        val durationMs = parts.lastOrNull()?.let(::parseDurationMs) ?: 0L
        val artist = parts.firstOrNull { !it.equals("Song", true) && !it.equals("Video", true) }
            .orEmpty().ifBlank { "Unknown artist" }
        val isVideo = parts.any { it.equals("Video", true) }
        return Track(
            id = videoId,
            title = title,
            artist = artist,
            artistId = findFirstBrowseId(card["subtitle"], "UC"),
            durationMs = durationMs,
            artworkUrl = card["thumbnail"]?.bestThumbnail(),
            isVideo = isVideo,
        )
    }

    private fun parseCardShelfBrowse(card: JsonObject): BrowseCard? {
        val browse = card["onTap"]?.obj("browseEndpoint") ?: return null
        val id = browse.str("browseId")?.takeIf { it.isNotBlank() } ?: return null
        val title = card["title"]?.runsText()?.takeIf { it.isNotBlank() } ?: return null
        val subtitle = card["subtitle"]?.runsText().orEmpty()
        val kind = inferKind(id, browse.obj("browseEndpointContextSupportedConfigs")?.toString().orEmpty())
            ?: return null
        return BrowseCard(id = id, title = title, subtitle = subtitle, artworkUrl = card["thumbnail"]?.bestThumbnail(), kind = kind)
    }

    private fun parseTwoRowCard(row: JsonObject): BrowseCard? {
        val title = row["title"]?.runsText()?.takeIf { it.isNotBlank() } ?: return null
        val subtitle = row["subtitle"]?.runsText().orEmpty()
        val artwork = row["thumbnailRenderer"]?.bestThumbnail()

        row["navigationEndpoint"]?.obj("watchEndpoint")?.str("videoId")?.let { videoId ->
            return BrowseCard(id = videoId, title = title, subtitle = subtitle, artworkUrl = artwork, kind = ItemKind.SONG)
        }

        val browse = row["navigationEndpoint"]?.obj("browseEndpoint") ?: return null
        val browseId = browse.str("browseId")?.takeIf { it.isNotBlank() } ?: return null
        val pageType = browse.obj("browseEndpointContextSupportedConfigs")
            ?.obj("browseEndpointContextMusicConfig")?.str("pageType").orEmpty()
        val kind = inferKind(browseId, pageType) ?: return null
        return BrowseCard(
            id = browseId,
            title = title,
            subtitle = subtitle,
            artworkUrl = artwork,
            kind = kind,
            playlistId = browseId.removePrefix("VL").takeIf { kind == ItemKind.PLAYLIST },
        )
    }

    private fun parseListCard(row: JsonObject, fallbackKind: ItemKind?): BrowseCard? {
        val browse = row["navigationEndpoint"]?.obj("browseEndpoint") ?: return null
        val browseId = browse.str("browseId")?.takeIf { it.isNotBlank() } ?: return null
        val pageType = browse.obj("browseEndpointContextSupportedConfigs")
            ?.obj("browseEndpointContextMusicConfig")?.str("pageType").orEmpty()
        val kind = inferKind(browseId, pageType) ?: fallbackKind ?: return null
        if (browseId.startsWith("FEmusic") && browseId != "FEmusic_liked_videos") return null

        val cols = (row["flexColumns"] as? JsonArray).orEmpty()
        val title = cols.getOrNull(0)?.colText()?.takeIf { it.isNotBlank() } ?: return null
        val subtitle = cols.getOrNull(1)?.colText().orEmpty()
        val artwork = row["thumbnail"]?.bestThumbnail()
        return BrowseCard(
            id = browseId,
            title = title,
            subtitle = subtitle,
            artworkUrl = artwork,
            kind = kind,
            playlistId = browseId.removePrefix("VL").takeIf { kind == ItemKind.PLAYLIST },
        )
    }

    private fun parseListTrack(row: JsonObject): Track? {
        val videoId = row.obj("playlistItemData")?.str("videoId")
            ?: row["overlay"]?.obj("musicItemThumbnailOverlayRenderer")
                ?.obj("content")?.obj("musicPlayButtonRenderer")
                ?.obj("playNavigationEndpoint")?.obj("watchEndpoint")?.str("videoId")
            ?: row["navigationEndpoint"]?.obj("watchEndpoint")?.str("videoId")
            ?: findWatchVideoId(row)
            ?: return null
        if (videoId.length < 8) return null

        val setVideoId = row.obj("playlistItemData")?.str("playlistSetVideoId")
        val cols = (row["flexColumns"] as? JsonArray).orEmpty()
        val title = cols.getOrNull(0)?.colText()?.takeIf { it.isNotBlank() } ?: return null
        val subtitleRuns = cols.getOrNull(1)?.colRuns().orEmpty()
        val subtitleText = subtitleRuns.joinToString("") { it.first }
        val parts = subtitleText.split(" • ").map { it.trim() }.filter { it.isNotEmpty() }

        val artists = subtitleRuns.mapNotNull { (text, browseId) ->
            if (browseId != null && browseId.startsWith("UC")) ArtistRef(text.trim(), browseId) else null
        }
        val artist = artists.joinToString(", ") { it.name }.ifBlank {
            parts.firstOrNull { !it.equals("Song", true) && !it.equals("Video", true) && !it.endsWith("plays", true) }
                .orEmpty().ifBlank { "Unknown artist" }
        }
        val albumPair = subtitleRuns.firstOrNull { (_, id) -> id != null && id.startsWith("MPRE") }
        val fixedDuration = (row["fixedColumns"] as? JsonArray)?.firstOrNull()?.let {
            (it as? JsonObject)?.obj("musicResponsiveListItemFixedColumnRenderer")?.get("text")?.runsText()
        }
        val durationMs = parseDurationMs(fixedDuration ?: parts.lastOrNull())
        val isVideo = parts.any { it.equals("Video", true) }
        val isExplicit = row["badges"]?.toString()?.contains("EXPLICIT") == true

        return Track(
            id = videoId,
            title = title,
            artist = artist,
            artistId = artists.firstOrNull()?.browseId,
            artists = artists,
            album = albumPair?.first?.trim(),
            albumId = albumPair?.second,
            durationMs = durationMs,
            artworkUrl = row["thumbnail"]?.bestThumbnail(),
            isExplicit = isExplicit,
            isVideo = isVideo,
            setVideoId = setVideoId,
        )
    }

    private fun inferKind(browseId: String, pageType: String): ItemKind? = when {
        pageType.contains("ARTIST", true) || browseId.startsWith("UC") -> ItemKind.ARTIST
        pageType.contains("ALBUM", true) || browseId.startsWith("MPRE") || browseId.startsWith("OLAK") -> ItemKind.ALBUM
        pageType.contains("PLAYLIST", true) || browseId.startsWith("VL") || browseId.startsWith("PL") ||
            browseId.startsWith("RD") || browseId == "FEmusic_liked_videos" -> ItemKind.PLAYLIST
        else -> null
    }

    private fun findContinuation(root: JsonObject): String? {
        findObjects(root, "nextContinuationData").firstOrNull()?.str("continuation")?.let { return it }
        findObjects(root, "continuationCommand").firstOrNull()?.str("token")?.let { return it }
        return null
    }

    private fun findWatchVideoId(obj: JsonObject): String? =
        findObjects(obj, "watchEndpoint").firstNotNullOfOrNull { it.str("videoId") }

    private fun findFirstBrowseId(el: JsonElement?, prefix: String): String? {
        if (el == null) return null
        return findObjects(el, "browseEndpoint")
            .firstNotNullOfOrNull { it.str("browseId")?.takeIf { id -> id.startsWith(prefix) } }
    }

    private fun parseDurationMs(raw: String?): Long {
        if (raw.isNullOrBlank()) return 0L
        val cleaned = raw.trim()
        if (!cleaned.matches(Regex("""\d{1,2}(:\d{2}){1,2}"""))) return 0L
        val parts = cleaned.split(":").mapNotNull { it.toLongOrNull() }
        return when (parts.size) {
            2 -> (parts[0] * 60 + parts[1]) * 1000L
            3 -> (parts[0] * 3600 + parts[1] * 60 + parts[2]) * 1000L
            else -> 0L
        }
    }

    // ---- JSON helpers -------------------------------------------------------

    private fun findObjects(root: JsonElement, key: String, out: MutableList<JsonObject> = mutableListOf()): List<JsonObject> {
        when (root) {
            is JsonObject -> {
                root[key]?.let { value ->
                    if (value is JsonObject) out += value
                }
                root.values.forEach { findObjects(it, key, out) }
            }
            is JsonArray -> root.forEach { findObjects(it, key, out) }
            else -> Unit
        }
        return out
    }

    private fun JsonObject.obj(key: String): JsonObject? = this[key] as? JsonObject

    private fun JsonObject.str(key: String): String? = (this[key] as? JsonPrimitive)?.contentOrNull

    private fun JsonElement.obj(key: String): JsonObject? = (this as? JsonObject)?.obj(key)

    private fun JsonElement.runsText(): String {
        val obj = this as? JsonObject ?: return ""
        obj.str("simpleText")?.let { return it }
        val runs = obj["runs"] as? JsonArray ?: return ""
        return runs.joinToString("") { (it as? JsonObject)?.str("text").orEmpty() }
    }

    private fun JsonElement.colText(): String =
        (this as? JsonObject)?.obj("musicResponsiveListItemFlexColumnRenderer")
            ?.get("text")?.runsText().orEmpty()

    private fun JsonElement.colRuns(): List<Pair<String, String?>> {
        val runs = (this as? JsonObject)?.obj("musicResponsiveListItemFlexColumnRenderer")
            ?.get("text")?.let { (it as? JsonObject)?.get("runs") as? JsonArray } ?: return emptyList()
        return runs.mapNotNull { el ->
            val obj = el as? JsonObject ?: return@mapNotNull null
            val text = obj.str("text") ?: return@mapNotNull null
            val browseId = obj.obj("navigationEndpoint")?.obj("browseEndpoint")?.str("browseId")
            text to browseId
        }
    }

    private fun JsonElement.bestThumbnail(): String? {
        val thumbs = findObjects(this, "thumbnails").ifEmpty {
            listOfNotNull(this as? JsonObject)
        }
        val best = thumbs.flatMap { container ->
            (container["thumbnails"] as? JsonArray).orEmpty().mapNotNull { it as? JsonObject }
        }.maxByOrNull {
            ((it["width"] as? JsonPrimitive)?.contentOrNull?.toIntOrNull() ?: 0)
        } ?: return null
        return best.str("url")?.let(::upgradeArtworkUrl)
    }
}
