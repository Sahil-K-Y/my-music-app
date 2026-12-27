package com.ankush.spotify.core.lyrics

import com.ankush.spotify.core.model.LyricLine
import com.ankush.spotify.core.model.LyricsData
import com.ankush.spotify.core.model.Track
import com.ankush.spotify.core.network.HttpStack
import com.ankush.spotify.core.ytmusic.YtMusicEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Request
import java.util.Base64
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

/**
 * Races multiple lyrics providers concurrently (LRCLIB synced LRC, YouTube Music
 * ANDROID_MUSIC timed lyrics, KuGou fallback) and picks the best synced match.
 */
class LyricsEngine(private val ytEngine: YtMusicEngine) {

    private val cache = ConcurrentHashMap<String, LyricsData>()

    suspend fun fetchLyrics(track: Track): LyricsData? {
        cache[track.id]?.let { return it }
        val result = coroutineScope {
            val lrcDeferred = async { withTimeoutOrNull(7_000L) { fetchLrcLib(track) } }
            val ytDeferred = async { withTimeoutOrNull(7_000L) { ytEngine.fetchYouTubeLyrics(track.id) } }
            val kugouDeferred = async { withTimeoutOrNull(7_000L) { fetchKuGou(track) } }

            val lrc = lrcDeferred.await()
            if (lrc != null && lrc.isSynced) return@coroutineScope lrc
            val yt = ytDeferred.await()
            if (yt != null && yt.isSynced) return@coroutineScope yt
            val kg = kugouDeferred.await()
            if (kg != null && kg.isSynced) return@coroutineScope kg
            lrc ?: yt ?: kg
        }
        if (result != null && result.lines.isNotEmpty()) {
            if (cache.size > 150) cache.clear()
            cache[track.id] = result
        }
        return result
    }

    private suspend fun fetchLrcLib(track: Track): LyricsData? = withContext(Dispatchers.IO) {
        val cleanArtist = track.artist.substringBefore(",").substringBefore("•").trim()
        val cleanTitle = track.title.replace(Regex("""\(.*?\)|\[.*?]"""), "").trim().ifBlank { track.title }
        val durationSec = (track.durationMs / 1000L).takeIf { it > 0L }

        val getUrl = "https://lrclib.net/api/get".toHttpUrl().newBuilder()
            .addQueryParameter("track_name", cleanTitle)
            .addQueryParameter("artist_name", cleanArtist)
            .apply { durationSec?.let { addQueryParameter("duration", it.toString()) } }
            .build()
        parseLrcLibObject(getJson(getUrl.toString()) as? JsonObject)?.let { return@withContext it }

        val searchUrl = "https://lrclib.net/api/search".toHttpUrl().newBuilder()
            .addQueryParameter("q", "$cleanTitle $cleanArtist")
            .build()
        val arr = getJson(searchUrl.toString()) as? JsonArray ?: return@withContext null
        val best = arr.mapNotNull { it as? JsonObject }.minByOrNull { obj ->
            val d = obj["duration"]?.jsonPrimitive?.contentOrNull?.toDoubleOrNull()?.toLong() ?: 0L
            val syncPenalty = if (obj["syncedLyrics"]?.jsonPrimitive?.contentOrNull.isNullOrBlank()) 200L else 0L
            val durDiff = if (durationSec != null && d > 0L) abs(d - durationSec) else 30L
            syncPenalty + durDiff
        } ?: return@withContext null
        parseLrcLibObject(best)
    }

    private fun parseLrcLibObject(obj: JsonObject?): LyricsData? {
        if (obj == null) return null
        val synced = obj["syncedLyrics"]?.jsonPrimitive?.contentOrNull
        if (!synced.isNullOrBlank()) {
            val lines = parseLrc(synced)
            if (lines.isNotEmpty()) return LyricsData(lines, isSynced = true, source = "LRCLIB")
        }
        val plain = obj["plainLyrics"]?.jsonPrimitive?.contentOrNull
        if (!plain.isNullOrBlank()) {
            val lines = plain.lines().map { it.trim() }.filter { it.isNotEmpty() }.map { LyricLine(0L, it) }
            if (lines.isNotEmpty()) return LyricsData(lines, isSynced = false, source = "LRCLIB")
        }
        return null
    }

    private suspend fun fetchKuGou(track: Track): LyricsData? = withContext(Dispatchers.IO) {
        val keyword = "${track.title} ${track.artist.substringBefore(",")}".trim()
        val searchUrl = "https://lyrics.kugou.com/search".toHttpUrl().newBuilder()
            .addQueryParameter("ver", "1")
            .addQueryParameter("man", "yes")
            .addQueryParameter("client", "pc")
            .addQueryParameter("keyword", keyword)
            .apply { if (track.durationMs > 0L) addQueryParameter("duration", track.durationMs.toString()) }
            .build()
        val searchObj = getJson(searchUrl.toString()) as? JsonObject ?: return@withContext null
        val candidate = searchObj["candidates"]?.jsonArray?.firstOrNull()?.jsonObject ?: return@withContext null
        val id = candidate["id"]?.jsonPrimitive?.contentOrNull ?: return@withContext null
        val accessKey = candidate["accesskey"]?.jsonPrimitive?.contentOrNull ?: return@withContext null

        val dlUrl = "https://lyrics.kugou.com/download".toHttpUrl().newBuilder()
            .addQueryParameter("ver", "1")
            .addQueryParameter("client", "pc")
            .addQueryParameter("id", id)
            .addQueryParameter("accesskey", accessKey)
            .addQueryParameter("fmt", "lrc")
            .addQueryParameter("charset", "utf8")
            .build()
        val dlObj = getJson(dlUrl.toString()) as? JsonObject ?: return@withContext null
        val encoded = dlObj["content"]?.jsonPrimitive?.contentOrNull ?: return@withContext null
        val lrc = runCatching { String(Base64.getDecoder().decode(encoded), Charsets.UTF_8) }.getOrNull() ?: return@withContext null
        val lines = parseLrc(lrc)
        if (lines.isNotEmpty()) LyricsData(lines, isSynced = true, source = "KuGou") else null
    }

    private fun parseLrc(text: String): List<LyricLine> {
        val tagRegex = Regex("""\[(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?]""")
        val out = mutableListOf<LyricLine>()
        text.lines().forEach { line ->
            val matches = tagRegex.findAll(line).toList()
            if (matches.isEmpty()) return@forEach
            val body = line.replace(tagRegex, "").trim()
            if (body.isEmpty()) return@forEach
            matches.forEach { m ->
                val min = m.groupValues[1].toLongOrNull() ?: return@forEach
                val sec = m.groupValues[2].toLongOrNull() ?: return@forEach
                val fracRaw = m.groupValues[3]
                val ms = when (fracRaw.length) {
                    1 -> fracRaw.toLong() * 100
                    2 -> fracRaw.toLong() * 10
                    3 -> fracRaw.toLong()
                    else -> 0L
                }
                out += LyricLine(min * 60_000L + sec * 1_000L + ms, body)
            }
        }
        return out.sortedBy { it.timeMs }
    }

    private fun getJson(url: String) = runCatching {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "SpotifyAndroid/3.0.0")
            .build()
        HttpStack.okHttp.newCall(req).execute().use { res ->
            if (!res.isSuccessful) return@use null
            val body = res.body?.string().orEmpty()
            if (body.isBlank()) null else HttpStack.json.parseToJsonElement(body)
        }
    }.getOrNull()
}
