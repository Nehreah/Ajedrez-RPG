package com.ajedrezrpg.shared.design

import ajedrezrpg.shared.generated.resources.Res
import ajedrezrpg.shared.generated.resources.hero_armory
import ajedrezrpg.shared.generated.resources.hero_barracks
import ajedrezrpg.shared.generated.resources.hero_campaign
import ajedrezrpg.shared.generated.resources.hero_company
import ajedrezrpg.shared.generated.resources.hero_tree
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ajedrezrpg.shared.domain.army.SoldierOrder
import com.ajedrezrpg.shared.domain.army.SoldierProfile
import org.jetbrains.compose.resources.painterResource

object MedievalColors {
    val Gold = Color(0xFFD9B262)
    val GoldLight = Color(0xFFF3D68E)
    val GoldSoft = Color(0xFFC5A35A)
    val GoldMuted = Color(0xFF8C7441)
    val Cream = Color(0xFFF2ECE0)
    val Subtext = Color(0xFFBCC7B9)
    val HexTop = Color(0xFF6B522B)
    val HexMid = Color(0xFF45341D)
    val HexBottom = Color(0xFF241A0F)
    val HexDisabledTop = Color(0xFF27332C)
    val HexDisabledBottom = Color(0xFF16211B)
    val RibbonBg = Color(0xFFDCC38D)
    val RibbonBgLight = Color(0xFFEEDBA8)
    val RibbonText = Color(0xFF2A1F10)
    val ForestTop = Color(0xFF1A3027)
    val ForestBottom = Color(0xFF0F1F19)
    val CardBorder = Color(0xFF6E5C36)
}

/** Ilustraciones pixel-art de cabecera disponibles para las pantallas principales. */
enum class HeroScene {
    TREE,
    BARRACKS,
    CAMPAIGN,
    ARMORY,
    COMPANY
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

private fun hexPath(width: Float, height: Float, inset: Float, bevelDp: Float = 18f): Path {
    val w = width - inset * 2f
    val h = height - inset * 2f
    val b = minOf(bevelDp * 2.4f, h * 0.48f)
    return Path().apply {
        moveTo(inset + b, inset)
        lineTo(inset + w - b, inset)
        lineTo(inset + w, inset + h / 2f)
        lineTo(inset + w - b, inset + h)
        lineTo(inset + b, inset + h)
        lineTo(inset, inset + h / 2f)
        close()
    }
}

/**
 * Encabezado con ilustración pixel-art de la escena, degradado hacia el bosque,
 * botón volver circular de bronce y acción opcional arriba a la derecha.
 */
@Composable
fun HeroBannerHeader(
    order: SoldierOrder,
    onBack: (() -> Unit)? = null,
    rightActionLabel: String? = null,
    rightActionTag: String = "topbar_action",
    onRightAction: (() -> Unit)? = null,
    bannerHeight: Dp = 175.dp,
    hero: HeroScene? = null,
    modifier: Modifier = Modifier
) {
    val bgColor = MaterialTheme.colorScheme.background
    val heroRes = when (hero) {
        HeroScene.TREE -> Res.drawable.hero_tree
        HeroScene.BARRACKS -> Res.drawable.hero_barracks
        HeroScene.CAMPAIGN -> Res.drawable.hero_campaign
        HeroScene.ARMORY -> Res.drawable.hero_armory
        HeroScene.COMPANY -> Res.drawable.hero_company
        null -> null
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(bannerHeight)
            .clip(RoundedCornerShape(bottomStart = 26.dp, bottomEnd = 26.dp))
    ) {
        if (heroRes != null) {
            Image(
                painter = painterResource(heroRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF163127), Color(0xFF0B1B15))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                RealmBanner(order = order)
            }
        }

        if (!LocalReducedMotion.current) {
            OrderAtmosphereOverlay(order = order)
        }

        // Oscurece bordes y funde la base con el fondo del bosque.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color(0xFF030D09).copy(alpha = 0.58f),
                        0.24f to Color.Transparent,
                        0.58f to Color.Transparent,
                        0.82f to bgColor.copy(alpha = 0.74f),
                        1.0f to bgColor
                    )
                )
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, Color(0xFF020A07).copy(alpha = 0.5f)),
                    center = Offset(size.width / 2f, size.height * 0.46f),
                    radius = size.maxDimension * 0.72f
                )
            )
            // Filete dorado inferior que enmarca la ilustración.
            val y = size.height - 1.5.dp.toPx()
            drawLine(
                brush = Brush.horizontalGradient(
                    listOf(
                        Color.Transparent,
                        MedievalColors.GoldMuted.copy(alpha = 0.7f),
                        MedievalColors.Gold.copy(alpha = 0.85f),
                        MedievalColors.GoldMuted.copy(alpha = 0.7f),
                        Color.Transparent
                    )
                ),
                start = Offset(18.dp.toPx(), y),
                end = Offset(size.width - 18.dp.toPx(), y),
                strokeWidth = 1.2.dp.toPx()
            )
        }

        if (onBack != null) {
            HeroRoundAction(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .semantics { contentDescription = "Atrás" }
                    .testTag("nav_back"),
                onClick = onBack
            ) {
                ElegantIcon(
                    icon = MedievalIcon.CHEVRON_LEFT,
                    size = 20.dp,
                    tint = MedievalColors.GoldLight
                )
            }
        }

        if (rightActionLabel != null && onRightAction != null) {
            val rightIcon = iconForGlyph(rightActionLabel)
            if (rightIcon != null) {
                HeroRoundAction(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .testTag(rightActionTag),
                    onClick = onRightAction
                ) {
                    ElegantIcon(
                        icon = rightIcon,
                        size = 20.dp,
                        tint = MedievalColors.GoldLight
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF53401F), Color(0xFF231A0E))
                            )
                        )
                        .border(1.4.dp, MedievalColors.Gold, RoundedCornerShape(22.dp))
                        .clickable(role = Role.Button, onClick = onRightAction)
                        .padding(horizontal = 14.dp, vertical = 9.dp)
                        .testTag(rightActionTag),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = rightActionLabel,
                        color = MedievalColors.GoldLight,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

