package com.ingresos.burbuja

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Store {
    const val META = 100.0

    private fun prefs(c: Context) = c.getSharedPreferences("ingresos", Context.MODE_PRIVATE)
    private fun hoy() = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun entries(c: Context): MutableList<Double> {
        val p = prefs(c)
        if (p.getString("dia", "") != hoy()) {
            p.edit().putString("dia", hoy()).putString("datos", "").apply()
            return mutableListOf()
        }
        return (p.getString("datos", "") ?: "")
            .split(";").filter { it.isNotBlank() }.mapNotNull { it.toDoubleOrNull() }.toMutableList()
    }

    private fun save(c: Context, l: List<Double>) {
        prefs(c).edit().putString("dia", hoy()).putString("datos", l.joinToString(";")).apply()
    }

    fun total(c: Context): Double = entries(c).sum()

    fun ultimo(c: Context): Double? = entries(c).lastOrNull()

    fun add(c: Context, v: Double) {
        val l = entries(c); l.add(v); save(c, l)
    }

    fun undo(c: Context) {
        val l = entries(c)
        if (l.isNotEmpty()) { l.removeAt(l.size - 1); save(c, l) }
    }

    fun color(total: Double): Int = when {
        total < 40 -> 0xFFE53935.toInt()
        total < 80 -> 0xFFFDD835.toInt()
        else -> 0xFF43A047.toInt()
    }
}
