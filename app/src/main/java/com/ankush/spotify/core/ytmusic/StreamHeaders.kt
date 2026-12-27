package com.ankush.spotify.core.ytmusic

import com.ankush.spotify.core.network.HttpStack
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.util.Locale

/**
 * Matches request headers and byte-range chunk sizes to the client encoded in
 * a googlevideo stream URL's `c=`/`cver=` query parameters so fetches are not
 * throttled or refused with HTTP 403.
 */
object StreamHeaders {

    data class Identity(
        val userAgent: String,
        val origin: String? = null,
    ) {
        fun toHeaders(): Map<String, String> = buildMap {
            put("User-Agent", userAgent)
            origin?.let {
                put("Origin", it)
                put("Referer", "$it/")
            }
        }
    }

    private const val MUSIC_ORIGIN = "https://music.youtube.com"
    private const val YOUTUBE_ORIGIN = "https://www.youtube.com"

    private val IOS = Identity(
        userAgent = "com.google.ios.youtube/21.26.4 (iPhone16,2; U; CPU iOS 18_3_2 like Mac OS X;)",
    )
    private val ANDROID = Identity(
        userAgent = "com.google.android.youtube/21.26.364 (Linux; U; Android 15; en_US; Pixel 9 Pro; Build/AP4A.250205.002; Cronet/132.0.6834.79) gzip",
    )
    private val ANDROID_MUSIC = Identity(
        userAgent = "com.google.android.apps.youtube.music/8.39.42 (Linux; U; Android 15; en_US; Pixel 9 Pro; Build/AP4A.250205.002) gzip",
    )
    private val ANDROID_VR = Identity(
        userAgent = "com.google.android.apps.youtube.vr.oculus/1.65.10 (Linux; U; Android 12L; eureka-user Build/SQ3A.220605.009.A1) gzip",
    )
    private val WEB_REMIX = Identity(
        userAgent = HttpStack.DESKTOP_CHROME_UA,
        origin = MUSIC_ORIGIN,
    )
    private val WEB = Identity(
        userAgent = HttpStack.DESKTOP_CHROME_UA,
        origin = YOUTUBE_ORIGIN,
    )
    private val TVHTML5 = Identity(
        userAgent = "Mozilla/5.0 (SMART-TV; Linux; Tizen 4.0.0.2) AppleWebKit/605.1.15 (KHTML, like Gecko) SamsungBrowser/9.2 TV Safari/605.1.15",
        origin = YOUTUBE_ORIGIN,
    )

    fun headersFor(url: String): Map<String, String> {
        val parsed = url.toHttpUrlOrNull() ?: return IOS.toHeaders()
        val client = parsed.queryParameter("c")?.uppercase(Locale.ROOT) ?: return IOS.toHeaders()
        return when {
            client.startsWith("IOS") -> IOS
            client == "ANDROID_VR" -> ANDROID_VR
            client == "ANDROID_MUSIC" -> ANDROID_MUSIC
            client.startsWith("ANDROID") -> ANDROID
            client.startsWith("TVHTML5") -> TVHTML5
            client == "WEB_REMIX" -> WEB_REMIX
            client.startsWith("WEB") || client == "MWEB" -> WEB
            else -> IOS
        }.toHeaders()
    }

    fun rangeChunkBytesFor(url: String): Long {
        val parsed = url.toHttpUrlOrNull() ?: return DEFAULT_CHUNK_BYTES
        if (!parsed.host.endsWith("googlevideo.com")) return Long.MAX_VALUE
        val client = parsed.queryParameter("c")?.uppercase(Locale.ROOT)
        return if (client == "ANDROID_VR" || client?.startsWith("TVHTML5_SIMPLY") == true) {
            NARROW_CHUNK_BYTES
        } else {
            DEFAULT_CHUNK_BYTES
        }
    }

    private const val DEFAULT_CHUNK_BYTES = 1024L * 1024L
    private const val NARROW_CHUNK_BYTES = 512L * 1024L
}
