package com.ankush.spotify.core.ytmusic

import android.content.Context
import android.content.SharedPreferences
import com.ankush.spotify.core.model.AudioQuality
import com.ankush.spotify.core.network.HttpStack
import com.metrolist.innertubex.InnerTube
import com.metrolist.innertubex.cipher.PlayerConfigRepository
import com.metrolist.innertubex.cipher.RemotePlayerConfigStore
import com.metrolist.innertubex.cipher.YouTubeCipherService
import com.metrolist.innertubex.extraction.AudioQuality as ItxQuality
import com.metrolist.innertubex.extraction.ContentHints
import com.metrolist.innertubex.extraction.InnerTubeExtractor
import com.metrolist.innertubex.extraction.YtConfigParserImpl
import com.metrolist.innertubex.extraction.generateClientPlaybackNonce
import com.metrolist.innertubex.models.YouTubeLocale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.RequestBody.Companion.toRequestBody
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.exceptions.AgeRestrictedContentException
import org.schabi.newpipe.extractor.exceptions.GeographicRestrictionException
import org.schabi.newpipe.extractor.exceptions.PaidContentException
import org.schabi.newpipe.extractor.exceptions.PrivateContentException
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException
import org.schabi.newpipe.extractor.exceptions.YoutubeMusicPremiumContentException
import org.schabi.newpipe.extractor.stream.AudioStream
import org.schabi.newpipe.extractor.stream.DeliveryMethod
import java.io.IOException
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

data class ResolvedStream(
    val videoId: String,
    val url: String,
    val headers: Map<String, String>,
    val mimeType: String?,
    val kbps: Int,
    val loudnessDb: Double?,
    val resolvedAtMs: Long = System.currentTimeMillis(),
)

class PermanentlyUnplayableException(message: String) : IOException(message)

/**
 * Resolves playable YouTube Music audio stream URLs:
 * 1. InnerTubeX + QuackJS pure-Kotlin cipher solver (fast, multi-client catalog).
 * 2. NewPipeExtractor v0.26.3 failsafe (isolated pool, 6s call timeout, /next skipped).
 * 3. Header matching + URL byte-probe + request coalescing + TTL caches.
 */
