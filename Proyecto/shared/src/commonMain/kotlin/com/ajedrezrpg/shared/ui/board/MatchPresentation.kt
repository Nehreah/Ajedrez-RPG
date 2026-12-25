package com.ajedrezrpg.shared.ui.board

import com.ajedrezrpg.shared.domain.army.ArmorStyle
import com.ajedrezrpg.shared.domain.army.KingdomProfile
import com.ajedrezrpg.shared.domain.army.SoldierSpriteSpec
import com.ajedrezrpg.shared.domain.chess.ChessAttacks
import com.ajedrezrpg.shared.domain.chess.ChessMoveGenerator
import com.ajedrezrpg.shared.domain.chess.ChessPiece
import com.ajedrezrpg.shared.domain.chess.ChessRules
import com.ajedrezrpg.shared.domain.chess.DrawClaim
import com.ajedrezrpg.shared.domain.chess.DrawReason
import com.ajedrezrpg.shared.domain.chess.GameOutcome
import com.ajedrezrpg.shared.domain.chess.MatchFactory
import com.ajedrezrpg.shared.domain.chess.MatchState
import com.ajedrezrpg.shared.domain.chess.Move
import com.ajedrezrpg.shared.domain.chess.PieceKind
import com.ajedrezrpg.shared.domain.chess.Position
import com.ajedrezrpg.shared.domain.chess.Side
import com.ajedrezrpg.shared.domain.chess.Square

/**
 * Filas visibles del tablero (de arriba abajo) según la orientación persistida.
 * Blancas abajo por defecto; al girar, las negras quedan abajo.
 */
fun displayedBoardRows(boardFlipped: Boolean): List<List<Square>> =
    if (!boardFlipped) {
        (7 downTo 0).map { rank ->
            (0..7).map { file -> Square(file, rank) }
        }
    } else {
        (0..7).map { rank ->
            (7 downTo 0).map { file -> Square(file, rank) }
        }
    }

fun displayedFileLabels(boardFlipped: Boolean): List<String> =
    if (!boardFlipped) {
        ('a'..'h').map { it.toString() }
    } else {
        ('h' downTo 'a').map { it.toString() }
    }

fun displayedRankLabels(boardFlipped: Boolean): List<String> =
    if (!boardFlipped) {
        (8 downTo 1).map { it.toString() }
    } else {
        (1..8).map { it.toString() }
    }

const val BOARD_MAX_SIZE_DP = 560f
const val BOARD_RANK_GUTTER_DP = 22f
const val BOARD_MOVE_ANIMATION_MS = 420L
const val BOARD_ATTACK_ANIMATION_MS = 320L
const val BOARD_MOVE_ANIMATION_FRAMES = 5

/** Duración total de la animación: desplazamiento y, si ataca, fase de ataque. */
fun boardMoveAnimationTotalMs(attack: Boolean): Long =
    BOARD_MOVE_ANIMATION_MS + if (attack) BOARD_ATTACK_ANIMATION_MS else 0L

/**
 * Mientras una pieza viaja entre casillas o ejecuta su ataque, el estado lógico ya
 * está en el destino pero el dibujo sigue interpolando fotograma a fotograma. Un
 * toque en esa ventana debe asentar la animación en lugar de resolverlo contra una
 * casilla que el jugador todavía ve ocupada o vacía.
 */
fun isBoardMoveAnimationPending(
    elapsedMs: Long,
    totalMs: Long,
    lastMove: Move?,
    reducedMotion: Boolean
): Boolean = !reducedMotion && lastMove != null && elapsedMs in 0L until totalMs

/** Fotograma de marcha (1..5) durante el desplazamiento; 0 al terminar. */
fun boardMoveAnimationFrame(elapsedMs: Long): Int {
    val progress = boardMoveAnimationProgress(elapsedMs)
    if (progress >= 1f) return 0
    return 1 + (progress * BOARD_MOVE_ANIMATION_FRAMES)
        .toInt()
        .coerceIn(0, BOARD_MOVE_ANIMATION_FRAMES - 1)
}

