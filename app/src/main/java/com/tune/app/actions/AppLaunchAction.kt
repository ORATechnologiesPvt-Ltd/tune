package com.tune.app.actions

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import com.tune.app.data.ActionResult
import com.tune.app.data.ActionStatus

class AppLaunchAction(private val context: Context) {
    fun openAppByName(name: String): ActionResult {
        val n = name.lowercase().trim()
        val known = mapOf(
            "whatsapp" to "com.whatsapp",
            "youtube" to "com.google.android.youtube",
            "chrome" to "com.android.chrome",
            "settings" to "com.android.settings",
            "camera" to "com.android.camera",
            "gmail" to "com.google.android.gm",
            "maps" to "com.google.android.apps.maps",
            "google maps" to "com.google.android.apps.maps",
            "spotify" to "com.spotify.music",
            "phonepe" to "com.phonepe.app",
            "gpay" to "com.google.android.apps.nbu.paisa.user",
            "google pay" to "com.google.android.apps.nbu.paisa.user",
            "paytm" to "net.one97.paytm",
            "instagram" to "com.instagram.android",
            "telegram" to "org.telegram.messenger"
        )
        val pkg = known.entries.firstOrNull { n.contains(it.key) }?.value
        if (pkg != null) return launchPackage(pkg, n)

        // try search installed apps
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN, null).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = pm.queryIntentActivities(intent, 0)
        val match = apps.firstOrNull { pm.getApplicationLabel(it.activityInfo.applicationInfo).toString().lowercase().contains(n) }
        if (match != null) {
            val launch = pm.getLaunchIntentForPackage(match.activityInfo.packageName) ?: return fail("App khul nahi paya.")
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launch)
            val label = pm.getApplicationLabel(match.activityInfo.applicationInfo).toString()
            return ActionResult("Opening $label", "$label khol raha hoon.", ActionStatus.SUCCESS, openedApp = label)
        }
        return fail("Mujhe '$name' app nahi mila.")
    }

    fun launchPackage(pkg: String, label: String): ActionResult {
        val pm = context.packageManager
        val launch = pm.getLaunchIntentForPackage(pkg)
        return if (launch != null) {
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launch)
            val nice = label.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
            ActionResult("Opening $nice", "$nice khol raha hoon.", ActionStatus.SUCCESS, openedApp = nice)
        } else {
            // open play store page
            try {
                val i = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(i)
                ActionResult("App installed nahi hai, Play Store khol raha hoon.", "App installed nahi mila. Play Store khol diya.", ActionStatus.INFO)
            } catch (_: Exception) {
                fail("App installed nahi hai.")
            }
        }
    }

    private fun fail(msg: String) = ActionResult(msg, msg, ActionStatus.FAILED)
}
