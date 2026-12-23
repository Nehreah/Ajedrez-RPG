package com.ajedrezrpg.shared.domain.chess

/**
 * Operaciones puras sobre una partida persistible de Fase 3.
 * Mantiene la identidad de cada pieza y la revisión creciente que protege
 * frente a respuestas obsoletas de la IA.
 */
object MatchEngine {

    fun position(match: MatchState): Position =
        MatchFactory.reconstructPosition(match)

    fun outcome(match: MatchState, position: Position = position(match)): GameOutcome {
        match.claimedDrawReason?.let { reason -> return GameOutcome.Draw(reason) }
        return ChessRules.evaluateOutcome(position)
    }

    fun legalMoves(match: MatchState): List<Move> =
        ChessRules.legalMoves(position(match))

    fun legalMovesFrom(match: MatchState, from: Square): List<Move> =
        ChessRules.legalMovesFrom(position(match), from)

    /**
     * Aplica una jugada legal del jugador o de la IA y registra la identidad
     * de la pieza movida y, si existe, de la capturada.
     */
    fun applyMove(match: MatchState, move: Move): MatchState {
        val current = position(match)
        val legal = ChessRules.legalMovesFrom(current, move.from)
            .firstOrNull { candidate ->
                candidate.to == move.to && candidate.promotion == move.promotion
            }
            ?: throw IllegalArgumentException(
                "Jugada ilegal ${move.uci} en el turno de ${current.sideToMove}."
            )
        return applyLegalMove(match, current, legal)
    }

    /**
     * Aplica una jugada que ya fue validada contra [current].
     */
    fun applyLegalMove(match: MatchState, current: Position, legalMove: Move): MatchState {
        val moving = current.board[legalMove.from]
            ?: error("No hay pieza en ${legalMove.from}.")
        val captured = capturedPieceAt(current, legalMove)
        val recorded = RecordedMove(
            uci = legalMove.uci,
            movedPieceId = moving.id.value,
            capturedPieceId = captured?.id?.value,
            promotion = legalMove.promotion
        )
        val nextHistory = (match.moveHistory + recorded)
        val next = match.copy(
            moveHistory = nextHistory,
            revision = match.revision + 1L,
            lastMoveUci = legalMove.uci,
            claimedDrawReason = null
        )
        // Validar que el historial completo se puede reproducir tras añadir la jugada.
        MatchFactory.reconstructPosition(next)
        return next
    }

    fun claimDraw(match: MatchState, claim: DrawClaim): MatchState? {
        val current = position(match)
        val draw = ChessRules.claimDraw(current, claim) ?: return null
        return match.copy(
            revision = match.revision + 1L,
            claimedDrawReason = draw.reason
        )
    }

    fun capturedPieceAt(position: Position, move: Move): ChessPiece? {
        if (move.isEnPassant) {
            val movingPiece = position.board[move.from] ?: return null
            val capturedRank = if (movingPiece.side == Side.WHITE) {
                move.to.rank - 1
            } else {
                move.to.rank + 1
            }
            if (capturedRank !in 0..7) return null
            return position.board[move.to.file, capturedRank]
        }
        return position.board[move.to]
    }
}
