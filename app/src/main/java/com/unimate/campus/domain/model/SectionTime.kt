package com.unimate.campus.domain.model

import java.time.LocalTime
import java.time.format.DateTimeFormatter

data class SectionTime(
    val section: Int,
    val startTime: LocalTime,
    val endTime: LocalTime
) {
    fun formattedRange(): String = "${startTime.format(TIME_FMT)}-${endTime.format(TIME_FMT)}"

    fun formattedStart(): String = startTime.format(TIME_FMT)

    fun formattedEnd(): String = endTime.format(TIME_FMT)

    companion object {
        private val TIME_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

        /**
         * 通用高校 1–12 节默认作息时间表（可在应用内随时自定义修改）。
         */
        val DEFAULT_SCHEDULE: List<SectionTime> = listOf(
            SectionTime(1, LocalTime.of(8, 0), LocalTime.of(8, 45)),
            SectionTime(2, LocalTime.of(8, 55), LocalTime.of(9, 40)),
            SectionTime(3, LocalTime.of(10, 0), LocalTime.of(10, 45)),
            SectionTime(4, LocalTime.of(10, 55), LocalTime.of(11, 40)),
            SectionTime(5, LocalTime.of(14, 0), LocalTime.of(14, 45)),
            SectionTime(6, LocalTime.of(14, 55), LocalTime.of(15, 40)),
            SectionTime(7, LocalTime.of(16, 0), LocalTime.of(16, 45)),
            SectionTime(8, LocalTime.of(16, 55), LocalTime.of(17, 40)),
            SectionTime(9, LocalTime.of(19, 0), LocalTime.of(19, 45)),
            SectionTime(10, LocalTime.of(19, 55), LocalTime.of(20, 40)),
            SectionTime(11, LocalTime.of(20, 50), LocalTime.of(21, 35)),
            SectionTime(12, LocalTime.of(21, 40), LocalTime.of(22, 25))
        )

        private val DEFAULT_SCHEDULE_BY_SECTION: Map<Int, SectionTime> =
            DEFAULT_SCHEDULE.associateBy { it.section }

        fun resolveSection(section: Int, schedule: List<SectionTime>): SectionTime? =
            schedule.firstOrNull { it.section == section } ?: DEFAULT_SCHEDULE_BY_SECTION[section]

        fun resolveCourseStart(startSection: Int, schedule: List<SectionTime>): LocalTime? =
            resolveSection(startSection, schedule)?.startTime

        fun resolveCourseEnd(endSection: Int, schedule: List<SectionTime>): LocalTime? =
            resolveSection(endSection, schedule)?.endTime

        fun formatCourseStart(startSection: Int, schedule: List<SectionTime>): String =
            resolveCourseStart(startSection, schedule)?.format(TIME_FMT).orEmpty()

        fun formatCourseRange(
            startSection: Int,
            endSection: Int,
            schedule: List<SectionTime>
        ): String {
            val start = resolveCourseStart(startSection, schedule) ?: return ""
            val end = resolveCourseEnd(endSection, schedule) ?: return ""
            return "${start.format(TIME_FMT)}-${end.format(TIME_FMT)}"
        }

        fun serialize(list: List<SectionTime>): String {
            return list.sortedBy { it.section }
                .joinToString(";") { "${it.section},${it.startTime.format(TIME_FMT)},${it.endTime.format(TIME_FMT)}" }
        }

        fun deserialize(raw: String): List<SectionTime> {
            if (raw.isBlank()) return DEFAULT_SCHEDULE
            val parsed = raw.split(';').mapNotNull { entry ->
                val parts = entry.split(',')
                if (parts.size != 3) return@mapNotNull null
                val sec = parts[0].toIntOrNull() ?: return@mapNotNull null
                val start = runCatching { LocalTime.parse(parts[1]) }.getOrNull() ?: return@mapNotNull null
                val end = runCatching { LocalTime.parse(parts[2]) }.getOrNull() ?: return@mapNotNull null
                SectionTime(sec, start, end)
            }.sortedBy { it.section }
            return if (parsed.size >= 10) parsed else DEFAULT_SCHEDULE
        }
    }
}