/** Progreso 0..1 del desplazamiento entre casillas según el tiempo transcurrido. */
fun boardMoveAnimationProgress(elapsedMs: Long): Float =
    (elapsedMs.toDouble() / BOARD_MOVE_ANIMATION_MS.toDouble())
        .coerceIn(0.0, 1.0)
        .toFloat()

/**
 * Progreso 0..1 de la fase de ataque tras llegar al destino. Devuelve null si no
 * hay ataque o si la pieza aún se está desplazando.
 */
fun boardAttackAnimationProgress(elapsedMs: Long, attack: Boolean): Float? {
    if (!attack || elapsedMs < BOARD_MOVE_ANIMATION_MS) return null
    val attackElapsed = elapsedMs - BOARD_MOVE_ANIMATION_MS
    return (attackElapsed.toDouble() / BOARD_ATTACK_ANIMATION_MS.toDouble())
        .coerceIn(0.0, 1.0)
        .toFloat()
}

/** Pieza capturada y casilla donde estaba antes de la última jugada. */
data class CapturedUnit(
    val square: Square,
    val piece: ChessPiece
)

/**
 * Dirección en pantalla (fracciones normalizadas) hacia la que se lanza la pieza
 * al atacar: sigue el vector de captura o apunta al rey en jaque si no captura.
 */
fun attackLungeDirection(
    lastMove: Move?,
    checkSquare: Square?,
    isCapture: Boolean,
    boardFlipped: Boolean
): Pair<Float, Float> {
    if (lastMove == null) return 0f to 0f
    val direction = if (boardFlipped) -1 else 1
    val dx: Int
    val dy: Int
    if (!isCapture && checkSquare != null && checkSquare != lastMove.to) {
        dx = direction * (checkSquare.file - lastMove.to.file)
        dy = direction * (lastMove.to.rank - checkSquare.rank)
    } else {
        dx = direction * (lastMove.to.file - lastMove.from.file)
        dy = direction * (lastMove.from.rank - lastMove.to.rank)
    }
    val norm = maxOf(kotlin.math.abs(dx), kotlin.math.abs(dy), 1)
    return dx.toFloat() / norm to dy.toFloat() / norm
}

/** Dirección de retroceso de la pieza capturada durante la animación de captura. */
fun capturedGhostDirection(
    capturedSquare: Square?,
    lastMove: Move?,
    boardFlipped: Boolean
): Pair<Float, Float> {
    if (capturedSquare == null || lastMove == null) return 0f to 0f
    val direction = if (boardFlipped) -1 else 1
    val dx: Int
    val dy: Int
    if (capturedSquare != lastMove.to) {
        dx = direction * (capturedSquare.file - lastMove.to.file)
        dy = direction * (lastMove.to.rank - capturedSquare.rank)
    } else {
        dx = direction * (lastMove.to.file - lastMove.from.file)
        dy = direction * (lastMove.from.rank - lastMove.to.rank)
    }
    val norm = maxOf(kotlin.math.abs(dx), kotlin.math.abs(dy), 1)
    return dx.toFloat() / norm to dy.toFloat() / norm
}

/**
 * Reconstruye la pieza capturada por la última jugada (incluida la captura al paso)
 * para animar su retroceso y desaparición durante el ataque.
 */
fun capturedUnitForLastMove(match: MatchState): CapturedUnit? {
    val recorded = match.moveHistory.lastOrNull() ?: return null
    if (recorded.capturedPieceId == null) return null
    val move = runCatching { recorded.toMove() }.getOrNull() ?: return null
    val previous = match.copy(moveHistory = match.moveHistory.dropLast(1))
    val previousPosition = runCatching { MatchFactory.reconstructPosition(previous) }.getOrNull() ?: return null
    val moved = previousPosition.board[move.from]
    val direct = previousPosition.board[move.to]
    val square = when {
        direct != null -> move.to
        moved?.kind == PieceKind.PAWN && move.from.file != move.to.file ->
            Square(move.to.file, move.from.rank)
        else -> return null
    }
    return previousPosition.board[square]?.let { CapturedUnit(square, it) }
}

