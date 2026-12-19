package com.tune.app.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.tune.app.data.AppPrefs

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        val prefs = AppPrefs(context)
        val s = prefs.getSettings()
        if (s.floatingPadEnabled) {
            FloatingPadService.start(context)
        }
    }
}
