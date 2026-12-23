package com.example

import com.example.core.MoneyAndDecimal
import com.example.domain.calculator.UshrCalculator
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal

class AwiemsBusinessLogicTest {

    @Test
    fun ushrCalculatorUsesConfiguredPolicyRate() {
        // 500 bps = 5.00% (artificial / solar tube well example)
        val artificial = UshrCalculator.calculateAssessedQuantity("1000.00", 500)
        assertEquals(BigDecimal("50.00"), artificial)

        // 1000 bps = 10.00% (natural / rain-fed example)
        val natural = UshrCalculator.calculateAssessedQuantity("450.50", 1000)
        assertEquals(BigDecimal("45.05"), natural)

        // 0 bps = exempt ruling
        val exempt = UshrCalculator.calculateAssessedQuantity("900.00", 0)
        assertEquals(BigDecimal("0.00"), exempt)
    }

    @Test
    fun commercialIrrigationFeeComputesMinorUnitsAccurately() {
        // 90 minutes at PKR 1,200.00/hr (120000 paisa/hr) = PKR 1,800.00 (180000 paisa)
        val fee = UshrCalculator.computeCommercialIrrigationFeeMinor(90, 120000L)
        assertEquals(180000L, fee)
    }

    @Test
    fun moneyParserUsesIntegerMinorUnits() {
        assertEquals(125050L, MoneyAndDecimal.parseToMinorUnits("1,250.50"))
        assertEquals("PKR 1,250.5", MoneyAndDecimal.formatMinor(125050L, "PKR"))
    }
}
