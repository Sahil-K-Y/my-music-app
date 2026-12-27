package com.ankush.spotify.core.playback

import android.app.PendingIntent
import android.content.Intent
import android.media.audiofx.BassBoost
import android.media.audiofx.LoudnessEnhancer
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.ankush.spotify.MainActivity
import com.ankush.spotify.SpotifyApp
import com.ankush.spotify.core.network.HttpStack
import com.ankush.spotify.core.ytmusic.PermanentlyUnplayableException
import com.ankush.spotify.core.ytmusic.StreamHeaders
import kotlinx.coroutines.runBlocking
import java.io.File
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap

/**
 * Foreground Media3 playback service resolving `ytmusic://<videoId>` URIs
 * through offline files first, then InnerTubeX/NewPipe with client-matched
 * googlevideo headers and a 200 MB LRU disk cache.
 */
@OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null
    private var exoPlayer: ExoPlayer? = null
    private var cache: SimpleCache? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var bassBoost: BassBoost? = null
    private val retriedIds = ConcurrentHashMap.newKeySet<String>()

    override fun onCreate() {
        super.onCreate()
        val app = SpotifyApp.instance
        val cacheDir = File(cacheDir, "media_cache").apply { mkdirs() }
        val maxBytes = app.settings.state.value.cacheLimitMb.toLong() * 1024L * 1024L
        cache = runCatching {
            SimpleCache(
                cacheDir,
                LeastRecentlyUsedCacheEvictor(maxBytes),
                StandaloneDatabaseProvider(this),
            )
        }.getOrNull()

        val httpFactory = OkHttpDataSource.Factory(HttpStack.okHttp)
        val upstreamFactory = DefaultDataSource.Factory(this, httpFactory)
        val cachedFactory = cache?.let { simpleCache ->
            CacheDataSource.Factory()
                .setCache(simpleCache)
                .setUpstreamDataSourceFactory(upstreamFactory)
                .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
        } ?: upstreamFactory

        val resolvingFactory = ResolvingDataSource.Factory(cachedFactory, object : ResolvingDataSource.Resolver {
            override fun resolveDataSpec(dataSpec: DataSpec): DataSpec {
                val uri = dataSpec.uri
                if (uri.scheme != SCHEME_YTMUSIC) return dataSpec
                val videoId = uri.host ?: uri.path?.trimStart('/')
                    ?: throw IOException("Missing video ID")

                // Offline file wins immediately.
                app.offlineDownloader.localFileFor(videoId)?.let { local ->
                    return dataSpec.buildUpon()
                        .setUri(Uri.fromFile(local))
                        .build()
                }

                val stream = runBlocking {
                    try {
                        app.streamEngine.resolve(videoId)
                    } catch (e: PermanentlyUnplayableException) {
                        throw e
                    } catch (e: Exception) {
                        throw IOException(e.message ?: "Stream resolve failed", e)
                    }
                }
                val chunkBytes = StreamHeaders.rangeChunkBytesFor(stream.url)
                val boundedLength = if (dataSpec.length == C.LENGTH_UNSET.toLong() && chunkBytes < Long.MAX_VALUE) {
                    chunkBytes
                } else {
                    dataSpec.length
                }
                val headers = stream.headers.ifEmpty { app.streamEngine.headersFor(stream.url) }
                return dataSpec.buildUpon()
                    .setUri(Uri.parse(stream.url))
                    .setHttpRequestHeaders(headers)
                    .setLength(boundedLength)
                    .setKey("yt:$videoId")
                    .build()
            }
        })

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(20_000, 90_000, 1_500, 3_500)
            .build()

        val player = ExoPlayer.Builder(this)
            .setMediaSourceFactory(DefaultMediaSourceFactory(resolvingFactory))
            .setLoadControl(loadControl)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .setUsage(C.USAGE_MEDIA)
                    .build(),
                true,
            )
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()

        player.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                attachAudioEffects(audioSessionId)
            }

            override fun onPlayerError(error: PlaybackException) {
                val mediaId = player.currentMediaItem?.mediaId ?: return
                val cause = error.cause
                val isExpiredHttp = cause is HttpDataSource.InvalidResponseCodeException &&
                    (cause.responseCode == 403 || cause.responseCode == 410)
                if (isExpiredHttp && retriedIds.add(mediaId)) {
                    // Refresh stale googlevideo URL once before advancing.
                    app.streamEngine.invalidate(mediaId)
                    val pos = player.currentPosition.coerceAtLeast(0L)
                    player.prepare()
                    player.seekTo(pos)
                    player.play()
                    return
                }
                retriedIds.remove(mediaId)
                if (player.hasNextMediaItem()) {
                    player.seekToNextMediaItem()
                    player.prepare()
                    player.play()
                }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (isPlaying) {
                    applyAudioEffects()
                    player.currentMediaItem?.mediaId?.let { retriedIds.remove(it) }
                }
            }
        })

        attachAudioEffects(player.audioSessionId)
        exoPlayer = player

        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(openAppIntent)
            .build()
    }

    private fun attachAudioEffects(sessionId: Int) {
        if (sessionId == C.AUDIO_SESSION_ID_UNSET) return
        runCatching { loudnessEnhancer?.release() }
        runCatching { bassBoost?.release() }
        loudnessEnhancer = runCatching { LoudnessEnhancer(sessionId) }.getOrNull()
        bassBoost = runCatching { BassBoost(0, sessionId) }.getOrNull()
        applyAudioEffects()
    }

    private fun applyAudioEffects() {
        val snap = SpotifyApp.instance.settings.state.value
        runCatching {
            loudnessEnhancer?.apply {
                setTargetGain(snap.loudnessBoostMb)
                enabled = snap.loudnessBoostMb > 0
            }
        }
        runCatching {
            bassBoost?.apply {
                setStrength(snap.bassBoostLevel.toShort())
                enabled = snap.eqEnabled && snap.bassBoostLevel > 0
            }
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        runCatching { loudnessEnhancer?.release() }
        runCatching { bassBoost?.release() }
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        exoPlayer = null
        runCatching { cache?.release() }
        cache = null
        super.onDestroy()
    }

    companion object {
        const val SCHEME_YTMUSIC = "ytmusic"
    }
}
