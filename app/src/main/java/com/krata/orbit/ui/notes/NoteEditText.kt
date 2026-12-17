package com.krata.orbit.ui.notes

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Typeface
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.widget.EditText
import com.krata.orbit.util.InlineStyle
import com.krata.orbit.util.ListKind
import com.krata.orbit.util.NoteBodyCodec
import com.krata.orbit.util.NoteFormatState
import com.krata.orbit.util.NoteRichText

/**
 * Rich-text editor for note bodies.
 *
 * Handles the behaviours people expect from a note editor:
 * - formatting toggles apply to a selection, or become a typing style when the caret is collapsed;
 * - typing continues the style of the text around the caret and extends headings as you type;
 * - pressing Enter continues bullet/numbered lists (numbering the new item) and exits a list on an
 *   empty item; headings reset to normal body text on a new paragraph;
 * - backspace at the start of a list item removes the whole marker;
 * - undo/redo snapshots include formatting.
 */
class NoteEditText(context: Context) : EditText(context) {

    var onStateChanged: (() -> Unit)? = null
    var onBodyChanged: ((String) -> Unit)? = null

    private var programmaticDepth = 0
    private var restoring = false
    private var pendingInline: Set<InlineStyle>? = null
    private var pendingHeading: Int = 0

    private data class Snapshot(val body: String, val selStart: Int, val selEnd: Int)

    private val undoStack = ArrayDeque<Snapshot>()
    private val redoStack = ArrayDeque<Snapshot>()
    private var lastEditTime = 0L
    private var lastEditKind = 0 // 0 none, 1 insert, 2 delete

    private data class EditContext(
        val lineStart: Int,
        val oldLineText: String,
        val headingLevel: Int,
        val inlineContext: Set<InlineStyle>,
        val oldPrefixKind: ListKind,
        val oldPrefixLength: Int
    )

    private data class Change(val start: Int, val before: Int, val count: Int, val inserted: String)

    private var editContext: EditContext? = null
    private var pendingChange: Change? = null

    private inline fun programmatic(block: () -> Unit) {
        programmaticDepth++
        try {
            block()
        } finally {
            programmaticDepth--
        }
    }

    private val watcher = object : TextWatcher {
        override fun beforeTextChanged(s: CharSequence, start: Int, count: Int, after: Int) {
            if (programmaticDepth > 0 || restoring) {
                editContext = null
                return
            }
            val editable = s as? Editable ?: return
            val selS = selectionStart.coerceAtLeast(0).coerceAtMost(s.length)
            val selE = selectionEnd.coerceAtLeast(0).coerceAtMost(s.length)
            val lineStart = NoteRichText.lineStartAt(s, start)
            val lineEnd = NoteRichText.lineEndAt(s, start)
            val oldLine = s.subSequence(lineStart, lineEnd).toString()
            val heading = NoteRichText.headingLevelAt(s, lineStart, lineEnd)
            val inlineCtx = NoteRichText.contextInlineAt(s, start)
            val prefixLen = NoteRichText.listPrefixLength(oldLine)
            editContext = EditContext(
                lineStart = lineStart,
                oldLineText = oldLine,
                headingLevel = heading,
                inlineContext = inlineCtx,
                oldPrefixKind = NoteRichText.listKind(oldLine),
                oldPrefixLength = prefixLen
            )

            // Record an undo snapshot of the state before this user edit.
            val beforeBody = NoteRichText.encode(editable)
            val kind = when {
                count == 0 && after > 0 -> 1
                after == 0 && count > 0 -> 2
                else -> 0
            }
            val single = (count == 0 && after == 1) || (after == 0 && count == 1)
            val composing = count > 0 && after > 0
            val now = System.currentTimeMillis()
            val coalesce = now - lastEditTime < 800L && undoStack.isNotEmpty() &&
                ((single && kind == lastEditKind) || composing)
            if (!coalesce) {
                pushUndo(Snapshot(beforeBody, selS, selE))
            }
            lastEditTime = now
            lastEditKind = when {
                single -> kind
                composing -> 1
                else -> 0
            }
        }

        override fun onTextChanged(s: CharSequence, start: Int, before: Int, count: Int) {
            if (programmaticDepth > 0 || restoring) {
                pendingChange = null
                return
            }
            val inserted = if (count > 0) s.subSequence(start, start + count).toString() else ""
            pendingChange = Change(start, before, count, inserted)
        }

        override fun afterTextChanged(s: Editable) {
            if (programmaticDepth > 0 || restoring) return
            val change = pendingChange
            val ctx = editContext
            pendingChange = null
            editContext = null
            if (change != null && ctx != null) {
                processUserChange(s, change, ctx)
            }
            onBodyChanged?.invoke(NoteRichText.encode(s))
            onStateChanged?.invoke()
        }
    }