/**
 * Lado del tablero cuadrado a partir del ancho disponible. Deja sitio a las
 * etiquetas de fila y se limita en pantallas grandes para no gigantizar las piezas.
 * En pantallas estrechas el resto de la pantalla hace scroll vertical.
 */
fun boardGridSizeDp(
    availableWidthDp: Float,
    maxSizeDp: Float = BOARD_MAX_SIZE_DP
): Float = (availableWidthDp - BOARD_RANK_GUTTER_DP).coerceIn(0f, maxSizeDp)

data class PieceDescription(
    val sideLabel: String,
    val kindLabel: String,
    val characterName: String,
    val summary: String
)

fun describePiece(kingdom: KingdomProfile, piece: ChessPiece): PieceDescription {
    val classLabel = "${piece.kind.toSoldierClass().soldierTitle} (${piece.kind.spanishName})"
    return if (piece.side == Side.WHITE || (piece.id.value.startsWith("BLACK") && kingdom.soldierById(piece.id.value) != null)) {
        val soldier = kingdom.soldierById(piece.id.value)
        PieceDescription(
            sideLabel = if (piece.id.value.startsWith("BLACK")) "Negras" else if (piece.id.value.startsWith("WHITE")) "Blancas" else "Tu ejército",
            kindLabel = classLabel,
            characterName = soldier?.name ?: "Soldado",
            summary = soldier?.baseClass?.roleSummary
                ?: piece.kind.toSoldierClass().roleSummary
        )
    } else {
        PieceDescription(
            sideLabel = "Ejército rival",
            kindLabel = classLabel,
            characterName = MatchFactory.enemyDisplayName(piece.id.value),
            summary = "Pieza rival identificada por su ID permanente: ${piece.id.value}."
        )
    }
}

fun spriteSpecForPiece(kingdom: KingdomProfile, piece: ChessPiece): SoldierSpriteSpec {
    val soldierClass = piece.kind.toSoldierClass()
    return if (piece.side == Side.WHITE || (piece.id.value.startsWith("BLACK") && kingdom.soldierById(piece.id.value) != null)) {
        val armor = kingdom.soldierById(piece.id.value)
            ?.appearanceFor(soldierClass)
            ?.armorStyle
            ?: ArmorStyle.CAMPANA
        SoldierSpriteSpec(
            order = kingdom.order,
            soldierClass = soldierClass,
            armorStyle = armor
        )
    } else {
        SoldierSpriteSpec(
            order = MatchFactory.enemyOrderFor(kingdom.order),
            soldierClass = soldierClass,
            armorStyle = ArmorStyle.CAMPANA
        )
    }
}

data class OutcomePresentation(
    val headline: String,
    val detail: String
)

fun describeOutcome(outcome: GameOutcome): OutcomePresentation? = when (outcome) {
    is GameOutcome.Ongoing -> null
    is GameOutcome.Checkmate -> if (outcome.winner == Side.WHITE) {
        OutcomePresentation(
            headline = "¡Victoria!",
            detail = "Jaque mate al rey rival. La partida se ha guardado."
        )
    } else {
        OutcomePresentation(
            headline = "Derrota",
            detail = "El rey de tu reino ha caído en jaque mate."
        )
    }
    is GameOutcome.Draw -> OutcomePresentation(
        headline = "Tablas",
        detail = drawReasonLabel(outcome.reason)
    )
    is GameOutcome.VariantVictory -> OutcomePresentation(
        headline = "¡Victoria!",
        detail = when (outcome.reason) {
            com.ajedrezrpg.shared.domain.chess.VariantVictoryReason.ALL_ENEMIES_CAPTURED ->
                "Has capturado a todas las piezas rivales del escenario."
            com.ajedrezrpg.shared.domain.chess.VariantVictoryReason.ENEMY_SURRENDERED ->
                "El rival no tiene jugadas legales y se rinde."
        }
    )
}

