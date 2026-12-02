package com.ingresos.burbuja

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.view.Gravity
import android.widget.TextView

object Ui {
    const val PINK = 0xFFEC4899.toInt()
    const val BLUE = 0xFF4F95F0.toInt()
    const val BG = 0xFF121212.toInt()
    const val CARD = 0xFF1C1C1C.toInt()
    const val FIELD = 0xFF2A2A2A.toInt()
    const val WHITE = 0xFFFFFFFF.toInt()
    const val MUTED = 0xFF9A9A9A.toInt()

    fun dp(c: Context, v: Int) = (v * c.resources.displayMetrics.density).toInt()

    fun rounded(color: Int, radius: Float) = GradientDrawable().apply {
        setColor(color); cornerRadius = radius
    }

    fun gradient(radius: Float) = GradientDrawable(
        GradientDrawable.Orientation.TL_BR, intArrayOf(PINK, BLUE)
    ).apply { cornerRadius = radius }

    fun outline(c: Context, radius: Float) = GradientDrawable().apply {
        setColor(0x00000000); cornerRadius = radius; setStroke(dp(c, 1), 0xFF444444.toInt())
    }

    /** Tarjeta con borde degradado rosa -> azul (como el logo) */
    fun borderedCard(c: Context, radius: Float): Drawable {
        val l = LayerDrawable(arrayOf(gradient(radius), rounded(CARD, radius - dp(c, 2))))
        l.setLayerInset(1, dp(c, 2), dp(c, 2), dp(c, 2), dp(c, 2))
        return l
    }

    fun pill(c: Context, text: String, bg: Drawable, color: Int = WHITE, size: Float = 15f, onClick: () -> Unit) =
        TextView(c).apply {
            this.text = text
            setTextColor(color)
            textSize = size
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            background = bg
            setPadding(dp(c, 18), dp(c, 12), dp(c, 18), dp(c, 12))
            setOnClickListener { onClick() }
        }
}
