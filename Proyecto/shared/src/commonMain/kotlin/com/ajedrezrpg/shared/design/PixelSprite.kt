package com.ajedrezrpg.shared.design

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.layout.ContentScale
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.imageResource

/**
 * Dibuja un sprite PNG sin suavizado (FilterQuality.None) para conservar píxeles nítidos.
 */
@Composable
fun PixelSprite(
    resource: DrawableResource,
    contentDescription: String?,
    modifier: Modifier = Modifier
) {
    val bitmap = imageResource(resource)
    val painter = remember(bitmap) {
        BitmapPainter(
            image = bitmap,
            filterQuality = FilterQuality.None
        )
    }
    Image(
        painter = painter,
        contentDescription = contentDescription,
        contentScale = ContentScale.Fit,
        modifier = modifier
    )
}
