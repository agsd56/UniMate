package com.unimate.campus.domain.parser

import java.nio.charset.Charset

/**
 * Fallback extractor for school systems that export HTML tables renamed with a `.doc` or `.xls` extension.
 */
object HtmlTableExtractor {

    private val CHARSET_REGEX = Regex("""charset\s*=\s*["']?([A-Za-z0-9\-_]+)""", RegexOption.IGNORE_CASE)
    private val STRIP_STYLE_SCRIPT = Regex("""<(style|script)\b[^>]*>[\s\S]*?</\1>""", RegexOption.IGNORE_CASE)
    private val TABLE_REGEX = Regex("""<table\b[^>]*>([\s\S]*?)</table>""", RegexOption.IGNORE_CASE)
    private val TR_REGEX = Regex("""<tr\b[^>]*>([\s\S]*?)</tr>""", RegexOption.IGNORE_CASE)
    private val TD_REGEX = Regex("""<(td|th)\b[^>]*>([\s\S]*?)</\1>""", RegexOption.IGNORE_CASE)
    private val LINE_BREAK_TAG = Regex("""<(br|hr)\s*/?>|</(p|div|li|h[1-6])>""", RegexOption.IGNORE_CASE)
    private val ANY_TAG = Regex("""<[^>]+>""")

    fun extract(bytes: ByteArray): ExtractedTableDocument {
        val asciiProbe = String(bytes, 0, minOf(bytes.size, 2048), Charsets.ISO_8859_1)
        val detectedCharset = CHARSET_REGEX.find(asciiProbe)?.groupValues?.getOrNull(1)?.let { name ->
            runCatching { Charset.forName(name) }.getOrNull()
        }
        val raw = if (detectedCharset != null) {
            String(bytes, detectedCharset)
        } else {
            val utf8 = String(bytes, Charsets.UTF_8)
            if (utf8.contains('\uFFFD')) {
                String(bytes, runCatching { Charset.forName("GBK") }.getOrDefault(Charsets.UTF_8))
            } else {
                utf8
            }
        }

        val cleaned = STRIP_STYLE_SCRIPT.replace(raw, "")
        val tableMatch = TABLE_REGEX.find(cleaned)
            ?: return ExtractedTableDocument(htmlToText(cleaned), emptyList(), "")

        val preText = htmlToText(cleaned.substring(0, tableMatch.range.first))
        val postText = htmlToText(cleaned.substring(tableMatch.range.last + 1))

        val rows = mutableListOf<List<String>>()
        TR_REGEX.findAll(tableMatch.groupValues[1]).forEach { tr ->
            val cells = TD_REGEX.findAll(tr.groupValues[1])
                .map { htmlToText(it.groupValues[2]) }
                .toList()
            if (cells.isNotEmpty()) {
                rows.add(cells)
            }
        }

        return ExtractedTableDocument(
            preTableText = preText,
            rows = rows,
            postTableText = postText
        )
    }

    private fun htmlToText(html: String): String {
        val withNewlines = LINE_BREAK_TAG.replace(html, "\n")
        val noTags = ANY_TAG.replace(withNewlines, "")
        return unescapeEntities(noTags)
            .lines()
            .map { it.trim() }
            .filterIndexed { idx, line -> line.isNotEmpty() || idx > 0 }
            .joinToString("\n")
            .trim()
    }

    private fun unescapeEntities(text: String): String {
        return text
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&ldquo;", "“")
            .replace("&rdquo;", "”")
    }
}
