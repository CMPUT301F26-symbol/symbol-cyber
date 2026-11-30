/*
 * Accessibility.kt
 * Accessibility mode: colour blind friendly colour schemes and adjustable text,
 * button and screen element sizes. Settings are kept on the device and applied
 * to the whole app through CodeTheme.
 * AI use: Claude (Anthropic) helped write this file and choose the colour palettes
 * (based on the Okabe-Ito colour blind safe palette).
 */
package com.example.code.ui.theme

import android.content.Context
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.isSpecified
import kotlin.math.roundToInt

/** Colour schemes for the common kinds of colour blindness. */
enum class ColorBlindMode(val label: String, val description: String) {
    OFF("Off", "Standard app colours"),
    RED_GREEN("Red-green", "For protanopia and deuteranopia: blue and orange instead of red and green"),
    BLUE_YELLOW("Blue-yellow", "For tritanopia: red and teal instead of blue and yellow"),
    MONOCHROME("Monochrome", "High contrast black, white and grey"),
    ;

    companion object {
        /** Reads a saved name, falling back to [OFF] for anything unknown. */
        fun fromName(name: String?): ColorBlindMode = entries.firstOrNull { it.name == name } ?: OFF
    }
}

/**
 * The user's accessibility choices.
 *
 * @property colorBlindMode colour scheme to use instead of the standard one.
 * @property textScale multiplies every text size.
 * @property buttonScale multiplies button label size and touch target size.
 * @property uiScale multiplies the size of every screen element (spacing, icons, fields).
 */
data class AccessibilitySettings(
    val colorBlindMode: ColorBlindMode = ColorBlindMode.OFF,
    val textScale: Float = 1f,
    val buttonScale: Float = 1f,
    val uiScale: Float = 1f,
) {
    /** Same settings with every size kept inside its allowed range and rounded to 0.05. */
    fun clamped(): AccessibilitySettings = copy(
        textScale = round(textScale.coerceIn(TEXT_RANGE)),
        buttonScale = round(buttonScale.coerceIn(BUTTON_RANGE)),
        uiScale = round(uiScale.coerceIn(UI_RANGE)),
    )

    /** True when nothing differs from the standard app. */
    val isDefault: Boolean get() = this == AccessibilitySettings()

    companion object {
        val TEXT_RANGE = 0.85f..2f
        val BUTTON_RANGE = 1f..2f
        val UI_RANGE = 0.85f..1.5f

        private fun round(value: Float): Float = (value * 20f).roundToInt() / 20f
    }
}

/** Holds the live settings and saves every change. */
class AccessibilityState(
    initial: AccessibilitySettings,
    private val onSave: (AccessibilitySettings) -> Unit = {},
) {
    var settings by mutableStateOf(initial.clamped())
        private set

    fun update(newSettings: AccessibilitySettings) {
        val clamped = newSettings.clamped()
        if (clamped == settings) return
        settings = clamped
        onSave(clamped)
    }
}

/** Accessibility state of the running app, or null outside [AccessibleApp] (e.g. in tests). */
val LocalAccessibility = staticCompositionLocalOf<AccessibilityState?> { null }

/** Saves accessibility settings on this device, so they apply to every mode and survive restarts. */
object AccessibilityPreferences {
    private const val FILE = "accessibility"
    private const val MODE = "colorBlindMode"
    private const val TEXT = "textScale"
    private const val BUTTON = "buttonScale"
    private const val UI = "uiScale"

    fun load(context: Context): AccessibilitySettings {
        val prefs = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        return AccessibilitySettings(
            colorBlindMode = ColorBlindMode.fromName(prefs.getString(MODE, null)),
            textScale = prefs.getFloat(TEXT, 1f),
            buttonScale = prefs.getFloat(BUTTON, 1f),
            uiScale = prefs.getFloat(UI, 1f),
        ).clamped()
    }

    fun save(context: Context, settings: AccessibilitySettings) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit()
            .putString(MODE, settings.colorBlindMode.name)
            .putFloat(TEXT, settings.textScale)
            .putFloat(BUTTON, settings.buttonScale)
            .putFloat(UI, settings.uiScale)
            .apply()
    }
}

/** Root of the app: loads the saved settings and applies them through [CodeTheme]. */
@Composable
fun AccessibleApp(content: @Composable () -> Unit) {
    val context = LocalContext.current.applicationContext
    val state = remember {
        AccessibilityState(AccessibilityPreferences.load(context)) {
            AccessibilityPreferences.save(context, it)
        }
    }
    CompositionLocalProvider(LocalAccessibility provides state) {
        CodeTheme(accessibility = state.settings, content = content)
    }
}

