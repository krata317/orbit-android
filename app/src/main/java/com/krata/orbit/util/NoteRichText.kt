package com.krata.orbit.util

import android.graphics.Typeface
import android.text.Editable
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.TextPaint
import android.text.style.MetricAffectingSpan
import android.text.style.StrikethroughSpan
import android.text.style.StyleSpan
import android.text.style.UnderlineSpan

/**
 * Paragraph heading marker applied to a whole line. Extends [MetricAffectingSpan] (not just
 * CharacterStyle) so the text layout measures the larger size and lines never overlap or clip.
 */
class HeadingSpan(val level: Int) : MetricAffectingSpan() {
    private val scale = if (level == 1) 1.5f else 1.28f

    override fun updateMeasureState(tp: TextPaint) {
        tp.textSize *= scale
        tp.isFakeBoldText = true
    }

    override fun updateDrawState(tp: TextPaint) {
        tp.textSize *= scale
        tp.isFakeBoldText = true
    }
}

enum class InlineStyle { BOLD, ITALIC, UNDERLINE, STRIKE }

enum class ListKind { NONE, BULLET, NUMBERED }

/** Which formatting controls are active at the current selection. */
data class NoteFormatState(
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false,
    val strike: Boolean = false,
    val heading1: Boolean = false,
    val heading2: Boolean = false,
    val bullet: Boolean = false,
    val numbered: Boolean = false
)

/**
 * Span primitives and the serialisable block model used by the note editor. Formatting is purely
 * text-based: bold, italic, underline, strikethrough, two heading sizes and bullet/numbered lists
 * (stored as leading text markers on each line).
 */
object NoteRichText {

    private const val BULLET_PREFIX = "• "
    private val NUMBERED_PREFIX = Regex("^(\\d+)\\. ")

    // ── Blocks ↔ spans ────────────────────────────────────────────────────────

