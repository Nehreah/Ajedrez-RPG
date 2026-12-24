package com.ajedrezrpg.shared.design

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.ajedrezrpg.shared.domain.army.SoldierClass
import com.ajedrezrpg.shared.domain.army.SoldierOrder
import com.ajedrezrpg.shared.domain.army.SoldierSpriteSpec
import com.ajedrezrpg.shared.domain.chess.Side
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Paleta visual de la peana, el brillo de selección y el remate de orden.
 * Mantener sincronizada con los JSON de `art-source/palettes/`.
 */
data class UnitPalette(
    val rim: Color,
    val glow: Color,
    val lightPedestalTop: Color,
    val lightPedestalSide: Color,
    val darkPedestalTop: Color,
    val darkPedestalSide: Color
)

object UnitPalettes {
    private val Onice = UnitPalette(
        rim = Color(0xFFC8B8E6),
        glow = Color(0xFFC8B8E6),
        lightPedestalTop = Color(0xFFE7D7B1),
        lightPedestalSide = Color(0xFF9C8454),
        darkPedestalTop = Color(0xFF34304A),
        darkPedestalSide = Color(0xFF17131E)
    )
    private val Alba = UnitPalette(
        rim = Color(0xFFF0C97A),
        glow = Color(0xFFF0C97A),
        lightPedestalTop = Color(0xFFF0E2BE),
        lightPedestalSide = Color(0xFFB08E4D),
        darkPedestalTop = Color(0xFF4B3E27),
        darkPedestalSide = Color(0xFF261E12)
    )
    private val Raiz = UnitPalette(
        rim = Color(0xFFD9956C),
        glow = Color(0xFFA9D48B),
        lightPedestalTop = Color(0xFFE0C9A8),
        lightPedestalSide = Color(0xFF9C7048),
        darkPedestalTop = Color(0xFF4B3525),
        darkPedestalSide = Color(0xFF241911)
    )
    private val Astrolabio = UnitPalette(
        rim = Color(0xFFD5A967),
        glow = Color(0xFF8AB8E6),
        lightPedestalTop = Color(0xFFD6DDE8),
        lightPedestalSide = Color(0xFF7A879C),
        darkPedestalTop = Color(0xFF2E3E55),
        darkPedestalSide = Color(0xFF162031)
    )

    fun forOrder(order: SoldierOrder): UnitPalette = when (order) {
        SoldierOrder.ONICE -> Onice
        SoldierOrder.ALBA -> Alba
        SoldierOrder.RAIZ -> Raiz
        SoldierOrder.ASTROLABIO -> Astrolabio
    }
}

/**
 * Estado de desplazamiento de una unidad entre dos casillas, expresado en
 * fracciones de casilla para que el renderizador no dependa del tamaño en píxeles.
 */
data class UnitMotionState(
    val fromFile: Int,
    val toFile: Int,
    val fromRank: Int,
    val toRank: Int,
    val direction: Int,
    val progress: Float,
    val isKnight: Boolean = false,
    val isRook: Boolean = false,
    val isPromotion: Boolean = false
)

/**
 * Fase de ataque de una unidad expresada en fracciones de casilla: [dirX]/[dirY]
 * apuntan hacia el objetivo en pantalla y [progress] va de 0 a 1.
 */
data class UnitAttackState(
    val dirX: Float,
    val dirY: Float,
    val progress: Float
)

private data class UnitAttackProfile(
    val lunge: Float,
    val lift: Float,
    val rays: Int,
    val ring: Boolean
)

private fun attackProfileFor(soldierClass: SoldierClass): UnitAttackProfile = when (soldierClass) {
    SoldierClass.PAWN -> UnitAttackProfile(lunge = 0.12f, lift = 0.02f, rays = 4, ring = false)
    SoldierClass.KNIGHT -> UnitAttackProfile(lunge = 0.24f, lift = 0.12f, rays = 6, ring = true)
    SoldierClass.BISHOP -> UnitAttackProfile(lunge = 0.18f, lift = 0.04f, rays = 4, ring = false)
    SoldierClass.ROOK -> UnitAttackProfile(lunge = 0.15f, lift = 0.02f, rays = 8, ring = true)
    SoldierClass.QUEEN -> UnitAttackProfile(lunge = 0.21f, lift = 0.06f, rays = 8, ring = true)
    SoldierClass.KING -> UnitAttackProfile(lunge = 0.14f, lift = 0.04f, rays = 6, ring = true)
}

private fun movementLiftFor(soldierClass: SoldierClass): Float = when (soldierClass) {
    SoldierClass.PAWN -> 0.085f
    SoldierClass.KNIGHT -> 0.30f
    SoldierClass.BISHOP -> 0.07f
    SoldierClass.ROOK -> 0.035f
    SoldierClass.QUEEN -> 0.10f
    SoldierClass.KING -> 0.075f
}

