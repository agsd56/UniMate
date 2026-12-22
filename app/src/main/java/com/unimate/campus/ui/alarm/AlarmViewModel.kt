package com.unimate.campus.ui.alarm

import android.app.Application
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.unimate.campus.data.db.AlarmRuleEntity
import com.unimate.campus.data.prefs.SmartAlarmSettings
import com.unimate.campus.data.prefs.UserPreferences
import com.unimate.campus.data.repository.AlarmRepository
import com.unimate.campus.data.repository.CourseRepository
import com.unimate.campus.domain.alarm.AlarmScheduler
import com.unimate.campus.domain.alarm.NextSmartAlarmTrigger
import com.unimate.campus.domain.alarm.SmartAlarmCalculator
import com.unimate.campus.domain.alarm.SmartWakeDayPlan
import com.unimate.campus.domain.alarm.SystemAlarmHelper
import com.unimate.campus.service.AlarmRingService
import com.unimate.campus.widget.WidgetUpdater
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime

data class AlarmUiState(
    val settings: SmartAlarmSettings = SmartAlarmSettings(),
    val sevenDayPlans: List<SmartWakeDayPlan> = emptyList(),
    val nextSmartTrigger: NextSmartAlarmTrigger? = null,
    val manualRules: List<AlarmRuleEntity> = emptyList(),
    val courseNames: List<String> = emptyList(),
    val canScheduleExactAlarms: Boolean = true,
    val hasCourses: Boolean = false,
    val statusMessage: String? = null
)

