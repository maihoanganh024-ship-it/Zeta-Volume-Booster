package com.volumebooster.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.audiofx.LoudnessEnhancer
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.volumebooster.app.MainActivity
import com.volumebooster.app.R
import com.volumebooster.app.audio.BoosterCalculator
import com.volumebooster.app.audio.BoosterStateHolder
import java.util.Locale

class VolumeBoosterService : Service() {

    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var isForegroundStarted = false

    override fun onCreate() {
        super.onCreate()
        BoosterStateHolder.init(this)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopBoostingAndSelf()
                return START_NOT_STICKY
            }

            ACTION_START_OR_UPDATE, null -> {
                val requestedPercent = intent?.getIntExtra(
                    EXTRA_BOOST_PERCENT,
                    BoosterStateHolder.state.value.boostPercent,
                ) ?: BoosterStateHolder.state.value.boostPercent

                val clampedPercent = BoosterCalculator.clampPercent(
                    requestedPercent,
                    BoosterStateHolder.state.value.maxBoostLimit,
                )

                startForegroundSafe(clampedPercent)
                val applied = applyLoudnessBoost(clampedPercent)
                if (!applied) {
                    stopSelf()
                    return START_NOT_STICKY
                }
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        releaseLoudnessEnhancer()
        val currentPercent = BoosterStateHolder.state.value.boostPercent
        val currentError = BoosterStateHolder.state.value.errorMessage
        BoosterStateHolder.updateActiveState(
            context = this,
            isEnabled = false,
            boostPercent = currentPercent,
            isServiceRunning = false,
            errorMessage = currentError,
        )
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startForegroundSafe(boostPercent: Int) {
        val notification = buildNotification(boostPercent)
        if (!isForegroundStarted) {
            val serviceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            } else {
                0
            }
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                notification,
                serviceType,
            )
            isForegroundStarted = true
        } else {
            val manager = getSystemService(NotificationManager::class.java)
            manager?.notify(NOTIFICATION_ID, notification)
        }
    }

    private fun applyLoudnessBoost(boostPercent: Int): Boolean {
        return try {
            val enhancer = loudnessEnhancer ?: LoudnessEnhancer(GLOBAL_AUDIO_SESSION_ID).also {
                loudnessEnhancer = it
            }
            val gainMb = BoosterCalculator.percentToMillibels(boostPercent)
            enhancer.setTargetGain(gainMb)
            enhancer.enabled = boostPercent > 0

            BoosterStateHolder.updateActiveState(
                context = this,
                isEnabled = true,
                boostPercent = boostPercent,
                isServiceRunning = true,
                errorMessage = null,
            )
            true
        } catch (t: Throwable) {
            releaseLoudnessEnhancer()
            BoosterStateHolder.updateActiveState(
                context = this,
                isEnabled = false,
                boostPercent = boostPercent,
                isServiceRunning = false,
                errorMessage = "Thiết bị này hạn chế LoudnessEnhancer toàn hệ thống (${t.localizedMessage ?: t.javaClass.simpleName}).",
            )
            false
        }
    }

    private fun stopBoostingAndSelf() {
        releaseLoudnessEnhancer()
        val currentPercent = BoosterStateHolder.state.value.boostPercent
        BoosterStateHolder.updateActiveState(
            context = this,
            isEnabled = false,
            boostPercent = currentPercent,
            isServiceRunning = false,
            errorMessage = null,
        )
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        isForegroundStarted = false
        stopSelf()
    }

    private fun releaseLoudnessEnhancer() {
        runCatching {
            loudnessEnhancer?.apply {
                setTargetGain(0)
                enabled = false
                release()
            }
        }
        loudnessEnhancer = null
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = getString(R.string.notification_channel_description)
                setShowBadge(false)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(boostPercent: Int): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openAppPendingIntent = PendingIntent.getActivity(
            this,
            REQUEST_OPEN_APP,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val stopIntent = Intent(this, VolumeBoosterService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            REQUEST_STOP_SERVICE,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val totalPercent = BoosterCalculator.totalVolumePercent(isEnabled = true, boostPercent = boostPercent)
        val db = BoosterCalculator.percentToDecibels(boostPercent)
        val contentText = if (boostPercent > 0) {
            String.format(
                Locale.US,
                "Đang khuếch đại +%d%% (Tổng %d%% • +%.1f dB)",
                boostPercent,
                totalPercent,
                db,
            )
        } else {
            "Đang chạy nền (Mức boost: +0%)"
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_boost_notification)
            .setContentTitle(getString(R.string.notification_title))
            .setContentText(contentText)
            .setContentIntent(openAppPendingIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(
                0,
                getString(R.string.notification_stop_action),
                stopPendingIntent,
            )
            .build()
    }

    companion object {
        private const val GLOBAL_AUDIO_SESSION_ID = 0
        private const val CHANNEL_ID = "volume_booster_channel"
        private const val NOTIFICATION_ID = 1001
        private const val REQUEST_OPEN_APP = 10
        private const val REQUEST_STOP_SERVICE = 11

        const val ACTION_START_OR_UPDATE = "com.volumebooster.app.action.START_OR_UPDATE"
        const val ACTION_STOP = "com.volumebooster.app.action.STOP"
        const val EXTRA_BOOST_PERCENT = "extra_boost_percent"

        fun startOrUpdate(context: Context, boostPercent: Int) {
            val intent = Intent(context, VolumeBoosterService::class.java).apply {
                action = ACTION_START_OR_UPDATE
                putExtra(EXTRA_BOOST_PERCENT, boostPercent)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, VolumeBoosterService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching { context.startService(intent) }
        }
    }
}