fun drawReasonLabel(reason: DrawReason): String = when (reason) {
    DrawReason.STALEMATE -> "Ahogado: el jugador en turno no tiene jugadas legales."
    DrawReason.INSUFFICIENT_MATERIAL -> "Material insuficiente para dar jaque mate."
    DrawReason.FIVEFOLD_REPETITION -> "Quíntuple repetición de posición."
    DrawReason.SEVENTY_FIVE_MOVE_RULE -> "Regla automática de 75 movimientos."
    DrawReason.THREEFOLD_REPETITION_CLAIMED -> "Triple repetición reclamada."
    DrawReason.FIFTY_MOVE_RULE_CLAIMED -> "Regla de 50 movimientos reclamada."
}

fun drawClaimLabel(claim: DrawClaim): String = when (claim) {
    DrawClaim.THREEFOLD_REPETITION -> "Reclamar tablas por triple repetición"
    DrawClaim.FIFTY_MOVE_RULE -> "Reclamar tablas por regla de 50 movimientos"
}

fun lastMoveDescription(match: MatchState, kingdom: KingdomProfile): String? {
    val recorded = match.moveHistory.lastOrNull() ?: return null
    val from = recorded.uci.take(2)
    val to = recorded.uci.drop(2).take(2)
    val actor = kingdom.soldierById(recorded.movedPieceId)?.name
        ?: MatchFactory.enemyDisplayName(recorded.movedPieceId)
    return buildString {
        append("Última jugada: ")
        append(actor)
        append(" de ")
        append(from)
        append(" a ")
        append(to)
        if (recorded.capturedPieceId != null) append(" · captura")
        if (recorded.promotion != null) {
            append(" · promoción a ")
            append(recorded.promotion.spanishName)
        }
    }
}

fun checkedKingSquare(position: Position, outcome: GameOutcome): Square? {
    val isCheck = (outcome is GameOutcome.Ongoing && outcome.inCheck) ||
        outcome is GameOutcome.Checkmate
    if (!isCheck) return null
    return position.board.findKing(position.sideToMove)
}

fun capturedCount(match: MatchState, side: Side): Int =
    match.moveHistory.withIndex().count { (index, recorded) ->
        recorded.capturedPieceId != null &&
            ((side == Side.WHITE && index % 2 == 0) || (side == Side.BLACK && index % 2 == 1))
    }

fun lastMoveWasCapture(match: MatchState): Boolean =
    match.moveHistory.lastOrNull()?.capturedPieceId != null

data class BoardNotice(
    val message: String,
    val isWarning: Boolean = false
)

/**
 * Explica qué ocurre al seleccionar una casilla del tablero (pieza rival, pieza bloqueada o
 * clavada, rey en jaque o disponibilidad de enroque).
 */
