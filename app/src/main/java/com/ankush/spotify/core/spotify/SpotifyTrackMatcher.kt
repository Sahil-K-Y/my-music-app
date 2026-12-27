package com.ankush.spotify.core.spotify

import com.ankush.spotify.core.model.SearchEntry
import com.ankush.spotify.core.model.SearchFilter
import com.ankush.spotify.core.model.SpotifyTrack
import com.ankush.spotify.core.model.Track
import com.ankush.spotify.core.ytmusic.YtMusicEngine
import java.util.Locale
import kotlin.math.abs

/**
 * Matches a Spotify track to the best studio audio result on YouTube Music
 * so playback is ad-free and aligns closely with the requested recording.
 */
class SpotifyTrackMatcher(private val ytEngine: YtMusicEngine) {

    suspend fun match(sp: SpotifyTrack): Track? {
        val query = listOf(sp.title, sp.artist).filter { it.isNotBlank() }.joinToString(" ")
        val candidates = runCatching {
            ytEngine.search(query, SearchFilter.SONGS).first
                .filterIsInstance<SearchEntry.SongRow>()
                .map { it.track }
        }.getOrDefault(emptyList())
        if (candidates.isEmpty()) return null
        return candidates.maxByOrNull { score(it, sp) }?.let { best ->
            if (best.artworkUrl.isNullOrBlank() && !sp.imageUrl.isNullOrBlank()) {
                best.copy(artworkUrl = sp.imageUrl)
            } else best
        }
    }

    private fun score(candidate: Track, target: SpotifyTrack): Int {
        var points = 0
        val ct = norm(candidate.title)
        val tt = norm(target.title)
        when {
            ct == tt -> points += 50
            ct.contains(tt) || tt.contains(ct) -> points += 30
        }
        val ca = norm(candidate.artist)
        val ta = norm(target.artist.substringBefore(","))
        if (ta.isNotBlank() && (ca.contains(ta) || ta.contains(ca))) points += 30
        if (!target.album.isNullOrBlank() && !candidate.album.isNullOrBlank()) {
            if (norm(candidate.album).contains(norm(target.album))) points += 10
        }
        if (target.durationMs > 0 && candidate.durationMs > 0) {
            val deltaSec = abs(candidate.durationMs - target.durationMs) / 1000L
            points += when {
                deltaSec <= 2L -> 25
                deltaSec <= 6L -> 15
                deltaSec <= 15L -> 0
                else -> -25
            }
        }
        if (!candidate.isVideo) points += 10
        if ("karaoke" in ct && "karaoke" !in tt) points -= 40
        if ("cover" in ct && "cover" !in tt) points -= 25
        if ("slowed" in ct && "slowed" !in tt) points -= 30
        return points
    }

    private fun norm(s: String): String =
        s.lowercase(Locale.ROOT)
            .replace(Regex("""\(feat\.[^)]*\)"""), "")
            .replace(Regex("""[^a-z0-9\s]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
}
