package com.unimate.campus.domain.alarm

import com.unimate.campus.data.db.CourseEntity
import com.unimate.campus.data.prefs.SmartAlarmSettings
import com.unimate.campus.domain.model.SectionTime
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

data class SmartWakeDayPlan(
    val date: LocalDate,
    val weekNumber: Int,
    val earliestCourse: CourseEntity?,
    val classStartTime: LocalTime?,
    val wakeTime: LocalTime?,
    val isFallbackNoClassAlarm: Boolean,
    val isSkipped: Boolean,
    val reason: String
) {
    val isActive: Boolean get() = wakeTime != null && !isSkipped
}

data class NextSmartAlarmTrigger(
    val triggerDateTime: LocalDateTime,
    val plan: SmartWakeDayPlan
)

object SmartAlarmCalculator {

    private val MORNING_CUTOFF: LocalTime = LocalTime.of(12, 30)
    private val TIME_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    fun weekNumberForDate(semesterStartDate: LocalDate, date: LocalDate): Int {
        val semesterMonday = semesterStartDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val targetMonday = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val diffWeeks = ChronoUnit.WEEKS.between(semesterMonday, targetMonday).toInt()
        return diffWeeks + 1
    }

    fun computeSevenDayPlans(
        today: LocalDate,
        semesterStartDate: LocalDate,
        totalWeeks: Int,
        courses: List<CourseEntity>,
        sectionTimes: List<SectionTime>,
        settings: SmartAlarmSettings
    ): List<SmartWakeDayPlan> {
        return (0..6).map { offset ->
            val date = today.plusDays(offset.toLong())
            val weekNum = weekNumberForDate(semesterStartDate, date)
            val dayOfWeek = date.dayOfWeek.value
            val dateIso = date.toString()
            val isSkipped = dateIso in settings.skippedDates

            val dayCourses = if (weekNum in 1..totalWeeks) {
                courses.filter { it.dayOfWeek == dayOfWeek && it.isInWeek(weekNum) }
                    .map { course ->
                        val startTime = SectionTime.resolveCourseStart(course.startSection, sectionTimes)
                            ?: LocalTime.of(8, 0)
                        course to startTime
                    }
                    .sortedWith(compareBy<Pair<CourseEntity, LocalTime>>({ it.second }, { it.first.startSection }))
            } else {
                emptyList()
            }

            val earliestEntry = dayCourses.firstOrNull()
            val earliestCourse = earliestEntry?.first
            val earliestStart = earliestEntry?.second

            when {
                earliestCourse != null && earliestStart != null -> {
                    val startLabel = earliestStart.format(TIME_FMT)
                    val skippedForAfternoon = settings.onlyMorningClasses && !earliestStart.isBefore(MORNING_CUTOFF)
                    if (skippedForAfternoon) {
                        if (settings.noClassAlarmEnabled) {
                            SmartWakeDayPlan(
                                date = date,
                                weekNumber = weekNum,
                                earliestCourse = earliestCourse,
                                classStartTime = earliestStart,
                                wakeTime = LocalTime.of(settings.noClassWakeHour, settings.noClassWakeMinute),
                                isFallbackNoClassAlarm = true,
                                isSkipped = isSkipped,
                                reason = "仅下午/晚间有课，启用无早课兜底闹钟"
                            )
                        } else {
                            SmartWakeDayPlan(
                                date = date,
                                weekNumber = weekNum,
                                earliestCourse = earliestCourse,
                                classStartTime = earliestStart,
                                wakeTime = null,
                                isFallbackNoClassAlarm = false,
                                isSkipped = isSkipped,
                                reason = "上午无课（首节 $startLabel），已开启仅早课模式"
                            )
                        }
                    } else {
                        val wake = earliestStart.minusMinutes(settings.leadMinutes.toLong())
                        SmartWakeDayPlan(
                            date = date,
                            weekNumber = weekNum,
                            earliestCourse = earliestCourse,
                            classStartTime = earliestStart,
                            wakeTime = wake,
                            isFallbackNoClassAlarm = false,
                            isSkipped = isSkipped,
                            reason = "第${earliestCourse.startSection}节 $startLabel ${earliestCourse.name}"
                        )
                    }
                }
                settings.noClassAlarmEnabled -> {
                    SmartWakeDayPlan(
                        date = date,
                        weekNumber = weekNum,
                        earliestCourse = null,
                        classStartTime = null,
                        wakeTime = LocalTime.of(settings.noClassWakeHour, settings.noClassWakeMinute),
                        isFallbackNoClassAlarm = true,
                        isSkipped = isSkipped,
                        reason = "当日无课 · 兜底作息闹钟"
                    )
                }
                else -> {
                    SmartWakeDayPlan(
                        date = date,
                        weekNumber = weekNum,
                        earliestCourse = null,
                        classStartTime = null,
                        wakeTime = null,
                        isFallbackNoClassAlarm = false,
                        isSkipped = isSkipped,
                        reason = if (weekNum !in 1..totalWeeks) "不在学期周次内" else "当日无课，安心休息"
                    )
                }
            }
        }
    }

    fun findNextTrigger(
        plans: List<SmartWakeDayPlan>,
        now: LocalDateTime
    ): NextSmartAlarmTrigger? {
        return plans.asSequence()
            .filter { it.isActive }
            .mapNotNull { plan ->
                val wake = plan.wakeTime ?: return@mapNotNull null
                val dt = LocalDateTime.of(plan.date, wake)
                if (dt.isAfter(now)) NextSmartAlarmTrigger(dt, plan) else null
            }
            .minByOrNull { it.triggerDateTime }
    }
}
