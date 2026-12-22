package com.unimate.campus.domain.backup

import android.content.Context
import com.unimate.campus.data.prefs.UserPreferences
import com.unimate.campus.data.repository.AlarmRepository
import com.unimate.campus.data.repository.CourseRepository
import com.unimate.campus.data.repository.ExpenseRepository
import com.unimate.campus.data.repository.TodoRepository
import com.unimate.campus.domain.alarm.AlarmScheduler
import com.unimate.campus.widget.WidgetUpdater
import kotlinx.coroutines.flow.first

data class BackupRestoreSummary(
    val coursesCount: Int,
    val expensesCount: Int,
    val alarmsCount: Int,
    val todosCount: Int,
    val semesterName: String
)

class BackupManager(
    private val context: Context,
    private val userPreferences: UserPreferences,
    private val courseRepository: CourseRepository,
    private val expenseRepository: ExpenseRepository,
    private val alarmRepository: AlarmRepository,
    private val todoRepository: TodoRepository,
    private val alarmScheduler: AlarmScheduler
) {
    suspend fun exportJsonString(): String {
        val payload = BackupPayload(
            schemaVersion = 1,
            exportedAtMillis = System.currentTimeMillis(),
            courses = courseRepository.getAllOnce(),
            expenses = expenseRepository.getAllOnce(),
            alarmRules = alarmRepository.getAllOnce(),
            todos = todoRepository.getAllOnce(),
            preferences = userPreferences.preferencesFlow.first()
        )
        return BackupSerializer.encode(payload)
    }

    fun previewBackup(json: String): BackupPayload {
        return BackupSerializer.decode(json)
    }

    suspend fun restoreFromPayload(payload: BackupPayload): BackupRestoreSummary {
        courseRepository.replaceAllRaw(payload.courses)
        expenseRepository.replaceAll(payload.expenses)
        alarmRepository.replaceAll(payload.alarmRules)
        todoRepository.replaceAll(payload.todos)
        userPreferences.restoreFullSnapshot(payload.preferences)

        alarmScheduler.rescheduleAll()
        WidgetUpdater.refreshAllWidgets(context)

        return BackupRestoreSummary(
            coursesCount = payload.courses.size,
            expensesCount = payload.expenses.size,
            alarmsCount = payload.alarmRules.size,
            todosCount = payload.todos.size,
            semesterName = payload.preferences.semesterName
        )
    }
}
