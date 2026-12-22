package com.unimate.campus.domain.todo

import java.time.Duration

object TodoReminderCalculator {

    fun computeUrgentIntervalMillis(intervalHours: Int, repeatCount: Int): Long {
        val safeHours = intervalHours.coerceIn(1, 24)
        val safeCount = repeatCount.coerceIn(1, 12)
        return maxOf(60_000L, (safeHours * 3_600_000L) / safeCount)
    }

    fun computeNextUrgentTriggerMillis(
        nowMillis: Long,
        intervalHours: Int,
        repeatCount: Int
    ): Long {
        return nowMillis + computeUrgentIntervalMillis(intervalHours, repeatCount)
    }

    fun formatUrgentFrequency(intervalHours: Int, repeatCount: Int): String {
        val safeHours = intervalHours.coerceIn(1, 24)
        val safeCount = repeatCount.coerceIn(1, 12)
        val intervalMillis = computeUrgentIntervalMillis(safeHours, safeCount)
        val totalMinutes = Duration.ofMillis(intervalMillis).toMinutes()
        return if (safeCount == 1) {
            "每${safeHours}小时1次"
        } else {
            "每${safeHours}小时${safeCount}次（约每${totalMinutes}分钟1次）"
        }
    }
}
