package com.ingresos.burbuja

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.os.IBinder
import android.text.InputType
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.*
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
    private var barra: BarView? = null

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun money(v: Double) = "S/ " + String.format(Locale.US, "%.2f", v)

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
        val p = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(16))
            background = GradientDrawable().apply {
                setColor(0xFF1C1C1C.toInt()); cornerRadius = dp(20).toFloat()
            }
        }

        val head = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        head.addView(TextView(this).apply {
            text = "Meta diaria: S/ 100"; setTextColor(Color.WHITE); textSize = 15f
        }, LinearLayout.LayoutParams(0, WindowManager.LayoutParams.WRAP_CONTENT, 1f))
        head.addView(TextView(this).apply {
            text = "✕"; setTextColor(Color.WHITE); textSize = 20f; setPadding(dp(12), 0, 0, 0)
            setOnClickListener { cerrarPanel() }
        })
        p.addView(head)

        tvTotal = TextView(this).apply { textSize = 32f; setTypeface(typeface, Typeface.BOLD) }
        p.addView(tvTotal)
        tvFalta = TextView(this).apply { setTextColor(0xFFBBBBBB.toInt()); textSize = 14f }
        p.addView(tvFalta)

        barra = BarView(this)
        p.addView(barra, LinearLayout.LayoutParams(-1, dp(16)).apply { topMargin = dp(10); bottomMargin = dp(12) })

        val input = EditText(this).apply {
            hint = "Monto en soles"
            setHintTextColor(0xFF888888.toInt()); setTextColor(Color.WHITE)
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            setSingleLine()
        }
        val agregar = Button(this).apply {
            text = "Agregar"
            setOnClickListener {
                val v = input.text.toString().replace(',', '.').toDoubleOrNull()
                if (v != null && v > 0) {
                    Store.add(this@OverlayService, v)
                    input.setText("")
                    refrescar()
                }
            }
        }
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        row.addView(input, LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(agregar)
        p.addView(row)

        p.addView(Button(this).apply {
            text = "Deshacer último"
            setOnClickListener { Store.undo(this@OverlayService); refrescar() }
        })

        val w = min(resources.displayMetrics.widthPixels - dp(32), dp(340))
        val lp = WindowManager.LayoutParams(
            w, WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = dp(90)
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_PAN
        }
        panel = p
        wm.addView(p, lp)
        refrescar()
    }

    private fun refrescar() {
        val t = Store.total(this)
        val c = Store.color(t)
        tvTotal?.text = money(t)
        tvTotal?.setTextColor(c)
        tvFalta?.text = if (t >= Store.META) "¡Meta cumplida! 🎉" else "Faltan " + money(Store.META - t)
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

    // Barra con tramos rojo (0-40), amarillo (40-80) y verde (80-100)
    inner class BarView(ctx: Context) : View(ctx) {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        private val cols = intArrayOf(0xFFE53935.toInt(), 0xFFFDD835.toInt(), 0xFF43A047.toInt())
        private val lims = floatArrayOf(0f, 40f, 80f, 100f)

        override fun onDraw(canvas: Canvas) {
            val w = width.toFloat(); val h = height.toFloat()
            val t = Store.total(context).toFloat().coerceIn(0f, 100f)
            val clip = Path().apply { addRoundRect(RectF(0f, 0f, w, h), h / 2, h / 2, Path.Direction.CW) }
            canvas.save(); canvas.clipPath(clip)
            for (i in 0..2) {
                val l = lims[i] / 100f * w; val r = lims[i + 1] / 100f * w
                p.color = cols[i]; p.alpha = 70
                canvas.drawRect(l, 0f, r, h, p)
                if (t > lims[i]) {
                    p.alpha = 255
                    canvas.drawRect(l, 0f, min(r, t / 100f * w), h, p)
                }
            }
            canvas.restore()
        }
    }
}
