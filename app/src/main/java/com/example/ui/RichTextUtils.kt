package com.example.ui

import android.graphics.Typeface
import android.text.Spanned
import android.text.style.StyleSpan
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.core.text.HtmlCompat

enum class RichFormatCommand {
    BOLD,
    ITALIC,
    BULLET_LIST,
    NUMBERED_LIST
}

object RichTextUtils {

    /**
     * Applies formatting command in the Create Question editor using readable inline syntax
     * (**bold**, _italic_, • bullets, 1. numbered) that converts cleanly to HTML on save.
     */
    fun applyFormat(current: TextFieldValue, command: RichFormatCommand): TextFieldValue {
        val text = current.text
        val selStart = current.selection.min.coerceIn(0, text.length)
        val selEnd = current.selection.max.coerceIn(0, text.length)

        return when (command) {
            RichFormatCommand.BOLD -> wrapSelection(text, selStart, selEnd, "**", "**", "bold text")
            RichFormatCommand.ITALIC -> wrapSelection(text, selStart, selEnd, "_", "_", "italic text")
            RichFormatCommand.BULLET_LIST -> insertListPrefix(text, selStart, selEnd, numbered = false)
            RichFormatCommand.NUMBERED_LIST -> insertListPrefix(text, selStart, selEnd, numbered = true)
        }
    }

    private fun wrapSelection(
        text: String,
        start: Int,
        end: Int,
        prefix: String,
        suffix: String,
        placeholder: String
    ): TextFieldValue {
        val selected = text.substring(start, end)
        return if (selected.isNotEmpty()) {
            val replacement = "$prefix$selected$suffix"
            val newText = text.replaceRange(start, end, replacement)
            TextFieldValue(newText, TextRange(start + replacement.length))
        } else {
            val replacement = "$prefix$placeholder$suffix"
            val newText = text.replaceRange(start, end, replacement)
            TextFieldValue(
                text = newText,
                selection = TextRange(start + prefix.length, start + prefix.length + placeholder.length)
            )
        }
    }

    private fun insertListPrefix(
        text: String,
        start: Int,
        end: Int,
        numbered: Boolean
    ): TextFieldValue {
        val selected = text.substring(start, end)
        if (selected.isNotEmpty()) {
            val lines = selected.split("\n")
            val formatted = lines.mapIndexed { idx, line ->
                val clean = line.trimStart()
                if (numbered) "${idx + 1}. $clean" else "• $clean"
            }.joinToString("\n")
            val newText = text.replaceRange(start, end, formatted)
            return TextFieldValue(newText, TextRange(start + formatted.length))
        }
        val needsNewline = start > 0 && text[start - 1] != '\n'
        val prefix = if (numbered) {
            val existingLines = text.substring(0, start).split("\n")
            val count = existingLines.count { it.trimStart().matches(Regex("^\\d+\\..*")) }
            "${if (needsNewline) "\n" else ""}${count + 1}. "
        } else {
            "${if (needsNewline) "\n" else ""}• "
        }
        val newText = text.replaceRange(start, end, prefix)
        return TextFieldValue(newText, TextRange(start + prefix.length))
    }

    /**
     * Converts editor text (**bold**, _italic_, • bullets, 1. numbered) to clean HTML
     * compatible with the Stitch web app JSON/ZIP schema.
     */
    fun editorTextToHtml(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        val lines = trimmed.split("\n")
        val sb = StringBuilder()
        var inUl = false
        var inOl = false

        fun closeLists() {
            if (inUl) {
                sb.append("</ul>")
                inUl = false
            }
            if (inOl) {
                sb.append("</ol>")
                inOl = false
            }
        }

        fun formatInline(line: String): String {
            var escaped = line
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
            escaped = escaped.replace(Regex("\\*\\*(.+?)\\*\\*")) { "<b>${it.groupValues[1]}</b>" }
            escaped = escaped.replace(Regex("_(.+?)_")) { "<i>${it.groupValues[1]}</i>" }
            return escaped
        }

        lines.forEachIndexed { index, line ->
            val t = line.trim()
            when {
                t.startsWith("• ") || t.startsWith("- ") -> {
                    if (inOl) {
                        sb.append("</ol>")
                        inOl = false
                    }
                    if (!inUl) {
                        sb.append("<ul>")
                        inUl = true
                    }
                    sb.append("<li>").append(formatInline(t.drop(2).trim())).append("</li>")
                }
                t.matches(Regex("^\\d+\\.\\s+.*")) -> {
                    if (inUl) {
                        sb.append("</ul>")
                        inUl = false
                    }
                    if (!inOl) {
                        sb.append("<ol>")
                        inOl = true
                    }
                    val content = t.replaceFirst(Regex("^\\d+\\.\\s+"), "")
                    sb.append("<li>").append(formatInline(content)).append("</li>")
                }
                else -> {
                    closeLists()
                    if (sb.isNotEmpty() && !sb.endsWith("</ul>") && !sb.endsWith("</ol>")) {
                        sb.append("<br>")
                    }
                    sb.append(formatInline(line))
                }
            }
        }
        closeLists()
        return sb.toString()
    }

    /**
     * Renders stored HTML (or plain text) into a Compose AnnotatedString with bold, italic,
     * and tidy bullet / numbered list formatting.
     */
    fun htmlToAnnotatedString(rawHtml: String): AnnotatedString {
        if (rawHtml.isBlank()) return AnnotatedString("")

        // Pre-process <ol><li> and <ul><li> cleanly so numbers and bullets display predictably
        var processed = rawHtml
            .replace(Regex("<ul[^>]*>", RegexOption.IGNORE_CASE), "")
            .replace(Regex("</ul>", RegexOption.IGNORE_CASE), "")

        // Replace <ol> blocks with numbered prefixes
        processed = Regex("<ol[^>]*>(.*?)</ol>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
            .replace(processed) { match ->
                var counter = 0
                Regex("<li[^>]*>(.*?)</li>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
                    .replace(match.groupValues[1]) { liMatch ->
                        counter++
                        "<br>$counter. ${liMatch.groupValues[1]}"
                    }
            }

        processed = Regex("<li[^>]*>(.*?)</li>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
            .replace(processed) { match ->
                "<br>• ${match.groupValues[1]}"
            }

        val spanned: Spanned = HtmlCompat.fromHtml(processed, HtmlCompat.FROM_HTML_MODE_COMPACT)
        val plain = spanned.toString().trim()

        return buildAnnotatedString {
            append(plain)
            val styleSpans = spanned.getSpans(0, spanned.length, StyleSpan::class.java)
            val offsetShift = spanned.toString().indexOf(plain).coerceAtLeast(0)
            styleSpans.forEach { span ->
                val start = (spanned.getSpanStart(span) - offsetShift).coerceIn(0, plain.length)
                val end = (spanned.getSpanEnd(span) - offsetShift).coerceIn(0, plain.length)
                if (start < end) {
                    when (span.style) {
                        Typeface.BOLD -> addStyle(SpanStyle(fontWeight = FontWeight.Bold), start, end)
                        Typeface.ITALIC -> addStyle(SpanStyle(fontStyle = FontStyle.Italic), start, end)
                        Typeface.BOLD_ITALIC -> addStyle(
                            SpanStyle(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic),
                            start,
                            end
                        )
                    }
                }
            }
        }
    }
}