    init {
        background = null
        gravity = Gravity.TOP or Gravity.START
        inputType = InputType.TYPE_CLASS_TEXT or
            InputType.TYPE_TEXT_FLAG_MULTI_LINE or
            InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
        setLineSpacing(0f, 1.25f)
        includeFontPadding = false
        setPadding(0, 0, 0, 0)
        isVerticalScrollBarEnabled = true
        typeface = Typeface.create("sans-serif", Typeface.NORMAL)
        addTextChangedListener(watcher)
    }

    private fun processUserChange(s: Editable, change: Change, ctx: EditContext) {
        val start = change.start
        val inserted = change.inserted

        // Enter key: continue or exit lists, reset headings on a new paragraph.
        if (inserted == "\n" && change.before == 0) {
            handleNewline(s, start, ctx)
            return
        }

        // Backspace inside a list marker removes the whole marker.
        if (change.count == 0 && change.before == 1 && ctx.oldPrefixLength > 0 &&
            start >= ctx.lineStart && start < ctx.lineStart + ctx.oldPrefixLength
        ) {
            val remaining = ctx.oldPrefixLength - 1
            val lineEnd = NoteRichText.lineEndAt(s, ctx.lineStart)
            val removeEnd = minOf(ctx.lineStart + remaining, lineEnd)
            if (removeEnd > ctx.lineStart) {
                programmatic { s.delete(ctx.lineStart, removeEnd) }
            }
            programmatic { setSelection(minOf(ctx.lineStart, s.length)) }
            return
        }

        if (change.count > 0) {
            // Apply the active typing style to newly inserted text.
            val styles = pendingInline ?: ctx.inlineContext
            if (styles.isNotEmpty()) {
                var segmentStart = 0
                for (i in 0..inserted.length) {
                    if (i == inserted.length || inserted[i] == '\n') {
                        if (i > segmentStart) {
                            NoteRichText.applyInlineSet(s, start + segmentStart, start + i, styles)
                        }
                        segmentStart = i + 1
                    }
                }
            }

            // Headings cover the whole paragraph; typing extends or creates one.
            if (!inserted.contains('\n')) {
                val heading = if (pendingHeading > 0) pendingHeading else ctx.headingLevel
                if (heading > 0) {
                    val ls = NoteRichText.lineStartAt(s, start)
                    val le = NoteRichText.lineEndAt(s, start)
                    if (le > ls) NoteRichText.setHeading(s, ls, le, heading)
                    pendingHeading = 0
                }
            } else if (pendingHeading > 0) {
                val ls = NoteRichText.lineStartAt(s, start)
                val le = NoteRichText.lineEndAt(s, start)
                if (le > ls) NoteRichText.setHeading(s, ls, le, pendingHeading)
                pendingHeading = 0
            }
        } else if (change.count == 0 && change.before > 0) {
            // Deleting text inside a heading keeps the heading covering the remaining line.
            if (ctx.headingLevel > 0) {
                val pos = minOf(start, s.length)
                val ls = NoteRichText.lineStartAt(s, pos)
                val le = NoteRichText.lineEndAt(s, pos)
                val noNewlineRemoved = le - ls == ctx.oldLineText.length - change.before
                if (noNewlineRemoved && le > ls) {
                    NoteRichText.setHeading(s, ls, le, ctx.headingLevel)
                }
            }
        }
    }

    private fun handleNewline(s: Editable, start: Int, ctx: EditContext) {
        val lineStart = ctx.lineStart
        val kind = ctx.oldPrefixKind
        val prefixLen = ctx.oldPrefixLength

        if (kind != ListKind.NONE) {
            val content = NoteRichText.stripListPrefix(ctx.oldLineText)
            if (content.isBlank()) {
                // Enter on an empty list item leaves the list.
                programmatic {
                    if (start < s.length && s[start] == '\n') s.delete(start, start + 1)
                    val end = minOf(lineStart + prefixLen, s.length)
                    if (end > lineStart) s.delete(lineStart, end)
                    setSelection(minOf(lineStart, s.length))
                }
                pendingHeading = 0
                return
            }
            if (start > lineStart + prefixLen) {
                val newPrefix = when (kind) {
                    ListKind.BULLET -> "• "
                    ListKind.NUMBERED -> "${NoteRichText.listNumber(ctx.oldLineText) + 1}. "
                    ListKind.NONE -> ""
                }
                val insertAt = start + 1
                programmatic {
                    s.insert(insertAt, newPrefix)
                    setSelection(minOf(insertAt + newPrefix.length, s.length))
                }
                val newLineEnd = NoteRichText.lineEndAt(s, insertAt)
                NoteRichText.setHeading(s, insertAt, newLineEnd, 0)
                pendingHeading = 0
                if (pendingInline == null && ctx.inlineContext.isNotEmpty()) {
                    pendingInline = ctx.inlineContext
                }
                return
            }
            // Caret was inside the marker itself: fall back to a plain newline.
        }

        if (ctx.headingLevel > 0) {
            // A new paragraph after a heading is normal body text.
            val newLineStart = start + 1
            val newLineEnd = NoteRichText.lineEndAt(s, newLineStart)
            if (newLineEnd > newLineStart) NoteRichText.setHeading(s, newLineStart, newLineEnd, 0)
            pendingInline = emptySet()
        } else if (pendingInline == null && ctx.inlineContext.isNotEmpty()) {
            pendingInline = ctx.inlineContext
        }
        pendingHeading = 0
    }

