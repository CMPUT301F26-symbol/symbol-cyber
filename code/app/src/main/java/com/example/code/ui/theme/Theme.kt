package com.example.code.ui.theme

// AI use: Claude (Anthropic) helped add the accessibility settings (colour blind
// colours, text, button and screen element sizes) to the app theme.

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = Purple80,
    secondary = PurpleGrey80,
    tertiary = Pink80
)

private val LightColorScheme = lightColorScheme(
    primary = Purple40,
    secondary = PurpleGrey40,
    tertiary = Pink40

    /* Other default colors to override
    background = Color(0xFFFFFBFE),
    surface = Color(0xFFFFFBFE),
    onPrimary = Color.White,
    onSecondary = Color.White,
    onTertiary = Color.White,
    onBackground = Color(0xFF1C1B1F),
    onSurface = Color(0xFF1C1B1F),
    */
)

/** Standard minimum touch target before the button size setting is applied. */
private val BASE_TOUCH_TARGET = 48.dp

@Composable
fun CodeTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Dynamic color is available on Android 12+
    dynamicColor: Boolean = true,
    // Accessibility mode; the defaults leave the app unchanged
    accessibility: AccessibilitySettings = AccessibilitySettings(),
    content: @Composable () -> Unit
) {
    val colorScheme = colorSchemeFor(accessibility.colorBlindMode, darkTheme) ?: when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    // Screen element size scales everything; text size scales only text
    val baseDensity = LocalDensity.current
    val density = Density(
        density = baseDensity.density * accessibility.uiScale,
        fontScale = baseDensity.fontScale * accessibility.textScale,
    )

    MaterialTheme(
        colorScheme = colorScheme,
        typography = scaledTypography(Typography, accessibility.buttonScale),
    ) {
        CompositionLocalProvider(
            LocalDensity provides density,
            LocalMinimumInteractiveComponentSize provides BASE_TOUCH_TARGET * accessibility.buttonScale,
            content = content,
        )
    }
}
