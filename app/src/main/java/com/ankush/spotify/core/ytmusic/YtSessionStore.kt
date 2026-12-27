package com.ankush.spotify.core.ytmusic

import android.content.Context
import android.content.SharedPreferences
import com.ankush.spotify.core.model.AccountProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class YtCapturedSession(
    val cookie: String,
    val dataSyncId: String? = null,
    val pageId: String? = null,
    val authUser: String? = null,
    val visitorData: String? = null,
    val clientVersion: String? = null,
)

data class YtSessionSnapshot(
    val isSignedIn: Boolean = false,
    val displayName: String = "",
    val handle: String? = null,
    val avatarUrl: String? = null,
    val activeChannelName: String? = null,
    val lastSyncMs: Long = 0L,
    val likedCount: Int = 0,
    val playlistCount: Int = 0,
    val albumCount: Int = 0,
    val artistCount: Int = 0,
    val lastError: String? = null,
)

fun normalizeDataSyncId(raw: String?): String? {
    val trimmed = raw?.trim().orEmpty()
    if (trimmed.isEmpty()) return null
    if (!trimmed.contains("||")) return trimmed
    return trimmed.substringAfter("||").takeIf { it.isNotBlank() }
        ?: trimmed.substringBefore("||").takeIf { it.isNotBlank() }
}

fun extractSapisid(cookieHeader: String): String? {
    val jar = cookieHeader.split(';')
        .mapNotNull { entry ->
            val name = entry.substringBefore('=').trim()
            val value = entry.substringAfter('=', "").trim()
            if (name.isEmpty() || value.isEmpty()) null else name to value
        }
        .toMap()
    return listOf("SAPISID", "__Secure-3PAPISID", "__Secure-1PAPISID")
        .firstNotNullOfOrNull { jar[it] }
}

fun hasYouTubeAuthCookie(cookieHeader: String?): Boolean {
    if (cookieHeader.isNullOrBlank()) return false
    return extractSapisid(cookieHeader) != null
}

/**
 * Persists the user's YouTube Music session, active brand-channel override,
 * visitor data, and account sync metadata.
 */
class YtSessionStore(context: Context) {

    private val prefs: SharedPreferences = SafePrefs.open(context, "yt_music_session")

    private val _state = MutableStateFlow(readSnapshot())
    val state: StateFlow<YtSessionSnapshot> = _state.asStateFlow()

    val cookie: String?
        get() = prefs.getString(KEY_COOKIE, null)?.takeIf { it.isNotBlank() }

    val isSignedIn: Boolean
        get() = hasYouTubeAuthCookie(cookie)

    val dataSyncId: String?
        get() = overrideDataSyncId ?: prefs.getString(KEY_DATASYNC_ID, null)?.takeIf { it.isNotBlank() }

    val pageId: String?
        get() = overridePageId ?: prefs.getString(KEY_PAGE_ID, null)?.takeIf { it.isNotBlank() }

    val authUser: String
        get() = overrideAuthUser ?: prefs.getString(KEY_AUTH_USER, null)?.takeIf { it.isNotBlank() } ?: "0"

    val visitorData: String?
        get() = prefs.getString(KEY_VISITOR_DATA, null)?.takeIf { it.isNotBlank() }

    val visitorDataIsSessionBound: Boolean
        get() = prefs.getBoolean(KEY_VISITOR_BOUND, false)

    val clientVersion: String?
        get() = prefs.getString(KEY_CLIENT_VERSION, null)?.takeIf { it.isNotBlank() }

    private val overrideDataSyncId: String?
        get() = prefs.getString(KEY_OVERRIDE_DATASYNC, null)?.takeIf { it.isNotBlank() }

    private val overridePageId: String?
        get() = prefs.getString(KEY_OVERRIDE_PAGE_ID, null)?.takeIf { it.isNotBlank() }

    private val overrideAuthUser: String?
        get() = prefs.getString(KEY_OVERRIDE_AUTH_USER, null)?.takeIf { it.isNotBlank() }

    val hasChannelOverride: Boolean
        get() = prefs.getBoolean(KEY_HAS_OVERRIDE, false)

    fun saveSession(session: YtCapturedSession) {
        prefs.edit()
            .putString(KEY_COOKIE, session.cookie.trim())
            .putString(KEY_DATASYNC_ID, normalizeDataSyncId(session.dataSyncId))
            .putString(KEY_PAGE_ID, session.pageId?.takeIf { it.isNotBlank() })
            .putString(KEY_AUTH_USER, session.authUser?.takeIf { it.isNotBlank() } ?: "0")
            .apply {
                session.visitorData?.takeIf { it.isNotBlank() }?.let {
                    putString(KEY_VISITOR_DATA, it)
                    putBoolean(KEY_VISITOR_BOUND, true)
                }
                session.clientVersion?.takeIf { it.isNotBlank() }?.let {
                    putString(KEY_CLIENT_VERSION, it)
                }
            }
            .putBoolean(KEY_HAS_OVERRIDE, false)
            .remove(KEY_OVERRIDE_DATASYNC)
            .remove(KEY_OVERRIDE_PAGE_ID)
            .remove(KEY_OVERRIDE_AUTH_USER)
            .remove(KEY_CHANNEL_NAME)
            .remove(KEY_LAST_ERROR)
            .apply()
        emit()
    }

