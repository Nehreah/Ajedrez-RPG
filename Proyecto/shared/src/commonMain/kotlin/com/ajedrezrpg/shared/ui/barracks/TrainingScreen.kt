package com.ajedrezrpg.shared.ui.barracks

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ajedrezrpg.shared.design.AjedrezCard
import com.ajedrezrpg.shared.design.AjedrezPrimaryButton
import com.ajedrezrpg.shared.design.AjedrezSecondaryButton
import com.ajedrezrpg.shared.design.BoardPalette
import com.ajedrezrpg.shared.design.LocalSpacing
import com.ajedrezrpg.shared.design.MedievalColors
import com.ajedrezrpg.shared.design.ScreenTopBar
import com.ajedrezrpg.shared.design.SectionHeader
import com.ajedrezrpg.shared.design.StatusPill
import com.ajedrezrpg.shared.design.UnitRenderer
import com.ajedrezrpg.shared.domain.army.KingdomProfile
import com.ajedrezrpg.shared.domain.chess.ChessPiece
import com.ajedrezrpg.shared.domain.chess.ChessRules
import com.ajedrezrpg.shared.domain.chess.Move
import com.ajedrezrpg.shared.domain.chess.PieceKind
import com.ajedrezrpg.shared.domain.chess.Position
import com.ajedrezrpg.shared.domain.chess.Side
import com.ajedrezrpg.shared.domain.chess.Square
import com.ajedrezrpg.shared.domain.progression.ArmyProgression
import com.ajedrezrpg.shared.domain.progression.ProgressionCatalog
import com.ajedrezrpg.shared.domain.progression.TrainingCatalog
import com.ajedrezrpg.shared.domain.progression.TrainingProblem
import com.ajedrezrpg.shared.ui.board.spriteSpecForPiece
import kotlinx.coroutines.delay

private const val TRAINING_AUTO_ADVANCE_MS = 4200L

