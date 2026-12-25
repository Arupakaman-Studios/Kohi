package com.arupakaman.kohi.uiModules.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Coffee = Color(0xFF6F4E37)
private val CoffeeDark = Color(0xFF1B130D)
private val CoffeeLight = Color(0xFFB58869)

// Body text on the dark background. Coffee itself is too dark to read there.
private val CoffeeReadable = Color(0xFFA67C5F)
private val Cream = Color(0xFFECE2D0)
private val DarkDialog = Color(0xFF2B1F16)

// onSurface = headings, onSurfaceVariant = body text, secondary = icons, primary = buttons and switches.
private val LightColors = lightColorScheme(
    primary = Coffee,
    onPrimary = Cream,
    secondary = Color.White,
    onSecondary = CoffeeDark,
    background = CoffeeLight,
    onBackground = CoffeeDark,
    surface = CoffeeLight,
    onSurface = CoffeeDark,
    onSurfaceVariant = CoffeeDark,
    surfaceContainerHigh = Cream,
    outline = CoffeeDark
)

private val DarkColors = darkColorScheme(
    primary = Coffee,
    onPrimary = Cream,
    secondary = CoffeeLight,
    onSecondary = CoffeeDark,
    background = CoffeeDark,
    onBackground = CoffeeLight,
    surface = CoffeeDark,
    onSurface = CoffeeLight,
    onSurfaceVariant = CoffeeReadable,
    surfaceContainerHigh = DarkDialog,
    outline = Coffee
)

/** Follows the theme chosen in Settings, which KohiApp applies to the whole app as its night mode. */
@Composable
fun KohiTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors, content = content)
}
