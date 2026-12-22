package com.unimate.campus.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CourseDao {
    @Query("SELECT * FROM courses ORDER BY dayOfWeek ASC, startSection ASC")
    fun observeAll(): Flow<List<CourseEntity>>

    @Query("SELECT * FROM courses ORDER BY dayOfWeek ASC, startSection ASC")
    suspend fun getAllOnce(): List<CourseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(courses: List<CourseEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(course: CourseEntity): Long

    @Update
    suspend fun update(course: CourseEntity)

    @Delete
    suspend fun delete(course: CourseEntity)

    @Query("DELETE FROM courses")
    suspend fun clearAll()

    @Transaction
    suspend fun replaceAll(courses: List<CourseEntity>) {
        clearAll()
        insertAll(courses)
    }
}

@Dao
interface ExpenseDao {
    @Query("SELECT * FROM expenses ORDER BY dateIso DESC, timestampMillis DESC")
    fun observeAll(): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses ORDER BY dateIso DESC, timestampMillis DESC")
    suspend fun getAllOnce(): List<ExpenseEntity>

    @Query("SELECT * FROM expenses WHERE dateIso BETWEEN :startIso AND :endIso ORDER BY dateIso DESC, timestampMillis DESC")
    fun observeByDateRange(startIso: String, endIso: String): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses ORDER BY dateIso DESC, timestampMillis DESC LIMIT 50")
    fun observeRecent(): Flow<List<ExpenseEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(expense: ExpenseEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(expenses: List<ExpenseEntity>)

    @Update
    suspend fun update(expense: ExpenseEntity)

    @Delete
    suspend fun delete(expense: ExpenseEntity)

    @Query("DELETE FROM expenses")
    suspend fun clearAll()

    @Transaction
    suspend fun replaceAll(expenses: List<ExpenseEntity>) {
        clearAll()
        insertAll(expenses)
    }
}

@Dao
interface AlarmRuleDao {
    @Query("SELECT * FROM alarm_rules ORDER BY hour ASC, minute ASC")
    fun observeAll(): Flow<List<AlarmRuleEntity>>

    @Query("SELECT * FROM alarm_rules ORDER BY hour ASC, minute ASC")
    suspend fun getAllOnce(): List<AlarmRuleEntity>

    @Query("SELECT * FROM alarm_rules WHERE id = :id")
    suspend fun getById(id: Long): AlarmRuleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(rule: AlarmRuleEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(rules: List<AlarmRuleEntity>)

    @Update
    suspend fun update(rule: AlarmRuleEntity)

    @Delete
    suspend fun delete(rule: AlarmRuleEntity)

    @Query("DELETE FROM alarm_rules")
    suspend fun clearAll()

    @Transaction
    suspend fun replaceAll(rules: List<AlarmRuleEntity>) {
        clearAll()
        insertAll(rules)
    }
}

@Dao
interface TodoDao {
    @Query("SELECT * FROM todos ORDER BY isCompleted ASC, dueDateTimeMillis IS NULL ASC, dueDateTimeMillis ASC, priority DESC")
    fun observeAll(): Flow<List<TodoEntity>>

    @Query("SELECT * FROM todos ORDER BY isCompleted ASC, dueDateTimeMillis IS NULL ASC, dueDateTimeMillis ASC, priority DESC")
    suspend fun getAllOnce(): List<TodoEntity>

    @Query("SELECT * FROM todos WHERE isCompleted = 0 AND reminderEnabled = 1 AND dueDateTimeMillis IS NOT NULL")
    suspend fun getActiveRemindersOnce(): List<TodoEntity>

    @Query("SELECT * FROM todos WHERE isCompleted = 0 AND priority >= 1 ORDER BY priority DESC, dueDateTimeMillis IS NULL ASC, dueDateTimeMillis ASC")
    suspend fun getPinnedOngoingTodosOnce(): List<TodoEntity>

    @Query("SELECT * FROM todos WHERE isCompleted = 0 AND priority = 2 AND reminderEnabled = 1")
    suspend fun getActiveUrgentTodosOnce(): List<TodoEntity>

    @Query("SELECT * FROM todos WHERE id = :id")
    suspend fun getById(id: Long): TodoEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(todo: TodoEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(todos: List<TodoEntity>)

    @Update
    suspend fun update(todo: TodoEntity)

    @Delete
    suspend fun delete(todo: TodoEntity)

    @Query("UPDATE todos SET isCompleted = :completed WHERE id = :id")
    suspend fun setCompleted(id: Long, completed: Boolean)

    @Query("DELETE FROM todos")
    suspend fun clearAll()

    @Transaction
    suspend fun replaceAll(todos: List<TodoEntity>) {
        clearAll()
        insertAll(todos)
    }
}
