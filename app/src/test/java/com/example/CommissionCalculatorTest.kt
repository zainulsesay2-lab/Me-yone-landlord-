package com.example

import com.example.data.CommissionCalculator
import org.junit.Assert.assertEquals
import org.junit.Test

class CommissionCalculatorTest {
    @Test
    fun exactTenPercentOnThousandSle() {
        val result = CommissionCalculator.calculate(1000L)
        assertEquals(100L, result.commissionAmountSle)
        assertEquals(900L, result.landlordNetAmountSle)
        assertEquals(10, result.ratePercent)
    }

    @Test
    fun halfUpRoundingMatchesSecurityRules() {
        val result1 = CommissionCalculator.calculate(105L)
        assertEquals(11L, result1.commissionAmountSle)
        assertEquals(94L, result1.landlordNetAmountSle)

        val result2 = CommissionCalculator.calculate(104L)
        assertEquals(10L, result2.commissionAmountSle)
        assertEquals(94L, result2.landlordNetAmountSle)
    }

    @Test
    fun sumOfCommissionAndNetEqualsGross() {
        val gross = 27_500L
        val result = CommissionCalculator.calculate(gross)
        assertEquals(gross, result.commissionAmountSle + result.landlordNetAmountSle)
    }
}
