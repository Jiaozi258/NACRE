package com.asmrhelper.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.asmrhelper.ui.play.playbackAccent
import com.asmrhelper.ui.play.useLightInk
import org.junit.Assert.*
import org.junit.Test

class ThemeStyleTest {
    @Test fun legacyPreferencesAndUnknownNamesFallBackToPreviousStyle() {
        assertEquals(ThemeStyle.PEARL, ThemeStyle.restore(null, true))
        assertEquals(ThemeStyle.CLASSIC, ThemeStyle.restore(null, false))
        assertEquals(ThemeStyle.PEARL, ThemeStyle.restore("unknown", true))
        assertEquals(ThemeStyle.CLASSIC, ThemeStyle.restore("", false))
    }

    @Test fun savedStyleTakesPrecedenceOverOldBoolean() {
        assertEquals(6, ThemeStyle.entries.size)
        ThemeStyle.entries.forEach {
            assertEquals(it, ThemeStyle.restore(it.name, true))
            assertEquals(it, ThemeStyle.restore(it.name, false))
        }
    }

    @Test fun motionCanBeDisabledForEveryTheme() {
        ThemeStyle.entries.forEach {
            assertEquals(0, it.motion(true))
            assertEquals(0, it.motion(true, 600))
            assertTrue(it.motion(false) > 0)
        }
        assertTrue(ThemeStyle.ACID.motion(false) <= 100)
        assertTrue(ThemeStyle.FRESH.motion(false) > ThemeStyle.GLASS.motion(false))
    }

    private fun contrast(a: Color, b: Color): Float {
        val x = a.luminance()
        val y = b.luminance()
        return (maxOf(x, y) + .05f) / (minOf(x, y) + .05f)
    }

    @Test fun newPalettesKeepReadableTextAndControls() {
        for (style in ThemeStyle.entries.filter { it.illustrated }) {
            val colors = style.colors()
            for (surface in listOf(colors.background, colors.surface)) {
                for (ink in listOf(colors.textPrimary, colors.textSecondary, colors.textHint, style.accent())) {
                    assertTrue(style.name + " " + ink, contrast(ink, surface) >= 4.5f)
                }
            }
            assertTrue(style.name, contrast(colors.controlWhite, style.accent()) >= 4.5f)
        }
    }

    @Test fun customPhotoContrastUsesPhotoInsteadOfThemeBrightness() {
        assertTrue(useLightInk(.08f))
        assertFalse(useLightInk(.9f))
        for (style in ThemeStyle.entries.filter { it.illustrated }) {
            for (chosen in listOf(Color.Yellow, Color.Red, Color.Blue)) {
                assertTrue(contrast(style.playbackAccent(true, chosen), Color.Black) >= 4.5f)
                assertTrue(contrast(style.playbackAccent(false, chosen), Color.White) >= 4.5f)
            }
            assertTrue(contrast(style.playbackAccent(true), Color.Black) >= 4.5f)
            assertTrue(contrast(style.playbackAccent(false), Color.White) >= 4.5f)
        }
    }

    @Test fun pearlKeepsReadableTextInBothModes() {
        assertEquals(1, PlaybackOptions.defaults["pearl_mode"])
        for (dark in listOf(false,true)) {
            val palette = ThemeStyle.PEARL.colors(dark)
            assertEquals(dark,palette.surface.luminance() < .18f)
            for (ink in listOf(palette.textPrimary,palette.textSecondary,palette.textHint)) {
                assertTrue(contrast(ink,palette.surface) >= 4.5f)
            }
        }
    }

    @Test fun monochromeAndSimilarCoversKeepTwoReadableFlowColors() {
        for (seed in listOf(Color.Black,Color.White,Color.Gray,Color.Yellow,Color.Cyan)) {
            val (a,b) = com.asmrhelper.ui.play.flowColors(seed,seed)
            assertNotEquals(a,b)
            for (color in listOf(a,b)) {
                assertTrue(contrast(color, Color.White) >= 4.5f)
                for (style in ThemeStyle.entries) {
                    assertTrue(style.name, contrast(color,style.playbackAccent(true)) >= 4.5f)
                }
            }
        }
    }
}
