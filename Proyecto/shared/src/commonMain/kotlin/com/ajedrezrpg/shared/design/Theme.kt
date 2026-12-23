package com.ajedrezrpg.shared.design

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object BoardPalette {
    val LightSquare = Color(0xFFD8CEB8)
    val DarkSquare = Color(0xFF4B435C)
    val SelectionBorder = Color(0xFFECC488)
    val SelectionBorderDark = Color(0xFF9E6B21)

    const val LIGHT_SQUARE_HEX = "#D8CEB8"
    const val DARK_SQUARE_HEX = "#4B435C"
}

private val DarkColors = darkColorScheme(
    primary = Color(0xFFECC488),
    onPrimary = Color(0xFF231B10),
    secondary = Color(0xFF9F91B2),
    onSecondary = Color(0xFF171523),
    background = Color(0xFF171523),
    onBackground = Color(0xFFF3EFE6),
    surface = Color(0xFF231E33),
    onSurface = Color(0xFFF3EFE6),
    surfaceVariant = Color(0xFF3B334B),
    onSurfaceVariant = Color(0xFFD7CFE0),
    outline = Color(0xFF71667F)
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF6B4C23),
    onPrimary = Color(0xFFFFFFFF),
    secondary = Color(0xFF544462),
    onSecondary = Color(0xFFFFFFFF),
    background = Color(0xFFF5F1E8),
    onBackground = Color(0xFF1B1824),
    surface = Color(0xFFEDE6D8),
    onSurface = Color(0xFF1B1824),
    surfaceVariant = Color(0xFFDCD3C2),
    onSurfaceVariant = Color(0xFF3E364A),
    outline = Color(0xFF7D728A)
)

@Composable
fun AjedrezRpgTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