class AlarmViewModel(
    private val application: Application,
    private val alarmRepository: AlarmRepository,
    private val courseRepository: CourseRepository,
    private val userPreferences: UserPreferences,
    private val alarmScheduler: AlarmScheduler
) : ViewModel() {

    private val statusMessageFlow = MutableStateFlow<String?>(null)

    val uiState: StateFlow<AlarmUiState> = combine(
        userPreferences.preferencesFlow,
        courseRepository.coursesFlow,
        alarmRepository.rulesFlow,
        statusMessageFlow
    ) { prefs, courses, rules, statusMsg ->
        val now = LocalDateTime.now()
        val plans = SmartAlarmCalculator.computeSevenDayPlans(
            today = now.toLocalDate(),
            semesterStartDate = prefs.semesterStartDate,
            totalWeeks = prefs.totalWeeks,
            courses = courses,
            sectionTimes = prefs.sectionTimes,
            settings = prefs.smartAlarm
        )
        val nextTrigger = if (prefs.smartAlarm.enabled) {
            SmartAlarmCalculator.findNextTrigger(plans, now)
        } else {
            null
        }
        AlarmUiState(
            settings = prefs.smartAlarm,
            sevenDayPlans = plans,
            nextSmartTrigger = nextTrigger,
            manualRules = rules,
            courseNames = courses.map { it.name }.distinct().sorted(),
            canScheduleExactAlarms = alarmScheduler.canScheduleExactAlarms(),
            hasCourses = courses.isNotEmpty(),
            statusMessage = statusMsg
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AlarmUiState()
    )

    fun setSmartAlarmEnabled(enabled: Boolean) {
        updateSmartSettings { it.copy(enabled = enabled) }
    }

    fun setLeadMinutes(minutes: Int) {
        updateSmartSettings { it.copy(leadMinutes = minutes) }
    }

    fun setOnlyMorningClasses(onlyMorning: Boolean) {
        updateSmartSettings { it.copy(onlyMorningClasses = onlyMorning) }
    }

    fun setNoClassAlarmEnabled(enabled: Boolean) {
        updateSmartSettings { it.copy(noClassAlarmEnabled = enabled) }
    }

    fun setNoClassWakeTime(hour: Int, minute: Int) {
        updateSmartSettings { it.copy(noClassWakeHour = hour, noClassWakeMinute = minute) }
    }

    fun setAlarmVibrate(vibrate: Boolean) {
        updateSmartSettings { it.copy(vibrate = vibrate) }
    }

    fun setUseSystemAlarm(useSystem: Boolean) {
        updateSmartSettings { it.copy(useSystemAlarm = useSystem) }
    }

    fun setSystemAlarmSkipUi(skipUi: Boolean) {
        updateSmartSettings { it.copy(systemAlarmSkipUi = skipUi) }
    }

    fun toggleSkipDate(date: LocalDate) {
        viewModelScope.launch {
            userPreferences.toggleSkippedDate(date.toString())
            alarmScheduler.rescheduleAll()
            WidgetUpdater.refreshAllWidgets(application)
        }
    }

    private fun updateSmartSettings(transform: (SmartAlarmSettings) -> SmartAlarmSettings) {
        viewModelScope.launch {
            userPreferences.updateSmartAlarm(transform)
            alarmScheduler.rescheduleAll()
            WidgetUpdater.refreshAllWidgets(application)
        }
    }

    fun syncNextSmartAlarmToSystem() {
        val next = uiState.value.nextSmartTrigger
        if (next == null) {
            statusMessageFlow.value = "未来 7 天暂无可同步的智能起床闹钟"
            return
        }
        syncDayPlanToSystem(next.plan)
    }

    fun syncDayPlanToSystem(plan: SmartWakeDayPlan) {
        val wake = plan.wakeTime ?: return
        val s = uiState.value.settings
        val label = buildString {
            append("校园助手 · ")
            if (plan.earliestCourse != null && !plan.isFallbackNoClassAlarm) {
                append(plan.earliestCourse.name)
                if (plan.earliestCourse.location.isNotBlank()) {
                    append(" @${plan.earliestCourse.location}")
                }
            } else {
                append("兜底起床")
            }
        }
        val ok = SystemAlarmHelper.setSystemAlarm(
            context = application,
            hour = wake.hour,
            minute = wake.minute,
            message = label,
            repeatDays = emptySet(),
            vibrate = s.vibrate,
            skipUi = s.systemAlarmSkipUi
        )
        statusMessageFlow.value = if (ok) {
            "已向系统时钟发送 ${"%02d:%02d".format(wake.hour, wake.minute)} 闹钟"
        } else {
            "未检测到兼容的系统时钟应用，可切换为「应用内置闹钟」"
        }
    }

    fun syncManualRuleToSystem(rule: AlarmRuleEntity) {
        val ok = SystemAlarmHelper.setSystemAlarm(
            context = application,
            hour = rule.hour,
            minute = rule.minute,
            message = buildString {
                append(rule.label.ifBlank { "校园助手闹钟" })
                if (rule.linkedCourseName.isNotBlank()) append(" (${rule.linkedCourseName})")
            },
            repeatDays = rule.repeatDays,
            vibrate = rule.vibrate,
            skipUi = uiState.value.settings.systemAlarmSkipUi
        )
        statusMessageFlow.value = if (ok) {
            "已写入系统时钟 ${"%02d:%02d".format(rule.hour, rule.minute)}"
        } else {
            "未检测到兼容的系统时钟应用"
        }
    }

    fun openSystemClockApp() {
        val ok = SystemAlarmHelper.openSystemAlarms(application)
        if (!ok) {
            statusMessageFlow.value = "无法打开系统时钟应用"
        }
    }

    fun clearStatusMessage() {
        statusMessageFlow.value = null
    }

    fun saveManualRule(rule: AlarmRuleEntity) {
        viewModelScope.launch {
            val id = alarmRepository.saveRule(rule)
            val saved = rule.copy(id = id)
            if (saved.enabled) {
                alarmScheduler.scheduleManualAlarm(saved)
            } else {
                alarmScheduler.cancelManualAlarm(saved.id)
            }
        }
    }

    fun toggleManualRule(rule: AlarmRuleEntity, enabled: Boolean) {
        saveManualRule(rule.copy(enabled = enabled))
    }

    fun deleteManualRule(rule: AlarmRuleEntity) {
        viewModelScope.launch {
            alarmScheduler.cancelManualAlarm(rule.id)
            alarmRepository.deleteRule(rule)
        }
    }

    fun testRingNow() {
        val next = uiState.value.nextSmartTrigger
        val detail = if (next?.plan?.earliestCourse != null) {
            "模拟测试 · 第${next.plan.earliestCourse.startSection}节 ${next.plan.earliestCourse.name}"
        } else {
            "模拟测试 · 校园助手起床闹钟响铃预览"
        }
        val intent = Intent(application, AlarmRingService::class.java).apply {
            action = AlarmRingService.ACTION_START_RING
            putExtra(AlarmScheduler.EXTRA_LABEL, "闹钟响铃测试")
            putExtra(AlarmScheduler.EXTRA_DETAIL, detail)
            putExtra(AlarmScheduler.EXTRA_VIBRATE, uiState.value.settings.vibrate)
            putExtra(AlarmScheduler.EXTRA_SNOOZE_MINUTES, uiState.value.settings.snoozeMinutes)
        }
        ContextCompat.startForegroundService(application, intent)
    }
}
