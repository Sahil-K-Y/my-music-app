package com.ankush.spotify.data

import android.content.Context
import com.ankush.spotify.model.AudioQuality
import com.ankush.spotify.model.EqPreset
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("spotify_prefs", Context.MODE_PRIVATE)

    private val _audioQuality = MutableStateFlow(
        runCatching { AudioQuality.valueOf(prefs.getString(KEY_QUALITY, AudioQuality.HIGH.name)!!) }
            .getOrDefault(AudioQuality.HIGH),
    )
    val audioQuality: StateFlow<AudioQuality> = _audioQuality.asStateFlow()

    private val _autoplay = MutableStateFlow(prefs.getBoolean(KEY_AUTOPLAY, true))
    val autoplay: StateFlow<Boolean> = _autoplay.asStateFlow()

    private val _playbackSpeed = MutableStateFlow(prefs.getFloat(KEY_SPEED, 1.0f))
    val playbackSpeed: StateFlow<Float> = _playbackSpeed.asStateFlow()

    private val _eqEnabled = MutableStateFlow(prefs.getBoolean(KEY_EQ_ENABLED, false))
    val eqEnabled: StateFlow<Boolean> = _eqEnabled.asStateFlow()

    private val _eqPreset = MutableStateFlow(
        runCatching { EqPreset.valueOf(prefs.getString(KEY_EQ_PRESET, EqPreset.FLAT.name)!!) }
            .getOrDefault(EqPreset.FLAT),
    )
    val eqPreset: StateFlow<EqPreset> = _eqPreset.asStateFlow()

    private val _bassBoost = MutableStateFlow(prefs.getInt(KEY_BASS_BOOST, 0))
    val bassBoost: StateFlow<Int> = _bassBoost.asStateFlow()

    private val _loudnessBoost = MutableStateFlow(prefs.getInt(KEY_LOUDNESS, 0))
    val loudnessBoost: StateFlow<Int> = _loudnessBoost.asStateFlow()

    fun setAudioQuality(q: AudioQuality) {
        prefs.edit().putString(KEY_QUALITY, q.name).apply()
        _audioQuality.value = q
    }

    fun setAutoplay(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTOPLAY, enabled).apply()
        _autoplay.value = enabled
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.75f, 2.0f)
        prefs.edit().putFloat(KEY_SPEED, clamped).apply()
        _playbackSpeed.value = clamped
    }

    fun setEqEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_EQ_ENABLED, enabled).apply()
        _eqEnabled.value = enabled
    }

    fun setEqPreset(preset: EqPreset) {
        prefs.edit().putString(KEY_EQ_PRESET, preset.name).apply()
        _eqPreset.value = preset
    }

    fun saveBandLevel(index: Int, levelMb: Int) {
        prefs.edit().putInt("eq_band_$index", levelMb).apply()
    }

    fun getBandLevel(index: Int): Int = prefs.getInt("eq_band_$index", 0)

    fun setBassBoost(strength: Int) {
        val clamped = strength.coerceIn(0, 1000)
        prefs.edit().putInt(KEY_BASS_BOOST, clamped).apply()
        _bassBoost.value = clamped
    }

    fun setLoudnessBoost(gainMb: Int) {
        val clamped = gainMb.coerceIn(0, 1000)
        prefs.edit().putInt(KEY_LOUDNESS, clamped).apply()
        _loudnessBoost.value = clamped
    }

    companion object {
        private const val KEY_QUALITY = "audio_quality"
        private const val KEY_AUTOPLAY = "autoplay"
        private const val KEY_SPEED = "playback_speed"
        private const val KEY_EQ_ENABLED = "eq_enabled"
        private const val KEY_EQ_PRESET = "eq_preset"
        private const val KEY_BASS_BOOST = "bass_boost"
        private const val KEY_LOUDNESS = "loudness_boost"
    }
}
