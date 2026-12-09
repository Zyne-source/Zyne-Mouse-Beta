package com.zyne.mouse

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Color
import android.view.InputDevice
import android.view.MotionEvent
import android.view.View
import kotlin.math.abs

class MouseTestView(context: Context) : View(context) {
    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(48, 66, 78); strokeWidth = 1.5f }
    private val cursorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(66, 214, 197); strokeWidth = 4f; style = Paint.Style.STROKE }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 30f }
    private var px = 0f
    private var py = 0f
    private var initialized = false
    var speed = 1f
    var acceleration = 0f
    var cursorRadius = 18f
    var onStats: ((String) -> Unit)? = null
    private var lastEventTime = 0L
    private var averageInterval = 0.0
    private var samples = 0
    private var wheelText = "Roda: 0"
    private var buttonText = "Tombol: -"

    init {
        setBackgroundColor(Color.rgb(22, 34, 44))
        isFocusable = true
        isFocusableInTouchMode = true
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val step = 48f * resources.displayMetrics.density
        var x = 0f
        while (x < width) { canvas.drawLine(x, 0f, x, height.toFloat(), gridPaint); x += step }
        var y = 0f
        while (y < height) { canvas.drawLine(0f, y, width.toFloat(), y, gridPaint); y += step }
        if (!initialized) { px = width / 2f; py = height / 2f; initialized = true }
        canvas.drawCircle(px, py, cursorRadius, cursorPaint)
        canvas.drawLine(px - cursorRadius - 8, py, px + cursorRadius + 8, py, cursorPaint)
        canvas.drawLine(px, py - cursorRadius - 8, px, py + cursorRadius + 8, cursorPaint)
        textPaint.textSize = 12f * resources.displayMetrics.density
        canvas.drawText("AREA UJI MOUSE", 12f, 22f * resources.displayMetrics.density, textPaint)
    }

    override fun onGenericMotionEvent(event: MotionEvent): Boolean {
        if (event.source and InputDevice.SOURCE_MOUSE == InputDevice.SOURCE_MOUSE) {
            handleMouse(event, false)
            return true
        }
        return super.onGenericMotionEvent(event)
    }

    override fun onCapturedPointerEvent(event: MotionEvent): Boolean {
        handleMouse(event, true)
        return true
    }

    private fun handleMouse(event: MotionEvent, relative: Boolean) {
        if (!initialized && width > 0 && height > 0) {
            px = width / 2f; py = height / 2f; initialized = true
        }
        when (event.actionMasked) {
            MotionEvent.ACTION_HOVER_MOVE, MotionEvent.ACTION_MOVE -> {
                if (relative) {
                    val dx = event.getAxisValue(MotionEvent.AXIS_RELATIVE_X)
                    val dy = event.getAxisValue(MotionEvent.AXIS_RELATIVE_Y)
                    val boost = 1f + acceleration * (minOf(1f, (abs(dx) + abs(dy)) / 40f))
                    px = (px + dx * speed * boost).coerceIn(0f, width.toFloat())
                    py = (py + dy * speed * boost).coerceIn(0f, height.toFloat())
                } else {
                    px = event.x.coerceIn(0f, width.toFloat())
                    py = event.y.coerceIn(0f, height.toFloat())
                }
                val t = event.eventTime
                if (lastEventTime > 0L && t > lastEventTime) {
                    val interval = (t - lastEventTime).toDouble()
                    averageInterval = if (samples == 0) interval else (averageInterval * 0.85) + (interval * 0.15)
                    samples++
                }
                lastEventTime = t
            }
            MotionEvent.ACTION_SCROLL -> {
                val v = event.getAxisValue(MotionEvent.AXIS_VSCROLL)
                val h = event.getAxisValue(MotionEvent.AXIS_HSCROLL)
                wheelText = "Roda: vertikal ${"%.1f".format(v)} • horizontal ${"%.1f".format(h)}"
            }
            MotionEvent.ACTION_BUTTON_PRESS, MotionEvent.ACTION_BUTTON_RELEASE -> {
                val state = event.buttonState
                buttonText = "Tombol: " + when {
                    state and MotionEvent.BUTTON_PRIMARY != 0 -> "kiri"
                    state and MotionEvent.BUTTON_SECONDARY != 0 -> "kanan"
                    state and MotionEvent.BUTTON_TERTIARY != 0 -> "tengah"
                    else -> "dilepas"
                }
            }
        }
        invalidate()
        val hz = if (averageInterval > 0.0) 1000.0 / averageInterval else 0.0
        onStats?.invoke("$buttonText\n$wheelText\nPolling terukur: ${if (hz > 0) "%.0f Hz".format(hz) else "menunggu gerakan"} (estimasi saat area uji aktif)")
    }
}
