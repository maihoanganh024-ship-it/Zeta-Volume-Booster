package com.volumebooster.app.ui.theme

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

class CustomThemeRepository(private val context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val customImageFile: File
        get() = File(appContext.filesDir, CUSTOM_BG_FILE_NAME)

    fun loadState(): CustomThemeState {
        val rawMode = BackgroundMode.fromKey(prefs.getString(KEY_BG_MODE, null))
        val fileExists = customImageFile.exists() && customImageFile.length() > 0L
        val effectiveMode = if (rawMode == BackgroundMode.CUSTOM_PHOTO && !fileExists) {
            BackgroundMode.DEFAULT_DARK
        } else {
            rawMode
        }

        return CustomThemeState(
            backgroundMode = effectiveMode,
            customImagePath = if (fileExists) customImageFile.absolutePath else null,
            customImageVersion = prefs.getLong(KEY_IMAGE_VERSION, 0L),
            dimAlpha = CustomThemeState.clampDim(
                prefs.getFloat(KEY_DIM_ALPHA, CustomThemeState.DEFAULT_DIM_ALPHA),
            ),
            blurRadiusDp = CustomThemeState.clampBlur(
                prefs.getFloat(KEY_BLUR_DP, CustomThemeState.DEFAULT_BLUR_DP),
            ),
            cardOpacity = CustomThemeState.clampCardOpacity(
                prefs.getFloat(KEY_CARD_OPACITY, CustomThemeState.DEFAULT_CARD_OPACITY),
            ),
            accentPreset = AccentPreset.fromKey(prefs.getString(KEY_ACCENT_PRESET, null)),
        )
    }

    fun saveState(state: CustomThemeState) {
        prefs.edit()
            .putString(KEY_BG_MODE, state.backgroundMode.storageKey)
            .putLong(KEY_IMAGE_VERSION, state.customImageVersion)
            .putFloat(KEY_DIM_ALPHA, CustomThemeState.clampDim(state.dimAlpha))
            .putFloat(KEY_BLUR_DP, CustomThemeState.clampBlur(state.blurRadiusDp))
            .putFloat(KEY_CARD_OPACITY, CustomThemeState.clampCardOpacity(state.cardOpacity))
            .putString(KEY_ACCENT_PRESET, state.accentPreset.storageKey)
            .apply()
    }

    /**
     * Copies and downscales a user-picked image into app internal storage so it remains
     * accessible across reboots without needing persistent gallery permissions.
     */
    suspend fun importCustomWallpaper(sourceUri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            appContext.contentResolver.openInputStream(sourceUri)?.use { input ->
                BitmapFactory.decodeStream(input, null, bounds)
            } ?: error("Không thể đọc ảnh đã chọn.")

            val maxDim = max(bounds.outWidth, bounds.outHeight)
            if (maxDim <= 0) error("Tệp ảnh không hợp lệ.")

            var sampleSize = 1
            while (maxDim / sampleSize > MAX_WALLPAPER_DIMENSION * 2) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = appContext.contentResolver.openInputStream(sourceUri)?.use { input ->
                BitmapFactory.decodeStream(input, null, decodeOpts)
            } ?: error("Không thể giải mã ảnh đã chọn.")

            val finalBitmap = scaleDownIfNeeded(decoded, MAX_WALLPAPER_DIMENSION)
            if (finalBitmap !== decoded) {
                decoded.recycle()
            }

            val target = customImageFile
            FileOutputStream(target).use { out ->
                finalBitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
                out.flush()
            }
            finalBitmap.recycle()
            target.absolutePath
        }
    }

    fun resetToDefault(): CustomThemeState {
        val defaultState = CustomThemeState(
            customImagePath = customImageFile.takeIf { it.exists() }?.absolutePath,
            customImageVersion = prefs.getLong(KEY_IMAGE_VERSION, 0L),
        )
        saveState(defaultState)
        return defaultState
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val longest = max(bitmap.width, bitmap.height)
        if (longest <= maxDimension) return bitmap
        val scale = maxDimension.toFloat() / longest.toFloat()
        val matrix = Matrix().apply { postScale(scale, scale) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    companion object {
        private const val PREFS_NAME = "zeta_custom_theme_prefs"
        private const val CUSTOM_BG_FILE_NAME = "custom_theme_bg.jpg"
        private const val MAX_WALLPAPER_DIMENSION = 1440

        private const val KEY_BG_MODE = "bg_mode"
        private const val KEY_IMAGE_VERSION = "image_version"
        private const val KEY_DIM_ALPHA = "dim_alpha"
        private const val KEY_BLUR_DP = "blur_dp"
        private const val KEY_CARD_OPACITY = "card_opacity"
        private const val KEY_ACCENT_PRESET = "accent_preset"

        /**
         * Fast soft-blur fallback for Android 8-11 where Compose Modifier.blur is a no-op.
         */
        fun createSoftBlurredBitmap(source: Bitmap, blurRadiusDp: Float): Bitmap {
            if (blurRadiusDp <= 0.5f) return source
            val factor = (1f + (blurRadiusDp / 2.2f)).coerceIn(1.5f, 12f)
            val smallW = (source.width / factor).roundToInt().coerceAtLeast(16)
            val smallH = (source.height / factor).roundToInt().coerceAtLeast(16)
            val downscaled = Bitmap.createScaledBitmap(source, smallW, smallH, true)
            val upscaled = Bitmap.createScaledBitmap(downscaled, source.width, source.height, true)
            if (downscaled !== source && downscaled !== upscaled) {
                downscaled.recycle()
            }
            return upscaled
        }
    }
}
