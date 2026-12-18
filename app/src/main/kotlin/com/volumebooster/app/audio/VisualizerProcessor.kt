package com.volumebooster.app.audio

import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt

enum class VisualizerStyle(val storageKey: String, val label: String) {
    FULL("full", "Đầy đủ"),
    BARS_ONLY("bars", "Cột sóng"),
    RING_ONLY("ring", "Vòng tỏa"),
    ;

    companion object {
        fun fromKey(key: String?): VisualizerStyle {
            return entries.firstOrNull { it.storageKey == key } ?: FULL
        }
    }
}

data class VisualizerFrame(
    val bars: List<Float> = List(VisualizerProcessor.BAR_COUNT) { 0f },
    val peaks: List<Float> = List(VisualizerProcessor.BAR_COUNT) { 0f },
    val bassEnergy: Float = 0f,
    val overallEnergy: Float = 0f,
    val beatTick: Long = 0L,
)

object VisualizerProcessor {
    const val BAR_COUNT = 24
    private const val SILENCE_THRESHOLD = 0.02f

    /**
     * Converts Android Visualizer FFT byte array into logarithmically spaced spectrum bars [0f..1f]
     * plus dedicated low-frequency bass energy for beat-reactive animations.
     */
    fun extractSpectrum(fft: ByteArray, barCount: Int = BAR_COUNT): Pair<List<Float>, Float> {
        if (fft.size < 4 || barCount <= 0) {
            return List(barCount.coerceAtLeast(1)) { 0f } to 0f
        }

        val numBins = fft.size / 2
        val magnitudes = FloatArray(numBins)
        // Bin 0 is DC component, skip it; start from bin 1
        for (k in 1 until numBins) {
            val real = fft[2 * k].toFloat()
            val imag = fft[2 * k + 1].toFloat()
            val mag = hypot(real, imag)
            // Log compression maps quiet & loud music nicely into [0..1]
            val dbNorm = if (mag <= 1f) 0f else (ln(1f + mag) / ln(1f + 128f)).coerceIn(0f, 1f)
            // Slightly boost perceived dynamics with gentle curve
            magnitudes[k] = dbNorm.pow(1.25f)
        }

        val usableMaxBin = (numBins - 1).coerceAtLeast(2)
        val bars = FloatArray(barCount)

        for (i in 0 until barCount) {
            val startFrac = i.toFloat() / barCount.toFloat()
            val endFrac = (i + 1).toFloat() / barCount.toFloat()
            // Exponential bin mapping gives finer resolution in bass/low-mid frequencies
            val startBin = (1 + ((usableMaxBin - 1) * startFrac.pow(1.8f)).roundToInt())
                .coerceIn(1, usableMaxBin)
            val endBin = (1 + ((usableMaxBin - 1) * endFrac.pow(1.8f)).roundToInt())
                .coerceIn(startBin, usableMaxBin)

            var maxVal = 0f
            var sumVal = 0f
            var count = 0
            for (b in startBin..endBin) {
                val v = magnitudes[b]
                if (v > maxVal) maxVal = v
                sumVal += v
                count++
            }
            val avg = if (count > 0) sumVal / count else 0f
            val combined = (maxVal * 0.65f + avg * 0.35f).coerceIn(0f, 1f)
            bars[i] = if (combined < SILENCE_THRESHOLD) 0f else combined
        }

        // Bass energy focuses on the first 4 low-frequency bands
        val bassBands = minOf(4, barCount)
        var bassSum = 0f
        for (i in 0 until bassBands) {
            bassSum += bars[i]
        }
        val bassEnergy = (bassSum / bassBands).coerceIn(0f, 1f)

        return bars.toList() to bassEnergy
    }

    /**
     * Smooths bar transitions with fast attack and graceful decay, plus falling peak indicators.
     */
    fun smoothFrame(
        previous: VisualizerFrame,
        rawBars: List<Float>,
        rawBass: Float,
        attack: Float = 0.68f,
        decay: Float = 0.24f,
        peakFallRate: Float = 0.035f,
    ): VisualizerFrame {
        val count = rawBars.size
        val smoothedBars = List(count) { idx ->
            val prev = previous.bars.getOrElse(idx) { 0f }
            val target = rawBars[idx].coerceIn(0f, 1f)
            val factor = if (target >= prev) attack else decay
            val next = prev + (target - prev) * factor
            if (next < 0.008f) 0f else next.coerceIn(0f, 1f)
        }

        val smoothedPeaks = List(count) { idx ->
            val prevPeak = previous.peaks.getOrElse(idx) { 0f }
            val barVal = smoothedBars[idx]
            if (barVal >= prevPeak) {
                barVal
            } else {
                (prevPeak - peakFallRate).coerceAtLeast(barVal).coerceAtLeast(0f)
            }
        }

        val bassFactor = if (rawBass >= previous.bassEnergy) 0.72f else 0.28f
        val nextBass = (previous.bassEnergy + (rawBass - previous.bassEnergy) * bassFactor)
            .coerceIn(0f, 1f)
            .let { if (it < 0.01f) 0f else it }

        val overall = if (smoothedBars.isEmpty()) 0f else smoothedBars.average().toFloat().coerceIn(0f, 1f)

        // Increment beatTick when a noticeable bass transient hits
        val isBeatHit = rawBass > 0.38f && (rawBass - previous.bassEnergy) > 0.12f
        val nextTick = if (isBeatHit) previous.beatTick + 1L else previous.beatTick

        return VisualizerFrame(
            bars = smoothedBars,
            peaks = smoothedPeaks,
            bassEnergy = nextBass,
            overallEnergy = overall,
            beatTick = nextTick,
        )
    }
}
