package com.tune.app.actions

import android.content.Context
import android.content.Intent
import android.provider.AlarmClock
import com.tune.app.data.ActionResult
import com.tune.app.data.ActionStatus
import java.util.Calendar

class AlarmAction(private val context: Context) {
    fun setAlarm(hour: Int?, minute: Int?, label: String = "Tune alarm"): ActionResult {
        val h: Int
        val m: Int
        if (hour == null) {
            val cal = Calendar.getInstance().apply { add(Calendar.MINUTE, 1) }
            h = cal.get(Calendar.HOUR_OF_DAY)
            m = cal.get(Calendar.MINUTE)
        } else {
            h = hour
            m = minute ?: 0
        }
        return try {
            val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                putExtra(AlarmClock.EXTRA_HOUR, h)
                putExtra(AlarmClock.EXTRA_MINUTES, m)
                putExtra(AlarmClock.EXTRA_MESSAGE, label)
                putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            val ampm = if (h >= 12) "PM" else "AM"
            val hr12 = ((h + 11) % 12) + 1
            val text = String.format("%d:%02d %s", hr12, m, ampm)
            ActionResult("Alarm $text ke liye set kar raha hoon.", "Alarm $text ke liye set screen khol diya.", ActionStatus.SUCCESS)
        } catch (e: Exception) {
            ActionResult("Alarm set nahi ho paya.", e.message ?: "Failed", ActionStatus.FAILED)
        }
    }
}
