package com.example.autoclicker

import android.content.Intent
import android.graphics.PixelFormat
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.TextUtils
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.autoclicker.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    private var clickX: Float? = null
    private var clickY: Float? = null

    private var overlayMarkerView: View? = null
    private var overlayConfirmBar: View? = null
    private var windowManager: WindowManager? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        binding.btnGrantOverlay.setOnClickListener { requestOverlayPermission() }
        binding.btnGrantAccessibility.setOnClickListener { openAccessibilitySettings() }
        binding.btnSetPosition.setOnClickListener { beginPositionPicking() }
        binding.btnStart.setOnClickListener { startClicking() }
        binding.btnStop.setOnClickListener { stopClicking() }

        updateStatus()
    }

    override fun onResume() {
        super.onResume()
        updateStatus()
    }

    private fun updateStatus() {
        val overlayOk = Settings.canDrawOverlays(this)
        val accessibilityOk = isAccessibilityServiceEnabled()
        binding.statusText.text = when {
            !overlayOk -> "Status: need overlay permission (step 1)"
            !accessibilityOk -> "Status: need accessibility service (step 2)"
            clickX == null -> "Status: ready — now set a click position (step 3)"
            else -> "Status: ready to click"
        }
    }

    // ---------- Permissions ----------

    private fun requestOverlayPermission() {
        if (Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Overlay permission already granted", Toast.LENGTH_SHORT).show()
            return
        }
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:$packageName")
        )
        startActivity(intent)
    }

    private fun openAccessibilitySettings() {
        Toast.makeText(this, "Find \"Auto Clicker\" in the list and turn it on", Toast.LENGTH_LONG).show()
        startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    }

    private fun isAccessibilityServiceEnabled(): Boolean {
        val expectedComponentName = "$packageName/${AutoClickAccessibilityService::class.java.canonicalName}"
        val enabledServices = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false

        val colonSplitter = TextUtils.SimpleStringSplitter(':')
        colonSplitter.setString(enabledServices)
        while (colonSplitter.hasNext()) {
            if (colonSplitter.next().equals(expectedComponentName, ignoreCase = true)) {
                return true
            }
        }
        return false
    }

    // ---------- Position picking overlay ----------

    private fun beginPositionPicking() {
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Grant overlay permission first (step 1)", Toast.LENGTH_SHORT).show()
            return
        }
        removeOverlayViews() // in case one is already showing

        val wm = windowManager ?: return

        // Draggable red dot marking the click target.
        val marker = ImageView(this).apply {
            setImageResource(R.drawable.marker_circle)
        }
        val markerSizePx = (48 * resources.displayMetrics.density).toInt()
        val markerParams = WindowManager.LayoutParams(
            markerSizePx,
            markerSizePx,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = resources.displayMetrics.widthPixels / 2
            y = resources.displayMetrics.heightPixels / 2
        }

        var lastTouchX = 0f
        var lastTouchY = 0f
        var lastParamX = 0
        var lastParamY = 0

        marker.setOnTouchListener { view, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    lastTouchX = event.rawX
                    lastTouchY = event.rawY
                    lastParamX = markerParams.x
                    lastParamY = markerParams.y
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    markerParams.x = lastParamX + (event.rawX - lastTouchX).toInt()
                    markerParams.y = lastParamY + (event.rawY - lastTouchY).toInt()
                    wm.updateViewLayout(view, markerParams)
                    true
                }
                else -> true
            }
        }

        wm.addView(marker, markerParams)
        overlayMarkerView = marker

        // Small confirm bar so the user can lock in the position.
        val confirmBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(0xCC222222.toInt())
            setPadding(24, 16, 24, 16)
        }
        val confirmButton = android.widget.Button(this).apply {
            text = "Confirm position here"
            setOnClickListener {
                // Center of the marker is the actual click point.
                clickX = (markerParams.x + markerSizePx / 2).toFloat()
                clickY = (markerParams.y + markerSizePx / 2).toFloat()
                binding.positionText.text = "Position: (${clickX?.toInt()}, ${clickY?.toInt()})"
                removeOverlayViews()
                updateStatus()
            }
        }
        confirmBar.addView(confirmButton)

        val barParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = 100
        }
        wm.addView(confirmBar, barParams)
        overlayConfirmBar = confirmBar

        Toast.makeText(this, "Drag the red dot, then tap Confirm", Toast.LENGTH_LONG).show()
    }

    private fun overlayWindowType(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }
    }

    private fun removeOverlayViews() {
        val wm = windowManager ?: return
        overlayMarkerView?.let { runCatching { wm.removeView(it) } }
        overlayConfirmBar?.let { runCatching { wm.removeView(it) } }
        overlayMarkerView = null
        overlayConfirmBar = null
    }

    // ---------- Start / Stop ----------

    private fun startClicking() {
        val service = AutoClickAccessibilityService.instance
        if (service == null) {
            Toast.makeText(this, "Enable the accessibility service first (step 2)", Toast.LENGTH_SHORT).show()
            return
        }
        val x = clickX
        val y = clickY
        if (x == null || y == null) {
            Toast.makeText(this, "Set a click position first (step 3)", Toast.LENGTH_SHORT).show()
            return
        }

        val interval = binding.intervalInput.text.toString().toLongOrNull() ?: 500L
        val count = binding.countInput.text.toString().toIntOrNull() ?: 0

        service.startClicking(x, y, interval.coerceAtLeast(50L), count.coerceAtLeast(0)) { performed ->
            runOnUiThread {
                binding.statusText.text = "Status: clicking… ($performed clicks so far)"
            }
        }
        Toast.makeText(this, "Started. You can switch to another app now.", Toast.LENGTH_LONG).show()
    }

    private fun stopClicking() {
        AutoClickAccessibilityService.instance?.stopClicking()
        updateStatus()
        Toast.makeText(this, "Stopped", Toast.LENGTH_SHORT).show()
    }

    override fun onDestroy() {
        super.onDestroy()
        removeOverlayViews()
    }
}
