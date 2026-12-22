package com.unimate.campus.domain.parser

/**
 * Parses university timetable exports (`.doc` RTF, `.docx` OOXML, or `.doc`/`.html` HTML tables)
 * into structured [ParsedTimetableResult].
 */
object TimetableFileParser {

    private val HEADER_SEMESTER_REGEX = Regex("""(\d{4}-\d{4}-\d+)\s+(.+?)\s*课表信息""")
    private val SECTION_HEADER_REGEX = Regex("""第?\s*(\d+)(?:\s*[-~到]\s*(\d+))?\s*节""")
    private val COURSE_DIVIDER_REGEX = Regex("""^\s*-{3,}\s*$""")
    private val WEEK_LINE_REGEX = Regex("""^([\d\s,;、\-~单双周]+?周)\s*(?:\[(\d+(?:\s*,\s*\d+)*)])?\s*$""")
    private val BRACKET_CONTENT_REGEX = Regex("""^\[(.+?)]$""")
    private val STUDENT_COUNT_SUFFIX_REGEX = Regex("""\[(\d+)\s*人]\s*$""")

    private val DAY_COLUMN_MAP = listOf(
        1 to listOf("星期一", "周一", "Mon", "Monday"),
        2 to listOf("星期二", "周二", "Tue", "Tuesday"),
        3 to listOf("星期三", "周三", "Wed", "Wednesday"),
        4 to listOf("星期四", "周四", "Thu", "Thursday"),
        5 to listOf("星期五", "周五", "Fri", "Friday"),
        6 to listOf("星期六", "周六", "Sat", "Saturday"),
        7 to listOf("星期日", "星期天", "周日", "周天", "Sun", "Sunday")
    )

    fun parse(bytes: ByteArray): ParsedTimetableResult {
        if (bytes.isEmpty()) {
            throw IllegalArgumentException("文件内容为空")
        }

        val doc = when {
            isRtf(bytes) -> RtfTableExtractor.extract(bytes)
            isZip(bytes) -> DocxTableExtractor.extract(bytes)
            isHtml(bytes) -> HtmlTableExtractor.extract(bytes)
            else -> throw IllegalArgumentException("暂不支持此文件格式，请选择学校导出的 .doc / .docx / .html 课表文件")
        }

        return parseExtractedDocument(doc)
    }

    fun parseExtractedDocument(doc: ExtractedTableDocument): ParsedTimetableResult {
        val warnings = mutableListOf<String>()
        val (semesterName, studentName) = parseHeaderMeta(doc.preTableText)
        val remark = doc.postTableText.trim()

        if (doc.rows.isEmpty()) {
            throw IllegalArgumentException("未在文件中识别到课表表格")
        }

        val headerRowIndex = doc.rows.indexOfFirst { row ->
            row.any { cell -> cell.contains("星期一") || cell.contains("周一") }
        }
        if (headerRowIndex == -1) {
            throw IllegalArgumentException("未找到包含“星期一~星期日”的表头行")
        }

        val headerRow = doc.rows[headerRowIndex]
        val colToDay = mutableMapOf<Int, Int>()
        headerRow.forEachIndexed { colIndex, cellText ->
            val day = matchDayOfWeek(cellText)
            if (day != null) {
                colToDay[colIndex] = day
            }
        }
        if (colToDay.isEmpty()) {
            throw IllegalArgumentException("表头星期列解析失败")
        }

        val courses = mutableListOf<ParsedCourse>()
        for (rowIdx in (headerRowIndex + 1) until doc.rows.size) {
            val row = doc.rows[rowIdx]
            if (row.isEmpty()) continue
            val slotRange = parseRowSectionRange(row[0])

            for ((colIdx, dayOfWeek) in colToDay) {
                if (colIdx >= row.size) continue
                val cellText = row[colIdx].trim()
                if (cellText.isEmpty() || cellText == "-") continue

                val blocks = splitCellBlocks(cellText)
                for (blockLines in blocks) {
                    val parsed = parseCourseBlock(
                        lines = blockLines,
                        dayOfWeek = dayOfWeek,
                        fallbackRange = slotRange
                    )
                    if (parsed != null) {
                        courses.add(parsed)
                    } else {
                        warnings.add("星期${dayOfWeek}第${slotRange.first}-${slotRange.second}节部分文本未识别: ${blockLines.joinToString(" / ")}")
                    }
                }
            }
        }

        return ParsedTimetableResult(
            semesterName = semesterName,
            studentName = studentName,
            remark = remark,
            courses = courses,
            warnings = warnings
        )
    }

