package com.ajedrezrpg.shared.design

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ajedrezrpg.shared.domain.army.SoldierEmblem
import com.ajedrezrpg.shared.domain.army.SoldierOrder
import com.ajedrezrpg.shared.domain.army.SoldierSpriteSpec
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AjedrezPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val shape = RoundedCornerShape(11.dp)
    val brush = if (enabled) {
        Brush.verticalGradient(
            listOf(Color(0xFFE8C87E), Color(0xFFC49A4C), Color(0xFF96702E))
        )
    } else {
        Brush.verticalGradient(listOf(Color(0xFF3B3B30), Color(0xFF25251E)))
    }
    val borderColor = if (enabled) Color(0xFFFFE3A3) else MedievalColors.GoldMuted.copy(alpha = 0.4f)
    val textColor = if (enabled) Color(0xFF1C140A) else MedievalColors.Subtext.copy(alpha = 0.6f)
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .shadow(if (enabled) 5.dp else 0.dp, shape)
            .clip(shape)
            .background(brush)
            .border(1.4.dp, borderColor, shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 11.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = MedievalSerif,
                fontWeight = FontWeight.Bold,
                fontSize = 15.5.sp
            ),
            color = textColor,
            maxLines = 2
        )
    }
}

@Composable
fun AjedrezSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val shape = RoundedCornerShape(11.dp)
    val brush = if (enabled) {
        Brush.verticalGradient(listOf(Color(0xFF22392E), Color(0xFF13241C)))
    } else {
        Brush.verticalGradient(listOf(Color(0xFF1A2821), Color(0xFF101B15)))
    }
    val borderColor = if (enabled) {
        MedievalColors.GoldMuted
    } else {
        MedievalColors.GoldMuted.copy(alpha = 0.35f)
    }
    val textColor = if (enabled) MedievalColors.GoldLight else MedievalColors.Subtext.copy(alpha = 0.55f)
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(brush)
            .border(1.2.dp, borderColor, shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 11.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = MedievalSerif,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp
            ),
            color = textColor,
            maxLines = 2
        )
    }
}

@Composable
fun AjedrezCard(
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val spacing = LocalSpacing.current
    val shape = RoundedCornerShape(14.dp)
    val borderColor = if (highlighted) {
        MedievalColors.Gold
    } else {
        MedievalColors.CardBorder.copy(alpha = 0.85f)
    }
    val background = if (highlighted) {
        Brush.verticalGradient(listOf(Color(0xFF2A4235), Color(0xFF172B21)))
    } else {
        Brush.verticalGradient(listOf(Color(0xFF1B3027), Color(0xFF10201A)))
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(if (highlighted) 8.dp else 4.dp, shape)
            .clip(shape)
            .background(background)
            .border(if (highlighted) 1.5.dp else 1.dp, borderColor, shape)
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawRect(
                brush = Brush.verticalGradient(
                    0f to Color.White.copy(alpha = 0.05f),
                    0.35f to Color.Transparent
                )
            )
            if (highlighted) {
                val inset = 4.dp.toPx()
                val w = size.width - inset * 2f
                val h = size.height - inset * 2f
                if (w > 0f && h > 0f) {
                    drawRoundRect(
                        color = MedievalColors.GoldLight.copy(alpha = 0.22f),
                        topLeft = Offset(inset, inset),
                        size = Size(w, h),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                        style = Stroke(width = 0.8.dp.toPx())
                    )
                }
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.xs),
            content = content
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontFamily = MedievalSerif),
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.semantics { heading() }
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = MedievalSerif,
                    fontStyle = FontStyle.Italic
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun ScreenTopBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val spacing = LocalSpacing.current
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.xs)
    ) {
        if (onBack != null) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(Brush.verticalGradient(listOf(Color(0xFF54411F), Color(0xFF21180D))))
                    .border(1.4.dp, MedievalColors.Gold, CircleShape)
                    .clickable(role = Role.Button, onClick = onBack)
                    .semantics { contentDescription = "Atrás" }
                    .testTag("nav_back"),
                contentAlignment = Alignment.Center
            ) {
                ElegantIcon(MedievalIcon.CHEVRON_LEFT, size = 20.dp, tint = MedievalColors.GoldLight)
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = MedievalSerif,
                    fontSize = 24.sp
                ),
                color = MedievalColors.GoldLight,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() }
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = MedievalSerif,
                        fontStyle = FontStyle.Italic
                    ),
                    color = MedievalColors.Subtext,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (actionLabel != null && onAction != null) {
            Box(
                modifier = Modifier
                    .heightIn(min = spacing.minTouchTarget)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xFF1B3026))
                    .border(1.dp, MedievalColors.GoldMuted, RoundedCornerShape(22.dp))
                    .clickable(role = Role.Button, onClick = onAction)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .testTag("topbar_action"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = MedievalSerif),
                    color = MedievalColors.GoldLight
                )
            }
        }
    }
}

