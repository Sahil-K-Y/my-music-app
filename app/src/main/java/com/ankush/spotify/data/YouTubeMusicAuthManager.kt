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
    val avatarUrl: String = "",
    val syncedLikedCount: Int = 0,
    val syncedPlaylistCount: Int = 0,
    val syncedAlbumCount: Int = 0,
    val syncedArtistCount: Int = 0,
    val lastSyncTimeMs: Long = 0L,
    val lastError: String? = null,
)

class YouTubeMusicAuthManager(context: Context) {

    private val prefs = context.getSharedPreferences("yt_music_auth", Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(readState())
    val state: StateFlow<YtAccountState> = _state.asStateFlow()

    val cookie: String?
        get() = prefs.getString(KEY_COOKIE, null)?.takeIf { it.isNotBlank() }

    val visitorData: String?
        get() = prefs.getString(KEY_VISITOR_DATA, null)?.takeIf { it.isNotBlank() }

    val dataSyncId: String?
        get() = prefs.getString(KEY_DATA_SYNC_ID, null)?.takeIf { it.isNotBlank() }

    val clientVersion: String
        get() = prefs.getString(KEY_CLIENT_VERSION, null)?.takeIf { it.isNotBlank() } ?: DEFAULT_CLIENT_VERSION

    val authUser: String
        get() = prefs.getString(KEY_AUTH_USER, null)?.takeIf { it.isNotBlank() } ?: "0"

    val pageId: String?
        get() = prefs.getString(KEY_PAGE_ID, null)?.takeIf { it.isNotBlank() }

    val isSignedIn: Boolean
        get() = _state.value.isSignedIn && !cookie.isNullOrBlank()

    fun saveSession(
        rawCookie: String,
        visitorData: String? = null,
        dataSyncId: String? = null,
        clientVersion: String? = null,
        authUser: String? = null,
        pageId: String? = null,
        displayName: String = "",
        handle: String = "",
    ) {
        val cleaned = rawCookie.trim()
        if (cleaned.isEmpty()) return
        prefs.edit().apply {
            putString(KEY_COOKIE, cleaned)
            if (!visitorData.isNullOrBlank()) putString(KEY_VISITOR_DATA, visitorData.trim())
            if (!dataSyncId.isNullOrBlank()) putString(KEY_DATA_SYNC_ID, dataSyncId.trim())
            if (!clientVersion.isNullOrBlank()) putString(KEY_CLIENT_VERSION, clientVersion.trim())
            if (!authUser.isNullOrBlank()) putString(KEY_AUTH_USER, authUser.trim())
            if (!pageId.isNullOrBlank()) putString(KEY_PAGE_ID, pageId.trim())
            if (displayName.isNotBlank()) putString(KEY_NAME, displayName.trim())
            if (handle.isNotBlank()) putString(KEY_HANDLE, handle.trim())
            remove(KEY_LAST_ERROR)
        }.apply()
        _state.value = readState()
    }

    fun updateClientConfig(
        visitorData: String? = null,
        dataSyncId: String? = null,
        clientVersion: String? = null,
        pageId: String? = null,
    ) {
        prefs.edit().apply {
            if (!visitorData.isNullOrBlank()) putString(KEY_VISITOR_DATA, visitorData.trim())
            if (!dataSyncId.isNullOrBlank()) putString(KEY_DATA_SYNC_ID, dataSyncId.trim())
            if (!clientVersion.isNullOrBlank()) putString(KEY_CLIENT_VERSION, clientVersion.trim())
            if (!pageId.isNullOrBlank()) putString(KEY_PAGE_ID, pageId.trim())
        }.apply()
    }

    fun updateProfile(displayName: String, handle: String = "", avatarUrl: String = "") {
        prefs.edit().apply {
            if (displayName.isNotBlank()) putString(KEY_NAME, displayName.trim())
            if (handle.isNotBlank()) putString(KEY_HANDLE, handle.trim())
            if (avatarUrl.isNotBlank()) putString(KEY_AVATAR, avatarUrl.trim())
        }.apply()
        _state.value = readState()
    }

    fun recordSync(
        likedCount: Int,
        playlistCount: Int,
        albumCount: Int = _state.value.syncedAlbumCount,
        artistCount: Int = _state.value.syncedArtistCount,
        error: String? = null,
    ) {
        prefs.edit().apply {
            putInt(KEY_LIKED_COUNT, likedCount)
            putInt(KEY_PLAYLIST_COUNT, playlistCount)
            putInt(KEY_ALBUM_COUNT, albumCount)
            putInt(KEY_ARTIST_COUNT, artistCount)
            putLong(KEY_LAST_SYNC, System.currentTimeMillis())
            if (error.isNullOrBlank()) remove(KEY_LAST_ERROR) else putString(KEY_LAST_ERROR, error)
        }.apply()
        _state.value = readState()
    }

    fun setLastError(error: String?) {
        prefs.edit().apply {
            if (error.isNullOrBlank()) remove(KEY_LAST_ERROR) else putString(KEY_LAST_ERROR, error)
        }.apply()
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
        val timestamp = System.currentTimeMillis() / 1000L
        val parts = mutableListOf<String>()

        fun sha1Token(prefix: String, value: String) {
            val digest = MessageDigest.getInstance("SHA-1")
                .digest("$timestamp $value $origin".toByteArray(Charsets.UTF_8))
                .joinToString("") { "%02x".format(it) }
            parts += "$prefix ${timestamp}_$digest"
        }

        val sapisid = extractCookieValue(raw, "SAPISID")
            ?: extractCookieValue(raw, "__Secure-3PAPISID")
        val p1 = extractCookieValue(raw, "__Secure-1PAPISID")
        val p3 = extractCookieValue(raw, "__Secure-3PAPISID") ?: sapisid

        if (!sapisid.isNullOrBlank()) sha1Token("SAPISIDHASH", sapisid)
        if (!p1.isNullOrBlank()) sha1Token("SAPISID1PHASH", p1)
        if (!p3.isNullOrBlank()) sha1Token("SAPISID3PHASH", p3)

        return if (parts.isEmpty()) null else parts.joinToString(" ")
    }

    private fun readState(): YtAccountState {
        val hasCookie = !prefs.getString(KEY_COOKIE, null).isNullOrBlank()
        return YtAccountState(
            isSignedIn = hasCookie,
            displayName = prefs.getString(KEY_NAME, "")?.ifBlank { "YouTube Music Account" } ?: "YouTube Music Account",
            handle = prefs.getString(KEY_HANDLE, "").orEmpty(),
            avatarUrl = prefs.getString(KEY_AVATAR, "").orEmpty(),
            syncedLikedCount = prefs.getInt(KEY_LIKED_COUNT, 0),
            syncedPlaylistCount = prefs.getInt(KEY_PLAYLIST_COUNT, 0),
            syncedAlbumCount = prefs.getInt(KEY_ALBUM_COUNT, 0),
            syncedArtistCount = prefs.getInt(KEY_ARTIST_COUNT, 0),
            lastSyncTimeMs = prefs.getLong(KEY_LAST_SYNC, 0L),
            lastError = prefs.getString(KEY_LAST_ERROR, null),
        )
    }

    companion object {
        const val ORIGIN = "https://music.youtube.com"
        const val DEFAULT_CLIENT_VERSION = "1.20261201.01.00"
        private const val KEY_COOKIE = "cookie"
        private const val KEY_VISITOR_DATA = "visitor_data"
        private const val KEY_DATA_SYNC_ID = "data_sync_id"
        private const val KEY_CLIENT_VERSION = "client_version"
        private const val KEY_AUTH_USER = "auth_user"
        private const val KEY_PAGE_ID = "page_id"
        private const val KEY_NAME = "display_name"
        private const val KEY_HANDLE = "handle"
        private const val KEY_AVATAR = "avatar_url"
        private const val KEY_LIKED_COUNT = "liked_count"
        private const val KEY_PLAYLIST_COUNT = "playlist_count"
        private const val KEY_ALBUM_COUNT = "album_count"
        private const val KEY_ARTIST_COUNT = "artist_count"
        private const val KEY_LAST_SYNC = "last_sync"
        private const val KEY_LAST_ERROR = "last_error"

        fun hasAuthCookie(rawCookie: String?): Boolean {
            if (rawCookie.isNullOrBlank()) return false
            val hasSapisid = !extractCookieValue(rawCookie, "SAPISID").isNullOrBlank() ||
                !extractCookieValue(rawCookie, "__Secure-3PAPISID").isNullOrBlank() ||
                !extractCookieValue(rawCookie, "__Secure-1PAPISID").isNullOrBlank()
            val hasSid = !extractCookieValue(rawCookie, "SID").isNullOrBlank() ||
                !extractCookieValue(rawCookie, "__Secure-3PSID").isNullOrBlank() ||
                !extractCookieValue(rawCookie, "LOGIN_INFO").isNullOrBlank()
            return hasSapisid && hasSid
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
