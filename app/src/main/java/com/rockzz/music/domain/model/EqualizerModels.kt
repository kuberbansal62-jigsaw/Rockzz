package com.rockzz.music.domain.model

data class EqBand(
    val index: Int,
    val centerFreqHz: Int,
    val minLevelMb: Int,
    val maxLevelMb: Int,
    val currentLevelMb: Int
) {
    val label: String
        get() = if (centerFreqHz >= 1000) {
            val khz = centerFreqHz / 1000f
            if (khz % 1f == 0f) "${khz.toInt()}kHz" else String.format("%.1fkHz", khz)
        } else {
            "${centerFreqHz}Hz"
        }

    val currentDb: Float
        get() = currentLevelMb / 100f
}

data class EqPreset(
    val name: String,
    val gainsMb: List<Int>
)

data class EqualizerState(
    val isEnabled: Boolean = false,
    val isHardwareReady: Boolean = false,
    val audioSessionId: Int = 0,
    val bands: List<EqBand> = defaultBands(),
    val presets: List<EqPreset> = defaultPresets(),
    val selectedPresetIndex: Int = 0,
    val bassBoostStrength: Int = 0,
    val virtualizerStrength: Int = 0,
    val bassBoostSupported: Boolean = true,
    val virtualizerSupported: Boolean = true
) {
    companion object {
        const val CUSTOM_PRESET_INDEX = -1

        fun defaultBands(): List<EqBand> = listOf(
            EqBand(0, 60, -1500, 1500, 0),
            EqBand(1, 230, -1500, 1500, 0),
            EqBand(2, 910, -1500, 1500, 0),
            EqBand(3, 3600, -1500, 1500, 0),
            EqBand(4, 14000, -1500, 1500, 0)
        )

        fun defaultPresets(): List<EqPreset> = listOf(
            EqPreset("Flat", listOf(0, 0, 0, 0, 0)),
            EqPreset("Bass Boost", listOf(750, 500, 100, -100, 0)),
            EqPreset("Rock", listOf(500, 300, -150, 350, 600)),
            EqPreset("Pop", listOf(-150, 250, 500, 300, -100)),
            EqPreset("Jazz", listOf(350, 200, -150, 250, 450)),
            EqPreset("Classical", listOf(450, 250, -100, 300, 500)),
            EqPreset("Electronic", listOf(600, 350, 50, 300, 650))
        )

        fun mapPresetGainsToBands(preset: EqPreset, bands: List<EqBand>): List<Int> {
            if (bands.isEmpty()) return emptyList()
            val source = preset.gainsMb
            if (source.size == bands.size) {
                return bands.mapIndexed { idx, band ->
                    source[idx].coerceIn(band.minLevelMb, band.maxLevelMb)
                }
            }
            return bands.mapIndexed { idx, band ->
                val ratio = if (bands.size == 1) 0f else idx.toFloat() / (bands.size - 1)
                val mappedIdx = (ratio * (source.size - 1)).toInt().coerceIn(0, source.lastIndex)
                source[mappedIdx].coerceIn(band.minLevelMb, band.maxLevelMb)
            }
        }
    }
}
