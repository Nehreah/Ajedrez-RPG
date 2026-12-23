package com.ajedrezrpg.shared.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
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
    val spacing = LocalSpacing.current
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = spacing.minTouchTarget),
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        )
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge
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
    val spacing = LocalSpacing.current
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = spacing.minTouchTarget),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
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
    val borderColor = if (highlighted) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
    }
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (highlighted) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        border = BorderStroke(if (highlighted) 2.dp else 1.dp, borderColor)
    ) {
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
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.semantics { heading() }
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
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
            TextButton(
                onClick = onBack,
                modifier = Modifier
                    .heightIn(min = spacing.minTouchTarget)
                    .testTag("nav_back")
            ) {
                Text(
                    text = "Atrás",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() }
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (actionLabel != null && onAction != null) {
            TextButton(
                onClick = onAction,
                modifier = Modifier
                    .heightIn(min = spacing.minTouchTarget)
                    .testTag("topbar_action")
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge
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
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = if (highlighted) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        }
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = if (highlighted) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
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
    modifier: Modifier = Modifier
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

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(8.dp))
            .background(backgroundColor)
            .border(
                width = if (selected) 3.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(8.dp)
            )
            .padding(2.dp)
    ) {
        PixelSprite(
            resource = SpriteCatalog.resolve(spec),
            contentDescription = contentDescription,
            modifier = Modifier.fillMaxSize()
        )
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
            .background(palette.containerDark)
            .border(1.dp, palette.emblemTint, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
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
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Text(
            text = emblem.shortCode,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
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

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .selectable(
                selected = selected,
                onClick = onClick,
                role = Role.RadioButton
            )
            .semantics {
                contentDescription = "${order.displayName}. ${order.shortDescription}"
                stateDescription = if (selected) "Seleccionada" else "No seleccionada"
            }
            .testTag("order_option_${order.id}"),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            width = if (selected) 2.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.sm),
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
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = palette.materialTag,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (selected) {
                StatusPill(text = "Activa", highlighted = true)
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
