package com.tune.app.safety

import com.tune.app.data.ActionStatus
import com.tune.app.data.AppPrefs
import com.tune.app.data.LogEntry

class ActionLog(private val prefs: AppPrefs) {
    fun log(command: String, action: String, result: String, status: ActionStatus) {
        prefs.addLog(LogEntry(command = command, action = action, result = result, status = status))
    }
    fun all(): List<LogEntry> = prefs.getLogs()
    fun clear() = prefs.clearLogs()
}
