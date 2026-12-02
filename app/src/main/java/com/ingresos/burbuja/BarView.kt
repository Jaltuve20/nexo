package com.ingresos.burbuja

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.View
import kotlin.math.min

/** Barra con tramos rojo (0-40), amarillo (40-80) y verde (80-100) */
class BarView(ctx: Context) : View(ctx) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val cols = intArrayOf(0xFFE53935.toInt(), 0xFFFDD835.toInt(), 0xFF43A047.toInt())
    private val lims = floatArrayOf(0f, 40f, 80f, 100f)
    private val gap = 3f * ctx.resources.displayMetrics.density

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        val t = Store.total(context).toFloat().coerceIn(0f, 100f)
        val clip = Path().apply { addRoundRect(RectF(0f, 0f, w, h), h / 2, h / 2, Path.Direction.CW) }
        canvas.save(); canvas.clipPath(clip)
        for (i in 0..2) {
            val l = lims[i] / 100f * w + if (i > 0) gap / 2 else 0f
            val r = lims[i + 1] / 100f * w - if (i < 2) gap / 2 else 0f
            p.color = cols[i]; p.alpha = 60
            canvas.drawRect(l, 0f, r, h, p)
            if (t > lims[i]) {
                p.alpha = 255
                canvas.drawRect(l, 0f, min(r, t / 100f * w), h, p)
            }
        }
        canvas.restore()
    }
}
