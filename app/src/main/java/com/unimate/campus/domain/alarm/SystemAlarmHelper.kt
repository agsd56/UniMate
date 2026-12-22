package com.unimate.campus.domain.alarm

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.provider.AlarmClock
import java.util.Calendar

/**
 * Integrates with the Android system Clock app via [AlarmClock.ACTION_SET_ALARM]
 * and [AlarmClock.ACTION_SHOW_ALARMS].
 */
object SystemAlarmHelper {

    fun setSystemAlarm(
        context: Context,
        hour: Int,
        minute: Int,
        message: String,
        repeatDays: Set<Int> = emptySet(),
        vibrate: Boolean = true,
        skipUi: Boolean = false
    ): Boolean {
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hour.coerceIn(0, 23))
            putExtra(AlarmClock.EXTRA_MINUTES, minute.coerceIn(0, 59))
            putExtra(AlarmClock.EXTRA_MESSAGE, message)
            putExtra(AlarmClock.EXTRA_VIBRATE, vibrate)
            putExtra(AlarmClock.EXTRA_SKIP_UI, skipUi)
            if (repeatDays.isNotEmpty()) {
                val calDays = ArrayList(repeatDays.mapNotNull { isoDayToCalendarDay(it) }.distinct())
                if (calDays.isNotEmpty()) {
                    putIntegerArrayListExtra(AlarmClock.EXTRA_DAYS, calDays)
                }
            }
            if (context !is Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        return runCatching {
            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
                true
            } else {
                false
            }
        }.getOrDefault(false)
    }

    fun openSystemAlarms(context: Context): Boolean {
        val intent = Intent(AlarmClock.ACTION_SHOW_ALARMS).apply {
            if (context !is Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        return runCatching {
            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
                true
            } else {
                false
            }
        }.getOrDefault(false)
    }

    private fun isoDayToCalendarDay(isoDay: Int): Int? = when (isoDay) {
        1 -> Calendar.MONDAY
        2 -> Calendar.TUESDAY
        3 -> Calendar.WEDNESDAY
        4 -> Calendar.THURSDAY
        5 -> Calendar.FRIDAY
        6 -> Calendar.SATURDAY
        7 -> Calendar.SUNDAY
        else -> null
    }
}
