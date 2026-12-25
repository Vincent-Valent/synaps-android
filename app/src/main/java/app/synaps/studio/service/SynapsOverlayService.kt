package app.synaps.studio.service

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import app.synaps.studio.MainActivity
import app.synaps.studio.R
import app.synaps.studio.SynapsApp
import app.synaps.studio.data.FastFlagEntry
import app.synaps.studio.data.ShizukuInjector
import app.synaps.studio.data.SynapsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class SynapsOverlayService : Service() {

    private var wm: WindowManager? = null
    private var rootView: View? = null
    private var expanded = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            removeOverlay()
            stopSelf()
            return START_NOT_STICKY
        }
        startForegroundCompat()
        if (rootView == null) {
            createFloatingHud()
        }
        _running.value = true
        return START_STICKY
    }

    override fun onDestroy() {
        removeOverlay()
        _running.value = false
        super.onDestroy()
    }

    private fun startForegroundCompat() {
        val openIntent = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, SynapsApp.CHANNEL_HUD)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }
        val n = builder
            .setSmallIcon(R.drawable.ic_synaps_launcher)
            .setContentTitle("SYNAPS Floating HUD")
            .setContentText("Tap pill to toggle FFlags & macros over Roblox")
            .setContentIntent(openIntent)
            .setOngoing(true)
            .build()
        startForeground(102, n)
    }

    private fun dp(v: Int): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), resources.displayMetrics).toInt()

    private fun pillBg(colorHex: String, strokeHex: String, radiusDp: Int = 18): GradientDrawable {
        return GradientDrawable().apply {
            setColor(Color.parseColor(colorHex))
            setStroke(dp(1), Color.parseColor(strokeHex))
            cornerRadius = dp(radiusDp).toFloat()
        }
    }

    private fun createFloatingHud() {
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(18)
            y = dp(110)
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = pillBg("#EB0B0D12", "#40FFFFFF", 18)
            setPadding(dp(10), dp(8), dp(10), dp(8))
        }

        val header = TextView(this).apply {
            text = "SYNAPS HUD"
            setTextColor(Color.WHITE)
            textSize = 12f
            setPadding(dp(6), dp(2), dp(6), dp(2))
        }

        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            setPadding(0, dp(6), 0, 0)
        }

        fun rebuildPanel() {
            panel.removeAllViews()
            val repo = SynapsRepository(applicationContext)
            val toggles = repo.loadToggles()
            for (rule in toggles) {
                val btn = TextView(this).apply {
                    text = "${rule.label}: ${if (rule.activeB) rule.valueB else rule.valueA}"
                    setTextColor(if (rule.activeB) Color.parseColor("#6EE7B7") else Color.parseColor("#D4D8E4"))
                    textSize = 11f
                    background = pillBg("#1AFFFFFF", "#26FFFFFF", 10)
                    setPadding(dp(10), dp(6), dp(10), dp(6))
                    setOnClickListener {
                        val updated = repo.loadToggles().map {
                            if (it.id == rule.id) it.copy(activeB = !it.activeB) else it
                        }
                        repo.saveToggles(updated)
                        val newRule = updated.first { it.id == rule.id }
                        val nextVal = if (newRule.activeB) newRule.valueB else newRule.valueA
                        val flags = repo.loadFlags().toMutableList()
                        val idx = flags.indexOfFirst { it.name == newRule.flagName }
                        if (idx >= 0) flags[idx] = flags[idx].copy(value = nextVal, enabled = true)
                        else flags.add(FastFlagEntry(newRule.flagName, nextVal, true))
                        repo.saveFlags(flags)
                        SynapsVpnService.updateLivePayload(flags, repo.blockTelemetry)
                        if (ShizukuInjector.queryStatus(applicationContext).permissionGranted) {
                            Thread {
                                ShizukuInjector.applyFastFlags(applicationContext, flags, repo.unlockFpsProp, false)
                            }.start()
                        }
                        rebuildPanel()
                    }
                }
                val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
                lp.topMargin = dp(4)
                panel.addView(btn, lp)
            }

            val a11y = SynapsAccessibilityService.instance
            val macroBtn = TextView(this).apply {
                val running = SynapsAccessibilityService.macroRunning.value
                text = if (running) "Stop Touch Macro" else "Start First Touch Macro"
                setTextColor(Color.WHITE)
                textSize = 11f
                background = pillBg(if (running) "#88EF4444" else "#26FFFFFF", "#33FFFFFF", 10)
                setPadding(dp(10), dp(6), dp(10), dp(6))
                setOnClickListener {
                    if (a11y != null) {
                        if (SynapsAccessibilityService.macroRunning.value) {
                            a11y.stopMacroLoop()
                        } else {
                            val first = repo.loadMacros().firstOrNull()
                            if (first != null) {
                                a11y.startTapMacro(first.xFraction, first.yFraction, first.intervalMs)
                            }
                        }
                    }
                    rebuildPanel()
                }
            }
            val mlp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            mlp.topMargin = dp(6)
            panel.addView(macroBtn, mlp)

            val closeBtn = TextView(this).apply {
                text = "Hide HUD"
                setTextColor(Color.parseColor("#9CA3AF"))
                textSize = 11f
                setPadding(dp(8), dp(6), dp(8), dp(2))
                setOnClickListener {
                    removeOverlay()
                    stopSelf()
                }
            }
            panel.addView(closeBtn)
        }

        rebuildPanel()
        container.addView(header)
        container.addView(panel)

        var downX = 0f
        var downY = 0f
        var startX = 0
        var startY = 0
        var moved = false

        header.setOnTouchListener { _, ev ->
            when (ev.action) {
                MotionEvent.ACTION_DOWN -> {
                    downX = ev.rawX; downY = ev.rawY
                    startX = params.x; startY = params.y
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (ev.rawX - downX).toInt()
                    val dy = (ev.rawY - downY).toInt()
                    if (kotlin.math.abs(dx) > 8 || kotlin.math.abs(dy) > 8) moved = true
                    params.x = startX + dx
                    params.y = startY + dy
                    runCatching { wm?.updateViewLayout(container, params) }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) {
                        expanded = !expanded
                        panel.visibility = if (expanded) View.VISIBLE else View.GONE
                        if (expanded) rebuildPanel()
                    }
                    true
                }
                else -> false
            }
        }

        rootView = container
        wm?.addView(container, params)
    }

    private fun removeOverlay() {
        val v = rootView ?: return
        runCatching { wm?.removeView(v) }
        rootView = null
    }

    companion object {
        const val ACTION_STOP = "app.synaps.studio.OVERLAY_STOP"
        private val _running = MutableStateFlow(false)
        val running: StateFlow<Boolean> = _running
    }
}
