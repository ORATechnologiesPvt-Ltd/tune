package com.tune.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build

class TuneApp : Application() {
    override fun onCreate() {
        super.onCreate()
        try { createChannels() } catch (_: Throwable) { }
    }

    private fun createChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val voice = NotificationChannel(
                CHANNEL_VOICE, "Tune voice", NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Tune listening and working status"
                setShowBadge(false)
            }
            val pad = NotificationChannel(
                CHANNEL_PAD, "Tune floating pad", NotificationManager.IMPORTANCE_MIN
            ).apply {
                description = "Floating pad service"
                setShowBadge(false)
            }
            nm.createNotificationChannel(voice)
            nm.createNotificationChannel(pad)
        }
    }

    companion object {
        const val CHANNEL_VOICE = "tune_voice"
        const val CHANNEL_PAD = "tune_pad"
    }
}
