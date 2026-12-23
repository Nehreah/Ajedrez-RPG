package com.ajedrezrpg.shared.ui.barracks

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ajedrezrpg.shared.design.AjedrezCard
import com.ajedrezrpg.shared.design.AjedrezPrimaryButton
import com.ajedrezrpg.shared.design.AjedrezSecondaryButton
import com.ajedrezrpg.shared.design.BoardPalette
import com.ajedrezrpg.shared.design.LocalSpacing
import com.ajedrezrpg.shared.design.MedievalColors
import com.ajedrezrpg.shared.design.ScreenTopBar
import com.ajedrezrpg.shared.design.SectionHeader
import com.ajedrezrpg.shared.design.StatusPill
import com.ajedrezrpg.shared.domain.chess.ChessPiece
import com.ajedrezrpg.shared.domain.chess.ChessRules
import com.ajedrezrpg.shared.domain.chess.Move
import com.ajedrezrpg.shared.domain.chess.PieceKind
import com.ajedrezrpg.shared.domain.chess.Position
import com.ajedrezrpg.shared.domain.chess.Side
import com.ajedrezrpg.shared.domain.chess.Square
import com.ajedrezrpg.shared.domain.progression.ArmyProgression
import com.ajedrezrpg.shared.domain.progression.TrainingCatalog

