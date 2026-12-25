package com.ajedrezrpg.shared.design

import ajedrezrpg.shared.generated.resources.Res
import ajedrezrpg.shared.generated.resources.cormorant_garamond_bold
import ajedrezrpg.shared.generated.resources.cormorant_garamond_medium
import ajedrezrpg.shared.generated.resources.cormorant_garamond_medium_italic
import ajedrezrpg.shared.generated.resources.cormorant_garamond_semibold
import ajedrezrpg.shared.generated.resources.cormorant_garamond_semibold_italic
import ajedrezrpg.shared.generated.resources.eb_garamond_italic
import ajedrezrpg.shared.generated.resources.eb_garamond_medium
import ajedrezrpg.shared.generated.resources.eb_garamond_medium_italic
import ajedrezrpg.shared.generated.resources.eb_garamond_regular
import ajedrezrpg.shared.generated.resources.eb_garamond_semibold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import org.jetbrains.compose.resources.Font

/**
 * Familias tipográficas medievales del proyecto.
 * Cormorant Garamond aporta titulares y botones; EB Garamond, el cuerpo de texto.
 * Ambas se distribuyen con licencia SIL Open Font License (ver carpeta licenses/).
 */
val LocalMedievalSerif = staticCompositionLocalOf<FontFamily> { FontFamily.Serif }
val LocalMedievalBody = staticCompositionLocalOf<FontFamily> { FontFamily.SansSerif }

val MedievalSerif: FontFamily
    @Composable get() = LocalMedievalSerif.current

val MedievalBody: FontFamily
    @Composable get() = LocalMedievalBody.current

@Composable
internal fun rememberMedievalSerifFamily(): FontFamily = FontFamily(
    Font(Res.font.cormorant_garamond_medium, FontWeight.Normal, FontStyle.Normal),
    Font(Res.font.cormorant_garamond_medium, FontWeight.Medium, FontStyle.Normal),
    Font(Res.font.cormorant_garamond_semibold, FontWeight.SemiBold, FontStyle.Normal),
    Font(Res.font.cormorant_garamond_bold, FontWeight.Bold, FontStyle.Normal),
    Font(Res.font.cormorant_garamond_medium_italic, FontWeight.Normal, FontStyle.Italic),
    Font(Res.font.cormorant_garamond_medium_italic, FontWeight.Medium, FontStyle.Italic),
    Font(Res.font.cormorant_garamond_semibold_italic, FontWeight.SemiBold, FontStyle.Italic),
    Font(Res.font.cormorant_garamond_semibold_italic, FontWeight.Bold, FontStyle.Italic)
)

@Composable
internal fun rememberMedievalBodyFamily(): FontFamily = FontFamily(
    Font(Res.font.eb_garamond_regular, FontWeight.Normal, FontStyle.Normal),
    Font(Res.font.eb_garamond_medium, FontWeight.Medium, FontStyle.Normal),
    Font(Res.font.eb_garamond_semibold, FontWeight.SemiBold, FontStyle.Normal),
    Font(Res.font.eb_garamond_regular, FontWeight.Bold, FontStyle.Normal),
    Font(Res.font.eb_garamond_italic, FontWeight.Normal, FontStyle.Italic),
    Font(Res.font.eb_garamond_medium_italic, FontWeight.Medium, FontStyle.Italic),
    Font(Res.font.eb_garamond_italic, FontWeight.SemiBold, FontStyle.Italic),
    Font(Res.font.eb_garamond_medium_italic, FontWeight.Bold, FontStyle.Italic)
)
