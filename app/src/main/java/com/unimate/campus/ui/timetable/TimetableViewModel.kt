package com.unimate.campus.ui.timetable

import android.app.Application
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.unimate.campus.data.db.CourseEntity
import com.unimate.campus.data.prefs.AppPreferencesState
import com.unimate.campus.data.prefs.TimetableBackgroundConfig
import com.unimate.campus.data.prefs.UserPreferences
import com.unimate.campus.data.prefs.defaultSemesterName
import com.unimate.campus.data.repository.CourseRepository
import com.unimate.campus.domain.alarm.AlarmScheduler
import com.unimate.campus.domain.alarm.NextSmartAlarmTrigger
import com.unimate.campus.domain.alarm.SmartAlarmCalculator
import com.unimate.campus.domain.export.TimetableImageExporter
import com.unimate.campus.domain.model.SectionTime
import com.unimate.campus.domain.parser.ParsedTimetableResult
import com.unimate.campus.domain.parser.TimetableFileParser
import com.unimate.campus.widget.WidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.TemporalAdjusters

data class TimetableUiState(
    val selectedWeek: Int = 1,
    val currentActualWeek: Int = 1,
    val totalWeeks: Int = 20,
    val semesterName: String = defaultSemesterName(),
    val studentName: String = "",
    val semesterRemark: String = "",
    val semesterStartDate: LocalDate = LocalDate.now(),
    val showNonCurrentWeek: Boolean = true,
    val sectionTimes: List<SectionTime> = SectionTime.DEFAULT_SCHEDULE,
    val backgroundConfig: TimetableBackgroundConfig = TimetableBackgroundConfig(),
    val courses: List<CourseEntity> = emptyList(),
    val todayNextCourse: CourseEntity? = null,
    val nextSmartAlarm: NextSmartAlarmTrigger? = null,
    val pendingImportPreview: ParsedTimetableResult? = null,
    val pendingImportSourceLabel: String = "",
    val importErrorMessage: String? = null,
    val statusMessage: String? = null
)