    // ── Formatting commands (called from the toolbar) ─────────────────────────

    fun toggleInline(style: InlineStyle) {
        val editable = text ?: return
        val len = editable.length
        val selS = selectionStart.coerceIn(0, len)
        val selE = selectionEnd.coerceIn(0, len)
        val start = minOf(selS, selE)
        val end = maxOf(selS, selE)

        if (start < end) {
            recordFormatSnapshot()
            val fully = NoteRichText.isRangeStyled(editable, start, end, style)
            if (fully) NoteRichText.removeInline(editable, start, end, style)
            else NoteRichText.addInline(editable, start, end, style)
            pendingInline = null
            setSelection(start, end)
        } else {
            val effective = pendingInline ?: NoteRichText.contextInlineAt(editable, selS)
            val updated = effective.toMutableSet()
            if (!updated.add(style)) updated.remove(style)
            pendingInline = updated
        }
        notifyChanged()
    }

    fun toggleHeading(level: Int) {
        val editable = text ?: return
        val lines = NoteRichText.lineRangesForSelection(editable, selectionStart, selectionEnd)
        if (lines.isEmpty()) return

        // Empty line: remember the heading for the next typed character.
        if (lines.size == 1 && lines[0].second == lines[0].first) {
            pendingHeading = if (pendingHeading == level) 0 else level
            onStateChanged?.invoke()
            return
        }

        recordFormatSnapshot()
        val allTarget = lines.all { (s, e) -> NoteRichText.headingLevelAt(editable, s, e) == level }
        lines.asReversed().forEach { (s, e) ->
            var lineStart = s
            var lineEnd = e
            if (!allTarget) {
                // Headings and lists are mutually exclusive paragraph styles.
                val raw = editable.subSequence(s, e).toString()
                val prefixLen = NoteRichText.listPrefixLength(raw)
                if (prefixLen > 0) {
                    editable.delete(s, s + prefixLen)
                    lineEnd = e - prefixLen
                }
            }
            if (lineEnd > lineStart) {
                NoteRichText.setHeading(editable, lineStart, lineEnd, if (allTarget) 0 else level)
            }
        }
        pendingHeading = 0
        notifyChanged()
    }

    fun toggleBulletList() = toggleList(numbered = false)

    fun toggleNumberedList() = toggleList(numbered = true)

    private fun toggleList(numbered: Boolean) {
        val editable = text ?: return
        val lines = NoteRichText.lineRangesForSelection(editable, selectionStart, selectionEnd)
        if (lines.isEmpty()) return
        recordFormatSnapshot()
        val target = if (numbered) ListKind.NUMBERED else ListKind.BULLET
        val allMatch = lines.all { (s, e) ->
            NoteRichText.listKind(editable.subSequence(s, e).toString()) == target
        }
        lines.mapIndexed { index, range -> index to range }.asReversed().forEach { (index, range) ->
            val (s, e) = range
            val raw = editable.subSequence(s, e).toString()
            val content = NoteRichText.stripListPrefix(raw)
            val replacement = when {
                allMatch -> content
                numbered -> "${index + 1}. $content"
                else -> "• $content"
            }
            if (!allMatch) {
                // Lists replace heading styling on the affected lines.
                if (e > s) NoteRichText.setHeading(editable, s, e, 0)
            }
            if (replacement != raw) editable.replace(s, e, replacement)
        }
        pendingHeading = 0
        notifyChanged()
    }

