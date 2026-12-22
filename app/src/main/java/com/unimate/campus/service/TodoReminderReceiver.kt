package com.unimate.campus.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.unimate.campus.UniMateApp
import com.unimate.campus.data.db.TodoEntity
import com.unimate.campus.domain.todo.TodoNotificationHelper
import com.unimate.campus.widget.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class TodoReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val todoId = intent.getLongExtra(EXTRA_TODO_ID, 0L)
        val pending = goAsync()
        val app = context.applicationContext as UniMateApp

        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    ACTION_MARK_DONE -> {
                        if (todoId > 0L) {
                            app.container.todoRepository.setCompleted(todoId, true)
                            app.container.alarmScheduler.cancelTodoReminder(todoId)
                            app.container.alarmScheduler.cancelUrgentRepeatReminder(todoId)
                            TodoNotificationHelper.cancelTodoNotifications(context, todoId)
                            app.container.alarmScheduler.syncTodoOngoingNotifications()
                            WidgetUpdater.refreshAllWidgets(context)
                        }
                    }
                    ACTION_FIRE_URGENT_REPEAT -> {
                        val todo = if (todoId > 0L) app.container.todoRepository.getById(todoId) else null
                        if (todo != null && !todo.isCompleted && todo.priority == 2 && todo.reminderEnabled) {
                            TodoNotificationHelper.showTodoAlertNotification(
                                context = context,
                                todo = todo,
                                isUrgentRepeat = true
                            )
                            app.container.alarmScheduler.scheduleUrgentRepeatReminder(todo)
                        } else if (todoId > 0L) {
                            app.container.alarmScheduler.cancelUrgentRepeatReminder(todoId)
                            app.container.alarmScheduler.syncTodoOngoingNotifications()
                        }
                    }
                    else -> {
                        val todo = if (todoId > 0L) app.container.todoRepository.getById(todoId) else null
                        val target = todo ?: TodoEntity(
                            id = todoId,
                            title = intent.getStringExtra(EXTRA_TODO_TITLE) ?: "待办提醒",
                            description = intent.getStringExtra(EXTRA_TODO_DESC).orEmpty(),
                            linkedCourseName = intent.getStringExtra(EXTRA_TODO_COURSE).orEmpty(),
                            priority = 1
                        )
                        if (!target.isCompleted) {
                            TodoNotificationHelper.showTodoAlertNotification(
                                context = context,
                                todo = target,
                                isUrgentRepeat = false
                            )
                        }
                    }
                }
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_FIRE_TODO = "com.unimate.campus.ACTION_FIRE_TODO"
        const val ACTION_FIRE_URGENT_REPEAT = "com.unimate.campus.ACTION_FIRE_URGENT_REPEAT"
        const val ACTION_MARK_DONE = "com.unimate.campus.ACTION_MARK_DONE"
        const val EXTRA_TODO_ID = "todo_id"
        const val EXTRA_TODO_TITLE = "todo_title"
        const val EXTRA_TODO_DESC = "todo_desc"
        const val EXTRA_TODO_COURSE = "todo_course"
    }
}
