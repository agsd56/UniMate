package com.unimate.campus.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "courses")
data class CourseEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val dayOfWeek: Int, // 1 = Monday .. 7 = Sunday
    val startSection: Int,
    val endSection: Int,
    val weeksCsv: String,
    val weekDescription: String,
    val teacher: String = "",
    val location: String = "",
    val classGroup: String = "",
    val studentCount: Int? = null,
    val colorIndex: Int = 0,
    val note: String = ""
) {
    val weekList: List<Int>
        get() = weeksCsv.split(',')
            .mapNotNull { it.trim().toIntOrNull() }
            .sorted()

    fun isInWeek(week: Int): Boolean = week in weekList
}

@Entity(tableName = "expenses")
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val type: String, // "EXPENSE" or "INCOME"
    val amountCents: Long,
    val categoryId: String,
    val note: String = "",
    val dateIso: String, // yyyy-MM-dd
    val timestampMillis: Long
) {
    val isExpense: Boolean get() = type == TYPE_EXPENSE

    companion object {
        const val TYPE_EXPENSE = "EXPENSE"
        const val TYPE_INCOME = "INCOME"
    }
}

@Entity(tableName = "alarm_rules")
data class AlarmRuleEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val label: String,
    val hour: Int,
    val minute: Int,
    val repeatDaysCsv: String = "", // e.g. "1,2,3,4,5" or "" for one-shot
    val enabled: Boolean = true,
    val vibrate: Boolean = true,
    val linkedCourseName: String = ""
) {
    val repeatDays: Set<Int>
        get() = repeatDaysCsv.split(',')
            .mapNotNull { it.trim().toIntOrNull() }
            .toSet()
}

@Entity(tableName = "todos")
data class TodoEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val description: String = "",
    val category: String = "作业",
    val priority: Int = 1, // 0=low, 1=medium, 2=high
    val linkedCourseName: String = "",
    val dueDateTimeMillis: Long? = null,
    val reminderEnabled: Boolean = false,
    @ColumnInfo(defaultValue = "1")
    val urgentIntervalHours: Int = 1,
    @ColumnInfo(defaultValue = "1")
    val urgentRepeatCount: Int = 1,
    val isCompleted: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)
