package com.rockzz.music.playback

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.Virtualizer
import com.rockzz.music.data.local.EqualizerPreferences
import com.rockzz.music.data.local.SavedEqualizerSettings
import com.rockzz.music.domain.model.EqBand
import com.rockzz.music.domain.model.EqualizerState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EqualizerManager @Inject constructor(
    private val preferences: EqualizerPreferences
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(EqualizerState())
    val state: StateFlow<EqualizerState> = _state.asStateFlow()

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null

    init {
        scope.launch {
            val saved = preferences.load()
            val defaultBands = EqualizerState.defaultBands()
            val restoredBands = if (saved.bandLevelsMb.size == defaultBands.size) {
                defaultBands.mapIndexed { idx, band ->
                    band.copy(
                        currentLevelMb = saved.bandLevelsMb[idx].coerceIn(
                            band.minLevelMb,
                            band.maxLevelMb
                        )
                    )
                }
            } else {
                defaultBands
            }
            _state.update {
                it.copy(
                    isEnabled = saved.isEnabled,
                    selectedPresetIndex = saved.selectedPresetIndex,
                    bands = restoredBands,
                    bassBoostStrength = saved.bassBoostStrength.coerceIn(0, 1000),
                    virtualizerStrength = saved.virtualizerStrength.coerceIn(0, 1000)
                )
            }
        }
    }

    @Synchronized
    fun attachToSession(audioSessionId: Int) {
        if (audioSessionId <= 0) return
        if (_state.value.audioSessionId == audioSessionId && equalizer != null) return

        releaseEffects()

        val eq = runCatching { Equalizer(0, audioSessionId) }.getOrNull()
        val bb = runCatching { BassBoost(0, audioSessionId) }.getOrNull()
        val virt = runCatching { Virtualizer(0, audioSessionId) }.getOrNull()

        equalizer = eq
        bassBoost = bb
        virtualizer = virt

        if (eq == null) {
            _state.update {
                it.copy(
                    audioSessionId = audioSessionId,
                    isHardwareReady = false
                )
            }
            return
        }

        val numBands = eq.numberOfBands.toInt()
        val range = eq.bandLevelRange
        val minMb = range.getOrElse(0) { -1500 }.toInt()
        val maxMb = range.getOrElse(1) { 1500 }.toInt()
        val existingBands = _state.value.bands

        val hwBands = (0 until numBands).map { idx ->
            val bandShort = idx.toShort()
            val centerHz = (eq.getCenterFreq(bandShort) / 1000).coerceAtLeast(20)
            val savedGain = existingBands.getOrNull(idx)?.currentLevelMb ?: 0
            EqBand(
                index = idx,
                centerFreqHz = centerHz,
                minLevelMb = minMb,
                maxLevelMb = maxMb,
                currentLevelMb = savedGain.coerceIn(minMb, maxMb)
            )
        }

        _state.update {
            it.copy(
                audioSessionId = audioSessionId,
                isHardwareReady = true,
                bands = hwBands,
                bassBoostSupported = bb?.strengthSupported ?: false,
                virtualizerSupported = virt?.strengthSupported ?: false
            )
        }

        applyCurrentStateToHardware()
    }

    fun setEnabled(enabled: Boolean) {
        _state.update { it.copy(isEnabled = enabled) }
        applyCurrentStateToHardware()
        persistState()
    }

    fun setBandLevel(bandIndex: Int, levelMb: Int) {
        _state.update { current ->
            val updatedBands = current.bands.map { band ->
                if (band.index == bandIndex) {
                    band.copy(currentLevelMb = levelMb.coerceIn(band.minLevelMb, band.maxLevelMb))
                } else {
                    band
                }
            }
            current.copy(
                bands = updatedBands,
                selectedPresetIndex = EqualizerState.CUSTOM_PRESET_INDEX
            )
        }
        applyBandToHardware(bandIndex)
        persistState()
    }

    fun selectPreset(presetIndex: Int) {
        val current = _state.value
        val preset = current.presets.getOrNull(presetIndex) ?: return
        val mappedGains = EqualizerState.mapPresetGainsToBands(preset, current.bands)
        val updatedBands = current.bands.mapIndexed { idx, band ->
            band.copy(currentLevelMb = mappedGains.getOrElse(idx) { 0 })
        }
        _state.update {
            it.copy(
                bands = updatedBands,
                selectedPresetIndex = presetIndex
            )
        }
        applyCurrentStateToHardware()
        persistState()
    }

    fun setBassBoost(strength: Int) {
        val clamped = strength.coerceIn(0, 1000)
        _state.update { it.copy(bassBoostStrength = clamped) }
        runCatching {
            bassBoost?.let { bb ->
                bb.enabled = _state.value.isEnabled && clamped > 0
                if (bb.strengthSupported) {
                    bb.setStrength(clamped.toShort())
                }
            }
        }
        persistState()
    }

    fun setVirtualizer(strength: Int) {
        val clamped = strength.coerceIn(0, 1000)
        _state.update { it.copy(virtualizerStrength = clamped) }
        runCatching {
            virtualizer?.let { virt ->
                virt.enabled = _state.value.isEnabled && clamped > 0
                if (virt.strengthSupported) {
                    virt.setStrength(clamped.toShort())
                }
            }
        }
        persistState()
    }

    @Synchronized
    fun releaseEffects() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        equalizer = null
        bassBoost = null
        virtualizer = null
    }

    private fun applyCurrentStateToHardware() {
        val current = _state.value
        runCatching {
            equalizer?.let { eq ->
                eq.enabled = current.isEnabled
                current.bands.forEach { band ->
                    eq.setBandLevel(band.index.toShort(), band.currentLevelMb.toShort())
                }
            }
        }
        runCatching {
            bassBoost?.let { bb ->
                bb.enabled = current.isEnabled && current.bassBoostStrength > 0
                if (bb.strengthSupported) {
                    bb.setStrength(current.bassBoostStrength.toShort())
                }
            }
        }
        runCatching {
            virtualizer?.let { virt ->
                virt.enabled = current.isEnabled && current.virtualizerStrength > 0
                if (virt.strengthSupported) {
                    virt.setStrength(current.virtualizerStrength.toShort())
                }
            }
        }
    }

    private fun applyBandToHardware(bandIndex: Int) {
        val current = _state.value
        val band = current.bands.firstOrNull { it.index == bandIndex } ?: return
        runCatching {
            equalizer?.let { eq ->
                eq.enabled = current.isEnabled
                eq.setBandLevel(band.index.toShort(), band.currentLevelMb.toShort())
            }
        }
    }

    private fun persistState() {
        val current = _state.value
        scope.launch {
            preferences.save(
                SavedEqualizerSettings(
                    isEnabled = current.isEnabled,
                    selectedPresetIndex = current.selectedPresetIndex,
                    bandLevelsMb = current.bands.map { it.currentLevelMb },
                    bassBoostStrength = current.bassBoostStrength,
                    virtualizerStrength = current.virtualizerStrength
                )
            )
        }
    }
}
