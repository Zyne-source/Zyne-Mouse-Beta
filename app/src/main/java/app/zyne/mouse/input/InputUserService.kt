package app.zyne.mouse.input

import android.os.SystemClock
import android.view.InputDevice
import android.view.InputEvent
import android.view.MotionEvent
import java.lang.reflect.Method
import kotlin.system.exitProcess

/**
 * Berjalan di proses terpisah dengan hak shell (UID 2000), dimulai oleh Shizuku.
 * Menyuntik MotionEvent layar sentuh multi-jari lewat InputManager (API tersembunyi, diakses dengan refleksi).
 */
class InputUserService : IInputService.Stub() {

    private val manager: Any
    private val injectMethod: Method

    private val ids = ArrayList<Int>()
    private val xs = HashMap<Int, Float>()
    private val ys = HashMap<Int, Float>()
    private var downTime = 0L

    init {
        val cls = try {
            Class.forName("android.hardware.input.InputManagerGlobal")
        } catch (e: ClassNotFoundException) {
            Class.forName("android.hardware.input.InputManager")
        }
        val getInstance = cls.getDeclaredMethod("getInstance")
        getInstance.isAccessible = true
        manager = getInstance.invoke(null)!!
        injectMethod = manager.javaClass.getMethod("injectInputEvent", InputEvent::class.java, Int::class.javaPrimitiveType)
    }

    override fun destroy() {
        exitProcess(0)
    }

    @Synchronized
    override fun touch(action: Int, pointerId: Int, x: Float, y: Float) {
        val now = SystemClock.uptimeMillis()
        when (action) {
            0 -> {
                if (pointerId in ids) {
                    xs[pointerId] = x; ys[pointerId] = y
                    send(MotionEvent.ACTION_MOVE, -1, now)
                    return
                }
                ids.add(pointerId); xs[pointerId] = x; ys[pointerId] = y
                if (ids.size == 1) {
                    downTime = now
                    send(MotionEvent.ACTION_DOWN, 0, now)
                } else {
                    send(MotionEvent.ACTION_POINTER_DOWN, ids.indexOf(pointerId), now)
                }
            }
            2 -> if (pointerId in ids) {
                xs[pointerId] = x; ys[pointerId] = y
                send(MotionEvent.ACTION_MOVE, -1, now)
            }
            1 -> if (pointerId in ids) {
                val index = ids.indexOf(pointerId)
                xs[pointerId] = x; ys[pointerId] = y
                if (ids.size == 1) send(MotionEvent.ACTION_UP, 0, now)
                else send(MotionEvent.ACTION_POINTER_UP, index, now)
                ids.removeAt(index)
                xs.remove(pointerId); ys.remove(pointerId)
            }
        }
    }

    private fun send(kind: Int, index: Int, time: Long) {
        val n = ids.size
        val props = Array(n) { i ->
            MotionEvent.PointerProperties().also {
                it.id = ids[i]
                it.toolType = MotionEvent.TOOL_TYPE_FINGER
            }
        }
        val coords = Array(n) { i ->
            MotionEvent.PointerCoords().also {
                it.x = xs[ids[i]] ?: 0f
                it.y = ys[ids[i]] ?: 0f
                it.pressure = 1f
                it.size = 1f
            }
        }
        val action = when (kind) {
            MotionEvent.ACTION_POINTER_DOWN -> MotionEvent.ACTION_POINTER_DOWN or (index shl MotionEvent.ACTION_POINTER_INDEX_SHIFT)
            MotionEvent.ACTION_POINTER_UP -> MotionEvent.ACTION_POINTER_UP or (index shl MotionEvent.ACTION_POINTER_INDEX_SHIFT)
            else -> kind
        }
        val event = MotionEvent.obtain(
            downTime, time, action, n, props, coords,
            0, 0, 1f, 1f, 0, 0, InputDevice.SOURCE_TOUCHSCREEN, 0,
        )
        try {
            injectMethod.invoke(manager, event, 0) // 0 = INJECT_INPUT_EVENT_MODE_ASYNC
        } catch (_: Throwable) {
        } finally {
            event.recycle()
        }
    }
}
