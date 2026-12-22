package com.unimate.campus.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.unimate.campus.domain.model.SectionTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "unimate_prefs")

class UserPreferences(private val context: Context) {

    private object Keys {
        val SEMESTER_NAME = stringPreferencesKey("semester_name")
        val STUDENT_NAME = stringPreferencesKey("student_name")
        val PROFILE_STUDENT_ID = stringPreferencesKey("profile_student_id")
        val PROFILE_SCHOOL = stringPreferencesKey("profile_school")
        val PROFILE_COLLEGE = stringPreferencesKey("profile_college")
        val PROFILE_MAJOR = stringPreferencesKey("profile_major")
        val PROFILE_CLASS_NAME = stringPreferencesKey("profile_class_name")
        val PROFILE_DORMITORY = stringPreferencesKey("profile_dormitory")
        val PROFILE_PHONE = stringPreferencesKey("profile_phone")
        val PROFILE_MOTTO = stringPreferencesKey("profile_motto")
        val SEMESTER_REMARK = stringPreferencesKey("semester_remark")
        val SEMESTER_START_ISO = stringPreferencesKey("semester_start_iso")
        val TOTAL_WEEKS = intPreferencesKey("total_weeks")
        val SHOW_NON_CURRENT_WEEK = booleanPreferencesKey("show_non_current_week")
        val SECTION_TIMES = stringPreferencesKey("section_times")
        val MONTHLY_BUDGET_CENTS = longPreferencesKey("monthly_budget_cents")
        val SMART_ALARM_ENABLED = booleanPreferencesKey("smart_alarm_enabled")
        val SMART_LEAD_MINUTES = intPreferencesKey("smart_lead_minutes")
        val SMART_ONLY_MORNING = booleanPreferencesKey("smart_only_morning")
        val SMART_NO_CLASS_ENABLED = booleanPreferencesKey("smart_no_class_enabled")
        val SMART_NO_CLASS_HOUR = intPreferencesKey("smart_no_class_hour")
        val SMART_NO_CLASS_MINUTE = intPreferencesKey("smart_no_class_minute")
        val SMART_VIBRATE = booleanPreferencesKey("smart_vibrate")
        val SMART_SNOOZE_MINUTES = intPreferencesKey("smart_snooze_minutes")
        val SMART_SKIPPED_DATES = stringPreferencesKey("smart_skipped_dates")
        val SMART_USE_SYSTEM_ALARM = booleanPreferencesKey("smart_use_system_alarm")
        val SMART_SYSTEM_SKIP_UI = booleanPreferencesKey("smart_system_skip_ui")
        val TIMETABLE_BG_PRESET = stringPreferencesKey("timetable_bg_preset")
        val TIMETABLE_BG_PATH = stringPreferencesKey("timetable_bg_path")
        val TIMETABLE_BG_SCRIM = floatPreferencesKey("timetable_bg_scrim")
        val TIMETABLE_CARD_ALPHA = floatPreferencesKey("timetable_card_alpha")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val COLOR_SEED = stringPreferencesKey("color_seed")
    }

