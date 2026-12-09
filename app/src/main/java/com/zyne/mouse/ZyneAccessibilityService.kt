package com.zyne.mouse

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Context
import android.graphics.Path
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import android.widget.Toast

class ZyneAccessibilityService : AccessibilityService() {
    private val handler = Handler(Looper.getMainLooper())

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString().orEmpty()
        if (pkg.isBlank()) return
        val label = try {
            val info = packageManager.getApplicationInfo(pkg, 0)
            packageManager.getApplicationLabel(info).toString()
        } catch (_: Exception) { pkg }
        sendBroadcast(android.content.Intent(ACTION_GAME_STATE).apply {
            setPackage(packageName)
            putExtra(EXTRA_PACKAGE, pkg)
            putExtra(EXTRA_LABEL, label)
        })
    }
    override fun onInterrupt() {}

    private fun activeProfile(): String {
        val index = getSharedPreferences("zyne_map", MODE_PRIVATE).getInt("active_profile", 0)
        return listOf("free_fire", "free_fire_max", "pubg_mobile", "call_of_duty_mobile", "game_lain")
            .getOrElse(index) { "free_fire" }
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        if (event.action != KeyEvent.ACTION_DOWN || event.repeatCount > 0) return false
        val prefs = getSharedPreferences("zyne_map", MODE_PRIVATE)
        val prefix = activeProfile() + "_"
        val mapping = (1..6).map { "key_$it" to "map_$it" }
        val selected = mapping.firstOrNull { (keyPref, _) ->
            prefs.getInt(prefix + keyPref, 0) == event.keyCode && event.keyCode != 0
        } ?: return false
        val coords = prefs.getString(prefix + selected.second, "540,900")!!.split(",")
        val x = coords.getOrNull(0)?.toFloatOrNull() ?: return false
        val y = coords.getOrNull(1)?.toFloatOrNull() ?: return false
        dispatchTap(x, y)
        val passthrough = prefs.getBoolean("passthrough_keys", false)
        return !passthrough
    }

    private fun dispatchTap(x: Float, y: Float) {
        val path = Path().apply { moveTo(x, y) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 55))
            .build()
        dispatchGesture(gesture, null, null)
    }

    private fun cancelMacro() {
        handler.removeCallbacksAndMessages(null)
    }

    private fun playSteps(steps: List<String>) {
        cancelMacro()
        if (steps.isEmpty() || steps.size > 10) return
        var elapsed = 0L
        steps.forEach { item ->
            val parts = item.split(",")
            val x = parts.getOrNull(0)?.toFloatOrNull() ?: return@forEach
            val y = parts.getOrNull(1)?.toFloatOrNull() ?: return@forEach
            val delay = (parts.getOrNull(2)?.toLongOrNull() ?: 500L).coerceIn(300L, 5000L)
            elapsed += delay
            handler.postDelayed({ dispatchTap(x, y) }, elapsed)
        }
    }

    companion object {
        const val ACTION_GAME_STATE = "com.zyne.mouse.GAME_STATE"
        const val EXTRA_PACKAGE = "package_name"
        const val EXTRA_LABEL = "app_label"

        fun stopMacro(context: Context) {
            val instance = currentInstance
            if (instance == null) Toast.makeText(context, "Layanan Zyne belum aktif", Toast.LENGTH_SHORT).show()
            else {
                instance.cancelMacro()
                Toast.makeText(context, "Macro dihentikan", Toast.LENGTH_SHORT).show()
            }
        }

        fun playMacro(context: Context, steps: List<String>) {
            val instance = currentInstance
            if (instance == null) {
                Toast.makeText(context, "Aktifkan layanan Zyne Mouse terlebih dahulu", Toast.LENGTH_SHORT).show()
                return
            }
            instance.playSteps(steps)
            Toast.makeText(context, "Macro dijalankan satu kali", Toast.LENGTH_SHORT).show()
        }
        @Volatile private var currentInstance: ZyneAccessibilityService? = null
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        currentInstance = this
    }

    override fun onDestroy() {
        currentInstance = null
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }
}