/**
 * Botón circular de bronce con doble aro dorado para navegación y acciones de cabecera.
 */
@Composable
fun MedievalRoundButton(
    icon: MedievalIcon,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    size: Dp = 46.dp,
    enabled: Boolean = true
) {
    Box(
        modifier = modifier
            .size(size)
            .shadow(if (enabled) 4.dp else 0.dp, CircleShape)
            .clip(CircleShape)
            .background(
                if (enabled) {
                    Brush.verticalGradient(listOf(Color(0xFF5C4727), Color(0xFF21180D)))
                } else {
                    Brush.verticalGradient(listOf(Color(0xFF27332C), Color(0xFF16211B)))
                }
            )
            .border(
                1.5.dp,
                if (enabled) MedievalColors.Gold else MedievalColors.GoldMuted.copy(alpha = 0.45f),
                CircleShape
            )
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics {
                if (contentDescription != null) this.contentDescription = contentDescription
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp)
                .border(0.8.dp, MedievalColors.GoldLight.copy(alpha = 0.4f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            ElegantIcon(
                icon = icon,
                size = size * 0.46f,
                tint = if (enabled) MedievalColors.GoldLight else MedievalColors.Subtext.copy(alpha = 0.55f)
            )
        }
    }
}

@Composable
private fun HeroRoundAction(
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .size(46.dp)
            .shadow(4.dp, CircleShape)
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(Color(0xFF5C4727), Color(0xFF21180D))))
            .border(1.5.dp, MedievalColors.Gold, CircleShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp)
                .border(0.8.dp, MedievalColors.GoldLight.copy(alpha = 0.4f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    }
}

/**
 * Separador ornamental con líneas doradas en degradado, hojas de laurel y rombo central.
 */
