package com.ajedrezrpg.shared.design

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Iconografía propia dibujada con vectores (sin emojis del sistema).
 * Trazos dorados, redondeados y reconocibles a tamaño de 14–24 dp.
 */
enum class MedievalIcon {
    SWORD,
    FLAG,
    GATE,
    CAMP,
    BOOK,
    COIN,
    SATCHEL,
    GEAR,
    INFO,
    EDIT,
    LOCK,
    CHAIN,
    CHECK,
    CLOSE,
    ARROW_RIGHT,
    CHEVRON_LEFT,
    CHEVRON_UP,
    CHEVRON_DOWN,
    ROTATE,
    TARGET,
    SCROLL,
    HELMET,
    SHIELD,
    CAPE,
    STAR,
    CREST,
    CROWN,
    ROOK,
    BISHOP,
    KNIGHT,
    PAWN,
    HOURGLASS,
    ELLIPSIS
}

fun iconForGlyph(glyph: String?): MedievalIcon? = when (glyph?.trim()) {
    "⚔", "⚔️", "🗡", "🗡️" -> MedievalIcon.SWORD
    "⚑", "⚐", "🚩" -> MedievalIcon.FLAG
    "⛩", "⛩️", "🏰" -> MedievalIcon.GATE
    "⛺", "⛺️" -> MedievalIcon.CAMP
    "📖", "📕", "📚", "▤" -> MedievalIcon.BOOK
    "📜" -> MedievalIcon.SCROLL
    "🪙", "💰" -> MedievalIcon.COIN
    "🎒" -> MedievalIcon.SATCHEL
    "⚙", "⚙️" -> MedievalIcon.GEAR
    "ⓘ", "ℹ", "ℹ️" -> MedievalIcon.INFO
    "✎", "✏", "✏️" -> MedievalIcon.EDIT
    "🔒", "🔐" -> MedievalIcon.LOCK
    "⛓", "⛓️" -> MedievalIcon.CHAIN
    "✓", "✔" -> MedievalIcon.CHECK
    "✕", "✖", "×" -> MedievalIcon.CLOSE
    "→", "➜", "➤", "›" -> MedievalIcon.ARROW_RIGHT
    "‹", "<" -> MedievalIcon.CHEVRON_LEFT
    "⌃", "▴" -> MedievalIcon.CHEVRON_UP
    "⌄", "▾" -> MedievalIcon.CHEVRON_DOWN
    "↻", "🔄" -> MedievalIcon.ROTATE
    "⌖", "🎯" -> MedievalIcon.TARGET
    "🛡", "🛡️" -> MedievalIcon.SHIELD
    "⛑", "🪖" -> MedievalIcon.HELMET
    "★", "✦" -> MedievalIcon.STAR
    "⚜", "❧" -> MedievalIcon.CREST
    "♛", "♕", "👑" -> MedievalIcon.CROWN
    "♜", "♖" -> MedievalIcon.ROOK
    "♝", "♗" -> MedievalIcon.BISHOP
    "♞", "♘" -> MedievalIcon.KNIGHT
    "♙", "♟" -> MedievalIcon.PAWN
    "◷" -> MedievalIcon.HOURGLASS
    "•••", "…" -> MedievalIcon.ELLIPSIS
    else -> null
}

@Composable
fun ElegantIcon(
    icon: MedievalIcon,
    size: Dp = 20.dp,
    tint: Color = MedievalColors.Gold,
    modifier: Modifier = Modifier,
    contentDescription: String? = null
) {
    Canvas(
        modifier = modifier
            .size(size)
            .then(
                if (contentDescription != null) {
                    Modifier.semantics { this.contentDescription = contentDescription }
                } else {
                    Modifier
                }
            )
    ) {
        drawMedievalIcon(icon, tint)
    }
}

