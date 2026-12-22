package com.unimate.campus.domain.todo

import org.junit.Assert.assertEquals
import org.junit.Test

class TodoReminderCalculatorTest {

    @Test
    fun computesExpectedUrgentNotificationIntervals() {
        // 1 hour, 1 time -> 60 min (3,600,000 ms)
        assertEquals(3_600_000L, TodoReminderCalculator.computeUrgentIntervalMillis(1, 1))
        // 2 hours, 3 times -> 40 min (2,400,000 ms)
        assertEquals(2_400_000L, TodoReminderCalculator.computeUrgentIntervalMillis(2, 3))
        // 1 hour, 2 times -> 30 min (1,800,000 ms)
        assertEquals(1_800_000L, TodoReminderCalculator.computeUrgentIntervalMillis(1, 2))
    }

    @Test
    fun clampsBoundsAndFormatsHumanReadableText() {
        assertEquals(3_600_000L, TodoReminderCalculator.computeUrgentIntervalMillis(0, 0))
        assertEquals("每1小时1次", TodoReminderCalculator.formatUrgentFrequency(1, 1))
        assertEquals("每2小时3次（约每40分钟1次）", TodoReminderCalculator.formatUrgentFrequency(2, 3))
        assertEquals(10_000L + 2_400_000L, TodoReminderCalculator.computeNextUrgentTriggerMillis(10_000L, 2, 3))
    }
}
