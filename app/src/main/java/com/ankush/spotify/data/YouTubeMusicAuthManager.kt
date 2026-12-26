package com.ankush.spotify.data

import android.content.Context
import android.webkit.CookieManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.security.MessageDigest

data class YtAccountState(
    val isSignedIn: Boolean = false,
    val displayName: String = "",
    val handle: String = "",
    val syncedLikedCount: Int = 0,
    val syncedPlaylistCount: Int = 0,
    val lastSyncTimeMs: Long = 0L,
)

class YouTubeMusicAuthManager(context: Context) {

    private val prefs = context.getSharedPreferences("yt_music_auth", Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(readState())
    val state: StateFlow<YtAccountState> = _state.asStateFlow()

    val cookie: String?
        get() = prefs.getString(KEY_COOKIE, null)?.takeIf { it.isNotBlank() }

    val isSignedIn: Boolean
        get() = _state.value.isSignedIn && !cookie.isNullOrBlank()

    fun saveSession(rawCookie: String, displayName: String = "", handle: String = "") {
        val cleaned = rawCookie.trim()
        if (cleaned.isEmpty()) return
        prefs.edit()
            .putString(KEY_COOKIE, cleaned)
            .apply {
                if (displayName.isNotBlank()) putString(KEY_NAME, displayName.trim())
                if (handle.isNotBlank()) putString(KEY_HANDLE, handle.trim())
            }
            .apply()
        _state.value = readState()
    }

    fun updateProfile(displayName: String, handle: String = "") {
        prefs.edit()
            .apply {
                if (displayName.isNotBlank()) putString(KEY_NAME, displayName.trim())
                if (handle.isNotBlank()) putString(KEY_HANDLE, handle.trim())
            }
            .apply()
        _state.value = readState()
    }

    fun recordSync(likedCount: Int, playlistCount: Int) {
        prefs.edit()
            .putInt(KEY_LIKED_COUNT, likedCount)
            .putInt(KEY_PLAYLIST_COUNT, playlistCount)
            .putLong(KEY_LAST_SYNC, System.currentTimeMillis())
            .apply()
        _state.value = readState()
    }

    fun signOut() {
        runCatching {
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
        }
        prefs.edit().clear().apply()
        _state.value = YtAccountState()
    }

    fun buildAuthorizationHeader(origin: String = ORIGIN): String? {
        val raw = cookie ?: return null
        val sapisid = extractCookieValue(raw, "SAPISID")
            ?: extractCookieValue(raw, "__Secure-3PAPISID")
            ?: extractCookieValue(raw, "__Secure-1PAPISID")
            ?: return null
        val timestamp = System.currentTimeMillis() / 1000L
        val digest = MessageDigest.getInstance("SHA-1")
            .digest("$timestamp $sapisid $origin".toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        return "SAPISIDHASH ${timestamp}_$digest"
    }

    private fun readState(): YtAccountState {
        val hasCookie = !prefs.getString(KEY_COOKIE, null).isNullOrBlank()
        return YtAccountState(
            isSignedIn = hasCookie,
            displayName = prefs.getString(KEY_NAME, "")?.ifBlank { "YouTube Music Account" } ?: "YouTube Music Account",
            handle = prefs.getString(KEY_HANDLE, "").orEmpty(),
            syncedLikedCount = prefs.getInt(KEY_LIKED_COUNT, 0),
            syncedPlaylistCount = prefs.getInt(KEY_PLAYLIST_COUNT, 0),
            lastSyncTimeMs = prefs.getLong(KEY_LAST_SYNC, 0L),
        )
    }

    companion object {
        const val ORIGIN = "https://music.youtube.com"
        private const val KEY_COOKIE = "cookie"
        private const val KEY_NAME = "display_name"
        private const val KEY_HANDLE = "handle"
        private const val KEY_LIKED_COUNT = "liked_count"
        private const val KEY_PLAYLIST_COUNT = "playlist_count"
        private const val KEY_LAST_SYNC = "last_sync"

        fun hasAuthCookie(rawCookie: String?): Boolean {
            if (rawCookie.isNullOrBlank()) return false
            return !extractCookieValue(rawCookie, "SAPISID").isNullOrBlank() ||
                !extractCookieValue(rawCookie, "__Secure-3PAPISID").isNullOrBlank() ||
                !extractCookieValue(rawCookie, "__Secure-1PAPISID").isNullOrBlank()
        }

        fun extractCookieValue(rawCookie: String, key: String): String? {
            return rawCookie.split(";")
                .map { it.trim() }
                .firstOrNull { it.startsWith("$key=") }
                ?.substringAfter("$key=")
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
        }
    }
}