@Composable
fun ElegantGlyph(
    glyph: String?,
    size: Dp = 20.dp,
    tint: Color = MedievalColors.Gold,
    modifier: Modifier = Modifier
) {
    val trimmed = glyph?.trim()
    if (trimmed.isNullOrEmpty()) return
    val icon = iconForGlyph(trimmed)
    if (icon != null) {
        ElegantIcon(icon = icon, size = size, tint = tint, modifier = modifier)
    } else {
        Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
            Text(
                text = trimmed,
                color = tint,
                fontSize = (size.value * 0.84f).sp,
                lineHeight = (size.value * 0.9f).sp
            )
        }
    }
}

private fun DrawScope.drawMedievalIcon(icon: MedievalIcon, tint: Color) {
    val u = size.minDimension / 24f
    fun o(x: Float, y: Float) = Offset(x * u, y * u)
    fun line(x1: Float, y1: Float, x2: Float, y2: Float, w: Float = 2f, color: Color = tint) {
        drawLine(
            color = color,
            start = o(x1, y1),
            end = o(x2, y2),
            strokeWidth = w * u,
            cap = StrokeCap.Round
        )
    }
    fun poly(points: List<Pair<Float, Float>>, w: Float = 2f, close: Boolean = false, fill: Boolean = false, color: Color = tint) {
        val path = Path().apply {
            points.forEachIndexed { index, (x, y) ->
                if (index == 0) moveTo(x * u, y * u) else lineTo(x * u, y * u)
            }
            if (close) close()
        }
        if (fill) drawPath(path, color = color)
        else drawPath(
            path = path,
            color = color,
            style = Stroke(width = w * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
    fun poly(flat: List<Float>, w: Float = 2f, close: Boolean = false, fill: Boolean = false, color: Color = tint) {
        val pairs = flat.chunked(2).map { it[0] to it[1] }
        poly(pairs, w = w, close = close, fill = fill, color = color)
    }
    fun circle(cx: Float, cy: Float, r: Float, w: Float = 2f, fill: Boolean = false, color: Color = tint) {
        if (fill) drawCircle(color = color, radius = r * u, center = o(cx, cy))
        else drawCircle(color = color, radius = r * u, center = o(cx, cy), style = Stroke(width = w * u))
    }
    fun arc(cx: Float, cy: Float, r: Float, start: Float, sweep: Float, w: Float = 2f, color: Color = tint) {
        drawArc(
            color = color,
            startAngle = start,
            sweepAngle = sweep,
            useCenter = false,
            topLeft = o(cx - r, cy - r),
            size = Size(r * 2f * u, r * 2f * u),
            style = Stroke(width = w * u, cap = StrokeCap.Round)
        )
    }
    fun star(cx: Float, cy: Float, outer: Float, inner: Float, points: Int = 5) {
        val path = Path()
        for (i in 0 until points * 2) {
            val angle = -PI / 2.0 + i * PI / points
            val rad = if (i % 2 == 0) outer else inner
            val x = (cx + rad * cos(angle)).toFloat() * u
            val y = (cy + rad * sin(angle)).toFloat() * u
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        drawPath(path, color = tint)
    }

    when (icon) {
        MedievalIcon.SWORD -> {
            line(6f, 18f, 18f, 6f, 2.1f)
            poly(listOf(17.2f, 6.8f, 21f, 3f, 18.8f, 8.2f), fill = true)
            line(4.3f, 13.8f, 10.2f, 19.7f, 2.3f)
            line(3.8f, 20.2f, 6.6f, 17.4f, 3f)
            circle(3.3f, 20.7f, 1.3f, fill = true)
        }

        MedievalIcon.FLAG -> {
            line(6f, 3f, 6f, 21f, 2f)
            poly(listOf(7f, 4.2f, 19.5f, 4.2f, 16.2f, 8.6f, 19.5f, 13f, 7f, 13f), close = true, fill = true)
            circle(12f, 8.4f, 1.1f, fill = true, color = Color(0xFF231B11))
            line(3.5f, 21f, 8.5f, 21f, 2f)
        }

        MedievalIcon.GATE -> {
            poly(listOf(5f, 21f, 5f, 10f, 8f, 5.5f, 12f, 4f, 16f, 5.5f, 19f, 10f, 19f, 21f), w = 2f)
            poly(listOf(8f, 21f, 8f, 11f, 10f, 8.6f, 12f, 7.8f, 14f, 8.6f, 16f, 11f, 16f, 21f), w = 1.5f)
            line(12f, 7.8f, 12f, 21f, 1.5f)
            line(5f, 15f, 19f, 15f, 1.5f)
        }

        MedievalIcon.CAMP -> {
            poly(listOf(12f, 4f, 3f, 20f, 21f, 20f), w = 2f, close = true)
            poly(listOf(12f, 10.5f, 9f, 20f, 15f, 20f), w = 1.6f, close = true, fill = true)
            line(2.5f, 20.5f, 21.5f, 20.5f, 1.8f)
        }

        MedievalIcon.BOOK -> {
            poly(
                listOf(
                    12f, 6f, 9f, 4.6f, 5.6f, 4.4f, 3.5f, 5.4f, 3.5f, 18.6f,
                    6f, 17.6f, 9f, 17.8f, 12f, 19.2f
                ),
                w = 1.9f
            )
            poly(
                listOf(
                    12f, 6f, 15f, 4.6f, 18.4f, 4.4f, 20.5f, 5.4f, 20.5f, 18.6f,
                    18f, 17.6f, 15f, 17.8f, 12f, 19.2f
                ),
                w = 1.9f
            )
            line(12f, 6f, 12f, 19.2f, 1.6f)
            line(6f, 8.6f, 9.4f, 8.8f, 1.2f)
            line(6f, 12f, 9.4f, 12.2f, 1.2f)
            line(14.6f, 8.8f, 18f, 8.6f, 1.2f)
            line(14.6f, 12.2f, 18f, 12f, 1.2f)
        }

        MedievalIcon.SCROLL -> {
            drawRoundRect(
                color = tint,
                topLeft = o(5.5f, 4.5f),
                size = Size(13f * u, 15f * u),
                cornerRadius = CornerRadius(2f * u, 2f * u),
                style = Stroke(width = 1.9f * u)
            )
            line(8.5f, 9f, 15.5f, 9f, 1.2f)
            line(8.5f, 12.5f, 15.5f, 12.5f, 1.2f)
            line(8.5f, 16f, 13f, 16f, 1.2f)
        }

        MedievalIcon.COIN -> {
            circle(12f, 12f, 8.6f, 2.1f)
            circle(12f, 12f, 6.2f, 1.1f)
            poly(listOf(12f, 8f, 14.8f, 12f, 12f, 16f, 9.2f, 12f), close = true, fill = true)
        }

        MedievalIcon.SATCHEL -> {
            poly(
                listOf(7f, 9.5f, 17f, 9.5f, 19f, 13.2f, 18.6f, 17f, 16.5f, 20f, 7.5f, 20f, 5.4f, 17f, 5f, 13.2f),
                w = 1.9f,
                close = true
            )
            poly(listOf(7f, 9.5f, 8.8f, 5.8f, 10.6f, 4.4f, 13.4f, 4.4f, 15.2f, 5.8f, 17f, 9.5f), w = 1.9f)
            circle(12f, 11.8f, 1.5f, fill = true)
        }

        MedievalIcon.GEAR -> {
            circle(12f, 12f, 5.8f, 2.3f)
            for (i in 0 until 8) {
                val angle = i * PI / 4.0
                val a = Offset((12f + 5.8f * cos(angle)).toFloat(), (12f + 5.8f * sin(angle)).toFloat())
                val b = Offset((12f + 9.6f * cos(angle)).toFloat(), (12f + 9.6f * sin(angle)).toFloat())
                drawLine(
                    color = tint,
                    start = Offset(a.x * u, a.y * u),
                    end = Offset(b.x * u, b.y * u),
                    strokeWidth = 2.5f * u,
                    cap = StrokeCap.Round
                )
            }
            circle(12f, 12f, 1.8f, fill = true)
        }

        MedievalIcon.INFO -> {
            circle(12f, 12f, 9f, 1.9f)
            circle(12f, 7.6f, 1.35f, fill = true)
            line(12f, 11f, 12f, 17f, 2.2f)
        }

        MedievalIcon.EDIT -> {
            poly(
                listOf(5f, 19.5f, 6.6f, 14.9f, 16.1f, 5.4f, 18.9f, 8.2f, 9.4f, 17.7f),
                w = 1.9f,
                close = true
            )
            line(14.8f, 6.7f, 17.6f, 9.5f, 1.5f)
            poly(listOf(5f, 19.5f, 6.6f, 14.9f, 9.4f, 17.7f), close = true, fill = true)
            line(13f, 20.5f, 20f, 20.5f, 1.5f)
        }

        MedievalIcon.LOCK -> {
            drawRoundRect(
                color = tint,
                topLeft = o(6f, 10.5f),
                size = Size(12f * u, 10f * u),
                cornerRadius = CornerRadius(2f * u, 2f * u),
                style = Stroke(width = 2f * u)
            )
            poly(listOf(8.5f, 10.5f, 8.5f, 8f, 10f, 5.4f, 12f, 4.6f, 14f, 5.4f, 15.5f, 8f, 15.5f, 10.5f), w = 2f)
            circle(12f, 15f, 1.6f, fill = true)
            line(12f, 16f, 12f, 18.2f, 1.8f)
        }

        MedievalIcon.CHAIN -> {
            rotate(-45f) {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(2.5f * u, 7.5f * u),
                    size = Size(11f * u, 7f * u),
                    cornerRadius = CornerRadius(3.5f * u, 3.5f * u),
                    style = Stroke(width = 1.9f * u)
                )
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(10.5f * u, 9.5f * u),
                    size = Size(11f * u, 7f * u),
                    cornerRadius = CornerRadius(3.5f * u, 3.5f * u),
                    style = Stroke(width = 1.9f * u)
                )
            }
        }

        MedievalIcon.CHECK -> {
            poly(listOf(5f, 12.5f, 10f, 17.5f, 19f, 7f), w = 2.8f)
        }

        MedievalIcon.CLOSE -> {
            line(6f, 6f, 18f, 18f, 2.3f)
            line(18f, 6f, 6f, 18f, 2.3f)
        }

        MedievalIcon.ARROW_RIGHT -> {
            line(4f, 12f, 20f, 12f, 2.2f)
            poly(listOf(14f, 6f, 20f, 12f, 14f, 18f), w = 2.2f)
        }

        MedievalIcon.CHEVRON_LEFT -> {
            poly(listOf(14.5f, 4.5f, 7f, 12f, 14.5f, 19.5f), w = 2.6f)
        }

        MedievalIcon.CHEVRON_UP -> {
            poly(listOf(4.5f, 15f, 12f, 7.5f, 19.5f, 15f), w = 2.6f)
        }

        MedievalIcon.CHEVRON_DOWN -> {
            poly(listOf(4.5f, 9f, 12f, 16.5f, 19.5f, 9f), w = 2.6f)
        }

        MedievalIcon.ROTATE -> {
            arc(12f, 12f, 7.4f, start = 35f, sweep = 280f, w = 2.2f)
            val endAngle = (35f + 280f) * PI / 180.0
            val tx = 12f + 7.4f * cos(endAngle).toFloat()
            val ty = 12f + 7.4f * sin(endAngle).toFloat()
            poly(
                listOf(
                    tx + 4.2f, ty - 1.2f,
                    tx - 0.8f, ty - 4.6f,
                    tx + 1.8f, ty + 2.6f
                ),
                close = true,
                fill = true
            )
        }

        MedievalIcon.TARGET -> {
            circle(12f, 12f, 8f, 1.8f)
            circle(12f, 12f, 3.2f, 1.6f)
            line(12f, 2f, 12f, 6.4f, 1.8f)
            line(12f, 17.6f, 12f, 22f, 1.8f)
            line(2f, 12f, 6.4f, 12f, 1.8f)
            line(17.6f, 12f, 22f, 12f, 1.8f)
        }

        MedievalIcon.HELMET -> {
            poly(listOf(5f, 14f, 5.2f, 9.5f, 7.6f, 6.2f, 12f, 4.4f, 16.4f, 6.2f, 18.8f, 9.5f, 19f, 14f), w = 2f)
            line(3.5f, 14f, 20.5f, 14f, 2.1f)
            line(12f, 9.4f, 12f, 20f, 2f)
            line(6.4f, 14f, 7.2f, 20f, 1.5f)
            line(17.6f, 14f, 16.8f, 20f, 1.5f)
        }

        MedievalIcon.SHIELD -> {
            poly(
                listOf(12f, 3f, 19f, 5.6f, 19f, 12f, 17.4f, 16.4f, 12f, 21f, 6.6f, 16.4f, 5f, 12f, 5f, 5.6f),
                w = 2f,
                close = true
            )
            line(12f, 7f, 12f, 17f, 1.5f)
        }

        MedievalIcon.CAPE -> {
            poly(listOf(8.5f, 4f, 15.5f, 4f, 18f, 8f, 19.5f, 14f, 18f, 20f, 6f, 20f, 4.5f, 14f, 6f, 8f), w = 1.9f, close = true)
            line(12f, 5f, 12f, 20f, 1.2f)
            line(8f, 8.5f, 16f, 8.5f, 1.4f)
        }

        MedievalIcon.STAR -> {
            star(12f, 12.2f, 9.2f, 4.1f, 5)
        }

        MedievalIcon.CREST -> {
            // Flor de lis estilizada
            poly(listOf(12f, 3f, 15.2f, 8f, 14f, 13f, 12f, 16f, 10f, 13f, 8.8f, 8f), close = true, fill = true)
            poly(listOf(11f, 10f, 5f, 6.5f, 4f, 11f, 6.8f, 15.5f, 11f, 15.5f), close = true, fill = true)
            poly(listOf(13f, 10f, 19f, 6.5f, 20f, 11f, 17.2f, 15.5f, 13f, 15.5f), close = true, fill = true)
            line(8f, 17.2f, 16f, 17.2f, 2f)
            line(9.5f, 20.2f, 14.5f, 20.2f, 2f)
        }

        MedievalIcon.CROWN -> {
            poly(listOf(4.5f, 18f, 5.2f, 7.5f, 9.4f, 12f, 12f, 4.5f, 14.6f, 12f, 18.8f, 7.5f, 19.5f, 18f), w = 2f, close = true)
            line(4.5f, 20.5f, 19.5f, 20.5f, 2f)
            circle(5.2f, 6.2f, 1.3f, fill = true)
            circle(12f, 3.4f, 1.4f, fill = true)
            circle(18.8f, 6.2f, 1.3f, fill = true)
        }

        MedievalIcon.ROOK -> {
            poly(
                listOf(
                    7f, 4f, 9.2f, 4f, 9.2f, 6.2f, 10.8f, 6.2f, 10.8f, 4f,
                    13.2f, 4f, 13.2f, 6.2f, 14.8f, 6.2f, 14.8f, 4f,
                    17f, 4f, 17f, 8.2f, 15.8f, 9.4f, 15.8f, 15f,
                    18f, 17.4f, 18f, 20.5f, 6f, 20.5f, 6f, 17.4f, 8.2f, 15f, 8.2f, 9.4f, 7f, 8.2f
                ),
                close = true,
                fill = true
            )
        }

        MedievalIcon.BISHOP -> {
            poly(listOf(12f, 3f, 15.8f, 8f, 15.4f, 12f, 12.5f, 15f, 11.5f, 15f, 8.6f, 12f, 8.2f, 8f), close = true, fill = true)
            circle(12f, 2.8f, 1.3f, fill = true)
            line(12.2f, 8.5f, 14.2f, 10.8f, 1.5f, color = Color(0xFF231B11))
            line(7.5f, 17.2f, 16.5f, 17.2f, 2.2f)
            line(6.2f, 20.4f, 17.8f, 20.4f, 2.4f)
        }

        MedievalIcon.KNIGHT -> {
            poly(
                listOf(
                    7.5f, 20.5f, 8.2f, 15.2f, 6.6f, 12.2f, 7.4f, 8.2f, 10.4f, 5.2f,
                    9.4f, 3.2f, 13.6f, 4f, 17.2f, 7f, 18.2f, 10.6f, 16f, 13.6f,
                    14.6f, 14.4f, 15.6f, 20.5f
                ),
                close = true,
                fill = true
            )
            circle(14.4f, 8.4f, 1f, fill = true, color = Color(0xFF231B11))
        }

        MedievalIcon.PAWN -> {
            circle(12f, 7.5f, 3.2f, fill = true)
            poly(listOf(7.5f, 16f, 9.6f, 11f, 14.4f, 11f, 16.5f, 16f), close = true, fill = true)
            line(7f, 17.8f, 17f, 17.8f, 2.4f)
            line(5.8f, 20.6f, 18.2f, 20.6f, 2.8f)
        }

        MedievalIcon.HOURGLASS -> {
            poly(listOf(6f, 4f, 18f, 4f, 12f, 12f, 18f, 20f, 6f, 20f, 12f, 12f), w = 1.8f, close = true)
            line(5f, 4f, 19f, 4f, 2.2f)
            line(5f, 20f, 19f, 20f, 2.2f)
        }

        MedievalIcon.ELLIPSIS -> {
            circle(5.4f, 12f, 1.6f, fill = true)
            circle(12f, 12f, 1.6f, fill = true)
            circle(18.6f, 12f, 1.6f, fill = true)
        }
    }
}

/**
 * Hoja de laurel dibujada para flanquear títulos y divisores.
 */
@Composable
fun LaurelSprig(
    modifier: Modifier = Modifier,
    color: Color = MedievalColors.GoldMuted,
    mirrored: Boolean = false,
    size: Dp = 26.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val u = this.size.minDimension / 24f
        val tint = color
        fun leaf(cx: Float, cy: Float, angleDeg: Float, length: Float, width: Float) {
            rotate(degrees = if (mirrored) 180f - angleDeg else angleDeg, pivot = Offset(cx * u, cy * u)) {
                val path = Path().apply {
                    moveTo(cx * u, cy * u)
                    quadraticTo(
                        (cx + length * 0.45f) * u, (cy - width) * u,
                        (cx + length) * u, cy * u
                    )
                    quadraticTo(
                        (cx + length * 0.45f) * u, (cy + width) * u,
                        cx * u, cy * u
                    )
                }
                drawPath(path, color = tint)
            }
        }
        val baseX = if (mirrored) 21f else 3f
        val dir = if (mirrored) -1f else 1f
        // Rama principal
        drawLine(
            color = tint.copy(alpha = 0.85f),
            start = Offset(baseX * u, 20f * u),
            end = Offset((baseX + dir * 16f) * u, 6f * u),
            strokeWidth = 1.5f * u,
            cap = StrokeCap.Round
        )
        val angles = listOf(28f, 42f, 56f, 70f)
        angles.forEachIndexed { index, angle ->
            val t = (index + 1) / 5f
            val x = baseX + dir * 15f * t
            val y = 20f - 13.5f * t
            leaf(x, y, if (mirrored) angle else -angle, 5.6f, 2.3f)
            leaf(x, y + 0.8f, if (mirrored) -angle else angle, 5f, 2.1f)
        }
        leaf(baseX + dir * 16f, 5.6f, if (mirrored) 40f else -40f, 4.6f, 2f)
    }
}

/**
 * Título con ramas de laurel simétricas, usado en "Mi compañía" y fichas de soldado.
 */
@Composable
fun LaurelTitle(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = MedievalColors.Cream,
    fontSize: Int = 26,
    highlight: Boolean = true
) {
    androidx.compose.foundation.layout.Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)
    ) {
        if (highlight) LaurelSprig(mirrored = false, size = 26.dp)
        Text(
            text = text,
            style = androidx.compose.material3.MaterialTheme.typography.headlineSmall.copy(
                fontFamily = MedievalSerif,
                fontSize = fontSize.sp,
                letterSpacing = 0.5.sp
            ),
            color = color,
            maxLines = 1
        )
        if (highlight) LaurelSprig(mirrored = true, size = 26.dp)
    }
}
