package com.unimate.campus.data.repository

import com.unimate.campus.data.db.AlarmRuleDao
import com.unimate.campus.data.db.AlarmRuleEntity
import com.unimate.campus.data.db.CourseDao
import com.unimate.campus.data.db.CourseEntity
import com.unimate.campus.data.db.ExpenseDao
import com.unimate.campus.data.db.ExpenseEntity
import com.unimate.campus.data.db.TodoDao
import com.unimate.campus.data.db.TodoEntity
import com.unimate.campus.data.prefs.UserPreferences
import com.unimate.campus.domain.expense.PendingExpenseDeleteController
import com.unimate.campus.domain.expense.PendingExpenseDeletion
import com.unimate.campus.domain.parser.ParsedTimetableResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onEach
import java.time.YearMonth

class CourseRepository(
    private val courseDao: CourseDao,
    private val userPreferences: UserPreferences
) {
    val coursesFlow: Flow<List<CourseEntity>> = courseDao.observeAll()

    suspend fun getAllOnce(): List<CourseEntity> = courseDao.getAllOnce()

    suspend fun importParsedTimetable(
        parsed: ParsedTimetableResult,
        replaceExisting: Boolean
    ) {
        val entities = parsed.courses.map { c ->
            CourseEntity(
                name = c.name,
                dayOfWeek = c.dayOfWeek,
                startSection = c.startSection,
                endSection = c.endSection,
                weeksCsv = c.weeks.joinToString(","),
                weekDescription = c.weekDescription,
                teacher = c.teacher,
                location = c.location,
                classGroup = c.classGroup,
                studentCount = c.studentCount,
                colorIndex = c.colorIndex
            )
        }
        if (replaceExisting) {
            courseDao.replaceAll(entities)
        } else {
            courseDao.insertAll(entities)
        }
        userPreferences.updateTimetableMeta(
            semesterName = parsed.semesterName,
            studentName = parsed.studentName,
            remark = parsed.remark
        )
    }

    suspend fun saveCourse(course: CourseEntity): Long {
        return if (course.id == 0L) {
            courseDao.insert(course)
        } else {
            courseDao.update(course)
            course.id
        }
    }

    suspend fun deleteCourse(course: CourseEntity) = courseDao.delete(course)

    suspend fun replaceAllRaw(courses: List<CourseEntity>) = courseDao.replaceAll(courses)
}

class ExpenseRepository(
    private val expenseDao: ExpenseDao,
    appScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
    private val onAfterMutation: () -> Unit = {}
) {
    private val pendingDeleteController = PendingExpenseDeleteController(
        scope = appScope,
        onCommitDelete = { entity ->
            expenseDao.delete(entity)
            onAfterMutation()
        }
    )

    val pendingDeletionFlow: StateFlow<PendingExpenseDeletion?> = pendingDeleteController.pendingDeletion
    val restoreGenerationFlow: StateFlow<Long> = pendingDeleteController.restoreGeneration

    val allExpensesFlow: Flow<List<ExpenseEntity>> = combine(
        expenseDao.observeAll().onEach { list ->
            pendingDeleteController.pruneSyncedCommittedIds(list.mapTo(HashSet()) { it.id })
        },
        pendingDeleteController.hiddenExpenseIds
    ) { items, hiddenIds ->
        if (hiddenIds.isEmpty()) items else items.filter { it.id !in hiddenIds }
    }

    suspend fun getAllOnce(): List<ExpenseEntity> {
        pendingDeleteController.flushPendingDeletesAndAwait()
        return expenseDao.getAllOnce()
    }

    fun observeMonth(yearMonth: YearMonth): Flow<List<ExpenseEntity>> {
        val startIso = yearMonth.atDay(1).toString()
        val endIso = yearMonth.atEndOfMonth().toString()
        return combine(
            expenseDao.observeByDateRange(startIso, endIso),
            pendingDeleteController.hiddenExpenseIds
        ) { items, hiddenIds ->
            if (hiddenIds.isEmpty()) items else items.filter { it.id !in hiddenIds }
        }
    }

    suspend fun saveExpense(expense: ExpenseEntity): Long {
        val savedId = expenseDao.insert(expense)
        pendingDeleteController.onExpenseRestoredOrSaved(savedId)
        return savedId
    }

    suspend fun restoreExpense(expense: ExpenseEntity): Long {
        val restoredId = expenseDao.insert(expense)
        pendingDeleteController.onExpenseRestoredOrSaved(restoredId)
        return restoredId
    }

    fun scheduleDeleteExpense(expense: ExpenseEntity): PendingExpenseDeletion? {
        val scheduled = pendingDeleteController.scheduleDelete(expense)
        if (scheduled != null) {
            onAfterMutation()
        }
        return scheduled
    }

    fun undoPendingDelete(token: Long): Boolean {
        val restored = pendingDeleteController.undo(token)
        if (restored) {
            onAfterMutation()
        }
        return restored
    }

    fun flushPendingDeletes() {
        pendingDeleteController.flushPendingDeletes()
    }

    suspend fun flushPendingDeletesAndAwait() {
        pendingDeleteController.flushPendingDeletesAndAwait()
    }

    suspend fun deleteExpense(expense: ExpenseEntity) = expenseDao.delete(expense)

    suspend fun replaceAll(expenses: List<ExpenseEntity>) {
        pendingDeleteController.cancelAll()
        expenseDao.replaceAll(expenses)
    }
}

class AlarmRepository(private val alarmRuleDao: AlarmRuleDao) {
    val rulesFlow: Flow<List<AlarmRuleEntity>> = alarmRuleDao.observeAll()

    suspend fun getAllOnce(): List<AlarmRuleEntity> = alarmRuleDao.getAllOnce()

    suspend fun getById(id: Long): AlarmRuleEntity? = alarmRuleDao.getById(id)

    suspend fun saveRule(rule: AlarmRuleEntity): Long {
        return if (rule.id == 0L) {
            alarmRuleDao.insert(rule)
        } else {
            alarmRuleDao.update(rule)
            rule.id
        }
    }

    suspend fun deleteRule(rule: AlarmRuleEntity) = alarmRuleDao.delete(rule)

    suspend fun replaceAll(rules: List<AlarmRuleEntity>) = alarmRuleDao.replaceAll(rules)
}

class TodoRepository(private val todoDao: TodoDao) {
    val todosFlow: Flow<List<TodoEntity>> = todoDao.observeAll()

    suspend fun getAllOnce(): List<TodoEntity> = todoDao.getAllOnce()

    suspend fun getById(id: Long): TodoEntity? = todoDao.getById(id)

    suspend fun getActiveRemindersOnce(): List<TodoEntity> = todoDao.getActiveRemindersOnce()

    suspend fun getPinnedOngoingTodosOnce(): List<TodoEntity> = todoDao.getPinnedOngoingTodosOnce()

    suspend fun getActiveUrgentTodosOnce(): List<TodoEntity> = todoDao.getActiveUrgentTodosOnce()

    suspend fun saveTodo(todo: TodoEntity): Long {
        return if (todo.id == 0L) {
            todoDao.insert(todo)
        } else {
            todoDao.update(todo)
            todo.id
        }
    }

    suspend fun deleteTodo(todo: TodoEntity) = todoDao.delete(todo)

    suspend fun setCompleted(id: Long, completed: Boolean) = todoDao.setCompleted(id, completed)

    suspend fun replaceAll(todos: List<TodoEntity>) = todoDao.replaceAll(todos)
}