    val preferencesFlow: Flow<AppPreferencesState> = context.dataStore.data.map { prefs ->
        val defaultStart = defaultSemesterMondayIso()
        val skipped = prefs[Keys.SMART_SKIPPED_DATES].orEmpty()
            .split(',')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()

        val studentNameValue = prefs[Keys.STUDENT_NAME] ?: ""
        AppPreferencesState(
            semesterName = prefs[Keys.SEMESTER_NAME] ?: defaultSemesterName(),
            studentName = studentNameValue,
            studentProfile = StudentProfile(
                name = studentNameValue,
                studentId = prefs[Keys.PROFILE_STUDENT_ID] ?: "",
                school = prefs[Keys.PROFILE_SCHOOL] ?: "",
                college = prefs[Keys.PROFILE_COLLEGE] ?: "",
                major = prefs[Keys.PROFILE_MAJOR] ?: "",
                className = prefs[Keys.PROFILE_CLASS_NAME] ?: "",
                dormitory = prefs[Keys.PROFILE_DORMITORY] ?: "",
                phone = prefs[Keys.PROFILE_PHONE] ?: "",
                motto = prefs[Keys.PROFILE_MOTTO] ?: ""
            ),
            semesterRemark = prefs[Keys.SEMESTER_REMARK] ?: "",
            semesterStartDateIso = prefs[Keys.SEMESTER_START_ISO] ?: defaultStart,
            totalWeeks = prefs[Keys.TOTAL_WEEKS] ?: 20,
            showNonCurrentWeekCourses = prefs[Keys.SHOW_NON_CURRENT_WEEK] ?: true,
            sectionTimes = SectionTime.deserialize(prefs[Keys.SECTION_TIMES].orEmpty()),
            monthlyBudgetCents = prefs[Keys.MONTHLY_BUDGET_CENTS] ?: 0L,
            smartAlarm = SmartAlarmSettings(
                enabled = prefs[Keys.SMART_ALARM_ENABLED] ?: true,
                leadMinutes = prefs[Keys.SMART_LEAD_MINUTES] ?: 45,
                onlyMorningClasses = prefs[Keys.SMART_ONLY_MORNING] ?: true,
                noClassAlarmEnabled = prefs[Keys.SMART_NO_CLASS_ENABLED] ?: false,
                noClassWakeHour = prefs[Keys.SMART_NO_CLASS_HOUR] ?: 8,
                noClassWakeMinute = prefs[Keys.SMART_NO_CLASS_MINUTE] ?: 30,
                vibrate = prefs[Keys.SMART_VIBRATE] ?: true,
                snoozeMinutes = prefs[Keys.SMART_SNOOZE_MINUTES] ?: 5,
                skippedDates = skipped,
                useSystemAlarm = prefs[Keys.SMART_USE_SYSTEM_ALARM] ?: false,
                systemAlarmSkipUi = prefs[Keys.SMART_SYSTEM_SKIP_UI] ?: false
            ),
            timetableBackground = TimetableBackgroundConfig(
                presetId = prefs[Keys.TIMETABLE_BG_PRESET] ?: TimetableBackgroundConfig.PRESET_NONE,
                customImagePath = prefs[Keys.TIMETABLE_BG_PATH] ?: "",
                scrimAlpha = (prefs[Keys.TIMETABLE_BG_SCRIM] ?: 0.25f).coerceIn(0f, 0.8f),
                cardAlpha = (prefs[Keys.TIMETABLE_CARD_ALPHA] ?: 0.90f).coerceIn(0.55f, 1f)
            ),
            themeMode = runCatching {
                ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name)
            }.getOrDefault(ThemeMode.SYSTEM),
            colorSeed = runCatching {
                ColorSeed.valueOf(prefs[Keys.COLOR_SEED] ?: ColorSeed.INDIGO.name)
            }.getOrDefault(ColorSeed.INDIGO)
        )
    }

    suspend fun updateTimetableMeta(semesterName: String, studentName: String, remark: String) {
        context.dataStore.edit { prefs ->
            if (semesterName.isNotBlank()) prefs[Keys.SEMESTER_NAME] = semesterName
            if (studentName.isNotBlank() && prefs[Keys.STUDENT_NAME].isNullOrBlank()) {
                prefs[Keys.STUDENT_NAME] = studentName.trim()
            }
            prefs[Keys.SEMESTER_REMARK] = remark
        }
    }

    suspend fun updateStudentProfile(profile: StudentProfile) {
        context.dataStore.edit { prefs ->
            prefs[Keys.STUDENT_NAME] = profile.name.trim()
            prefs[Keys.PROFILE_STUDENT_ID] = profile.studentId.trim()
            prefs[Keys.PROFILE_SCHOOL] = profile.school.trim()
            prefs[Keys.PROFILE_COLLEGE] = profile.college.trim()
            prefs[Keys.PROFILE_MAJOR] = profile.major.trim()
            prefs[Keys.PROFILE_CLASS_NAME] = profile.className.trim()
            prefs[Keys.PROFILE_DORMITORY] = profile.dormitory.trim()
            prefs[Keys.PROFILE_PHONE] = profile.phone.trim()
            prefs[Keys.PROFILE_MOTTO] = profile.motto.trim()
        }
    }

    suspend fun setSemesterStartDate(mondayDate: LocalDate) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SEMESTER_START_ISO] = mondayDate.toString()
        }
    }

    suspend fun setTotalWeeks(weeks: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.TOTAL_WEEKS] = weeks.coerceIn(10, 30)
        }
    }

    suspend fun setShowNonCurrentWeekCourses(show: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SHOW_NON_CURRENT_WEEK] = show
        }
    }

    suspend fun setSectionTimes(list: List<SectionTime>) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SECTION_TIMES] = SectionTime.serialize(list)
        }
    }

    suspend fun setMonthlyBudgetCents(cents: Long) {
        context.dataStore.edit { prefs ->
            prefs[Keys.MONTHLY_BUDGET_CENTS] = cents.coerceAtLeast(0L)
        }
    }

    suspend fun updateSmartAlarm(transform: (SmartAlarmSettings) -> SmartAlarmSettings) {
        context.dataStore.edit { prefs ->
            val currentSkipped = prefs[Keys.SMART_SKIPPED_DATES].orEmpty()
                .split(',').map { it.trim() }.filter { it.isNotEmpty() }.toSet()
            val current = SmartAlarmSettings(
                enabled = prefs[Keys.SMART_ALARM_ENABLED] ?: true,
                leadMinutes = prefs[Keys.SMART_LEAD_MINUTES] ?: 45,
                onlyMorningClasses = prefs[Keys.SMART_ONLY_MORNING] ?: true,
                noClassAlarmEnabled = prefs[Keys.SMART_NO_CLASS_ENABLED] ?: false,
                noClassWakeHour = prefs[Keys.SMART_NO_CLASS_HOUR] ?: 8,
                noClassWakeMinute = prefs[Keys.SMART_NO_CLASS_MINUTE] ?: 30,
                vibrate = prefs[Keys.SMART_VIBRATE] ?: true,
                snoozeMinutes = prefs[Keys.SMART_SNOOZE_MINUTES] ?: 5,
                skippedDates = currentSkipped,
                useSystemAlarm = prefs[Keys.SMART_USE_SYSTEM_ALARM] ?: false,
                systemAlarmSkipUi = prefs[Keys.SMART_SYSTEM_SKIP_UI] ?: false
            )
            val updated = transform(current)
            prefs[Keys.SMART_ALARM_ENABLED] = updated.enabled
            prefs[Keys.SMART_LEAD_MINUTES] = updated.leadMinutes
            prefs[Keys.SMART_ONLY_MORNING] = updated.onlyMorningClasses
            prefs[Keys.SMART_NO_CLASS_ENABLED] = updated.noClassAlarmEnabled
            prefs[Keys.SMART_NO_CLASS_HOUR] = updated.noClassWakeHour
            prefs[Keys.SMART_NO_CLASS_MINUTE] = updated.noClassWakeMinute
            prefs[Keys.SMART_VIBRATE] = updated.vibrate
            prefs[Keys.SMART_SNOOZE_MINUTES] = updated.snoozeMinutes
            prefs[Keys.SMART_SKIPPED_DATES] = updated.skippedDates.sorted().joinToString(",")
            prefs[Keys.SMART_USE_SYSTEM_ALARM] = updated.useSystemAlarm
            prefs[Keys.SMART_SYSTEM_SKIP_UI] = updated.systemAlarmSkipUi
        }
    }

    suspend fun toggleSkippedDate(dateIso: String) {
        updateSmartAlarm { s ->
            val next = if (dateIso in s.skippedDates) {
                s.skippedDates - dateIso
            } else {
                s.skippedDates + dateIso
            }
            s.copy(skippedDates = next)
        }
    }

    suspend fun updateTimetableBackground(transform: (TimetableBackgroundConfig) -> TimetableBackgroundConfig) {
        context.dataStore.edit { prefs ->
            val current = TimetableBackgroundConfig(
                presetId = prefs[Keys.TIMETABLE_BG_PRESET] ?: TimetableBackgroundConfig.PRESET_NONE,
                customImagePath = prefs[Keys.TIMETABLE_BG_PATH] ?: "",
                scrimAlpha = prefs[Keys.TIMETABLE_BG_SCRIM] ?: 0.25f,
                cardAlpha = prefs[Keys.TIMETABLE_CARD_ALPHA] ?: 0.90f
            )
            val updated = transform(current)
            prefs[Keys.TIMETABLE_BG_PRESET] = updated.presetId
            prefs[Keys.TIMETABLE_BG_PATH] = updated.customImagePath
            prefs[Keys.TIMETABLE_BG_SCRIM] = updated.scrimAlpha.coerceIn(0f, 0.8f)
            prefs[Keys.TIMETABLE_CARD_ALPHA] = updated.cardAlpha.coerceIn(0.55f, 1f)
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun setColorSeed(seed: ColorSeed) {
        context.dataStore.edit { prefs ->
            prefs[Keys.COLOR_SEED] = seed.name
        }
    }

    suspend fun restoreFullSnapshot(state: AppPreferencesState) {
        context.dataStore.edit { prefs ->
            val profile = state.resolvedProfile
            prefs[Keys.SEMESTER_NAME] = state.semesterName
            prefs[Keys.STUDENT_NAME] = profile.name
            prefs[Keys.PROFILE_STUDENT_ID] = profile.studentId
            prefs[Keys.PROFILE_SCHOOL] = profile.school
            prefs[Keys.PROFILE_COLLEGE] = profile.college
            prefs[Keys.PROFILE_MAJOR] = profile.major
            prefs[Keys.PROFILE_CLASS_NAME] = profile.className
            prefs[Keys.PROFILE_DORMITORY] = profile.dormitory
            prefs[Keys.PROFILE_PHONE] = profile.phone
            prefs[Keys.PROFILE_MOTTO] = profile.motto
            prefs[Keys.SEMESTER_REMARK] = state.semesterRemark
            prefs[Keys.SEMESTER_START_ISO] = state.semesterStartDateIso
            prefs[Keys.TOTAL_WEEKS] = state.totalWeeks.coerceIn(10, 30)
            prefs[Keys.SHOW_NON_CURRENT_WEEK] = state.showNonCurrentWeekCourses
            prefs[Keys.SECTION_TIMES] = SectionTime.serialize(state.sectionTimes)
            prefs[Keys.MONTHLY_BUDGET_CENTS] = state.monthlyBudgetCents.coerceAtLeast(0L)

            prefs[Keys.SMART_ALARM_ENABLED] = state.smartAlarm.enabled
            prefs[Keys.SMART_LEAD_MINUTES] = state.smartAlarm.leadMinutes
            prefs[Keys.SMART_ONLY_MORNING] = state.smartAlarm.onlyMorningClasses
            prefs[Keys.SMART_NO_CLASS_ENABLED] = state.smartAlarm.noClassAlarmEnabled
            prefs[Keys.SMART_NO_CLASS_HOUR] = state.smartAlarm.noClassWakeHour
            prefs[Keys.SMART_NO_CLASS_MINUTE] = state.smartAlarm.noClassWakeMinute
            prefs[Keys.SMART_VIBRATE] = state.smartAlarm.vibrate
            prefs[Keys.SMART_SNOOZE_MINUTES] = state.smartAlarm.snoozeMinutes
            prefs[Keys.SMART_SKIPPED_DATES] = state.smartAlarm.skippedDates.sorted().joinToString(",")
            prefs[Keys.SMART_USE_SYSTEM_ALARM] = state.smartAlarm.useSystemAlarm
            prefs[Keys.SMART_SYSTEM_SKIP_UI] = state.smartAlarm.systemAlarmSkipUi

            val restoredPreset = if (state.timetableBackground.presetId == TimetableBackgroundConfig.PRESET_CUSTOM_IMAGE) {
                TimetableBackgroundConfig.PRESET_NONE
            } else {
                state.timetableBackground.presetId
            }
            prefs[Keys.TIMETABLE_BG_PRESET] = restoredPreset
            prefs[Keys.TIMETABLE_BG_SCRIM] = state.timetableBackground.scrimAlpha.coerceIn(0f, 0.8f)
            prefs[Keys.TIMETABLE_CARD_ALPHA] = state.timetableBackground.cardAlpha.coerceIn(0.55f, 1f)
            prefs[Keys.THEME_MODE] = state.themeMode.name
            prefs[Keys.COLOR_SEED] = state.colorSeed.name
        }
    }
}