/** Colour scheme for [mode], or null to keep the standard colours. */
fun colorSchemeFor(mode: ColorBlindMode, darkTheme: Boolean): ColorScheme? = when (mode) {
    ColorBlindMode.OFF -> null
    ColorBlindMode.RED_GREEN -> if (darkTheme) {
        darkColorScheme(
            primary = Color(0xFF56B4E9), onPrimary = Color.Black,
            primaryContainer = Color(0xFF004A75), onPrimaryContainer = Color(0xFFD6ECFA),
            secondary = Color(0xFFE69F00), onSecondary = Color.Black,
            secondaryContainer = Color(0xFF5C3F00), onSecondaryContainer = Color(0xFFFFE3B0),
            tertiary = Color(0xFFCC79A7), onTertiary = Color.Black,
            error = Color(0xFFFF9B5E), onError = Color.Black,
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF0072B2), onPrimary = Color.White,
            primaryContainer = Color(0xFFD6ECFA), onPrimaryContainer = Color(0xFF00304D),
            secondary = Color(0xFF8C5A00), onSecondary = Color.White,
            secondaryContainer = Color(0xFFFFE3B0), onSecondaryContainer = Color(0xFF3D2700),
            tertiary = Color(0xFF8E3B6B), onTertiary = Color.White,
            error = Color(0xFFD55E00), onError = Color.White,
        )
    }
    ColorBlindMode.BLUE_YELLOW -> if (darkTheme) {
        darkColorScheme(
            primary = Color(0xFFF48FB1), onPrimary = Color.Black,
            primaryContainer = Color(0xFF7A1F3D), onPrimaryContainer = Color(0xFFFFD9E3),
            secondary = Color(0xFF4DB6AC), onSecondary = Color.Black,
            secondaryContainer = Color(0xFF00504A), onSecondaryContainer = Color(0xFFB2DFDB),
            tertiary = Color(0xFFBDBDBD), onTertiary = Color.Black,
            error = Color(0xFFFF8A80), onError = Color.Black,
        )
    } else {
        lightColorScheme(
            primary = Color(0xFFC2185B), onPrimary = Color.White,
            primaryContainer = Color(0xFFFFD9E3), onPrimaryContainer = Color(0xFF3E0018),
            secondary = Color(0xFF00695C), onSecondary = Color.White,
            secondaryContainer = Color(0xFFB2DFDB), onSecondaryContainer = Color(0xFF00201C),
            tertiary = Color(0xFF424242), onTertiary = Color.White,
            error = Color(0xFFB71C1C), onError = Color.White,
        )
    }
    ColorBlindMode.MONOCHROME -> if (darkTheme) {
        darkColorScheme(
            primary = Color.White, onPrimary = Color.Black,
            primaryContainer = Color(0xFF424242), onPrimaryContainer = Color.White,
            secondary = Color(0xFFE0E0E0), onSecondary = Color.Black,
            secondaryContainer = Color(0xFF303030), onSecondaryContainer = Color.White,
            tertiary = Color(0xFFBDBDBD), onTertiary = Color.Black,
            background = Color.Black, onBackground = Color.White,
            surface = Color.Black, onSurface = Color.White,
            surfaceVariant = Color(0xFF212121), onSurfaceVariant = Color.White,
            outline = Color.White,
            error = Color.White, onError = Color.Black,
            errorContainer = Color(0xFF424242), onErrorContainer = Color.White,
        )
    } else {
        lightColorScheme(
            primary = Color.Black, onPrimary = Color.White,
            primaryContainer = Color(0xFFE0E0E0), onPrimaryContainer = Color.Black,
            secondary = Color(0xFF212121), onSecondary = Color.White,
            secondaryContainer = Color(0xFFEEEEEE), onSecondaryContainer = Color.Black,
            tertiary = Color(0xFF424242), onTertiary = Color.White,
            background = Color.White, onBackground = Color.Black,
            surface = Color.White, onSurface = Color.Black,
            surfaceVariant = Color(0xFFF5F5F5), onSurfaceVariant = Color.Black,
            outline = Color.Black,
            error = Color.Black, onError = Color.White,
            errorContainer = Color(0xFFE0E0E0), onErrorContainer = Color.Black,
        )
    }
}

private fun TextStyle.scaled(scale: Float): TextStyle = copy(
    fontSize = if (fontSize.isSpecified) fontSize * scale else fontSize,
    lineHeight = if (lineHeight.isSpecified) lineHeight * scale else lineHeight,
)

/** Makes button and chip labels bigger, which makes the buttons themselves bigger. */
fun scaledTypography(base: Typography, buttonScale: Float): Typography {
    if (buttonScale == 1f) return base
    return base.copy(
        labelLarge = base.labelLarge.scaled(buttonScale),
        labelMedium = base.labelMedium.scaled(buttonScale),
        labelSmall = base.labelSmall.scaled(buttonScale),
    )
}
