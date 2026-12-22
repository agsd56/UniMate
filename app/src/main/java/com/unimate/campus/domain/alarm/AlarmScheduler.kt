package com.unimate.campus.domain.alarm

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import com.unimate.campus.MainActivity
import com.unimate.campus.data.db.AlarmRuleEntity
import com.unimate.campus.data.db.TodoEntity
import com.unimate.campus.data.prefs.UserPreferences
import com.unimate.campus.data.repository.AlarmRepository
import com.unimate.campus.data.repository.CourseRepository
import com.unimate.campus.data.repository.TodoRepository
import com.unimate.campus.domain.todo.TodoNotificationHelper
import com.unimate.campus.domain.todo.TodoReminderCalculator
import com.unimate.campus.service.AlarmReceiver
import com.unimate.campus.service.TodoReminderReceiver
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class AlarmScheduler(
    private val context: Context,
    private val userPreferences: UserPreferences,
    private val courseRepository: CourseRepository,
    private val alarmRepository: AlarmRepository,
    private val todoRepository: TodoRepository
) {
    private val alarmManager: AlarmManager
        get() = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun createNotificationChannels() {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val alarmChannel = NotificationChannel(
            CHANNEL_ALARM,
            "课程起床闹钟",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "用于课程智能起床闹钟和自定义闹钟响铃提醒"
            enableVibration(true)
            setSound(
                alarmSound,
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            setBypassDnd(true)
        }

        val todoChannel = NotificationChannel(
            CHANNEL_TODO,
            "待办事项提醒",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "用于普通待办到期通知提醒"
            enableVibration(true)
        }

        val todoUrgentChannel = NotificationChannel(
            CHANNEL_TODO_URGENT,
            "紧急待办高频提醒",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "用于紧急待办的周期性高频提醒"
            enableVibration(true)
            enableLights(true)
            lightColor = TodoNotificationHelper.COLOR_URGENT_RED
        }

        val todoOngoingChannel = NotificationChannel(
            CHANNEL_TODO_ONGOING,
            "常驻待办通知栏",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "在通知栏常驻展示未完成的普通（黄色）与紧急（红色）待办事项"
            setSound(null, null)
            enableVibration(false)
            setShowBadge(false)
        }

        nm.createNotificationChannel(alarmChannel)
        nm.createNotificationChannel(todoChannel)
        nm.createNotificationChannel(todoUrgentChannel)
        nm.createNotificationChannel(todoOngoingChannel)
    }

    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    suspend fun rescheduleAll() {
        val prefs = userPreferences.preferencesFlow.first()
        val courses = courseRepository.getAllOnce()
        val rules = alarmRepository.getAllOnce()
        val activeTodos = todoRepository.getActiveRemindersOnce()
        val activeUrgentTodos = todoRepository.getActiveUrgentTodosOnce()

        scheduleNextSmartAlarm(prefs, courses)
        rules.forEach { rule ->
            if (rule.enabled) {
                scheduleManualAlarm(rule)
            } else {
                cancelManualAlarm(rule.id)
            }
        }
        val now = System.currentTimeMillis()
        activeTodos.forEach { todo ->
            val due = todo.dueDateTimeMillis
            if (due != null && due > now) {
                scheduleTodoReminder(todo)
            }
        }
        activeUrgentTodos.forEach { todo ->
            scheduleUrgentRepeatReminder(todo, fromNowMillis = now)
        }
        syncTodoOngoingNotifications()
    }

    suspend fun syncTodoOngoingNotifications() {
        val pinned = todoRepository.getPinnedOngoingTodosOnce()
        TodoNotificationHelper.syncPinnedOngoingNotifications(context, pinned)
    }

    fun scheduleNextSmartAlarm(
        prefs: com.unimate.campus.data.prefs.AppPreferencesState,
        courses: List<com.unimate.campus.data.db.CourseEntity>
    ): NextSmartAlarmTrigger? {
        cancelSmartAlarm()
        if (!prefs.smartAlarm.enabled || prefs.smartAlarm.useSystemAlarm) return null

        val now = LocalDateTime.now()
        val plans = SmartAlarmCalculator.computeSevenDayPlans(
            today = now.toLocalDate(),
            semesterStartDate = prefs.semesterStartDate,
            totalWeeks = prefs.totalWeeks,
            courses = courses,
            sectionTimes = prefs.sectionTimes,
            settings = prefs.smartAlarm
        )
        val next = SmartAlarmCalculator.findNextTrigger(plans, now) ?: return null

        val triggerMillis = next.triggerDateTime
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()

        val timeFmt = DateTimeFormatter.ofPattern("HH:mm")
        val course = next.plan.earliestCourse
        val detail = if (course != null && !next.plan.isFallbackNoClassAlarm) {
            val startStr = next.plan.classStartTime?.format(timeFmt).orEmpty()
            val locPart = if (course.location.isNotBlank()) " @${course.location}" else ""
            "第${course.startSection}节 ${course.name} · $startStr$locPart"
        } else {
            next.plan.reason
        }

        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_TRIGGER_ALARM
            putExtra(EXTRA_ALARM_TYPE, TYPE_SMART)
            putExtra(EXTRA_ALARM_ID, 0L)
            putExtra(EXTRA_LABEL, if (course != null && !next.plan.isFallbackNoClassAlarm) "早课起床闹钟" else "作息兜底闹钟")
            putExtra(EXTRA_DETAIL, detail)
            putExtra(EXTRA_VIBRATE, prefs.smartAlarm.vibrate)
            putExtra(EXTRA_SNOOZE_MINUTES, prefs.smartAlarm.snoozeMinutes)
        }

        val pending = PendingIntent.getBroadcast(
            context,
            REQ_SMART_ALARM,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        scheduleExactAlarmClock(triggerMillis, pending)
        return next
    }

    fun cancelSmartAlarm() {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_TRIGGER_ALARM
        }
        val pending = PendingIntent.getBroadcast(
            context,
            REQ_SMART_ALARM,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pending != null) {
            alarmManager.cancel(pending)
            pending.cancel()
        }
    }

    fun scheduleManualAlarm(rule: AlarmRuleEntity) {
        cancelManualAlarm(rule.id)
        if (!rule.enabled) return

        val triggerDateTime = computeNextManualTrigger(rule)
        val triggerMillis = triggerDateTime
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()

        val detail = if (rule.linkedCourseName.isNotBlank()) {
            "关联课程: ${rule.linkedCourseName}"
        } else {
            "自定义闹钟 · ${"%02d:%02d".format(rule.hour, rule.minute)}"
        }

        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_TRIGGER_ALARM
            putExtra(EXTRA_ALARM_TYPE, TYPE_MANUAL)
            putExtra(EXTRA_ALARM_ID, rule.id)
            putExtra(EXTRA_LABEL, rule.label.ifBlank { "起床闹钟" })
            putExtra(EXTRA_DETAIL, detail)
            putExtra(EXTRA_VIBRATE, rule.vibrate)
            putExtra(EXTRA_SNOOZE_MINUTES, 5)
        }

        val pending = PendingIntent.getBroadcast(
            context,
            REQ_MANUAL_BASE + rule.id.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleExactAlarmClock(triggerMillis, pending)
    }

    fun cancelManualAlarm(ruleId: Long) {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_TRIGGER_ALARM
        }
        val pending = PendingIntent.getBroadcast(
            context,
            REQ_MANUAL_BASE + ruleId.toInt(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pending != null) {
            alarmManager.cancel(pending)
            pending.cancel()
        }
    }

    fun scheduleSnooze(label: String, detail: String, vibrate: Boolean, minutes: Int) {
        val triggerMillis = System.currentTimeMillis() + minutes * 60_000L
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_TRIGGER_ALARM
            putExtra(EXTRA_ALARM_TYPE, TYPE_SNOOZE)
            putExtra(EXTRA_ALARM_ID, -1L)
            putExtra(EXTRA_LABEL, "$label (贪睡)")
            putExtra(EXTRA_DETAIL, detail)
            putExtra(EXTRA_VIBRATE, vibrate)
            putExtra(EXTRA_SNOOZE_MINUTES, minutes)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            REQ_SNOOZE_ALARM,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleExactAlarmClock(triggerMillis, pending)
    }

    fun scheduleTodoReminder(todo: TodoEntity) {
        cancelTodoReminder(todo.id)
        val dueMillis = todo.dueDateTimeMillis ?: return
        if (todo.isCompleted || !todo.reminderEnabled || dueMillis <= System.currentTimeMillis()) return

        val intent = Intent(context, TodoReminderReceiver::class.java).apply {
            action = TodoReminderReceiver.ACTION_FIRE_TODO
            putExtra(TodoReminderReceiver.EXTRA_TODO_ID, todo.id)
            putExtra(TodoReminderReceiver.EXTRA_TODO_TITLE, todo.title)
            putExtra(TodoReminderReceiver.EXTRA_TODO_DESC, todo.description)
            putExtra(TodoReminderReceiver.EXTRA_TODO_COURSE, todo.linkedCourseName)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            REQ_TODO_BASE + todo.id.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        if (canScheduleExactAlarms()) {
            runCatching {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, dueMillis, pending)
            }.onFailure {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, dueMillis, pending)
            }
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, dueMillis, pending)
        }
    }

    fun cancelTodoReminder(todoId: Long) {
        val intent = Intent(context, TodoReminderReceiver::class.java).apply {
            action = TodoReminderReceiver.ACTION_FIRE_TODO
        }
        val pending = PendingIntent.getBroadcast(
            context,
            REQ_TODO_BASE + todoId.toInt(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pending != null) {
            alarmManager.cancel(pending)
            pending.cancel()
        }
    }

    fun scheduleUrgentRepeatReminder(todo: TodoEntity, fromNowMillis: Long = System.currentTimeMillis()) {
        cancelUrgentRepeatReminder(todo.id)
        if (todo.isCompleted || todo.priority != 2 || !todo.reminderEnabled) return

        val triggerMillis = TodoReminderCalculator.computeNextUrgentTriggerMillis(
            nowMillis = fromNowMillis,
            intervalHours = todo.urgentIntervalHours,
            repeatCount = todo.urgentRepeatCount
        )
        val intent = Intent(context, TodoReminderReceiver::class.java).apply {
            action = TodoReminderReceiver.ACTION_FIRE_URGENT_REPEAT
            putExtra(TodoReminderReceiver.EXTRA_TODO_ID, todo.id)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            REQ_TODO_URGENT_BASE + todo.id.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        if (canScheduleExactAlarms()) {
            runCatching {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pending)
            }.onFailure {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pending)
            }
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pending)
        }
    }

    fun cancelUrgentRepeatReminder(todoId: Long) {
        val intent = Intent(context, TodoReminderReceiver::class.java).apply {
            action = TodoReminderReceiver.ACTION_FIRE_URGENT_REPEAT
        }
        val pending = PendingIntent.getBroadcast(
            context,
            REQ_TODO_URGENT_BASE + todoId.toInt(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pending != null) {
            alarmManager.cancel(pending)
            pending.cancel()
        }
    }

    private fun scheduleExactAlarmClock(triggerMillis: Long, operation: PendingIntent) {
        val showIntent = PendingIntent.getActivity(
            context,
            REQ_SHOW_APP,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        if (canScheduleExactAlarms()) {
            runCatching {
                alarmManager.setAlarmClock(
                    AlarmManager.AlarmClockInfo(triggerMillis, showIntent),
                    operation
                )
            }.onFailure {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, operation)
            }
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, operation)
        }
    }

    private fun computeNextManualTrigger(rule: AlarmRuleEntity): LocalDateTime {
        val now = LocalDateTime.now()
        val repeatDays = rule.repeatDays
        val todayTarget = LocalDateTime.of(LocalDate.now(), java.time.LocalTime.of(rule.hour, rule.minute))
        if (repeatDays.isEmpty()) {
            return if (todayTarget.isAfter(now)) todayTarget else todayTarget.plusDays(1)
        }
        for (offset in 0..7) {
            val candidateDate = now.toLocalDate().plusDays(offset.toLong())
            if (candidateDate.dayOfWeek.value in repeatDays) {
                val candidate = LocalDateTime.of(candidateDate, java.time.LocalTime.of(rule.hour, rule.minute))
                if (candidate.isAfter(now)) return candidate
            }
        }
        return todayTarget.plusDays(1)
    }

    companion object {
        const val CHANNEL_ALARM = "unimate_alarm"
        const val CHANNEL_TODO = "unimate_todo"
        const val CHANNEL_TODO_URGENT = "unimate_todo_urgent"
        const val CHANNEL_TODO_ONGOING = "unimate_todo_ongoing"

        const val ACTION_TRIGGER_ALARM = "com.unimate.campus.ACTION_TRIGGER_ALARM"
        const val EXTRA_ALARM_TYPE = "alarm_type"
        const val EXTRA_ALARM_ID = "alarm_id"
        const val EXTRA_LABEL = "alarm_label"
        const val EXTRA_DETAIL = "alarm_detail"
        const val EXTRA_VIBRATE = "alarm_vibrate"
        const val EXTRA_SNOOZE_MINUTES = "snooze_minutes"

        const val TYPE_SMART = "SMART"
        const val TYPE_MANUAL = "MANUAL"
        const val TYPE_SNOOZE = "SNOOZE"

        private const val REQ_SHOW_APP = 10000
        private const val REQ_SMART_ALARM = 10001
        private const val REQ_SNOOZE_ALARM = 10002
        private const val REQ_MANUAL_BASE = 20000
        private const val REQ_TODO_BASE = 30000
        private const val REQ_TODO_URGENT_BASE = 35000
    }
}
