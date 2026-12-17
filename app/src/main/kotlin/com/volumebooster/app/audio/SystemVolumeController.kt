package com.volumebooster.app.audio

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.roundToInt

data class SystemVolumeState(
    val currentStep: Int = 0,
    val maxStep: Int = 15,
    val percent: Int = 0,
    val isMuted: Boolean = false,
)

class SystemVolumeController(private val context: Context) {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private val _volumeState = MutableStateFlow(readVolumeState())
    val volumeState: StateFlow<SystemVolumeState> = _volumeState.asStateFlow()

    private var lastNonZeroStep: Int = readVolumeState().currentStep.coerceAtLeast(1)
    private var receiverRegistered = false

    private val volumeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            refresh()
        }
    }

    fun startObserving() {
        if (receiverRegistered) return
        val filter = IntentFilter().apply {
            addAction("android.media.VOLUME_CHANGED_ACTION")
            addAction(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
        }
        ContextCompat.registerReceiver(
            context,
            volumeReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        receiverRegistered = true
        refresh()
    }

    fun stopObserving() {
        if (!receiverRegistered) return
        runCatching { context.unregisterReceiver(volumeReceiver) }
        receiverRegistered = false
    }

    fun refresh() {
        val state = readVolumeState()
        if (state.currentStep > 0) {
            lastNonZeroStep = state.currentStep
        }
        _volumeState.value = state
    }

    fun setVolumePercent(percent: Int) {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val clampedPercent = percent.coerceIn(0, 100)
        val targetStep = ((clampedPercent / 100f) * max).roundToInt().coerceIn(0, max)
        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, targetStep, 0)
        refresh()
    }

    fun toggleMute() {
        val current = readVolumeState()
        if (current.currentStep > 0) {
            lastNonZeroStep = current.currentStep
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, 0, 0)
        } else {
            val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            val restore = lastNonZeroStep.coerceIn(1, max)
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, restore, 0)
        }
        refresh()
    }

    private fun readVolumeState(): SystemVolumeState {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val current = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).coerceIn(0, max)
        val percent = ((current.toFloat() / max.toFloat()) * 100f).roundToInt()
        return SystemVolumeState(
            currentStep = current,
            maxStep = max,
            percent = percent,
            isMuted = current == 0,
        )
    }
}
