package com.ingresos.burbuja

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.view.ContextThemeWrapper
import android.graphics.*
import android.os.IBinder
import android.text.InputType
import android.text.SpannableString
import android.text.style.RelativeSizeSpan
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import java.util.Locale
import kotlin.math.abs
import kotlin.math.min

class OverlayService : Service() {

    private lateinit var wm: WindowManager
    private var bubble: BubbleView? = null
    private lateinit var bubbleParams: WindowManager.LayoutParams
    private var panel: LinearLayout? = null
    private var tvTotal: TextView? = null
    private var tvFalta: TextView? = null
    private var tvUltimo: TextView? = null
    private var barra: BarView? = null

    private fun dp(v: Int) = Ui.dp(this, v)
    private fun fmt(v: Double) = String.format(Locale.US, "%.2f", v)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(NotificationChannel("burbuja", "Burbuja", NotificationManager.IMPORTANCE_MIN))
        val n = Notification.Builder(this, "burbuja")
            .setContentTitle("Burbuja de ingresos activa")
            .setSmallIcon(R.mipmap.ic_launcher)
            .build()
        startForeground(1, n)
        crearBurbuja()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int) = START_STICKY

    private fun crearBurbuja() {
        val b = BubbleView(this)
        val size = dp(72)
        bubbleParams = WindowManager.LayoutParams(
            size, size,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.START; x = 0; y = dp(200) }

        var sx = 0; var sy = 0; var tx = 0f; var ty = 0f; var moved = false
        b.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> {
                    sx = bubbleParams.x; sy = bubbleParams.y
                    tx = e.rawX; ty = e.rawY; moved = false
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = e.rawX - tx; val dy = e.rawY - ty
                    if (abs(dx) > dp(8) || abs(dy) > dp(8)) moved = true
                    if (moved) {
                        bubbleParams.x = sx + dx.toInt()
                        bubbleParams.y = sy + dy.toInt()
                        wm.updateViewLayout(b, bubbleParams)
                    }
                }
                MotionEvent.ACTION_UP -> if (!moved) togglePanel()
            }
            true
        }
        bubble = b
        wm.addView(b, bubbleParams)
    }

    private fun togglePanel() {
        if (panel != null) cerrarPanel() else abrirPanel()
    }

    private fun cerrarPanel() {
        panel?.let { try { wm.removeView(it) } catch (_: Exception) {} }
        panel = null
    }

    private fun abrirPanel() {
        val c = ContextThemeWrapper(this, android.R.style.Theme_DeviceDefault)

        val p = LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL
            background = Ui.borderedCard(c, dp(28).toFloat())
            setPadding(dp(22), dp(18), dp(22), dp(20))
        }

        // Encabezado: logo + "Hoy" + cerrar
        val head = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        head.addView(ImageView(c).apply { setImageResource(R.drawable.logo) }, LinearLayout.LayoutParams(dp(30), dp(30)))
        head.addView(TextView(c).apply {
            text = "Hoy"; setTextColor(Ui.WHITE); textSize = 17f; typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(10), 0, 0, 0)
        }, LinearLayout.LayoutParams(0, -2, 1f))
        head.addView(TextView(c).apply {
            text = "✕"; setTextColor(Ui.MUTED); textSize = 16f; gravity = Gravity.CENTER
            background = Ui.rounded(Ui.FIELD, dp(16).toFloat())
            setOnClickListener { cerrarPanel() }
        }, LinearLayout.LayoutParams(dp(32), dp(32)))
        p.addView(head)

        // Total
        tvTotal = TextView(c).apply { textSize = 48f; typeface = Typeface.DEFAULT_BOLD }
        p.addView(tvTotal, LinearLayout.LayoutParams(-2, -2).apply { topMargin = dp(8) })
        tvFalta = TextView(c).apply { setTextColor(Ui.MUTED); textSize = 14f }
        p.addView(tvFalta)

        // Barra + marcas
        barra = BarView(c)
        p.addView(barra, LinearLayout.LayoutParams(-1, dp(14)).apply { topMargin = dp(14) })
        val marcas = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL }
        fun marca(t: String, w: Float) = marcas.addView(TextView(c).apply {
            text = t; setTextColor(Ui.MUTED); textSize = 11f
        }, LinearLayout.LayoutParams(0, -2, w))
        marca("0", 40f); marca("40", 40f); marca("80  ·  100", 20f)
        p.addView(marcas, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4) })

        // Campo de monto + botón agregar
        val input = EditText(c).apply {
            hint = "0.00"
            setHintTextColor(0xFF666666.toInt()); setTextColor(Ui.WHITE)
            textSize = 22f; typeface = Typeface.DEFAULT_BOLD
            background = null
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            setSingleLine()
            setPadding(dp(8), dp(12), dp(8), dp(12))
        }
        val field = LinearLayout(c).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = Ui.rounded(Ui.FIELD, dp(18).toFloat())
            setPadding(dp(16), 0, dp(8), 0)
        }
        field.addView(TextView(c).apply { text = "S/"; setTextColor(Ui.MUTED); textSize = 18f })
        field.addView(input, LinearLayout.LayoutParams(0, -2, 1f))

        val agregar = Ui.pill(c, "Agregar", Ui.gradient(dp(18).toFloat())) {
            val v = input.text.toString().replace(',', '.').toDoubleOrNull()
            if (v != null && v > 0) {
                Store.add(this, v)
                input.setText("")
                refrescar()
            }
        }
        val row = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        row.addView(field, LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(agregar, LinearLayout.LayoutParams(-2, -2).apply { leftMargin = dp(10) })
        p.addView(row, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(18) })

        // Atajos rápidos
        val chips = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL }
        listOf(5, 10, 20, 50).forEachIndexed { i, m ->
            chips.addView(
                Ui.pill(c, "+$m", Ui.rounded(Ui.FIELD, dp(14).toFloat()), Ui.WHITE, 15f) {
                    Store.add(this, m.toDouble()); refrescar()
                },
                LinearLayout.LayoutParams(0, -2, 1f).apply { if (i > 0) leftMargin = dp(8) }
            )
        }
        p.addView(chips, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })

        // Pie: último + deshacer
        val pie = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        tvUltimo = TextView(c).apply { setTextColor(Ui.MUTED); textSize = 13f }
        pie.addView(tvUltimo, LinearLayout.LayoutParams(0, -2, 1f))
        pie.addView(TextView(c).apply {
            text = "Deshacer"; setTextColor(Ui.PINK); textSize = 14f; typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(8), dp(8), 0, dp(8))
            setOnClickListener { Store.undo(this@OverlayService); refrescar() }
        })
        p.addView(pie, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })

        val w = min(resources.displayMetrics.widthPixels - dp(32), dp(360))
        val lp = WindowManager.LayoutParams(
            w, WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = dp(80)
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_PAN
        }
        panel = p
        wm.addView(p, lp)
        refrescar()
    }

    private fun refrescar() {
        val t = Store.total(this)
        val s = SpannableString("S/ " + fmt(t))
        s.setSpan(RelativeSizeSpan(0.5f), 0, 3, 0)
        tvTotal?.text = s
        tvTotal?.setTextColor(Store.color(t))
        tvFalta?.text = if (t >= Store.META) "¡Meta cumplida! 🎉" else "Faltan S/ " + fmt(Store.META - t) + " para tu meta de S/ 100"
        val u = Store.ultimo(this)
        tvUltimo?.text = if (u != null) "Último: S/ " + fmt(u) else "Aún no hay ingresos hoy"
        barra?.invalidate()
        bubble?.invalidate()
    }

    override fun onDestroy() {
        cerrarPanel()
        bubble?.let { try { wm.removeView(it) } catch (_: Exception) {} }
        bubble = null
        super.onDestroy()
    }

    // Burbuja con el logo y un anillo de progreso de color
    inner class BubbleView(ctx: Context) : View(ctx) {
        private val logo = BitmapFactory.decodeResource(resources, R.drawable.logo)
        private val track = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; color = 0x55FFFFFF; strokeWidth = dp(5).toFloat()
        }
        private val arc = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = dp(5).toFloat(); strokeCap = Paint.Cap.ROUND
        }
        private val bmp = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        override fun onDraw(canvas: Canvas) {
            val s = width.toFloat()
            val half = dp(5) / 2f
            val oval = RectF(half, half, s - half, s - half)
            canvas.drawArc(oval, 0f, 360f, false, track)
            val t = Store.total(context)
            val frac = (t / Store.META).coerceIn(0.0, 1.0).toFloat()
            arc.color = Store.color(t)
            if (frac > 0f) canvas.drawArc(oval, -90f, 360f * frac, false, arc)
            val m = dp(8).toFloat()
            canvas.drawBitmap(logo, null, RectF(m, m, s - m, s - m), bmp)
        }
    }
}
