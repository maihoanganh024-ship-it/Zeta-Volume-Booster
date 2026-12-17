package com.volumebooster.app.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomThemeStateTest {
    @Test
    fun clampFunctions_keepValuesWithinSafeBounds() {
        assertEquals(CustomThemeState.MIN_DIM_ALPHA, CustomThemeState.clampDim(-1f), 0.001f)
        assertEquals(CustomThemeState.MAX_DIM_ALPHA, CustomThemeState.clampDim(2f), 0.001f)
        assertEquals(0.5f, CustomThemeState.clampDim(0.5f), 0.001f)

        assertEquals(CustomThemeState.MIN_BLUR_DP, CustomThemeState.clampBlur(-5f), 0.001f)
        assertEquals(CustomThemeState.MAX_BLUR_DP, CustomThemeState.clampBlur(99f), 0.001f)
        assertEquals(12f, CustomThemeState.clampBlur(12f), 0.001f)

        assertEquals(CustomThemeState.MIN_CARD_OPACITY, CustomThemeState.clampCardOpacity(0f), 0.001f)
        assertEquals(CustomThemeState.MAX_CARD_OPACITY, CustomThemeState.clampCardOpacity(1.5f), 0.001f)
    }

    @Test
    fun hasWallpaper_reflectsModeAndCustomImageAvailability() {
        assertFalse(CustomThemeState(backgroundMode = BackgroundMode.DEFAULT_DARK).hasWallpaper)
        assertTrue(CustomThemeState(backgroundMode = BackgroundMode.ZETA_PRESET).hasWallpaper)
        assertFalse(CustomThemeState(backgroundMode = BackgroundMode.CUSTOM_PHOTO, customImagePath = null).hasWallpaper)
        assertTrue(
            CustomThemeState(
                backgroundMode = BackgroundMode.CUSTOM_PHOTO,
                customImagePath = "/data/user/0/custom_theme_bg.jpg",
            ).hasWallpaper,
        )
    }

    @Test
    fun storageKeys_roundTripSafely() {
        BackgroundMode.entries.forEach { mode ->
            assertEquals(mode, BackgroundMode.fromKey(mode.storageKey))
        }
        assertEquals(BackgroundMode.DEFAULT_DARK, BackgroundMode.fromKey("unknown"))

        AccentPreset.entries.forEach { preset ->
            assertEquals(preset, AccentPreset.fromKey(preset.storageKey))
        }
        assertEquals(AccentPreset.AUTO, AccentPreset.fromKey("invalid"))
    }
}
