package dev.h1s97x.cnbpocket.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeContrastTest {
    private fun contrast(foreground: Color, background: Color): Double {
        val first = foreground.luminance().toDouble()
        val second = background.luminance().toDouble()
        return (maxOf(first, second) + 0.05) / (minOf(first, second) + 0.05)
    }

    private fun assertReadable(name: String, foreground: Color, background: Color) {
        val ratio = contrast(foreground, background)
        assertTrue("$name contrast was $ratio", ratio >= 4.5)
    }

    @Test
    fun lightPaletteKeepsTextAndSemanticColorsReadable() {
        val colors = LightColors
        val background = colors.background
        assertReadable("onBackground", colors.onBackground, background)
        assertReadable("onSurface", colors.onSurface, colors.surface)
        assertReadable("primary", colors.primary, background)
        assertReadable("onPrimary", colors.onPrimary, colors.primary)
        assertReadable("error", colors.error, background)
        assertReadable("success", LightSemanticColors.success, background)
        assertReadable("warning", LightSemanticColors.warning, background)
        assertReadable("danger", LightSemanticColors.danger, background)
        assertReadable("neutral", LightSemanticColors.neutral, background)
    }

    @Test
    fun darkPaletteKeepsTextAndSemanticColorsReadable() {
        val colors = DarkColors
        val background = colors.background
        assertReadable("onBackground", colors.onBackground, background)
        assertReadable("onSurface", colors.onSurface, colors.surface)
        assertReadable("primary", colors.primary, background)
        assertReadable("onPrimary", colors.onPrimary, colors.primary)
        assertReadable("error", colors.error, background)
        assertReadable("success", DarkSemanticColors.success, background)
        assertReadable("warning", DarkSemanticColors.warning, background)
        assertReadable("danger", DarkSemanticColors.danger, background)
        assertReadable("neutral", DarkSemanticColors.neutral, background)
    }
}
