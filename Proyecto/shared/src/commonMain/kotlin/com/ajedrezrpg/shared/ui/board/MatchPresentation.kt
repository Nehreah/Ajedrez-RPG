package com.ajedrezrpg.shared.ui.board

import com.ajedrezrpg.shared.domain.army.ArmorStyle
import com.ajedrezrpg.shared.domain.army.KingdomProfile
import com.ajedrezrpg.shared.domain.army.SoldierSpriteSpec
import com.ajedrezrpg.shared.domain.chess.ChessPiece
import com.ajedrezrpg.shared.domain.chess.DrawClaim
import com.ajedrezrpg.shared.domain.chess.DrawReason
import com.ajedrezrpg.shared.domain.chess.GameOutcome
import com.ajedrezrpg.shared.domain.chess.MatchFactory
import com.ajedrezrpg.shared.domain.chess.MatchState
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