    fun formatState(): NoteFormatState {
        val editable = text ?: return NoteFormatState()
        val len = editable.length
        val selS = selectionStart.coerceIn(0, len)
        val selE = selectionEnd.coerceIn(0, len)
        val start = minOf(selS, selE)
        val end = maxOf(selS, selE)
        val hasSelection = start != end

        val inline = if (hasSelection) {
            InlineStyle.entries.filter { NoteRichText.isRangeStyled(editable, start, end, it) }.toSet()
        } else {
            pendingInline ?: NoteRichText.contextInlineAt(editable, selS)
        }

        val (lineStart, lineEnd) = NoteRichText.lineRangeAt(editable, selS)
        val lineText = editable.subSequence(lineStart, lineEnd).toString()
        val heading = if (lineEnd == lineStart) {
            pendingHeading
        } else {
            NoteRichText.headingLevelAt(editable, lineStart, lineEnd)
        }
        val kind = NoteRichText.listKind(lineText)

        return NoteFormatState(
            bold = InlineStyle.BOLD in inline,
            italic = InlineStyle.ITALIC in inline,
            underline = InlineStyle.UNDERLINE in inline,
            strike = InlineStyle.STRIKE in inline,
            heading1 = heading == 1,
            heading2 = heading == 2,
            bullet = kind == ListKind.BULLET,
            numbered = kind == ListKind.NUMBERED
        )
    }

    // ── Undo / redo ───────────────────────────────────────────────────────────

    fun canUndo(): Boolean = undoStack.isNotEmpty()

    fun canRedo(): Boolean = redoStack.isNotEmpty()

    fun undo() {
        val previous = undoStack.removeLastOrNull() ?: return
        redoStack.addLast(snapshotNow())
        restore(previous)
    }

    fun redo() {
        val next = redoStack.removeLastOrNull() ?: return
        undoStack.addLast(snapshotNow())
        restore(next)
    }

    private fun snapshotNow(): Snapshot {
        val editable = text
        val len = editable?.length ?: 0
        return Snapshot(
            body = editable?.let { NoteRichText.encode(it) } ?: "",
            selStart = selectionStart.coerceIn(0, len),
            selEnd = selectionEnd.coerceIn(0, len)
        )
    }

    private fun pushUndo(snapshot: Snapshot) {
        redoStack.clear()
        if (undoStack.size >= MAX_HISTORY) undoStack.removeFirst()
        undoStack.addLast(snapshot)
    }

    private fun recordFormatSnapshot() {
        val editable = text ?: return
        pushUndo(
            Snapshot(
                body = NoteRichText.encode(editable),
                selStart = selectionStart.coerceAtLeast(0),
                selEnd = selectionEnd.coerceAtLeast(0)
            )
        )
        lastEditKind = 0
    }

    private fun restore(snapshot: Snapshot) {
        restoring = true
        programmatic {
            val spanned = NoteRichText.toSpanned(NoteBodyCodec.decode(snapshot.body))
            setText(spanned)
            val len = length()
            setSelection(snapshot.selStart.coerceIn(0, len), snapshot.selEnd.coerceIn(0, len))
        }
        restoring = false
        pendingInline = null
        pendingHeading = 0
        lastEditKind = 0
        onBodyChanged?.invoke(snapshot.body)
        onStateChanged?.invoke()
    }

    // ── Loading / notifications ───────────────────────────────────────────────

    fun setBody(body: String) {
        restoring = true
        programmatic {
            val spanned = NoteRichText.toSpanned(NoteBodyCodec.decode(body))
            setText(spanned)
            setSelection(0)
        }
        restoring = false
        undoStack.clear()
        redoStack.clear()
        pendingInline = null
        pendingHeading = 0
        lastEditKind = 0
        onStateChanged?.invoke()
    }

    private fun notifyChanged() {
        onBodyChanged?.invoke(text?.let { NoteRichText.encode(it) } ?: "")
        onStateChanged?.invoke()
    }

    // ── Selection / touch state ───────────────────────────────────────────────

    override fun onSelectionChanged(selStart: Int, selEnd: Int) {
        super.onSelectionChanged(selStart, selEnd)
        if (programmaticDepth > 0 || restoring) return
        if (selStart != selEnd) {
            // A real selection takes over formatting; typing styles no longer apply.
            pendingInline = null
            pendingHeading = 0
        }
        onStateChanged?.invoke()
    }

    // super.onTouchEvent handles clicks/selection; this only clears a pending typing style.
    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        val handled = super.onTouchEvent(event)
        if (event.actionMasked == MotionEvent.ACTION_UP && (pendingInline != null || pendingHeading != 0)) {
            pendingInline = null
            pendingHeading = 0
            onStateChanged?.invoke()
        }
        return handled
    }

    companion object {
        private const val MAX_HISTORY = 100
    }
}