@Composable
fun TrainingScreen(
    problemId: String,
    progression: ArmyProgression?,
    onSolve: (Move) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = LocalSpacing.current
    val problem = TrainingCatalog.byId(problemId)
    val position = remember(problemId) {
        problem?.let { runCatching { ChessRules.fromFen(it.fen) }.getOrNull() }
    }
    var selected by remember(problemId) { mutableStateOf<Square?>(null) }
    var pendingPromotion by remember(problemId) { mutableStateOf<Pair<Square, Square>?>(null) }
    var localMessage by remember(problemId) { mutableStateOf<String?>(null) }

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

    val solved = progression?.completedTrainingProblemIds?.contains(problem.id) == true
    val legalMoves = remember(position, selected) {
        selected?.let { from -> ChessRules.legalMovesFrom(position, from) }.orEmpty()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.md, vertical = spacing.sm),
        verticalArrangement = Arrangement.spacedBy(spacing.md)
    ) {
        ScreenTopBar(
            title = "${problem.kind.title} · ${problem.title}",
            subtitle = "Entrenamiento sin esperas · recompensa repetible",
            onBack = onBack
        )

        AjedrezCard(highlighted = true) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.xs)
            ) {
                Text(
                    text = problem.prompt,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                if (solved) {
                    StatusPill(text = "Resuelto", highlighted = true)
                }
            }
            Text(
                text = problem.hint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            localMessage?.let { message ->
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }

        SectionHeader(
            title = "Tablero",
            subtitle = "Toca una pieza blanca y después su casilla de destino."
        )

        TrainingBoard(
            position = position,
            selected = selected,
            legalMoves = legalMoves,
            onSquareClick = { square ->
                pendingPromotion = null
                val currentSelected = selected
                val clickedPiece = position.board[square]
                if (currentSelected == null) {
                    if (clickedPiece?.side == Side.WHITE) {
                        selected = square
                        localMessage = null
                    } else {
                        localMessage = "Selecciona una pieza blanca."
                    }
                } else if (square == currentSelected) {
                    selected = null
                } else {
                    val candidates = ChessRules.legalMovesFrom(position, currentSelected)
                        .filter { it.to == square }
                    if (candidates.isEmpty()) {
                        if (clickedPiece?.side == Side.WHITE) {
                            selected = square
                            localMessage = null
                        } else {
                            localMessage = "Movimiento no legal desde ${currentSelected.algebraic}."
                        }
                    } else if (candidates.size > 1 && candidates.any { it.promotion != null }) {
                        pendingPromotion = currentSelected to square
                    } else {
                        val move = candidates.first()
                        selected = null
                        localMessage = null
                        onSolve(move)
                    }
                }
            }
        )

        val promotionPair = pendingPromotion
        if (promotionPair != null) {
            AjedrezCard {
                Text(
                    text = "Elige la promoción para ${promotionPair.first.algebraic} → ${promotionPair.second.algebraic}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs)
                ) {
                    PieceKind.promotionOptions.forEach { kind ->
                        AjedrezSecondaryButton(
                            text = kind.spanishName,
                            onClick = {
                                pendingPromotion = null
                                selected = null
                                localMessage = null
                                onSolve(
                                    Move(
                                        from = promotionPair.first,
                                        to = promotionPair.second,
                                        promotion = kind
                                    )
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("training_promotion_${kind.fenChar}")
                        )
                    }
                }
            }
        }

        if (selected != null) {
            Text(
                text = "Casilla seleccionada: ${selected?.algebraic}. Destinos legales: " +
                    legalMoves.joinToString(", ") { it.uci }.ifBlank { "ninguno" },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        AjedrezSecondaryButton(
            text = "Reiniciar intento local",
            onClick = {
                selected = null
                pendingPromotion = null
                localMessage = null
            },
            modifier = Modifier.fillMaxWidth()
        )
        AjedrezPrimaryButton(
            text = "Volver al cuartel",
            onClick = onBack,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(spacing.sm))
    }
}

@Composable
private fun TrainingBoard(
    position: Position,
    selected: Square?,
    legalMoves: List<Move>,
    onSquareClick: (Square) -> Unit
) {
    val targets = legalMoves.map { it.to }.toSet()
    val rankLabels = listOf("8", "7", "6", "5", "4", "3", "2", "1")
    val fileLabels = listOf("a", "b", "c", "d", "e", "f", "g", "h")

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
                                    val isLight = (file + rank) % 2 == 1
                                    val isSelected = selected == square
                                    val isTarget = square in targets
                                    val background = when {
                                        isSelected -> MedievalColors.Gold.copy(alpha = 0.45f)
                                        isLight -> BoardPalette.LightSquare
                                        else -> BoardPalette.DarkSquare
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .background(background)
                                            .then(
                                                if (isSelected) {
                                                    Modifier.border(2.dp, MedievalColors.Gold)
                                                } else {
                                                    Modifier
                                                }
                                            )
                                            .clickable { onSquareClick(square) }
                                            .testTag("training_square_${square.algebraic}"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (piece != null) {
                                            Text(
                                                text = pieceGlyph(piece),
                                                fontSize = 24.sp,
                                                textAlign = TextAlign.Center,
                                                fontWeight = FontWeight.Bold,
                                                color = when {
                                                    piece.side == Side.WHITE && isLight -> Color(0xFF1F2B24)
                                                    piece.side == Side.WHITE -> Color(0xFFF6F0E2)
                                                    isLight -> Color(0xFF191522)
                                                    else -> Color(0xFF0E0B14)
                                                }
                                            )
                                        }
                                        if (isTarget) {
                                            Box(
                                                modifier = Modifier
                                                    .size(if (piece != null) 14.dp else 11.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (piece != null) Color(0xFFD96A5A).copy(alpha = 0.85f)
                                                        else Color(0xFF7CA963).copy(alpha = 0.9f)
                                                    )
                                            )
                                        }
                                    }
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

private fun pieceGlyph(piece: ChessPiece): String = when (piece.kind) {
    PieceKind.KING -> if (piece.side == Side.WHITE) "♔" else "♚"
    PieceKind.QUEEN -> if (piece.side == Side.WHITE) "♕" else "♛"
    PieceKind.ROOK -> if (piece.side == Side.WHITE) "♖" else "♜"
    PieceKind.BISHOP -> if (piece.side == Side.WHITE) "♗" else "♝"
    PieceKind.KNIGHT -> if (piece.side == Side.WHITE) "♘" else "♞"
    PieceKind.PAWN -> if (piece.side == Side.WHITE) "♙" else "♟"
}
