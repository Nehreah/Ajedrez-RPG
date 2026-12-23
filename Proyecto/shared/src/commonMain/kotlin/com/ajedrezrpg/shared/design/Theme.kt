package com.ajedrezrpg.shared.design

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ajedrezrpg.shared.domain.army.SoldierOrder

object BoardPalette {
    val LightSquare = Color(0xFFECE3CD)
    val DarkSquare = Color(0xFF1A3128)
    val LightSquareHighContrast = Color(0xFFF7F2E4)
    val DarkSquareHighContrast = Color(0xFF0E1D17)
    val SelectionBorder = Color(0xFFD9B262)
    val SelectionBorderDark = Color(0xFF9E6B21)

    const val LIGHT_SQUARE_HEX = "#ECE3CD"
    const val DARK_SQUARE_HEX = "#1A3128"
}

@Immutable
data class OrderPalette(
    val accentDark: Color,
    val accentLight: Color,
    val containerDark: Color,
    val containerLight: Color,
    val emblemTint: Color,
    val materialTag: String
) {
    fun accent(darkTheme: Boolean): Color = if (darkTheme) accentDark else accentLight
    fun container(darkTheme: Boolean): Color = if (darkTheme) containerDark else containerLight
}

object OrderPalettes {
    val Onice = OrderPalette(
        accentDark = Color(0xFFC8B8E6),
        accentLight = Color(0xFF4C3C6E),
        containerDark = Color(0xFF2B233D),
        containerLight = Color(0xFFE6DFF2),
        emblemTint = Color(0xFFDAD5EA),
        materialTag = "Acero negro y creciente plateada"
    )
    val Alba = OrderPalette(
        accentDark = Color(0xFFF0C97A),
        accentLight = Color(0xFF7A5615),
        containerDark = Color(0xFF332B1D),
        containerLight = Color(0xFFF5EAD0),
        emblemTint = Color(0xFFECC46B),
        materialTag = "Marfil, oro y paño azul"
    )
    val Raiz = OrderPalette(
        accentDark = Color(0xFFD9956C),
        accentLight = Color(0xFF7B4423),
        containerDark = Color(0xFF30241D),
        containerLight = Color(0xFFEDE0D5),
        emblemTint = Color(0xFF8DB37B),
        materialTag = "Cuero, cobre y hojas escalonadas"
    )
    val Astrolabio = OrderPalette(
        accentDark = Color(0xFF8AB8E6),
        accentLight = Color(0xFF244E78),
        containerDark = Color(0xFF1F2A3A),
        containerLight = Color(0xFFDCE7F2),
        emblemTint = Color(0xFFD5A967),
        materialTag = "Bronce, índigo y estrella de ocho puntas"
    )

    fun forOrder(order: SoldierOrder): OrderPalette = when (order) {
        SoldierOrder.ONICE -> Onice
        SoldierOrder.ALBA -> Alba
        SoldierOrder.RAIZ -> Raiz
        SoldierOrder.ASTROLABIO -> Astrolabio
    }
}

@Immutable
data class AjedrezSpacing(
    val xxs: Dp = 4.dp,
    val xs: Dp = 8.dp,
    val sm: Dp = 12.dp,
    val md: Dp = 16.dp,
    val lg: Dp = 24.dp,
    val xl: Dp = 32.dp,
    val minTouchTarget: Dp = 48.dp
)

val AjedrezTypography = Typography(
    headlineSmall = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = 0.3.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 23.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 23.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 15.sp
    )
)

val LocalOrderPalette = staticCompositionLocalOf { OrderPalettes.Onice }
val LocalSpacing = staticCompositionLocalOf { AjedrezSpacing() }
val LocalReducedMotion = staticCompositionLocalOf { false }
val LocalHighContrast = staticCompositionLocalOf { false }

private fun buildDarkColors(
    orderPalette: OrderPalette,
    highContrast: Boolean
): ColorScheme = darkColorScheme(
    primary = if (highContrast) Color(0xFFFFE19C) else Color(0xFFD9B262),
    onPrimary = Color(0xFF15120A),
    primaryContainer = if (highContrast) Color(0xFF283A32) else Color(0xFF1E3028),
    onPrimaryContainer = Color(0xFFF6F0E2),
    secondary = orderPalette.accentDark,
    onSecondary = Color(0xFF0E1814),
    background = if (highContrast) Color(0xFF070F0C) else Color(0xFF0D1915),
    onBackground = if (highContrast) Color(0xFFFFFFFF) else Color(0xFFF2ECE0),
    surface = if (highContrast) Color(0xFF0F1D18) else Color(0xFF14231E),
    onSurface = if (highContrast) Color(0xFFFFFFFF) else Color(0xFFF2ECE0),
    surfaceVariant = if (highContrast) Color(0xFF1E332B) else Color(0xFF1B2E27),
    onSurfaceVariant = if (highContrast) Color(0xFFEAE3D2) else Color(0xFFB7C0B6),
    outline = if (highContrast) Color(0xFFD9B262) else Color(0xFF7B6B46),
    error = Color(0xFFFF9C9C),
    onError = Color(0xFF330A0A)
)

private fun buildLightColors(
    orderPalette: OrderPalette,
    highContrast: Boolean
): ColorScheme = lightColorScheme(
    primary = if (highContrast) Color(0xFF3E290A) else orderPalette.accentLight,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = orderPalette.containerLight,
    onPrimaryContainer = Color(0xFF1B1824),
    secondary = Color(0xFF544462),
    onSecondary = Color(0xFFFFFFFF),
    background = if (highContrast) Color(0xFFFFFFFF) else Color(0xFFF5F1E8),
    onBackground = if (highContrast) Color(0xFF0F0D14) else Color(0xFF1B1824),
    surface = if (highContrast) Color(0xFFF7F4EE) else Color(0xFFEDE6D8),
    onSurface = if (highContrast) Color(0xFF0F0D14) else Color(0xFF1B1824),
    surfaceVariant = if (highContrast) Color(0xFFE5DEC9) else Color(0xFFDCD3C2),
    onSurfaceVariant = if (highContrast) Color(0xFF241E2E) else Color(0xFF3E364A),
    outline = if (highContrast) Color(0xFF3E364A) else Color(0xFF7D728A),
    error = Color(0xFF9C2020),
    onError = Color(0xFFFFFFFF)
)

@Composable
fun AjedrezRpgTheme(
    darkTheme: Boolean = true,
    order: SoldierOrder = SoldierOrder.ONICE,
    highContrast: Boolean = false,
    reducedMotion: Boolean = false,
    content: @Composable () -> Unit
) {
    val orderPalette = OrderPalettes.forOrder(order)
    val colorScheme = if (darkTheme) {
        buildDarkColors(orderPalette, highContrast)
    } else {
        buildLightColors(orderPalette, highContrast)
    }

    CompositionLocalProvider(
        LocalOrderPalette provides orderPalette,
        LocalSpacing provides AjedrezSpacing(),
        LocalReducedMotion provides reducedMotion,
        LocalHighContrast provides highContrast
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AjedrezTypography,
            content = content
        )
    }
}
