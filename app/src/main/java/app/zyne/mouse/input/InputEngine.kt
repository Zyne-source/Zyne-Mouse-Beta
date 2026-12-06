package app.zyne.mouse.input

import android.os.Handler
import android.view.KeyEvent
import android.view.MotionEvent
import kotlin.math.abs
import kotlin.math.min

/**
 * Dua mode, mengikuti cara kerja app sejenis:
 *  - Mode kursor: mouse menggerakkan kursor gambar, klik kiri = ketuk di posisi kursor.
 *  - Mode kamera (FPS Look): mouse menggeser kamera, klik kiri = tembak, klik kanan = bidik.
 * Tombol kontrol "look" berpindah antar mode. Tanpa kontrol itu, atau jika tombolnya kosong, mode kamera selalu aktif.
 * sink(action, pointerId, x, y): 0 turun, 1 angkat, 2 geser.
 */
class InputEngine(
    var keymap: Keymap,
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
        const val ID_CURSOR = 4
        const val ID_KEY_BASE = 10
        const val CAM_IDLE_MS = 140L
    }

    var onChange: (() -> Unit)? = null
    var cameraMode = false
        private set
    var cursorX = width / 2f
        private set
    var cursorY = height / 2f
        private set

    private fun lookPoint() = keymap.points.firstOrNull { it.type == "look" }
    private fun pt(type: String) = keymap.points.firstOrNull { it.type == type }
    private fun px(p: ControlPoint) = p.xPct / 100f * width
    private fun py(p: ControlPoint) = p.yPct / 100f * height

    private val held = HashSet<Int>()
    private var joyDown = false
    private var camDown = false
    private var camX = 0f
    private var camY = 0f
    private val camIdle = Runnable { liftCamera() }
    private var fireDown = false
    private var secondaryDown = false
    private var cursorDown = false
    private val activeKeys = HashSet<Int>()

    init { resetMode() }

    fun resetMode() {
        releaseAll()
        val l = lookPoint()
        cameraMode = l != null && l.keyCode == null
        onChange?.invoke()
    }

    private fun keyPoints() = keymap.points.filter { it.type == "key" && it.keyCode != null }

    fun onKey(event: KeyEvent): Boolean {
        val code = event.keyCode
        val down = event.action == KeyEvent.ACTION_DOWN
        val l = lookPoint()
        if (l != null && l.keyCode == code) {
            if (down && event.repeatCount == 0) toggleMode()
            return true
        }
        when (code) {
            KeyEvent.KEYCODE_W, KeyEvent.KEYCODE_A, KeyEvent.KEYCODE_S, KeyEvent.KEYCODE_D -> {
                if (pt("joystick") == null) return false
                if (down) held.add(code) else held.remove(code)
                updateJoystick()
                return true
            }
        }
        val kp = keyPoints()
        val index = kp.indexOfFirst { it.keyCode == code }
        if (index < 0) return false
        val p = kp[index]
        val id = ID_KEY_BASE + index
        if (down) {
            if (event.repeatCount == 0 && activeKeys.add(id)) sink(0, id, px(p), py(p))
        } else if (activeKeys.remove(id)) {
            sink(1, id, px(p), py(p))
        }
        return true
    }

    private fun toggleMode() {
        liftCamera(); releaseFire(); releaseCursor()
        cameraMode = !cameraMode
        onChange?.invoke()
    }

    private fun updateJoystick() {
        val p = pt("joystick") ?: return
        var dx = (if (KeyEvent.KEYCODE_D in held) 1f else 0f) - (if (KeyEvent.KEYCODE_A in held) 1f else 0f)
        var dy = (if (KeyEvent.KEYCODE_S in held) 1f else 0f) - (if (KeyEvent.KEYCODE_W in held) 1f else 0f)
        if (dx == 0f && dy == 0f) {
            if (joyDown) { sink(1, ID_JOY, px(p), py(p)); joyDown = false }
            return
        }
        if (dx != 0f && dy != 0f) { dx *= 0.7071f; dy *= 0.7071f }
        val r = keymap.joystickRadiusPct / 100f * height
        sink(if (joyDown) 2 else 0, ID_JOY, px(p) + dx * r, py(p) + dy * r)
        joyDown = true
    }

    fun onMouseMove(dx: Float, dy: Float) {
        if (dx == 0f && dy == 0f) return
        if (cameraMode) cameraMove(dx, dy) else cursorMove(dx, dy)
    }

    private fun cursorMove(dx: Float, dy: Float) {
        cursorX = (cursorX + dx * keymap.cursorSpeed).coerceIn(0f, width - 1f)
        cursorY = (cursorY + dy * keymap.cursorSpeed).coerceIn(0f, height - 1f)
        if (cursorDown) sink(2, ID_CURSOR, cursorX, cursorY)
        onChange?.invoke()
    }

    private fun cameraMove(dx: Float, dy: Float) {
        val c = pt("look") ?: return
        val box = min(width, height) * 0.28f
        if (!camDown) {
            camX = px(c); camY = py(c)
            sink(0, ID_CAM, camX, camY)
            camDown = true
        }
        camX += dx * keymap.sensitivity
        camY += dy * keymap.sensitivity
        if (abs(camX - px(c)) > box || abs(camY - py(c)) > box) {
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
        handler.removeCallbacks(camIdle)
        if (camDown) { sink(1, ID_CAM, camX, camY); camDown = false }
    }

    private fun releaseFire() {
        if (fireDown) {
            val f = pt("fire") ?: pt("look")
            if (f != null) sink(1, ID_FIRE, px(f), py(f))
            fireDown = false
        }
    }

    private fun releaseCursor() {
        if (cursorDown) { sink(1, ID_CURSOR, cursorX, cursorY); cursorDown = false }
    }

    fun onButtons(buttonState: Int) {
        val primary = buttonState and MotionEvent.BUTTON_PRIMARY != 0
        val secondary = buttonState and MotionEvent.BUTTON_SECONDARY != 0
        if (cameraMode) {
            val fire = pt("fire") ?: pt("look")
            if (fire != null && primary != fireDown) {
                fireDown = primary
                sink(if (primary) 0 else 1, ID_FIRE, px(fire), py(fire))
            }
            val scope = pt("scope")
            if (scope != null && secondary && !secondaryDown) {
                sink(0, ID_SCOPE, px(scope), py(scope))
                handler.postDelayed({ sink(1, ID_SCOPE, px(scope), py(scope)) }, 45)
            }
        } else if (primary != cursorDown) {
            cursorDown = primary
            sink(if (primary) 0 else 1, ID_CURSOR, cursorX, cursorY)
        }
        secondaryDown = secondary
    }

    fun releaseAll() {
        liftCamera()
        held.clear()
        updateJoystick()
        releaseFire()
        releaseCursor()
        secondaryDown = false
        val kp = keyPoints()
        activeKeys.toList().forEach { id ->
            val p = kp.getOrNull(id - ID_KEY_BASE)
            if (p != null) sink(1, id, px(p), py(p))
        }
        activeKeys.clear()
    }
}
