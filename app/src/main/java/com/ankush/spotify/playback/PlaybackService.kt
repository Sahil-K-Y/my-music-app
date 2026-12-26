package com.ankush.spotify.playback

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.ankush.spotify.MainActivity
import com.ankush.spotify.R
import com.ankush.spotify.SpotifyApp
import com.ankush.spotify.data.OkHttpNewPipeDownloader
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import java.io.File
import java.util.concurrent.TimeUnit

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
class PlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null
    private lateinit var player: ExoPlayer
    private var simpleCache: SimpleCache? = null

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
        val app = application as SpotifyApp

        val httpClient = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()

        val okHttpFactory = OkHttpDataSource.Factory(httpClient)
            .setUserAgent(OkHttpNewPipeDownloader.USER_AGENT)
        val baseFactory = DefaultDataSource.Factory(this, okHttpFactory)

        // 150 MB LRU stream cache for instant replays & smooth mobile playback
        val cacheDir = File(cacheDir, "audio_stream_cache")
        val cache = runCatching {
            SimpleCache(
                cacheDir,
                LeastRecentlyUsedCacheEvictor(150L * 1024L * 1024L),
                StandaloneDatabaseProvider(this),
            )
        }.getOrNull()
        simpleCache = cache

        val cachedUpstream = if (cache != null) {
            CacheDataSource.Factory()
                .setCache(cache)
                .setUpstreamDataSourceFactory(baseFactory)
                .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
        } else {
            baseFactory
        }

        val resolvingFactory = ResolvingDataSource.Factory(cachedUpstream) { dataSpec ->
            val uri = dataSpec.uri
            if (uri.scheme == SCHEME_YTMUSIC) {
                val videoId = uri.host ?: uri.schemeSpecificPart.trimStart('/')
                val offline = app.downloads.getLocalFileFor(videoId)
                if (offline != null) {
                    dataSpec.buildUpon()
                        .setUri(Uri.fromFile(offline))
                        .setKey("offline:$videoId")
                        .build()
                } else {
                    val resolved = runBlocking {
                        app.engine.resolveAudioStream(videoId, app.settings.audioQuality.value)
                    }
                    // Stable cache key per videoId + quality so re-signed URLs hit cache!
                    dataSpec.buildUpon()
                        .setUri(Uri.parse(resolved.url))
                        .setKey("yt:$videoId:${app.settings.audioQuality.value.name}")
                        .setHttpRequestHeaders(mapOf("User-Agent" to OkHttpNewPipeDownloader.USER_AGENT))
                        .build()
                }
            } else {
                dataSpec
            }
        }

        val audioAttrs = AudioAttributes.Builder()
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .setUsage(C.USAGE_MEDIA)
            .build()

        player = ExoPlayer.Builder(this)
            .setMediaSourceFactory(DefaultMediaSourceFactory(resolvingFactory))
            .setAudioAttributes(audioAttrs, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()

        player.setPlaybackSpeed(app.settings.playbackSpeed.value)
        app.equalizer.attachAudioSession(player.audioSessionId)
        player.addListener(
            object : Player.Listener {
                override fun onAudioSessionIdChanged(audioSessionId: Int) {
                    app.equalizer.attachAudioSession(audioSessionId)
                }
            },
        )

        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(openAppIntent)
            .build()

        setMediaNotificationProvider(
            DefaultMediaNotificationProvider.Builder(this)
                .setChannelId(CHANNEL_ID)
                .setChannelName(R.string.notification_channel_playback)
                .setNotificationId(NOTIFICATION_ID)
                .build()
                .apply {
                    setSmallIcon(R.drawable.ic_stat_music)
                },
        )
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_playback),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "Active song controls on lock screen and Always-On Display"
                lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
                setShowBadge(false)
            }
            nm.createNotificationChannel(channel)
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        val p = mediaSession?.player
        if (p == null || !p.playWhenReady || p.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        (application as? SpotifyApp)?.equalizer?.release()
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        runCatching { simpleCache?.release() }
        simpleCache = null
        super.onDestroy()
    }

    companion object {
        const val SCHEME_YTMUSIC = "ytmusic"
        const val CHANNEL_ID = "spotify_playback"
        const val NOTIFICATION_ID = 1001
    }
}
