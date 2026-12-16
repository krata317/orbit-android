package com.krata.orbit.util

import org.junit.Assert.assertEquals
import org.junit.Test

class DurationFormatTest {

    @Test
    fun `duration labels use hours and minutes where needed`() {
        assertEquals("45m", formatDurationLabel(45))
        assertEquals("1h", formatDurationLabel(60))
        assertEquals("1h 30m", formatDurationLabel(90))
        assertEquals("2h", formatDurationLabel(120))
    }

    @Test
    fun `duration chip labels stay compact and distinct for every preset`() {
        val presets = listOf(15, 30, 60, 90, 120)
        val labels = presets.map(::formatDurationChip)

        assertEquals(listOf("15m", "30m", "1h", "90m", "2h"), labels)
        assertEquals(labels.size, labels.distinct().size)
    }
}
