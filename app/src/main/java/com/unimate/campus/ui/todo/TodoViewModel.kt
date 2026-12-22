package com.unimate.campus.ui.todo

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.unimate.campus.data.db.TodoEntity
import com.unimate.campus.data.repository.CourseRepository
import com.unimate.campus.data.repository.TodoRepository
import com.unimate.campus.domain.alarm.AlarmScheduler
import com.unimate.campus.domain.todo.TodoNotificationHelper
import com.unimate.campus.widget.WidgetUpdater
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

enum class TodoFilter(val label: String) {
    ALL("全部"),
    TODAY("今日"),
    UPCOMING("即将到期"),
    COMPLETED("已完成")
}

object TodoCategories {
    val ALL = listOf("全部", "作业", "考试", "实验", "生活", "其他")
    val EDITABLE = listOf("作业", "考试", "实验", "生活", "其他")
}

data class TodoUiState(
    val filter: TodoFilter = TodoFilter.ALL,
    val selectedCategory: String = "全部",
    val overdueTodos: List<TodoEntity> = emptyList(),
    val activeTodos: List<TodoEntity> = emptyList(),
    val completedTodos: List<TodoEntity> = emptyList(),
    val courseNames: List<String> = emptyList()
)

class TodoViewModel(
    private val application: Application,
    private val todoRepository: TodoRepository,
    private val courseRepository: CourseRepository,
    private val alarmScheduler: AlarmScheduler
) : ViewModel() {

    private val filterFlow = MutableStateFlow(TodoFilter.ALL)
    private val categoryFlow = MutableStateFlow("全部")

    val uiState: StateFlow<TodoUiState> = combine(
        todoRepository.todosFlow,
        courseRepository.coursesFlow,
        filterFlow,
        categoryFlow
    ) { todos, courses, filter, category ->
        val nowMillis = System.currentTimeMillis()
        val today = LocalDate.now()
        val zone = ZoneId.systemDefault()

        val catFiltered = if (category == "全部") {
            todos
        } else {
            todos.filter { it.category == category }
        }

        val filtered = when (filter) {
            TodoFilter.ALL -> catFiltered
            TodoFilter.TODAY -> catFiltered.filter { todo ->
                val due = todo.dueDateTimeMillis ?: return@filter false
                val dueDate = Instant.ofEpochMilli(due).atZone(zone).toLocalDate()
                dueDate == today
            }
            TodoFilter.UPCOMING -> catFiltered.filter { !it.isCompleted && it.dueDateTimeMillis != null }
            TodoFilter.COMPLETED -> catFiltered.filter { it.isCompleted }
        }

        val overdue = filtered.filter {
            !it.isCompleted && it.dueDateTimeMillis != null && it.dueDateTimeMillis < nowMillis
        }
        val active = filtered.filter {
            !it.isCompleted && (it.dueDateTimeMillis == null || it.dueDateTimeMillis >= nowMillis)
        }
        val completed = filtered.filter { it.isCompleted }

        TodoUiState(
            filter = filter,
            selectedCategory = category,
            overdueTodos = overdue,
            activeTodos = active,
            completedTodos = completed,
            courseNames = courses.map { it.name }.distinct().sorted()
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TodoUiState()
    )

    fun setFilter(filter: TodoFilter) {
        filterFlow.value = filter
    }

    fun setCategory(category: String) {
        categoryFlow.value = category
    }

    fun saveTodo(todo: TodoEntity) {
        viewModelScope.launch {
            val id = todoRepository.saveTodo(todo)
            val saved = todo.copy(id = id)
            syncRemindersForTodo(saved)
            alarmScheduler.syncTodoOngoingNotifications()
            WidgetUpdater.refreshAllWidgets(application)
        }
    }

    fun toggleComplete(todo: TodoEntity) {
        viewModelScope.launch {
            val nextCompleted = !todo.isCompleted
            todoRepository.setCompleted(todo.id, nextCompleted)
            val updated = todo.copy(isCompleted = nextCompleted)
            if (nextCompleted) {
                alarmScheduler.cancelTodoReminder(todo.id)
                alarmScheduler.cancelUrgentRepeatReminder(todo.id)
                TodoNotificationHelper.cancelTodoNotifications(application, todo.id)
            } else {
                syncRemindersForTodo(updated)
            }
            alarmScheduler.syncTodoOngoingNotifications()
            WidgetUpdater.refreshAllWidgets(application)
        }
    }

    fun deleteTodo(todo: TodoEntity) {
        viewModelScope.launch {
            alarmScheduler.cancelTodoReminder(todo.id)
            alarmScheduler.cancelUrgentRepeatReminder(todo.id)
            TodoNotificationHelper.cancelTodoNotifications(application, todo.id)
            todoRepository.deleteTodo(todo)
            alarmScheduler.syncTodoOngoingNotifications()
            WidgetUpdater.refreshAllWidgets(application)
        }
    }

    private fun syncRemindersForTodo(todo: TodoEntity) {
        if (!todo.isCompleted && todo.reminderEnabled && todo.dueDateTimeMillis != null) {
            alarmScheduler.scheduleTodoReminder(todo)
        } else {
            alarmScheduler.cancelTodoReminder(todo.id)
        }

        if (!todo.isCompleted && todo.priority == 2 && todo.reminderEnabled) {
            alarmScheduler.scheduleUrgentRepeatReminder(todo)
        } else {
            alarmScheduler.cancelUrgentRepeatReminder(todo.id)
        }
    }
}
