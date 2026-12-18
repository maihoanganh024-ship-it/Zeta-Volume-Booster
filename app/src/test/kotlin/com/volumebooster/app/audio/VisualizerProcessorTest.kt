package com.volumebooster.app.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VisualizerProcessorTest {
    @Test
    fun extractSpectrum_handlesSilenceCorrectly() {
        val silentFft = ByteArray(128)
        val (bars, bass) = VisualizerProcessor.extractSpectrum(silentFft)
        assertEquals(VisualizerProcessor.BAR_COUNT, bars.size)
        assertTrue(bars.all { it == 0f })
        assertEquals(0f, bass, 0.001f)
    }

    @Test
    fun extractSpectrum_detectsStrongLowFrequencyBass() {
        val fft = ByteArray(128)
        // Strong energy in bins 1..4 (bass region)
        for (bin in 1..4) {
            fft[2 * bin] = 100
            fft[2 * bin + 1] = 60
        }
        val (bars, bass) = VisualizerProcessor.extractSpectrum(fft)
        assertEquals(VisualizerProcessor.BAR_COUNT, bars.size)
        assertTrue("Expected noticeable bass energy, got $bass", bass > 0.6f)
        assertTrue("Expected first bar to exceed treble tail", bars.first() > bars.last())
    }

    @Test
    fun smoothFrame_appliesFastAttackSlowDecayAndBeatTick() {
        val initial = VisualizerFrame()
        val loudBars = List(VisualizerProcessor.BAR_COUNT) { 0.85f }

        val hitFrame = VisualizerProcessor.smoothFrame(
            previous = initial,
            rawBars = loudBars,
            rawBass = 0.85f,
        )
        assertTrue(hitFrame.bars.first() > 0.5f)
        assertEquals(1L, hitFrame.beatTick)
        assertEquals(hitFrame.bars.first(), hitFrame.peaks.first(), 0.001f)

        val silentBars = List(VisualizerProcessor.BAR_COUNT) { 0f }
        val decayFrame = VisualizerProcessor.smoothFrame(
            previous = hitFrame,
            rawBars = silentBars,
            rawBass = 0f,
        )
        assertTrue("Bar should decay gradually", decayFrame.bars.first() < hitFrame.bars.first())
        assertTrue("Bar should not instantly drop to zero", decayFrame.bars.first() > 0.2f)
        assertTrue("Peak dot should fall slower than bar", decayFrame.peaks.first() > decayFrame.bars.first())
        assertEquals(1L, decayFrame.beatTick)
    }

    @Test
    fun visualizerStyle_roundTripsStorageKeys() {
        VisualizerStyle.entries.forEach { style ->
            assertEquals(style, VisualizerStyle.fromKey(style.storageKey))
        }
        assertEquals(VisualizerStyle.FULL, VisualizerStyle.fromKey("unknown"))
    }
}