    fun updateShellScope(
        dataSyncId: String?,
        pageId: String?,
        authUser: String?,
        visitorData: String?,
        clientVersion: String?,
    ) {
        prefs.edit().apply {
            if (!dataSyncId.isNullOrBlank()) putString(KEY_DATASYNC_ID, normalizeDataSyncId(dataSyncId))
            if (!pageId.isNullOrBlank()) putString(KEY_PAGE_ID, pageId)
            if (!authUser.isNullOrBlank()) putString(KEY_AUTH_USER, authUser)
            if (!visitorData.isNullOrBlank()) {
                putString(KEY_VISITOR_DATA, visitorData)
                putBoolean(KEY_VISITOR_BOUND, true)
            }
            if (!clientVersion.isNullOrBlank()) putString(KEY_CLIENT_VERSION, clientVersion)
        }.apply()
    }

    fun saveAnonymousVisitorData(id: String) {
        if (visitorDataIsSessionBound && !visitorData.isNullOrBlank()) return
        prefs.edit()
            .putString(KEY_VISITOR_DATA, id)
            .putBoolean(KEY_VISITOR_BOUND, false)
            .apply()
    }

    fun selectChannel(
        name: String?,
        pageId: String?,
        dataSyncId: String?,
        authUser: String?,
    ) {
        prefs.edit()
            .putBoolean(KEY_HAS_OVERRIDE, pageId != null || dataSyncId != null)
            .putString(KEY_OVERRIDE_PAGE_ID, pageId?.takeIf { it.isNotBlank() })
            .putString(KEY_OVERRIDE_DATASYNC, normalizeDataSyncId(dataSyncId))
            .putString(KEY_OVERRIDE_AUTH_USER, authUser?.takeIf { it.isNotBlank() })
            .putString(KEY_CHANNEL_NAME, name?.takeIf { it.isNotBlank() })
            .apply()
        emit()
    }

    fun updateProfile(profile: AccountProfile) {
        prefs.edit()
            .putString(KEY_DISPLAY_NAME, profile.displayName)
            .putString(KEY_HANDLE, profile.handle)
            .putString(KEY_AVATAR_URL, profile.avatarUrl)
            .remove(KEY_LAST_ERROR)
            .apply()
        emit()
    }

    fun updateSyncCounts(liked: Int, playlists: Int, albums: Int, artists: Int) {
        prefs.edit()
            .putInt(KEY_LIKED_COUNT, liked)
            .putInt(KEY_PLAYLIST_COUNT, playlists)
            .putInt(KEY_ALBUM_COUNT, albums)
            .putInt(KEY_ARTIST_COUNT, artists)
            .putLong(KEY_LAST_SYNC_MS, System.currentTimeMillis())
            .remove(KEY_LAST_ERROR)
            .apply()
        emit()
    }

    fun setError(message: String?) {
        prefs.edit().apply {
            if (message.isNullOrBlank()) remove(KEY_LAST_ERROR) else putString(KEY_LAST_ERROR, message)
        }.apply()
        emit()
    }

    fun clear() {
        prefs.edit().clear().apply()
        emit()
    }

    private fun emit() {
        _state.value = readSnapshot()
    }

    private fun readSnapshot(): YtSessionSnapshot {
        val signedIn = hasYouTubeAuthCookie(prefs.getString(KEY_COOKIE, null))
        return YtSessionSnapshot(
            isSignedIn = signedIn,
            displayName = prefs.getString(KEY_DISPLAY_NAME, "").orEmpty(),
            handle = prefs.getString(KEY_HANDLE, null),
            avatarUrl = prefs.getString(KEY_AVATAR_URL, null),
            activeChannelName = prefs.getString(KEY_CHANNEL_NAME, null),
            lastSyncMs = prefs.getLong(KEY_LAST_SYNC_MS, 0L),
            likedCount = prefs.getInt(KEY_LIKED_COUNT, 0),
            playlistCount = prefs.getInt(KEY_PLAYLIST_COUNT, 0),
            albumCount = prefs.getInt(KEY_ALBUM_COUNT, 0),
            artistCount = prefs.getInt(KEY_ARTIST_COUNT, 0),
            lastError = prefs.getString(KEY_LAST_ERROR, null),
        )
    }

    private companion object {
        const val KEY_COOKIE = "cookie"
        const val KEY_DATASYNC_ID = "data_sync_id"
        const val KEY_PAGE_ID = "page_id"
        const val KEY_AUTH_USER = "auth_user"
        const val KEY_VISITOR_DATA = "visitor_data"
        const val KEY_VISITOR_BOUND = "visitor_bound"
        const val KEY_CLIENT_VERSION = "client_version"
        const val KEY_HAS_OVERRIDE = "has_override"
        const val KEY_OVERRIDE_DATASYNC = "override_datasync"
        const val KEY_OVERRIDE_PAGE_ID = "override_page_id"
        const val KEY_OVERRIDE_AUTH_USER = "override_auth_user"
        const val KEY_CHANNEL_NAME = "channel_name"
        const val KEY_DISPLAY_NAME = "display_name"
        const val KEY_HANDLE = "handle"
        const val KEY_AVATAR_URL = "avatar_url"
        const val KEY_LAST_SYNC_MS = "last_sync_ms"
        const val KEY_LIKED_COUNT = "liked_count"
        const val KEY_PLAYLIST_COUNT = "playlist_count"
        const val KEY_ALBUM_COUNT = "album_count"
        const val KEY_ARTIST_COUNT = "artist_count"
        const val KEY_LAST_ERROR = "last_error"
    }
}
