package com.ankush.spotify.data

import com.ankush.spotify.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class SpotifyTrackSeed(
    val title: String,
    val artist: String,
)

data class SpotifyCollectionImport(
    val title: String,
    val coverUrl: String?,
    val isSingleTrack: Boolean,
    val tracks: List<SpotifyTrackSeed>,
)

sealed class ParsedSpotifyLink {
    data class Track(val id: String, val url: String) : ParsedSpotifyLink()
    data class Playlist(val id: String, val url: String) : ParsedSpotifyLink()
    data class Album(val id: String, val url: String) : ParsedSpotifyLink()
}

class SpotifyImportClient(
    private val engine: YouTubeMusicEngine,
) {
    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    suspend fun fetchFromLink(rawUrl: String): SpotifyCollectionImport? = withContext(Dispatchers.IO) {
        val parsed = parseSpotifyLink(rawUrl) ?: return@withContext null
        val embedUrl = when (parsed) {
            is ParsedSpotifyLink.Track -> "https://open.spotify.com/embed/track/${parsed.id}"
            is ParsedSpotifyLink.Playlist -> "https://open.spotify.com/embed/playlist/${parsed.id}"
            is ParsedSpotifyLink.Album -> "https://open.spotify.com/embed/album/${parsed.id}"
        }
        val html = getText(embedUrl)
        if (!html.isNullOrBlank()) {
            parseEmbedNextData(html, parsed is ParsedSpotifyLink.Track)?.let { return@withContext it }
        }
        // Fallback: Spotify public oEmbed endpoint (gives title for single track/playlist)
        val oembedUrl = "https://open.spotify.com/oembed?url=${
            when (parsed) {
                is ParsedSpotifyLink.Track -> parsed.url
                is ParsedSpotifyLink.Playlist -> parsed.url
                is ParsedSpotifyLink.Album -> parsed.url
            }
        }"
        val oembedJson = getText(oembedUrl)?.let { runCatching { JSONObject(it) }.getOrNull() }
        if (oembedJson != null) {
            val rawTitle = oembedJson.optString("title").trim()
            val thumb = oembedJson.optString("thumbnail_url").takeIf { it.isNotBlank() }
            if (rawTitle.isNotBlank() && parsed is ParsedSpotifyLink.Track) {
                return@withContext SpotifyCollectionImport(
                    title = rawTitle,
                    coverUrl = thumb,
                    isSingleTrack = true,
                    tracks = listOf(SpotifyTrackSeed(rawTitle, "")),
                )
            }
        }
        null
    }

    suspend fun matchTracksOnYouTube(
        seeds: List<SpotifyTrackSeed>,
        sourceLabel: String,
        onProgress: (done: Int, total: Int) -> Unit = { _, _ -> },
    ): List<Song> = withContext(Dispatchers.IO) {
        val cleanSeeds = seeds.filter { it.title.isNotBlank() }.take(80)
        if (cleanSeeds.isEmpty()) return@withContext emptyList()
        val total = cleanSeeds.size
        val semaphore = Semaphore(3)
        var completed = 0
        val lock = Any()

        coroutineScope {
            cleanSeeds.map { seed ->
                async {
                    semaphore.withPermit {
                        val query = listOf(seed.title, seed.artist).filter { it.isNotBlank() }.joinToString(" ")
                        val found = runCatching {
                            engine.search(query, com.ankush.spotify.model.SearchFilter.SONGS)
                                .filterIsInstance<com.ankush.spotify.model.SearchResult.Track>()
                                .firstOrNull()?.song
                                ?.copy(sourceLabel = sourceLabel)
                        }.getOrNull()
                        val done = synchronized(lock) {
                            completed += 1
                            completed
                        }
                        onProgress(done, total)
                        found
                    }
                }
            }.awaitAll().filterNotNull().distinctBy { it.id }
        }
    }

    private fun parseEmbedNextData(html: String, isTrack: Boolean): SpotifyCollectionImport? {
        val match = NEXT_DATA_REGEX.find(html) ?: return null
        val jsonText = match.groupValues.getOrNull(1) ?: return null
        return runCatching {
            val root = JSONObject(jsonText)
            val entity = root.optJSONObject("props")
                ?.optJSONObject("pageProps")
                ?.optJSONObject("state")
                ?.optJSONObject("data")
                ?.optJSONObject("entity")
                ?: return null

            val title = entity.optString("title").ifBlank { entity.optString("name") }.ifBlank { "Spotify Import" }
            val coverUrl = entity.optJSONObject("visualIdentity")
                ?.optJSONArray("image")
                ?.optJSONObject(0)
                ?.optString("url")
                ?.takeIf { it.isNotBlank() }
                ?: entity.optJSONObject("coverArt")
                    ?.optJSONArray("sources")
                    ?.optJSONObject(0)
                    ?.optString("url")
                    ?.takeIf { it.isNotBlank() }

            if (isTrack || entity.optString("type").equals("track", ignoreCase = true)) {
                val artistsArr = entity.optJSONArray("artists")
                val artist = if (artistsArr != null) {
                    (0 until artistsArr.length())
                        .mapNotNull { artistsArr.optJSONObject(it)?.optString("name")?.takeIf { n -> n.isNotBlank() } }
                        .joinToString(", ")
                } else {
                    entity.optString("subtitle").replace('\u00A0', ' ').trim()
                }
                return SpotifyCollectionImport(
                    title = title,
                    coverUrl = coverUrl,
                    isSingleTrack = true,
                    tracks = listOf(SpotifyTrackSeed(title = title, artist = artist)),
                )
            }

            val trackList = entity.optJSONArray("trackList") ?: return null
            val seeds = mutableListOf<SpotifyTrackSeed>()
            for (i in 0 until trackList.length()) {
                val t = trackList.optJSONObject(i) ?: continue
                val tTitle = t.optString("title").trim()
                val tArtist = t.optString("subtitle").replace('\u00A0', ' ').trim()
                if (tTitle.isNotBlank()) {
                    seeds += SpotifyTrackSeed(title = tTitle, artist = tArtist)
                }
            }
            if (seeds.isEmpty()) return null
            SpotifyCollectionImport(
                title = title,
                coverUrl = coverUrl,
                isSingleTrack = false,
                tracks = seeds,
            )
        }.getOrNull()
    }

    private fun getText(url: String): String? {
        val req = Request.Builder()
            .url(url)
            .header(
                "User-Agent",
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36",
            )
            .header("Accept", "text/html,application/json;q=0.9,*/*;q=0.8")
            .header("Accept-Language", "en-US,en;q=0.9")
            .build()
        return runCatching {
            http.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return@use null
                res.body?.string()
            }
        }.getOrNull()
    }

    companion object {
        private val URL_REGEX = Regex("""https?://[^\s<>"']+""", RegexOption.IGNORE_CASE)
        private val NEXT_DATA_REGEX = Regex(
            """<script\s+id="__NEXT_DATA__"\s+type="application/json"[^>]*>(.*?)</script>""",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE),
        )
        private val SPOTIFY_PATH_REGEX = Regex(
            """(?:intl-[a-z-]+/)?(track|playlist|album)/([A-Za-z0-9]+)""",
            RegexOption.IGNORE_CASE,
        )
        private val SPOTIFY_URI_REGEX = Regex(
            """spotify:(track|playlist|album):([A-Za-z0-9]+)""",
            RegexOption.IGNORE_CASE,
        )

        fun isSpotifyUrl(raw: String?): Boolean = parseSpotifyLink(raw) != null

        fun parseSpotifyLink(raw: String?): ParsedSpotifyLink? {
            if (raw.isNullOrBlank()) return null
            SPOTIFY_URI_REGEX.find(raw)?.let { m ->
                val kind = m.groupValues[1].lowercase()
                val id = m.groupValues[2]
                val url = "https://open.spotify.com/$kind/$id"
                return when (kind) {
                    "track" -> ParsedSpotifyLink.Track(id, url)
                    "album" -> ParsedSpotifyLink.Album(id, url)
                    else -> ParsedSpotifyLink.Playlist(id, url)
                }
            }
            val candidate = URL_REGEX.find(raw)?.value?.trimEnd('.', ',', ';', ')') ?: raw.trim()
            if (!candidate.contains("open.spotify.com", ignoreCase = true)) return null
            val pathMatch = SPOTIFY_PATH_REGEX.find(candidate) ?: return null
            val kind = pathMatch.groupValues[1].lowercase()
            val id = pathMatch.groupValues[2]
            val cleanUrl = "https://open.spotify.com/$kind/$id"
            return when (kind) {
                "track" -> ParsedSpotifyLink.Track(id, cleanUrl)
                "album" -> ParsedSpotifyLink.Album(id, cleanUrl)
                else -> ParsedSpotifyLink.Playlist(id, cleanUrl)
            }
        }
    }
}