fun explainBoardSelection(
    position: Position,
    outcome: GameOutcome,
    selectedSquare: Square?,
    canInteract: Boolean,
    aiThinking: Boolean
): BoardNotice? {
    if (aiThinking) {
        return BoardNotice("El rival está calculando su jugada. Espera un momento.")
    }
    if (outcome !is GameOutcome.Ongoing) {
        return BoardNotice("La partida ha terminado.")
    }
    val inCheck = outcome.inCheck && position.sideToMove == Side.WHITE
    if (selectedSquare == null) {
        return if (inCheck) {
            BoardNotice("¡Jaque a tu rey! Solo puedes hacer jugadas que lo protejan.", isWarning = true)
        } else {
            null
        }
    }
    val piece = position.board[selectedSquare] ?: return null
    if (piece.side == Side.BLACK) {
        return BoardNotice(
            "Pieza rival (${piece.kind.spanishName} en ${selectedSquare.algebraic}). Toca una pieza tuya para mover.",
            isWarning = false
        )
    }
    if (!canInteract) {
        return BoardNotice("No es tu turno.", isWarning = true)
    }
    val legalMoves = ChessRules.legalMovesFrom(position, selectedSquare)
    if (legalMoves.isEmpty()) {
        val pseudoMoves = ChessMoveGenerator.pseudoLegalMovesFrom(position, selectedSquare)
        val reason = when {
            inCheck -> "${piece.kind.spanishName} en ${selectedSquare.algebraic} no puede proteger al rey del jaque."
            pseudoMoves.isNotEmpty() -> "${piece.kind.spanishName} en ${selectedSquare.algebraic} está clavada: moverla dejaría a tu rey en jaque."
            else -> "${piece.kind.spanishName} en ${selectedSquare.algebraic} está bloqueada y no tiene casillas legales."
        }
        return BoardNotice(reason, isWarning = true)
    }
    val castlingMoves = legalMoves.filter { it.isCastling }
    if (castlingMoves.isNotEmpty()) {
        val targets = castlingMoves.joinToString(" o ") { move ->
            if (move.to.file == 6) "${move.to.algebraic} (enroque corto)" else "${move.to.algebraic} (enroque largo)"
        }
        return BoardNotice("Enroque disponible: toca $targets.", isWarning = false)
    }
    return null
}

/**
 * Explica por qué una jugada intentada desde [from] hacia [to] no puede realizarse.
 */
