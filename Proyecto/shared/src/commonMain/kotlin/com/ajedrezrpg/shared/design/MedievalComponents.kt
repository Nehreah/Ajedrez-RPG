package com.ajedrezrpg.shared.design

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ajedrezrpg.shared.domain.army.SoldierOrder
import com.ajedrezrpg.shared.domain.army.SoldierProfile

object MedievalColors {
    val Gold = Color(0xFFD9B262)
    val GoldSoft = Color(0xFFC5A35A)
    val GoldMuted = Color(0xFF8C7441)
    val Cream = Color(0xFFF2ECE0)
    val Subtext = Color(0xFFB7C0B6)
    val HexTop = Color(0xFF473720)
    val HexBottom = Color(0xFF231B11)
    val HexDisabledTop = Color(0xFF262B27)
    val HexDisabledBottom = Color(0xFF171D1A)
    val RibbonBg = Color(0xFFD6BE8B)
    val RibbonText = Color(0xFF241B0E)
}

/**
 * Forma hexagonal alargada para los botones principales medievales.
 */
fun medievalHexShape(bevelDp: Float = 18f) = GenericShape { size, _ ->
    val b = minOf(bevelDp * 2.4f, size.height * 0.48f)
    moveTo(b, 0f)
    lineTo(size.width - b, 0f)
    lineTo(size.width, size.height / 2f)
    lineTo(size.width - b, size.height)
    lineTo(b, size.height)
    lineTo(0f, size.height / 2f)
    close()
}

/**
 * Encabezado con ilustración de la orden desvanecida hacia el fondo oscuro,
 * botón volver minimalista (<) y acción opcional arriba a la derecha.
 */
@Composable
fun HeroBannerHeader(
    order: SoldierOrder,
    onBack: (() -> Unit)? = null,
    rightActionLabel: String? = null,
    rightActionTag: String = "topbar_action",
    onRightAction: (() -> Unit)? = null,
    bannerHeight: Dp = 175.dp,
    modifier: Modifier = Modifier
) {
    val bgColor = MaterialTheme.colorScheme.background
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(bannerHeight)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            RealmBanner(order = order)
            if (!LocalReducedMotion.current) {
                OrderAtmosphereOverlay(order = order)
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Black.copy(alpha = 0.25f),
                            0.45f to Color.Transparent,
                            0.82f to bgColor.copy(alpha = 0.72f),
                            1.0f to bgColor
                        )
                    )
            )
        }

        if (onBack != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.35f))
                    .clickable(role = Role.Button, onClick = onBack)
                    .semantics { contentDescription = "Atrás" }
                    .testTag("nav_back"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "‹",
                    color = MedievalColors.Cream,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Light
                )
            }
        }

        if (rightActionLabel != null && onRightAction != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color.Black.copy(alpha = 0.35f))
                    .clickable(role = Role.Button, onClick = onRightAction)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .testTag(rightActionTag),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = rightActionLabel,
                    color = MedievalColors.Gold,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

/**
 * Separador ornamental con línea dorada y rombo hueco central.
 */
@Composable
fun OrnamentalDivider(
    modifier: Modifier = Modifier,
    color: Color = MedievalColors.GoldMuted
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            thickness = 1.dp,
            color = color.copy(alpha = 0.6f)
        )
        Canvas(modifier = Modifier.size(10.dp)) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val r = size.minDimension / 2f - 1f
            val diamond = Path().apply {
                moveTo(c.x, c.y - r)
                lineTo(c.x + r, c.y)
                lineTo(c.x, c.y + r)
                lineTo(c.x - r, c.y)
                close()
            }
            drawPath(diamond, color = MedievalColors.Gold, style = Stroke(width = 2f))
        }
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            thickness = 1.dp,
            color = color.copy(alpha = 0.6f)
        )
    }
}

/**
 * Encabezado de cinta pergamino para agrupar rangos (Mando, Guardia, Soldados rasos).
 */
@Composable
fun RibbonHeader(
    title: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            thickness = 1.dp,
            color = MedievalColors.GoldMuted.copy(alpha = 0.65f)
        )
        Surface(
            shape = RoundedCornerShape(4.dp),
            color = MedievalColors.RibbonBg,
            border = BorderStroke(1.dp, MedievalColors.GoldMuted)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.SemiBold
                ),
                color = MedievalColors.RibbonText,
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .semantics { heading() }
            )
        }
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            thickness = 1.dp,
            color = MedievalColors.GoldMuted.copy(alpha = 0.65f)
        )
    }
}

/**
 * Botón principal hexagonal con estética medieval en bronce y oro.
 */
