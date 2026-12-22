package com.unimate.campus.domain.alarm

import com.unimate.campus.data.db.CourseEntity
import com.unimate.campus.data.prefs.SmartAlarmSettings
import com.unimate.campus.domain.model.SectionTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class SmartAlarmCalculatorTest {

    private val semesterMonday = LocalDate.of(2026, 9, 7)

    private val sampleCourses = listOf(
        CourseEntity(
            id = 1,
            name = "高等数学(单周)",
            dayOfWeek = 3,
            startSection = 1,
            endSection = 2,
            weeksCsv = "7,9,11,13,15,17",
            weekDescription = "7-17 单周",
            location = "A101"
        ),
        CourseEntity(
            id = 2,
            name = "大学物理",
            dayOfWeek = 4,
            startSection = 3,
            endSection = 4,
            weeksCsv = "7,8,9,10",
            weekDescription = "7-10周",
            location = "B202"
        ),
        CourseEntity(
            id = 3,
            name = "数据结构(仅下午)",
            dayOfWeek = 5,
            startSection = 5,
            endSection = 6,
            weeksCsv = "7,8",
            weekDescription = "7-8周",
            location = "C303"
        )
    )

    @Test
    fun computesCorrectWakeTimesForOddWeekAndMorningOnlyRule() {
        val week7Wednesday = semesterMonday.plusWeeks(6).plusDays(2)
        assertEquals(7, SmartAlarmCalculator.weekNumberForDate(semesterMonday, week7Wednesday))

        val settings = SmartAlarmSettings(
            enabled = true,
            leadMinutes = 45,
            onlyMorningClasses = true,
            noClassAlarmEnabled = false
        )
        val plans = SmartAlarmCalculator.computeSevenDayPlans(
            today = week7Wednesday,
            semesterStartDate = semesterMonday,
            totalWeeks = 20,
            courses = sampleCourses,
            sectionTimes = SectionTime.DEFAULT_SCHEDULE,
            settings = settings
        )

        // Wed: section 1 at 08:00 -> wake 07:15
        assertEquals(LocalTime.of(7, 15), plans[0].wakeTime)
        assertEquals("高等数学(单周)", plans[0].earliestCourse?.name)

        // Thu: section 3 at 10:00 -> wake 09:15
        assertEquals(LocalTime.of(9, 15), plans[1].wakeTime)

        // Fri: section 5 at 14:00 -> skipped because onlyMorningClasses = true
        assertNull(plans[2].wakeTime)

        // Sat: no class -> null
        assertNull(plans[3].wakeTime)
    }

    @Test
    fun enablesFallbackOnNoClassDaysAndRespectsSkippedDates() {
        val week8Wednesday = semesterMonday.plusWeeks(7).plusDays(2)
        val settings = SmartAlarmSettings(
            enabled = true,
            leadMinutes = 30,
            onlyMorningClasses = true,
            noClassAlarmEnabled = true,
            noClassWakeHour = 8,
            noClassWakeMinute = 30,
            skippedDates = setOf(week8Wednesday.toString())
        )
        val plans = SmartAlarmCalculator.computeSevenDayPlans(
            today = week8Wednesday,
            semesterStartDate = semesterMonday,
            totalWeeks = 20,
            courses = sampleCourses,
            sectionTimes = SectionTime.DEFAULT_SCHEDULE,
            settings = settings
        )

        assertEquals(LocalTime.of(8, 30), plans[0].wakeTime)
        assertTrue(plans[0].isFallbackNoClassAlarm)
        assertTrue(plans[0].isSkipped)

        // Next active trigger skips Wed and picks Thu 10:00 - 30m = 09:30
        val next = SmartAlarmCalculator.findNextTrigger(
            plans = plans,
            now = LocalDateTime.of(week8Wednesday, LocalTime.of(6, 0))
        )
        assertNotNull(next)
        assertEquals(week8Wednesday.plusDays(1), next!!.triggerDateTime.toLocalDate())
        assertEquals(LocalTime.of(9, 30), next.triggerDateTime.toLocalTime())
    }
}