    private fun parseHeaderMeta(preText: String): Pair<String, String> {
        val firstLine = preText.lines().firstOrNull { it.isNotBlank() }?.trim().orEmpty()
        val match = HEADER_SEMESTER_REGEX.find(firstLine)
        return if (match != null) {
            match.groupValues[1].trim() to match.groupValues[2].trim()
        } else {
            val sem = Regex("""\d{4}-\d{4}-\d+""").find(preText)?.value.orEmpty()
            sem to ""
        }
    }

    private fun matchDayOfWeek(text: String): Int? {
        val cleaned = text.trim()
        return DAY_COLUMN_MAP.firstOrNull { (_, keywords) ->
            keywords.any { cleaned.contains(it, ignoreCase = true) }
        }?.first
    }

    private fun parseRowSectionRange(firstCell: String): Pair<Int, Int> {
        val match = SECTION_HEADER_REGEX.find(firstCell)
        if (match != null) {
            val start = match.groupValues[1].toIntOrNull() ?: 1
            val end = match.groupValues[2].toIntOrNull() ?: start
            return start to maxOf(start, end)
        }
        return 1 to 2
    }

    private fun splitCellBlocks(cellText: String): List<List<String>> {
        val blocks = mutableListOf<List<String>>()
        var current = mutableListOf<String>()
        for (rawLine in cellText.lines()) {
            val line = rawLine.trim()
            if (line.isEmpty()) continue
            if (COURSE_DIVIDER_REGEX.matches(line)) {
                if (current.isNotEmpty()) {
                    blocks.add(current)
                    current = mutableListOf()
                }
            } else {
                current.add(line)
            }
        }
        if (current.isNotEmpty()) {
            blocks.add(current)
        }
        return blocks
    }

    private fun parseCourseBlock(
        lines: List<String>,
        dayOfWeek: Int,
        fallbackRange: Pair<Int, Int>
    ): ParsedCourse? {
        if (lines.isEmpty()) return null

        val weekLineIdx = lines.indexOfFirst { WEEK_LINE_REGEX.matches(it) }
        if (weekLineIdx == -1) {
            // Fallback minimal block if no week pattern found
            val name = lines.first()
            return ParsedCourse(
                name = name,
                dayOfWeek = dayOfWeek,
                startSection = fallbackRange.first,
                endSection = fallbackRange.second,
                weeks = (1..18).toList(),
                weekDescription = "1-18周",
                teacher = "",
                location = lines.getOrNull(1).orEmpty(),
                classGroup = "",
                studentCount = null,
                colorIndex = colorIndexFor(name)
            )
        }

        val nameLines = if (weekLineIdx > 0) lines.subList(0, weekLineIdx) else listOf(lines.first())
        val courseName = nameLines.joinToString("").trim()
        val weekMatch = WEEK_LINE_REGEX.find(lines[weekLineIdx])!!
        val weekExpr = weekMatch.groupValues[1].trim()
        val sectionExpr = weekMatch.groupValues[2].trim()

        val weeks = parseWeeksExpression(weekExpr)
        val (startSection, endSection) = parseSections(sectionExpr, fallbackRange)

        var cursor = weekLineIdx + 1
        var teacher = ""
        if (cursor < lines.size) {
            val maybeTeacher = BRACKET_CONTENT_REGEX.find(lines[cursor])
            if (maybeTeacher != null && !lines[cursor].endsWith("人]")) {
                teacher = maybeTeacher.groupValues[1].trim()
                cursor++
            }
        }

        val remaining = if (cursor < lines.size) lines.subList(cursor, lines.size) else emptyList()
        var classGroup = ""
        var location = ""
        var studentCount: Int? = null

        when {
            remaining.size >= 2 -> {
                classGroup = remaining.dropLast(1).joinToString(" ").trim()
                val locLine = remaining.last()
                val (cleanedLoc, count) = extractTrailingStudentCount(locLine)
                location = cleanedLoc
                studentCount = count
            }
            remaining.size == 1 -> {
                // 4-line PE block like "体育课程-示例01班[40人]" vs single location line like "A101[50人]"
                val singleLine = remaining[0]
                val (cleaned, count) = extractTrailingStudentCount(singleLine)
                studentCount = count
                if (cleaned.contains("班") || cleaned.contains(courseName)) {
                    classGroup = cleaned
                    location = ""
                } else {
                    location = cleaned
                }
            }
        }

        return ParsedCourse(
            name = courseName,
            dayOfWeek = dayOfWeek,
            startSection = startSection,
            endSection = endSection,
            weeks = weeks,
            weekDescription = weekExpr,
            teacher = teacher,
            location = location,
            classGroup = classGroup,
            studentCount = studentCount,
            colorIndex = colorIndexFor(courseName)
        )
    }

