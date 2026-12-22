package com.unimate.campus.data.prefs

import com.unimate.campus.domain.model.SectionTime
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

enum class ThemeMode(val label: String) {
    SYSTEM("跟随系统"),
    LIGHT("浅色"),
    DARK("深色")
}

enum class ColorSeed(val label: String) {
    DYNAMIC("动态取色"),
    INDIGO("学院靛蓝"),
    TEAL("青苔翠绿"),
    TERRACOTTA("暖阳琥珀")
}

data class SmartAlarmSettings(
    val enabled: Boolean = true,
    val leadMinutes: Int = 45,
    val onlyMorningClasses: Boolean = true,
    val noClassAlarmEnabled: Boolean = false,
    val noClassWakeHour: Int = 8,
    val noClassWakeMinute: Int = 30,
    val vibrate: Boolean = true,
    val snoozeMinutes: Int = 5,
    val skippedDates: Set<String> = emptySet(),
    val useSystemAlarm: Boolean = false,
    val systemAlarmSkipUi: Boolean = false
)

data class TimetableBackgroundConfig(
    val presetId: String = PRESET_NONE,
    val customImagePath: String = "",
    val scrimAlpha: Float = 0.25f,
    val cardAlpha: Float = 0.90f
) {
    val hasBackground: Boolean
        get() = presetId != PRESET_NONE && (presetId != PRESET_CUSTOM_IMAGE || customImagePath.isNotBlank())

    companion object {
        const val PRESET_NONE = "NONE"
        const val PRESET_SKY_BLUE = "SKY_BLUE"
        const val PRESET_SAKURA = "SAKURA"
        const val PRESET_MINT = "MINT"
        const val PRESET_TWILIGHT = "TWILIGHT"
        const val PRESET_PEACH = "PEACH"
        const val PRESET_CUSTOM_IMAGE = "CUSTOM_IMAGE"
    }
}

data class StudentProfile(
    val name: String = "",
    val studentId: String = "",
    val school: String = "",
    val college: String = "",
    val major: String = "",
    val className: String = "",
    val dormitory: String = "",
    val phone: String = "",
    val motto: String = ""
) {
    val hasAnyInfo: Boolean
        get() = listOf(name, studentId, school, college, major, className, dormitory, phone, motto)
            .any { it.isNotBlank() }

    fun toCopySummary(): String = buildString {
        if (name.isNotBlank()) appendLine("姓名：$name")
        if (studentId.isNotBlank()) appendLine("学号：$studentId")
        if (school.isNotBlank()) appendLine("学校：$school")
        if (college.isNotBlank()) appendLine("学院：$college")
        if (major.isNotBlank()) appendLine("专业：$major")
        if (className.isNotBlank()) appendLine("班级：$className")
        if (dormitory.isNotBlank()) appendLine("宿舍：$dormitory")
        if (phone.isNotBlank()) appendLine("联系：$phone")
        if (motto.isNotBlank()) appendLine("签名：$motto")
    }.trim()
}

data class AppPreferencesState(
    val semesterName: String = defaultSemesterName(),
    val studentName: String = "",
    val studentProfile: StudentProfile = StudentProfile(),
    val semesterRemark: String = "",
    val semesterStartDateIso: String = defaultSemesterMondayIso(),
    val totalWeeks: Int = 20,
    val showNonCurrentWeekCourses: Boolean = true,
    val sectionTimes: List<SectionTime> = SectionTime.DEFAULT_SCHEDULE,
    val monthlyBudgetCents: Long = 0L,
    val smartAlarm: SmartAlarmSettings = SmartAlarmSettings(),
    val timetableBackground: TimetableBackgroundConfig = TimetableBackgroundConfig(),
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val colorSeed: ColorSeed = ColorSeed.INDIGO
) {
    val resolvedProfile: StudentProfile
        get() = if (studentProfile.name.isBlank() && studentName.isNotBlank()) {
            studentProfile.copy(name = studentName)
        } else {
            studentProfile
        }

    val semesterStartDate: LocalDate
        get() = runCatching { LocalDate.parse(semesterStartDateIso) }
            .getOrElse { LocalDate.parse(defaultSemesterMondayIso()) }
}

fun defaultSemesterName(today: LocalDate = LocalDate.now()): String {
    val year = today.year
    return if (today.monthValue >= 8) {
        "$year-${year + 1}-1"
    } else if (today.monthValue >= 2) {
        "${year - 1}-$year-2"
    } else {
        "${year - 1}-$year-1"
    }
}

fun defaultSemesterMondayIso(today: LocalDate = LocalDate.now()): String {
    return today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).toString()
}
