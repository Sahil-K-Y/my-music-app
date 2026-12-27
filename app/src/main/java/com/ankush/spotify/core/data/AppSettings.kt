package com.ankush.spotify.core.data

import android.content.Context
import com.ankush.spotify.core.model.AudioQuality
import com.ankush.spotify.core.network.HttpStack
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class SettingsSnapshot(
    val audioQuality: AudioQuality = AudioQuality.AUTO,
    val autoPlay: Boolean = true,
    val preferIpv4: Boolean = false,
    val speed: Float = 1.0f,
    val loudnessBoostMb: Int = 0,
    val eqEnabled: Boolean = false,
    val bassBoostLevel: Int = 0,
    val cacheLimitMb: Int = 200,
    val aodEnabled: Boolean = true,
)

class AppSettings(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("app_settings", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(load())
    val state: StateFlow<SettingsSnapshot> = _state.asStateFlow()

    init {
        HttpStack.preferIpv4 = _state.value.preferIpv4
    }

    fun setQuality(q: AudioQuality) = update { it.copy(audioQuality = q) }
    fun setAutoPlay(enabled: Boolean) = update { it.copy(autoPlay = enabled) }
    fun setPreferIpv4(enabled: Boolean) {
        HttpStack.preferIpv4 = enabled
        update { it.copy(preferIpv4 = enabled) }
    }
    fun setSpeed(speed: Float) = update { it.copy(speed = speed.coerceIn(0.5f, 2.0f)) }
    fun setLoudnessBoostMb(mb: Int) = update { it.copy(loudnessBoostMb = mb.coerceIn(0, 1000)) }
    fun setEqEnabled(enabled: Boolean) = update { it.copy(eqEnabled = enabled) }
    fun setBassBoostLevel(level: Int) = update { it.copy(bassBoostLevel = level.coerceIn(0, 1000)) }
    fun setAodEnabled(enabled: Boolean) = update { it.copy(aodEnabled = enabled) }

    private fun update(transform: (SettingsSnapshot) -> SettingsSnapshot) {
        val next = transform(_state.value)
        _state.value = next
        prefs.edit()
            .putString("quality", next.audioQuality.name)
            .putBoolean("autoplay", next.autoPlay)
            .putBoolean("ipv4", next.preferIpv4)
            .putFloat("speed", next.speed)
            .putInt("loudness", next.loudnessBoostMb)
            .putBoolean("eq", next.eqEnabled)
            .putInt("bass", next.bassBoostLevel)
            .putInt("cache_mb", next.cacheLimitMb)
            .putBoolean("aod", next.aodEnabled)
            .apply()
    }

    private fun load(): SettingsSnapshot = SettingsSnapshot(
        audioQuality = runCatching { AudioQuality.valueOf(prefs.getString("quality", "AUTO")!!) }
            .getOrDefault(AudioQuality.AUTO),
        autoPlay = prefs.getBoolean("autoplay", true),
        preferIpv4 = prefs.getBoolean("ipv4", false),
        speed = prefs.getFloat("speed", 1.0f),
        loudnessBoostMb = prefs.getInt("loudness", 0),
        eqEnabled = prefs.getBoolean("eq", false),
        bassBoostLevel = prefs.getInt("bass", 0),
        cacheLimitMb = prefs.getInt("cache_mb", 200),
        aodEnabled = prefs.getBoolean("aod", true),
    )
}
