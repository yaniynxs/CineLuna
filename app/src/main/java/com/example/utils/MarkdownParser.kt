package com.example.utils

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.sp

/**
 * MarkdownParser:
 * High-performance parser that transforms standard Markdown text into Compose [AnnotatedString]
 * and structured AST blocks for rich note formatting (bold, italics, headers, quotes, lists, code, etc.).
 */
object MarkdownParser {

    /**
     * Represents structured block elements in a Markdown document.
     */
    sealed class MarkdownBlock {
        data class Header(val level: Int, val text: String, val raw: String) : MarkdownBlock()
        data class Paragraph(val text: String) : MarkdownBlock()
        data class BlockQuote(val lines: List<String>) : MarkdownBlock()
        data class CodeBlock(val language: String?, val code: String) : MarkdownBlock()
        data class BulletListItem(val level: Int, val text: String) : MarkdownBlock()
        data class NumberedListItem(val number: Int, val text: String) : MarkdownBlock()
        data class TaskListItem(val isChecked: Boolean, val text: String) : MarkdownBlock()
        object HorizontalRule : MarkdownBlock()
    }

    /**
     * Parses a multi-line markdown string into a list of structured [MarkdownBlock] elements.
     */
    fun parseBlocks(markdown: String): List<MarkdownBlock> {
        if (markdown.isBlank()) return emptyList()

        val blocks = mutableListOf<MarkdownBlock>()
        val lines = markdown.lines()
        var i = 0

        while (i < lines.size) {
            val line = lines[i]
            val trimmed = line.trim()

            when {
                // Code block start
                trimmed.startsWith("```") -> {
                    val lang = trimmed.removePrefix("```").trim().ifBlank { null }
                    val codeLines = mutableListOf<String>()
                    i++
                    while (i < lines.size && !lines[i].trim().startsWith("```")) {
                        codeLines.add(lines[i])
                        i++
                    }
                    blocks.add(MarkdownBlock.CodeBlock(lang, codeLines.joinToString("\n")))
                }

                // Horizontal Rule
                trimmed == "---" || trimmed == "***" || trimmed == "___" -> {
                    blocks.add(MarkdownBlock.HorizontalRule)
                }

                // Headers (# H1 to ###### H6)
                trimmed.startsWith("###### ") -> {
                    blocks.add(MarkdownBlock.Header(6, trimmed.removePrefix("###### ").trim(), line))
                }
                trimmed.startsWith("##### ") -> {
                    blocks.add(MarkdownBlock.Header(5, trimmed.removePrefix("##### ").trim(), line))
                }
                trimmed.startsWith("#### ") -> {
                    blocks.add(MarkdownBlock.Header(4, trimmed.removePrefix("#### ").trim(), line))
                }
                trimmed.startsWith("### ") -> {
                    blocks.add(MarkdownBlock.Header(3, trimmed.removePrefix("### ").trim(), line))
                }
                trimmed.startsWith("## ") -> {
                    blocks.add(MarkdownBlock.Header(2, trimmed.removePrefix("## ").trim(), line))
                }
                trimmed.startsWith("# ") -> {
                    blocks.add(MarkdownBlock.Header(1, trimmed.removePrefix("# ").trim(), line))
                }

                // Blockquote
                trimmed.startsWith(">") -> {
                    val quoteLines = mutableListOf<String>()
                    while (i < lines.size && lines[i].trim().startsWith(">")) {
                        quoteLines.add(lines[i].trim().removePrefix(">").trimStart())
                        i++
                    }
                    blocks.add(MarkdownBlock.BlockQuote(quoteLines))
                    continue // Already advanced i
                }

                // Task list item: - [ ] or - [x]
                trimmed.startsWith("- [ ] ") || trimmed.startsWith("* [ ] ") -> {
                    blocks.add(MarkdownBlock.TaskListItem(false, trimmed.substring(6).trim()))
                }
                trimmed.startsWith("- [x] ", ignoreCase = true) || trimmed.startsWith("* [x] ", ignoreCase = true) -> {
                    blocks.add(MarkdownBlock.TaskListItem(true, trimmed.substring(6).trim()))
                }

                // Bullet list: - or * or •
                trimmed.startsWith("- ") || trimmed.startsWith("* ") || trimmed.startsWith("• ") -> {
                    val bulletText = trimmed.substring(2).trim()
                    val leadingSpaces = line.takeWhile { it == ' ' }.length
                    val level = leadingSpaces / 2
                    blocks.add(MarkdownBlock.BulletListItem(level, bulletText))
                }

                // Numbered list: 1. or 2.
                trimmed.matches(Regex("^\\d+\\.\\s+.*")) -> {
                    val dotIndex = trimmed.indexOf('.')
                    val num = trimmed.substring(0, dotIndex).toIntOrNull() ?: 1
                    val text = trimmed.substring(dotIndex + 1).trim()
                    blocks.add(MarkdownBlock.NumberedListItem(num, text))
                }

                // Empty line
                trimmed.isEmpty() -> {
                    // Skip consecutive blank lines
                }

                // Regular paragraph
                else -> {
                    blocks.add(MarkdownBlock.Paragraph(line))
                }
            }
            i++
        }

        return blocks
    }

