package com.ankush.spotify.data

import android.util.LruCache
import com.ankush.spotify.model.LyricLine
import com.ankush.spotify.model.LyricsResult
import com.ankush.spotify.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlin.math.abs

class LyricsRepository {

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    private val cache = LruCache<String, LyricsResult>(60)

    suspend fun fetchLyrics(song: Song): LyricsResult? = withContext(Dispatchers.IO) {
        val key = "${song.title.lowercase()}|${song.artist.lowercase()}"
        cache.get(key)?.let { return@withContext it }

        val cleanTitle = cleanQuery(song.title)
        val cleanArtist = cleanQuery(song.artist)
        val durationSec = (song.durationMs / 1000L).toInt()

        // 1. Exact signature lookup via LRCLIB /api/get
        val exact = runCatching {
            val url = buildString {
                append("https://lrclib.net/api/get?")
                append("track_name=").append(enc(cleanTitle))
                append("&artist_name=").append(enc(cleanArtist))
                if (durationSec > 0) append("&duration=").append(durationSec)
            }
            val body = getJson(url) ?: return@runCatching null
            parseRecord(JSONObject(body))
        }.getOrNull()
        if (exact != null && exact.lines.isNotEmpty()) {
            cache.put(key, exact)
            return@withContext exact
        }

        // 2. Fallback fuzzy search via LRCLIB /api/search
        val searched = runCatching {
            val url = "https://lrclib.net/api/search?q=${enc("$cleanTitle $cleanArtist")}"
            val body = getJson(url) ?: return@runCatching null
            val arr = JSONArray(body)
            var best: JSONObject? = null
            var bestScore = Int.MIN_VALUE
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val hasSynced = !obj.optString("syncedLyrics").isNullOrBlank()
                val hasPlain = !obj.optString("plainLyrics").isNullOrBlank()
                if (!hasSynced && !hasPlain) continue
                val dur = obj.optDouble("duration", 0.0).toInt()
                val durPenalty = if (durationSec > 0 && dur > 0) abs(dur - durationSec) * 2 else 20
                val score = (if (hasSynced) 100 else 20) - durPenalty
                if (score > bestScore) {
                    bestScore = score
                    best = obj
                }
            }
            best?.let(::parseRecord)
        }.getOrNull()

        if (searched != null && searched.lines.isNotEmpty()) {
            cache.put(key, searched)
            return@withContext searched
        }
        null
    }

    private fun getJson(url: String): String? {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "SpotifyCustomAndroid/1.0")
            .build()
        return client.newCall(req).execute().use { res ->
            if (res.isSuccessful) res.body?.string() else null
        }
    }

    private fun parseRecord(obj: JSONObject): LyricsResult? {
        val syncedRaw = obj.optString("syncedLyrics").takeIf { it.isNotBlank() && it != "null" }
        if (syncedRaw != null) {
            val lines = parseLrc(syncedRaw)
            if (lines.isNotEmpty()) return LyricsResult(lines = lines, synced = true, source = "LRCLIB")
        }
        val plainRaw = obj.optString("plainLyrics").takeIf { it.isNotBlank() && it != "null" }
        if (plainRaw != null) {
            val lines = plainRaw.lines()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .map { LyricLine(timeMs = 0L, text = it) }
            if (lines.isNotEmpty()) return LyricsResult(lines = lines, synced = false, source = "LRCLIB")
        }
        return null
    }

    private fun parseLrc(raw: String): List<LyricLine> {
        val regex = Regex("""\[(\d{1,2}):(\d{2})(?:\.(\d{1,3}))?](.*)""")
        val out = mutableListOf<LyricLine>()
        for (line in raw.lines()) {
            val m = regex.find(line.trim()) ?: continue
            val min = m.groupValues[1].toLongOrNull() ?: continue
            val sec = m.groupValues[2].toLongOrNull() ?: continue
            val fracStr = m.groupValues[3]
            val ms = when (fracStr.length) {
                0 -> 0L
                1 -> (fracStr.toLongOrNull() ?: 0L) * 100L
                2 -> (fracStr.toLongOrNull() ?: 0L) * 10L
                else -> fracStr.take(3).toLongOrNull() ?: 0L
            }
            val text = m.groupValues[4].trim()
            val timeMs = (min * 60L + sec) * 1000L + ms
            out += LyricLine(timeMs = timeMs, text = text)
        }
        return out.sortedBy { it.timeMs }
    }

    private fun cleanQuery(input: String): String {
        return input
            .replace(Regex("""\s*[\(\[](?:official|lyric|lyrics|audio|video|hd|4k|full song|feat\.?|ft\.?)[^)\]]*[\)\]]""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\|.*$"""), "")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }

    private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")
}
