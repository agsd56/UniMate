package com.unimate.campus.domain.parser

data class ExtractedTableDocument(
    val preTableText: String,
    val rows: List<List<String>>,
    val postTableText: String
)

data class ParsedCourse(
    val name: String,
    val dayOfWeek: Int,
    val startSection: Int,
    val endSection: Int,
    val weeks: List<Int>,
    val weekDescription: String,
    val teacher: String,
    val location: String,
    val classGroup: String,
    val studentCount: Int?,
    val colorIndex: Int
)

data class ParsedTimetableResult(
    val semesterName: String,
    val studentName: String,
    val remark: String,
    val courses: List<ParsedCourse>,
    val warnings: List<String> = emptyList()
)
