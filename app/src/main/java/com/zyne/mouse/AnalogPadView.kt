package com.zyne.mouse

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Color
import android.view.MotionEvent
import android.view.View
import kotlin.math.hypot

/** Local analog-vector tester. It intentionally does not inject controls into other apps. */
class AnalogPadView(context: Context) : View(context) {
    private val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(42, 62, 76); style = Paint.Style.FILL }
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(66, 214, 197); style = Paint.Style.STROKE; strokeWidth = 3f }
    private val knobPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(66, 214, 197); style = Paint.Style.FILL }
    private var cx = 0f
    private var cy = 0f
    private var knobX = 0f
    private var knobY = 0f
    private var radius = 0f
    var onVector: ((Float, Float, Float) -> Unit)? = null

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (width == 0 || height == 0) return
        cx = width / 2f; cy = height / 2f
        radius = (minOf(width, height) * 0.38f).coerceAtLeast(1f)
        if (knobX == 0f && knobY == 0f) { knobX = cx; knobY = cy }
        canvas.drawCircle(cx, cy, radius, basePaint)
        canvas.drawCircle(cx, cy, radius, ringPaint)
        canvas.drawLine(cx - radius, cy, cx + radius, cy, ringPaint)
        canvas.drawLine(cx, cy - radius, cx, cy + radius, ringPaint)
        canvas.drawCircle(knobX, knobY, radius * 0.27f, knobPaint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (width == 0 || height == 0) return false
        cx = width / 2f; cy = height / 2f
        radius = (minOf(width, height) * 0.38f).coerceAtLeast(1f)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                val dx = event.x - cx; val dy = event.y - cy
                val length = hypot(dx, dy).coerceAtLeast(0.001f)
                val scale = minOf(1f, radius / length)
                knobX = cx + dx * scale; knobY = cy + dy * scale
                val x = ((knobX - cx) / radius).coerceIn(-1f, 1f)
                val y = ((knobY - cy) / radius).coerceIn(-1f, 1f)
                onVector?.invoke(x, y, hypot(x, y).coerceIn(0f, 1f))
                invalidate(); return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                knobX = cx; knobY = cy; onVector?.invoke(0f, 0f, 0f); invalidate(); return true
            }
        }
        return true
    }
}
