package com.volumebooster.app.ui.theme

enum class BackgroundMode(val storageKey: String) {
    DEFAULT_DARK("default_dark"),
    ZETA_PRESET("zeta_preset"),
    CUSTOM_PHOTO("custom_photo"),
    ;

    companion object {
        fun fromKey(key: String?): BackgroundMode {
            return entries.firstOrNull { it.storageKey == key } ?: DEFAULT_DARK
        }
    }
}

enum class AccentPreset(val storageKey: String, val label: String) {
    AUTO("auto", "Tự động"),
    ZETA_SAKURA("zeta_sakura", "Zeta Hồng"),
    CYBER_CYAN("cyber_cyan", "Cyan"),
    NEON_PURPLE("neon_purple", "Tím Neon"),
    EMERALD("emerald", "Xanh lá"),
    ;

    companion object {
        fun fromKey(key: String?): AccentPreset {
            return entries.firstOrNull { it.storageKey == key } ?: AUTO
        }
    }
}

data class CustomThemeState(
    val backgroundMode: BackgroundMode = BackgroundMode.DEFAULT_DARK,
    val customImagePath: String? = null,
    val customImageVersion: Long = 0L,
    val dimAlpha: Float = DEFAULT_DIM_ALPHA,
    val blurRadiusDp: Float = DEFAULT_BLUR_DP,
    val cardOpacity: Float = DEFAULT_CARD_OPACITY,
    val accentPreset: AccentPreset = AccentPreset.AUTO,
) {
    val hasWallpaper: Boolean
        get() = when (backgroundMode) {
            BackgroundMode.DEFAULT_DARK -> false
            BackgroundMode.ZETA_PRESET -> true
            BackgroundMode.CUSTOM_PHOTO -> !customImagePath.isNullOrBlank()
        }

    companion object {
        const val MIN_DIM_ALPHA = 0.15f
        const val MAX_DIM_ALPHA = 0.85f
        const val DEFAULT_DIM_ALPHA = 0.50f

        const val MIN_BLUR_DP = 0f
        const val MAX_BLUR_DP = 24f
        const val DEFAULT_BLUR_DP = 6f

        const val MIN_CARD_OPACITY = 0.45f
        const val MAX_CARD_OPACITY = 0.96f
        const val DEFAULT_CARD_OPACITY = 0.78f

        fun clampDim(value: Float): Float = value.coerceIn(MIN_DIM_ALPHA, MAX_DIM_ALPHA)
        fun clampBlur(value: Float): Float = value.coerceIn(MIN_BLUR_DP, MAX_BLUR_DP)
        fun clampCardOpacity(value: Float): Float = value.coerceIn(MIN_CARD_OPACITY, MAX_CARD_OPACITY)
    }
}
