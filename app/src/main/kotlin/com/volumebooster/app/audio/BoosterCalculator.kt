package com.volumebooster.app.audio

import kotlin.math.roundToInt

enum class BoostSafetyLevel {
    OFF,
    NORMAL,
    CAUTION,
    HIGH,
}

object BoosterCalculator {
    const val MIN_BOOST_PERCENT = 0
    const val MAX_BOOST_PERCENT = 100

    /**
     * Maximum hardware/DSP gain in millibels (1500 mB = +15.0 dB).
     * Keeps output loud while minimizing severe speaker distortion.
     */
    const val MAX_GAIN_MB = 1500

    const val CAUTION_THRESHOLD_PERCENT = 40
    const val HIGH_THRESHOLD_PERCENT = 65

    fun clampPercent(percent: Int, maxLimit: Int = MAX_BOOST_PERCENT): Int {
        val safeMax = maxLimit.coerceIn(MIN_BOOST_PERCENT, MAX_BOOST_PERCENT)
        return percent.coerceIn(MIN_BOOST_PERCENT, safeMax)
    }

    fun percentToMillibels(boostPercent: Int, maxGainMb: Int = MAX_GAIN_MB): Int {
        val clamped = boostPercent.coerceIn(MIN_BOOST_PERCENT, MAX_BOOST_PERCENT)
        if (clamped == 0) return 0
        return ((clamped / 100f) * maxGainMb).roundToInt()
    }

    fun percentToDecibels(boostPercent: Int, maxGainMb: Int = MAX_GAIN_MB): Float {
        return percentToMillibels(boostPercent, maxGainMb) / 100f
    }

    fun totalVolumePercent(isEnabled: Boolean, boostPercent: Int): Int {
        if (!isEnabled) return 100
        return 100 + boostPercent.coerceIn(MIN_BOOST_PERCENT, MAX_BOOST_PERCENT)
    }

    fun safetyLevel(isEnabled: Boolean, boostPercent: Int): BoostSafetyLevel {
        if (!isEnabled || boostPercent <= 0) return BoostSafetyLevel.OFF
        return when {
            boostPercent >= HIGH_THRESHOLD_PERCENT -> BoostSafetyLevel.HIGH
            boostPercent >= CAUTION_THRESHOLD_PERCENT -> BoostSafetyLevel.CAUTION
            else -> BoostSafetyLevel.NORMAL
        }
    }
}
