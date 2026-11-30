/*
 * AccessibilitySettingsSection.kt
 * Accessibility mode controls on the profile screen: colour blind mode and
 * text, button and screen element size. Changes apply to the whole app at once
 * and are saved on the device.
 * AI use: Claude (Anthropic) helped write this composable.
 */
package com.example.code.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.code.ui.theme.AccessibilitySettings
import com.example.code.ui.theme.ColorBlindMode
import com.example.code.ui.theme.LocalAccessibility
import kotlin.math.roundToInt

/** Accessibility mode settings. Shows nothing when the app has no accessibility state. */
@Composable
fun AccessibilitySettingsSection(modifier: Modifier = Modifier) {
    val state = LocalAccessibility.current ?: return
    val settings = state.settings

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("Accessibility", style = MaterialTheme.typography.titleMedium)

        Text("Colour blind mode", style = MaterialTheme.typography.titleSmall)
        Column(modifier = Modifier.selectableGroup()) {
            ColorBlindMode.entries.forEach { mode ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectable(
                            selected = mode == settings.colorBlindMode,
                            onClick = { state.update(settings.copy(colorBlindMode = mode)) },
                            role = Role.RadioButton,
                        )
                        .padding(vertical = 4.dp)
                        .testTag("colorBlindMode_${mode.name}"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = mode == settings.colorBlindMode, onClick = null)
                    Column(modifier = Modifier.padding(start = 8.dp)) {
                        Text(mode.label)
                        Text(mode.description, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        ScaleSlider(
            label = "Text size",
            value = settings.textScale,
            range = AccessibilitySettings.TEXT_RANGE,
            testTag = "textSizeSlider",
            onChange = { state.update(state.settings.copy(textScale = it)) },
        )
        ScaleSlider(
            label = "Button size",
            value = settings.buttonScale,
            range = AccessibilitySettings.BUTTON_RANGE,
            testTag = "buttonSizeSlider",
            onChange = { state.update(state.settings.copy(buttonScale = it)) },
        )
        ScaleSlider(
            label = "Screen element size",
            value = settings.uiScale,
            range = AccessibilitySettings.UI_RANGE,
            testTag = "uiSizeSlider",
            onChange = { state.update(state.settings.copy(uiScale = it)) },
        )

        OutlinedButton(
            onClick = { state.update(AccessibilitySettings()) },
            enabled = !settings.isDefault,
            modifier = Modifier.testTag("resetAccessibilityButton"),
        ) {
            Text("Reset accessibility settings")
        }
    }
}

/**
 * Slider in 5% steps. The new size is applied when the user lets go, so the
 * slider does not resize under their finger while dragging.
 */
@Composable
private fun ScaleSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    testTag: String,
    onChange: (Float) -> Unit,
) {
    var dragValue by remember(value) { mutableFloatStateOf(value) }
    val steps = ((range.endInclusive - range.start) * 20f).roundToInt() - 1
    val percent = (dragValue * 100f).roundToInt()

    Text("$label: $percent%")
    Slider(
        value = dragValue,
        onValueChange = { dragValue = it },
        onValueChangeFinished = { onChange(dragValue) },
        valueRange = range,
        steps = steps,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .semantics { contentDescription = "$label, $percent percent" },
    )
}