@Composable
fun StatusPill(
    text: String,
    highlighted: Boolean = false,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                if (highlighted) {
                    Brush.verticalGradient(listOf(Color(0xFFE8CD8C), Color(0xFFC29A4F)))
                } else {
                    Brush.verticalGradient(listOf(Color(0xFF223A2F), Color(0xFF172A21)))
                }
            )
            .border(
                width = 1.dp,
                color = if (highlighted) MedievalColors.GoldLight else MedievalColors.GoldMuted.copy(alpha = 0.6f),
                shape = shape
            )
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = MedievalSerif,
                fontWeight = FontWeight.Bold
            ),
            color = if (highlighted) MedievalColors.RibbonText else MedievalColors.Cream
        )
    }
}

/**
 * Retrato aislado de un soldado sobre una casilla del tablero.
 * Siempre renderiza el PNG con FilterQuality.None.
 */
@Composable
fun SoldierPortrait(
    spec: SoldierSpriteSpec,
    size: Dp,
    isLightSquare: Boolean = true,
    selected: Boolean = false,
    contentDescription: String? = null,
    modifier: Modifier = Modifier,
    soldierId: String? = null
) {
    val highContrast = LocalHighContrast.current
    val backgroundColor = when {
        isLightSquare && highContrast -> BoardPalette.LightSquareHighContrast
        !isLightSquare && highContrast -> BoardPalette.DarkSquareHighContrast
        isLightSquare -> BoardPalette.LightSquare
        else -> BoardPalette.DarkSquare
    }
    val borderColor = when {
        selected && isLightSquare -> BoardPalette.SelectionBorderDark
        selected -> BoardPalette.SelectionBorder
        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
    }
    val shape = RoundedCornerShape(8.dp)

    Box(
        modifier = modifier
            .size(size)
            .shadow(if (selected) 5.dp else 2.dp, shape)
            .clip(shape)
            .background(backgroundColor)
            .border(
                width = if (selected) 3.dp else 1.dp,
                color = borderColor,
                shape = shape
            )
            .padding(2.dp)
    ) {
        UnitImage(spec, soldierId, contentDescription, Modifier.fillMaxSize())
    }
}

/**
 * Emblema geométrico simple de cada orden (no depende de iconos externos ni fuentes especiales).
 */
@Composable
fun OrderEmblemGlyph(
    order: SoldierOrder,
    size: Dp = 28.dp,
    modifier: Modifier = Modifier
) {
    val palette = OrderPalettes.forOrder(order)
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    listOf(palette.containerDark, Color(0xFF0C1712))
                )
            )
            .border(
                width = 1.6.dp,
                brush = Brush.linearGradient(
                    listOf(MedievalColors.GoldLight, palette.emblemTint, MedievalColors.GoldMuted)
                ),
                shape = CircleShape
            )
            .padding(3.dp)
            .border(0.7.dp, palette.emblemTint.copy(alpha = 0.35f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(5.dp)) {
            val w = this.size.width
            val h = this.size.height
            val center = Offset(w / 2f, h / 2f)
            val r = minOf(w, h) / 2f
            val tint = palette.emblemTint

            when (order) {
                SoldierOrder.ONICE -> {
                    drawCircle(color = tint, radius = r, center = center)
                    drawCircle(
                        color = palette.containerDark,
                        radius = r * 0.78f,
                        center = Offset(center.x + r * 0.36f, center.y - r * 0.12f)
                    )
                }
                SoldierOrder.ALBA -> {
                    drawCircle(color = tint, radius = r * 0.6f, center = center)
                    for (i in 0 until 8) {
                        val angle = i * PI / 4.0
                        val start = Offset(
                            center.x + (r * 0.72f * cos(angle)).toFloat(),
                            center.y + (r * 0.72f * sin(angle)).toFloat()
                        )
                        val end = Offset(
                            center.x + (r * cos(angle)).toFloat(),
                            center.y + (r * sin(angle)).toFloat()
                        )
                        drawLine(color = tint, start = start, end = end, strokeWidth = 2f)
                    }
                }
                SoldierOrder.RAIZ -> {
                    val leaf = Path().apply {
                        moveTo(center.x, center.y - r)
                        lineTo(center.x + r * 0.75f, center.y)
                        lineTo(center.x, center.y + r)
                        lineTo(center.x - r * 0.75f, center.y)
                        close()
                    }
                    drawPath(leaf, color = tint)
                    drawLine(
                        color = palette.containerDark,
                        start = Offset(center.x, center.y - r * 0.7f),
                        end = Offset(center.x, center.y + r * 0.75f),
                        strokeWidth = 2f
                    )
                }
                SoldierOrder.ASTROLABIO -> {
                    val outer = r
                    val inner = r * 0.42f
                    val star = Path().apply {
                        for (i in 0 until 16) {
                            val angle = i * PI / 8.0 - PI / 2.0
                            val rad = if (i % 2 == 0) outer else inner
                            val x = center.x + (rad * cos(angle)).toFloat()
                            val y = center.y + (rad * sin(angle)).toFloat()
                            if (i == 0) moveTo(x, y) else lineTo(x, y)
                        }
                        close()
                    }
                    drawPath(star, color = tint)
                }
            }
        }
    }
}

