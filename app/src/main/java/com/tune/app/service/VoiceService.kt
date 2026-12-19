package com.tune.app.service

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import com.tune.app.MainActivity
import com.tune.app.R
import com.tune.app.TuneApp

class VoiceService : Service() {
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Must call startForeground quickly after startForegroundService().
        try {
            startFg(buildNotification("Tune active", "Tap Start and say what you need."))
        } catch (_: Throwable) {
            try { startForeground(NOTIF_ID, buildNotification("Tune active", "Running")) } catch (_: Throwable) {}
        }
        try {
            val action = intent?.action
            when (action) {
                ACTION_STOP -> { stopForegroundCompat(); stopSelf(); return START_NOT_STICKY }
                ACTION_WAKE -> {
                    acquireWake()
                    val open = Intent(this, MainActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                        putExtra(MainActivity.EXTRA_WAKE_SCREEN, true)
                    }
                    startActivity(open)
                }
            }
        } catch (_: Throwable) { }
        return START_STICKY
    }

    private fun startFg(notification: Notification) {
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIF_ID, notification)
        }
    }

    private fun buildNotification(title: String, text: String): Notification {
        val openIntent = Intent(this, MainActivity::class.java)
        val pi = PendingIntent.getActivity(this, 1, openIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val stopIntent = Intent(this, VoiceService::class.java).apply { action = ACTION_STOP }
        val stopPi = PendingIntent.getService(this, 2, stopIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        return NotificationCompat.Builder(this, TuneApp.CHANNEL_VOICE)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(pi)
            .setOngoing(true)
            .addAction(0, "Stop", stopPi)
            .build()
    }

    private fun acquireWake() {
        try {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = pm.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK or PowerManager.ON_AFTER_RELEASE,
                "Tune:WakeLock"
            ).apply { acquire(5000) }
        } catch (_: Throwable) { }
    }

    private fun stopForegroundCompat() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) stopForeground(STOP_FOREGROUND_REMOVE) else @Suppress("DEPRECATION") stopForeground(true)
        } catch (_: Throwable) { }
        try { wakeLock?.let { if (it.isHeld) it.release() } } catch (_: Throwable) { }
    }

    override fun onDestroy() {
        try { wakeLock?.let { if (it.isHeld) it.release() } } catch (_: Throwable) { }
        super.onDestroy()
    }

    companion object {
        const val ACTION_STOP = "com.tune.app.action.STOP_VOICE"
        const val ACTION_WAKE = "com.tune.app.action.WAKE"
        private const val NOTIF_ID = 1001

        fun start(context: Context) {
            try {
                val i = Intent(context, VoiceService::class.java)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(i) else context.startService(i)
            } catch (_: Throwable) { }
        }

        fun stop(context: Context) {
            try { context.startService(Intent(context, VoiceService::class.java).apply { action = ACTION_STOP }) } catch (_: Throwable) { }
        }
    }
}
