package com.rockzz.music.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class EqualizerModelsTest {

    @Test
    fun `mapPresetGainsToBands clamps values within band range`() {
        val narrowBands = listOf(
            EqBand(0, 60, -500, 500, 0),
            EqBand(1, 230, -500, 500, 0),
            EqBand(2, 910, -500, 500, 0),
            EqBand(3, 3600, -500, 500, 0),
            EqBand(4, 14000, -500, 500, 0)
        )
        val bassBoostPreset = EqPreset("Bass Boost", listOf(750, 500, 100, -600, 0))

        val mapped = EqualizerState.mapPresetGainsToBands(bassBoostPreset, narrowBands)

        assertEquals(listOf(500, 500, 100, -500, 0), mapped)
    }

    @Test
    fun `eqBand label formats Hz and kHz cleanly`() {
        assertEquals("60Hz", EqBand(0, 60, -1500, 1500, 0).label)
        assertEquals("3.6kHz", EqBand(3, 3600, -1500, 1500, 0).label)
        assertEquals("14kHz", EqBand(4, 14000, -1500, 1500, 0).label)
    }
}
