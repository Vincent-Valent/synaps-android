package app.synaps.studio.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class SynapsAccessibilityService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())
    private var macroRunnable: Runnable? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        _connected.value = true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Not logging UI events; only used for user-initiated touch macro playback
    }

    override fun onInterrupt() {
        stopMacroLoop()
    }

    override fun onDestroy() {
        stopMacroLoop()
        instance = null
        _connected.value = false
        _macroRunning.value = false
        super.onDestroy()
    }

    fun startTapMacro(xFraction: Float, yFraction: Float, intervalMs: Long) {
        stopMacroLoop()
        val dm = resources.displayMetrics
        val px = (dm.widthPixels * xFraction.coerceIn(0.05f, 0.95f))
        val py = (dm.heightPixels * yFraction.coerceIn(0.05f, 0.95f))
        val delay = intervalMs.coerceIn(45L, 5000L)

        _macroRunning.value = true
        val task = object : Runnable {
            override fun run() {
                if (!_macroRunning.value) return
                performSingleTap(px, py)
                handler.postDelayed(this, delay)
            }
        }
        macroRunnable = task
        handler.post(task)
    }

    fun stopMacroLoop() {
        _macroRunning.value = false
        macroRunnable?.let { handler.removeCallbacks(it) }
        macroRunnable = null
    }

    private fun performSingleTap(x: Float, y: Float) {
        val path = Path().apply { moveTo(x, y) }
        val stroke = GestureDescription.StrokeDescription(path, 0L, 25L)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        dispatchGesture(gesture, null, null)
    }

    companion object {
        @Volatile
        var instance: SynapsAccessibilityService? = null
            private set

        private val _connected = MutableStateFlow(false)
        val connected: StateFlow<Boolean> = _connected

        private val _macroRunning = MutableStateFlow(false)
        val macroRunning: StateFlow<Boolean> = _macroRunning
    }
}
