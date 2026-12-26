package com.azure0fire.yeolil

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.view.View
import kotlin.math.max
import kotlin.math.sin

/** 숨 쉬듯 흔들리는 불꽃. level 0 은 불씨, 1 은 활활. flare() 로 확 타오른다. */
class FlameView(context: Context) : View(context) {
    var level = 0.5f
        set(v) { field = v.coerceIn(0f, 1f); invalidate() }

    private var flare = 0f
    private val start = System.nanoTime()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private val colors = intArrayOf(0xFFE8401C.toInt(), 0xFFFF7A1F.toInt(), 0xFFFFC23D.toInt())
    private val sizes = floatArrayOf(1f, 0.7f, 0.42f)

    fun flare() { flare = 1f; invalidate() }

    override fun onDraw(c: Canvas) {
        val t = (System.nanoTime() - start) / 1e9f
        val w = width.toFloat()
        val h = height.toFloat()
        flare = max(0f, flare - 0.025f)
        val ember = level <= 0f
        val s = (if (ember) 0.3f else 0.55f + 0.45f * level) * (1f + 0.3f * flare)

        if (ember) {
            paint.color = colors[0]
            paint.alpha = (150 + 80 * sin(t * 2.2f)).toInt().coerceIn(0, 255)
            c.drawOval(w * 0.3f, h * 0.86f, w * 0.7f, h * 0.98f, paint)
            paint.alpha = 255
        }
        for (layer in 0..2) {
            if (ember && layer == 0) continue
            val k = s * sizes[layer]
            val sway = sin(t * 2.7f + layer * 1.3f) * 0.07f + sin(t * 5.1f + layer) * 0.03f
            val jitter = 1f + sin(t * 7.3f + layer * 2f) * 0.05f
            flame(w / 2f, h * 0.97f, w * 0.92f * k, h * 0.94f * k * jitter, sway)
            paint.color = colors[layer]
            c.drawPath(path, paint)
        }
        postInvalidateOnAnimation()
    }

    private fun flame(cx: Float, b: Float, fw: Float, fh: Float, sway: Float) {
        val top = b - fh
        val half = fw / 2f
        val tip = cx + sway * fw
        path.reset()
        path.moveTo(tip, top)
        path.cubicTo(tip + half * 0.15f, top + fh * 0.3f, cx + half, b - fh * 0.5f, cx + half, b - fh * 0.28f)
        path.cubicTo(cx + half, b - fh * 0.05f, cx + half * 0.55f, b, cx, b)
        path.cubicTo(cx - half * 0.55f, b, cx - half, b - fh * 0.05f, cx - half, b - fh * 0.28f)
        path.cubicTo(cx - half, b - fh * 0.5f, tip - half * 0.15f, top + fh * 0.3f, tip, top)
        path.close()
    }
}
