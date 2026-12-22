package com.unimate.campus.domain.expense

import com.unimate.campus.data.db.ExpenseEntity
import java.time.LocalDate
import java.time.YearMonth

data class ExpenseSummaryResult(
    val baseBudgetCents: Long,
    val totalExpenseCents: Long,
    val totalIncomeCents: Long,
    val totalAvailableCents: Long,
    val remainingBudgetCents: Long,
    val budgetProgress: Float,
    val dailyAllowanceCents: Long
)

object ExpenseSummaryCalculator {

    fun calculate(
        baseBudgetCents: Long,
        items: List<ExpenseEntity>,
        yearMonth: YearMonth,
        today: LocalDate
    ): ExpenseSummaryResult {
        val totalExpense = items.filter { it.isExpense }.sumOf { it.amountCents }
        val totalIncome = items.filter { !it.isExpense }.sumOf { it.amountCents }
        val totalAvailable = baseBudgetCents + totalIncome
        val remaining = totalAvailable - totalExpense
        val progress = when {
            totalAvailable > 0L -> totalExpense.toFloat() / totalAvailable.toFloat()
            totalExpense > 0L -> 1f
            else -> 0f
        }
        val currentMonth = YearMonth.from(today)
        val remainingDays = when {
            yearMonth == currentMonth -> (yearMonth.lengthOfMonth() - today.dayOfMonth + 1).coerceAtLeast(1)
            yearMonth.isAfter(currentMonth) -> yearMonth.lengthOfMonth()
            else -> 1
        }
        val dailyAllowance = if (remaining > 0L) remaining / remainingDays else 0L

        return ExpenseSummaryResult(
            baseBudgetCents = baseBudgetCents,
            totalExpenseCents = totalExpense,
            totalIncomeCents = totalIncome,
            totalAvailableCents = totalAvailable,
            remainingBudgetCents = remaining,
            budgetProgress = progress,
            dailyAllowanceCents = dailyAllowance
        )
    }
}
