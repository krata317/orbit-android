package com.krata.orbit.ui.theme

import androidx.compose.ui.graphics.Color
import com.krata.orbit.data.model.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeTest {

    private fun channel(value: Float): Double {
        val c = value.toDouble()
        return if (c <= 0.03928) c / 12.92 else Math.pow((c + 0.055) / 1.055, 2.4)
    }

    private fun luminance(color: Color): Double =
        0.2126 * channel(color.red) + 0.7152 * channel(color.green) + 0.0722 * channel(color.blue)

    private fun contrast(a: Color, b: Color): Double {
        val la = luminance(a)
        val lb = luminance(b)
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    @Test
    fun `there are ten themes, five light and five dark`() {
        assertEquals(10, AppTheme.entries.size)
        assertEquals(5, AppTheme.entries.count { !it.isDark })
        assertEquals(5, AppTheme.entries.count { it.isDark })
    }

    @Test
    fun `theme names and colour pairs are unique`() {
        val names = AppTheme.entries.map { it.displayName }
        assertEquals(names.size, names.distinct().size)
        assertTrue(names.all { it.isNotBlank() })

        val backgrounds = AppTheme.entries.map { it.pair.background }
        assertEquals(backgrounds.size, backgrounds.distinct().size)

        val accents = AppTheme.entries.map { it.pair.accent }
        assertEquals(accents.size, accents.distinct().size)
    }

    @Test
    fun `default theme is dark and matches the widgets`() {
        assertEquals(AppTheme.MIDNIGHT_AZURE, AppTheme.DEFAULT)
        assertTrue(AppTheme.DEFAULT.isDark)
        assertEquals(Color(0xFF5B8CFF), AppTheme.DEFAULT.pair.accent)
    }

    @Test
    fun `stored preference falls back to the default for old values`() {
        assertEquals(AppTheme.DEFAULT, AppTheme.fromStored(null))
        assertEquals(AppTheme.DEFAULT, AppTheme.fromStored("DARK"))
        assertEquals(AppTheme.DEFAULT, AppTheme.fromStored("SYSTEM"))
        assertEquals(AppTheme.IVORY_TERRACOTTA, AppTheme.fromStored("IVORY_TERRACOTTA"))
    }

    @Test
    fun `every accent contrasts with its background and its on-accent text`() {
        AppTheme.entries.forEach { theme ->
            val pair = theme.pair
            val onAccent = onColorFor(pair.accent)
            assertTrue(
                "${theme.displayName} accent vs background",
                contrast(pair.accent, pair.background) >= 4.5
            )
            assertTrue(
                "${theme.displayName} on-accent vs accent",
                contrast(onAccent, pair.accent) >= 4.5
            )
        }
    }

    @Test
    fun `light themes have light backgrounds and dark themes have dark backgrounds`() {
        AppTheme.entries.forEach { theme ->
            val backgroundLuminance = luminance(theme.pair.background)
            if (theme.isDark) {
                assertTrue("${theme.displayName} should be dark", backgroundLuminance < 0.05)
            } else {
                assertTrue("${theme.displayName} should be light", backgroundLuminance > 0.75)
            }
        }
    }
}
