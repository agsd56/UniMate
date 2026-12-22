package com.unimate.campus.domain.parser

import org.w3c.dom.Element
import org.w3c.dom.Node
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Extracts table rows and surrounding paragraphs from a `.docx` (OOXML) Word file.
 */
object DocxTableExtractor {

    fun extract(bytes: ByteArray): ExtractedTableDocument {
        var documentXml: ByteArray? = null
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (entry.name == "word/document.xml") {
                    documentXml = zis.readBytes()
                    break
                }
                entry = zis.nextEntry
            }
        }
        val xmlBytes = documentXml
            ?: throw IllegalArgumentException("DOCX 文件缺少 word/document.xml")

        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true
        }
        val doc = factory.newDocumentBuilder().parse(ByteArrayInputStream(xmlBytes))
        val body = findFirstChildByLocalName(doc.documentElement, "body")
            ?: return ExtractedTableDocument("", emptyList(), "")

        val preLines = mutableListOf<String>()
        val postLines = mutableListOf<String>()
        val rows = mutableListOf<List<String>>()
        var seenTable = false

        val children = body.childNodes
        for (i in 0 until children.length) {
            val node = children.item(i)
            if (node.nodeType != Node.ELEMENT_NODE) continue
            val local = node.localName ?: node.nodeName
            when (local) {
                "p" -> {
                    val text = extractParagraphText(node).trim()
                    if (text.isNotEmpty()) {
                        if (seenTable) postLines.add(text) else preLines.add(text)
                    }
                }
                "tbl" -> {
                    seenTable = true
                    rows.addAll(extractTableRows(node))
                }
            }
        }

        return ExtractedTableDocument(
            preTableText = preLines.joinToString("\n"),
            rows = rows,
            postTableText = postLines.joinToString("\n")
        )
    }

    private fun extractTableRows(tableNode: Node): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val children = tableNode.childNodes
        for (i in 0 until children.length) {
            val rowNode = children.item(i)
            if (rowNode.nodeType == Node.ELEMENT_NODE && (rowNode.localName ?: rowNode.nodeName) == "tr") {
                val cells = mutableListOf<String>()
                val rowChildren = rowNode.childNodes
                for (j in 0 until rowChildren.length) {
                    val cellNode = rowChildren.item(j)
                    if (cellNode.nodeType == Node.ELEMENT_NODE && (cellNode.localName ?: cellNode.nodeName) == "tc") {
                        cells.add(extractCellText(cellNode))
                    }
                }
                if (cells.isNotEmpty()) rows.add(cells)
            }
        }
        return rows
    }

    private fun extractCellText(cellNode: Node): String {
        val paragraphs = mutableListOf<String>()
        val children = cellNode.childNodes
        for (i in 0 until children.length) {
            val node = children.item(i)
            if (node.nodeType == Node.ELEMENT_NODE && (node.localName ?: node.nodeName) == "p") {
                paragraphs.add(extractParagraphText(node).trimEnd())
            }
        }
        return paragraphs.joinToString("\n").trim()
    }

    private fun extractParagraphText(pNode: Node): String {
        val sb = StringBuilder()
        fun walk(node: Node) {
            if (node.nodeType == Node.ELEMENT_NODE) {
                when (node.localName ?: node.nodeName) {
                    "t" -> sb.append(node.textContent ?: "")
                    "br", "cr" -> sb.append('\n')
                    "tab" -> sb.append('\t')
                    else -> {
                        val list = node.childNodes
                        for (i in 0 until list.length) walk(list.item(i))
                    }
                }
            }
        }
        walk(pNode)
        return sb.toString()
    }

    private fun findFirstChildByLocalName(parent: Element, localName: String): Node? {
        val list = parent.childNodes
        for (i in 0 until list.length) {
            val node = list.item(i)
            if (node.nodeType == Node.ELEMENT_NODE && (node.localName ?: node.nodeName) == localName) {
                return node
            }
        }
        return null
    }
}