fun explainIllegalBoardMove(
    position: Position,
    outcome: GameOutcome,
    from: Square,
    to: Square,
    canInteract: Boolean,
    aiThinking: Boolean
): BoardNotice {
    if (aiThinking) {
        return BoardNotice("Espera a que el rival termine su jugada.", isWarning = true)
    }
    if (outcome !is GameOutcome.Ongoing) {
        return BoardNotice("La partida ya ha terminado.", isWarning = true)
    }
    if (!canInteract || position.sideToMove != Side.WHITE) {
        return BoardNotice("No es tu turno.", isWarning = true)
    }
    val piece = position.board[from]
        ?: return BoardNotice("No hay ninguna pieza en ${from.algebraic}.", isWarning = true)
    if (piece.side != Side.WHITE) {
        return BoardNotice("No puedes mover piezas del rival.", isWarning = true)
    }

    if (piece.kind == PieceKind.KING && from.rank == 0 && from.file == 4 &&
        (to == Square(6, 0) || to == Square(2, 0) || to == Square(7, 0) || to == Square(0, 0))
    ) {
        val isKingSide = to.file >= 6
        val hasRight = if (isKingSide) {
            position.castlingRights.canCastleKingSide(Side.WHITE)
        } else {
            position.castlingRights.canCastleQueenSide(Side.WHITE)
        }
        if (!hasRight) {
            return BoardNotice("No puedes enrocar: el rey o esa torre ya se movieron.", isWarning = true)
        }
        if (ChessMoveGenerator.isInCheck(position.board, Side.WHITE)) {
            return BoardNotice("No puedes enrocar mientras tu rey está en jaque.", isWarning = true)
        }
        val betweenFiles = if (isKingSide) listOf(5, 6) else listOf(1, 2, 3)
        if (betweenFiles.any { !position.board.isEmpty(Square(it, 0)) }) {
            return BoardNotice("No puedes enrocar: hay piezas entre el rey y la torre.", isWarning = true)
        }
        val passingSquare = Square(if (isKingSide) 5 else 3, 0)
        if (ChessAttacks.isSquareAttackedBy(position.board, passingSquare, Side.BLACK)) {
            return BoardNotice("No puedes enrocar: el rey pasaría por ${passingSquare.algebraic}, que está atacada.", isWarning = true)
        }
        val targetSquare = Square(if (isKingSide) 6 else 2, 0)
        if (ChessAttacks.isSquareAttackedBy(position.board, targetSquare, Side.BLACK)) {
            return BoardNotice("No puedes enrocar: ${targetSquare.algebraic} está atacada.", isWarning = true)
        }
    }

    val pseudoTargets = ChessMoveGenerator.pseudoLegalMovesFrom(position, from).map { it.to }.toSet()
    if (to in pseudoTargets) {
        val inCheck = outcome is GameOutcome.Ongoing && outcome.inCheck
        return BoardNotice(
            if (inCheck) "Movimiento inválido: tu rey seguiría en jaque."
            else "Movimiento inválido: dejaría a tu rey en jaque.",
            isWarning = true
        )
    }

    if (piece.kind == PieceKind.PAWN) {
        val dir = if (piece.side == Side.WHITE) 1 else -1
        val startRank = if (piece.side == Side.WHITE) 1 else 6
        val destPiece = position.board[to]
        if (to.file == from.file) {
            if (destPiece != null) {
                return BoardNotice(
                    "El peón en ${from.algebraic} no puede avanzar a ${to.algebraic}: la casilla está ocupada.",
                    isWarning = true
                )
            }
            if (to.rank - from.rank == dir * 2 && from.rank == startRank) {
                val middle = from.offset(0, dir)
                if (middle != null && !position.board.isEmpty(middle)) {
                    return BoardNotice(
                        "El peón en ${from.algebraic} no puede avanzar dos casillas: hay una pieza en ${middle.algebraic} bloqueando el camino.",
                        isWarning = true
                    )
                }
            }
            return BoardNotice(
                "El peón en ${from.algebraic} no puede moverse a ${to.algebraic}: solo avanza en línea recta una casilla (o dos desde su fila inicial).",
                isWarning = true
            )
        }
        if (kotlin.math.abs(to.file - from.file) == 1 && to.rank - from.rank == dir) {
            if (destPiece == null) {
                return BoardNotice(
                    "El peón en ${from.algebraic} no puede capturar en ${to.algebraic}: no hay pieza enemiga que capturar.",
                    isWarning = true
                )
            }
            if (destPiece.side == piece.side) {
                return BoardNotice(
                    "El peón en ${from.algebraic} no puede capturar en ${to.algebraic}: esa casilla está ocupada por una pieza tuya.",
                    isWarning = true
                )
            }
        }
    }

    // Si es una pieza deslizante (Torre, Alfil, Dama) en línea válida, indicar qué casilla la bloquea
    val df = to.file - from.file
    val dr = to.rank - from.rank
    val isStraight = (df == 0 && dr != 0) || (dr == 0 && df != 0)
    val isDiagonal = kotlin.math.abs(df) == kotlin.math.abs(dr) && df != 0
    val matchesRay = when (piece.kind) {
        PieceKind.ROOK -> isStraight
        PieceKind.BISHOP -> isDiagonal
        PieceKind.QUEEN -> isStraight || isDiagonal
        else -> false
    }
    if (matchesRay) {
        val stepF = df.coerceIn(-1, 1)
        val stepR = dr.coerceIn(-1, 1)
        var cur = from.offset(stepF, stepR)
        while (cur != null && cur != to) {
            if (!position.board.isEmpty(cur)) {
                return BoardNotice(
                    "No puedes mover ${piece.kind.spanishName} a ${to.algebraic}: hay una pieza en ${cur.algebraic} bloqueando el camino.",
                    isWarning = true
                )
            }
            cur = cur.offset(stepF, stepR)
        }
        val destPiece = position.board[to]
        if (destPiece != null && destPiece.side == piece.side) {
            return BoardNotice(
                "No puedes mover ${piece.kind.spanishName} a ${to.algebraic}: esa casilla está ocupada por una pieza tuya.",
                isWarning = true
            )
        }
    }

    return BoardNotice(
        "${piece.kind.spanishName} en ${from.algebraic} no puede moverse a ${to.algebraic}.",
        isWarning = true
    )
}

