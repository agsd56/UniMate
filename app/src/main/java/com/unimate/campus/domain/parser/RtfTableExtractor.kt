package com.unimate.campus.domain.parser

import java.io.ByteArrayOutputStream
import java.nio.charset.Charset

/**
 * Pure-Kotlin state-machine RTF extractor tailored for school timetable `.doc` exports
 * (including iText RTF exports that store Chinese text as signed 16-bit `\uN?` escapes).
 */
object RtfTableExtractor {

    private val IGNORED_DESTINATIONS = setOf(
        "fonttbl", "colortbl", "stylesheet", "info", "pict", "object",
        "listtable", "listoverridetable", "revtbl", "rsidtbl", "generator",
        "header", "footer", "headerl", "headerr", "headerf", "footerl",
        "footerr", "footerf", "footnote", "xe", "tc", "rxe", "bkmkstart", "bkmkend",
        "fldinst", "datafield", "themedata", "colorschememapping", "latentstyles",
        "datastore", "xmlnstbl"
    )

    private data class GroupState(
        val ucSkip: Int,
        val ignoreOutput: Boolean
    )

    fun extract(bytes: ByteArray): ExtractedTableDocument {
        val text = String(bytes, Charsets.ISO_8859_1)
        val preBuffer = StringBuilder()
        val postBuffer = StringBuilder()
        val cellBuffer = StringBuilder()
        val rows = mutableListOf<List<String>>()
        var currentRow = mutableListOf<String>()
        var hasSeenTableRow = false
        var inTableRow = false

        val stack = ArrayDeque<GroupState>()
        var ucSkip = 1
        var ignoreOutput = false
        var codePage = 1252
        val hexBuffer = ByteArrayOutputStream()

        fun activeTarget(): StringBuilder {
            return when {
                inTableRow -> cellBuffer
                hasSeenTableRow -> postBuffer
                else -> preBuffer
            }
        }

        fun flushHex() {
            if (hexBuffer.size() > 0) {
                if (!ignoreOutput) {
                    val charset = charsetForCodePage(codePage)
                    activeTarget().append(String(hexBuffer.toByteArray(), charset))
                }
                hexBuffer.reset()
            }
        }

        var i = 0
        val len = text.length
        while (i < len) {
            val ch = text[i]
            when (ch) {
                '{' -> {
                    flushHex()
                    stack.addLast(GroupState(ucSkip = ucSkip, ignoreOutput = ignoreOutput))
                    i++
                }
                '}' -> {
                    flushHex()
                    if (stack.isNotEmpty()) {
                        val prev = stack.removeLast()
                        ucSkip = prev.ucSkip
                        ignoreOutput = prev.ignoreOutput
                    }
                    i++
                }
                '\\' -> {
                    if (i + 1 >= len) break
                    val next = text[i + 1]
                    when (next) {
                        '\\', '{', '}' -> {
                            flushHex()
                            if (!ignoreOutput) activeTarget().append(next)
                            i += 2
                        }
                        '*' -> {
                            flushHex()
                            ignoreOutput = true
                            i += 2
                        }
                        '\'' -> {
                            if (i + 3 < len) {
                                val hex = text.substring(i + 2, i + 4).toIntOrNull(16)
                                if (hex != null) {
                                    if (!ignoreOutput) hexBuffer.write(hex)
                                    i += 4
                                } else {
                                    i += 2
                                }
                            } else {
                                i += 2
                            }
                        }
                        '~' -> {
                            flushHex()
                            if (!ignoreOutput) activeTarget().append('\u00A0')
                            i += 2
                        }
                        '_' -> {
                            flushHex()
                            if (!ignoreOutput) activeTarget().append('-')
                            i += 2
                        }
                        '-' -> {
                            flushHex()
                            i += 2
                        }
                        '\r', '\n' -> {
                            flushHex()
                            if (!ignoreOutput) activeTarget().append('\n')
                            i += 2
                        }
                        else -> {
                            if (next.isLetter()) {
                                var j = i + 1
                                while (j < len && text[j].isLetter()) j++
                                val word = text.substring(i + 1, j)

                                val paramStart = j
                                if (j < len && (text[j] == '-' || text[j].isDigit())) {
                                    if (text[j] == '-') j++
                                    val digitsStart = j
                                    while (j < len && text[j].isDigit()) j++
                                    if (j == digitsStart) {
                                        j = paramStart
                                    }
                                }
                                val paramStr = text.substring(paramStart, j)
                                val param: Int? = if (paramStr.isNotEmpty() && paramStr != "-") {
                                    paramStr.toIntOrNull()
                                } else {
                                    null
                                }
                                if (j < len && text[j] == ' ') j++
                                i = j

                                if (word != "u") {
                                    flushHex()
                                }

                                if (word in IGNORED_DESTINATIONS) {
                                    ignoreOutput = true
                                    continue
                                }

                                when (word) {
                                    "ansicpg" -> if (param != null) codePage = param
                                    "uc" -> if (param != null) ucSkip = param.coerceAtLeast(0)
                                    "u" -> {
                                        flushHex()
                                        if (param != null) {
                                            val codeUnit = if (param < 0) param + 65536 else param
                                            if (!ignoreOutput) {
                                                activeTarget().append(codeUnit.toChar())
                                            }
                                            i = skipFallbackChars(text, i, ucSkip)
                                        }
                                    }
                                    "trowd" -> {
                                        inTableRow = true
                                        hasSeenTableRow = true
                                    }
                                    "intbl" -> {
                                        inTableRow = true
                                        hasSeenTableRow = true
                                    }
                                    "cell" -> {
                                        if (!ignoreOutput) {
                                            inTableRow = true
                                            hasSeenTableRow = true
                                            currentRow.add(cleanCellText(cellBuffer.toString()))
                                            cellBuffer.setLength(0)
                                        }
                                    }
                                    "row" -> {
                                        if (!ignoreOutput) {
                                            if (cellBuffer.isNotBlank()) {
                                                currentRow.add(cleanCellText(cellBuffer.toString()))
                                                cellBuffer.setLength(0)
                                            }
                                            if (currentRow.isNotEmpty()) {
                                                rows.add(currentRow)
                                                currentRow = mutableListOf()
                                            }
                                            inTableRow = false
                                        }
                                    }
                                    "par", "line" -> {
                                        if (!ignoreOutput) activeTarget().append('\n')
                                    }
                                    "tab" -> {
                                        if (!ignoreOutput) activeTarget().append('\t')
                                    }
                                    "emdash" -> if (!ignoreOutput) activeTarget().append('\u2014')
                                    "endash" -> if (!ignoreOutput) activeTarget().append('\u2013')
                                    "lquote" -> if (!ignoreOutput) activeTarget().append('\u2018')
                                    "rquote" -> if (!ignoreOutput) activeTarget().append('\u2019')
                                    "ldblquote" -> if (!ignoreOutput) activeTarget().append('\u201C')
                                    "rdblquote" -> if (!ignoreOutput) activeTarget().append('\u201D')
                                }
                            } else {
                                i += 2
                            }
                        }
                    }
                }
                '\r', '\n' -> {
                    i++
                }
                else -> {
                    flushHex()
                    if (!ignoreOutput) {
                        activeTarget().append(ch)
                    }
                    i++
                }
            }
        }
        flushHex()
        if (currentRow.isNotEmpty()) {
            rows.add(currentRow)
        }

        return ExtractedTableDocument(
            preTableText = preBuffer.toString().trim(),
            rows = rows,
            postTableText = postBuffer.toString().trim()
        )
    }

    private fun skipFallbackChars(text: String, startIndex: Int, count: Int): Int {
        var idx = startIndex
        var remaining = count
        while (remaining > 0 && idx < text.length) {
            val c = text[idx]
            if (c == '\\') {
                if (idx + 3 < text.length && text[idx + 1] == '\'') {
                    idx += 4
                    remaining--
                } else {
                    break
                }
            } else if (c == '{' || c == '}') {
                break
            } else if (c == '\r' || c == '\n') {
                idx++
            } else {
                idx++
                remaining--
            }
        }
        return idx
    }

    private fun cleanCellText(raw: String): String {
        return raw.lines()
            .map { it.trimEnd() }
            .joinToString("\n")
            .trim()
    }

    private fun charsetForCodePage(cp: Int): Charset {
        return when (cp) {
            936 -> runCatching { Charset.forName("GBK") }.getOrDefault(Charsets.UTF_8)
            950 -> runCatching { Charset.forName("Big5") }.getOrDefault(Charsets.UTF_8)
            65001 -> Charsets.UTF_8
            else -> Charsets.ISO_8859_1
        }
    }
}
