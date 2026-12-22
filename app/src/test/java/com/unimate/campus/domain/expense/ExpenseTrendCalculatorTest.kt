package com.unimate.campus.domain.expense

import com.unimate.campus.data.db.ExpenseEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId

class ExpenseTrendCalculatorTest {

    @Test
    fun computesLast7DaysAnd6MonthsCorrectly() {
        val today = LocalDate.of(2026, 12, 16)
        val ym = YearMonth.from(today)

        val items = listOf(
            ExpenseEntity(id = 1, type = ExpenseEntity.TYPE_EXPENSE, amountCents = 1500L, categoryId = "food", dateIso = "2026-12-16", timestampMillis = 100L),
            ExpenseEntity(id = 2, type = ExpenseEntity.TYPE_EXPENSE, amountCents = 2500L, categoryId = "snacks", dateIso = "2026-12-16", timestampMillis = 200L),
            ExpenseEntity(id = 3, type = ExpenseEntity.TYPE_EXPENSE, amountCents = 3000L, categoryId = "daily", dateIso = "2026-12-14", timestampMillis = 300L),
            ExpenseEntity(id = 4, type = ExpenseEntity.TYPE_INCOME, amountCents = 150000L, categoryId = "allowance", dateIso = "2026-12-01", timestampMillis = 400L),
            ExpenseEntity(id = 5, type = ExpenseEntity.TYPE_EXPENSE, amountCents = 8800L, categoryId = "study", dateIso = "2026-11-20", timestampMillis = 500L)
        )

        val last7 = ExpenseTrendCalculator.computeLast7Days(items, today)
        assertEquals(7, last7.size)
        assertEquals(LocalDate.of(2026, 12, 10), last7.first().date)
        assertEquals(today, last7.last().date)
        assertEquals(4000L, last7.last().expenseCents)
        assertEquals(3000L, last7[4].expenseCents) // 2026-12-14

        val last6 = ExpenseTrendCalculator.computeLast6Months(items, ym)
        assertEquals(6, last6.size)
        assertEquals(YearMonth.of(2026, 7), last6.first().yearMonth)
        assertEquals(ym, last6.last().yearMonth)
        assertEquals(7000L, last6.last().expenseCents) // 1500 + 2500 + 3000
        assertEquals(150000L, last6.last().incomeCents)
        assertEquals(8800L, last6[4].expenseCents) // 2026-11
    }

    @Test
    fun exportsCsvWithUtf8BomAndProperQuoting() {
        val zone = ZoneId.of("Asia/Shanghai")
        val millis = LocalDateTime.of(2026, 12, 16, 12, 30).atZone(zone).toInstant().toEpochMilli()
        val items = listOf(
            ExpenseEntity(
                id = 1,
                type = ExpenseEntity.TYPE_EXPENSE,
                amountCents = 1850L,
                categoryId = "food",
                note = "二食堂, 麻辣烫\"加蛋\"",
                dateIso = "2026-12-16",
                timestampMillis = millis
            )
        )

        val csv = ExpenseTrendCalculator.exportToCsv(items, zone)
        assertTrue(csv.startsWith("\uFEFF日期,时间,类型,分类,金额(元),备注"))
        assertTrue(csv.contains("2026-12-16,12:30,支出,餐饮美食,18.50,\"二食堂, 麻辣烫\"\"加蛋\"\"\""))
    }
}
