package com.unimate.campus.ui.tools

import android.app.Application
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.unimate.campus.data.db.CourseEntity
import com.unimate.campus.data.db.ExpenseEntity
import com.unimate.campus.data.db.TodoEntity
import com.unimate.campus.data.prefs.StudentProfile
import com.unimate.campus.data.prefs.UserPreferences
import com.unimate.campus.data.repository.AlarmRepository
import com.unimate.campus.data.repository.CourseRepository
import com.unimate.campus.data.repository.ExpenseRepository
import com.unimate.campus.data.repository.TodoRepository
import com.unimate.campus.domain.alarm.NextSmartAlarmTrigger
import com.unimate.campus.domain.alarm.SmartAlarmCalculator
import com.unimate.campus.domain.backup.BackupManager
import com.unimate.campus.domain.backup.BackupPayload
import com.unimate.campus.domain.expense.ExpenseSummaryCalculator
import com.unimate.campus.domain.expense.ExpenseTrendCalculator
import com.unimate.campus.domain.export.TimetableImageExporter
import com.unimate.campus.domain.model.SectionTime
import com.unimate.campus.widget.WidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth

data class ToolsUiState(
    val today: LocalDate = LocalDate.now(),
    val currentWeek: Int = 1,
    val semesterName: String = "",
    val studentName: String = "",
    val studentProfile: StudentProfile = StudentProfile(),
    val todayCourses: List<CourseEntity> = emptyList(),
    val sectionTimes: List<SectionTime> = SectionTime.DEFAULT_SCHEDULE,
    val nextAlarm: NextSmartAlarmTrigger? = null,
    val remainingBudgetCents: Long = 0L,
    val totalExpenseCents: Long = 0L,
    val dailyAllowanceCents: Long = 0L,
    val pendingTodos: List<TodoEntity> = emptyList(),
    val urgentTodoCount: Int = 0,
    val hasCourses: Boolean = false,
    val pendingBackupRestore: BackupPayload? = null,
    val statusMessage: String? = null
)