@Composable
fun OrnamentalDivider(
    modifier: Modifier = Modifier,
    color: Color = MedievalColors.GoldMuted
) {
    Canvas(modifier = modifier.fillMaxWidth().height(20.dp)) {
        val cy = size.height / 2f
        val cx = size.width / 2f
        val gold = MedievalColors.Gold
        val lineGap = 40.dp.toPx()
        val lineStart = 6.dp.toPx()
        val lineEnd = cx - lineGap
        if (lineEnd > lineStart) {
            drawLine(
                brush = Brush.horizontalGradient(
                    listOf(color.copy(alpha = 0f), color.copy(alpha = 0.78f)),
                    startX = lineStart,
                    endX = lineEnd
                ),
                start = Offset(lineStart, cy),
                end = Offset(lineEnd, cy),
                strokeWidth = 1.1.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                brush = Brush.horizontalGradient(
                    listOf(color.copy(alpha = 0.78f), color.copy(alpha = 0f)),
                    startX = size.width - lineEnd,
                    endX = size.width - lineStart
                ),
                start = Offset(size.width - lineEnd, cy),
                end = Offset(size.width - lineStart, cy),
                strokeWidth = 1.1.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
        // Hojas inclinadas a ambos lados del rombo
        listOf(-1f, 1f).forEach { dir ->
            val px = cx + dir * 23.dp.toPx()
            rotate(degrees = if (dir < 0) -34f else 34f, pivot = Offset(px, cy)) {
                val leaf = Path().apply {
                    val len = 5.4.dp.toPx()
                    val half = 2.2.dp.toPx()
                    moveTo(px - len, cy)
                    quadraticTo(px, cy - half, px + len, cy)
                    quadraticTo(px, cy + half, px - len, cy)
                }
                drawPath(leaf, color = gold.copy(alpha = 0.72f))
            }
        }
        // Rombo doble central
        val r = 4.6.dp.toPx()
        val diamond = Path().apply {
            moveTo(cx, cy - r)
            lineTo(cx + r, cy)
            lineTo(cx, cy + r)
            lineTo(cx - r, cy)
            close()
        }
        drawPath(diamond, color = gold.copy(alpha = 0.95f), style = Stroke(width = 1.5.dp.toPx()))
        val inner = 1.8.dp.toPx()
        val innerDiamond = Path().apply {
            moveTo(cx, cy - inner)
            lineTo(cx + inner, cy)
            lineTo(cx, cy + inner)
            lineTo(cx - inner, cy)
            close()
        }
        drawPath(innerDiamond, color = gold.copy(alpha = 0.9f))
        // Puntos de acompañamiento
        drawCircle(gold.copy(alpha = 0.8f), 1.3.dp.toPx(), Offset(cx - 13.dp.toPx(), cy))
        drawCircle(gold.copy(alpha = 0.8f), 1.3.dp.toPx(), Offset(cx + 13.dp.toPx(), cy))
    }
}

/**
 * Cinta pergamino con extremos en punta para agrupar rangos (Mando, Guardia, Soldados rasos).
 */
private val RibbonShape = GenericShape { size, _ ->
    val point = minOf(size.height * 0.55f, size.width * 0.18f)
    moveTo(0f, size.height / 2f)
    lineTo(point, 0f)
    lineTo(size.width - point, 0f)
    lineTo(size.width, size.height / 2f)
    lineTo(size.width - point, size.height)
    lineTo(point, size.height)
    close()
}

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
        RibbonSideLine(modifier = Modifier.weight(1f))
        Box(
            modifier = Modifier
                .heightIn(min = 32.dp)
                .shadow(3.dp, RibbonShape)
                .clip(RibbonShape)
                .background(
                    Brush.verticalGradient(
                        listOf(MedievalColors.RibbonBgLight, MedievalColors.RibbonBg, Color(0xFFC3A469))
                    )
                )
                .border(1.dp, Color(0xFF8C6C34), RibbonShape)
                .padding(horizontal = 18.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "◆",
                    fontSize = 8.sp,
                    color = MedievalColors.RibbonText.copy(alpha = 0.65f)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = MedievalSerif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        letterSpacing = 0.6.sp
                    ),
                    color = MedievalColors.RibbonText,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = "◆",
                    fontSize = 8.sp,
                    color = MedievalColors.RibbonText.copy(alpha = 0.65f)
                )
            }
        }
        RibbonSideLine(modifier = Modifier.weight(1f), mirrored = true)
    }
}

