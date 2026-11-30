/*
 * AccessibilitySettingsTest.kt
 * Tests the accessibility mode settings: size limits, saved names, colour schemes
 * and bigger button labels.
 * AI use: Claude (Anthropic) helped write these tests.
 */
package com.example.code.ui

import androidx.compose.material3.Typography
import androidx.compose.ui.unit.sp
import com.example.code.ui.theme.AccessibilitySettings
import com.example.code.ui.theme.AccessibilityState
import com.example.code.ui.theme.ColorBlindMode
import com.example.code.ui.theme.colorSchemeFor
import com.example.code.ui.theme.scaledTypography
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AccessibilitySettingsTest {
    @Test
    fun defaultsLeaveTheAppUnchanged() {
        val settings = AccessibilitySettings()
        assertTrue(settings.isDefault)
        assertEquals(ColorBlindMode.OFF, settings.colorBlindMode)
        assertEquals(1f, settings.textScale)
        assertNull(colorSchemeFor(ColorBlindMode.OFF, darkTheme = false))
    }

    @Test
    fun sizesAreKeptInsideTheirLimits() {
        val clamped = AccessibilitySettings(textScale = 9f, buttonScale = 0.1f, uiScale = 3f).clamped()
        assertEquals(AccessibilitySettings.TEXT_RANGE.endInclusive, clamped.textScale)
        assertEquals(AccessibilitySettings.BUTTON_RANGE.start, clamped.buttonScale)
        assertEquals(AccessibilitySettings.UI_RANGE.endInclusive, clamped.uiScale)
    }

    @Test
    fun sizesRoundToFivePercentSteps() {
        assertEquals(1.25f, AccessibilitySettings(textScale = 1.26f).clamped().textScale)
    }

    @Test
    fun savedModeNamesAreReadSafely() {
        assertEquals(ColorBlindMode.MONOCHROME, ColorBlindMode.fromName("MONOCHROME"))
        assertEquals(ColorBlindMode.OFF, ColorBlindMode.fromName("not-a-mode"))
        assertEquals(ColorBlindMode.OFF, ColorBlindMode.fromName(null))
    }

    @Test
    fun everyColourBlindModeHasItsOwnLightAndDarkColours() {
        val modes = ColorBlindMode.entries - ColorBlindMode.OFF
        for (dark in listOf(false, true)) {
            val primaries = modes.map { assertNotNull(colorSchemeFor(it, dark)); colorSchemeFor(it, dark)!!.primary }
            assertEquals(modes.size, primaries.toSet().size)
        }
    }

    @Test
    fun redGreenModeAvoidsRedAndGreenForErrors() {
        val scheme = colorSchemeFor(ColorBlindMode.RED_GREEN, darkTheme = false)!!
        // Okabe-Ito vermillion, not pure red
        assertNotEquals(androidx.compose.ui.graphics.Color.Red, scheme.error)
        assertNotEquals(scheme.primary, scheme.error)
    }

    @Test
    fun buttonSizeMakesButtonLabelsBigger() {
        val base = Typography()
        val scaled = scaledTypography(base, 1.5f)
        assertEquals(base.labelLarge.fontSize * 1.5f, scaled.labelLarge.fontSize)
        assertEquals(base.bodyLarge.fontSize, scaled.bodyLarge.fontSize)
        assertEquals(14.sp, scaledTypography(base, 1f).labelLarge.fontSize)
    }

    @Test
    fun stateSavesEachRealChangeOnce() {
        val saved = mutableListOf<AccessibilitySettings>()
        val state = AccessibilityState(AccessibilitySettings()) { saved.add(it) }
        state.update(AccessibilitySettings(textScale = 1.5f))
        state.update(AccessibilitySettings(textScale = 1.5f))
        assertEquals(1, saved.size)
        assertEquals(1.5f, state.settings.textScale)
        assertFalse(state.settings.isDefault)
    }
}
