package com.unimate.campus.domain.backup

import com.unimate.campus.data.db.AlarmRuleEntity
import com.unimate.campus.data.db.CourseEntity
import com.unimate.campus.data.db.ExpenseEntity
import com.unimate.campus.data.db.TodoEntity
import com.unimate.campus.data.prefs.AppPreferencesState
import com.unimate.campus.data.prefs.ColorSeed
import com.unimate.campus.data.prefs.SmartAlarmSettings
import com.unimate.campus.data.prefs.StudentProfile
import com.unimate.campus.data.prefs.ThemeMode
import com.unimate.campus.data.prefs.TimetableBackgroundConfig
import org.junit.Assert.assertEquals
import org.junit.Test

class BackupSerializerTest {

    @Test
    fun roundTripEncodesAndDecodesFullBackupPayload() {
        val original = BackupPayload(
            schemaVersion = 1,
            exportedAtMillis = 1797420000000L,
            courses = listOf(
                CourseEntity(
                    name = "高等数学",
                    dayOfWeek = 1,
                    startSection = 5,
                    endSection = 6,
                    weeksCsv = "6,7,8",
                    weekDescription = "6-8周",
                    teacher = "王老师",
                    location = "A101",
                    classGroup = "计科1班",
                    studentCount = 60,
                    colorIndex = 3
                )
            ),
            expenses = listOf(
                ExpenseEntity(
                    type = ExpenseEntity.TYPE_INCOME,
                    amountCents = 1500_00L,
                    categoryId = "allowance",
                    note = "十二月\"生活费\"\\备注",
                    dateIso = "2026-12-01",
                    timestampMillis = 1796100000000L
                )
            ),
            alarmRules = listOf(
                AlarmRuleEntity(
                    label = "早读",
                    hour = 7,
                    minute = 15,
                    repeatDaysCsv = "1,3,5",
                    enabled = true,
                    vibrate = false,
                    linkedCourseName = "大学英语"
                )
            ),
            todos = listOf(
                TodoEntity(
                    title = "提交实验报告",
                    description = "PDF 格式",
                    category = "实验",
                    priority = 2,
                    linkedCourseName = "大学物理",
                    dueDateTimeMillis = 1797500000000L,
                    reminderEnabled = true,
                    urgentIntervalHours = 2,
                    urgentRepeatCount = 3,
                    isCompleted = false,
                    createdAtMillis = 1797400000000L
                )
            ),
            preferences = AppPreferencesState(
                semesterName = "2026-2027-1",
                studentName = "示例同学",
                studentProfile = StudentProfile(
                    name = "示例同学",
                    studentId = "2025000001",
                    school = "示例大学",
                    college = "计算机学院",
                    major = "软件工程",
                    className = "软件1班",
                    dormitory = "1栋201",
                    phone = "13000000000",
                    motto = "保持专注"
                ),
                semesterStartDateIso = "2026-09-07",
                monthlyBudgetCents = 0L,
                smartAlarm = SmartAlarmSettings(
                    enabled = true,
                    leadMinutes = 45,
                    useSystemAlarm = true,
                    skippedDates = setOf("2026-12-20")
                ),
                timetableBackground = TimetableBackgroundConfig(
                    presetId = TimetableBackgroundConfig.PRESET_SKY_BLUE,
                    scrimAlpha = 0.35f,
                    cardAlpha = 0.85f
                ),
                themeMode = ThemeMode.DARK,
                colorSeed = ColorSeed.TEAL
            )
        )

        val json = BackupSerializer.encode(original)
        val decoded = BackupSerializer.decode(json)

        assertEquals(original.exportedAtMillis, decoded.exportedAtMillis)
        assertEquals(1, decoded.courses.size)
        assertEquals("高等数学", decoded.courses[0].name)
        assertEquals(60, decoded.courses[0].studentCount)

        assertEquals(1, decoded.expenses.size)
        assertEquals(1500_00L, decoded.expenses[0].amountCents)
        assertEquals("十二月\"生活费\"\\备注", decoded.expenses[0].note)

        assertEquals(1, decoded.alarmRules.size)
        assertEquals("1,3,5", decoded.alarmRules[0].repeatDaysCsv)

        assertEquals(1, decoded.todos.size)
        assertEquals(2, decoded.todos[0].priority)
        assertEquals(2, decoded.todos[0].urgentIntervalHours)
        assertEquals(3, decoded.todos[0].urgentRepeatCount)

        assertEquals("示例同学", decoded.preferences.studentName)
        assertEquals("2025000001", decoded.preferences.resolvedProfile.studentId)
        assertEquals("示例大学", decoded.preferences.resolvedProfile.school)
        assertEquals("计算机学院", decoded.preferences.resolvedProfile.college)
        assertEquals("软件工程", decoded.preferences.resolvedProfile.major)
        assertEquals("软件1班", decoded.preferences.resolvedProfile.className)
        assertEquals("1栋201", decoded.preferences.resolvedProfile.dormitory)
        assertEquals("13000000000", decoded.preferences.resolvedProfile.phone)
        assertEquals("保持专注", decoded.preferences.resolvedProfile.motto)
        assertEquals(0L, decoded.preferences.monthlyBudgetCents)
        assertEquals(true, decoded.preferences.smartAlarm.useSystemAlarm)
        assertEquals(setOf("2026-12-20"), decoded.preferences.smartAlarm.skippedDates)
        assertEquals(TimetableBackgroundConfig.PRESET_SKY_BLUE, decoded.preferences.timetableBackground.presetId)
        assertEquals(ThemeMode.DARK, decoded.preferences.themeMode)
        assertEquals(ColorSeed.TEAL, decoded.preferences.colorSeed)
    }

    @Test
    fun decodesMinimalBackupWithEmptyProfileDefaults() {
        val legacyJson = """
            {
              "schemaVersion": 1,
              "exportedAtMillis": 1797420000000,
              "preferences": {
                "semesterName": "2026-2027-1",
                "themeMode": "LIGHT",
                "colorSeed": "INDIGO"
              },
              "courses": [],
              "expenses": [],
              "alarmRules": [],
              "todos": []
            }
        """.trimIndent()

        val decoded = BackupSerializer.decode(legacyJson)
        assertEquals(StudentProfile(), decoded.preferences.resolvedProfile)
        assertEquals(ThemeMode.LIGHT, decoded.preferences.themeMode)
    }
}
