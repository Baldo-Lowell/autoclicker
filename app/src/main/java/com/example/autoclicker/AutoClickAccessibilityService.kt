package com.example.autoclicker

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent

class AutoClickAccessibilityService : AccessibilityService() {

    companion object {
        // Holds a reference to the running instance so MainActivity can start/stop it.
        var instance: AutoClickAccessibilityService? = null
            private set
    }

    private val handler = Handler(Looper.getMainLooper())
    private var clickRunnable: Runnable? = null
    private var clicksPerformed = 0

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onDestroy() {
        super.onDestroy()
        stopClicking()
        instance = null
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Not used - we only need gesture dispatch, not event monitoring.
    }

    override fun onInterrupt() {
        stopClicking()
    }

    /**
     * Begin tapping at (x, y) every [intervalMs] milliseconds.
     * If [maxClicks] is 0, clicking continues until stopClicking() is called.
     */
    fun startClicking(x: Float, y: Float, intervalMs: Long, maxClicks: Int, onCountUpdate: ((Int) -> Unit)? = null) {
        stopClicking() // cancel any existing loop first
        clicksPerformed = 0

        clickRunnable = object : Runnable {
            override fun run() {
                performTap(x, y)
                clicksPerformed++
                onCountUpdate?.invoke(clicksPerformed)

                if (maxClicks == 0 || clicksPerformed < maxClicks) {
                    handler.postDelayed(this, intervalMs)
                } else {
                    clickRunnable = null
                }
            }
        }
        handler.post(clickRunnable!!)
    }

    fun stopClicking() {
        clickRunnable?.let { handler.removeCallbacks(it) }
        clickRunnable = null
    }

    fun isClicking(): Boolean = clickRunnable != null

    private fun performTap(x: Float, y: Float) {
        val path = Path()
        path.moveTo(x, y)

        val strokeDescription = GestureDescription.StrokeDescription(path, 0, 50)
        val gestureBuilder = GestureDescription.Builder()
        gestureBuilder.addStroke(strokeDescription)

        dispatchGesture(gestureBuilder.build(), null, null)
    }
}
