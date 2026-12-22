package com.unimate.campus.domain.tools

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AaSplitCalculatorTest {

    @Test
    fun calculatesEqualSplitWithRemainder() {
        val res = AaSplitCalculator.calculateEqualSplit(
            title = "宿舍电费",
            totalCents = 100_00L, // 100 yuan
            peopleCount = 3
        )
        assertEquals(100_00L, res.totalCents)
        assertEquals(33_33L, res.perPersonCents)
        assertEquals(1, res.remainderCents)
        assertTrue(res.summaryText.contains("宿舍电费"))
        assertTrue(res.summaryText.contains("33.33"))
    }

    @Test
    fun calculatesMinimumTransfersForMultiPayerSettlement() {
        // Total = 120 yuan across 3 people -> 40 yuan each
        // A paid 90 (+50), B paid 30 (-10), C paid 0 (-40)
        val res = AaSplitCalculator.calculateSettlement(
            title = "火锅聚餐",
            payers = listOf(
                AaPersonPayment("A", 90_00L),
                AaPersonPayment("B", 30_00L),
                AaPersonPayment("C", 0L)
            )
        )

        assertEquals(120_00L, res.totalCents)
        assertEquals(40_00L, res.perPersonCents)
        assertEquals(2, res.transfers.size)
        assertEquals(AaTransfer("C", "A", 40_00L), res.transfers[0])
        assertEquals(AaTransfer("B", "A", 10_00L), res.transfers[1])
    }
}
