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
import com.unimate.campus.data.prefs.defaultSemesterName
import com.unimate.campus.domain.model.SectionTime

data class BackupPayload(
    val schemaVersion: Int = 1,
    val exportedAtMillis: Long,
    val courses: List<CourseEntity>,
    val expenses: List<ExpenseEntity>,
    val alarmRules: List<AlarmRuleEntity>,
    val todos: List<TodoEntity>,
    val preferences: AppPreferencesState
)

object BackupSerializer {

    fun encode(payload: BackupPayload): String {
        val prefs = payload.preferences
        val profile = prefs.resolvedProfile
        val root = linkedMapOf<String, Any?>(
            "schemaVersion" to payload.schemaVersion,
            "exportedAtMillis" to payload.exportedAtMillis,
            "preferences" to linkedMapOf(
                "semesterName" to prefs.semesterName,
                "studentName" to profile.name,
                "studentProfile" to linkedMapOf(
                    "name" to profile.name,
                    "studentId" to profile.studentId,
                    "school" to profile.school,
                    "college" to profile.college,
                    "major" to profile.major,
                    "className" to profile.className,
                    "dormitory" to profile.dormitory,
                    "phone" to profile.phone,
                    "motto" to profile.motto
                ),
                "semesterRemark" to prefs.semesterRemark,
                "semesterStartDateIso" to prefs.semesterStartDateIso,
                "totalWeeks" to prefs.totalWeeks,
                "showNonCurrentWeekCourses" to prefs.showNonCurrentWeekCourses,
                "sectionTimesSerialized" to SectionTime.serialize(prefs.sectionTimes),
                "monthlyBudgetCents" to prefs.monthlyBudgetCents,
                "themeMode" to prefs.themeMode.name,
                "colorSeed" to prefs.colorSeed.name,
                "smartAlarm" to linkedMapOf(
                    "enabled" to prefs.smartAlarm.enabled,
                    "leadMinutes" to prefs.smartAlarm.leadMinutes,
                    "onlyMorningClasses" to prefs.smartAlarm.onlyMorningClasses,
                    "noClassAlarmEnabled" to prefs.smartAlarm.noClassAlarmEnabled,
                    "noClassWakeHour" to prefs.smartAlarm.noClassWakeHour,
                    "noClassWakeMinute" to prefs.smartAlarm.noClassWakeMinute,
                    "vibrate" to prefs.smartAlarm.vibrate,
                    "snoozeMinutes" to prefs.smartAlarm.snoozeMinutes,
                    "skippedDates" to prefs.smartAlarm.skippedDates.sorted(),
                    "useSystemAlarm" to prefs.smartAlarm.useSystemAlarm,
                    "systemAlarmSkipUi" to prefs.smartAlarm.systemAlarmSkipUi
                ),
                "timetableBackground" to linkedMapOf(
                    "presetId" to prefs.timetableBackground.presetId,
                    "scrimAlpha" to prefs.timetableBackground.scrimAlpha.toDouble(),
                    "cardAlpha" to prefs.timetableBackground.cardAlpha.toDouble()
                )
            ),
            "courses" to payload.courses.map { c ->
                linkedMapOf(
                    "name" to c.name,
                    "dayOfWeek" to c.dayOfWeek,
                    "startSection" to c.startSection,
                    "endSection" to c.endSection,
                    "weeksCsv" to c.weeksCsv,
                    "weekDescription" to c.weekDescription,
                    "teacher" to c.teacher,
                    "location" to c.location,
                    "classGroup" to c.classGroup,
                    "studentCount" to c.studentCount,
                    "colorIndex" to c.colorIndex,
                    "note" to c.note
                )
            },
            "expenses" to payload.expenses.map { e ->
                linkedMapOf(
                    "type" to e.type,
                    "amountCents" to e.amountCents,
                    "categoryId" to e.categoryId,
                    "note" to e.note,
                    "dateIso" to e.dateIso,
                    "timestampMillis" to e.timestampMillis
                )
            },
            "alarmRules" to payload.alarmRules.map { a ->
                linkedMapOf(
                    "label" to a.label,
                    "hour" to a.hour,
                    "minute" to a.minute,
                    "repeatDaysCsv" to a.repeatDaysCsv,
                    "enabled" to a.enabled,
                    "vibrate" to a.vibrate,
                    "linkedCourseName" to a.linkedCourseName
                )
            },
            "todos" to payload.todos.map { t ->
                linkedMapOf(
                    "title" to t.title,
                    "description" to t.description,
                    "category" to t.category,
                    "priority" to t.priority,
                    "linkedCourseName" to t.linkedCourseName,
                    "dueDateTimeMillis" to t.dueDateTimeMillis,
                    "reminderEnabled" to t.reminderEnabled,
                    "urgentIntervalHours" to t.urgentIntervalHours,
                    "urgentRepeatCount" to t.urgentRepeatCount,
                    "isCompleted" to t.isCompleted,
                    "createdAtMillis" to t.createdAtMillis
                )
            }
        )
        return SimpleJson.encode(root)
    }

