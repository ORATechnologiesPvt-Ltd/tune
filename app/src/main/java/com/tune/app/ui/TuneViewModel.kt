package com.tune.app.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.BatteryManager
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tune.app.actions.AlarmAction
import com.tune.app.actions.AppLaunchAction
import com.tune.app.actions.CallAction
import com.tune.app.actions.MessageAction
import com.tune.app.actions.PaymentAction
import com.tune.app.actions.SearchAction
import com.tune.app.actions.SettingsAction
import com.tune.app.brain.CommandParser
import com.tune.app.brain.FailoverRouter
import com.tune.app.data.ActionResult
import com.tune.app.data.ActionStatus
import com.tune.app.data.AppPrefs
import com.tune.app.data.AppSettings
import com.tune.app.data.ChatMessage
import com.tune.app.data.LogEntry
import com.tune.app.data.OrbState
import com.tune.app.data.PendingAction
import com.tune.app.data.ProviderConfig
import com.tune.app.data.SecureStore
import com.tune.app.safety.ActionLog
import com.tune.app.safety.SafetyGate
import com.tune.app.voice.SpeechListener
import com.tune.app.voice.TtsSpeaker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class TuneViewModel(app: Application) : AndroidViewModel(app) {
    private val ctx: Context = app.applicationContext
    private val prefs = AppPrefs(ctx)
    private val secure = SecureStore(ctx)
    private val actionLog = ActionLog(prefs)
    private val parser = CommandParser()
    private val router = FailoverRouter(secure)
    private val agentLoop = com.tune.app.agent.AgentLoop(ctx, router)

    private val _agentSteps = MutableStateFlow<List<com.tune.app.agent.AgentStepLog>>(emptyList())
    val agentSteps: kotlinx.coroutines.flow.StateFlow<List<com.tune.app.agent.AgentStepLog>> = _agentSteps.asStateFlow()
    private val _agentRunning = MutableStateFlow(false)
    val agentRunning: kotlinx.coroutines.flow.StateFlow<Boolean> = _agentRunning.asStateFlow()

    private val appLaunch = AppLaunchAction(ctx)
    private val search = SearchAction(ctx)
    private val settingsAction = SettingsAction(ctx)
    private val alarmAction = AlarmAction(ctx)
    private val callAction = CallAction(ctx)
    private val messageAction = MessageAction(ctx)
    private val paymentAction = PaymentAction(ctx)

    val tts = TtsSpeaker(ctx)
    val speech = SpeechListener(
        context = ctx,
        onPartial = { text -> _partialTranscript.value = text },
        onFinal = { text -> _partialTranscript.value = ""; handleUserText(text, fromVoice = true) },
        onError = { msg ->
            _orbState.value = OrbState.ERROR
            addAssistant(msg, ActionStatus.FAILED)
            speak(msg)
        },
        onListeningChanged = { listening ->
            _isListening.value = listening
            if (listening) _orbState.value = OrbState.LISTENING
        }
    )

    private val _settings = MutableStateFlow(prefs.getSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private val _providers = MutableStateFlow(secure.getProviders())
    val providers: StateFlow<List<ProviderConfig>> = _providers.asStateFlow()

    private val _messages = MutableStateFlow(
        listOf(
            ChatMessage(role = "assistant", text = "Hi, I'm Tune. Tap Start and say what you need.")
        )
    )
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _logs = MutableStateFlow(actionLog.all())
    val logs: StateFlow<List<LogEntry>> = _logs.asStateFlow()

    private val _orbState = MutableStateFlow(OrbState.IDLE)
    val orbState: StateFlow<OrbState> = _orbState.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _pendingAction = MutableStateFlow<PendingAction?>(null)
    val pendingAction: StateFlow<PendingAction?> = _pendingAction.asStateFlow()

    private val _statusLine = MutableStateFlow("Idle")
    val statusLine: StateFlow<String> = _statusLine.asStateFlow()

    fun refreshPermissions() { /* UI reads system permissions directly */ }

    fun updateSettings(newSettings: AppSettings) {
        prefs.saveSettings(newSettings)
        _settings.value = newSettings
        tts.setSpeed(newSettings.ttsSpeed)
    }

    fun updateProvider(provider: ProviderConfig) {
        secure.updateProvider(provider)
        _providers.value = secure.getProviders()
    }

    fun saveProviders(list: List<ProviderConfig>) {
        secure.saveProviders(list)
        _providers.value = list
    }

    fun moveProvider(from: Int, to: Int) {
        val list = _providers.value.toMutableList()
        if (from !in list.indices || to !in list.indices) return
        val item = list.removeAt(from)
        list.add(to, item)
        saveProviders(list)
    }

    fun clearLogs() {
        actionLog.clear()
        _logs.value = emptyList()
    }

    fun onMicPressed() {
        if (_isListening.value) {
            speech.stop()
            _isListening.value = false
            _orbState.value = OrbState.IDLE
            _statusLine.value = "Idle"
            return
        }
        val micGranted = androidx.core.content.ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED
        if (!micGranted) {
            _orbState.value = OrbState.ERROR
            addAssistant("Microphone permission is needed. Open Settings > Permissions to allow it.", ActionStatus.FAILED)
            speak("Microphone permission is needed.")
            return
        }
        _statusLine.value = "Listening..."
        _orbState.value = OrbState.LISTENING
        val lang = "en-IN" // STT language hint; recognizer can still catch Hindi/Hinglish
        speech.start(lang)
    }

    fun onExternalWake() {
        _statusLine.value = "Awake"
        if (_settings.value.autoListenAfterWake) onMicPressed()
    }

    fun stopSession() {
        val wasRunning = _agentRunning.value || _isListening.value || _orbState.value == OrbState.WORKING || _orbState.value == OrbState.LISTENING
        agentLoop.stop()
        speech.stop()
        _isListening.value = false
        _agentRunning.value = false
        _orbState.value = OrbState.IDLE
        _statusLine.value = "Idle"
        if (wasRunning) speak("Stopped.")
    }

    fun addWidgetRequest(context: android.content.Context) {
        runCatching {
            val i = android.content.Intent(android.appwidget.AppWidgetManager.ACTION_APPWIDGET_PICK)
            i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(i)
        }.onFailure {
            addAssistant("Long-press your home screen, tap Widgets, then add Tune.", ActionStatus.INFO)
            _logs.value = actionLog.all()
        }
    }

    fun submitText(text: String) {
        val t = text.trim()
        if (t.isBlank()) return
        handleUserText(t, fromVoice = false)
    }

    private fun handleUserText(text: String, fromVoice: Boolean) {
        addUser(text)
        _orbState.value = OrbState.THINKING
        _statusLine.value = "Thinking..."
        viewModelScope.launch {
            val parsed = parser.parse(text)
            val local = isLocalIntent(parsed.intent)
            if (local) {
                val result = executeParsed(parsed, text)
                if (result.pending != null && SafetyGate.needsConfirmation(result.pending.type, _settings.value)) {
                    _pendingAction.value = result.pending
                    _orbState.value = OrbState.IDLE
                    _statusLine.value = "Needs confirmation"
                    addAssistant(result.display, ActionStatus.NEEDS_CONFIRM)
                    speak(result.spoken)
                    actionLog.log(text, result.pending.type, "Needs confirmation", ActionStatus.NEEDS_CONFIRM)
                    _logs.value = actionLog.all()
                    return@launch
                }
                _orbState.value = when (result.status) {
                    ActionStatus.SUCCESS, ActionStatus.INFO -> OrbState.DONE
                    ActionStatus.FAILED -> OrbState.ERROR
                    else -> OrbState.IDLE
                }
                _statusLine.value = when (result.status) { ActionStatus.SUCCESS -> "Done"; ActionStatus.FAILED -> "Error"; else -> "Idle" }
                addAssistant(result.display, result.status)
                speak(result.spoken)
                actionLog.log(text, detectActionName(text), result.display, result.status)
                _logs.value = actionLog.all()
                return@launch
            }

            // Screen-agent path (Joyride-style) for open-ended commands.
            if (!com.tune.app.agent.TuneAccessibilityService.isEnabled()) {
                val msg = "Turn on Accessibility for Tune Controls first. Open Settings > Accessibility, find Tune Controls, and turn it on."
                _orbState.value = OrbState.ERROR
                _statusLine.value = "Accessibility needed"
                addAssistant(msg, ActionStatus.FAILED)
                speak("Accessibility permission is needed.")
                actionLog.log(text, "agent", msg, ActionStatus.FAILED)
                _logs.value = actionLog.all()
                return@launch
            }
            val hasProvider = _providers.value.any { it.enabled && it.apiKey.isNotBlank() }
            if (!hasProvider) {
                val msg = "Add a free API key in AI Providers first. Tune needs it to understand the screen."
                _orbState.value = OrbState.ERROR
                _statusLine.value = "API key needed"
                addAssistant(msg, ActionStatus.FAILED)
                speak("Add a free API key first.")
                actionLog.log(text, "agent", msg, ActionStatus.FAILED)
                _logs.value = actionLog.all()
                return@launch
            }

            _agentSteps.value = emptyList()
            _agentRunning.value = true
            _orbState.value = OrbState.WORKING
            _statusLine.value = "Working..."
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                agentLoop.run(
                    command = text,
                    onStep = { step ->
                    _agentSteps.value = (_agentSteps.value + step).takeLast(60)
                    actionLog.log(text, step.action, step.detail, if (step.ok) ActionStatus.INFO else ActionStatus.FAILED)
                    _logs.value = actionLog.all()
                },
                onAsk = { msg ->
                    _agentRunning.value = false
                    _orbState.value = OrbState.IDLE
                    _statusLine.value = "Needs your input"
                    addAssistant(msg, ActionStatus.NEEDS_CONFIRM)
                    speak(msg)
                },
                onDone = { msg ->
                    _agentRunning.value = false
                    _orbState.value = OrbState.DONE
                    _statusLine.value = "Done"
                    addAssistant(msg, ActionStatus.SUCCESS)
                    speak(msg)
                    actionLog.log(text, "agent_done", msg, ActionStatus.SUCCESS)
                    _logs.value = actionLog.all()
                },
                onFail = { msg ->
                    _agentRunning.value = false
                    _orbState.value = OrbState.ERROR
                    _statusLine.value = "Error"
                    addAssistant(msg, ActionStatus.FAILED)
                    speak(msg)
                    actionLog.log(text, "agent_fail", msg, ActionStatus.FAILED)
                    _logs.value = actionLog.all()
                }
            )
            }
        }
    }

    private fun isLocalIntent(intent: String): Boolean = intent in setOf(
        "call","message","payment","alarm","wifi","bluetooth","flashlight","battery","time","screenshot","open_whatsapp","open_app","youtube","search"
    )

    private suspend fun executeCommand(text: String): ActionResult {
        val parsed = parser.parse(text)
        return executeParsed(parsed, text)
    }

    private suspend fun executeParsed(parsed: com.tune.app.brain.ParsedCommand, text: String): ActionResult {
        return when (parsed.intent) {
            "open_whatsapp" -> {
                val name = parsed.slots["name"].orEmpty()
                if (name.isNotBlank()) {
                    // Open WhatsApp; direct contact chat needs contact lookup/wa.me - best effort open app
                    appLaunch.launchPackage("com.whatsapp", "WhatsApp").copy(
                        display = if (name.isBlank()) "WhatsApp khol raha hoon." else "WhatsApp khol raha hoon. '$name' ko chat me search kar lena.",
                        spoken = "WhatsApp khol raha hoon."
                    )
                } else appLaunch.launchPackage("com.whatsapp", "WhatsApp")
            }
            "open_app" -> appLaunch.openAppByName(parsed.slots["app"].orEmpty().ifBlank { "settings" })
            "youtube" -> search.youtube(parsed.slots["query"].orEmpty())
            "search" -> search.google(parsed.slots["query"].orEmpty())
            "wifi" -> settingsAction.wifi(parsed.slots["state"] ?: "toggle")
            "bluetooth" -> settingsAction.bluetooth(parsed.slots["state"] ?: "toggle")
            "flashlight" -> settingsAction.flashlight(parsed.slots["state"] ?: "toggle")
            "alarm" -> {
                val h = parsed.slots["hour"]?.toIntOrNull()
                val m = parsed.slots["minute"]?.toIntOrNull()
                alarmAction.setAlarm(h, m)
            }
            "battery" -> batteryStatus()
            "time" -> timeNow()
            "screenshot" -> ActionResult(
                "Screenshot lene ke liye phone ka Power + Volume Down dabao.",
                "Android security ki wajah se normal app background se screenshot nahi le sakta. Power + Volume Down use karo.",
                ActionStatus.INFO
            )
            "call" -> callAction.prepare(parsed.slots["name"].orEmpty())
            "message" -> messageAction.prepare(parsed.slots["name"].orEmpty(), parsed.slots["body"].orEmpty())
            "payment" -> paymentAction.prepare(parsed.slots["name"].orEmpty(), parsed.slots["amount"].orEmpty())
            "unknown" -> handleUnknownWithAi(text)
            else -> handleUnknownWithAi(text)
        }
    }

    private suspend fun handleUnknownWithAi(text: String): ActionResult {
        // Try AI only if a provider is configured; otherwise give helpful fallback.
        val hasProvider = _providers.value.any { it.enabled && (it.apiKey.isNotBlank() || it.id == "ollama_local") }
        if (!hasProvider) {
            return ActionResult(
                "I didn't understand that. Try: Open WhatsApp, Call Mom, Set alarm for 6 AM.",
                "I didn't understand that. Add a free API key in AI Providers for smarter understanding.",
                ActionStatus.FAILED
            )
        }
        _statusLine.value = "Thinking..."
        val system = "You are Tune, an Android voice assistant. Reply in short, clear English. " +
            "If the user asks to do a phone action, tell them the exact supported command. " +
            "Supported: open app, call, WhatsApp, YouTube play/search, alarm, wifi/bluetooth/flashlight, battery, time, Google search, message draft, UPI payment intent. " +
            "Never claim you can do unsafe things like entering UPI PIN/OTP/password or controlling banking screens."
        val r = router.reply(text, system)
        return if (r.error != null) {
            ActionResult("The AI provider returned an error.", "AI error: ${r.error}", ActionStatus.FAILED)
        } else {
            val prefix = if (r.failoverFrom != null) "(Auto-switched: ${r.failoverFrom})\n" else ""
            ActionResult(r.text, prefix + r.text, ActionStatus.INFO)
        }
    }

    fun confirmPending() {
        val p = _pendingAction.value ?: return
        _pendingAction.value = null
        _orbState.value = OrbState.WORKING
        _statusLine.value = "Working..."
        viewModelScope.launch {
            val result = when (p.type) {
                "call" -> callAction.execute(p.payload["number"].orEmpty())
                "message" -> messageAction.execute(p.payload["number"].orEmpty(), p.payload["body"].orEmpty())
                "payment" -> paymentAction.execute(p.payload["name"].orEmpty(), p.payload["amount"].orEmpty(), p.payload["upiId"].orEmpty())
                else -> ActionResult("Action supported nahi hai.", "Unknown action.", ActionStatus.FAILED)
            }
            _orbState.value = if (result.status == ActionStatus.SUCCESS) OrbState.DONE else OrbState.ERROR
            _statusLine.value = if (result.status == ActionStatus.SUCCESS) "Done" else "Error"
            addAssistant(result.display, result.status)
            speak(result.spoken)
            actionLog.log(p.summary, p.type, result.display, result.status)
            _logs.value = actionLog.all()
        }
    }

    fun cancelPending() {
        val p = _pendingAction.value ?: return
        _pendingAction.value = null
val msg = "Okay, cancelled."
        addAssistant(msg, ActionStatus.CANCELLED)
        speak(msg)
        actionLog.log(p.summary, p.type, "Cancelled by user", ActionStatus.CANCELLED)
        _logs.value = actionLog.all()
        _orbState.value = OrbState.IDLE
        _statusLine.value = "Idle"
    }

    fun testProvider(provider: ProviderConfig, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            val r = router.testProvider(provider)
            onResult(r.first, r.second)
        }
    }

    fun openUrl(url: String) {
        runCatching {
            ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    private fun addUser(text: String) {
        _messages.value = _messages.value + ChatMessage(role = "user", text = text)
    }

    private fun addAssistant(text: String, status: ActionStatus) {
        _messages.value = _messages.value + ChatMessage(role = "assistant", text = text, status = status)
    }

    private fun speak(text: String) {
        if (text.isBlank()) return
        tts.speak(text)
    }

    private fun batteryStatus(): ActionResult {
        val bm = ctx.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        val level = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        val msg = "Battery $level percent hai."
        return ActionResult(msg, msg, ActionStatus.INFO)
    }

    private fun timeNow(): ActionResult {
        val fmt = SimpleDateFormat("hh:mm a, dd MMM", Locale.getDefault())
        val now = fmt.format(Date())
        val msg = "Abhi time $now hai."
        return ActionResult(msg, msg, ActionStatus.INFO)
    }

    private fun detectActionName(text: String): String = parser.parse(text).intent

    override fun onCleared() {
        speech.destroy()
        tts.shutdown()
        super.onCleared()
    }
}
