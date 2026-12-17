package com.volumebooster.app.ui.main

import com.volumebooster.app.audio.BoostSafetyLevel
import com.volumebooster.app.audio.BoosterCalculator
import com.volumebooster.app.audio.BoosterState
import org.junit.Assert.assertEquals
import org.junit.Test

class MainScreenViewModelTest {
    @Test
    fun percentToMillibels_mapsBoundariesCorrectly() {
        assertEquals(0, BoosterCalculator.percentToMillibels(0))
        assertEquals(750, BoosterCalculator.percentToMillibels(50))
        assertEquals(1500, BoosterCalculator.percentToMillibels(100))
        assertEquals(0, BoosterCalculator.percentToMillibels(-20))
        assertEquals(1500, BoosterCalculator.percentToMillibels(150))
    }

    @Test
    fun clampPercent_respectsMaxLimit() {
        assertEquals(60, BoosterCalculator.clampPercent(85, maxLimit = 60))
        assertEquals(40, BoosterCalculator.clampPercent(40, maxLimit = 60))
        assertEquals(0, BoosterCalculator.clampPercent(-5, maxLimit = 60))
    }

    @Test
    fun safetyLevel_matchesThresholds() {
        assertEquals(BoostSafetyLevel.OFF, BoosterCalculator.safetyLevel(false, 80))
        assertEquals(BoostSafetyLevel.OFF, BoosterCalculator.safetyLevel(true, 0))
        assertEquals(BoostSafetyLevel.NORMAL, BoosterCalculator.safetyLevel(true, 25))
        assertEquals(BoostSafetyLevel.CAUTION, BoosterCalculator.safetyLevel(true, 50))
        assertEquals(BoostSafetyLevel.HIGH, BoosterCalculator.safetyLevel(true, 75))
    }

    @Test
    fun boosterState_computesEffectiveValuesWhenEnabledAndDisabled() {
        val disabled = BoosterState(isEnabled = false, boostPercent = 50, maxBoostLimit = 100)
        assertEquals(0, disabled.effectiveBoostPercent)
        assertEquals(100, disabled.totalPercent)
        assertEquals(0, disabled.gainMillibels)

        val enabled = BoosterState(isEnabled = true, boostPercent = 80, maxBoostLimit = 60)
        assertEquals(60, enabled.effectiveBoostPercent)
        assertEquals(160, enabled.totalPercent)
        assertEquals(900, enabled.gainMillibels)
    }
}
