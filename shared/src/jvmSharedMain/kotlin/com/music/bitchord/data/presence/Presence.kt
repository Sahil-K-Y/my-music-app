package com.music.bitchord.data.presence

import com.music.bitchord.data.DebugLog
import com.music.bitchord.data.Http
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit
import kotlin.random.Random

enum class PresencePlatform(val wire: String) { Android("android"), Pc("pc") }

/**
 * Tells the BitChord server this install is open, so it can publish how many
 * apps are open right now (`GET /api/stats/live`).
 *
 * While open, one small POST goes out every few minutes. The server sets the
 * interval in each reply, so it can slow every client down without an update.
 * Closing sends one more POST so the count drops straight away; if that one is
 * lost, the server forgets the install a minute or two after its last ping.
 *
 * Only a random per-install UUID and the platform are sent, never anything
 * about the listener or what they play. This always goes to the official
 * server, not a custom Listen Together one, so the public count is only ours.
 */
class Presence(
    private val platform: PresencePlatform,
    private val installId: String,
    private val endpoint: String = ENDPOINT,
    private val enabled: Boolean = false,
) {
    private val open = MutableStateFlow(false)
    @Volatile private var announced = false
    @Volatile private var intervalSec = DEFAULT_INTERVAL_SEC

    init {
        // Standalone build: live presence pings are permanently disabled.
    }

    fun setOpen(isOpen: Boolean) {
        // Disabled in standalone build.
    }

    fun closeBlocking() {
        // Disabled in standalone build.
    }

    private fun nextDelayMs(): Long {
        val base = intervalSec.coerceIn(MIN_INTERVAL_SEC, MAX_INTERVAL_SEC) * 1000L
        return base + Random.nextLong(-base / 10, base / 10 + 1)
    }

    private fun send(open: Boolean, timeoutSec: Long = 15) {
        if (endpoint.isBlank()) return
        val body = buildJsonObject {
            put("id", installId)
            put("platform", platform.wire)
            put("open", open)
        }.toString().toRequestBody(JSON)
        val request = Request.Builder().url(endpoint).post(body).build()
        if (open) announced = true
        try {
            val call = Http.client.newCall(request)
            call.timeout().timeout(timeoutSec, TimeUnit.SECONDS)
            call.execute().use { response ->
                if (!open) announced = false
                if (!response.isSuccessful) {
                    DebugLog.w(TAG, "presence ping refused: HTTP ${response.code}")
                    return
                }
                val text = response.body?.string().orEmpty()
                runCatching { Json.parseToJsonElement(text).jsonObject["intervalSec"]?.jsonPrimitive?.intOrNull }
                    .getOrNull()
                    ?.let { intervalSec = it }
            }
        } catch (e: Exception) {
            DebugLog.d(TAG, "presence ping failed: ${e.message}")
        }
    }

    companion object {
        const val ENDPOINT = ""
        private const val TAG = "Presence"
        private const val DEFAULT_INTERVAL_SEC = 300
        private const val MIN_INTERVAL_SEC = 60
        private const val MAX_INTERVAL_SEC = 3600
        private const val CLOSE_DEBOUNCE_MS = 2_000L
        private val JSON = "application/json".toMediaType()
    }
}