@Composable
fun TrainingScreen(
    kingdom: KingdomProfile,
    problemId: String,
    progression: ArmyProgression?,
    onSolve: (String, Move) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    catalog: ProgressionCatalog = ProgressionCatalog()
) {
    val spacing = LocalSpacing.current
    var currentProblemId by rememberSaveable(problemId) { mutableStateOf(problemId) }
    val problem = TrainingCatalog.byId(currentProblemId)
    val position = remember(currentProblemId) {
        problem?.let { runCatching { ChessRules.fromFen(it.fen) }.getOrNull() }
    }

    if (problem == null || position == null) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            ScreenTopBar(
                title = "Entrenamiento",
                subtitle = "Problema no disponible",
                onBack = onBack
            )
            AjedrezCard {
                Text(
                    text = "El problema solicitado no existe o su posición es inválida.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                AjedrezPrimaryButton(
                    text = "Volver al cuartel",
                    onClick = onBack,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        return
    }

    val completedIds = progression?.completedTrainingProblemIds.orEmpty()
    val alreadySolved = currentProblemId in completedIds
    val solvedCount = TrainingCatalog.solvedCount(completedIds)
    val totalProblems = TrainingCatalog.problems.size
    val problemIndex = TrainingCatalog.indexOf(currentProblemId).coerceAtLeast(0)
    val nextProblem = TrainingCatalog.nextProblem(currentProblemId)

    var selectedText by rememberSaveable(currentProblemId) { mutableStateOf<String?>(null) }
    var pendingPromotionFrom by rememberSaveable(currentProblemId) { mutableStateOf<String?>(null) }
    var pendingPromotionTo by rememberSaveable(currentProblemId) { mutableStateOf<String?>(null) }
    var localMessage by rememberSaveable(currentProblemId) { mutableStateOf<String?>(null) }
    var showHint by rememberSaveable(currentProblemId) { mutableStateOf(false) }
    var showQuickGuide by rememberSaveable(currentProblemId) { mutableStateOf(false) }
    var attemptCount by rememberSaveable(currentProblemId) { mutableStateOf(0) }
    var pendingSolutionId by rememberSaveable { mutableStateOf<String?>(null) }
    var successVisible by rememberSaveable(currentProblemId) { mutableStateOf(false) }

    val selectedSquare = selectedText?.let { Square.tryFromAlgebraic(it) }
    val legalMoves = remember(position, selectedSquare) {
        selectedSquare?.let { from -> ChessRules.legalMovesFrom(position, from) }.orEmpty()
    }

    fun clearAttempt() {
        selectedText = null
        pendingPromotionFrom = null
        pendingPromotionTo = null
        localMessage = null
    }

    fun goToProblem(id: String) {
        selectedText = null
        pendingPromotionFrom = null
        pendingPromotionTo = null
        localMessage = null
        showHint = false
        showQuickGuide = false
        attemptCount = 0
        pendingSolutionId = null
        successVisible = false
        currentProblemId = id
    }

    fun submitSolution(move: Move) {
        selectedText = null
        pendingPromotionFrom = null
        pendingPromotionTo = null
        localMessage = null
        showHint = false
        pendingSolutionId = currentProblemId
        onSolve(currentProblemId, move)
    }

    fun reportNonSolution(move: Move) {
        selectedText = null
        pendingPromotionFrom = null
        pendingPromotionTo = null
        showHint = true
        attemptCount += 1
        localMessage = "Intento $attemptCount: la jugada ${move.uci} es legal, pero no resuelve este desafío. " +
            "Pista: ${problem.hint}"
    }

    // El avance solo se muestra cuando la progresión confirma que el reto quedó resuelto.
    LaunchedEffect(progression, pendingSolutionId, currentProblemId) {
        val solvedIds = progression?.completedTrainingProblemIds.orEmpty()
        if (pendingSolutionId == currentProblemId && currentProblemId in solvedIds) {
            successVisible = true
        }
    }

    LaunchedEffect(successVisible, currentProblemId) {
        if (successVisible) {
            val next = TrainingCatalog.nextProblem(currentProblemId)
            if (next != null) {
                delay(TRAINING_AUTO_ADVANCE_MS)
                goToProblem(next.id)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.md, vertical = spacing.sm),
        verticalArrangement = Arrangement.spacedBy(spacing.md)
    ) {
        ScreenTopBar(
            title = "Entrenamiento",
            subtitle = "Lección ${problemIndex + 1} de $totalProblems · ${problem.kind.title}",
            onBack = onBack
        )

        AjedrezCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Ruta del cuartel",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "$solvedCount / $totalProblems resueltos",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                if (solvedCount > 0) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(solvedCount.toFloat() / totalProblems)
                            .fillMaxHeight()
                            .background(MedievalColors.Gold)
                    )
                }
            }
        }

        val previousProblem = TrainingCatalog.previousProblem(currentProblemId)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.xs)
        ) {
            AjedrezSecondaryButton(
                text = "← Anterior",
                onClick = {
                    previousProblem?.let { goToProblem(it.id) }
                },
                enabled = previousProblem != null,
                modifier = Modifier
                    .weight(1f)
                    .testTag("training_previous_lesson")
            )
            AjedrezSecondaryButton(
                text = "Siguiente →",
                onClick = { nextProblem?.let { goToProblem(it.id) } },
                enabled = nextProblem != null,
                modifier = Modifier
                    .weight(1f)
                    .testTag("training_next_lesson")
            )
        }

        AjedrezCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Guía rápida del desafío",
                    style = MaterialTheme.typography.titleSmall,
                    color = MedievalColors.Cream
                )
                AjedrezSecondaryButton(
                    text = if (showQuickGuide) "Ocultar" else "¿Cómo jugar?",
                    onClick = { showQuickGuide = !showQuickGuide },
                    modifier = Modifier.testTag("training_toggle_guide")
                )
            }
            if (showQuickGuide) {
                val guideSteps = listOf(
                    "1. Lee el objetivo y la idea clave antes de tocar el tablero.",
                    "2. Toca una pieza blanca resaltada y después una casilla marcada en verde (destino) o rojo (captura).",
                    "3. Si una jugada legal no resuelve el desafío, la pista se abre sola. Puedes ver la pista, reiniciar el intento o pedir la explicación al acertar.",
                    "4. Acierta para ganar +${catalog.trainingReward.gold} oro, +${catalog.trainingReward.supplies} provisión y +${catalog.trainingReward.knowledge} conocimiento."
                )
                guideSteps.forEach { step ->
                    Text(
                        text = step,
                        style = MaterialTheme.typography.bodySmall,
                        color = MedievalColors.Subtext
                    )
                }
            }
            Text(
                text = "Recompensa al acertar: +${catalog.trainingReward.gold} oro · " +
                    "+${catalog.trainingReward.supplies} provisión · " +
                    "+${catalog.trainingReward.knowledge} conocimiento",
                style = MaterialTheme.typography.labelSmall,
                color = MedievalColors.Gold
            )
        }

        AjedrezCard(highlighted = true) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(text = problem.kind.title, highlighted = true)
                if (alreadySolved) {
                    StatusPill(text = "Resuelto antes")
                }
            }
            Text(
                text = problem.title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = problem.prompt,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (problem.lesson.isNotBlank()) {
                Text(
                    text = "Idea clave: ${problem.lesson}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            AjedrezSecondaryButton(
                text = if (showHint) "Ocultar pista" else "Ver pista",
                onClick = { showHint = !showHint },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("training_toggle_hint")
            )
            if (showHint) {
                Text(
                    text = "Pista: ${problem.hint}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.testTag("training_hint_text")
                )
            }
        }

        SectionHeader(
            title = "Tablero",
            subtitle = if (successVisible) {
                "Desafío superado. Observa la explicación antes de continuar."
            } else {
                "Toca una pieza blanca y después su casilla de destino."
            }
        )

        TrainingBoard(
            kingdom = kingdom,
            position = position,
            selected = selectedSquare,
            legalMoves = legalMoves,
            enabled = !successVisible,
            onSquareClick = { square ->
                if (!successVisible) {
                    pendingPromotionFrom = null
                    pendingPromotionTo = null
                    val currentSelected = selectedSquare
                    val clickedPiece = position.board[square]
                    if (currentSelected == null) {
                        if (clickedPiece?.side == Side.WHITE) {
                            selectedText = square.algebraic
                            localMessage = null
                        } else {
                            localMessage = "Selecciona una pieza blanca para mover."
                        }
                    } else if (square == currentSelected) {
                        selectedText = null
                        localMessage = null
                    } else {
                        val candidates = ChessRules.legalMovesFrom(position, currentSelected)
                            .filter { it.to == square }
                        if (candidates.isEmpty()) {
                            if (clickedPiece?.side == Side.WHITE) {
                                selectedText = square.algebraic
                                localMessage = null
                            } else {
                                localMessage = "Movimiento no legal desde ${currentSelected.algebraic}."
                                showHint = true
                            }
                        } else if (candidates.any { it.promotion != null }) {
                            pendingPromotionFrom = currentSelected.algebraic
                            pendingPromotionTo = square.algebraic
                        } else {
                            val move = candidates.first()
                            if (problem.isSolution(move)) {
                                submitSolution(move)
                            } else {
                                reportNonSolution(move)
                            }
                        }
                    }
                }
            }
        )

        if (selectedSquare != null) {
            Text(
                text = "Casilla seleccionada: ${selectedSquare.algebraic}. Destinos legales: " +
                    legalMoves.joinToString(", ") { it.uci }.ifBlank { "ninguno" },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        localMessage?.let { message ->
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.testTag("training_feedback")
            )
        }

        val promotionFrom = pendingPromotionFrom?.let { Square.tryFromAlgebraic(it) }
        val promotionTo = pendingPromotionTo?.let { Square.tryFromAlgebraic(it) }
        if (promotionFrom != null && promotionTo != null && !successVisible) {
            val promotionOptions = remember(position, promotionFrom, promotionTo) {
                ChessRules.legalMovesFrom(position, promotionFrom)
                    .filter { it.to == promotionTo && it.promotion != null }
                    .mapNotNull { it.promotion }
                    .distinct()
            }
            AjedrezCard {
                Text(
                    text = "Elige la promoción para ${promotionFrom.algebraic} → ${promotionTo.algebraic}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs)
                ) {
                    promotionOptions.forEach { kind ->
                        AjedrezSecondaryButton(
                            text = kind.spanishName,
                            onClick = {
                                val move = ChessRules.legalMovesFrom(position, promotionFrom)
                                    .firstOrNull { it.to == promotionTo && it.promotion == kind }
                                if (move != null) {
                                    if (problem.isSolution(move)) {
                                        submitSolution(move)
                                    } else {
                                        reportNonSolution(move)
                                    }
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("training_promotion_${kind.fenChar}")
                        )
                    }
                }
            }
        }

        if (successVisible) {
            AjedrezCard(highlighted = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(text = "¡Correcto!", highlighted = true)
                    Text(
                        text = "Lección ${problemIndex + 1} superada" +
                            if (attemptCount > 0) " · $attemptCount intento(s) fallido(s)" else " · a la primera",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = problem.explanation,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.testTag("training_success_explanation")
                )
                if (nextProblem != null) {
                    Text(
                        text = "Siguiente: Lección ${problemIndex + 2} · ${nextProblem.kind.title}: " +
                            nextProblem.title,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Avanzando automáticamente en unos segundos; también puedes pulsar Siguiente ahora.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    AjedrezSecondaryButton(
                        text = "Siguiente ahora",
                        onClick = { goToProblem(nextProblem.id) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("training_next_now")
                    )
                } else {
                    Text(
                        text = "¡Ruta completada! Has practicado los $totalProblems desafíos del cuartel. " +
                            "Puedes repetir cualquier lección para reforzar.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.xs)
        ) {
            AjedrezSecondaryButton(
                text = "Reiniciar intento",
                onClick = {
                    clearAttempt()
                    attemptCount = 0
                    if (!successVisible) showHint = false
                },
                enabled = !successVisible,
                modifier = Modifier
                    .weight(1f)
                    .testTag("training_reset")
            )
            AjedrezPrimaryButton(
                text = "Volver al cuartel",
                onClick = onBack,
                modifier = Modifier
                    .weight(1f)
                    .testTag("training_back_barracks")
            )
        }
        Spacer(Modifier.height(spacing.sm))
    }
}

@Composable
private fun TrainingBoard(
    kingdom: KingdomProfile,
    position: Position,
    selected: Square?,
    legalMoves: List<Move>,
    enabled: Boolean,
    onSquareClick: (Square) -> Unit
) {
    val movesByTarget = remember(legalMoves) { legalMoves.groupBy { it.to } }
    val rankLabels = remember { (8 downTo 1).map { it.toString() } }
    val fileLabels = remember { ('a'..'h').map { it.toString() } }

    AjedrezCard {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val gridSize = minOf(maxWidth - 26.dp, 360.dp).coerceAtLeast(220.dp)
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(verticalAlignment = Alignment.Top) {
                    Column(
                        modifier = Modifier
                            .width(22.dp)
                            .height(gridSize)
                    ) {
                        rankLabels.forEach { rankLabel ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = rankLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MedievalColors.Subtext,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .size(gridSize)
                            .border(1.5.dp, MedievalColors.GoldMuted)
                    ) {
                        for (rank in 7 downTo 0) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            ) {
                                for (file in 0..7) {
                                    val square = Square(file, rank)
                                    val piece = position.board[square]
                                    val targetMoves = movesByTarget[square].orEmpty()
                                    val isLight = (file + rank) % 2 == 1
                                    val isSelected = selected == square
                                    val isTarget = targetMoves.isNotEmpty()
                                    val isCaptureTarget = isTarget &&
                                        (piece != null || targetMoves.any { it.isEnPassant })
                                    TrainingSquare(
                                        kingdom = kingdom,
                                        square = square,
                                        piece = piece,
                                        isLightSquare = isLight,
                                        isSelected = isSelected,
                                        isTarget = isTarget,
                                        isCaptureTarget = isCaptureTarget,
                                        enabled = enabled,
                                        onClick = { onSquareClick(square) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Spacer(Modifier.width(22.dp))
                    Row(modifier = Modifier.width(gridSize)) {
                        fileLabels.forEach { fileLabel ->
                            Text(
                                text = fileLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MedievalColors.Subtext,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TrainingSquare(
    kingdom: KingdomProfile,
    square: Square,
    piece: ChessPiece?,
    isLightSquare: Boolean,
    isSelected: Boolean,
    isTarget: Boolean,
    isCaptureTarget: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val baseColor = if (isLightSquare) BoardPalette.LightSquare else BoardPalette.DarkSquare
    Box(
        modifier = modifier
            .background(baseColor)
            .then(
                if (isSelected) {
                    Modifier.background(MedievalColors.Gold.copy(alpha = 0.34f))
                } else {
                    Modifier
                }
            )
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .testTag("training_square_${square.algebraic}")
    ) {
        if (piece != null) {
            val spec = remember(kingdom, piece) { spriteSpecForPiece(kingdom, piece) }
            UnitRenderer(
                spec = spec,
                soldierId = piece.id.value,
                side = piece.side,
                selected = isSelected,
                modifier = Modifier.fillMaxSize()
            )
        }
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height
            val shortest = minOf(width, height)
            val center = Offset(width / 2f, height / 2f)

            if (isSelected) {
                drawRect(
                    color = MedievalColors.Gold,
                    style = Stroke(width = 3.dp.toPx())
                )
            }
            if (isTarget) {
                val marker = if (isCaptureTarget) Color(0xFFC23B3B) else Color(0xFF2F8A52)
                if (isCaptureTarget) {
                    drawCircle(
                        color = marker.copy(alpha = 0.14f),
                        radius = shortest * 0.44f,
                        center = center
                    )
                    drawCircle(
                        color = marker,
                        radius = shortest * 0.42f,
                        center = center,
                        style = Stroke(width = 3.dp.toPx())
                    )
                    drawCircle(
                        color = marker,
                        radius = shortest * 0.13f,
                        center = center
                    )
                } else {
                    drawCircle(
                        color = marker.copy(alpha = 0.26f),
                        radius = shortest * 0.32f,
                        center = center
                    )
                    drawCircle(
                        color = marker,
                        radius = shortest * 0.17f,
                        center = center
                    )
                }
            }
        }
    }
}
