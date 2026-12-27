package com.ankush.spotify

import android.app.Application
import com.ankush.spotify.core.data.AppDatabase
import com.ankush.spotify.core.data.AppSettings
import com.ankush.spotify.core.data.OfflineDownloader
import com.ankush.spotify.core.lyrics.LyricsEngine
import com.ankush.spotify.core.network.HttpStack
import com.ankush.spotify.core.playback.PlayerController
import com.ankush.spotify.core.spotify.SpotifyAuthStore
import com.ankush.spotify.core.spotify.SpotifyClient
import com.ankush.spotify.core.spotify.SpotifyTrackMatcher
import com.ankush.spotify.core.spotify.SpotifyWebTokenProvider
import com.ankush.spotify.core.ytmusic.PlaybackTracker
import com.ankush.spotify.core.ytmusic.StreamEngine
import com.ankush.spotify.core.ytmusic.YtMusicEngine
import com.ankush.spotify.core.ytmusic.YtSessionStore
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory

class SpotifyApp : Application(), SingletonImageLoader.Factory {

    lateinit var settings: AppSettings
        private set
    lateinit var db: AppDatabase
        private set
    lateinit var ytSession: YtSessionStore
        private set
    lateinit var ytEngine: YtMusicEngine
        private set
    lateinit var streamEngine: StreamEngine
        private set
    lateinit var playbackTracker: PlaybackTracker
        private set
    lateinit var offlineDownloader: OfflineDownloader
        private set
    lateinit var lyricsEngine: LyricsEngine
        private set
    lateinit var spotifyAuth: SpotifyAuthStore
        private set
    lateinit var spotifyTokens: SpotifyWebTokenProvider
        private set
    lateinit var spotifyClient: SpotifyClient
        private set
    lateinit var spotifyMatcher: SpotifyTrackMatcher
        private set
    lateinit var playerController: PlayerController
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this

        settings = AppSettings(this)
        db = AppDatabase(this)
        ytSession = YtSessionStore(this)
        ytEngine = YtMusicEngine(ytSession)
        streamEngine = StreamEngine(
            context = this,
            ytEngine = ytEngine,
            session = ytSession,
            qualityProvider = { settings.state.value.audioQuality },
        )
        playbackTracker = PlaybackTracker(ytEngine, ytSession)
        offlineDownloader = OfflineDownloader(this, db, streamEngine)
        lyricsEngine = LyricsEngine(ytEngine)

        spotifyAuth = SpotifyAuthStore(this)
        spotifyTokens = SpotifyWebTokenProvider(this, spotifyAuth)
        spotifyClient = SpotifyClient(spotifyAuth, spotifyTokens)
        spotifyMatcher = SpotifyTrackMatcher(ytEngine)

        playerController = PlayerController(
            context = this,
            db = db,
            settings = settings,
            ytEngine = ytEngine,
            streamEngine = streamEngine,
            playbackTracker = playbackTracker,
        )

        // Pre-warm InnerTubeX & QuackJS off the UI thread so first play is fast.
        streamEngine.prewarmAsync()
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context)
            .components { add(OkHttpNetworkFetcherFactory(callFactory = { HttpStack.okHttp })) }
            .build()

    companion object {
        lateinit var instance: SpotifyApp
            private set
    }
}
