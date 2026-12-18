package com.volumebooster.app.audio

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.audiofx.Visualizer
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class VisualizerUiState(
    val isEnabled: Boolean = true,
    val style: VisualizerStyle = VisualizerStyle.FULL,
    val hasAudioPermission: Boolean = false,
    val isCapturing: Boolean = false,
    val frame: VisualizerFrame = VisualizerFrame(),
    val errorMessage: String? = null,
)

class AudioVisualizerEngine(private val context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private var visualizer: Visualizer? = null
    private var isForegroundVisible = false

    private val _uiState = MutableStateFlow(
        VisualizerUiState(
            isEnabled = prefs.getBoolean(KEY_ENABLED, true),
            style = VisualizerStyle.fromKey(prefs.getString(KEY_STYLE, null)),
            hasAudioPermission = checkAudioPermission(),
        ),
    )
    val uiState: StateFlow<VisualizerUiState> = _uiState.asStateFlow()

    fun setEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ENABLED, enabled).apply()
        _uiState.update {
            it.copy(
                isEnabled = enabled,
                errorMessage = null,
                frame = if (enabled) it.frame else VisualizerFrame(),
            )
        }
        syncCaptureLifecycle()
    }

    fun setStyle(style: VisualizerStyle) {
        prefs.edit().putString(KEY_STYLE, style.storageKey).apply()
        _uiState.update { it.copy(style = style) }
    }

    fun onPermissionChanged() {
        val granted = checkAudioPermission()
        _uiState.update {
            it.copy(
                hasAudioPermission = granted,
                errorMessage = if (granted) null else it.errorMessage,
            )
        }
        syncCaptureLifecycle()
    }

    fun onForegroundStart() {
        isForegroundVisible = true
        _uiState.update { it.copy(hasAudioPermission = checkAudioPermission()) }
        syncCaptureLifecycle()
    }

    fun onForegroundStop() {
        isForegroundVisible = false
        stopCaptureInternal()
    }

    fun release() {
        isForegroundVisible = false
        stopCaptureInternal()
    }

    private fun syncCaptureLifecycle() {
        val state = _uiState.value
        if (isForegroundVisible && state.isEnabled && state.hasAudioPermission) {
            startCaptureInternal()
        } else {
            stopCaptureInternal()
        }
    }

    private fun startCaptureInternal() {
        if (visualizer != null) return
        try {
            val instance = Visualizer(GLOBAL_AUDIO_SESSION_ID).apply {
                enabled = false
                val range = Visualizer.getCaptureSizeRange()
                val desiredSize = 1024.coerceIn(range[0], range[1])
                captureSize = desiredSize
                scalingMode = Visualizer.SCALING_MODE_NORMALIZED

                val captureRate = (Visualizer.getMaxCaptureRate() / 2).coerceAtLeast(10_000)
                setDataCaptureListener(
                    object : Visualizer.OnDataCaptureListener {
                        override fun onWaveFormDataCapture(
                            visualizer: Visualizer?,
                            waveform: ByteArray?,
                            samplingRate: Int,
                        ) = Unit

                        override fun onFftDataCapture(
                            visualizer: Visualizer?,
                            fft: ByteArray?,
                            samplingRate: Int,
                        ) {
                            if (fft == null) return
                            val (bars, bass) = VisualizerProcessor.extractSpectrum(fft)
                            _uiState.update { current ->
                                current.copy(
                                    frame = VisualizerProcessor.smoothFrame(
                                        previous = current.frame,
                                        rawBars = bars,
                                        rawBass = bass,
                                    ),
                                )
                            }
                        }
                    },
                    captureRate,
                    false,
                    true,
                )
                enabled = true
            }

            visualizer = instance
            _uiState.update {
                it.copy(
                    isCapturing = true,
                    errorMessage = null,
                )
            }
        } catch (t: Throwable) {
            stopCaptureInternal()
            _uiState.update {
                it.copy(
                    isCapturing = false,
                    errorMessage = "Thiết bị này tạm không hỗ trợ đọc sóng nhạc toàn hệ thống (${t.localizedMessage ?: t.javaClass.simpleName}).",
                )
            }
        }
    }

    private fun stopCaptureInternal() {
        runCatching {
            visualizer?.apply {
                enabled = false
                setDataCaptureListener(null, 0, false, false)
                release()
            }
        }
        visualizer = null
        _uiState.update {
            it.copy(
                isCapturing = false,
                frame = VisualizerFrame(),
            )
        }
    }

    private fun checkAudioPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
    }

    companion object {
        private const val GLOBAL_AUDIO_SESSION_ID = 0
        private const val PREFS_NAME = "zeta_visualizer_prefs"
        private const val KEY_ENABLED = "visualizer_enabled"
        private const val KEY_STYLE = "visualizer_style"
    }
}