@Composable
private fun RibbonSideLine(
    modifier: Modifier = Modifier,
    mirrored: Boolean = false
) {
    Canvas(modifier = modifier.height(12.dp)) {
        val cy = size.height / 2f
        val colors = if (mirrored) {
            listOf(Color.Transparent, MedievalColors.GoldMuted.copy(alpha = 0.8f))
        } else {
            listOf(MedievalColors.GoldMuted.copy(alpha = 0.8f), Color.Transparent)
        }
        drawLine(
            brush = Brush.horizontalGradient(colors),
            start = Offset(0f, cy),
            end = Offset(size.width, cy),
            strokeWidth = 1.1.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawCircle(
            color = MedievalColors.GoldMuted.copy(alpha = 0.85f),
            radius = 1.4.dp.toPx(),
            center = Offset(if (mirrored) 4.dp.toPx() else size.width - 4.dp.toPx(), cy)
        )
    }
}

/**
 * Botón principal hexagonal con estética medieval en bronce, bisel y doble filete dorado.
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
        Brush.verticalGradient(
            0.0f to MedievalColors.HexTop,
            0.45f to MedievalColors.HexMid,
            1.0f to MedievalColors.HexBottom
        )
    } else {
        Brush.verticalGradient(
            listOf(MedievalColors.HexDisabledTop, MedievalColors.HexDisabledBottom)
        )
    }
    val borderColor = if (enabled) MedievalColors.Gold else MedievalColors.GoldMuted.copy(alpha = 0.45f)
    val innerBorderColor = if (enabled) {
        MedievalColors.GoldLight.copy(alpha = 0.48f)
    } else {
        MedievalColors.GoldMuted.copy(alpha = 0.2f)
    }
    val textColor = if (enabled) MedievalColors.Cream else MedievalColors.Subtext.copy(alpha = 0.62f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .shadow(if (enabled) 7.dp else 0.dp, shape)
            .clip(shape)
            .background(gradient)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 26.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val outerInset = 1.25.dp.toPx()
            drawPath(
                path = hexPath(w, h, outerInset),
                color = borderColor,
                style = Stroke(width = 2.2.dp.toPx())
            )
            val innerInset = 5.5.dp.toPx()
            drawPath(
                path = hexPath(w, h, innerInset),
                color = innerBorderColor,
                style = Stroke(width = 1.1.dp.toPx())
            )
            if (enabled) {
                // Bisel superior iluminado y sombra inferior
                val b = minOf(18f * 2.4f, h * 0.48f)
                drawLine(
                    color = MedievalColors.GoldLight.copy(alpha = 0.38f),
                    start = Offset(b + 4.dp.toPx(), 5.dp.toPx()),
                    end = Offset(w - b - 4.dp.toPx(), 5.dp.toPx()),
                    strokeWidth = 1.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color.Black.copy(alpha = 0.5f),
                    start = Offset(b + 4.dp.toPx(), h - 5.dp.toPx()),
                    end = Offset(w - b - 4.dp.toPx(), h - 5.dp.toPx()),
                    strokeWidth = 1.6.dp.toPx(),
                    cap = StrokeCap.Round
                )
                // Brillos diagonales del bisel
                drawLine(
                    color = MedievalColors.GoldLight.copy(alpha = 0.22f),
                    start = Offset(6.dp.toPx(), h * 0.32f),
                    end = Offset(b, h * 0.16f),
                    strokeWidth = 1.2.dp.toPx()
                )
                drawLine(
                    color = Color.Black.copy(alpha = 0.35f),
                    start = Offset(w - 6.dp.toPx(), h * 0.66f),
                    end = Offset(w - b, h * 0.84f),
                    strokeWidth = 1.4.dp.toPx()
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (!leadingGlyph.isNullOrBlank()) {
                val leadingTint = if (enabled) MedievalColors.GoldLight else textColor
                ElegantGlyph(glyph = leadingGlyph, size = 20.dp, tint = leadingTint)
                Spacer(Modifier.width(11.dp))
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(21.dp)
                        .background(borderColor.copy(alpha = 0.5f))
                )
                Spacer(Modifier.width(13.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = MedievalSerif,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 19.sp,
                    letterSpacing = 0.3.sp
                ),
                color = textColor,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!trailingGlyph.isNullOrBlank()) {
                Spacer(Modifier.width(10.dp))
                val trailingTint = if (enabled) MedievalColors.GoldLight else textColor
                ElegantGlyph(glyph = trailingGlyph, size = 18.dp, tint = trailingTint)
            }
        }
    }
}

/**
 * Fila de menú con icono en medallón de bronce, título serif, subtítulo en itálica y flecha o candado.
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
    val badgeShape = RoundedCornerShape(11.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(Color(0xFF152921).copy(alpha = 0.72f), Color(0xFF0C1A14).copy(alpha = 0.25f))
                )
            )
            .clickable(enabled = enabled && !locked, role = Role.Button, onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 60.dp)
                .padding(vertical = 9.dp, horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(badgeShape)
                    .background(
                        Brush.verticalGradient(
                            if (locked) {
                                listOf(Color(0xFF24312A), Color(0xFF17221C))
                            } else {
                                listOf(Color(0xFF56431F), Color(0xFF241A0E))
                            }
                        )
                    )
                    .border(
                        width = 1.2.dp,
                        color = if (locked) MedievalColors.GoldMuted.copy(alpha = 0.4f) else MedievalColors.Gold.copy(alpha = 0.85f),
                        shape = badgeShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                ElegantGlyph(
                    glyph = leadingGlyph,
                    size = 21.dp,
                    tint = if (locked) MedievalColors.Subtext.copy(alpha = 0.45f) else MedievalColors.GoldLight
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = MedievalSerif,
                        fontSize = 18.5.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = if (locked) MedievalColors.Subtext.copy(alpha = 0.6f) else MedievalColors.Cream
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = MedievalSerif,
                            fontStyle = FontStyle.Italic,
                            fontSize = 14.sp
                        ),
                        color = if (locked) MedievalColors.Subtext.copy(alpha = 0.5f) else MedievalColors.Subtext
                    )
                }
            }
            ElegantIcon(
                icon = if (locked) MedievalIcon.LOCK else MedievalIcon.ARROW_RIGHT,
                size = if (locked) 17.dp else 18.dp,
                tint = if (locked) MedievalColors.Subtext.copy(alpha = 0.55f) else MedievalColors.Gold
            )
        }
        Canvas(modifier = Modifier.fillMaxWidth().height(1.dp)) {
            drawLine(
                brush = Brush.horizontalGradient(
                    listOf(
                        Color.Transparent,
                        MedievalColors.GoldMuted.copy(alpha = 0.55f),
                        MedievalColors.GoldMuted.copy(alpha = 0.55f),
                        Color.Transparent
                    )
                ),
                start = Offset(8.dp.toPx(), size.height / 2f),
                end = Offset(size.width - 8.dp.toPx(), size.height / 2f),
                strokeWidth = 1.dp.toPx()
            )
        }
    }
}

/**
 * Retrato circular con doble aro dorado para la vista de compañía y fichas.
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
    val ringWidth = if (selected) 2.6.dp else 1.8.dp
    val innerSize = size - if (selected) 12.dp else 10.dp
    Box(
        modifier = modifier
            .size(size)
            .shadow(if (selected) 8.dp else 3.dp, CircleShape)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    listOf(Color(0xFF36503F), Color(0xFF0B1712))
                )
            )
            .border(
                width = ringWidth,
                brush = Brush.linearGradient(
                    listOf(
                        MedievalColors.GoldLight,
                        MedievalColors.Gold,
                        MedievalColors.GoldMuted,
                        MedievalColors.GoldLight
                    )
                ),
                shape = CircleShape
            )
            .then(
                if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier
            )
            .padding(if (selected) 5.dp else 4.dp)
            .clip(CircleShape)
            .border(0.8.dp, Color(0xFF231A0E), CircleShape)
            .padding(1.dp),
        contentAlignment = Alignment.Center
    ) {
        if (hasFounderFace(soldier.id)) {
            FounderFace(soldier = soldier, size = innerSize)
        } else {
            SoldierPortrait(
                spec = soldier.spriteSpecFor(order),
                size = innerSize,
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
    val shape = RoundedCornerShape(13.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(5.dp, shape)
            .clip(shape)
            .background(
                Brush.verticalGradient(listOf(Color(0xFF1C3329), Color(0xFF0F2019)))
            )
            .border(1.1.dp, MedievalColors.GoldMuted, shape)
            .clickable(role = Role.Button, onClick = onClick)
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
                size = 48.dp,
                selected = true
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = soldier.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = MedievalSerif),
                        color = MedievalColors.Cream,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!squareLabel.isNullOrBlank()) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(Color(0xFF26382F))
                                .border(1.dp, MedievalColors.GoldMuted, RoundedCornerShape(5.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = squareLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MedievalColors.Cream
                            )
                        }
                    }
                }
                Text(
                    text = soldier.baseClass.chessName,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = MedievalSerif),
                    color = MedievalColors.Subtext
                )
            }
            val cleanLabel = actionLabel.removeSuffix("→").trim()
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = cleanLabel,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = MedievalSerif,
                        fontStyle = FontStyle.Italic
                    ),
                    color = MedievalColors.Gold
                )
                ElegantIcon(
                    icon = MedievalIcon.ARROW_RIGHT,
                    size = 15.dp,
                    tint = MedievalColors.Gold
                )
            }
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
