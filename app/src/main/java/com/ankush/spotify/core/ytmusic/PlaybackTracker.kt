package com.ankush.spotify.core.ytmusic

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Registers plays against the signed-in YouTube Music account using the
 * standard 3-ping sequence (playback -> atr -> watchtime) so plays update
 * real YouTube Music History and Home recommendations.
 */
class PlaybackTracker(
    private val ytEngine: YtMusicEngine,
    private val session: YtSessionStore,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lock = Mutex()
    private val videoIdRegex = Regex("""[A-Za-z0-9_-]{11}""")

    private class ActivePlay(
        val videoId: String,
        val cpn: String,
        val info: PlaybackTrackingInfo,
        var reportedSeconds: Long = 0L,
        var atrSent: Boolean = false,
    )

    @Volatile private var active: ActivePlay? = null
    @Volatile private var openingId: String? = null

    fun onPlaying(videoId: String) {
        if (!session.isSignedIn || !videoIdRegex.matches(videoId)) return
        if (active?.videoId == videoId || openingId == videoId) return
        openingId = videoId
        scope.launch {
            try {
                openSession(videoId)
            } finally {
                if (openingId == videoId) openingId = null
            }
        }
    }

    fun onProgress(videoId: String, positionSeconds: Long) {
        val current = active ?: return
        if (current.videoId != videoId) return
        if (!current.atrSent && positionSeconds >= current.info.atrDelaySeconds && current.info.atrUrl != null) {
            current.atrSent = true
            scope.launch { ytEngine.pingAtr(current.info.atrUrl, current.cpn) }
        }
        if (positionSeconds - current.reportedSeconds >= REPORT_INTERVAL_SEC && current.info.watchtimeUrl != null) {
            current.reportedSeconds = positionSeconds
            scope.launch {
                ytEngine.pingWatchtime(current.info.watchtimeUrl, current.cpn, positionSeconds, final = false)
            }
        }
    }

    fun onTrackEndedOrChanged(positionSeconds: Long) {
        val closing = active ?: return
        active = null
        val url = closing.info.watchtimeUrl ?: return
        if (positionSeconds < 5L) return
        scope.launch {
            ytEngine.pingWatchtime(url, closing.cpn, positionSeconds, final = true)
        }
    }

    private suspend fun openSession(videoId: String) {
        repeat(3) { attempt ->
            val info = ytEngine.fetchPlaybackTracking(videoId)
            if (info != null) {
                val cpn = ytEngine.newCpn()
                val ok = ytEngine.pingPlayback(info.playbackUrl, cpn)
                if (ok) {
                    lock.withLock {
                        active = ActivePlay(videoId = videoId, cpn = cpn, info = info)
                    }
                    return
                }
            }
            if (attempt < 2) delay(1_800L)
        }
    }

    private companion object {
        const val REPORT_INTERVAL_SEC = 30L
    }
}