class ToolsViewModel(
    private val application: Application,
    private val userPreferences: UserPreferences,
    private val courseRepository: CourseRepository,
    private val expenseRepository: ExpenseRepository,
    private val alarmRepository: AlarmRepository,
    private val todoRepository: TodoRepository,
    private val backupManager: BackupManager
) : ViewModel() {

    private val pendingRestoreFlow = MutableStateFlow<BackupPayload?>(null)
    private val statusMessageFlow = MutableStateFlow<String?>(null)

    val uiState: StateFlow<ToolsUiState> = combine(
        userPreferences.preferencesFlow,
        courseRepository.coursesFlow,
        expenseRepository.allExpensesFlow,
        todoRepository.todosFlow,
        combine(pendingRestoreFlow, statusMessageFlow) { pending, msg -> pending to msg }
    ) { prefs, courses, allExpenses, todos, aux ->
        val now = LocalDateTime.now()
        val today = now.toLocalDate()
        val ym = YearMonth.from(today)
        val week = SmartAlarmCalculator.weekNumberForDate(prefs.semesterStartDate, today)

        val todayCourses = if (week in 1..prefs.totalWeeks) {
            courses.filter { it.dayOfWeek == today.dayOfWeek.value && it.isInWeek(week) }
                .sortedWith(
                    compareBy<CourseEntity>(
                        {
                            SectionTime.resolveCourseStart(it.startSection, prefs.sectionTimes)
                                ?: LocalTime.MAX
                        },
                        { it.startSection }
                    )
                )
        } else {
            emptyList()
        }

        val plans = SmartAlarmCalculator.computeSevenDayPlans(
            today = today,
            semesterStartDate = prefs.semesterStartDate,
            totalWeeks = prefs.totalWeeks,
            courses = courses,
            sectionTimes = prefs.sectionTimes,
            settings = prefs.smartAlarm
        )
        val nextAlarm = if (prefs.smartAlarm.enabled) {
            SmartAlarmCalculator.findNextTrigger(plans, now)
        } else null

        val monthPrefix = ym.toString()
        val monthExpenses = allExpenses.filter { it.dateIso.startsWith(monthPrefix) }
        val expenseSummary = ExpenseSummaryCalculator.calculate(
            baseBudgetCents = prefs.monthlyBudgetCents,
            items = monthExpenses,
            yearMonth = ym,
            today = today
        )

        val activeTodos = todos.filter { !it.isCompleted }
            .sortedWith(
                compareByDescending<TodoEntity> { it.priority }
                    .thenBy { it.dueDateTimeMillis ?: Long.MAX_VALUE }
            )

        ToolsUiState(
            today = today,
            currentWeek = week.coerceIn(1, prefs.totalWeeks),
            semesterName = prefs.semesterName,
            studentName = prefs.resolvedProfile.name,
            studentProfile = prefs.resolvedProfile,
            todayCourses = todayCourses,
            sectionTimes = prefs.sectionTimes,
            nextAlarm = nextAlarm,
            remainingBudgetCents = expenseSummary.remainingBudgetCents,
            totalExpenseCents = expenseSummary.totalExpenseCents,
            dailyAllowanceCents = expenseSummary.dailyAllowanceCents,
            pendingTodos = activeTodos,
            urgentTodoCount = activeTodos.count { it.priority == 2 },
            hasCourses = courses.isNotEmpty(),
            pendingBackupRestore = aux.first,
            statusMessage = aux.second
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ToolsUiState()
    )

    fun saveAaExpense(amountCents: Long, note: String) {
        if (amountCents <= 0L) return
        viewModelScope.launch {
            val today = LocalDate.now()
            expenseRepository.saveExpense(
                ExpenseEntity(
                    type = ExpenseEntity.TYPE_EXPENSE,
                    amountCents = amountCents,
                    categoryId = "social",
                    note = note.ifBlank { "宿舍AA分摊" },
                    dateIso = today.toString(),
                    timestampMillis = System.currentTimeMillis()
                )
            )
            WidgetUpdater.refreshAllWidgets(application)
            statusMessageFlow.value = "已将你的 AA 份额写入本月账单"
        }
    }

    fun exportTimetablePng(uri: Uri, isDark: Boolean) {
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    val prefs = userPreferences.preferencesFlow.first()
                    val courses = courseRepository.getAllOnce()
                    val today = LocalDate.now()
                    val week = SmartAlarmCalculator.weekNumberForDate(prefs.semesterStartDate, today)
                        .coerceIn(1, prefs.totalWeeks)
                    application.contentResolver.openOutputStream(uri)?.use { out ->
                        TimetableImageExporter.exportToStream(
                            outputStream = out,
                            week = week,
                            semesterName = prefs.semesterName,
                            studentName = prefs.studentName,
                            semesterStartDate = prefs.semesterStartDate,
                            courses = courses,
                            sectionTimes = prefs.sectionTimes,
                            backgroundConfig = prefs.timetableBackground,
                            showNonCurrentWeek = prefs.showNonCurrentWeekCourses,
                            isDark = isDark
                        )
                    } ?: throw IllegalStateException("无法创建课表图片")
                    week
                }
            }
            res.onSuccess { week ->
                statusMessageFlow.value = "已保存第 $week 周课表高清长图"
            }.onFailure { err ->
                statusMessageFlow.value = err.message ?: "导出课表长图失败"
            }
        }
    }

    suspend fun createShareableTimetableUri(isDark: Boolean): Result<Uri> {
        return withContext(Dispatchers.IO) {
            runCatching {
                val prefs = userPreferences.preferencesFlow.first()
                val courses = courseRepository.getAllOnce()
                val week = SmartAlarmCalculator.weekNumberForDate(prefs.semesterStartDate, LocalDate.now())
                    .coerceIn(1, prefs.totalWeeks)
                TimetableImageExporter.exportToShareableUri(
                    context = application,
                    week = week,
                    semesterName = prefs.semesterName,
                    studentName = prefs.studentName,
                    semesterStartDate = prefs.semesterStartDate,
                    courses = courses,
                    sectionTimes = prefs.sectionTimes,
                    backgroundConfig = prefs.timetableBackground,
                    showNonCurrentWeek = prefs.showNonCurrentWeekCourses,
                    isDark = isDark
                )
            }
        }
    }

    fun exportExpensesCsv(uri: Uri, onlyCurrentMonth: Boolean) {
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    expenseRepository.flushPendingDeletesAndAwait()
                    val items = if (onlyCurrentMonth) {
                        expenseRepository.observeMonth(YearMonth.now()).first()
                    } else {
                        expenseRepository.getAllOnce()
                    }
                    val csv = ExpenseTrendCalculator.exportToCsv(items)
                    application.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(csv.toByteArray(Charsets.UTF_8))
                    } ?: throw IllegalStateException("无法写入 CSV 文件")
                    items.size
                }
            }
            res.onSuccess { count ->
                statusMessageFlow.value = "已导出 $count 条账单记录 (CSV)"
            }.onFailure { err ->
                statusMessageFlow.value = err.message ?: "账单导出失败"
            }
        }
    }

    fun exportBackupJson(uri: Uri) {
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    val json = backupManager.exportJsonString()
                    application.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: throw IllegalStateException("无法写入备份文件")
                }
            }
            res.onSuccess {
                statusMessageFlow.value = "全部数据已导出为本地 JSON 备份"
            }.onFailure { err ->
                statusMessageFlow.value = err.message ?: "备份导出失败"
            }
        }
    }

    fun previewBackupJson(uri: Uri) {
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    val bytes = application.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: throw IllegalStateException("无法读取所选备份文件")
                    backupManager.previewBackup(String(bytes, Charsets.UTF_8))
                }
            }
            res.onSuccess { payload ->
                pendingRestoreFlow.value = payload
            }.onFailure { err ->
                statusMessageFlow.value = err.message ?: "备份文件格式无效"
            }
        }
    }

    fun confirmRestoreBackup() {
        val payload = pendingRestoreFlow.value ?: return
        viewModelScope.launch {
            val summary = withContext(Dispatchers.IO) {
                backupManager.restoreFromPayload(payload)
            }
            pendingRestoreFlow.value = null
            statusMessageFlow.value = "已恢复 ${summary.coursesCount} 节课、${summary.expensesCount} 笔账单、${summary.todosCount} 条待办"
        }
    }

    fun dismissRestorePreview() {
        pendingRestoreFlow.value = null
    }

    fun pinTimetableWidget() {
        val ok = WidgetUpdater.requestPinTimetableWidget(application)
        statusMessageFlow.value = if (ok) {
            "已向桌面发起「今日课表」小组件添加请求"
        } else {
            "当前桌面不支持弹窗直添，请在手机桌面双指捏合 → 添加小组件中选择「校园助手」"
        }
    }

    fun pinSummaryWidget() {
        val ok = WidgetUpdater.requestPinSummaryWidget(application)
        statusMessageFlow.value = if (ok) {
            "已向桌面发起「生活费与待办」小组件添加请求"
        } else {
            "当前桌面不支持弹窗直添，请在手机桌面双指捏合 → 添加小组件中选择「校园助手」"
        }
    }

    fun saveStudentProfile(profile: StudentProfile) {
        viewModelScope.launch {
            userPreferences.updateStudentProfile(profile)
            WidgetUpdater.refreshAllWidgets(application)
            statusMessageFlow.value = "个人信息已保存"
        }
    }

    fun notifyMessage(msg: String) {
        statusMessageFlow.value = msg
    }

    fun clearStatusMessage() {
        statusMessageFlow.value = null
    }
}
