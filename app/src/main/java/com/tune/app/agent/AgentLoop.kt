package com.tune.app.agent

import android.content.Context
import com.tune.app.brain.FailoverRouter
import kotlinx.coroutines.delay

class AgentLoop(
    private val context: Context,
    private val router: FailoverRouter
) {
    @Volatile var running: Boolean = false
        private set

    fun stop() { running = false }

    suspend fun run(
        command: String,
        onStep: (AgentStepLog) -> Unit,
        onAsk: (String) -> Unit,
        onDone: (String) -> Unit,
        onFail: (String) -> Unit
    ) {
        val svc = TuneAccessibilityService.instance
        if (svc == null) {
            onFail("Accessibility is off. Open Settings > Accessibility and turn on Tune Controls.")
            return
        }
        running = true
        val history = mutableListOf<String>()
        val maxSteps = 25
        val started = System.currentTimeMillis()
        for (step in 1..maxSteps) {
            if (!running) { onFail("Stopped."); return }
            if (System.currentTimeMillis() - started > 3 * 60 * 1000L) { onFail("Stopped after 3 minutes for safety."); return }

            val (w,h) = svc.getScreenSize()
            val tree = svc.snapshotTree()
            val shot = svc.takeScreenshotBase64()
            val prompt = buildPrompt(command, step, w, h, tree, history)

            val decision = router.decideAction(prompt, shot)
            if (decision.error != null) { onFail(decision.error!!); running = false; return }
            val action = try { AgentAction.fromJson(decision.text) } catch (_: Exception) {
                onFail("The model returned an invalid action. Try again."); running = false; return
            }
            history.add("step $step: ${action.action} ${action.reason ?: ""}".take(140))
            if (history.size > 8) history.removeAt(0)

            when (action.action) {
                "done" -> { onStep(AgentStepLog(step, "done", action.reason ?: "Done", true)); onDone(action.reason ?: "Done."); running = false; return }
                "fail" -> { onStep(AgentStepLog(step, "fail", action.reason ?: "Failed", false)); onFail(action.reason ?: "Could not complete the task."); running = false; return }
                "ask_user" -> { onStep(AgentStepLog(step, "ask_user", action.reason ?: "Need your input", true)); onAsk(action.reason ?: "I need your input to continue."); running = false; return }
                "wait" -> { onStep(AgentStepLog(step, "wait", action.reason ?: "Waiting", true)); delay(1200) }
                "press_back" -> { val ok = svc.performBack(); onStep(AgentStepLog(step, "press_back", action.reason ?: "Back", ok)); delay(900) }
                "press_home" -> { val ok = svc.performHome(); onStep(AgentStepLog(step, "press_home", action.reason ?: "Home", ok)); delay(900) }
                "open_app" -> {
                    val pkg = action.packageName ?: ""
                    val ok = if (pkg.isNotBlank()) svc.openApp(pkg) else false
                    onStep(AgentStepLog(step, "open_app", pkg.ifBlank { action.reason ?: "open app" }, ok))
                    delay(1400)
                }
                "type_text" -> {
                    val txt = action.text ?: ""
                    val ok = if (txt.isNotBlank()) svc.performType(txt) else false
                    onStep(AgentStepLog(step, "type_text", txt.take(60), ok))
                    delay(900)
                }
                "swipe", "scroll" -> {
                    val (x1,y1,x2,y2) = resolveSwipe(action, w, h)
                    val ok = svc.performSwipe(x1,y1,x2,y2)
                    onStep(AgentStepLog(step, action.action, "${x1},${y1}->${x2},${y2}", ok))
                    delay(900)
                }
                "tap", "long_press" -> {
                    val (x,y) = resolvePoint(action, w, h)
                    val okNode = action.text?.let { svc.performClickNodeByText(it) } ?: false
                    val ok = if (okNode) true else if (action.action == "long_press") svc.performLongPress(x,y) else svc.performTap(x,y)
                    onStep(AgentStepLog(step, action.action, action.text ?: "($x,$y)", ok))
                    delay(1100)
                }
                else -> { onStep(AgentStepLog(step, action.action, action.reason ?: "Unknown", false)); onFail("Unsupported action: ${action.action}"); running = false; return }
            }
        }
        running = false
        onFail("Reached the 25-step safety limit before finishing.")
    }

    private fun resolvePoint(a: AgentAction, w: Int, h: Int): Pair<Int, Int> {
        val x = ((a.x ?: 500) / 1000f * w).toInt().coerceIn(0, w-1)
        val y = ((a.y ?: 500) / 1000f * h).toInt().coerceIn(0, h-1)
        return x to y
    }
    private fun resolveSwipe(a: AgentAction, w: Int, h: Int): List<Int> {
        val x1 = ((a.x ?: 500) / 1000f * w).toInt().coerceIn(0, w-1)
        val y1 = ((a.y ?: 700) / 1000f * h).toInt().coerceIn(0, h-1)
        val x2 = ((a.x2 ?: 500) / 1000f * w).toInt().coerceIn(0, w-1)
        val y2 = ((a.y2 ?: 300) / 1000f * h).toInt().coerceIn(0, h-1)
        return listOf(x1,y1,x2,y2)
    }

    private fun buildPrompt(command: String, step: Int, w: Int, h: Int, tree: String, history: List<String>): String {
        return """
You are controlling an Android phone for the user. Complete this command safely.
COMMAND: $command
STEP: $step of 25
SCREEN: ${w}x${h} pixels. Coordinates must be 0-1000 normalized (x,y). (0,0)=top-left, (1000,1000)=bottom-right.
HISTORY: ${if (history.isEmpty()) "none" else history.joinToString(" | ")}

Return ONLY one JSON object with this schema:
{"action":"tap|long_press|swipe|type_text|press_back|press_home|open_app|scroll|wait|ask_user|done|fail","x":0,"y":0,"x2":0,"y2":0,"text":"...","package":"com.example","reason":"short reason"}

Rules:
- Use tap for buttons/fields. Use swipe/scroll to move content.
- Use type_text only when a text field is focused.
- Use open_app with package name when needed.
- Use ask_user if you need the user to enter password/OTP/UPI PIN or a choice.
- Use done when the command is completed. Use fail if impossible.
- Never enter passwords, OTPs, UPI PINs, or banking credentials.
- For payments, stop at the point where the user must confirm/pay (ask_user/done with reason).
- Keep reason short.

VISIBLE UI NODES (compact):
$tree
""".trim()
    }
}
