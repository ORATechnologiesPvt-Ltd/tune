package com.tune.app.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

class AppPrefs(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("tune_prefs", Context.MODE_PRIVATE)

    fun isOnboardingDone(): Boolean = prefs.getBoolean("onboarding_done", false)
    fun setOnboardingDone(done: Boolean) = prefs.edit().putBoolean("onboarding_done", done).apply()

    fun getSettings(): AppSettings = AppSettings(
        language = prefs.getString("language", "hinglish") ?: "hinglish",
        darkMode = prefs.getBoolean("dark_mode", false),
        ttsSpeed = prefs.getFloat("tts_speed", 1.0f),
        floatingPadEnabled = prefs.getBoolean("floating_pad", true),
        wakeWordEnabled = prefs.getBoolean("wake_word", false),
        screenOffWakeEnabled = prefs.getBoolean("screen_off_wake", false),
        autoListenAfterWake = prefs.getBoolean("auto_listen_after_wake", true),
        confirmCalls = prefs.getBoolean("confirm_calls", true),
        confirmMessages = prefs.getBoolean("confirm_messages", true),
        confirmPayments = prefs.getBoolean("confirm_payments", true),
    )

    fun saveSettings(s: AppSettings) {
        prefs.edit()
            .putString("language", s.language)
            .putBoolean("dark_mode", s.darkMode)
            .putFloat("tts_speed", s.ttsSpeed)
            .putBoolean("floating_pad", s.floatingPadEnabled)
            .putBoolean("wake_word", s.wakeWordEnabled)
            .putBoolean("screen_off_wake", s.screenOffWakeEnabled)
            .putBoolean("auto_listen_after_wake", s.autoListenAfterWake)
            .putBoolean("confirm_calls", s.confirmCalls)
            .putBoolean("confirm_messages", s.confirmMessages)
            .putBoolean("confirm_payments", s.confirmPayments)
            .apply()
    }

    fun getLogs(): List<LogEntry> {
        val raw = prefs.getString("action_logs", "[]") ?: "[]"
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                LogEntry(
                    id = o.optString("id"),
                    timeMs = o.optLong("timeMs"),
                    command = o.optString("command"),
                    action = o.optString("action"),
                    result = o.optString("result"),
                    status = runCatching { ActionStatus.valueOf(o.optString("status")) }.getOrDefault(ActionStatus.INFO)
                )
            }
        } catch (_: Exception) { emptyList() }
    }

    fun addLog(entry: LogEntry) {
        val list = getLogs().toMutableList()
        list.add(0, entry)
        val trimmed = list.take(200)
        val arr = JSONArray()
        trimmed.forEach { e ->
            arr.put(JSONObject().apply {
                put("id", e.id)
                put("timeMs", e.timeMs)
                put("command", e.command)
                put("action", e.action)
                put("result", e.result)
                put("status", e.status.name)
            })
        }
        prefs.edit().putString("action_logs", arr.toString()).apply()
    }

    fun clearLogs() = prefs.edit().putString("action_logs", "[]").apply()
}
