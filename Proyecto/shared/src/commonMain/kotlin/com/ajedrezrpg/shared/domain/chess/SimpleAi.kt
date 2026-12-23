package com.ajedrezrpg.shared.domain.chess

import kotlin.random.Random

/**
 * Solicitud de cálculo de jugada rival ligada a una revisión concreta de partida.
 */
data class AiEvaluationRequest(
    val matchId: String,
    val revision: Long,
    val position: Position,
    val seed: Long = revision
)

/**
 * Resultado del cálculo rival; solo debe aplicarse si `(matchId, revision)` sigue vigente.
 */
data class AiEvaluationResult(
    val matchId: String,
    val revision: Long,
    val move: Move
)

/**
 * Rival inicial de Fase 3: elige únicamente jugadas legales con criterio simple
 * (capturas por valor material, jaque y control del centro), con semilla determinista.
 */
object SimpleChessAi {

    fun chooseMove(request: AiEvaluationRequest): AiEvaluationResult? {
        val legal = ChessRules.legalMoves(request.position)
        if (legal.isEmpty()) return null

        val side = request.position.sideToMove
        val rng = Random(request.seed)

        var bestScore = Int.MIN_VALUE
        val bestMoves = mutableListOf<Move>()

        for (move in legal) {
            val score = scoreMove(request.position, move, side)
            if (score > bestScore) {
                bestScore = score
                bestMoves.clear()
                bestMoves += move
            } else if (score == bestScore) {
                bestMoves += move
            }
        }

        val chosen = bestMoves[rng.nextInt(bestMoves.size)]
        return AiEvaluationResult(
            matchId = request.matchId,
            revision = request.revision,
            move = chosen
        )
    }

    private fun scoreMove(position: Position, move: Move, side: Side): Int {
        var score = 0

        // Capturas ponderadas por valor material
        val captured = if (move.isEnPassant) {
            val rank = if (side == Side.WHITE) move.to.rank - 1 else move.to.rank + 1
            position.board[Square(move.to.file, rank)]
        } else {
            position.board[move.to]
        }
        val mover = position.board[move.from]
        if (captured != null) {
            score += materialValue(captured.kind) * 10 - (mover?.let { materialValue(it.kind) } ?: 0)
        }

        // Promociones favoreciendo dama
        if (move.promotion != null) {
            score += materialValue(move.promotion) * 8
        }

        // Ligera preferencia por casillas centrales y avance
        val centerDist = kotlin.math.abs(3.5 - move.to.file) + kotlin.math.abs(3.5 - move.to.rank)
        score += (7 - centerDist).toInt()

        // Bonificación por dar jaque o mate al rival
        val after = ChessRules.applyMoveUnchecked(position, move)
        val enemy = side.opposite
        if (after.board.findKing(enemy) != null && ChessMoveGenerator.isInCheck(after.board, enemy)) {
            score += 40
            if (ChessRules.legalMoves(after).isEmpty()) {
                score += 10_000
            }
        }

        return score
    }

    fun materialValue(kind: PieceKind): Int = when (kind) {
        PieceKind.PAWN -> 10
        PieceKind.KNIGHT -> 32
        PieceKind.BISHOP -> 33
        PieceKind.ROOK -> 50
        PieceKind.QUEEN -> 90
        PieceKind.KING -> 0
    }
}
