package com.unimate.campus.ui.expense

import android.app.Application
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.unimate.campus.data.db.ExpenseEntity
import com.unimate.campus.data.prefs.UserPreferences
import com.unimate.campus.data.repository.ExpenseRepository
import com.unimate.campus.domain.expense.DailySpendPoint
import com.unimate.campus.domain.expense.ExpenseSummaryCalculator
import com.unimate.campus.domain.expense.ExpenseTrendCalculator
import com.unimate.campus.domain.expense.MonthlySpendPoint
import com.unimate.campus.domain.expense.PendingExpenseDeletion
import com.unimate.campus.domain.model.ExpenseCategories
import com.unimate.campus.domain.model.ExpenseCategoryInfo
import com.unimate.campus.widget.WidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth

data class CategoryBreakdown(
    val category: ExpenseCategoryInfo,
    val totalCents: Long,
    val ratio: Float
)

data class DayExpenseGroup(
    val date: LocalDate,
    val dayExpenseCents: Long,
    val dayIncomeCents: Long,
    val items: List<ExpenseEntity>
)

data class ExpenseUiState(
    val yearMonth: YearMonth = YearMonth.now(),
    val monthlyBudgetCents: Long = 0L,
    val totalExpenseCents: Long = 0L,
    val totalIncomeCents: Long = 0L,
    val totalAvailableCents: Long = 0L,
    val remainingBudgetCents: Long = 0L,
    val budgetProgress: Float = 0f,
    val dailyAllowanceCents: Long = 0L,
    val categoryBreakdowns: List<CategoryBreakdown> = emptyList(),
    val dayGroups: List<DayExpenseGroup> = emptyList(),
    val last7DaysTrend: List<DailySpendPoint> = emptyList(),
    val last6MonthsTrend: List<MonthlySpendPoint> = emptyList(),
    val pendingDeletion: PendingExpenseDeletion? = null,
    val restoreGeneration: Long = 0L,
    val statusMessage: String? = null
)

