package app.zyne.mouse.input

import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import org.lsposed.hiddenapibypass.HiddenApiBypass
import rikka.shizuku.ShizukuBinderWrapper
import rikka.shizuku.SystemServiceHelper
import java.lang.reflect.Method

/**
 * Menyuntik sentuhan langsung dari proses app: binder layanan "input" dibungkus ShizukuBinderWrapper,
 * jadi panggilan injectInputEvent dijalankan dengan hak shell. Tanpa proses helper terpisah.
 */
class DirectInjector : IInputService.Stub() {
    private var manager: Any? = null
    private var injectMethod: Method? = null
    private var error: String = ""

    private val ids = ArrayList<Int>()
    private val xs = HashMap<Int, Float>()
    private val ys = HashMap<Int, Float>()
    private var downTime = 0L

    private val thread = HandlerThread("zyne-inject").also { it.start() }
    private val handler = Handler(thread.looper)

    init {
        try {
            try { HiddenApiBypass.addHiddenApiExemptions("L") } catch (_: Throwable) {}
            val binder: IBinder = SystemServiceHelper.getSystemService("input")
                ?: throw IllegalStateException("layanan input tidak ditemukan")
            val wrapped = ShizukuBinderWrapper(binder)
            val stub = Class.forName("android.hardware.input.IInputManager\$Stub")
            val inst = stub.getMethod("asInterface", IBinder::class.java).invoke(null, wrapped)
                ?: throw IllegalStateException("asInterface null")
            val iface = Class.forName("android.hardware.input.IInputManager")
            val m = iface.methods.firstOrNull { it.name == "injectInputEvent" && it.parameterTypes.size == 2 }
                ?: throw NoSuchMethodException("injectInputEvent(2) tidak ada; ada: " +
                    iface.methods.filter { it.name.startsWith("inject") }.joinToString { it.name + it.parameterTypes.size })
            manager = inst
            injectMethod = m
        } catch (t: Throwable) {
            error = t.javaClass.simpleName + ": " + ((t.cause ?: t).message ?: "")
        }
    }

    override fun diag(): String = error

    override fun destroy() {
        thread.quitSafely()
    }

    override fun touch(action: Int, pointerId: Int, x: Float, y: Float) {
        handler.post { doTouch(action, pointerId, x, y) }
    }

    private fun doTouch(action: Int, pointerId: Int, x: Float, y: Float) {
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
            val m = injectMethod ?: return
            m.invoke(manager, event, 0) // 0 = INJECT_INPUT_EVENT_MODE_ASYNC
        } catch (_: Throwable) {
        } finally {
            event.recycle()
        }
    }
}
