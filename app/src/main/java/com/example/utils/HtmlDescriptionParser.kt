package com.example.utils

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle

object HtmlDescriptionParser {

    private val boldSectionPrefixes = listOf(
        "shirt:",
        "dupatta:",
        "trouser:",
        "trousers:",
        "shalwar:",
        "fabric:",
        "material:",
        "work:",
        "embroidery:",
        "color:",
        "colour:",
        "size:",
        "length:",
        "style:",
        "package includes:",
        "includes:",
        "3 piece:",
        "2 piece:",
        "product details:",
        "care instructions:",
        "care:",
        "disclaimer:",
        "note:",
    )

    private val namedEntities = mapOf(
        "&nbsp;" to " ",
        "&amp;" to "&",
        "&lt;" to "<",
        "&gt;" to ">",
        "&quot;" to "\"",
        "&#39;" to "'",
        "&apos;" to "'",
        "&rsquo;" to "’",
        "&lsquo;" to "‘",
        "&rdquo;" to "”",
        "&ldquo;" to "“",
        "&ndash;" to "–",
        "&mdash;" to "—",
        "&bull;" to "•",
        "&middot;" to "·",
        "&times;" to "×",
        "&trade;" to "™",
        "&reg;" to "®",
        "&copy;" to "©",
    )

    private data class StyledSegment(
        val text: String,
        val isBold: Boolean,
    )

    private data class ParsedLine(
        val segments: List<StyledSegment>,
        val isBullet: Boolean,
        val isHeading: Boolean,
    )

    /**
     * Converts Shopify product `descriptionHtml` (or plain description fallback) into
     * clean structured multi-line text matching dawooddesigners.com's website layout.
     */
    fun formatToStructuredText(html: String, plainFallback: String = ""): String {
        val lines = parseLines(html, plainFallback)
        return lines.joinToString("\n") { line ->
            val joined = line.segments.joinToString("") { it.text }.trim()
            if (line.isBullet) "• $joined" else joined
        }.trim()
    }

