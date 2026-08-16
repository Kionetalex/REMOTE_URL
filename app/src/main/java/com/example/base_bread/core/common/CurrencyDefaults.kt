package com.example.base_bread.core.common

import java.util.Locale

object CurrencyDefaults {
    /** Código ISO 4217 — soles peruanos */
    const val CODE = "PEN"
    const val DISPLAY_NAME = "Soles peruanos"
    const val SYMBOL = "S/"

    fun normalize(raw: String?): String {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isBlank()) return CODE
        return when (trimmed.uppercase(Locale.ROOT)) {
            "SOLES", "SOL", "S/", "PEN" -> CODE
            else -> trimmed.uppercase(Locale.ROOT)
        }
    }

    fun formatAmount(amount: Double): String =
        "$SYMBOL ${String.format(Locale("es", "PE"), "%.2f", amount)}"
}
