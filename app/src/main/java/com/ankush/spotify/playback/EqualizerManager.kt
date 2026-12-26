package com.ankush.spotify.playback

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import com.ankush.spotify.data.SettingsStore
import com.ankush.spotify.model.EqBand
import com.ankush.spotify.model.EqPreset
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class EqualizerManager(private val settings: SettingsStore) {
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var currentSessionId: Int = 0

    private val _bands = MutableStateFlow<List<EqBand>>(emptyList())
    val bands: StateFlow<List<EqBand>> = _bands.asStateFlow()

    val enabled: StateFlow<Boolean> = settings.eqEnabled
    val preset: StateFlow<EqPreset> = settings.eqPreset
    val bassBoostStrength: StateFlow<Int> = settings.bassBoost
    val loudnessGain: StateFlow<Int> = settings.loudnessBoost

    fun attachAudioSession(sessionId: Int) {
        if (sessionId <= 0 || sessionId == currentSessionId) return
        release()
        currentSessionId = sessionId
        runCatching {
            val eq = Equalizer(0, sessionId)
            equalizer = eq
            eq.enabled = settings.eqEnabled.value
            val range = eq.bandLevelRange
            val minMb = range.getOrNull(0)?.toInt() ?: -1500
            val maxMb = range.getOrNull(1)?.toInt() ?: 1500
            val count = eq.numberOfBands.toInt().coerceAtLeast(0)
            val list = ArrayList<EqBand>(count)
            val activePreset = settings.eqPreset.value
            for (i in 0 until count) {
                val level = if (activePreset == EqPreset.CUSTOM) {
                    settings.getBandLevel(i).coerceIn(minMb, maxMb)
                } else {
                    presetLevel(activePreset, i, count, maxMb)
                }
                eq.setBandLevel(i.toShort(), level.toShort())
                list += EqBand(
                    index = i,
                    centerFreqHz = eq.getCenterFreq(i.toShort()) / 1000,
                    levelMb = level,
                    minMb = minMb,
                    maxMb = maxMb,
                )
            }
            _bands.value = list
        }
        runCatching {
            val bb = BassBoost(0, sessionId)
            bassBoost = bb
            bb.enabled = settings.eqEnabled.value && settings.bassBoost.value > 0
            bb.setStrength(settings.bassBoost.value.toShort())
        }
        runCatching {
            val le = LoudnessEnhancer(sessionId)
            loudnessEnhancer = le
            le.setTargetGain(settings.loudnessBoost.value)
            le.enabled = settings.eqEnabled.value && settings.loudnessBoost.value > 0
        }
    }

    fun setEnabled(enable: Boolean) {
        settings.setEqEnabled(enable)
        runCatching { equalizer?.enabled = enable }
        runCatching { bassBoost?.enabled = enable && settings.bassBoost.value > 0 }
        runCatching { loudnessEnhancer?.enabled = enable && settings.loudnessBoost.value > 0 }
    }

    fun applyPreset(preset: EqPreset) {
        settings.setEqPreset(preset)
        val eq = equalizer ?: return
        val current = _bands.value
        val updated = current.mapIndexed { idx, band ->
            val level = if (preset == EqPreset.CUSTOM) {
                settings.getBandLevel(idx).coerceIn(band.minMb, band.maxMb)
            } else {
                presetLevel(preset, idx, current.size, band.maxMb)
            }
            runCatching { eq.setBandLevel(idx.toShort(), level.toShort()) }
            settings.saveBandLevel(idx, level)
            band.copy(levelMb = level)
        }
        _bands.value = updated
    }

    fun setBandLevel(index: Int, levelMb: Int) {
        val eq = equalizer
        settings.setEqPreset(EqPreset.CUSTOM)
        settings.saveBandLevel(index, levelMb)
        _bands.value = _bands.value.map { band ->
            if (band.index == index) {
                val clamped = levelMb.coerceIn(band.minMb, band.maxMb)
                runCatching { eq?.setBandLevel(index.toShort(), clamped.toShort()) }
                band.copy(levelMb = clamped)
            } else {
                band
            }
        }
    }

    fun setBassBoost(strength: Int) {
        val clamped = strength.coerceIn(0, 1000)
        settings.setBassBoost(clamped)
        runCatching {
            bassBoost?.enabled = settings.eqEnabled.value && clamped > 0
            bassBoost?.setStrength(clamped.toShort())
        }
    }

    fun setLoudnessGain(gainMb: Int) {
        val clamped = gainMb.coerceIn(0, 1000)
        settings.setLoudnessBoost(clamped)
        runCatching {
            loudnessEnhancer?.setTargetGain(clamped)
            loudnessEnhancer?.enabled = settings.eqEnabled.value && clamped > 0
        }
    }

    private fun presetLevel(preset: EqPreset, index: Int, count: Int, maxMb: Int): Int {
        if (count <= 0) return 0
        val ratios = preset.ratios
        val mapped = ((index.toFloat() / (count - 1).coerceAtLeast(1)) * (ratios.size - 1)).toInt()
            .coerceIn(0, ratios.lastIndex)
        return (ratios[mapped] * (maxMb * 0.72f)).toInt()
    }

    fun release() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { loudnessEnhancer?.release() }
        equalizer = null
        bassBoost = null
        loudnessEnhancer = null
        currentSessionId = 0
    }
}
