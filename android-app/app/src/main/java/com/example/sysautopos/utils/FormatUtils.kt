package com.example.sysautopos.utils

import java.text.NumberFormat
import java.util.Locale
import kotlin.math.pow

object FormatUtils {

    private val hnLocale = Locale("es", "HN")

    fun formatCurrency(amount: Double): String {
        val formatter = NumberFormat.getNumberInstance(Locale.US).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }
        return "L ${formatter.format(amount)}"
    }

    fun formatMileage(mileage: Int): String {
        val formatter = NumberFormat.getIntegerInstance(Locale.US)
        return "${formatter.format(mileage)} km"
    }

    /**
     * Calcula la cuota mensual francesa (interés sobre saldos).
     * Si la tasa anual es 0, divide el monto entre el plazo.
     */
    fun calcularCuotaMensual(montoFinanciar: Double, tasaAnualPct: Double, plazoMeses: Int): Double {
        if (montoFinanciar <= 0.0 || plazoMeses <= 0) return 0.0
        val tasaMensual = (tasaAnualPct / 100.0) / 12.0
        if (tasaMensual <= 0.0) return montoFinanciar / plazoMeses
        val factor = (1.0 + tasaMensual).pow(plazoMeses)
        return montoFinanciar * (tasaMensual * factor) / (factor - 1.0)
    }

    fun readableError(t: Throwable): String {
        val msg = t.localizedMessage ?: "Error de conexión"
        return when {
            msg.contains("Failed to connect", ignoreCase = true) ||
                msg.contains("ECONNREFUSED", ignoreCase = true) ->
                "No se pudo conectar al servidor API. Verifica que XAMPP Apache esté activo y en la misma red."
            msg.contains("timeout", ignoreCase = true) ->
                "Tiempo de espera agotado al conectar con el servidor."
            else -> "Error: $msg"
        }
    }
}
