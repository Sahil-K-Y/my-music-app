package com.ankush.spotify.core.spotify

import android.content.Context
import android.content.SharedPreferences
import com.ankush.spotify.core.ytmusic.SafePrefs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class SpotifySessionState(
    val isConnected: Boolean = false,
    val playlistCount: Int = 0,
    val lastSyncMs: Long = 0L,
    val lastError: String? = null,
)

class SpotifyAuthStore(context: Context) {
    private val prefs: SharedPreferences = SafePrefs.open(context, "spotify_session")

    private val _state = MutableStateFlow(readState())
    val state: StateFlow<SpotifySessionState> = _state.asStateFlow()

    val spDc: String?
        get() = prefs.getString(KEY_SP_DC, null)?.takeIf { it.isNotBlank() }

    val isConnected: Boolean
        get() = !spDc.isNullOrBlank()

    fun saveSpDc(token: String) {
        prefs.edit()
            .putString(KEY_SP_DC, token.trim())
            .remove(KEY_ERROR)
            .apply()
        emit()
    }

    fun setSyncMeta(playlistCount: Int) {
        prefs.edit()
            .putInt(KEY_PLAYLIST_COUNT, playlistCount)
            .putLong(KEY_LAST_SYNC, System.currentTimeMillis())
            .remove(KEY_ERROR)
            .apply()
        emit()
    }

    fun setError(message: String?) {
        prefs.edit().apply {
            if (message.isNullOrBlank()) remove(KEY_ERROR) else putString(KEY_ERROR, message)
        }.apply()
        emit()
    }

    fun clear() {
        prefs.edit().clear().apply()
        emit()
    }

    private fun emit() {
        _state.value = readState()
    }

    private fun readState(): SpotifySessionState = SpotifySessionState(
        isConnected = isConnected,
        playlistCount = prefs.getInt(KEY_PLAYLIST_COUNT, 0),
        lastSyncMs = prefs.getLong(KEY_LAST_SYNC, 0L),
        lastError = prefs.getString(KEY_ERROR, null),
    )

    private companion object {
        const val KEY_SP_DC = "sp_dc"
        const val KEY_PLAYLIST_COUNT = "playlist_count"
        const val KEY_LAST_SYNC = "last_sync"
        const val KEY_ERROR = "error"
    }
}
