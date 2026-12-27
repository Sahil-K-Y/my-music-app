package com.ankush.spotify.core.network

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import okhttp3.ConnectionPool
import okhttp3.Dns
import okhttp3.OkHttpClient
import java.net.Inet4Address
import java.net.InetAddress
import java.util.concurrent.TimeUnit

/**
 * Shared HTTP transport layer used across InnerTube, InnerTubeX, OkHttp
 * streaming, Coil images, Lyrics, and Spotify clients.
 */
object HttpStack {

    const val DESKTOP_CHROME_UA =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
            "(KHTML, like Gecko) Chrome/141.0.0.0 Safari/537.36"

    @Volatile
    var preferIpv4: Boolean = false

    private val ipv4AwareDns = object : Dns {
        override fun lookup(hostname: String): List<InetAddress> {
            val all = Dns.SYSTEM.lookup(hostname)
            if (!preferIpv4) return all
            val v4 = all.filterIsInstance<Inet4Address>()
            return if (v4.isNotEmpty()) v4 + all.filterNot { it is Inet4Address } else all
        }
    }

    val json: Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        explicitNulls = false
        encodeDefaults = true
    }

    val okHttp: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .dns(ipv4AwareDns)
            .connectionPool(ConnectionPool(8, 30, TimeUnit.SECONDS))
            .pingInterval(15, TimeUnit.SECONDS)
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    /**
     * Isolated pool + tight callTimeout for NewPipe failsafe HTML fetches so
     * a stalled watch page never blocks playback or poisons shared sockets.
     */
    val extractorOkHttp: OkHttpClient by lazy {
        okHttp.newBuilder()
            .connectionPool(ConnectionPool(4, 25, TimeUnit.SECONDS))
            .pingInterval(5, TimeUnit.SECONDS)
            .callTimeout(6, TimeUnit.SECONDS)
            .build()
    }

    val ktor: HttpClient by lazy {
        HttpClient(OkHttp) {
            engine { preconfigured = okHttp }
            install(ContentNegotiation) { json(json) }
            install(HttpTimeout) {
                requestTimeoutMillis = 25_000
                connectTimeoutMillis = 12_000
                socketTimeoutMillis = 20_000
            }
            expectSuccess = false
        }
    }
}
