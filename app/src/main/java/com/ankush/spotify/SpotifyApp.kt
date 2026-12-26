package com.ankush.spotify

import android.app.Application
import com.ankush.spotify.data.LocalDatabase
import com.ankush.spotify.data.LocalMediaScanner
import com.ankush.spotify.data.LyricsRepository
import com.ankush.spotify.data.OfflineDownloadManager
import com.ankush.spotify.data.OkHttpNewPipeDownloader
import com.ankush.spotify.data.SettingsStore
import com.ankush.spotify.data.SpotifyImportClient
import com.ankush.spotify.data.YouTubeMusicAccountClient
import com.ankush.spotify.data.YouTubeMusicAuthManager
import com.ankush.spotify.data.YouTubeMusicEngine
import com.ankush.spotify.playback.EqualizerManager
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.localization.ContentCountry
import org.schabi.newpipe.extractor.localization.Localization

class SpotifyApp : Application() {

    lateinit var database: LocalDatabase
        private set
    lateinit var settings: SettingsStore
        private set
    lateinit var engine: YouTubeMusicEngine
        private set
    lateinit var spotifyImport: SpotifyImportClient
        private set
    lateinit var ytAuth: YouTubeMusicAuthManager
        private set
    lateinit var ytAccount: YouTubeMusicAccountClient
        private set
    lateinit var lyrics: LyricsRepository
        private set
    lateinit var downloads: OfflineDownloadManager
        private set
    lateinit var localScanner: LocalMediaScanner
        private set
    lateinit var equalizer: EqualizerManager
        private set

    override fun onCreate() {
        super.onCreate()
        ytAuth = YouTubeMusicAuthManager(this)
        runCatching {
            NewPipe.init(
                OkHttpNewPipeDownloader(cookieProvider = { ytAuth.cookie }),
                Localization("en", "IN"),
                ContentCountry("IN"),
            )
        }
        database = LocalDatabase(this)
        settings = SettingsStore(this)
        engine = YouTubeMusicEngine()
        spotifyImport = SpotifyImportClient(engine)
        ytAccount = YouTubeMusicAccountClient(ytAuth)
        lyrics = LyricsRepository()
        downloads = OfflineDownloadManager(this, database, engine, settings)
        localScanner = LocalMediaScanner(this)
        equalizer = EqualizerManager(settings)
    }
}
