package app.zyne.mouse.input

import android.os.Handler
import android.view.KeyEvent
import android.view.MotionEvent
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.min

/**
 * Menerjemahkan mouse dan keyboard menjadi sentuhan di titik-titik layar.
 * sink(action, pointerId, x, y): 0 turun, 1 angkat, 2 geser.
 */
class InputEngine(
    private val keymap: Keymap,
    private val width: Int,
    private val height: Int,
    private val handler: Handler,
    private val sink: (Int, Int, Float, Float) -> Unit,
) {
    private companion object {
        const val ID_JOY = 0
        const val ID_CAM = 1
        const val ID_FIRE = 2
        const val ID_SCOPE = 3
        const val ID_KEY_BASE = 4
        const val CAM_IDLE_MS = 140L
    }

    private fun px(p: ControlPoint) = p.xPct / 100f * width
    private fun py(p: ControlPoint) = p.yPct / 100f * height

    // Joystick
    private val held = HashSet<Int>()
    private var joyDown = false

    // Kamera
    private var camDown = false
    private var camX = 0f
    private var camY = 0f
    private val camIdle = Runnable { liftCamera() }

    // Tombol mouse
    private var fireDown = false
    private var secondaryDown = false

    private val keyPoints = keymap.points.filter { it.keyCode != null }
    private val activeKeys = HashSet<Int>()

    fun onKey(event: KeyEvent): Boolean {
        val code = event.keyCode
        val down = event.action == KeyEvent.ACTION_DOWN
        when (code) {
            KeyEvent.KEYCODE_W, KeyEvent.KEYCODE_A, KeyEvent.KEYCODE_S, KeyEvent.KEYCODE_D -> {
                if (down) held.add(code) else held.remove(code)
                updateJoystick()
                return true
            }
        }
        val index = keyPoints.indexOfFirst { it.keyCode == code }
        if (index < 0) return false
        val p = keyPoints[index]
        val id = ID_KEY_BASE + index
        if (down) {
            if (event.repeatCount == 0 && activeKeys.add(id)) sink(0, id, px(p), py(p))
        } else if (activeKeys.remove(id)) {
            sink(1, id, px(p), py(p))
        }
        return true
    }

    private fun updateJoystick() {
        val p = keymap.point(Keymap.JOYSTICK) ?: return
        var dx = (if (KeyEvent.KEYCODE_D in held) 1f else 0f) - (if (KeyEvent.KEYCODE_A in held) 1f else 0f)
        var dy = (if (KeyEvent.KEYCODE_S in held) 1f else 0f) - (if (KeyEvent.KEYCODE_W in held) 1f else 0f)
        if (dx == 0f && dy == 0f) {
            if (joyDown) {
                sink(1, ID_JOY, px(p), py(p))
                joyDown = false
            }
            return
        }
        if (dx != 0f && dy != 0f) {
            dx *= 0.7071f; dy *= 0.7071f
        }
        val r = keymap.joystickRadiusPct / 100f * height
        val x = px(p) + dx * r
        val y = py(p) + dy * r
        sink(if (joyDown) 2 else 0, ID_JOY, x, y)
        joyDown = true
    }

    /** dx dan dy: gerak mouse relatif (piksel) dari pointer capture. */
    fun onMouseMove(dx: Float, dy: Float) {
        if (dx == 0f && dy == 0f) return
        val c = keymap.point(Keymap.CAMERA) ?: return
        val box = min(width, height) * 0.28f
        if (!camDown) {
            camX = px(c); camY = py(c)
            sink(0, ID_CAM, camX, camY)
            camDown = true
        }
        camX += dx * keymap.sensitivity
        camY += dy * keymap.sensitivity
        if (abs(camX - px(c)) > box || abs(camY - py(c)) > box) {
            // Jari mendekati tepi: angkat lalu turunkan lagi di pusat agar bisa terus menggeser.
            sink(1, ID_CAM, camX, camY)
            camX = px(c); camY = py(c)
            sink(0, ID_CAM, camX, camY)
        } else {
            sink(2, ID_CAM, camX, camY)
        }
        handler.removeCallbacks(camIdle)
        handler.postDelayed(camIdle, CAM_IDLE_MS)
    }

    private fun liftCamera() {
        if (camDown) {
            sink(1, ID_CAM, camX, camY)
            camDown = false
        }
    }

    fun onButtons(buttonState: Int) {
        val primary = buttonState and MotionEvent.BUTTON_PRIMARY != 0
        val secondary = buttonState and MotionEvent.BUTTON_SECONDARY != 0
        val fire = keymap.point(Keymap.FIRE)
        if (fire != null && primary != fireDown) {
            fireDown = primary
            sink(if (primary) 0 else 1, ID_FIRE, px(fire), py(fire))
        }
        val scope = keymap.point(Keymap.SCOPE)
        if (scope != null && secondary && !secondaryDown) {
            // Klik kanan = ketuk tombol bidik.
            sink(0, ID_SCOPE, px(scope), py(scope))
            handler.postDelayed({ sink(1, ID_SCOPE, px(scope), py(scope)) }, 45)
        }
        secondaryDown = secondary
    }

    /** Lepas semua sentuhan yang sedang tertahan (jeda atau akhir sesi). */
    fun releaseAll() {
        handler.removeCallbacks(camIdle)
        liftCamera()
        held.clear()
        updateJoystick()
        if (fireDown) {
            keymap.point(Keymap.FIRE)?.let { sink(1, ID_FIRE, px(it), py(it)) }
            fireDown = false
        }
        secondaryDown = false
        activeKeys.toList().forEach { id ->
            val p = keyPoints[id - ID_KEY_BASE]
            sink(1, id, px(p), py(p))
        }
        activeKeys.clear()
    }
}