@Composable
fun MedievalHexButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingGlyph: String? = null,
    trailingGlyph: String? = null,
    enabled: Boolean = true
) {
    val shape = medievalHexShape(18f)
    val gradient = if (enabled) {
        Brush.verticalGradient(listOf(MedievalColors.HexTop, MedievalColors.HexBottom))
    } else {
        Brush.verticalGradient(listOf(MedievalColors.HexDisabledTop, MedievalColors.HexDisabledBottom))
    }
    val borderColor = if (enabled) MedievalColors.Gold else MedievalColors.GoldMuted.copy(alpha = 0.45f)
    val textColor = if (enabled) MedievalColors.Cream else MedievalColors.Subtext.copy(alpha = 0.6f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .clip(shape)
            .background(gradient)
            .border(1.5.dp, borderColor, shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (!leadingGlyph.isNullOrBlank()) {
                Text(
                    text = leadingGlyph,
                    color = if (enabled) MedievalColors.Gold else textColor,
                    fontSize = 18.sp
                )
                Spacer(Modifier.width(12.dp))
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(20.dp)
                        .background(borderColor.copy(alpha = 0.65f))
                )
                Spacer(Modifier.width(14.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = FontFamily.Serif,
                    fontSize = 19.sp
                ),
                color = textColor,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!trailingGlyph.isNullOrBlank()) {
                Spacer(Modifier.width(10.dp))
                Text(
                    text = trailingGlyph,
                    color = if (enabled) MedievalColors.Gold else textColor,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/**
 * Fila de menú con icono, título, subtítulo en itálica y flecha o candado a la derecha.
 */
@Composable
fun MedievalMenuRow(
    title: String,
    subtitle: String? = null,
    leadingGlyph: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    locked: Boolean = false,
    enabled: Boolean = true
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable(enabled = enabled && !locked, role = Role.Button, onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(vertical = 10.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier.size(34.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = leadingGlyph,
                    fontSize = 22.sp,
                    color = if (locked) MedievalColors.Subtext.copy(alpha = 0.5f) else MedievalColors.Gold
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = FontFamily.Serif,
                        fontSize = 18.sp
                    ),
                    color = if (locked) MedievalColors.Subtext.copy(alpha = 0.65f) else MedievalColors.Cream
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Serif,
                            fontStyle = FontStyle.Italic,
                            fontSize = 13.sp
                        ),
                        color = MedievalColors.Subtext
                    )
                }
            }
            Text(
                text = if (locked) "🔒" else "→",
                color = if (locked) MedievalColors.Subtext.copy(alpha = 0.6f) else MedievalColors.Gold,
                fontSize = if (locked) 15.sp else 19.sp
            )
        }
        HorizontalDivider(
            thickness = 0.8.dp,
            color = MedievalColors.GoldMuted.copy(alpha = 0.45f)
        )
    }
}

/**
 * Retrato circular con aro dorado para la vista de compañía.
 */
@Composable
fun CircularFounderPortrait(
    soldier: SoldierProfile,
    order: SoldierOrder,
    size: Dp,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val ringColor = if (selected) MedievalColors.Gold else MedievalColors.GoldMuted
    val ringWidth = if (selected) 3.dp else 1.5.dp
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surface)
            .border(ringWidth, ringColor, CircleShape)
            .then(
                if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier
            )
            .padding(2.dp),
        contentAlignment = Alignment.Center
    ) {
        if (hasFounderFace(soldier.id)) {
            FounderFace(soldier = soldier, size = size - 4.dp)
        } else {
            SoldierPortrait(
                spec = soldier.spriteSpecFor(order),
                size = size - 4.dp,
                isLightSquare = true,
                selected = selected,
                contentDescription = soldier.name
            )
        }
    }
}

/**
 * Barra inferior de soldado seleccionado con acceso directo a su ficha.
 */
@Composable
fun BottomSelectionBar(
    soldier: SoldierProfile,
    order: SoldierOrder,
    squareLabel: String? = null,
    actionLabel: String = "Ver ficha →",
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MedievalColors.GoldMuted)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CircularFounderPortrait(
                soldier = soldier,
                order = order,
                size = 44.dp,
                selected = true
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = soldier.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MedievalColors.Cream,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!squareLabel.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MedievalColors.GoldMuted)
                        ) {
                            Text(
                                text = squareLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MedievalColors.Cream,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = soldier.baseClass.chessName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MedievalColors.Subtext
                )
            }
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = FontFamily.Serif,
                    fontStyle = FontStyle.Italic
                ),
                color = MedievalColors.Gold
            )
        }
    }
}

@Composable
private fun OrderAtmosphereOverlay(order: SoldierOrder) {
    val transition = rememberInfiniteTransition()
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        )
    )
    val moteColor = when (order) {
        SoldierOrder.ONICE -> Color(0xFFC8B8E6)
        SoldierOrder.ALBA -> Color(0xFFF3D48A)
        SoldierOrder.RAIZ -> Color(0xFFB5E07A)
        SoldierOrder.ASTROLABIO -> Color(0xFF9AC9F5)
    }
    Canvas(modifier = Modifier.fillMaxSize()) {
        val seeds = listOf(0.12f, 0.27f, 0.43f, 0.58f, 0.74f, 0.88f)
        seeds.forEachIndexed { idx, xRatio ->
            val drift = (phase + idx * 0.17f) % 1f
            val x = size.width * xRatio + kotlin.math.sin((drift * 6.28f).toDouble()).toFloat() * 10f
            val y = size.height * (1f - drift)
            val alpha = kotlin.math.sin((drift * 3.1415f).toDouble()).toFloat().coerceIn(0f, 1f) * 0.55f
            val radius = (2.2f + (idx % 3) * 0.9f).dp.toPx()
            drawCircle(
                color = moteColor.copy(alpha = alpha),
                radius = radius,
                center = Offset(x, y)
            )
        }
    }
}
