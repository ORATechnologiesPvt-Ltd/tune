package com.tune.app.agent

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Bitmap
import android.graphics.Path
import android.os.Build
import android.os.Bundle
import android.view.Display
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import java.io.ByteArrayOutputStream
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import android.util.Base64
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import androidx.core.content.ContextCompat

class TuneAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // No-op. We query the active window on demand.
    }

    override fun onInterrupt() {
        // No-op
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }

    fun snapshotTree(maxNodes: Int = 120): String {
        val root = rootInActiveWindow ?: return "(no active window)"
        val sb = StringBuilder()
        var count = 0
        fun walk(node: AccessibilityNodeInfo?, depth: Int) {
            if (node == null || count >= maxNodes) return
            val r = android.graphics.Rect()
            node.getBoundsInScreen(r)
            val text = (node.text?.toString() ?: "").replace('\n', ' ').trim()
            val desc = (node.contentDescription?.toString() ?: "").replace('\n', ' ').trim()
            val cls = node.className?.toString()?.substringAfterLast('.') ?: ""
            val id = node.viewIdResourceName?.substringAfterLast('/') ?: ""
            val clickable = node.isClickable
            val editable = node.isEditable
            val scrollable = node.isScrollable
            val enabled = node.isEnabled
            val hasUseful = text.isNotBlank() || desc.isNotBlank() || clickable || editable || scrollable
            if (hasUseful) {
                sb.append("  ".repeat(depth.coerceAtMost(8)))
                sb.append("- ").append(cls)
                if (id.isNotBlank()) sb.append(" id=").append(id)
                if (text.isNotBlank()) sb.append(" text=\"").append(text.take(80)).append('"')
                if (desc.isNotBlank()) sb.append(" desc=\"").append(desc.take(80)).append('"')
                sb.append(" bounds=[").append(r.left).append(',').append(r.top).append(',').append(r.right).append(',').append(r.bottom).append(']')
                if (clickable) sb.append(" clickable")
                if (editable) sb.append(" editable")
                if (scrollable) sb.append(" scrollable")
                if (!enabled) sb.append(" disabled")
                sb.append('\n')
                count++
            }
            for (i in 0 until node.childCount) {
                if (count >= maxNodes) break
                walk(node.getChild(i), depth + 1)
            }
        }
        walk(root, 0)
        if (count == 0) return "(no useful nodes)"
        return sb.toString().take(6000)
    }

    fun getScreenSize(): Pair<Int, Int> {
        val dm = resources.displayMetrics
        return dm.widthPixels to dm.heightPixels
    }

    suspend fun takeScreenshotBase64(): String? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        val executor = ContextCompat.getMainExecutor(this)
        return suspendCancellableCoroutine { cont ->
            takeScreenshot(Display.DEFAULT_DISPLAY, executor, object : TakeScreenshotCallback {
                override fun onSuccess(screenshot: ScreenshotResult) {
                    try {
                        val hw = Bitmap.wrapHardwareBuffer(screenshot.hardwareBuffer, screenshot.colorSpace)
                        val bmp = hw?.copy(Bitmap.Config.ARGB_8888, false)
                        screenshot.hardwareBuffer.close()
                        hw?.recycle()
                        if (bmp == null) { cont.resume(null); return }
                        val scaled = scaleForModel(bmp)
                        val out = ByteArrayOutputStream()
                        scaled.compress(Bitmap.CompressFormat.JPEG, 70, out)
                        if (scaled !== bmp) scaled.recycle()
                        bmp.recycle()
                        cont.resume(Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP))
                    } catch (_: Throwable) {
                        cont.resume(null)
                    }
                }
                override fun onFailure(errorCode: Int) { cont.resume(null) }
            })
        }
    }

    private fun scaleForModel(src: Bitmap): Bitmap {
        val maxW = 720
        if (src.width <= maxW) return src
        val h = (src.height * (maxW.toFloat() / src.width)).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(src, maxW, h, true)
    }

    fun performTap(x: Int, y: Int): Boolean {
        val path = Path().apply { moveTo(x.toFloat(), y.toFloat()) }
        val stroke = GestureDescription.StrokeDescription(path, 0, 100)
        return dispatch(GestureDescription.Builder().addStroke(stroke).build())
    }

    fun performLongPress(x: Int, y: Int): Boolean {
        val path = Path().apply { moveTo(x.toFloat(), y.toFloat()) }
        val stroke = GestureDescription.StrokeDescription(path, 0, 800)
        return dispatch(GestureDescription.Builder().addStroke(stroke).build())
    }

    fun performSwipe(x1: Int, y1: Int, x2: Int, y2: Int): Boolean {
        val path = Path().apply { moveTo(x1.toFloat(), y1.toFloat()); lineTo(x2.toFloat(), y2.toFloat()) }
        val stroke = GestureDescription.StrokeDescription(path, 0, 350)
        return dispatch(GestureDescription.Builder().addStroke(stroke).build())
    }

    fun performBack(): Boolean = performGlobalAction(GLOBAL_ACTION_BACK)
    fun performHome(): Boolean = performGlobalAction(GLOBAL_ACTION_HOME)

    fun performType(text: String): Boolean {
        val root = rootInActiveWindow ?: return false
        val focused = findFocused(root) ?: root.findFocusableEditable() ?: return false
        val args = Bundle().apply { putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text) }
        return focused.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
    }

    private fun findFocused(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        if (node.isFocused && node.isEditable) return node
        for (i in 0 until node.childCount) {
            val r = findFocused(node.getChild(i) ?: continue)
            if (r != null) return r
        }
        return null
    }

    private fun AccessibilityNodeInfo.findFocusableEditable(): AccessibilityNodeInfo? {
        if (isEditable) return this
        for (i in 0 until childCount) {
            val r = (getChild(i) ?: continue).findFocusableEditable()
            if (r != null) return r
        }
        return null
    }

    fun performClickNodeByText(target: String): Boolean {
        val root = rootInActiveWindow ?: return false
        val node = findNodeByText(root, target.lowercase()) ?: return false
        var cur: AccessibilityNodeInfo? = node
        while (cur != null) {
            if (cur.isClickable) return cur.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            cur = cur.parent
        }
        return false
    }

    private fun findNodeByText(node: AccessibilityNodeInfo, needle: String): AccessibilityNodeInfo? {
        val t = (node.text?.toString() ?: "").lowercase()
        val d = (node.contentDescription?.toString() ?: "").lowercase()
        if ((t.contains(needle) || d.contains(needle)) && (t.isNotBlank() || d.isNotBlank())) return node
        for (i in 0 until node.childCount) {
            val r = findNodeByText(node.getChild(i) ?: continue, needle)
            if (r != null) return r
        }
        return null
    }

    fun openApp(packageName: String): Boolean {
        return try {
            val intent = packageManager.getLaunchIntentForPackage(packageName) ?: return false
            intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(intent)
            true
        } catch (_: Exception) { false }
    }

    private fun dispatch(gesture: GestureDescription): Boolean {
        val latch = CountDownLatch(1)
        val ok = AtomicReference(false)
        val dispatched = dispatchGesture(gesture, object : GestureResultCallback() {
            override fun onCompleted(gestureDescription: GestureDescription?) { ok.set(true); latch.countDown() }
            override fun onCancelled(gestureDescription: GestureDescription?) { ok.set(false); latch.countDown() }
        }, null)
        if (!dispatched) return false
        latch.await(1500, TimeUnit.MILLISECONDS)
        return ok.get()
    }

    companion object {
        @Volatile var instance: TuneAccessibilityService? = null
        fun isEnabled(): Boolean = instance != null
    }
}