    fun decode(json: String): BackupPayload {
        val root = SimpleJson.parseObject(json)
        val schemaVersion = (root["schemaVersion"] as? Number)?.toInt()
            ?: throw IllegalArgumentException("无效的校园助手备份文件（缺少 schemaVersion）")
        val exportedAtMillis = (root["exportedAtMillis"] as? Number)?.toLong() ?: 0L

        val prefsMap = asMap(root["preferences"])
        val profileMap = asMap(prefsMap["studentProfile"])
        val smartMap = asMap(prefsMap["smartAlarm"])
        val bgMap = asMap(prefsMap["timetableBackground"])

        val legacyStudentName = prefsMap.str("studentName", "")
        val decodedProfile = StudentProfile(
            name = profileMap.str("name", legacyStudentName).ifBlank { legacyStudentName },
            studentId = profileMap.str("studentId", ""),
            school = profileMap.str("school", ""),
            college = profileMap.str("college", ""),
            major = profileMap.str("major", ""),
            className = profileMap.str("className", ""),
            dormitory = profileMap.str("dormitory", ""),
            phone = profileMap.str("phone", ""),
            motto = profileMap.str("motto", "")
        )

        val skippedDates = asList(smartMap["skippedDates"])
            .mapNotNull { it?.toString()?.trim() }
            .filter { it.isNotEmpty() }
            .toSet()

        val preferences = AppPreferencesState(
            semesterName = prefsMap.str("semesterName", defaultSemesterName()),
            studentName = decodedProfile.name,
            studentProfile = decodedProfile,
            semesterRemark = prefsMap.str("semesterRemark", ""),
            semesterStartDateIso = prefsMap.str("semesterStartDateIso", AppPreferencesState().semesterStartDateIso),
            totalWeeks = prefsMap.int("totalWeeks", 20),
            showNonCurrentWeekCourses = prefsMap.bool("showNonCurrentWeekCourses", true),
            sectionTimes = SectionTime.deserialize(prefsMap.str("sectionTimesSerialized", "")),
            monthlyBudgetCents = prefsMap.long("monthlyBudgetCents", 0L),
            smartAlarm = SmartAlarmSettings(
                enabled = smartMap.bool("enabled", true),
                leadMinutes = smartMap.int("leadMinutes", 45),
                onlyMorningClasses = smartMap.bool("onlyMorningClasses", true),
                noClassAlarmEnabled = smartMap.bool("noClassAlarmEnabled", false),
                noClassWakeHour = smartMap.int("noClassWakeHour", 8),
                noClassWakeMinute = smartMap.int("noClassWakeMinute", 30),
                vibrate = smartMap.bool("vibrate", true),
                snoozeMinutes = smartMap.int("snoozeMinutes", 5),
                skippedDates = skippedDates,
                useSystemAlarm = smartMap.bool("useSystemAlarm", false),
                systemAlarmSkipUi = smartMap.bool("systemAlarmSkipUi", false)
            ),
            timetableBackground = TimetableBackgroundConfig(
                presetId = bgMap.str("presetId", TimetableBackgroundConfig.PRESET_NONE),
                customImagePath = "",
                scrimAlpha = bgMap.float("scrimAlpha", 0.25f),
                cardAlpha = bgMap.float("cardAlpha", 0.90f)
            ),
            themeMode = runCatching {
                ThemeMode.valueOf(prefsMap.str("themeMode", ThemeMode.SYSTEM.name))
            }.getOrDefault(ThemeMode.SYSTEM),
            colorSeed = runCatching {
                ColorSeed.valueOf(prefsMap.str("colorSeed", ColorSeed.INDIGO.name))
            }.getOrDefault(ColorSeed.INDIGO)
        )

        val courses = asList(root["courses"]).mapNotNull { item ->
            val m = item as? Map<*, *> ?: return@mapNotNull null
            CourseEntity(
                name = m.str("name", ""),
                dayOfWeek = m.int("dayOfWeek", 1),
                startSection = m.int("startSection", 1),
                endSection = m.int("endSection", 2),
                weeksCsv = m.str("weeksCsv", ""),
                weekDescription = m.str("weekDescription", ""),
                teacher = m.str("teacher", ""),
                location = m.str("location", ""),
                classGroup = m.str("classGroup", ""),
                studentCount = (m["studentCount"] as? Number)?.toInt(),
                colorIndex = m.int("colorIndex", 0),
                note = m.str("note", "")
            )
        }

        val expenses = asList(root["expenses"]).mapNotNull { item ->
            val m = item as? Map<*, *> ?: return@mapNotNull null
            ExpenseEntity(
                type = m.str("type", ExpenseEntity.TYPE_EXPENSE),
                amountCents = m.long("amountCents", 0L),
                categoryId = m.str("categoryId", "other_exp"),
                note = m.str("note", ""),
                dateIso = m.str("dateIso", ""),
                timestampMillis = m.long("timestampMillis", System.currentTimeMillis())
            )
        }

        val alarmRules = asList(root["alarmRules"]).mapNotNull { item ->
            val m = item as? Map<*, *> ?: return@mapNotNull null
            AlarmRuleEntity(
                label = m.str("label", "闹钟"),
                hour = m.int("hour", 7),
                minute = m.int("minute", 30),
                repeatDaysCsv = m.str("repeatDaysCsv", ""),
                enabled = m.bool("enabled", true),
                vibrate = m.bool("vibrate", true),
                linkedCourseName = m.str("linkedCourseName", "")
            )
        }

        val todos = asList(root["todos"]).mapNotNull { item ->
            val m = item as? Map<*, *> ?: return@mapNotNull null
            TodoEntity(
                title = m.str("title", ""),
                description = m.str("description", ""),
                category = m.str("category", "作业"),
                priority = m.int("priority", 1),
                linkedCourseName = m.str("linkedCourseName", ""),
                dueDateTimeMillis = (m["dueDateTimeMillis"] as? Number)?.toLong(),
                reminderEnabled = m.bool("reminderEnabled", false),
                urgentIntervalHours = m.int("urgentIntervalHours", 1),
                urgentRepeatCount = m.int("urgentRepeatCount", 1),
                isCompleted = m.bool("isCompleted", false),
                createdAtMillis = m.long("createdAtMillis", System.currentTimeMillis())
            )
        }

        return BackupPayload(
            schemaVersion = schemaVersion,
            exportedAtMillis = exportedAtMillis,
            courses = courses,
            expenses = expenses,
            alarmRules = alarmRules,
            todos = todos,
            preferences = preferences
        )
    }

    @Suppress("UNCHECKED_CAST")
    private fun asMap(raw: Any?): Map<String, Any?> = raw as? Map<String, Any?> ?: emptyMap()

    private fun asList(raw: Any?): List<Any?> = raw as? List<Any?> ?: emptyList()

    private fun Map<*, *>.str(key: String, default: String): String =
        (this[key] as? String) ?: default

    private fun Map<*, *>.int(key: String, default: Int): Int =
        (this[key] as? Number)?.toInt() ?: default

    private fun Map<*, *>.long(key: String, default: Long): Long =
        (this[key] as? Number)?.toLong() ?: default

    private fun Map<*, *>.float(key: String, default: Float): Float =
        (this[key] as? Number)?.toFloat() ?: default

    private fun Map<*, *>.bool(key: String, default: Boolean): Boolean =
        (this[key] as? Boolean) ?: default
}