    /**
     * Parses expressions like:
     * - "13-14周" -> [13, 14]
     * - "7-17 单周" -> [7, 9, 11, 13, 15, 17]
     * - "8-18 双周" -> [8, 10, 12, 14, 16, 18]
     * - "6-13;15-18周" -> [6..13, 15..18]
     * - "7-10;12;14-18周" -> [7,8,9,10,12,14,15,16,17,18]
     */
    fun parseWeeksExpression(expr: String): List<Int> {
        val parity = when {
            expr.contains("单周") -> 1
            expr.contains("双周") -> 0
            else -> null
        }
        val clean = expr
            .replace("单周", "")
            .replace("双周", "")
            .replace("周", "")
            .replace(" ", "")

        val result = sortedSetOf<Int>()
        clean.split(';', ',', '、').forEach { part ->
            if (part.isBlank()) return@forEach
            val rangeParts = part.split('-', '~')
            if (rangeParts.size == 2) {
                val start = rangeParts[0].toIntOrNull() ?: return@forEach
                val end = rangeParts[1].toIntOrNull() ?: return@forEach
                val lo = minOf(start, end)
                val hi = maxOf(start, end)
                for (w in lo..hi) {
                    if (parity == null || w % 2 == parity) {
                        result.add(w)
                    }
                }
            } else {
                part.toIntOrNull()?.let { w ->
                    if (parity == null || w % 2 == parity) {
                        result.add(w)
                    }
                }
            }
        }
        return result.toList()
    }

    private fun parseSections(sectionExpr: String, fallback: Pair<Int, Int>): Pair<Int, Int> {
        if (sectionExpr.isBlank()) return fallback
        val nums = sectionExpr.split(',')
            .mapNotNull { it.trim().toIntOrNull() }
        return if (nums.isNotEmpty()) {
            nums.min() to nums.max()
        } else {
            fallback
        }
    }

    private fun extractTrailingStudentCount(line: String): Pair<String, Int?> {
        val match = STUDENT_COUNT_SUFFIX_REGEX.find(line)
        return if (match != null) {
            val count = match.groupValues[1].toIntOrNull()
            val cleaned = line.removeRange(match.range).trim()
            cleaned to count
        } else {
            line.trim() to null
        }
    }

    fun colorIndexFor(courseName: String): Int {
        return (courseName.hashCode() and 0x7fffffff) % 12
    }

    private fun isRtf(bytes: ByteArray): Boolean {
        val probe = String(bytes, 0, minOf(bytes.size, 64), Charsets.ISO_8859_1)
            .trimStart('\uFEFF', ' ', '\t', '\r', '\n')
        return probe.startsWith("{\\rtf")
    }

    private fun isZip(bytes: ByteArray): Boolean {
        return bytes.size >= 4 &&
            bytes[0] == 0x50.toByte() &&
            bytes[1] == 0x4B.toByte() &&
            bytes[2] == 0x03.toByte() &&
            bytes[3] == 0x04.toByte()
    }

    private fun isHtml(bytes: ByteArray): Boolean {
        val probe = String(bytes, 0, minOf(bytes.size, 2048), Charsets.ISO_8859_1).lowercase()
        return probe.contains("<html") || probe.contains("<table")
    }
}
