/*
 * AccessibilityModeIntentTest.kt
 * UI tests for accessibility mode: choosing a colour blind mode, changing text,
 * button and screen element size, and resetting, from the profile screen.
 * AI use: Claude (Anthropic) helped write these tests.
 */
package com.example.code.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.code.User
import com.example.code.UserRole
import com.example.code.navigation.AppMode
import com.example.code.ui.common.ProfileScreen
import com.example.code.ui.theme.AccessibilitySettings
import com.example.code.ui.theme.AccessibilityState
import com.example.code.ui.theme.CodeTheme
import com.example.code.ui.theme.ColorBlindMode
import com.example.code.ui.theme.LocalAccessibility
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AccessibilityModeIntentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun showProfile(state: AccessibilityState?) {
        composeRule.setContent {
            CompositionLocalProvider(LocalAccessibility provides state) {
                CodeTheme(accessibility = state?.settings ?: AccessibilitySettings()) {
                    ProfileScreen(
                        user = User(deviceId = "e1", roles = setOf(UserRole.ENTRANT)),
                        activeMode = AppMode.ENTRANT,
                        availableModes = listOf(AppMode.ENTRANT),
                        isSaving = false,
                        errorMessage = null,
                        onSaveProfile = { _, _, _ -> },
                        onSwitchMode = {},
                    )
                }
            }
        }
    }

    @Test
    fun choosingColourBlindModeSavesIt() {
        val saved = mutableListOf<AccessibilitySettings>()
        val state = AccessibilityState(AccessibilitySettings()) { saved.add(it) }
        showProfile(state)
        composeRule.onNodeWithTag("colorBlindMode_OFF").performScrollTo().assertIsSelected()
        composeRule.onNodeWithTag("colorBlindMode_RED_GREEN").performScrollTo().performClick()
        composeRule.onNodeWithTag("colorBlindMode_RED_GREEN").assertIsSelected()
        composeRule.runOnIdle {
            assertEquals(ColorBlindMode.RED_GREEN, state.settings.colorBlindMode)
            assertEquals(1, saved.size)
        }
    }

    @Test
    fun textButtonAndScreenSizesCanBeChanged() {
        val state = AccessibilityState(AccessibilitySettings())
        showProfile(state)
        composeRule.onNodeWithTag("textSizeSlider").performScrollTo()
            .performSemanticsAction(SemanticsActions.SetProgress) { it(1.5f) }
        composeRule.onNodeWithTag("buttonSizeSlider").performScrollTo()
            .performSemanticsAction(SemanticsActions.SetProgress) { it(1.4f) }
        composeRule.onNodeWithTag("uiSizeSlider").performScrollTo()
            .performSemanticsAction(SemanticsActions.SetProgress) { it(1.2f) }
        composeRule.runOnIdle {
            assertEquals(1.5f, state.settings.textScale)
            assertEquals(1.4f, state.settings.buttonScale)
            assertEquals(1.2f, state.settings.uiScale)
        }
        composeRule.onNodeWithText("Text size: 150%").performScrollTo()
    }

    @Test
    fun resetReturnsToStandardSettings() {
        val state = AccessibilityState(
            AccessibilitySettings(ColorBlindMode.MONOCHROME, textScale = 1.5f, buttonScale = 2f, uiScale = 1.2f),
        )
        showProfile(state)
        composeRule.onNodeWithTag("resetAccessibilityButton").performScrollTo().performClick()
        composeRule.runOnIdle { assertEquals(AccessibilitySettings(), state.settings) }
        composeRule.onNodeWithTag("resetAccessibilityButton").performScrollTo().assertIsNotEnabled()
    }

    @Test
    fun sectionHiddenWithoutAccessibilityState() {
        showProfile(null)
        composeRule.onNodeWithText("Colour blind mode").assertDoesNotExist()
    }

    @Test
    fun themeAppliesColoursAndSizes() {
        var primary = Color.Unspecified
        var fontScale = 0f
        var baseFontScale = 0f
        composeRule.setContent {
            baseFontScale = LocalDensity.current.fontScale
            CodeTheme(
                darkTheme = false,
                accessibility = AccessibilitySettings(ColorBlindMode.MONOCHROME, textScale = 2f),
            ) {
                primary = MaterialTheme.colorScheme.primary
                fontScale = LocalDensity.current.fontScale
                Text("Sample")
            }
        }
        composeRule.runOnIdle {
            assertEquals(Color.Black, primary)
            assertEquals(baseFontScale * 2f, fontScale)
        }
    }
}
