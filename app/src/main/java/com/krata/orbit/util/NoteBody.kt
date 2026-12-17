package com.krata.orbit.util

/** Paragraph style for one line of a note body. */
enum class NoteBlockStyle { NORMAL, HEADING_1, HEADING_2 }

/** One line of a note body plus the inline styles applied to ranges of its text. */
data class NoteBlock(
    val style: NoteBlockStyle = NoteBlockStyle.NORMAL,
    val text: String = "",
    val spans: List<NoteSpan> = emptyList()
)

/** Inline emphasis over a half-open range of one [NoteBlock]. */
data class NoteSpan(
    val start: Int,
    val end: Int,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false,
    val strike: Boolean = false
)

/**
 * Compact, pure-Kotlin serialisation for a note body. Each line is stored as
 * `style<TAB>spans<TAB>text`; spans are comma-separated `start-end:flags` runs (`b`, `i`, `u`, `s`).
 * Keeping the format self-contained (rather than relying on platform HTML) means every formatting
 * option survives an edit round-trip, and the codec can be unit tested on the JVM.
 */
object NoteBodyCodec {

    fun encode(blocks: List<NoteBlock>): String =
        blocks.joinToString("\n") { block ->
            val style = block.style.name
            val spans = encodeSpans(block.spans, block.text.length)
            val text = escape(block.text)
            "$style\t$spans\t$text"
        }

    fun decode(body: String): List<NoteBlock> {
        if (body.isEmpty()) return listOf(NoteBlock())
        return body.split("\n").map { line ->
            val parts = line.split("\t", limit = 3)
            if (parts.size < 3) {
                NoteBlock(text = unescape(line))
            } else {
                val style = runCatching { NoteBlockStyle.valueOf(parts[0]) }
                    .getOrDefault(NoteBlockStyle.NORMAL)
                val text = unescape(parts[2])
                NoteBlock(style = style, text = text, spans = decodeSpans(parts[1], text.length))
            }
        }
    }

    /** Plain text preview used by the note list. List markers are stripped and whitespace collapsed. */
    fun preview(body: String, maxChars: Int = 240): String {
        val text = decode(body)
            .joinToString(" ") { block -> stripListMarker(block.text) }
            .replace(Regex("\\s+"), " ")
            .trim()
        return if (text.length <= maxChars) text else text.take(maxChars).trimEnd() + "…"
    }

    /** True when the body contains any non-whitespace text. */
    fun hasContent(body: String): Boolean = preview(body).isNotBlank()

    private fun stripListMarker(line: String): String =
        line.replace(Regex("^(• |\\d+\\. )"), "")

    private fun encodeSpans(spans: List<NoteSpan>, length: Int): String =
        normalizeSpans(spans, length).joinToString(",") { span ->
            val flags = buildString {
                if (span.bold) append('b')
                if (span.italic) append('i')
                if (span.underline) append('u')
                if (span.strike) append('s')
            }
            "${span.start}-${span.end}:$flags"
        }

    private fun decodeSpans(raw: String, length: Int): List<NoteSpan> {
        if (raw.isBlank()) return emptyList()
        val spans = raw.split(",").mapNotNull { part ->
            val colon = part.indexOf(':')
            val dash = part.indexOf('-')
            if (colon <= 0 || dash <= 0 || dash > colon) return@mapNotNull null
            val start = part.substring(0, dash).toIntOrNull() ?: return@mapNotNull null
            val end = part.substring(dash + 1, colon).toIntOrNull() ?: return@mapNotNull null
            val flags = part.substring(colon + 1)
            NoteSpan(
                start = start,
                end = end,
                bold = flags.contains('b'),
                italic = flags.contains('i'),
                underline = flags.contains('u'),
                strike = flags.contains('s')
            )
        }
        return normalizeSpans(spans, length)
    }

    private fun normalizeSpans(spans: List<NoteSpan>, length: Int): List<NoteSpan> {
        if (length <= 0) return emptyList()
        return spans
            .mapNotNull { span ->
                val start = span.start.coerceIn(0, length)
                val end = span.end.coerceIn(0, length)
                if (start >= end || (!span.bold && !span.italic && !span.underline && !span.strike)) {
                    null
                } else {
                    span.copy(start = start, end = end)
                }
            }
            .sortedWith(compareBy({ it.start }, { it.end }))
    }

    private fun escape(text: String): String = buildString {
        text.forEach { c ->
            when (c) {
                '\\' -> append("\\\\")
                '\t' -> append("\\t")
                '\n' -> append("\\n")
                else -> append(c)
            }
        }
    }

    private fun unescape(text: String): String = buildString {
        var i = 0
        while (i < text.length) {
            val c = text[i]
            if (c == '\\' && i + 1 < text.length) {
                when (text[i + 1]) {
                    '\\' -> { append('\\'); i += 2 }
                    't' -> { append('\t'); i += 2 }
                    'n' -> { append('\n'); i += 2 }
                    else -> { append(c); i++ }
                }
            } else {
                append(c)
                i++
            }
        }
    }
}