class StreamEngine(
    context: Context,
    private val ytEngine: YtMusicEngine,
    private val session: YtSessionStore,
    private val qualityProvider: () -> AudioQuality,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val configPrefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("itx_player_cfg", Context.MODE_PRIVATE)

    private val configRepo = object : PlayerConfigRepository {
        override val enabled: Boolean = true
        override val sourceUrl: String = DEFAULT_CONFIG_URL
        override val defaultSourceUrl: String = DEFAULT_CONFIG_URL
        override var cachedJson: String
            get() = configPrefs.getString("json", "").orEmpty()
            set(value) { configPrefs.edit().putString("json", value).apply() }
        override var cachedAtMs: Long
            get() = configPrefs.getLong("at", 0L)
            set(value) { configPrefs.edit().putLong("at", value).apply() }
        override var cachedSourceUrl: String
            get() = configPrefs.getString("src", "").orEmpty()
            set(value) { configPrefs.edit().putString("src", value).apply() }
        override var cachedEtag: String
            get() = configPrefs.getString("etag", "").orEmpty()
            set(value) { configPrefs.edit().putString("etag", value).apply() }
    }

    private val itxClient = InnerTube(httpClient = HttpStack.ktor)
    private val remoteStore = RemotePlayerConfigStore(HttpStack.ktor, configRepo)
    private val cipherService = YouTubeCipherService(HttpStack.ktor, remoteStore)
    private val extractor = InnerTubeExtractor(
        configParser = YtConfigParserImpl(HttpStack.ktor, itxClient, remoteStore, cipherService = cipherService),
        cipherService = cipherService,
        innerTube = itxClient,
    )

    private val urlCache = ConcurrentHashMap<String, ResolvedStream>()
    private val headersByUrl = ConcurrentHashMap<String, Map<String, String>>()
    private val unplayableCache = ConcurrentHashMap<String, Pair<Long, String>>()
    private val inFlight = ConcurrentHashMap<String, Deferred<ResolvedStream>>()
    private val loudnessById = ConcurrentHashMap<String, Double>()

    @Volatile private var newPipeReady = false

    fun prewarmAsync() {
        scope.launch {
            runCatching {
                syncItxSession()
                ytEngine.ensureVisitorData()
                extractor.prewarm()
            }
        }
    }

    fun onAccountChanged() {
        urlCache.clear()
        unplayableCache.clear()
        prewarmAsync()
    }

    fun clearCaches() {
        urlCache.clear()
        headersByUrl.clear()
        unplayableCache.clear()
    }

    fun invalidate(videoId: String) {
        urlCache.remove(videoId)
    }

    fun headersFor(url: String): Map<String, String> =
        headersByUrl[url] ?: StreamHeaders.headersFor(url)

    fun loudnessDbFor(videoId: String): Double? = loudnessById[videoId]

    suspend fun resolve(videoId: String, bypassCache: Boolean = false): ResolvedStream {
        if (!bypassCache) {
            urlCache[videoId]?.takeIf { System.currentTimeMillis() - it.resolvedAtMs < URL_TTL_MS }?.let {
                return it
            }
            unplayableCache[videoId]?.let { (until, reason) ->
                if (System.currentTimeMillis() < until) throw PermanentlyUnplayableException(reason)
                unplayableCache.remove(videoId)
            }
        }

        val deferred = inFlight.computeIfAbsent(videoId) {
            scope.async {
                try {
                    resolveUncached(videoId)
                } finally {
                    inFlight.remove(videoId)
                }
            }
        }
        return deferred.await()
    }

    private suspend fun resolveUncached(videoId: String): ResolvedStream {
        syncItxSession()
        val quality = qualityProvider()
        val itxError = try {
            val stream = resolveWithInnerTubeX(videoId, quality)
            if (stream != null && probeUrl(stream.url, stream.headers)) {
                return remember(stream)
            }
            null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            e
        }

        // Failsafe: NewPipeExtractor v0.26.3 on an isolated timed pool.
        val npStream = resolveWithNewPipe(videoId, quality)
        if (npStream != null && probeUrl(npStream.url, npStream.headers)) {
            return remember(npStream)
        }

        if (itxError?.message?.contains("AGE", true) == true || itxError?.message?.contains("LOGIN", true) == true) {
            val reason = "Age-restricted or login required on YouTube Music"
            rememberUnplayable(videoId, reason)
            throw PermanentlyUnplayableException(reason)
        }
        throw IOException(itxError?.message ?: "Could not load playable audio for this track")
    }

    private suspend fun resolveWithInnerTubeX(videoId: String, quality: AudioQuality): ResolvedStream? {
        val itxQuality = when (quality) {
            AudioQuality.LOW -> ItxQuality.LOW
            AudioQuality.NORMAL -> ItxQuality.AUTO
            AudioQuality.HIGH -> ItxQuality.HIGH
            AudioQuality.AUTO -> ItxQuality.AUTO
        }
        val hints = ContentHints(wantVideo = false)
            .withStreamCapabilities(allowHls = false, allowSabr = false, allowBoundedRange = true)

        val extracted = extractor.extract(
            videoId = videoId,
            hints = hints,
            audioQuality = itxQuality,
            clientPlaybackNonce = generateClientPlaybackNonce(),
        ) ?: return null

        val url = extracted.audioUrl
        if (url.isBlank() || extracted.sabrBootstrap != null) return null
        val headers = extracted.headers.ifEmpty { StreamHeaders.headersFor(url) }
        return ResolvedStream(
            videoId = videoId,
            url = url,
            headers = headers,
            mimeType = extracted.mimeType,
            kbps = (extracted.bitrate ?: 0) / 1000,
            loudnessDb = extracted.loudnessDb,
        )
    }

    private suspend fun resolveWithNewPipe(videoId: String, quality: AudioQuality): ResolvedStream? =
        withContext(Dispatchers.IO) {
            ensureNewPipe()
            try {
                val info = ServiceList.YouTube.getStreamExtractor("https://music.youtube.com/watch?v=$videoId")
                info.fetchPage()
                val candidates = info.audioStreams.filter {
                    it.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP && !it.content.isNullOrBlank()
                }
                val chosen = pickAudioStream(candidates, quality) ?: return@withContext null
                val url = chosen.content
                ResolvedStream(
                    videoId = videoId,
                    url = url,
                    headers = StreamHeaders.headersFor(url),
                    mimeType = chosen.format?.mimeType,
                    kbps = chosen.averageBitrate.coerceAtLeast(0),
                    loudnessDb = null,
                )
            } catch (e: AgeRestrictedContentException) {
                rememberUnplayable(videoId, "Age-restricted track — sign in to YouTube Music")
                throw PermanentlyUnplayableException("Age-restricted track")
            } catch (e: GeographicRestrictionException) {
                rememberUnplayable(videoId, "Not available in your region")
                throw PermanentlyUnplayableException("Region restricted")
            } catch (e: PrivateContentException) {
                rememberUnplayable(videoId, "Private or deleted track")
                throw PermanentlyUnplayableException("Private track")
            } catch (e: PaidContentException) {
                rememberUnplayable(videoId, "Paid content unavailable")
                throw PermanentlyUnplayableException("Paid content")
            } catch (e: YoutubeMusicPremiumContentException) {
                rememberUnplayable(videoId, "Requires YouTube Music Premium")
                throw PermanentlyUnplayableException("Premium required")
            } catch (e: ReCaptchaException) {
                null
            } catch (e: Exception) {
                null
            }
        }

    private fun pickAudioStream(streams: List<AudioStream>, quality: AudioQuality): AudioStream? {
        if (streams.isEmpty()) return null
        val withinCap = streams.filter { it.averageBitrate in 1..quality.maxKbps }
        val pool = withinCap.ifEmpty { streams }
        return pool.maxByOrNull { s ->
            val opusBonus = if (s.format?.mimeType?.contains("webm", true) == true) 12 else 0
            s.averageBitrate + opusBonus
        }
    }

    private suspend fun probeUrl(url: String, headers: Map<String, String>): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                val req = okhttp3.Request.Builder()
                    .url(url)
                    .header("Range", "bytes=0-1")
                    .apply { headers.forEach { (k, v) -> header(k, v) } }
                    .get()
                    .build()
                HttpStack.okHttp.newCall(req).execute().use { res ->
                    res.code in 200..299 || res.code == 206
                }
            }.getOrDefault(false)
        }

    private suspend fun syncItxSession() {
        itxClient.cookie = session.cookie
        itxClient.visitorData = ytEngine.ensureVisitorData()
        val lang = Locale.getDefault().language.ifBlank { "en" }
        val reg = Locale.getDefault().country.takeIf { it.length == 2 } ?: "IN"
        itxClient.locale = YouTubeLocale(gl = reg, hl = lang)
    }

    private fun remember(stream: ResolvedStream): ResolvedStream {
        if (urlCache.size > 200) urlCache.clear()
        if (headersByUrl.size > 250) headersByUrl.clear()
        urlCache[stream.videoId] = stream
        headersByUrl[stream.url] = stream.headers
        stream.loudnessDb?.let { loudnessById[stream.videoId] = it }
        return stream
    }

    private fun rememberUnplayable(videoId: String, reason: String) {
        unplayableCache[videoId] = (System.currentTimeMillis() + UNPLAYABLE_TTL_MS) to reason
    }

    private fun ensureNewPipe() {
        if (newPipeReady) return
        synchronized(this) {
            if (newPipeReady) return
            NewPipe.init(object : Downloader() {
                override fun execute(request: Request): Response {
                    // Skip /youtubei/v1/next — we fetch radio queues ourselves and /next often stalls NewPipe.
                    if ("/youtubei/v1/next" in request.url()) {
                        return Response(200, "OK", emptyMap(), EMPTY_NEXT_JSON, request.url())
                    }
                    val builder = okhttp3.Request.Builder()
                        .url(request.url())
                        .method(request.httpMethod(), request.dataToSend()?.toRequestBody())
                    var hasUa = false
                    request.headers().forEach { (k, vals) ->
                        if (k.equals("User-Agent", true) && vals.isNotEmpty()) hasUa = true
                        vals.forEach { builder.addHeader(k, it) }
                    }
                    if (!hasUa) builder.header("User-Agent", HttpStack.DESKTOP_CHROME_UA)
                    val isYtHost = request.url().contains("youtube.com")
                    if (isYtHost) {
                        session.cookie?.let { builder.header("Cookie", it) }
                    }
                    val res = HttpStack.extractorOkHttp.newCall(builder.build()).execute()
                    if (res.code == 429) {
                        res.close()
                        throw ReCaptchaException("Rate limited", request.url())
                    }
                    return Response(
                        res.code,
                        res.message,
                        res.headers.toMultimap(),
                        res.body?.string(),
                        res.request.url.toString(),
                    )
                }
            })
            newPipeReady = true
        }
    }

    private companion object {
        const val DEFAULT_CONFIG_URL =
            "https://raw.githubusercontent.com/MetrolistGroup/faraday/main/config/player_config.json"
        const val EMPTY_NEXT_JSON =
            """{"responseContext":{},"contents":{},"currentVideoEndpoint":{},"trackingParams":""}"""
        const val URL_TTL_MS = 4 * 3_600_000L
        const val UNPLAYABLE_TTL_MS = 10 * 60_000L
    }
}
