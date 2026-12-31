package com.oaxaco.sound

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder

class GlobalAudioService : Service() {

    companion object {
        const val ACTION_START = "com.oaxaco.sound.action.START_GLOBAL"
        const val ACTION_UPDATE = "com.oaxaco.sound.action.UPDATE_GLOBAL"
        const val ACTION_STOP = "com.oaxaco.sound.action.STOP_GLOBAL"
        const val EXTRA_EQ = "global_eq"
        private const val CHANNEL_ID = "oaxaco_global_audio"
        private const val NOTIFICATION_ID = 9012
        private const val PREFS = "oaxaco_sound_settings"
    }

    private val prefs by lazy { getSharedPreferences(PREFS, MODE_PRIVATE) }
    private var foregroundStarted = false

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> stopProcessing()
            ACTION_UPDATE -> {
                enterForeground()
                applySettings(intent.getFloatArrayExtra(EXTRA_EQ) ?: savedEq())
            }
            ACTION_START, null -> {
                enterForeground()
                val result = GlobalAudioEngine.start(intent?.getFloatArrayExtra(EXTRA_EQ) ?: savedEq())
                saveStatus(result)
            }
            else -> {
                enterForeground()
                applySettings(savedEq())
            }
        }
        return START_STICKY
    }

    private fun applySettings(eq: FloatArray) {
        val status = GlobalAudioEngine.update(eq)
        saveStatus(status)
    }

    private fun savedEq(): FloatArray = floatArrayOf(
        prefs.getFloat("eq_0", -4f),
        prefs.getFloat("eq_1", -2f),
        prefs.getFloat("eq_2", 0f),
        prefs.getFloat("eq_3", 1f),
        prefs.getFloat("eq_4", 1f)
    )

    private fun saveStatus(status: String) {
        prefs.edit().putString("global_status", status).apply()
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(NOTIFICATION_ID, buildNotification(status))
    }

    private fun enterForeground() {
        if (foregroundStarted) return
        val notification = buildNotification("Iniciando procesamiento global…")
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
        foregroundStarted = true
    }

    private fun stopProcessing() {
        GlobalAudioEngine.stop()
        prefs.edit()
            .putBoolean("global_enabled", false)
            .putString("global_status", "Desactivado")
            .apply()
        if (foregroundStarted) {
            if (Build.VERSION.SDK_INT >= 24) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(true)
            }
        }
        stopSelf()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "OAXACO SOUND · efectos globales",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Indica cuándo OAXACO SOUND procesa el audio de otras aplicaciones."
                setShowBadge(false)
            }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun buildNotification(message: String): Notification {
        val stopIntent = Intent(this, GlobalAudioService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            9013,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = if (Build.VERSION.SDK_INT >= 26) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }

        return builder
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle("OAXACO SOUND · modo global")
            .setContentText(message.take(120))
            .setCategory(Notification.CATEGORY_SERVICE)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .addAction(
                Notification.Action.Builder(
                    android.R.drawable.ic_menu_close_clear_cancel,
                    "Detener",
                    stopPendingIntent
                ).build()
            )
            .build()
    }

    override fun onDestroy() {
        GlobalAudioEngine.stop()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
