package com.unimate.campus.domain.parser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class TimetableFileParserTest {

    private fun rtfUnicode(text: String): String = buildString {
        for (ch in text) {
            if (ch.code < 128) {
                append(ch)
            } else {
                val signed = if (ch.code > 32767) ch.code - 65536 else ch.code
                append("\\u").append(signed).append('?')
            }
        }
    }

    @Test
    fun parsesSyntheticRtfTableAccurately() {
        val rtf = buildString {
            append("{\\rtf1\\ansi\\deff0\n")
            append(rtfUnicode("2026-2027-1  示例同学 课表信息")).append("\\par\n")
            append("\\trowd\\cellx2000\\cellx5000\\cellx8000\n")
            append("\\intbl ").append(rtfUnicode("节次/星期")).append("\\cell ")
            append(rtfUnicode("星期一")).append("\\cell ")
            append(rtfUnicode("星期二")).append("\\cell\\row\n")
            append("\\trowd\\cellx2000\\cellx5000\\cellx8000\n")
            append("\\intbl ").append(rtfUnicode("第1-2节")).append("\\cell ")
            append(rtfUnicode("高等数学")).append("\\line ")
            append(rtfUnicode("1-15 单周[1,2]")).append("\\line ")
            append(rtfUnicode("[王老师]")).append("\\line ")
            append(rtfUnicode("示例1班")).append("\\line ")
            append(rtfUnicode("A101[60人]")).append("\\line ")
            append("------------\\line ")
            append(rtfUnicode("大学物理")).append("\\line ")
            append(rtfUnicode("2-16 双周[1,2]")).append("\\line ")
            append(rtfUnicode("[李老师]")).append("\\line ")
            append(rtfUnicode("示例1班")).append("\\line ")
            append(rtfUnicode("B203[55人]")).append("\\cell ")
            append(rtfUnicode("体育课程")).append("\\line ")
            append(rtfUnicode("6-10;12;14-16周[1,2]")).append("\\line ")
            append(rtfUnicode("[赵老师]")).append("\\line ")
            append(rtfUnicode("体育课程-示例01班[40人]")).append("\\cell\\row\n")
            append(rtfUnicode("备注：本表为单元测试虚构数据")).append("\\par\n")
            append("}")
        }.toByteArray(Charsets.ISO_8859_1)

        val result = TimetableFileParser.parse(rtf)
        assertEquals("2026-2027-1", result.semesterName)
        assertEquals("示例同学", result.studentName)
        assertTrue(result.remark.contains("单元测试虚构数据"))
        assertEquals(3, result.courses.size)

        val oddMath = result.courses.first { it.name == "高等数学" }
        assertEquals(listOf(1, 3, 5, 7, 9, 11, 13, 15), oddMath.weeks)
        assertEquals("A101", oddMath.location)
        assertEquals(60, oddMath.studentCount)

        val evenPhysics = result.courses.first { it.name == "大学物理" }
        assertEquals(listOf(2, 4, 6, 8, 10, 12, 14, 16), evenPhysics.weeks)
        assertEquals("B203", evenPhysics.location)

        val pe = result.courses.first { it.name == "体育课程" }
        assertEquals(listOf(6, 7, 8, 9, 10, 12, 14, 15, 16), pe.weeks)
        assertEquals("", pe.location)
        assertEquals(40, pe.studentCount)
    }

    @Test
    fun parsesHtmlFallbackTable() {
        val html = """
            <html><body>
            <p>2026-2027-2  张三 课表信息</p>
            <table>
              <tr><th>节次/星期</th><th>星期一</th><th>星期二</th></tr>
              <tr>
                <td>第1-2节</td>
                <td>高等数学<br/>1-16周[1,2]<br/>[王老师]<br/>计科1班<br/>A101[60人]</td>
                <td></td>
              </tr>
            </table>
            </body></html>
        """.trimIndent().toByteArray(Charsets.UTF_8)

        val result = TimetableFileParser.parse(html)
        assertEquals("2026-2027-2", result.semesterName)
        assertEquals("张三", result.studentName)
        assertEquals(1, result.courses.size)
        assertEquals("高等数学", result.courses[0].name)
        assertEquals((1..16).toList(), result.courses[0].weeks)
        assertEquals("A101", result.courses[0].location)
    }

    @Test
    fun parsesDocxFallbackTable() {
        val docXml = """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
              <w:body>
                <w:p><w:r><w:t>2026-2027-1  李四 课表信息</w:t></w:r></w:p>
                <w:tbl>
                  <w:tr>
                    <w:tc><w:p><w:r><w:t>节次/星期</w:t></w:r></w:p></w:tc>
                    <w:tc><w:p><w:r><w:t>星期一</w:t></w:r></w:p></w:tc>
                  </w:tr>
                  <w:tr>
                    <w:tc><w:p><w:r><w:t>第3-4节</w:t></w:r></w:p></w:tc>
                    <w:tc>
                      <w:p><w:r><w:t>大学物理</w:t></w:r></w:p>
                      <w:p><w:r><w:t>3-12 单周[3,4]</w:t></w:r></w:p>
                      <w:p><w:r><w:t>[陈老师]</w:t></w:r></w:p>
                      <w:p><w:r><w:t>物理201[45人]</w:t></w:r></w:p>
                    </w:tc>
                  </w:tr>
                </w:tbl>
              </w:body>
            </w:document>
        """.trimIndent()

        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            zos.putNextEntry(ZipEntry("word/document.xml"))
            zos.write(docXml.toByteArray(Charsets.UTF_8))
            zos.closeEntry()
        }

        val result = TimetableFileParser.parse(baos.toByteArray())
        assertEquals("2026-2027-1", result.semesterName)
        assertEquals("李四", result.studentName)
        assertEquals(1, result.courses.size)
        assertEquals("大学物理", result.courses[0].name)
        assertEquals(listOf(3, 5, 7, 9, 11), result.courses[0].weeks)
        assertEquals(3, result.courses[0].startSection)
        assertEquals(4, result.courses[0].endSection)
        assertEquals("物理201", result.courses[0].location)
    }
}
