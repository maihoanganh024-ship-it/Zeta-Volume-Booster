package com.volumebooster.app.ui.theme

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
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
     * Copies the user-selected URI in a single pass to a local temp file, then decodes with
     * ImageDecoder (API 28+, handles HEIC/AVIF/WebP/EXIF orientation) with BitmapFactory fallback.
     */
    suspend fun importCustomWallpaper(sourceUri: Uri): Result<String> = withContext(Dispatchers.IO) {
        val tempInput = File(appContext.cacheDir, "wallpaper_import_tmp.bin")
        val tempOutput = File(appContext.filesDir, "custom_theme_bg_tmp.jpg")
        try {
            copyUriSinglePass(sourceUri, tempInput)
            if (!tempInput.exists() || tempInput.length() == 0L) {
                return@withContext Result.failure(IllegalStateException("Tệp ảnh trống hoặc không truy cập được."))
            }

            val bitmap = decodeScaledBitmap(tempInput)
                ?: return@withContext Result.failure(IllegalStateException("Định dạng ảnh không được hỗ trợ."))

            try {
                FileOutputStream(tempOutput).use { out ->
                    val ok = bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
                    out.flush()
                    if (!ok) error("Không thể lưu ảnh nền.")
                }
            } finally {
                bitmap.recycle()
            }

            val target = customImageFile
            if (target.exists()) target.delete()
            if (!tempOutput.renameTo(target)) {
                tempOutput.copyTo(target, overwrite = true)
                tempOutput.delete()
            }

            Result.success(target.absolutePath)
        } catch (t: Throwable) {
            Result.failure(
                IllegalStateException("Không thể đọc ảnh: ${t.localizedMessage ?: t.javaClass.simpleName}", t),
            )
        } finally {
            runCatching { tempInput.delete() }
            runCatching { tempOutput.delete() }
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

    private fun copyUriSinglePass(sourceUri: Uri, destFile: File) {
        val resolver = appContext.contentResolver
        val stream = runCatching { resolver.openInputStream(sourceUri) }.getOrNull()
        if (stream != null) {
            stream.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output, bufferSize = 16 * 1024)
                    output.flush()
                }
            }
            return
        }

        val pfd = resolver.openFileDescriptor(sourceUri, "r")
            ?: error("Trình quản lý tệp không cấp quyền đọc ảnh này.")
        pfd.use { descriptor ->
            FileInputStream(descriptor.fileDescriptor).use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output, bufferSize = 16 * 1024)
                    output.flush()
                }
            }
        }
    }

    private fun decodeScaledBitmap(file: File): Bitmap? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val decodedByImageDecoder = runCatching {
                val source = ImageDecoder.createSource(file)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val width = info.size.width
                    val height = info.size.height
                    val longest = max(width, height)
                    if (longest > MAX_WALLPAPER_DIMENSION) {
                        val scale = MAX_WALLPAPER_DIMENSION.toFloat() / longest.toFloat()
                        val targetW = (width * scale).roundToInt().coerceAtLeast(1)
                        val targetH = (height * scale).roundToInt().coerceAtLeast(1)
                        decoder.setTargetSize(targetW, targetH)
                    }
                }
            }.getOrNull()
            if (decodedByImageDecoder != null) {
                return decodedByImageDecoder
            }
        }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        val maxDim = max(bounds.outWidth, bounds.outHeight)
        if (maxDim <= 0) return null

        var sampleSize = 1
        while (maxDim / sampleSize > MAX_WALLPAPER_DIMENSION * 2) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = BitmapFactory.decodeFile(file.absolutePath, decodeOpts) ?: return null
        val finalBitmap = scaleDownIfNeeded(decoded, MAX_WALLPAPER_DIMENSION)
        if (finalBitmap !== decoded) {
            decoded.recycle()
        }
        return finalBitmap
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
