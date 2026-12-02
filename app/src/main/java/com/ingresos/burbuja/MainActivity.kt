package com.ingresos.burbuja

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.SpannableString
import android.text.style.RelativeSizeSpan
import android.view.Gravity
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.util.Locale

class MainActivity : Activity() {

    private lateinit var tvTotal: TextView
    private lateinit var tvEstado: TextView
    private lateinit var bar: BarView

    private fun dp(v: Int) = Ui.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Ui.BG
        window.navigationBarColor = Ui.BG

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(24), dp(48), dp(24), dp(32))
        }

        root.addView(ImageView(this).apply { setImageResource(R.drawable.logo) },
            LinearLayout.LayoutParams(dp(96), dp(96)))

        root.addView(TextView(this).apply {
            text = "Ingresos del día"
            setTextColor(Ui.WHITE); textSize = 26f; typeface = Typeface.DEFAULT_BOLD
        }, LinearLayout.LayoutParams(-2, -2).apply { topMargin = dp(16) })

        root.addView(TextView(this).apply {
            text = "Meta diaria: S/ 100"
            setTextColor(Ui.MUTED); textSize = 15f
        })

        // Tarjeta resumen
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = Ui.borderedCard(this@MainActivity, dp(24).toFloat())
            setPadding(dp(24), dp(20), dp(24), dp(22))
        }
        card.addView(TextView(this).apply {
            text = "HOY"; setTextColor(Ui.MUTED); textSize = 12f; letterSpacing = 0.15f
        })
        tvTotal = TextView(this).apply { textSize = 44f; typeface = Typeface.DEFAULT_BOLD }
        card.addView(tvTotal)
        bar = BarView(this)
        card.addView(bar, LinearLayout.LayoutParams(-1, dp(14)).apply { topMargin = dp(8) })
        root.addView(card, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(28) })

        tvEstado = TextView(this).apply { textSize = 14f; gravity = Gravity.CENTER }
        root.addView(tvEstado, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(20) })

        root.addView(
            Ui.pill(this, "Activar burbuja", Ui.gradient(dp(28).toFloat()), size = 16f) { iniciar() },
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(20) }
        )
        root.addView(
            Ui.pill(this, "Detener burbuja", Ui.outline(this, dp(28).toFloat()), Ui.MUTED, 15f) {
                stopService(Intent(this, OverlayService::class.java))
            },
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) }
        )

        setContentView(ScrollView(this).apply {
            setBackgroundColor(Ui.BG)
            isFillViewport = true
            addView(root)
        })
    }

    override fun onResume() {
        super.onResume()
        val t = Store.total(this)
        val s = SpannableString("S/ " + String.format(Locale.US, "%.2f", t))
        s.setSpan(RelativeSizeSpan(0.5f), 0, 3, 0)
        tvTotal.text = s
        tvTotal.setTextColor(Store.color(t))
        bar.invalidate()
        if (Settings.canDrawOverlays(this)) {
            tvEstado.text = "✓ Permiso concedido"
            tvEstado.setTextColor(0xFF43A047.toInt())
        } else {
            tvEstado.text = "Falta el permiso «Mostrar sobre otras apps»"
            tvEstado.setTextColor(0xFFFDD835.toInt())
        }
    }

    private fun iniciar() {
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Activa «Mostrar sobre otras apps» y vuelve a pulsar", Toast.LENGTH_LONG).show()
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            return
        }
        startForegroundService(Intent(this, OverlayService::class.java))
        moveTaskToBack(true)
    }
}