sealed interface BoardTapResult {
    data class Select(val square: Square?, val notice: BoardNotice? = null) : BoardTapResult
    data class ExecuteMove(val move: Move) : BoardTapResult
    data class RequestPromotion(val from: Square, val to: Square) : BoardTapResult
}

/**
 * Resuelve un toque en [square] devolviendo selección, movimiento (incluido enroque
 * al tocar rey→destino o rey→torre), promoción o aviso explicativo.
 */
fun handleBoardSquareTap(
    position: Position,
    outcome: GameOutcome,
    currentSelection: Square?,
    tappedSquare: Square,
    canInteract: Boolean,
    aiThinking: Boolean
): BoardTapResult {
    val tappedPiece = position.board[tappedSquare]
    if (currentSelection == null) {
        return if (tappedPiece != null) {
            BoardTapResult.Select(tappedSquare)
        } else {
            val notice = if (aiThinking) {
                BoardNotice("El rival está calculando su jugada. Espera un momento.")
            } else if (outcome !is GameOutcome.Ongoing) {
                BoardNotice("La partida ha terminado.")
            } else {
                BoardNotice("Casilla ${tappedSquare.algebraic} vacía. Toca una de tus piezas para mover.")
            }
            BoardTapResult.Select(null, notice)
        }
    }

    if (currentSelection == tappedSquare) {
        return BoardTapResult.Select(null)
    }

    val selectedPiece = position.board[currentSelection]
    if (selectedPiece?.side == Side.WHITE) {
        if (!canInteract) {
            val notice = explainIllegalBoardMove(
                position = position,
                outcome = outcome,
                from = currentSelection,
                to = tappedSquare,
                canInteract = canInteract,
                aiThinking = aiThinking
            )
            return if (tappedPiece != null) {
                BoardTapResult.Select(tappedSquare, notice)
            } else {
                BoardTapResult.Select(currentSelection, notice)
            }
        }

        val legalMoves = ChessRules.legalMovesFrom(position, currentSelection)
        val candidates = legalMoves.filter { it.to == tappedSquare }
        if (candidates.isNotEmpty()) {
            return if (candidates.any { it.promotion != null }) {
                BoardTapResult.RequestPromotion(currentSelection, tappedSquare)
            } else {
                BoardTapResult.ExecuteMove(candidates.first())
            }
        }

        // Atajo intuitivo de enroque: tocar rey (e1) y luego la torre (h1 o a1)
        if (selectedPiece.kind == PieceKind.KING &&
            currentSelection == Square(4, 0) &&
            tappedPiece?.side == Side.WHITE &&
            tappedPiece.kind == PieceKind.ROOK &&
            (tappedSquare == Square(7, 0) || tappedSquare == Square(0, 0))
        ) {
            val castleTargetFile = if (tappedSquare.file == 7) 6 else 2
            val castleMove = legalMoves.firstOrNull {
                it.isCastling && it.to == Square(castleTargetFile, 0)
            }
            if (castleMove != null) {
                return BoardTapResult.ExecuteMove(castleMove)
            }
            val castleNotice = explainIllegalBoardMove(
                position = position,
                outcome = outcome,
                from = currentSelection,
                to = tappedSquare,
                canInteract = canInteract,
                aiThinking = aiThinking
            )
            return BoardTapResult.Select(tappedSquare, castleNotice)
        }

        if (tappedPiece?.side == Side.WHITE) {
            return BoardTapResult.Select(tappedSquare)
        }

        val notice = explainIllegalBoardMove(
            position = position,
            outcome = outcome,
            from = currentSelection,
            to = tappedSquare,
            canInteract = canInteract,
            aiThinking = aiThinking
        )
        return BoardTapResult.Select(currentSelection, notice)
    }

    return if (tappedPiece != null) {
        BoardTapResult.Select(tappedSquare)
    } else {
        BoardTapResult.Select(
            null,
            BoardNotice("Casilla ${tappedSquare.algebraic} vacía. Toca una pieza de tu ejército.")
        )
    }
}
