package app.zyne.mouse.input

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.os.Handler
import android.os.Looper
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import kotlin.math.hypot

/**
 * Lapisan di atas game. Tiga keadaan:
 *  PLAY: mouse tertangkap, kursor gambar atau kamera, penanda tampil.
 *  MENU: dibuka dengan Esc. Overlay bisa disentuh, kursor sistem tampil.
 *  EDIT: atur tombol langsung di atas game.
 */
class OverlayView(
    context: Context,
    private val session: InputSession.Pending,
    private val w: Int,
    private val h: Int,
    sink: (Int, Int, Float, Float) -> Unit,
    private val onEnd: () -> Unit,
    private val setTouchable: (Boolean) -> Unit,
) : View(context) {

    private enum class Ui { PLAY, MENU, EDIT }

    private var ui = Ui.PLAY
    private val d = resources.displayMetrics.density
    private var keymap = session.keymap
    private val engine = InputEngine(keymap, w, h, Handler(Looper.getMainLooper()), sink)

    // Editor
    private var edit = mutableListOf<ControlPoint>()
    private var placing = "key"
    private var selected: String? = null
    private var awaiting: String? = null
    private var dragging: String? = null
    private var moved = false
    private var hint = ""

    private class Btn(val rect: RectF, val label: String, val action: () -> Unit, val primary: Boolean = false)
    private val buttons = ArrayList<Btn>()

    private fun p(a: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = a }
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2.5f * d; color = Color.rgb(139, 124, 255) }
    private val selPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 3f * d; color = Color.rgb(255, 179, 71) }
    private val fill = p(Color.argb(150, 20, 18, 50))
    private val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 11f * d; textAlign = Paint.Align.CENTER }
    private val txtL = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 13f * d }
    private val panel = p(Color.argb(235, 12, 14, 24))
    private val accent = p(Color.rgb(139, 124, 255))
    private val amber = p(Color.rgb(255, 179, 71))
    private val dark = p(Color.rgb(10, 12, 20))
    private val cursorPaint = p(Color.WHITE)
    private val cursorEdge = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 1.5f * d; color = Color.rgb(10, 12, 20) }

    init {
        isFocusable = true
        isFocusableInTouchMode = true
        engine.onChange = { invalidate() }
        setOnCapturedPointerListener { _, ev ->
            if (ui == Ui.PLAY && (ev.source and InputDevice.SOURCE_MOUSE_RELATIVE != 0 || ev.source and InputDevice.SOURCE_MOUSE != 0)) {
                if (ev.actionMasked == MotionEvent.ACTION_MOVE || ev.actionMasked == MotionEvent.ACTION_HOVER_MOVE) engine.onMouseMove(ev.x, ev.y)
                engine.onButtons(ev.buttonState)
            }
            true
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        requestFocus()
        if (keymap.points.isEmpty()) startEdit()
    }

    override fun onWindowFocusChanged(hasWindowFocus: Boolean) {
        super.onWindowFocusChanged(hasWindowFocus)
        if (hasWindowFocus && ui == Ui.PLAY && session.input.overlayMode == 2) requestPointerCapture()
    }

    override fun onPointerCaptureChange(hasCapture: Boolean) {
        super.onPointerCaptureChange(hasCapture)
        if (!hasCapture) engine.releaseAll()
        invalidate()
    }

    fun shutdown() {
        engine.releaseAll()
        releasePointerCapture()
    }

    private fun goPlay() {
        ui = Ui.PLAY
        setTouchable(false)
        engine.keymap = keymap
        engine.resetMode()
        if (session.input.overlayMode == 2) requestPointerCapture()
        invalidate()
    }

    private fun goMenu() {
        engine.releaseAll()
        releasePointerCapture()
        ui = Ui.MENU
        setTouchable(true)
        invalidate()
    }

    private fun startEdit() {
        engine.releaseAll()
        releasePointerCapture()
        ui = Ui.EDIT
        edit = keymap.points.toMutableList()
        placing = "key"; selected = null; awaiting = null
        hint = if (edit.isEmpty()) "Ketuk layar untuk menaruh tombol, lalu tekan tombol keyboard yang kamu mau." else ""
        setTouchable(true)
        invalidate()
    }

    private fun saveEdit() {
        keymap = keymap.copy(points = edit.toList())
        session.onSave(keymap)
        goPlay()
    }

    // ---- Keyboard
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val down = event.action == KeyEvent.ACTION_DOWN
        if (event.keyCode == KeyEvent.KEYCODE_F10) { if (down) onEnd(); return true }
        if (event.keyCode == KeyEvent.KEYCODE_ESCAPE) {
            if (down && event.repeatCount == 0) {
                when (ui) {
                    Ui.PLAY -> goMenu()
                    Ui.MENU -> goPlay()
                    Ui.EDIT -> if (awaiting != null) { edit.removeAll { it.id == awaiting }; awaiting = null; invalidate() }
                }
            }
            return true
        }
        return when (ui) {
            Ui.PLAY -> engine.onKey(event) || super.dispatchKeyEvent(event)
            Ui.EDIT -> { if (down && event.repeatCount == 0) editKey(event.keyCode); true }
            Ui.MENU -> true
        }
    }

    private fun editKey(code: Int) {
        if (code == KeyEvent.KEYCODE_DEL || code == KeyEvent.KEYCODE_FORWARD_DEL) {
            if (awaiting == null) selected?.let { id -> edit.removeAll { it.id == id }; selected = null }
            invalidate(); return
        }
        val target = awaiting ?: selected ?: return
        val i = edit.indexOfFirst { it.id == target }
        if (i < 0) return
        if (edit[i].type == "key" || edit[i].type == "look") {
            edit[i] = edit[i].copy(keyCode = code, label = labelFor(edit[i].type, code))
            awaiting = null
            hint = ""
        }
        invalidate()
    }

    private fun keyName(code: Int) = KeyEvent.keyCodeToString(code).removePrefix("KEYCODE_")
    private fun labelFor(type: String, code: Int?) = when (type) {
        "look" -> "Kamera / FPS Look" + (code?.let { " (${keyName(it)})" } ?: "")
        "key" -> "Tombol" + (code?.let { " ${keyName(it)}" } ?: "")
        "joystick" -> "Joystick (W A S D)"
        "fire" -> "Tembak (klik kiri)"
        else -> "Bidik (klik kanan)"
    }

    // ---- Sentuhan dan mouse saat MENU atau EDIT
    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (ui == Ui.PLAY) return false
        val x = e.x; val y = e.y
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                moved = false
                val b = buttons.firstOrNull { it.rect.contains(x, y) }
                if (b != null) { b.action(); return true }
                if (ui == Ui.EDIT) {
                    val hit = edit.firstOrNull { hypot(x - it.xPct / 100f * w, y - it.yPct / 100f * h) < 26f * d }
                    if (hit != null) { selected = hit.id; dragging = hit.id; invalidate(); return true }
                    addPoint(x, y)
                }
            }
            MotionEvent.ACTION_MOVE -> dragging?.let { id ->
                val i = edit.indexOfFirst { it.id == id }
                if (i >= 0) {
                    moved = true
                    edit[i] = edit[i].copy(xPct = (x / w * 100f).coerceIn(0f, 100f), yPct = (y / h * 100f).coerceIn(0f, 100f))
                    invalidate()
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> dragging = null
        }
        return true
    }

    private fun addPoint(x: Float, y: Float) {
        val xp = x / w * 100f; val yp = y / h * 100f
        val unique = placing != "key"
        val id = if (unique) placing else "k" + System.nanoTime()
        val keyCode: Int? = null
        edit.removeAll { it.id == id && unique }
        edit.add(ControlPoint(id, labelFor(placing, keyCode), keyCode, xp, yp, placing))
        selected = id
        awaiting = if (placing == "key" || placing == "look") id else null
        hint = if (awaiting != null) "Tekan tombol keyboard untuk titik ini." else ""
        invalidate()
    }

    // ---- Gambar
    override fun onDraw(c: Canvas) {
        buttons.clear()
        val pts = if (ui == Ui.EDIT) edit else keymap.points
        if (ui != Ui.PLAY || keymap.showMarkers) pts.forEach { drawPoint(c, it) }
        when (ui) {
            Ui.PLAY -> {
                if (!engine.cameraMode) drawCursor(c, engine.cursorX, engine.cursorY)
                drawBadge(c, if (engine.cameraMode) "Kamera" else "Kursor")
            }
            Ui.MENU -> drawMenu(c)
            Ui.EDIT -> drawEditor(c)
        }
    }

    private fun drawPoint(c: Canvas, pt: ControlPoint) {
        val x = pt.xPct / 100f * w; val y = pt.yPct / 100f * h
        val r = 22f * d
        val path = Path().apply { moveTo(x, y - r); lineTo(x + r, y); lineTo(x, y + r); lineTo(x - r, y); close() }
        c.drawPath(path, fill)
        c.drawPath(path, if (pt.id == selected && ui == Ui.EDIT) selPaint else ringPaint)
        val t = when (pt.type) {
            "joystick" -> "WASD"; "look" -> pt.keyCode?.let { keyName(it) } ?: "Kamera"
            "fire" -> "Klik"; "scope" -> "Klik2"
            else -> pt.keyCode?.let { keyName(it) } ?: "?"
        }
        c.drawText(t.take(6), x, y + 4f * d, txt)
    }

    private fun drawCursor(c: Canvas, x: Float, y: Float) {
        val s = 14f * d
        val path = Path().apply { moveTo(x, y); lineTo(x, y + s * 1.5f); lineTo(x + s * 0.42f, y + s * 1.12f); lineTo(x + s * 0.78f, y + s * 1.75f); lineTo(x + s * 1.02f, y + s * 1.6f); lineTo(x + s * 0.68f, y + s * 1.0f); lineTo(x + s * 1.1f, y + s * 1.0f); close() }
        c.drawPath(path, cursorPaint); c.drawPath(path, cursorEdge)
    }

    private fun drawBadge(c: Canvas, text: String) {
        val r = RectF(w - 96f * d, 10f * d, w - 10f * d, 32f * d)
        c.drawRect(r, panel)
        c.drawText(text, r.centerX(), r.centerY() + 4f * d, txt)
    }

    private fun button(c: Canvas, r: RectF, label: String, primary: Boolean, action: () -> Unit) {
        c.drawRect(r, if (primary) accent else p(Color.rgb(35, 40, 60)))
        val tp = Paint(txt).apply { color = if (primary) Color.rgb(10, 12, 20) else Color.WHITE; textSize = 12f * d }
        c.drawText(label, r.centerX(), r.centerY() + 4f * d, tp)
        buttons.add(Btn(r, label, action, primary))
    }

    private fun drawMenu(c: Canvas) {
        val pw = 260f * d; val ph = 190f * d
        val box = RectF((w - pw) / 2, (h - ph) / 2, (w + pw) / 2, (h + ph) / 2)
        c.drawRect(box, panel)
        c.drawRect(RectF(box.left, box.top, box.left + 4f * d, box.bottom), accent)
        c.drawText("Zyne  ·  Jeda", box.left + 18f * d, box.top + 28f * d, txtL)
        var y = box.top + 44f * d
        listOf(
            Triple("Lanjut main", true) { goPlay() },
            Triple("Atur tombol", false) { startEdit() },
            Triple("Selesai (F10)", false) { onEnd() },
        ).forEach { (l, pr, a) ->
            button(c, RectF(box.left + 18f * d, y, box.right - 18f * d, y + 36f * d), l, pr, a); y += 44f * d
        }
    }

    private fun drawEditor(c: Canvas) {
        c.drawText("Mode atur tombol", 16f * d, 26f * d, txtL)
        if (hint.isNotEmpty()) c.drawText(hint, 16f * d, 46f * d, Paint(txtL).apply { color = Color.rgb(255, 179, 71); textSize = 12f * d })
        val bh = 38f * d; val gap = 6f * d
        val items = listOf(
            Triple("Tombol", "key", false), Triple("Joystick", "joystick", false), Triple("Kamera", "look", false),
            Triple("Tembak", "fire", false), Triple("Bidik", "scope", false),
        )
        val total = items.size * 86f * d + 3 * 90f * d + (items.size + 2) * gap
        var x = (w - total) / 2; val y = h - bh - 12f * d
        c.drawRect(RectF(x - 8f * d, y - 8f * d, x + total + 8f * d, h - 4f * d), panel)
        button(c, RectF(x, y, x + 90f * d, y + bh), "Batal", false) { keymap = keymap; goPlay() }; x += 90f * d + gap
        items.forEach { (l, t, _) ->
            val sel = placing == t
            button(c, RectF(x, y, x + 86f * d, y + bh), (if (sel) "• " else "") + "+ $l", sel) { placing = t; invalidate() }; x += 86f * d + gap
        }
        button(c, RectF(x, y, x + 90f * d, y + bh), "Hapus", false) { selected?.let { id -> edit.removeAll { it.id == id }; selected = null }; invalidate() }; x += 90f * d + gap
        val sv = RectF(x, y, x + 90f * d, y + bh)
        c.drawRect(sv, amber)
        c.drawText("Simpan", sv.centerX(), sv.centerY() + 4f * d, Paint(txt).apply { color = Color.rgb(10, 12, 20); textSize = 12f * d })
        buttons.add(Btn(sv, "Simpan", { saveEdit() }, true))
    }
}
