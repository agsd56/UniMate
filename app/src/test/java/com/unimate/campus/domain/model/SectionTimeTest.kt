package com.unimate.campus.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalTime

class SectionTimeTest {

    @Test
    fun defaultScheduleMatchesStandardUniversityTimetable() {
        val s = SectionTime.DEFAULT_SCHEDULE
        assertEquals(12, s.size)
        assertEquals("08:00-09:40", SectionTime.formatCourseRange(1, 2, s))
        assertEquals("10:00-11:40", SectionTime.formatCourseRange(3, 4, s))
        assertEquals("14:00-15:40", SectionTime.formatCourseRange(5, 6, s))
        assertEquals("16:00-17:40", SectionTime.formatCourseRange(7, 8, s))
        assertEquals("19:00-20:40", SectionTime.formatCourseRange(9, 10, s))
        assertEquals("20:50-21:35", SectionTime.formatCourseRange(11, 11, s))
        assertEquals(LocalTime.of(8, 0), SectionTime.resolveCourseStart(1, s))
        assertEquals(LocalTime.of(22, 25), SectionTime.resolveCourseEnd(12, s))
    }

    @Test
    fun serializesAndDeserializesCustomScheduleRoundTrip() {
        val custom = SectionTime.DEFAULT_SCHEDULE.map {
            if (it.section == 1) SectionTime(1, LocalTime.of(8, 30), LocalTime.of(9, 15)) else it
        }
        val raw = SectionTime.serialize(custom)
        assertEquals(custom, SectionTime.deserialize(raw))
        assertEquals(SectionTime.DEFAULT_SCHEDULE, SectionTime.deserialize(""))
        assertEquals(SectionTime.DEFAULT_SCHEDULE, SectionTime.deserialize("invalid"))
    }
}