class TimetableViewModel(
    private val application: Application,
    private val courseRepository: CourseRepository,
    private val userPreferences: UserPreferences,
    private val alarmScheduler: AlarmScheduler
) : ViewModel() {

    private val selectedWeekOverride = MutableStateFlow<Int?>(null)
    private val importPreviewState = MutableStateFlow<Pair<String, ParsedTimetableResult>?>(null)
    private val importErrorState = MutableStateFlow<String?>(null)
    private val statusMessageState = MutableStateFlow<String?>(null)

    val uiState: StateFlow<TimetableUiState> = combine(
        courseRepository.coursesFlow,
        userPreferences.preferencesFlow,
        selectedWeekOverride,
        importPreviewState,
        importErrorState,
        statusMessageState
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val courses = values[0] as List<CourseEntity>
        val prefs = values[1] as AppPreferencesState
        val weekOverride = values[2] as Int?
        @Suppress("UNCHECKED_CAST")
        val preview = values[3] as Pair<String, ParsedTimetableResult>?
        val importErr = values[4] as String?
        val statusMsg = values[5] as String?

        val now = LocalDateTime.now()
        val today = now.toLocalDate()
        val actualWeek = SmartAlarmCalculator.weekNumberForDate(prefs.semesterStartDate, today)
        val clampedActual = actualWeek.coerceIn(1, prefs.totalWeeks)
        val displayWeek = (weekOverride ?: clampedActual).coerceIn(1, prefs.totalWeeks)

        val todayCourses = if (actualWeek in 1..prefs.totalWeeks) {
            courses.filter { it.dayOfWeek == today.dayOfWeek.value && it.isInWeek(actualWeek) }
                .sortedWith(
                    compareBy<CourseEntity>(
                        {
                            SectionTime.resolveCourseStart(it.startSection, prefs.sectionTimes)
                                ?: LocalTime.MAX
                        },
                        { it.startSection }
                    )
                )
        } else {
            emptyList()
        }
        val nextToday = todayCourses.firstOrNull { course ->
            val end = SectionTime.resolveCourseEnd(course.endSection, prefs.sectionTimes)
                ?: LocalTime.of(23, 59)
            end.isAfter(now.toLocalTime())
        } ?: todayCourses.firstOrNull()

        val nextAlarm = if (prefs.smartAlarm.enabled) {
            val plans = SmartAlarmCalculator.computeSevenDayPlans(
                today = today,
                semesterStartDate = prefs.semesterStartDate,
                totalWeeks = prefs.totalWeeks,
                courses = courses,
                sectionTimes = prefs.sectionTimes,
                settings = prefs.smartAlarm
            )
            SmartAlarmCalculator.findNextTrigger(plans, now)
        } else {
            null
        }

        TimetableUiState(
            selectedWeek = displayWeek,
            currentActualWeek = actualWeek,
            totalWeeks = prefs.totalWeeks,
            semesterName = prefs.semesterName,
            studentName = prefs.studentName,
            semesterRemark = prefs.semesterRemark,
            semesterStartDate = prefs.semesterStartDate,
            showNonCurrentWeek = prefs.showNonCurrentWeekCourses,
            sectionTimes = prefs.sectionTimes,
            backgroundConfig = prefs.timetableBackground,
            courses = courses,
            todayNextCourse = nextToday,
            nextSmartAlarm = nextAlarm,
            pendingImportPreview = preview?.second,
            pendingImportSourceLabel = preview?.first.orEmpty(),
            importErrorMessage = importErr,
            statusMessage = statusMsg
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TimetableUiState()
    )

    fun selectWeek(week: Int) {
        selectedWeekOverride.value = week
    }

    fun jumpToActualWeek() {
        selectedWeekOverride.value = null
    }

    fun setShowNonCurrentWeek(show: Boolean) {
        viewModelScope.launch {
            userPreferences.setShowNonCurrentWeekCourses(show)
        }
    }

    fun calibrateCurrentWeek(currentWeekNumber: Int) {
        viewModelScope.launch {
            val todayMonday = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            val startMonday = todayMonday.minusWeeks((currentWeekNumber - 1).toLong())
            userPreferences.setSemesterStartDate(startMonday)
            selectedWeekOverride.value = currentWeekNumber
            alarmScheduler.rescheduleAll()
            WidgetUpdater.refreshAllWidgets(application)
            statusMessageState.value = "已将本周校准为第 $currentWeekNumber 周"
        }
    }

    fun setSemesterStartDate(date: LocalDate) {
        viewModelScope.launch {
            val monday = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            userPreferences.setSemesterStartDate(monday)
            selectedWeekOverride.value = null
            alarmScheduler.rescheduleAll()
            WidgetUpdater.refreshAllWidgets(application)
            statusMessageState.value = "开学第一周周一已设为 $monday"
        }
    }

    fun updateSectionTimes(list: List<SectionTime>) {
        viewModelScope.launch {
            userPreferences.setSectionTimes(list)
            alarmScheduler.rescheduleAll()
            WidgetUpdater.refreshAllWidgets(application)
            statusMessageState.value = "作息时间已更新，智能闹钟与小组件已同步"
        }
    }

    fun resetDefaultSectionTimes() {
        updateSectionTimes(SectionTime.DEFAULT_SCHEDULE)
    }

    fun parseUriForImport(uri: Uri) {
        viewModelScope.launch {
            importErrorState.value = null
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val bytes = application.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: throw IllegalStateException("无法读取所选文件")
                    TimetableFileParser.parse(bytes)
                }
            }
            result.onSuccess { parsed ->
                if (parsed.courses.isEmpty()) {
                    importErrorState.value = "文件中未解析出任何课程，请确认选择了正确的课表文件"
                } else {
                    importPreviewState.value = "所选课表文件" to parsed
                }
            }.onFailure { err ->
                importErrorState.value = err.message ?: "课表解析失败"
            }
        }
    }

    fun confirmImport(replaceExisting: Boolean, syncSmartAlarm: Boolean) {
        val parsed = importPreviewState.value?.second ?: return
        viewModelScope.launch {
            courseRepository.importParsedTimetable(parsed, replaceExisting = replaceExisting)
            if (syncSmartAlarm) {
                userPreferences.updateSmartAlarm { it.copy(enabled = true) }
            }
            alarmScheduler.rescheduleAll()
            WidgetUpdater.refreshAllWidgets(application)
            importPreviewState.value = null
            statusMessageState.value = "已导入 ${parsed.courses.size} 节课程"
        }
    }

    fun dismissImportPreview() {
        importPreviewState.value = null
    }

    fun clearImportError() {
        importErrorState.value = null
    }

    fun clearStatusMessage() {
        statusMessageState.value = null
    }

    fun saveCourse(course: CourseEntity) {
        viewModelScope.launch {
            courseRepository.saveCourse(course)
            alarmScheduler.rescheduleAll()
            WidgetUpdater.refreshAllWidgets(application)
            statusMessageState.value = if (course.id == 0L) "已添加课程「${course.name}」" else "已更新课程「${course.name}」"
        }
    }

    fun deleteCourse(course: CourseEntity) {
        viewModelScope.launch {
            courseRepository.deleteCourse(course)
            alarmScheduler.rescheduleAll()
            WidgetUpdater.refreshAllWidgets(application)
            statusMessageState.value = "已删除课程「${course.name}」"
        }
    }

    fun saveCustomBackgroundImage(uri: Uri) {
        viewModelScope.launch {
            val savedPath = withContext(Dispatchers.IO) {
                runCatching {
                    val bytes = application.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: throw IllegalStateException("无法读取所选图片")
                    application.filesDir.listFiles()?.forEach { f ->
                        if (f.name.startsWith("timetable_bg_")) f.delete()
                    }
                    val target = File(application.filesDir, "timetable_bg_${System.currentTimeMillis()}.img")
                    target.writeBytes(bytes)
                    target.absolutePath
                }
            }
            savedPath.onSuccess { path ->
                userPreferences.updateTimetableBackground {
                    it.copy(
                        presetId = TimetableBackgroundConfig.PRESET_CUSTOM_IMAGE,
                        customImagePath = path
                    )
                }
                statusMessageState.value = "课表背景图片已更新"
            }.onFailure { err ->
                statusMessageState.value = err.message ?: "背景图片读取失败"
            }
        }
    }

    fun selectPresetBackground(presetId: String) {
        viewModelScope.launch {
            userPreferences.updateTimetableBackground {
                it.copy(presetId = presetId)
            }
        }
    }

    fun setBackgroundScrimAlpha(alpha: Float) {
        viewModelScope.launch {
            userPreferences.updateTimetableBackground {
                it.copy(scrimAlpha = alpha)
            }
        }
    }

    fun setCourseCardAlpha(alpha: Float) {
        viewModelScope.launch {
            userPreferences.updateTimetableBackground {
                it.copy(cardAlpha = alpha)
            }
        }
    }

    fun clearCustomBackground() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                application.filesDir.listFiles()?.forEach { f ->
                    if (f.name.startsWith("timetable_bg_")) f.delete()
                }
            }
            userPreferences.updateTimetableBackground {
                TimetableBackgroundConfig()
            }
            statusMessageState.value = "已恢复默认纯色课表背景"
        }
    }

    fun exportTimetablePngToUri(uri: Uri, isDark: Boolean) {
        val s = uiState.value
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    application.contentResolver.openOutputStream(uri)?.use { out ->
                        TimetableImageExporter.exportToStream(
                            outputStream = out,
                            week = s.selectedWeek,
                            semesterName = s.semesterName,
                            studentName = s.studentName,
                            semesterStartDate = s.semesterStartDate,
                            courses = s.courses,
                            sectionTimes = s.sectionTimes,
                            backgroundConfig = s.backgroundConfig,
                            showNonCurrentWeek = s.showNonCurrentWeek,
                            isDark = isDark
                        )
                    } ?: throw IllegalStateException("无法创建图片文件")
                }
            }
            res.onSuccess {
                statusMessageState.value = "已导出第 ${s.selectedWeek} 周课表长图"
            }.onFailure { err ->
                statusMessageState.value = err.message ?: "导出课表长图失败"
            }
        }
    }

    suspend fun createShareableTimetableImageUri(isDark: Boolean): Result<Uri> {
        val s = uiState.value
        return withContext(Dispatchers.IO) {
            runCatching {
                TimetableImageExporter.exportToShareableUri(
                    context = application,
                    week = s.selectedWeek,
                    semesterName = s.semesterName,
                    studentName = s.studentName,
                    semesterStartDate = s.semesterStartDate,
                    courses = s.courses,
                    sectionTimes = s.sectionTimes,
                    backgroundConfig = s.backgroundConfig,
                    showNonCurrentWeek = s.showNonCurrentWeek,
                    isDark = isDark
                )
            }
        }
    }
}