    /**
     * Renders Shopify product `descriptionHtml` (or plain description fallback) as an
     * AnnotatedString preserving headings, bold labels (e.g. Shirt, Dupatta, Trouser),
     * bulleted lists (`•`), and clean paragraph spacing.
     */
    fun toAnnotatedString(html: String, plainFallback: String = ""): AnnotatedString {
        val lines = parseLines(html, plainFallback)
        if (lines.isEmpty()) return AnnotatedString("")

        return buildAnnotatedString {
            lines.forEachIndexed { index, line ->
                if (line.isBullet) {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                        append("•  ")
                    }
                }
                line.segments.forEach { seg ->
                    if (seg.isBold || line.isHeading) {
                        withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                            append(seg.text)
                        }
                    } else {
                        append(seg.text)
                    }
                }
                if (index < lines.lastIndex) {
                    append("\n")
                    if (line.isHeading) append("\n")
                }
            }
        }
    }

    private fun parseLines(html: String, plainFallback: String): List<ParsedLine> {
        val source = html.trim().ifBlank { plainFallback.trim() }
        if (source.isBlank()) return emptyList()

        // Strip script/style blocks completely before tokenizing
        val sanitized = source
            .replace(Regex("""<(script|style)[^>]*>[\s\S]*?</\1>""", RegexOption.IGNORE_CASE), "")
            .replace("\r\n", "\n")
            .replace("\r", "\n")

        // Normalize block boundaries into markers
        var normalized = sanitized
            .replace(Regex("""<br\s*/?>""", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("""</?(p|div|section|article|tr)[^>]*>""", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("""</?(ul|ol|table|tbody|thead)[^>]*>""", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("""<t[dh][^>]*>""", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("""</t[dh]>""", RegexOption.IGNORE_CASE), "  ")
            .replace(Regex("""<li[^>]*>""", RegexOption.IGNORE_CASE), "\n@@BULLET@@")
            .replace(Regex("""</li>""", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("""<h[1-6][^>]*>""", RegexOption.IGNORE_CASE), "\n@@HEADING@@")
            .replace(Regex("""</h[1-6]>""", RegexOption.IGNORE_CASE), "@@/HEADING@@\n")
            .replace(Regex("""<(strong|b)(?:\s+[^>]*)?>""", RegexOption.IGNORE_CASE), "@@B@@")
            .replace(Regex("""</(strong|b)>""", RegexOption.IGNORE_CASE), "@@/B@@")

        // Remove any remaining HTML tags & decode entities
        normalized = decodeHtmlEntities(normalized.replace(Regex("<[^>]+>"), ""))

        val rawLines = normalized.split("\n")
        val result = mutableListOf<ParsedLine>()

        for (rawLine in rawLines) {
            val trimmed = rawLine.replace(Regex("[ \\t]+"), " ").trim()
            if (trimmed.isBlank()) continue

            var work = trimmed
            val isBullet = work.startsWith("@@BULLET@@") || work.startsWith("•") || work.startsWith("- ")
            work = work.removePrefix("@@BULLET@@").removePrefix("•").trimStart()
            if (work.startsWith("- ")) {
                work = work.removePrefix("- ").trimStart()
            }

            val isHeading = work.contains("@@HEADING@@")
            work = work.replace("@@HEADING@@", "").replace("@@/HEADING@@", "").trim()
            if (work.isBlank()) continue

            val segments = parseBoldSegments(work)
            if (segments.isNotEmpty()) {
                result += ParsedLine(
                    segments = autoBoldLeadingLabelIfNeeded(segments),
                    isBullet = isBullet,
                    isHeading = isHeading,
                )
            }
        }
        return result
    }

    private fun parseBoldSegments(input: String): List<StyledSegment> {
        val segments = mutableListOf<StyledSegment>()
        var cursor = 0
        var bold = false
        while (cursor < input.length) {
            val nextStart = input.indexOf("@@B@@", cursor)
            val nextEnd = input.indexOf("@@/B@@", cursor)
            val nextMarker = listOf(nextStart, nextEnd).filter { it >= 0 }.minOrNull()
            if (nextMarker == null) {
                val tail = input.substring(cursor)
                if (tail.isNotEmpty()) segments += StyledSegment(tail, bold)
                break
            }
            if (nextMarker > cursor) {
                segments += StyledSegment(input.substring(cursor, nextMarker), bold)
            }
            if (nextMarker == nextStart) {
                bold = true
                cursor = nextMarker + "@@B@@".length
            } else {
                bold = false
                cursor = nextMarker + "@@/B@@".length
            }
        }
        return segments
    }

    private fun autoBoldLeadingLabelIfNeeded(segments: List<StyledSegment>): List<StyledSegment> {
        if (segments.size != 1 || segments[0].isBold) return segments
        val text = segments[0].text
        val lower = text.lowercase()
        val matchedPrefix = boldSectionPrefixes.firstOrNull { lower.startsWith(it) }
        if (matchedPrefix != null) {
            val splitIndex = matchedPrefix.length
            val labelPart = text.substring(0, splitIndex)
            val restPart = text.substring(splitIndex)
            return buildList {
                add(StyledSegment(labelPart, isBold = true))
                if (restPart.isNotEmpty()) add(StyledSegment(restPart, isBold = false))
            }
        }
        return segments
    }

    private fun decodeHtmlEntities(input: String): String {
        var output = input
        namedEntities.forEach { (entity, replacement) ->
            if (output.contains(entity, ignoreCase = true)) {
                output = output.replace(entity, replacement, ignoreCase = true)
            }
        }
        output = Regex("""&#(\d+);""").replace(output) { match ->
            val code = match.groupValues[1].toIntOrNull()
            if (code != null && code in 32..65535) code.toChar().toString() else ""
        }
        output = Regex("""&#x([0-9a-fA-F]+);""").replace(output) { match ->
            val code = match.groupValues[1].toIntOrNull(16)
            if (code != null && code in 32..65535) code.toChar().toString() else ""
        }
        return output
    }
}
