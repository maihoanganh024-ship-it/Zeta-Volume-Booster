package com.volumebooster.app.audio

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class BoosterState(
    val isEnabled: Boolean = false,
    val boostPercent: Int = 30,
    val maxBoostLimit: Int = 100,
    val isServiceRunning: Boolean = false,
    val hasAcknowledgedWarning: Boolean = false,
    val errorMessage: String? = null,
) {
    val effectiveBoostPercent: Int
        get() = if (isEnabled) BoosterCalculator.clampPercent(boostPercent, maxBoostLimit) else 0

    val gainMillibels: Int
        get() = BoosterCalculator.percentToMillibels(effectiveBoostPercent)

    val gainDecibels: Float
        get() = BoosterCalculator.percentToDecibels(effectiveBoostPercent)

    val totalPercent: Int
        get() = BoosterCalculator.totalVolumePercent(isEnabled, effectiveBoostPercent)

    val safetyLevel: BoostSafetyLevel
        get() = BoosterCalculator.safetyLevel(isEnabled, effectiveBoostPercent)
}

object BoosterStateHolder {
    private const val PREFS_NAME = "volume_booster_prefs"
    private const val KEY_BOOST_PERCENT = "boost_percent"
    private const val KEY_MAX_LIMIT = "max_boost_limit"
    private const val KEY_WARNING_ACK = "warning_acknowledged"

    private val _state = MutableStateFlow(BoosterState())
    val state: StateFlow<BoosterState> = _state.asStateFlow()

    @Volatile
    private var initialized = false

    fun init(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val savedMax = prefs.getInt(KEY_MAX_LIMIT, 100).coerceIn(30, 100)
            val savedPercent = BoosterCalculator.clampPercent(
                prefs.getInt(KEY_BOOST_PERCENT, 30),
                savedMax,
            )
            val warningAck = prefs.getBoolean(KEY_WARNING_ACK, false)

            _state.update { current ->
                current.copy(
                    boostPercent = savedPercent,
                    maxBoostLimit = savedMax,
                    hasAcknowledgedWarning = warningAck,
                )
            }
            initialized = true
        }
    }

    fun updateActiveState(
        context: Context,
        isEnabled: Boolean,
        boostPercent: Int,
        isServiceRunning: Boolean,
        errorMessage: String? = null,
    ) {
        val currentMax = _state.value.maxBoostLimit
        val clamped = BoosterCalculator.clampPercent(boostPercent, currentMax)
        persistInt(context, KEY_BOOST_PERCENT, clamped)
        _state.update {
            it.copy(
                isEnabled = isEnabled,
                boostPercent = clamped,
                isServiceRunning = isServiceRunning,
                errorMessage = errorMessage,
            )
        }
    }

    fun updateBoostPercentDraft(context: Context, boostPercent: Int) {
        val clamped = BoosterCalculator.clampPercent(boostPercent, _state.value.maxBoostLimit)
        persistInt(context, KEY_BOOST_PERCENT, clamped)
        _state.update {
            it.copy(
                boostPercent = clamped,
                errorMessage = null,
            )
        }
    }

    fun updateMaxBoostLimit(context: Context, newLimit: Int) {
        val safeLimit = newLimit.coerceIn(30, 100)
        persistInt(context, KEY_MAX_LIMIT, safeLimit)
        _state.update { current ->
            val adjustedPercent = BoosterCalculator.clampPercent(current.boostPercent, safeLimit)
            persistInt(context, KEY_BOOST_PERCENT, adjustedPercent)
            current.copy(
                maxBoostLimit = safeLimit,
                boostPercent = adjustedPercent,
            )
        }
    }

    fun acknowledgeWarning(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_WARNING_ACK, true).apply()
        _state.update { it.copy(hasAcknowledgedWarning = true) }
    }

    fun setError(message: String?) {
        _state.update { it.copy(errorMessage = message) }
    }

    private fun persistInt(context: Context, key: String, value: Int) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putInt(key, value).apply()
    }
}
