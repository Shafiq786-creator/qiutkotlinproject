package com.example.domain.calculator

import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Policy-driven Ushr calculation engine.
 * NEVER hardcodes a universal 10% rate — rateBps MUST come from an approved Shariah policy version.
 * 100 bps = 1.00% (e.g., 500 bps = 5.00%, 1000 bps = 10.00%, 0 bps = exempt).
 */
object UshrCalculator {

    private val TEN_THOUSAND = BigDecimal(10000)

    fun calculateAssessedQuantity(totalProductionDecimal: String, rateBps: Int): BigDecimal {
        require(rateBps in 0..10000) { "Approved policy rateBps must be between 0 and 10000" }
        val production = try {
            BigDecimal(totalProductionDecimal.trim())
        } catch (_: Exception) {
            throw IllegalArgumentException("Invalid production quantity")
        }
        require(production >= BigDecimal.ZERO) { "Production quantity cannot be negative" }
        return production
            .multiply(BigDecimal(rateBps))
            .divide(TEN_THOUSAND, 2, RoundingMode.HALF_UP)
    }

    fun formatRatePercent(rateBps: Int): String {
        val pct = BigDecimal(rateBps).divide(BigDecimal(100), 2, RoundingMode.HALF_UP)
        return "${pct.stripTrailingZeros().toPlainString()}%"
    }

    fun computeRemainingQuantity(assessed: String, collected: String): BigDecimal {
        val a = assessed.toBigDecimalOrNull() ?: BigDecimal.ZERO
        val c = collected.toBigDecimalOrNull() ?: BigDecimal.ZERO
        return (a - c).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)
    }

    fun computeCommercialIrrigationFeeMinor(
        actualMinutes: Int,
        commercialRateMinorPerHour: Long
    ): Long {
        if (actualMinutes <= 0 || commercialRateMinorPerHour <= 0L) return 0L
        return BigDecimal(commercialRateMinorPerHour)
            .multiply(BigDecimal(actualMinutes))
            .divide(BigDecimal(60), 0, RoundingMode.HALF_UP)
            .longValueExact()
    }
}
