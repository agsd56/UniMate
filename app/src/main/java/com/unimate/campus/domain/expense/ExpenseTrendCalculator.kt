package com.unimate.campus.domain.expense

import com.unimate.campus.data.db.ExpenseEntity
import com.unimate.campus.domain.model.ExpenseCategoryLabels
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class DailySpendPoint(
    val date: LocalDate,
    val expenseCents: Long,
    val incomeCents: Long
)

data class MonthlySpendPoint(
    val yearMonth: YearMonth,
    val expenseCents: Long,
    val incomeCents: Long
)

object ExpenseTrendCalculator {

    fun computeLast7Days(
        allExpenses: List<ExpenseEntity>,
        today: LocalDate
    ): List<DailySpendPoint> {
        val grouped = allExpenses.groupBy { it.dateIso }
        return (6 downTo 0).map { offset ->
            val date = today.minusDays(offset.toLong())
            val dayItems = grouped[date.toString()].orEmpty()
            DailySpendPoint(
                date = date,
                expenseCents = dayItems.filter { it.isExpense }.sumOf { it.amountCents },
                incomeCents = dayItems.filter { !it.isExpense }.sumOf { it.amountCents }
            )
        }
    }

    fun computeLast6Months(
        allExpenses: List<ExpenseEntity>,
        currentMonth: YearMonth
    ): List<MonthlySpendPoint> {
        val grouped = allExpenses.groupBy { entity ->
            if (entity.dateIso.length >= 7) entity.dateIso.substring(0, 7) else ""
        }
        return (5 downTo 0).map { offset ->
            val ym = currentMonth.minusMonths(offset.toLong())
            val monthItems = grouped[ym.toString()].orEmpty()
            MonthlySpendPoint(
                yearMonth = ym,
                expenseCents = monthItems.filter { it.isExpense }.sumOf { it.amountCents },
                incomeCents = monthItems.filter { !it.isExpense }.sumOf { it.amountCents }
            )
        }
    }

    fun exportToCsv(
        expenses: List<ExpenseEntity>,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        val timeFmt = DateTimeFormatter.ofPattern("HH:mm")
        val sb = StringBuilder()
        // UTF-8 BOM so Excel / WPS opens Chinese headers cleanly
        sb.append('\uFEFF')
        sb.append("日期,时间,类型,分类,金额(元),备注\r\n")

        expenses
            .sortedWith(compareByDescending<ExpenseEntity> { it.dateIso }.thenByDescending { it.timestampMillis })
            .forEach { item ->
                val timeStr = Instant.ofEpochMilli(item.timestampMillis)
                    .atZone(zoneId)
                    .toLocalTime()
                    .format(timeFmt)
                val typeStr = if (item.isExpense) "支出" else "入账"
                val categoryLabel = ExpenseCategoryLabels.labelFor(item.categoryId, item.isExpense)
                val amountStr = String.format(Locale.US, "%.2f", item.amountCents / 100.0)

                sb.append(csvEscape(item.dateIso)).append(',')
                sb.append(csvEscape(timeStr)).append(',')
                sb.append(csvEscape(typeStr)).append(',')
                sb.append(csvEscape(categoryLabel)).append(',')
                sb.append(csvEscape(amountStr)).append(',')
                sb.append(csvEscape(item.note)).append("\r\n")
            }

        return sb.toString()
    }

    private fun csvEscape(raw: String): String {
        return if (raw.contains(',') || raw.contains('"') || raw.contains('\n') || raw.contains('\r')) {
            "\"" + raw.replace("\"", "\"\"") + "\""
        } else {
            raw
        }
    }
}