    /**
     * Strips Markdown formatting syntax from raw text to produce clean plain text
     * suitable for summaries, search indexing, and accessibility screen readers.
     */
    fun extractPlainText(markdown: String): String {
        if (markdown.isBlank()) return ""
        var cleaned = markdown
            // Remove code blocks delimiters
            .replace(Regex("```[a-zA-Z0-9_-]*"), "")
            // Headers
            .replace(Regex("(?m)^#{1,6}\\s+"), "")
            // Task list markers
            .replace(Regex("(?m)^[-*+]\\s*\\[[ xX]\\]\\s*"), "")
            // Bullet / number markers
            .replace(Regex("(?m)^[-*+]\\s+"), "")
            .replace(Regex("(?m)^\\d+\\.\\s+"), "")
            // Blockquotes
            .replace(Regex("(?m)^>\\s*"), "")
            // Horizontal rule
            .replace(Regex("(?m)^---+$"), "")
            // Bold + Italic
            .replace(Regex("\\*\\*\\*(.*?)\\*\\*\\*"), "$1")
            .replace(Regex("___(.*?)___"), "$1")
            // Bold
            .replace(Regex("\\*\\*(.*?)\\*\\*"), "$1")
            .replace(Regex("__(.*?)__"), "$1")
            // Italic
            .replace(Regex("\\*(.*?)\\*"), "$1")
            .replace(Regex("_(.*?)_"), "$1")
            // Strikethrough
            .replace(Regex("~~(.*?)~~"), "$1")
            // Highlights
            .replace(Regex("==(.*?)=="), "$1")
            // Inline code
            .replace(Regex("`([^`]+)`"), "$1")
            // Links [text](url) -> text
            .replace(Regex("\\[([^\\]]+)\\]\\([^)]+\\)"), "$1")

        return cleaned.trim()
    }

