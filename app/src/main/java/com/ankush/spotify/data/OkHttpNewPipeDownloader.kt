package com.ankush.spotify.data

import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException
import java.io.IOException
import java.util.concurrent.TimeUnit

class OkHttpNewPipeDownloader(
    private val client: OkHttpClient = defaultClient(),
    private val cookieProvider: () -> String? = { null },
) : Downloader() {

    @Throws(IOException::class, ReCaptchaException::class)
    override fun execute(request: Request): Response {
        val bodyBytes = request.dataToSend()
        val requestBody = bodyBytes?.toRequestBody(null)
        val url = request.url()
        val method = request.httpMethod()

        val builder = okhttp3.Request.Builder()
            .method(method, requestBody)
            .url(url)
            .addHeader("User-Agent", USER_AGENT)

        request.headers().forEach { (key, values) ->
            builder.removeHeader(key)
            values.forEach { value -> builder.addHeader(key, value) }
        }

        if (request.headers()["Accept-Language"].isNullOrEmpty()) {
            builder.addHeader("Accept-Language", "en-IN,en;q=0.9,hi;q=0.8")
        }

        val isYouTubeHost = url.contains("youtube.com", ignoreCase = true)
        if (isYouTubeHost && request.headers()["Cookie"].isNullOrEmpty()) {
            cookieProvider()?.takeIf { it.isNotBlank() }?.let { cookie ->
                builder.addHeader("Cookie", cookie)
            }
        }

        client.newCall(builder.build()).execute().use { res ->
            if (res.code == 429) {
                throw ReCaptchaException("Rate limited (HTTP 429)", url)
            }
            val bodyString = res.body?.string()
            val latestUrl = res.request.url.toString()
            return Response(
                res.code,
                res.message,
                res.headers.toMultimap(),
                bodyString,
                latestUrl,
            )
        }
    }

    companion object {
        const val USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }
}