class ExpenseViewModel(
    private val application: Application,
    private val expenseRepository: ExpenseRepository,
    private val userPreferences: UserPreferences
) : ViewModel() {

    private data class ExpenseAuxState(
        val statusMessage: String?,
        val pendingDeletion: PendingExpenseDeletion?,
        val restoreGeneration: Long
    )

    private val selectedMonth = MutableStateFlow(YearMonth.now())
    private val statusMessageFlow = MutableStateFlow<String?>(null)

    private val auxStateFlow = combine(
        statusMessageFlow,
        expenseRepository.pendingDeletionFlow,
        expenseRepository.restoreGenerationFlow
    ) { statusMsg, pendingDel, restoreGen ->
        ExpenseAuxState(
            statusMessage = statusMsg,
            pendingDeletion = pendingDel,
            restoreGeneration = restoreGen
        )
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val monthExpensesFlow = selectedMonth.flatMapLatest { ym ->
        expenseRepository.observeMonth(ym)
    }

    val uiState: StateFlow<ExpenseUiState> = combine(
        selectedMonth,
        monthExpensesFlow,
        expenseRepository.allExpensesFlow,
        userPreferences.preferencesFlow,
        auxStateFlow
    ) { ym, items, allItems, prefs, aux ->
        val today = LocalDate.now()
        val summary = ExpenseSummaryCalculator.calculate(
            baseBudgetCents = prefs.monthlyBudgetCents,
            items = items,
            yearMonth = ym,
            today = today
        )

        val breakdowns = items
            .filter { it.isExpense }
            .groupBy { it.categoryId }
            .map { (catId, list) ->
                val sum = list.sumOf { it.amountCents }
                CategoryBreakdown(
                    category = ExpenseCategories.find(catId, isExpense = true),
                    totalCents = sum,
                    ratio = if (summary.totalExpenseCents > 0L) {
                        sum.toFloat() / summary.totalExpenseCents.toFloat()
                    } else 0f
                )
            }
            .sortedByDescending { it.totalCents }

        val dayGroups = items
            .groupBy { runCatching { LocalDate.parse(it.dateIso) }.getOrElse { LocalDate.now() } }
            .entries
            .sortedByDescending { it.key }
            .map { (date, dayItems) ->
                DayExpenseGroup(
                    date = date,
                    dayExpenseCents = dayItems.filter { it.isExpense }.sumOf { it.amountCents },
                    dayIncomeCents = dayItems.filter { !it.isExpense }.sumOf { it.amountCents },
                    items = dayItems.sortedWith(
                        compareByDescending<ExpenseEntity> { it.timestampMillis }
                            .thenByDescending { it.id }
                    )
                )
            }

        ExpenseUiState(
            yearMonth = ym,
            monthlyBudgetCents = summary.baseBudgetCents,
            totalExpenseCents = summary.totalExpenseCents,
            totalIncomeCents = summary.totalIncomeCents,
            totalAvailableCents = summary.totalAvailableCents,
            remainingBudgetCents = summary.remainingBudgetCents,
            budgetProgress = summary.budgetProgress,
            dailyAllowanceCents = summary.dailyAllowanceCents,
            categoryBreakdowns = breakdowns,
            dayGroups = dayGroups,
            last7DaysTrend = ExpenseTrendCalculator.computeLast7Days(allItems, today),
            last6MonthsTrend = ExpenseTrendCalculator.computeLast6Months(allItems, ym),
            pendingDeletion = aux.pendingDeletion,
            restoreGeneration = aux.restoreGeneration,
            statusMessage = aux.statusMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ExpenseUiState()
    )

    fun previousMonth() {
        selectedMonth.value = selectedMonth.value.minusMonths(1)
    }

    fun nextMonth() {
        selectedMonth.value = selectedMonth.value.plusMonths(1)
    }

    fun setMonthlyBudgetCents(cents: Long) {
        viewModelScope.launch {
            userPreferences.setMonthlyBudgetCents(cents)
            WidgetUpdater.refreshAllWidgets(application)
        }
    }

    fun saveExpense(expense: ExpenseEntity) {
        viewModelScope.launch {
            expenseRepository.saveExpense(expense)
            WidgetUpdater.refreshAllWidgets(application)
        }
    }

    fun requestDeleteExpense(expense: ExpenseEntity) {
        expenseRepository.scheduleDeleteExpense(expense)
    }

    fun undoPendingDelete(token: Long) {
        expenseRepository.undoPendingDelete(token)
    }

    fun flushPendingDelete() {
        expenseRepository.flushPendingDeletes()
    }

    fun deleteExpense(expense: ExpenseEntity) {
        viewModelScope.launch {
            expenseRepository.deleteExpense(expense)
            WidgetUpdater.refreshAllWidgets(application)
        }
    }

    override fun onCleared() {
        expenseRepository.flushPendingDeletes()
        super.onCleared()
    }

    fun exportCsvToUri(uri: Uri, onlySelectedMonth: Boolean) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    expenseRepository.flushPendingDeletesAndAwait()
                    val items = if (onlySelectedMonth) {
                        expenseRepository.observeMonth(selectedMonth.value).first()
                    } else {
                        expenseRepository.getAllOnce()
                    }
                    val csv = ExpenseTrendCalculator.exportToCsv(items)
                    application.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(csv.toByteArray(Charsets.UTF_8))
                    } ?: throw IllegalStateException("无法写入导出文件")
                    items.size
                }
            }
            result.onSuccess { count ->
                statusMessageFlow.value = "已导出 $count 条账单记录为 CSV"
            }.onFailure { err ->
                statusMessageFlow.value = err.message ?: "账单导出失败"
            }
        }
    }

    fun clearStatusMessage() {
        statusMessageFlow.value = null
    }
}