/**
 * Insignia compacta individual para cada soldado del ejército.
 */
@Composable
fun SoldierEmblemBadge(
    emblem: SoldierEmblem,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(6.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xFF253C30), Color(0xFF182B22))))
            .border(1.dp, MedievalColors.GoldMuted.copy(alpha = 0.7f), shape)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = emblem.shortCode,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = MedievalSerif,
                fontWeight = FontWeight.Bold
            ),
            color = MedievalColors.GoldLight
        )
    }
}

/**
 * Tarjeta seleccionable para elegir entre las cuatro órdenes del reino.
 */
@Composable
fun OrderOptionCard(
    order: SoldierOrder,
    selected: Boolean,
    previewSpec: SoldierSpriteSpec,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = OrderPalettes.forOrder(order)
    val spacing = LocalSpacing.current
    val shape = RoundedCornerShape(14.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(if (selected) 8.dp else 4.dp, shape)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    if (selected) {
                        listOf(Color(0xFF2B4335), Color(0xFF172B21))
                    } else {
                        listOf(Color(0xFF1A2F25), Color(0xFF10201A))
                    }
                )
            )
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) MedievalColors.Gold else MedievalColors.CardBorder.copy(alpha = 0.85f),
                shape = shape
            )
            .selectable(
                selected = selected,
                onClick = onClick,
                role = Role.RadioButton
            )
            .semantics {
                contentDescription = "${order.displayName}. ${order.shortDescription}"
                stateDescription = if (selected) "Seleccionada" else "No seleccionada"
            }
            .testTag("order_option_${order.id}")
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth().padding(8.dp)) {
                RealmBanner(order)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = spacing.sm, end = spacing.sm, bottom = spacing.sm, top = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.sm)
            ) {
                SoldierPortrait(
                    spec = previewSpec,
                    size = 56.dp,
                    isLightSquare = true,
                    selected = selected,
                    contentDescription = null
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(spacing.xs)
                    ) {
                        OrderEmblemGlyph(order = order, size = 24.dp)
                        Text(
                            text = order.displayName,
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = MedievalSerif),
                            color = MedievalColors.Cream
                        )
                    }
                    Text(
                        text = palette.materialTag,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = MedievalSerif,
                            fontStyle = FontStyle.Italic
                        ),
                        color = MedievalColors.Subtext
                    )
                }
                if (selected) {
                    StatusPill(text = "Activa", highlighted = true)
                }
            }
        }
    }
}

/**
 * Pequeño indicador visual de casilla de tablero (clara/oscura) para la vista comparativa.
 */
@Composable
fun CheckerSwatch(
    size: Dp = 18.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size).clip(RoundedCornerShape(4.dp))) {
        val halfW = this.size.width / 2f
        val halfH = this.size.height / 2f
        drawRect(BoardPalette.LightSquare, Offset.Zero, Size(halfW, halfH))
        drawRect(BoardPalette.DarkSquare, Offset(halfW, 0f), Size(halfW, halfH))
        drawRect(BoardPalette.DarkSquare, Offset(0f, halfH), Size(halfW, halfH))
        drawRect(BoardPalette.LightSquare, Offset(halfW, halfH), Size(halfW, halfH))
        drawRect(Color.Black.copy(alpha = 0.25f), Offset.Zero, this.size, style = Stroke(1f))
    }
}
