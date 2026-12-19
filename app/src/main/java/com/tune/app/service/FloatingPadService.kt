package com.tune.app.service

import android.animation.ValueAnimator
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.TextView
import kotlin.math.abs
import androidx.core.app.NotificationCompat
import com.tune.app.MainActivity
import com.tune.app.R
import com.tune.app.TuneApp

class FloatingPadService : Service() {
    private var wm: WindowManager? = null
    private var bubble: View? = null
    private var label: TextView? = null
    private var animator: ValueAnimator? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) { removeBubble(); stopForegroundCompat(); stopSelf(); return START_NOT_STICKY }
        try {
            startFg(buildNotification())
        } catch (_: Throwable) {
            stopSelf(); return START_NOT_STICKY
        }
        if (Settings.canDrawOverlays(this)) {
            try { showBubble() } catch (_: Throwable) { stopSelf(); return START_NOT_STICKY }
        } else stopSelf()
        return START_STICKY
    }

    private fun startFg(notification: android.app.Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIF_PAD_ID, notification, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIF_PAD_ID, notification, 0)
        } else {
            startForeground(NOTIF_PAD_ID, notification)
        }
    }

    private fun buildNotification() = NotificationCompat.Builder(this, TuneApp.CHANNEL_PAD)
        .setSmallIcon(R.drawable.ic_launcher_foreground)
        .setContentTitle("Tune pad active")
        .setContentText("Floating pad chal raha hai. Tap to open.")
        .setOngoing(true)
        .build()

    private fun showBubble() {
        if (bubble != null) return
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val size = dp(62)
        val container = FrameLayout(this)
        val dot = View(this).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                colors = intArrayOf(0xFF5FC9BE.toInt(), 0xFF0F766E.toInt())
                gradientType = GradientDrawable.RADIAL_GRADIENT
                gradientRadius = size * 0.7f
            }
        }
        val avatar = com.tune.app.data.AppPrefs(this).getSettings().avatarId
        val emoji = com.tune.app.data.AvatarId.fromId(avatar).emoji
        val inner = TextView(this).apply {
            text = emoji
            textSize = 22f
            gravity = Gravity.CENTER
        }
        val lbl = TextView(this).apply {
            text = "Tune"
            textSize = 10f
            setTextColor(0xFF0F766E.toInt())
            setPadding(dp(8), dp(2), dp(8), dp(2))
            background = GradientDrawable().apply {
                cornerRadius = dp(10).toFloat()
                setColor(0xFFF1F7F6.toInt())
                setStroke(1, 0xFFD7EAE7.toInt())
            }
            visibility = View.GONE
        }
        label = lbl
        container.addView(dot, FrameLayout.LayoutParams(size, size))
        container.addView(inner, FrameLayout.LayoutParams(size, size))
        val wrap = FrameLayout(this)
        wrap.addView(container, FrameLayout.LayoutParams(size, size))
        wrap.addView(lbl, FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT).apply {
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            topMargin = size + dp(6)
        })

        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = dp(12)
            y = dp(180)
        }

        var downX = 0f; var downY = 0f; var startX = 0; var startY = 0; var moved = false
        wrap.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { downX = e.rawX; downY = e.rawY; startX = params.x; startY = params.y; moved = false; true }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (downX - e.rawX).toInt()
                    val dy = (e.rawY - downY).toInt()
                    if (abs(dx) > dp(4) || abs(dy) > dp(4)) moved = true
                    params.x = startX + dx
                    params.y = startY + dy
                    wm?.updateViewLayout(wrap, params)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) {
                        val open = Intent(this, MainActivity::class.java).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP) }
                        startActivity(open)
                    }
                    true
                }
                else -> false
            }
        }
        wrap.setOnLongClickListener {
            // long press stops pad
            stopSelf()
            true
        }

        bubble = wrap
        try {
            wm?.addView(wrap, params)
            startPulse(dot)
        } catch (_: Throwable) { bubble = null }
    }

    private fun startPulse(v: View) {
        animator = ValueAnimator.ofFloat(1f, 1.08f).apply {
            duration = 1200
            repeatMode = ValueAnimator.REVERSE
            repeatCount = ValueAnimator.INFINITE
            addUpdateListener { v.scaleX = it.animatedValue as Float; v.scaleY = it.animatedValue as Float }
            start()
        }
    }

    private fun removeBubble() {
        animator?.cancel(); animator = null
        bubble?.let { runCatching { wm?.removeView(it) } }
        bubble = null
    }

    private fun stopForegroundCompat() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) stopForeground(STOP_FOREGROUND_REMOVE) else @Suppress("DEPRECATION") stopForeground(true)
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    override fun onDestroy() { removeBubble(); super.onDestroy() }

    companion object {
        const val ACTION_STOP = "com.tune.app.action.STOP_PAD"
        private const val NOTIF_PAD_ID = 1002
        fun start(context: Context) {
            if (!Settings.canDrawOverlays(context)) return
            try {
                val i = Intent(context, FloatingPadService::class.java)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(i) else context.startService(i)
            } catch (_: Throwable) { }
        }
        fun stop(context: Context) {
            try { context.startService(Intent(context, FloatingPadService::class.java).apply { action = ACTION_STOP }) } catch (_: Throwable) { }
        }
    }
}