private fun movementDustFor(soldierClass: SoldierClass): Float = when (soldierClass) {
    SoldierClass.PAWN -> 0.35f
    SoldierClass.KNIGHT -> 0.55f
    SoldierClass.BISHOP -> 0.20f
    SoldierClass.ROOK -> 0.80f
    SoldierClass.QUEEN -> 0.45f
    SoldierClass.KING -> 0.60f
}

/**
 * Contrato visual 2.5D de una unidad: sombra proyectada, peana con relieve por
 * orden, sprite pixel art nítido y capa de figura con elevación/animación.
 * [motion] desplaza la pieza entre casillas y [attack] ejecuta su estocada/impacto.
 */
@Composable
fun UnitRenderer(
    spec: SoldierSpriteSpec,
    soldierId: String?,
    side: Side,
    selected: Boolean,
    modifier: Modifier = Modifier,
    frame: Int = 0,
    motion: UnitMotionState? = null,
    attack: UnitAttackState? = null,
    showBadge: Boolean = true
) {
    val reducedMotion = LocalReducedMotion.current
    val palette = UnitPalettes.forOrder(spec.order)
    val t = if (motion != null) motion.progress.coerceIn(0f, 1f) else 1f
    val hop = if (motion != null) 4f * t * (1f - t) else 0f
    val attackProgress = attack?.progress?.coerceIn(0f, 1f) ?: 0f
    val attackEnergy = if (attack != null) {
        sin(PI * attackProgress).toFloat().coerceIn(0f, 1f)
    } else {
        0f
    }
    val attackProfile = attackProfileFor(spec.soldierClass)
    val motionLift = if (motion != null) hop * movementLiftFor(spec.soldierClass) else 0f
    val attackLift = attackEnergy * attackProfile.lift
    val liftFactor = when {
        motion != null || attack != null -> motionLift + attackLift
        selected && !reducedMotion -> 0.03f
        else -> 0f
    }
    val smoothing = t * t * (3f - 2f * t)
    val easing = when {
        motion == null -> 0f
        motion.isRook || spec.soldierClass == SoldierClass.ROOK -> 1f - t * t
        else -> 1f - smoothing
    }
    val lungeX = if (attack != null) attack.dirX * attackProfile.lunge * attackEnergy else 0f
    val lungeY = if (attack != null) attack.dirY * attackProfile.lunge * attackEnergy else 0f
    val baseCxFraction = 0.5f + lungeX + if (motion != null) {
        motion.direction * (motion.fromFile - motion.toFile) * easing
    } else 0f
    val baseCyFraction = 0.88f + lungeY + if (motion != null) {
        motion.direction * (motion.toRank - motion.fromRank) * easing
    } else 0f

    Box(modifier = modifier.fillMaxSize()) {
        // Sombra proyectada y peana con grosor 2.5D ancladas a la casilla.
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val baseCx = w * baseCxFraction
            val baseCy = h * baseCyFraction

            val shadowScale = (1f - liftFactor * 0.55f).coerceIn(0.65f, 1f)
            val shadowW = w * 0.56f * shadowScale
            val shadowH = h * 0.16f * shadowScale
            // Sombra ambiental ancha + núcleo de contacto más oscuro bajo la peana.
            drawOval(
                color = Color.Black.copy(alpha = 0.20f * shadowScale),
                topLeft = Offset(baseCx - shadowW * 0.58f + w * 0.02f, baseCy - shadowH * 0.72f + h * 0.02f),
                size = Size(shadowW * 1.16f, shadowH * 1.45f)
            )
            drawOval(
                color = Color.Black.copy(alpha = 0.36f * shadowScale),
                topLeft = Offset(baseCx - shadowW / 2f + w * 0.02f, baseCy - shadowH / 2f + h * 0.02f),
                size = Size(shadowW, shadowH)
            )
            drawOval(
                color = Color.Black.copy(alpha = 0.24f * shadowScale),
                topLeft = Offset(baseCx - shadowW * 0.38f + w * 0.02f, baseCy - shadowH * 0.28f + h * 0.02f),
                size = Size(shadowW * 0.76f, shadowH * 0.58f)
            )

            // Polvo de desplazamiento que queda atrás según el peso de la pieza.
            if (motion != null) {
                val dust = sin(PI * t).toFloat().coerceIn(0f, 1f) * movementDustFor(spec.soldierClass)
                if (dust > 0.01f) {
                    val travelX = motion.direction * (motion.fromFile - motion.toFile)
                    val travelY = motion.direction * (motion.toRank - motion.fromRank)
                    val norm = kotlin.math.max(kotlin.math.abs(travelX), kotlin.math.abs(travelY)).coerceAtLeast(1)
                    val puffX = baseCx - w * 0.18f * travelX / norm
                    val puffY = baseCy + h * 0.05f * -travelY / norm
                    val radius = w * (0.055f + 0.05f * t)
                    drawCircle(
                        color = palette.rim.copy(alpha = 0.20f * dust),
                        radius = radius,
                        center = Offset(puffX - w * 0.06f, puffY + h * 0.02f)
                    )
                    drawCircle(
                        color = palette.glow.copy(alpha = 0.16f * dust),
                        radius = radius * 0.7f,
                        center = Offset(puffX + w * 0.07f, puffY - h * 0.01f)
                    )
                }
            }

            val pedW = w * 0.54f
            val pedH = h * 0.15f
            val pedY = baseCy - pedH / 2f - h * liftFactor * 0.30f
            val pedThickness = h * 0.045f
            val isWhiteSide = side == Side.WHITE
            val topColor = if (isWhiteSide) palette.lightPedestalTop else palette.darkPedestalTop
            val sideColor = if (isWhiteSide) palette.lightPedestalSide else palette.darkPedestalSide
            val rimColor = if (selected) MedievalColors.Gold else palette.rim

            drawOval(
                color = sideColor,
                topLeft = Offset(baseCx - pedW / 2f, pedY + pedThickness),
                size = Size(pedW, pedH)
            )
            drawOval(
                color = topColor,
                topLeft = Offset(baseCx - pedW / 2f, pedY),
                size = Size(pedW, pedH)
            )
            // Segundo aro interior con el acento de la orden.
            drawOval(
                color = palette.rim.copy(alpha = if (selected) 0.65f else 0.42f),
                topLeft = Offset(baseCx - pedW * 0.35f, pedY + pedH * 0.22f),
                size = Size(pedW * 0.70f, pedH * 0.54f),
                style = Stroke(width = 0.8.dp.toPx())
            )
            drawOval(
                color = rimColor,
                topLeft = Offset(baseCx - pedW / 2f, pedY),
                size = Size(pedW, pedH),
                style = Stroke(width = 1.4.dp.toPx())
            )
            // Gema frontal con el brillo de la orden y reflejo superior de la peana.
            drawOval(
                color = palette.glow,
                topLeft = Offset(baseCx - pedW * 0.075f, pedY + pedH * 0.70f),
                size = Size(pedW * 0.15f, pedH * 0.30f)
            )
            drawOval(
                color = Color.White.copy(alpha = 0.30f),
                topLeft = Offset(baseCx - pedW * 0.33f, pedY + pedH * 0.16f),
                size = Size(pedW * 0.17f, pedH * 0.11f)
            )

            // Onda de impacto en el suelo durante la estocada.
            if (attack != null && attackProfile.ring && attackEnergy > 0.01f) {
                val ringRadius = w * (0.22f + 0.20f * attackProgress)
                drawOval(
                    color = palette.glow.copy(alpha = 0.42f * attackEnergy),
                    topLeft = Offset(baseCx - ringRadius, baseCy - ringRadius * 0.32f),
                    size = Size(ringRadius * 2f, ringRadius * 0.64f),
                    style = Stroke(width = 1.8.dp.toPx())
                )
            }
        }

        if (selected && !reducedMotion) {
            SelectedPedestalPulse(
                color = palette.glow,
                centerXFraction = baseCxFraction,
                centerYFraction = baseCyFraction,
                widthFraction = 0.60f,
                heightFraction = 0.18f
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val motionX = if (motion != null) {
                        motion.direction * (motion.fromFile - motion.toFile) * size.width * easing
                    } else 0f
                    val motionY = if (motion != null) {
                        motion.direction * (motion.toRank - motion.fromRank) * size.height * easing
                    } else 0f
                    translationX = motionX + lungeX * size.width
                    translationY = motionY + lungeY * size.height - size.height * liftFactor
                    if (motion != null && motion.isPromotion) {
                        scaleX = 1f + 0.10f * hop
                        scaleY = scaleX
                    } else if (motion != null) {
                        val stretch = hop * if (spec.soldierClass == SoldierClass.KNIGHT) 0.10f else 0.045f
                        scaleX = 1f - stretch * 0.35f
                        scaleY = 1f + stretch
                    } else if (attack != null) {
                        val thrust = attackEnergy * if (spec.soldierClass == SoldierClass.ROOK) 0.08f else 0.045f
                        scaleX = 1f + thrust
                        scaleY = 1f + thrust * 0.45f
                    } else {
                        scaleX = if (selected && !reducedMotion) 1.03f else 1f
                        scaleY = scaleX
                    }
                }
        ) {
            UnitImage(
                spec = spec,
                id = soldierId,
                label = null,
                modifier = Modifier.fillMaxSize().padding(4.dp),
                frame = frame
            )
            if (showBadge) {
                val token = if (side == Side.WHITE) CircleShape else RoundedCornerShape(1.dp)
                Box(
                    Modifier
                        .align(Alignment.BottomEnd)
                        .padding(2.dp)
                        .size(9.dp)
                        .clip(token)
                        .background(if (side == Side.WHITE) Color(0xFFFFF5DC) else Color(0xFF141123))
                        .border(1.dp, if (side == Side.WHITE) Color.Black else Color.White, token)
                )
            }
        }

        // Estela y chispas de ataque por encima de la figura, con acento según clase.
        if (attack != null && attackEnergy > 0.01f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val shortest = minOf(w, h)
                val cx = w * baseCxFraction
                val cy = h * baseCyFraction - h * 0.18f
                val dirX = attack.dirX
                val dirY = attack.dirY
                val perpX = -dirY
                val perpY = dirX
                val accent = when (spec.soldierClass) {
                    SoldierClass.KNIGHT -> palette.rim
                    SoldierClass.ROOK -> palette.glow
                    SoldierClass.KING -> MedievalColors.Gold
                    else -> palette.glow
                }
                val trailStart = Offset(cx - dirX * w * 0.24f, cy - dirY * h * 0.24f)
                val trailEnd = Offset(cx + dirX * w * 0.16f, cy + dirY * h * 0.16f)
                drawLine(
                    color = accent.copy(alpha = 0.50f * attackEnergy),
                    start = trailStart,
                    end = trailEnd,
                    strokeWidth = 3.dp.toPx() * (0.5f + attackEnergy),
                    cap = StrokeCap.Round
                )
                val tipX = cx + dirX * w * 0.24f
                val tipY = cy + dirY * h * 0.24f
                val slashLen = shortest * (0.12f + 0.16f * attackProgress)
                drawLine(
                    color = Color.White.copy(alpha = 0.88f * attackEnergy),
                    start = Offset(tipX - perpX * slashLen, tipY - perpY * slashLen),
                    end = Offset(tipX + perpX * slashLen, tipY + perpY * slashLen),
                    strokeWidth = 2.4.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = accent.copy(alpha = 0.75f * attackEnergy),
                    start = Offset(tipX - dirX * slashLen * 0.7f - perpX * slashLen * 0.35f, tipY - dirY * slashLen * 0.7f - perpY * slashLen * 0.35f),
                    end = Offset(tipX + dirX * slashLen * 0.7f + perpX * slashLen * 0.35f, tipY + dirY * slashLen * 0.7f + perpY * slashLen * 0.35f),
                    strokeWidth = 1.6.dp.toPx(),
                    cap = StrokeCap.Round
                )
                if (attackProfile.rays > 0) {
                    val rayInner = shortest * (0.07f + 0.08f * attackProgress)
                    val rayOuter = shortest * (0.16f + 0.16f * attackProgress)
                    for (i in 0 until attackProfile.rays) {
                        val angle = 2.0 * PI * i / attackProfile.rays + attackProgress * 0.8
                        val ux = cos(angle).toFloat()
                        val uy = sin(angle).toFloat()
                        drawLine(
                            color = accent.copy(alpha = 0.62f * attackEnergy),
                            start = Offset(tipX + ux * rayInner, tipY + uy * rayInner),
                            end = Offset(tipX + ux * rayOuter, tipY + uy * rayOuter),
                            strokeWidth = 1.5.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }
                if (attackProfile.ring) {
                    drawCircle(
                        color = accent.copy(alpha = 0.55f * attackEnergy),
                        radius = shortest * (0.10f + 0.22f * attackProgress),
                        center = Offset(tipX, tipY),
                        style = Stroke(width = 1.8.dp.toPx())
                    )
                }
            }
        }
    }
}

@Composable
private fun SelectedPedestalPulse(
    color: Color,
    centerXFraction: Float,
    centerYFraction: Float,
    widthFraction: Float,
    heightFraction: Float
) {
    val transition = rememberInfiniteTransition(label = "unit_selected_pulse")
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "unit_selected_pulse_value"
    )
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val scale = 1f + pulse * 0.10f
        val ringW = w * widthFraction * scale
        val ringH = h * heightFraction * scale
        drawOval(
            color = color.copy(alpha = 0.20f + pulse * 0.34f),
            topLeft = Offset(w * centerXFraction - ringW / 2f, h * centerYFraction - ringH / 2f),
            size = Size(ringW, ringH),
            style = Stroke(width = 1.8.dp.toPx())
        )
    }
}
