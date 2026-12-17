package com.krata.orbit.util

import org.junit.Assert.assertEquals
import org.junit.Test

class NoteRichTextTest {

    @Test
    fun `line helpers find the containing line`() {
        val text = "first line\nsecond\n\nfourth"
        // Offsets inside the second line (starts at 11).
        assertEquals(11, NoteRichText.lineStartAt(text, 14))
        assertEquals(17, NoteRichText.lineEndAt(text, 14))
        assertEquals(11 to 17, NoteRichText.lineRangeAt(text, 14))
        // Empty line at offset 18.
        assertEquals(18 to 18, NoteRichText.lineRangeAt(text, 18))
        // End of text belongs to the last line.
        assertEquals(19 to 25, NoteRichText.lineRangeAt(text, text.length))
    }

    @Test
    fun `selection ranges cover every touched line`() {
        val text = "a\nb\nc"
        assertEquals(listOf(0 to 1), NoteRichText.lineRangesForSelection(text, 0, 0))
        assertEquals(listOf(0 to 1, 2 to 3), NoteRichText.lineRangesForSelection(text, 0, 2))
        assertEquals(listOf(0 to 1, 2 to 3, 4 to 5), NoteRichText.lineRangesForSelection(text, 1, 5))
    }

    @Test
    fun `list kinds and markers are recognised`() {
        assertEquals(ListKind.BULLET, NoteRichText.listKind("• Milk"))
        assertEquals(2, NoteRichText.listPrefixLength("• Milk"))
        assertEquals("Milk", NoteRichText.stripListPrefix("• Milk"))

        assertEquals(ListKind.NUMBERED, NoteRichText.listKind("12. Eggs"))
        assertEquals(4, NoteRichText.listPrefixLength("12. Eggs"))
        assertEquals(12, NoteRichText.listNumber("12. Eggs"))
        assertEquals("Eggs", NoteRichText.stripListPrefix("12. Eggs"))

        assertEquals(ListKind.NONE, NoteRichText.listKind("Plain text"))
        assertEquals(0, NoteRichText.listPrefixLength("Plain text"))
        assertEquals("Plain text", NoteRichText.stripListPrefix("Plain text"))
    }
}
