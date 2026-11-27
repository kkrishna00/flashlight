package com.stringsAttached.flashlight.services

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.stringsAttached.flashlight.R
import com.stringsAttached.flashlight.controller.FlashlightController
import com.stringsAttached.flashlight.controller.TorchMode
import com.stringsAttached.flashlight.ui.MainActivity

class TorchService : Service() {

    companion object {
        const val CHANNEL_ID = "torch_channel"
        const val NOTIFICATION_ID = 1001

        const val ACTION_TOGGLE_TORCH = "com.stringsAttached.flashlight.TOGGLE_TORCH"
        const val ACTION_MODE_NEXT = "com.stringsAttached.flashlight.MODE_NEXT"
        const val ACTION_STOP_SERVICE = "com.stringsAttached.flashlight.STOP_SERVICE"
        const val ACTION_UPDATE_NOTIFICATION = "com.stringsAttached.flashlight.UPDATE_NOTIFICATION"
    }

    private lateinit var notificationManager: NotificationManager
    private var isForegroundStarted = false

    override fun onCreate() {
        super.onCreate()
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        FlashlightController.initialize(applicationContext)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_TOGGLE_TORCH -> {
                FlashlightController.toggleTorch(applicationContext)
            }
            ACTION_MODE_NEXT -> {
                val currentMode = FlashlightController.state.value.mode
                val nextMode = when (currentMode) {
                    TorchMode.TORCH -> TorchMode.STROBE
                    TorchMode.STROBE -> TorchMode.SOS
                    TorchMode.SOS -> TorchMode.SCREEN
                    TorchMode.SCREEN -> TorchMode.TORCH
                }
                FlashlightController.setMode(applicationContext, nextMode)
            }
            ACTION_STOP_SERVICE -> {
                FlashlightController.turnOff(applicationContext)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                } else {
                    @Suppress("DEPRECATION")
                    stopForeground(true)
                }
                stopSelf()
                return START_NOT_STICKY
            }
        }

        updateNotification()
        return START_STICKY
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Flashlight Controls",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Foreground service notification for active flashlight"
                setShowBadge(false)
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val state = FlashlightController.state.value

        // Main Tap Action -> Open MainActivity
        val contentIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingContentIntent = PendingIntent.getActivity(
            this,
            0,
            contentIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Toggle Action Intent
        val toggleIntent = Intent(this, TorchService::class.java).apply {
            action = ACTION_TOGGLE_TORCH
        }
        val pendingToggleIntent = PendingIntent.getService(
            this,
            1,
            toggleIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Next Mode Action Intent
        val modeIntent = Intent(this, TorchService::class.java).apply {
            action = ACTION_MODE_NEXT
        }
        val pendingModeIntent = PendingIntent.getService(
            this,
            2,
            modeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Stop Action Intent
        val stopIntent = Intent(this, TorchService::class.java).apply {
            action = ACTION_STOP_SERVICE
        }
        val pendingStopIntent = PendingIntent.getService(
            this,
            3,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (state.isTorchOn) "Flashlight is ON" else "Flashlight is OFF"
        val subtitle = when {
            !state.isTorchOn -> "Tap to turn on"
            state.mode == TorchMode.TORCH -> "Standard Torch"
            state.mode == TorchMode.STROBE -> "Strobe (${state.strobeFrequencyHz} Hz)"
            state.mode == TorchMode.SOS -> "SOS Emergency Signal"
            state.mode == TorchMode.SCREEN -> "Screen Soft Light"
            else -> "Active"
        }

        val toggleLabel = if (state.isTorchOn) "TURN OFF" else "TURN ON"

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setSmallIcon(R.mipmap.ic_flashlight)
            .setContentIntent(pendingContentIntent)
            .setOngoing(state.isTorchOn)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(0, toggleLabel, pendingToggleIntent)
            .addAction(0, "MODE", pendingModeIntent)
            .addAction(0, "STOP", pendingStopIntent)
            .build()
    }

    private fun updateNotification() {
        val hasCamPermission = ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        val notification = buildNotification()

        if (!hasCamPermission) {
            // Permission not yet granted, update via notification manager directly if registered
            notificationManager.notify(NOTIFICATION_ID, notification)
            return
        }

        try {
            if (!isForegroundStarted) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(
                        NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA
                    )
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }
                isForegroundStarted = true
            } else {
                notificationManager.notify(NOTIFICATION_ID, notification)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            // Fallback notify
            try {
                notificationManager.notify(NOTIFICATION_ID, notification)
            } catch (ex: Exception) {
                ex.printStackTrace()
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
