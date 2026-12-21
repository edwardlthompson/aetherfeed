package org.aetherfeed.shared.domain.news

/**
 * Converts HTML fragments (feed summaries, article bodies) into readable plain text.
 *
 * Pure string handling with no platform imports, so Android and Desktop can share it.
 * Entities are decoded exactly once: a single pass over the text with one Regex and a
 * replacement lambda, so "&amp;lt;" becomes "&lt;" and is never decoded a second time.
 */
object HtmlText {

    private val NAMED_ENTITIES = mapOf(
        "amp" to "&",
        "lt" to "<",
        "gt" to ">",
        "quot" to "\"",
        "apos" to "'",
        "nbsp" to " ",
        "bull" to "\u2022",
        "mdash" to "\u2014",
        "ndash" to "\u2013",
        "hellip" to "\u2026",
        "lsquo" to "\u2018",
        "rsquo" to "\u2019",
        "ldquo" to "\u201C",
        "rdquo" to "\u201D",
    )

    private const val LINE_BREAK = "\n"

    private val BLOCKS_TO_DROP = Regex(
        "(?is)<(script|style|noscript)\\b[^>]*>.*?</\\1\\s*>",
    )
    private val BREAK_TAG = Regex("(?i)<br\\b[^>]*/?>")
    private val CLOSING_BLOCK = Regex(
        "(?i)</(p|div|li|h[1-6]|tr)\\s*>",
    )
    private val ANY_TAG = Regex("(?s)<[^>]*>")
    private val ENTITY = Regex("&(#(?:[xX][0-9a-fA-F]+|[0-9]+)|[a-zA-Z][a-zA-Z0-9]*);")
    private val HORIZONTAL_SPACE = Regex("[ \\t]+")

    fun toPlainText(html: String?): String {
        if (html.isNullOrEmpty()) return ""

        var text = BLOCKS_TO_DROP.replace(html, "")
        text = BREAK_TAG.replace(text, LINE_BREAK)
        text = CLOSING_BLOCK.replace(text, LINE_BREAK)
        text = ANY_TAG.replace(text, "")
        text = decodeEntities(text)
        text = HORIZONTAL_SPACE.replace(text, " ")

        return text
            .split('\n', '\r')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString("\n")
            .trim()
    }

    /** Decode HTML entities exactly once, so "&amp;lt;" becomes "&lt;". */
    fun decodeEntities(text: String): String =
        ENTITY.replace(text) { match ->
            val token = match.groupValues[1]
            when {
                token.startsWith("#x") || token.startsWith("#X") -> {
                    val codePoint = token.substring(2).toIntOrNull(16)
                    codePointToText(codePoint, match.value)
                }
                token.startsWith("#") -> {
                    val codePoint = token.substring(1).toIntOrNull(10)
                    codePointToText(codePoint, match.value)
                }
                else -> NAMED_ENTITIES[token.lowercase()] ?: match.value
            }
        }

    /** Remove page-chrome elements (header, nav, footer, aside, button, svg, dialog) with their content. */
    fun stripPageChrome(html: String): String {
        val chromeRegex = Regex("(?is)<(header|nav|footer|aside|button|svg|dialog)\\b[^>]*>.*?</\\1\\s*>")
        var previous = html
        var current = chromeRegex.replace(html, "")
        // Repeat until stable, max 5 passes (to handle nested/adjacent elements)
        var passes = 0
        while (current != previous && passes < 5) {
            previous = current
            current = chromeRegex.replace(previous, "")
            passes++
        }
        return current
    }

    private fun codePointToText(codePoint: Int?, original: String): String {
        if (codePoint == null || codePoint < 0 || codePoint > Character.MAX_CODE_POINT || codePoint == 0) {
            return original
        }
        return try {
            String(Character.toChars(codePoint))
        } catch (_: IllegalArgumentException) {
            original
        }
    }
}