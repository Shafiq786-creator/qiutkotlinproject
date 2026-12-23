package com.example.core

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object MoneyAndDecimal {
    const val DEFAULT_CURRENCY = "PKR"

    /** Converts a user-entered currency string (e.g. "1250.50") to integer minor units (125050 paisa). */
    fun parseToMinorUnits(input: String): Long? {
        val cleaned = input.trim().replace(",", "")
        if (cleaned.isEmpty()) return null
        return try {
            val bd = BigDecimal(cleaned).setScale(2, RoundingMode.HALF_UP)
            if (bd < BigDecimal.ZERO) return null
            bd.movePointRight(2).longValueExact()
        } catch (_: Exception) {
            null
        }
    }

    /** Formats integer minor units to display string e.g. "PKR 1,250.50". */
    fun formatMinor(amountMinor: Long, currency: String = DEFAULT_CURRENCY): String {
        val major = BigDecimal.valueOf(amountMinor).movePointLeft(2)
        val nf = NumberFormat.getNumberInstance(Locale.US).apply {
            minimumFractionDigits = 0
            maximumFractionDigits = 2
        }
        return "$currency ${nf.format(major)}"
    }

    /** Safely parses an agricultural decimal quantity string without floating-point loss. */
    fun parseDecimalOrNull(input: String): BigDecimal? {
        val cleaned = input.trim().replace(",", "")
        if (cleaned.isEmpty()) return null
        return try {
            BigDecimal(cleaned).setScale(2, RoundingMode.HALF_UP)
        } catch (_: Exception) {
            null
        }
    }

    fun formatDecimal(decimalStr: String, unit: String): String {
        val bd = parseDecimalOrNull(decimalStr) ?: BigDecimal.ZERO
        return "${bd.stripTrailingZeros().toPlainString()} $unit"
    }

    fun formatTimestamp(epochMillis: Long): String {
        if (epochMillis <= 0L) return "—"
        return SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(epochMillis))
    }

    fun formatDateTime(epochMillis: Long): String {
        if (epochMillis <= 0L) return "—"
        return SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date(epochMillis))
    }
}
