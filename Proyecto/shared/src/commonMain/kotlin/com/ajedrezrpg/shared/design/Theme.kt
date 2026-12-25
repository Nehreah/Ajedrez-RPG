package com.ajedrezrpg.shared.design

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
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

private fun buildAjedrezTypography(
    serif: FontFamily,
    body: FontFamily
): Typography = Typography(
    headlineSmall = TextStyle(
        fontFamily = serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 30.sp,
        lineHeight = 35.sp,
        letterSpacing = 0.2.sp
    ),
    titleLarge = TextStyle(
        fontFamily = serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 27.sp
    ),
    titleMedium = TextStyle(
        fontFamily = serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 23.sp
    ),
    titleSmall = TextStyle(
        fontFamily = serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = body,
        fontWeight = FontWeight.Normal,
        fontSize = 17.sp,
        lineHeight = 24.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = body,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 21.sp
    ),
    bodySmall = TextStyle(
        fontFamily = body,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 19.sp
    ),
    labelLarge = TextStyle(
        fontFamily = serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 19.sp
    ),
    labelMedium = TextStyle(
        fontFamily = body,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 17.sp
    ),
    labelSmall = TextStyle(
        fontFamily = body,
        fontWeight = FontWeight.Medium,
        fontSize = 11.5.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.4.sp
    )
)

val LocalOrderPalette = staticCompositionLocalOf { OrderPalettes.Onice }
val LocalSpacing = staticCompositionLocalOf { AjedrezSpacing() }
val LocalReducedMotion = staticCompositionLocalOf { false }
val LocalHighContrast = staticCompositionLocalOf { false }

/**
 * Paleta "bosque profundo" para el tema oscuro. El fondo coincide con el degradado
 * inferior de las ilustraciones para que los encabezados se fundan sin costuras.
 */
private fun buildDarkColors(
    orderPalette: OrderPalette,
    highContrast: Boolean
): ColorScheme = darkColorScheme(
    primary = if (highContrast) Color(0xFFFFE19C) else Color(0xFFD9B262),
    onPrimary = Color(0xFF1A130A),
    primaryContainer = if (highContrast) Color(0xFF2E4438) else Color(0xFF24382E),
    onPrimaryContainer = Color(0xFFF6F0E2),
    secondary = orderPalette.accentDark,
    onSecondary = Color(0xFF0E1814),
    secondaryContainer = if (highContrast) Color(0xFF33443A) else Color(0xFF293C32),
    onSecondaryContainer = Color(0xFFF2ECE0),
    background = if (highContrast) Color(0xFF050D09) else Color(0xFF091510),
    onBackground = if (highContrast) Color(0xFFFFFFFF) else Color(0xFFF2ECE0),
    surface = if (highContrast) Color(0xFF0D1A14) else Color(0xFF10201A),
    onSurface = if (highContrast) Color(0xFFFFFFFF) else Color(0xFFF2ECE0),
    surfaceVariant = if (highContrast) Color(0xFF1B3027) else Color(0xFF1A2C24),
    onSurfaceVariant = if (highContrast) Color(0xFFEDE6D6) else Color(0xFFBCC7B9),
    outline = if (highContrast) Color(0xFFF1D08A) else Color(0xFF8C7441),
    outlineVariant = if (highContrast) Color(0xFF8F7C52) else Color(0xFF3B4A3F),
    error = Color(0xFFFF9C9C),
    onError = Color(0xFF330A0A),
    errorContainer = Color(0xFF3A1A17),
    onErrorContainer = Color(0xFFFFDAD6),
    surfaceContainer = Color(0xFF15271F),
    surfaceContainerHigh = Color(0xFF1A2E25),
    surfaceContainerHighest = Color(0xFF20362C)
)

/**
 * El tema "claro" conserva el lenguaje bosque en tonos musgo más luminosos para que
 * los textos crema, los filetes dorados y los sprites mantengan contraste.
 */
private fun buildLightColors(
    orderPalette: OrderPalette,
    highContrast: Boolean
): ColorScheme = darkColorScheme(
    primary = if (highContrast) Color(0xFFFFE8B0) else Color(0xFFE3BE6D),
    onPrimary = Color(0xFF1C140A),
    primaryContainer = if (highContrast) Color(0xFF3A5140) else Color(0xFF2E4638),
    onPrimaryContainer = Color(0xFFFBF6E9),
    secondary = orderPalette.accentDark,
    onSecondary = Color(0xFF0E1814),
    secondaryContainer = if (highContrast) Color(0xFF3C4F42) else Color(0xFF32483B),
    onSecondaryContainer = Color(0xFFFBF6E9),
    background = if (highContrast) Color(0xFF0A1711) else Color(0xFF0F1F18),
    onBackground = if (highContrast) Color(0xFFFFFFFF) else Color(0xFFF7F1E3),
    surface = if (highContrast) Color(0xFF12231B) else Color(0xFF182C23),
    onSurface = if (highContrast) Color(0xFFFFFFFF) else Color(0xFFF7F1E3),
    surfaceVariant = if (highContrast) Color(0xFF243B30) else Color(0xFF22382D),
    onSurfaceVariant = if (highContrast) Color(0xFFF2ECDD) else Color(0xFFC9D3C4),
    outline = if (highContrast) Color(0xFFF7D68E) else Color(0xFFA08753),
    outlineVariant = if (highContrast) Color(0xFFA89362) else Color(0xFF4A5A4C),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF330A0A),
    errorContainer = Color(0xFF4A211D),
    onErrorContainer = Color(0xFFFFE4E0),
    surfaceContainer = Color(0xFF1E3329),
    surfaceContainerHigh = Color(0xFF243B30),
    surfaceContainerHighest = Color(0xFF2B4438)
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
    val serifFamily = rememberMedievalSerifFamily()
    val bodyFamily = rememberMedievalBodyFamily()
    val typography = remember(serifFamily, bodyFamily) {
        buildAjedrezTypography(serifFamily, bodyFamily)
    }

    CompositionLocalProvider(
        LocalOrderPalette provides orderPalette,
        LocalSpacing provides AjedrezSpacing(),
        LocalReducedMotion provides reducedMotion,
        LocalHighContrast provides highContrast,
        LocalMedievalSerif provides serifFamily,
        LocalMedievalBody provides bodyFamily
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            content = content
        )
    }
}