    /**
     * Converts a markdown string into a styled Jetpack Compose [AnnotatedString]
     * supporting bold, italics, headers, code, strikethrough, highlights, and bullet points.
     */
    fun parseToAnnotatedString(
        markdown: String,
        primaryColor: Color = Color(0xFF38BDF8),
        codeColor: Color = Color(0xFFA5B4FC),
        codeBgColor: Color = Color(0xFF1E1B4B).copy(alpha = 0.6f),
        highlightBgColor: Color = Color(0xFFF59E0B).copy(alpha = 0.25f),
        quoteColor: Color = Color(0xFF94A3B8)
    ): AnnotatedString {
        if (markdown.isEmpty()) return AnnotatedString("")

        return buildAnnotatedString {
            val lines = markdown.lines()
            lines.forEachIndexed { index, line ->
                val trimmed = line.trim()

                when {
                    trimmed.startsWith("###### ") -> {
                        val headerText = trimmed.removePrefix("###### ").trim()
                        pushStyle(SpanStyle(fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = primaryColor))
                        appendInlineMarkdown(headerText, primaryColor, codeColor, codeBgColor, highlightBgColor)
                        pop()
                    }
                    trimmed.startsWith("##### ") -> {
                        val headerText = trimmed.removePrefix("##### ").trim()
                        pushStyle(SpanStyle(fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = primaryColor))
                        appendInlineMarkdown(headerText, primaryColor, codeColor, codeBgColor, highlightBgColor)
                        pop()
                    }
                    trimmed.startsWith("#### ") -> {
                        val headerText = trimmed.removePrefix("#### ").trim()
                        pushStyle(SpanStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = primaryColor))
                        appendInlineMarkdown(headerText, primaryColor, codeColor, codeBgColor, highlightBgColor)
                        pop()
                    }
                    trimmed.startsWith("### ") -> {
                        val headerText = trimmed.removePrefix("### ").trim()
                        pushStyle(SpanStyle(fontWeight = FontWeight.Bold, fontSize = 16.sp, color = primaryColor))
                        appendInlineMarkdown(headerText, primaryColor, codeColor, codeBgColor, highlightBgColor)
                        pop()
                    }
                    trimmed.startsWith("## ") -> {
                        val headerText = trimmed.removePrefix("## ").trim()
                        pushStyle(SpanStyle(fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = primaryColor))
                        appendInlineMarkdown(headerText, primaryColor, codeColor, codeBgColor, highlightBgColor)
                        pop()
                    }
                    trimmed.startsWith("# ") -> {
                        val headerText = trimmed.removePrefix("# ").trim()
                        pushStyle(SpanStyle(fontWeight = FontWeight.Black, fontSize = 22.sp, color = primaryColor))
                        appendInlineMarkdown(headerText, primaryColor, codeColor, codeBgColor, highlightBgColor)
                        pop()
                    }
                    trimmed.startsWith("> ") || trimmed == ">" -> {
                        val quoteText = trimmed.removePrefix(">").trim()
                        pushStyle(SpanStyle(fontStyle = FontStyle.Italic, color = quoteColor))
                        append("▎ ")
                        appendInlineMarkdown(quoteText, primaryColor, codeColor, codeBgColor, highlightBgColor)
                        pop()
                    }
                    trimmed.startsWith("- [ ] ") -> {
                        append("☐ ")
                        appendInlineMarkdown(trimmed.substring(6), primaryColor, codeColor, codeBgColor, highlightBgColor)
                    }
                    trimmed.startsWith("- [x] ", ignoreCase = true) -> {
                        pushStyle(SpanStyle(textDecoration = TextDecoration.LineThrough, color = Color(0xFF6EE7B7)))
                        append("☑ ")
                        appendInlineMarkdown(trimmed.substring(6), primaryColor, codeColor, codeBgColor, highlightBgColor)
                        pop()
                    }
                    trimmed.startsWith("- ") || trimmed.startsWith("* ") || trimmed.startsWith("• ") -> {
                        val bulletText = trimmed.substring(2)
                        pushStyle(SpanStyle(color = primaryColor, fontWeight = FontWeight.Bold))
                        append("• ")
                        pop()
                        appendInlineMarkdown(bulletText, primaryColor, codeColor, codeBgColor, highlightBgColor)
                    }
                    trimmed.matches(Regex("^\\d+\\.\\s+.*")) -> {
                        val dotIndex = trimmed.indexOf('.')
                        val numPart = trimmed.substring(0, dotIndex + 1)
                        val textPart = trimmed.substring(dotIndex + 1).trim()
                        pushStyle(SpanStyle(color = primaryColor, fontWeight = FontWeight.Bold))
                        append("$numPart ")
                        pop()
                        appendInlineMarkdown(textPart, primaryColor, codeColor, codeBgColor, highlightBgColor)
                    }
                    trimmed == "---" || trimmed == "***" -> {
                        pushStyle(SpanStyle(color = Color(0xFF475569)))
                        append("──────────────────────────────────")
                        pop()
                    }
                    else -> {
                        appendInlineMarkdown(line, primaryColor, codeColor, codeBgColor, highlightBgColor)
                    }
                }

                if (index < lines.size - 1) {
                    append("\n")
                }
            }
        }
    }

    /**
     * Parses inline markdown tokens:
     * - Bold + Italic: ***text*** or ___text___
     * - Bold: **text** or __text__
     * - Italic: *text* or _text_
     * - Strikethrough: ~~text~~
     * - Inline Code: `text`
     * - Highlights: ==text==
     * - Links: [label](url)
     */
    fun AnnotatedString.Builder.appendInlineMarkdown(
        text: String,
        primaryColor: Color = Color(0xFF38BDF8),
        codeColor: Color = Color(0xFFA5B4FC),
        codeBgColor: Color = Color(0xFF1E1B4B).copy(alpha = 0.6f),
        highlightBgColor: Color = Color(0xFFF59E0B).copy(alpha = 0.25f)
    ) {
        if (text.isEmpty()) return

        var i = 0
        val len = text.length

        while (i < len) {
            // 1. Inline Code: `code`
            if (text[i] == '`' && (i + 1 < len)) {
                val end = text.indexOf('`', i + 1)
                if (end != -1) {
                    val codeContent = text.substring(i + 1, end)
                    pushStyle(
                        SpanStyle(
                            fontFamily = FontFamily.Monospace,
                            color = codeColor,
                            background = codeBgColor,
                            fontSize = 13.sp
                        )
                    )
                    append(" $codeContent ")
                    pop()
                    i = end + 1
                    continue
                }
            }

            // 2. Bold + Italic: ***text***
            if (i + 2 < len && text.startsWith("***", i)) {
                val end = text.indexOf("***", i + 3)
                if (end != -1) {
                    pushStyle(SpanStyle(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic))
                    append(text.substring(i + 3, end))
                    pop()
                    i = end + 3
                    continue
                }
            }

            // 3. Bold: **text** or __text__
            if (i + 1 < len && (text.startsWith("**", i) || text.startsWith("__", i))) {
                val token = text.substring(i, i + 2)
                val end = text.indexOf(token, i + 2)
                if (end != -1) {
                    val boldContent = text.substring(i + 2, end)
                    pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
                    // Recursively handle italics inside bold if any
                    appendSubInline(boldContent, primaryColor)
                    pop()
                    i = end + 2
                    continue
                }
            }

            // 4. Strikethrough: ~~text~~
            if (i + 1 < len && text.startsWith("~~", i)) {
                val end = text.indexOf("~~", i + 2)
                if (end != -1) {
                    pushStyle(SpanStyle(textDecoration = TextDecoration.LineThrough))
                    append(text.substring(i + 2, end))
                    pop()
                    i = end + 2
                    continue
                }
            }

            // 5. Highlights: ==text==
            if (i + 1 < len && text.startsWith("==", i)) {
                val end = text.indexOf("==", i + 2)
                if (end != -1) {
                    pushStyle(SpanStyle(background = highlightBgColor, fontWeight = FontWeight.SemiBold))
                    append(text.substring(i + 2, end))
                    pop()
                    i = end + 2
                    continue
                }
            }

            // 6. Italic: *text* (avoiding bullet list start at index 0 followed by space)
            if (text[i] == '*' && i + 1 < len && text[i + 1] != ' ') {
                val end = text.indexOf('*', i + 1)
                if (end != -1 && (end + 1 >= len || text[end + 1] != '*')) {
                    val italicContent = text.substring(i + 1, end)
                    pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
                    append(italicContent)
                    pop()
                    i = end + 1
                    continue
                }
            }

            // 7. Italic: _text_
            if (text[i] == '_' && i + 1 < len && text[i + 1] != ' ') {
                val end = text.indexOf('_', i + 1)
                if (end != -1 && (end + 1 >= len || text[end + 1] != '_')) {
                    val italicContent = text.substring(i + 1, end)
                    pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
                    append(italicContent)
                    pop()
                    i = end + 1
                    continue
                }
            }

            // 8. Markdown Link: [label](url)
            if (text[i] == '[') {
                val closeBracket = text.indexOf(']', i + 1)
                if (closeBracket != -1 && closeBracket + 1 < len && text[closeBracket + 1] == '(') {
                    val closeParen = text.indexOf(')', closeBracket + 2)
                    if (closeParen != -1) {
                        val label = text.substring(i + 1, closeBracket)
                        pushStyle(
                            SpanStyle(
                                color = primaryColor,
                                textDecoration = TextDecoration.Underline,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                        append(label)
                        pop()
                        i = closeParen + 1
                        continue
                    }
                }
            }

            // Regular character
            append(text[i])
            i++
        }
    }

    private fun AnnotatedString.Builder.appendSubInline(text: String, primaryColor: Color) {
        var j = 0
        while (j < text.length) {
            if (text[j] == '*' && j + 1 < text.length) {
                val end = text.indexOf('*', j + 1)
                if (end != -1) {
                    pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
                    append(text.substring(j + 1, end))
                    pop()
                    j = end + 1
                    continue
                }
            }
            if (text[j] == '_' && j + 1 < text.length) {
                val end = text.indexOf('_', j + 1)
                if (end != -1) {
                    pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
                    append(text.substring(j + 1, end))
                    pop()
                    j = end + 1
                    continue
                }
            }
            append(text[j])
            j++
        }
    }
}