    fun toSpanned(blocks: List<NoteBlock>): SpannableStringBuilder {
        val builder = SpannableStringBuilder()
        blocks.forEachIndexed { index, block ->
            if (index > 0) builder.append('\n')
            val start = builder.length
            builder.append(block.text)
            val end = builder.length
            if (end > start) {
                when (block.style) {
                    NoteBlockStyle.HEADING_1 ->
                        builder.setSpan(HeadingSpan(1), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    NoteBlockStyle.HEADING_2 ->
                        builder.setSpan(HeadingSpan(2), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    NoteBlockStyle.NORMAL -> Unit
                }
                block.spans.forEach { span ->
                    val s = start + span.start.coerceIn(0, block.text.length)
                    val e = start + span.end.coerceIn(0, block.text.length)
                    if (e > s) {
                        if (span.bold) addInline(builder, s, e, InlineStyle.BOLD)
                        if (span.italic) addInline(builder, s, e, InlineStyle.ITALIC)
                        if (span.underline) addInline(builder, s, e, InlineStyle.UNDERLINE)
                        if (span.strike) addInline(builder, s, e, InlineStyle.STRIKE)
                    }
                }
            }
        }
        return builder
    }

    fun encode(editable: Editable): String = NoteBodyCodec.encode(extractBlocks(editable))

    private fun extractBlocks(editable: Editable): List<NoteBlock> {
        val blocks = mutableListOf<NoteBlock>()
        val length = editable.length
        var lineStart = 0
        while (true) {
            var lineEnd = lineStart
            while (lineEnd < length && editable[lineEnd] != '\n') lineEnd++
            blocks.add(blockFor(editable, lineStart, lineEnd))
            if (lineEnd >= length) break
            lineStart = lineEnd + 1
        }
        return blocks
    }

    private fun blockFor(editable: Editable, start: Int, end: Int): NoteBlock {
        val text = editable.subSequence(start, end).toString()
        val style = when (headingLevelAt(editable, start, end)) {
            1 -> NoteBlockStyle.HEADING_1
            2 -> NoteBlockStyle.HEADING_2
            else -> NoteBlockStyle.NORMAL
        }
        if (text.isEmpty()) return NoteBlock(style = style)

        val boundaries = sortedSetOf(0, text.length)
        val marks = mutableListOf<NoteSpan>()

        editable.getSpans(start, end, StyleSpan::class.java).forEach { span ->
            val s = maxOf(editable.getSpanStart(span), start) - start
            val e = minOf(editable.getSpanEnd(span), end) - start
            if (e > s) {
                boundaries.add(s)
                boundaries.add(e)
                val bold = span.style and Typeface.BOLD != 0
                val italic = span.style and Typeface.ITALIC != 0
                if (bold || italic) marks.add(NoteSpan(s, e, bold = bold, italic = italic))
            }
        }
        editable.getSpans(start, end, UnderlineSpan::class.java).forEach { span ->
            val s = maxOf(editable.getSpanStart(span), start) - start
            val e = minOf(editable.getSpanEnd(span), end) - start
            if (e > s) {
                boundaries.add(s)
                boundaries.add(e)
                marks.add(NoteSpan(s, e, underline = true))
            }
        }
        editable.getSpans(start, end, StrikethroughSpan::class.java).forEach { span ->
            val s = maxOf(editable.getSpanStart(span), start) - start
            val e = minOf(editable.getSpanEnd(span), end) - start
            if (e > s) {
                boundaries.add(s)
                boundaries.add(e)
                marks.add(NoteSpan(s, e, strike = true))
            }
        }
        if (marks.isEmpty()) return NoteBlock(style = style, text = text)

        val points = boundaries.toList()
        val spans = mutableListOf<NoteSpan>()
        for (i in 0 until points.size - 1) {
            val a = points[i]
            val b = points[i + 1]
            if (a >= b) continue
            val covering = marks.filter { it.start <= a && it.end >= b }
            if (covering.isEmpty()) continue
            val span = NoteSpan(
                start = a,
                end = b,
                bold = covering.any { it.bold },
                italic = covering.any { it.italic },
                underline = covering.any { it.underline },
                strike = covering.any { it.strike }
            )
            val last = spans.lastOrNull()
            if (last != null && last.end == span.start &&
                last.bold == span.bold && last.italic == span.italic &&
                last.underline == span.underline && last.strike == span.strike
            ) {
                spans[spans.lastIndex] = last.copy(end = span.end)
            } else {
                spans.add(span)
            }
        }
        return NoteBlock(style = style, text = text, spans = spans)
    }

    // ── Line / paragraph helpers ──────────────────────────────────────────────

    fun lineStartAt(text: CharSequence, offset: Int): Int {
        var i = offset.coerceIn(0, text.length)
        while (i > 0 && text[i - 1] != '\n') i--
        return i
    }

    fun lineEndAt(text: CharSequence, offset: Int): Int {
        var i = offset.coerceIn(0, text.length)
        while (i < text.length && text[i] != '\n') i++
        return i
    }

    /** Half-open range `[start, end)` of the line containing [offset]. */
    fun lineRangeAt(text: CharSequence, offset: Int): Pair<Int, Int> {
        val safe = offset.coerceIn(0, text.length)
        return lineStartAt(text, safe) to lineEndAt(text, safe)
    }

    fun lineRangesForSelection(text: CharSequence, selStart: Int, selEnd: Int): List<Pair<Int, Int>> {
        val length = text.length
        val rawStart = selStart.coerceIn(0, length)
        val rawEnd = selEnd.coerceIn(0, length)
        val start = minOf(rawStart, rawEnd)
        val end = maxOf(rawStart, rawEnd)
        val result = mutableListOf<Pair<Int, Int>>()
        var lineStart = lineStartAt(text, start)
        while (true) {
            val lineEnd = lineEndAt(text, lineStart)
            result.add(lineStart to lineEnd)
            if (lineEnd >= length || lineEnd >= end) break
            lineStart = lineEnd + 1
        }
        return result
    }

    // ── Heading spans ─────────────────────────────────────────────────────────

    fun headingLevelAt(text: CharSequence, start: Int, end: Int): Int {
        if (end <= start) return 0
        val spanned = text as? Spanned ?: return 0
        val span = spanned.getSpans(start, end, HeadingSpan::class.java).firstOrNull { candidate ->
            spanned.getSpanStart(candidate) <= start && spanned.getSpanEnd(candidate) >= end
        }
        return span?.level ?: 0
    }

    /** Sets (or with `level == 0` removes) the heading on `[start, end)`. */
    fun setHeading(editable: Editable, start: Int, end: Int, level: Int) {
        if (end <= start) return
        editable.getSpans(start, end, HeadingSpan::class.java).forEach { span ->
            val s = editable.getSpanStart(span)
            val e = editable.getSpanEnd(span)
            if (s < end && e > start) editable.removeSpan(span)
        }
        if (level > 0) {
            editable.setSpan(HeadingSpan(level), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
    }

    // ── Inline styles ─────────────────────────────────────────────────────────

    fun isRangeStyled(text: Spanned, start: Int, end: Int, style: InlineStyle): Boolean {
        if (end <= start) return false
        val intervals = styleSpansFor(text, style).mapNotNull { span ->
            val s = maxOf(text.getSpanStart(span), start)
            val e = minOf(text.getSpanEnd(span), end)
            if (e > s) s to e else null
        }.sortedBy { it.first }
        var covered = 0
        var cursor = start
        for ((s, e) in intervals) {
            if (s > cursor) break
            val from = maxOf(cursor, s)
            if (e > from) {
                covered += e - from
                cursor = e
            }
            if (cursor >= end) break
        }
        return covered >= end - start
    }

    fun addInline(editable: Editable, start: Int, end: Int, style: InlineStyle) {
        if (end <= start) return
        val span: Any = when (style) {
            InlineStyle.BOLD -> StyleSpan(Typeface.BOLD)
            InlineStyle.ITALIC -> StyleSpan(Typeface.ITALIC)
            InlineStyle.UNDERLINE -> UnderlineSpan()
            InlineStyle.STRIKE -> StrikethroughSpan()
        }
        editable.setSpan(span, start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
    }

    fun applyInlineSet(editable: Editable, start: Int, end: Int, styles: Set<InlineStyle>) {
        if (end <= start) return
        styles.forEach { style ->
            if (!isRangeStyled(editable, start, end, style)) addInline(editable, start, end, style)
        }
    }

    fun removeInline(editable: Editable, start: Int, end: Int, style: InlineStyle) {
        if (end <= start) return
        val removing = when (style) {
            InlineStyle.BOLD -> Typeface.BOLD
            InlineStyle.ITALIC -> Typeface.ITALIC
            else -> 0
        }
        styleSpansFor(editable, style).toList().forEach { span ->
            val s = editable.getSpanStart(span)
            val e = editable.getSpanEnd(span)
            if (e <= start || s >= end) return@forEach
            val flags = editable.getSpanFlags(span)
            val styleValue = (span as? StyleSpan)?.style
            editable.removeSpan(span)

            fun addRemaining(a: Int, b: Int) {
                if (b <= a) return
                if (styleValue != null) {
                    val remaining = styleValue and removing.inv()
                    if (remaining != 0) editable.setSpan(StyleSpan(remaining), a, b, flags)
                } else {
                    val replacement: Any? = when (style) {
                        InlineStyle.UNDERLINE -> UnderlineSpan()
                        InlineStyle.STRIKE -> StrikethroughSpan()
                        else -> null
                    }
                    if (replacement != null) editable.setSpan(replacement, a, b, flags)
                }
            }

            addRemaining(s, minOf(start, e))
            addRemaining(maxOf(end, s), e)
        }
    }

    private fun styleSpansFor(text: Spanned, style: InlineStyle): List<Any> = when (style) {
        InlineStyle.BOLD -> text.getSpans(0, text.length, StyleSpan::class.java)
            .filter { it.style and Typeface.BOLD != 0 }
        InlineStyle.ITALIC -> text.getSpans(0, text.length, StyleSpan::class.java)
            .filter { it.style and Typeface.ITALIC != 0 }
        InlineStyle.UNDERLINE -> text.getSpans(0, text.length, UnderlineSpan::class.java).toList()
        InlineStyle.STRIKE -> text.getSpans(0, text.length, StrikethroughSpan::class.java).toList()
    }

    /** Inline styles carried by the character at [pos] (the one before it when possible). */
    fun contextInlineAt(text: CharSequence, pos: Int): Set<InlineStyle> {
        val spanned = text as? Spanned ?: return emptySet()
        val length = text.length
        if (length == 0) return emptySet()
        val p = pos.coerceIn(0, length)
        val probeStart: Int
        val probeEnd: Int
        if (p > 0) {
            probeStart = p - 1
            probeEnd = p
        } else {
            probeStart = 0
            probeEnd = 1
        }
        if (probeEnd <= probeStart) return emptySet()
        val styles = mutableSetOf<InlineStyle>()
        InlineStyle.entries.forEach { style ->
            if (isRangeStyled(spanned, probeStart, probeEnd, style)) styles.add(style)
        }
        return styles
    }

    // ── List helpers ──────────────────────────────────────────────────────────

    fun listKind(line: String): ListKind = when {
        line.startsWith(BULLET_PREFIX) -> ListKind.BULLET
        NUMBERED_PREFIX.containsMatchIn(line) -> ListKind.NUMBERED
        else -> ListKind.NONE
    }

    fun listPrefixLength(line: String): Int = when (listKind(line)) {
        ListKind.BULLET -> BULLET_PREFIX.length
        ListKind.NUMBERED -> NUMBERED_PREFIX.find(line)?.value?.length ?: 0
        ListKind.NONE -> 0
    }

    fun listNumber(line: String): Int =
        NUMBERED_PREFIX.find(line)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0

    fun stripListPrefix(line: String): String = line.substring(listPrefixLength(line))
}
