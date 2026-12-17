package com.krata.orbit.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteBodyCodecTest {

    @Test
    fun `empty body encodes and decodes to one empty block`() {
        val blocks = NoteBodyCodec.decode("")
        assertEquals(1, blocks.size)
        assertEquals(NoteBlockStyle.NORMAL, blocks[0].style)
        assertEquals("", blocks[0].text)
        assertFalse(NoteBodyCodec.hasContent(""))
    }

    @Test
    fun `blocks round trip with styles and inline spans`() {
        val original = listOf(
            NoteBlock(
                style = NoteBlockStyle.HEADING_1,
                text = "Shopping list",
                spans = listOf(NoteSpan(0, 8, bold = true))
            ),
            NoteBlock(text = "• Milk"),
            NoteBlock(
                style = NoteBlockStyle.HEADING_2,
                text = "Remember this",
                spans = listOf(
                    NoteSpan(0, 8, italic = true, underline = true),
                    NoteSpan(9, 13, strike = true)
                )
            )
        )
        val encoded = NoteBodyCodec.encode(original)
        val decoded = NoteBodyCodec.decode(encoded)
        assertEquals(original, decoded)
    }

    @Test
    fun `special characters and tabs survive encoding`() {
        val original = listOf(NoteBlock(text = "a\tb\\c"))
        val decoded = NoteBodyCodec.decode(NoteBodyCodec.encode(original))
        assertEquals(original, decoded)
    }

    @Test
    fun `spans are clamped to the text length and empty spans dropped`() {
        val original = listOf(
            NoteBlock(text = "abc", spans = listOf(NoteSpan(1, 99, bold = true), NoteSpan(2, 2, italic = true)))
        )
        val decoded = NoteBodyCodec.decode(NoteBodyCodec.encode(original))
        assertEquals(listOf(NoteSpan(1, 3, bold = true)), decoded[0].spans)
    }

    @Test
    fun `preview strips list markers and collapses whitespace`() {
        val body = NoteBodyCodec.encode(
            listOf(
                NoteBlock(text = "• First item"),
                NoteBlock(text = "2. Second item"),
                NoteBlock(text = "   plain   text  ")
            )
        )
        val preview = NoteBodyCodec.preview(body)
        assertEquals("First item Second item plain text", preview)
        assertTrue(NoteBodyCodec.hasContent(body))
    }

    @Test
    fun `preview truncates long text with an ellipsis`() {
        val body = NoteBodyCodec.encode(listOf(NoteBlock(text = "a".repeat(50))))
        val preview = NoteBodyCodec.preview(body, maxChars = 10)
        assertEquals(11, preview.length)
        assertTrue(preview.endsWith("…"))
    }

    @Test
    fun `trash retention reports days left correctly`() {
        val now = 1_000_000_000L
        val deleted = now
        assertEquals(NoteTrash.RETENTION_DAYS.toInt(), NoteTrash.daysLeft(deleted, now))
        assertEquals(1, NoteTrash.daysLeft(deleted, now + 7 * NoteTrash.DAY_MILLIS - 1))
        assertEquals(0, NoteTrash.daysLeft(deleted, now + 7 * NoteTrash.DAY_MILLIS))
    }
}
