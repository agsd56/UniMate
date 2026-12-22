package com.unimate.campus.domain.expense

import com.unimate.campus.data.db.ExpenseEntity
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class ExpenseSummaryCalculatorTest {

    @Test
    fun zeroDefaultBudgetIncreasesRemainingWhenLivingAllowanceIncomeAdded() {
        val ym = YearMonth.of(2026, 12)
        val today = LocalDate.of(2026, 12, 16)

        val initialItems = listOf(
            ExpenseEntity(
                id = 1,
                type = ExpenseEntity.TYPE_INCOME,
                amountCents = 1500_00L,
                categoryId = "allowance",
                dateIso = "2026-12-01",
                timestampMillis = 1_000L
            ),
            ExpenseEntity(
                id = 2,
                type = ExpenseEntity.TYPE_EXPENSE,
                amountCents = 320_50L,
                categoryId = "food",
                dateIso = "2026-12-10",
                timestampMillis = 2_000L
            )
        )

        val firstSummary = ExpenseSummaryCalculator.calculate(
            baseBudgetCents = 0L,
            items = initialItems,
            yearMonth = ym,
            today = today
        )

        assertEquals(0L, firstSummary.baseBudgetCents)
        assertEquals(1500_00L, firstSummary.totalIncomeCents)
        assertEquals(1500_00L, firstSummary.totalAvailableCents)
        assertEquals(320_50L, firstSummary.totalExpenseCents)
        assertEquals(1179_50L, firstSummary.remainingBudgetCents)

        val afterSecondAllowance = initialItems + ExpenseEntity(
            id = 3,
            type = ExpenseEntity.TYPE_INCOME,
            amountCents = 500_00L,
            categoryId = "allowance",
            dateIso = "2026-12-16",
            timestampMillis = 3_000L
        )
        val secondSummary = ExpenseSummaryCalculator.calculate(
            baseBudgetCents = 0L,
            items = afterSecondAllowance,
            yearMonth = ym,
            today = today
        )

        assertEquals(2000_00L, secondSummary.totalAvailableCents)
        assertEquals(1679_50L, secondSummary.remainingBudgetCents)
    }

    @Test
    fun combinesNonZeroBaseBudgetWithIncome() {
        val ym = YearMonth.of(2026, 12)
        val today = LocalDate.of(2026, 12, 16)
        val items = listOf(
            ExpenseEntity(
                id = 1,
                type = ExpenseEntity.TYPE_INCOME,
                amountCents = 400_00L,
                categoryId = "part_time",
                dateIso = "2026-12-05",
                timestampMillis = 1_000L
            ),
            ExpenseEntity(
                id = 2,
                type = ExpenseEntity.TYPE_EXPENSE,
                amountCents = 900_00L,
                categoryId = "food",
                dateIso = "2026-12-06",
                timestampMillis = 2_000L
            )
        )

        val summary = ExpenseSummaryCalculator.calculate(
            baseBudgetCents = 1000_00L,
            items = items,
            yearMonth = ym,
            today = today
        )

        assertEquals(1400_00L, summary.totalAvailableCents)
        assertEquals(500_00L, summary.remainingBudgetCents)
    }
}
