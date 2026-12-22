package com.unimate.campus.ui

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.unimate.campus.AppContainer
import com.unimate.campus.ui.alarm.AlarmViewModel
import com.unimate.campus.ui.expense.ExpenseViewModel
import com.unimate.campus.ui.timetable.TimetableViewModel
import com.unimate.campus.ui.todo.TodoViewModel
import com.unimate.campus.ui.tools.ToolsViewModel

class UniMateViewModelFactory(
    private val application: Application,
    private val container: AppContainer
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(TimetableViewModel::class.java) -> TimetableViewModel(
                application = application,
                courseRepository = container.courseRepository,
                userPreferences = container.userPreferences,
                alarmScheduler = container.alarmScheduler
            ) as T

            modelClass.isAssignableFrom(ExpenseViewModel::class.java) -> ExpenseViewModel(
                application = application,
                expenseRepository = container.expenseRepository,
                userPreferences = container.userPreferences
            ) as T

            modelClass.isAssignableFrom(AlarmViewModel::class.java) -> AlarmViewModel(
                application = application,
                alarmRepository = container.alarmRepository,
                courseRepository = container.courseRepository,
                userPreferences = container.userPreferences,
                alarmScheduler = container.alarmScheduler
            ) as T

            modelClass.isAssignableFrom(TodoViewModel::class.java) -> TodoViewModel(
                application = application,
                todoRepository = container.todoRepository,
                courseRepository = container.courseRepository,
                alarmScheduler = container.alarmScheduler
            ) as T

            modelClass.isAssignableFrom(ToolsViewModel::class.java) -> ToolsViewModel(
                application = application,
                userPreferences = container.userPreferences,
                courseRepository = container.courseRepository,
                expenseRepository = container.expenseRepository,
                alarmRepository = container.alarmRepository,
                todoRepository = container.todoRepository,
                backupManager = container.backupManager
            ) as T

            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
