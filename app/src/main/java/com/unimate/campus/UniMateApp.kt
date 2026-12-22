package com.unimate.campus

import android.app.Application
import com.unimate.campus.data.db.AppDatabase
import com.unimate.campus.data.prefs.UserPreferences
import com.unimate.campus.data.repository.AlarmRepository
import com.unimate.campus.data.repository.CourseRepository
import com.unimate.campus.data.repository.ExpenseRepository
import com.unimate.campus.data.repository.TodoRepository
import com.unimate.campus.domain.alarm.AlarmScheduler
import com.unimate.campus.domain.backup.BackupManager
import com.unimate.campus.widget.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(application: Application) {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val database = AppDatabase.getInstance(application)
    val userPreferences = UserPreferences(application)
    val courseRepository = CourseRepository(database.courseDao(), userPreferences)
    val expenseRepository = ExpenseRepository(
        expenseDao = database.expenseDao(),
        appScope = appScope,
        onAfterMutation = { WidgetUpdater.refreshAllWidgets(application) }
    )
    val alarmRepository = AlarmRepository(database.alarmRuleDao())
    val todoRepository = TodoRepository(database.todoDao())
    val alarmScheduler = AlarmScheduler(
        context = application,
        userPreferences = userPreferences,
        courseRepository = courseRepository,
        alarmRepository = alarmRepository,
        todoRepository = todoRepository
    )
    val backupManager = BackupManager(
        context = application,
        userPreferences = userPreferences,
        courseRepository = courseRepository,
        expenseRepository = expenseRepository,
        alarmRepository = alarmRepository,
        todoRepository = todoRepository,
        alarmScheduler = alarmScheduler
    )
}

class UniMateApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.alarmScheduler.createNotificationChannels()
        container.appScope.launch {
            container.alarmScheduler.rescheduleAll()
            WidgetUpdater.refreshAllWidgets(this@UniMateApp)
        }
    }
}
