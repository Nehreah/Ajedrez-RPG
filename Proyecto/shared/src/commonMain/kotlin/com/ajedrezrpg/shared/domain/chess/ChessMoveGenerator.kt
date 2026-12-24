package com.ajedrezrpg.shared.domain.chess

/**
 * Genera movimientos candidatos (pseudolegales), antes de filtrar por seguridad
 * del rey o reglas específicas de la variante.
 */
object ChessMoveGenerator {

    private val KNIGHT_OFFSETS = arrayOf(
        1 to 2, 2 to 1, 2 to -1, 1 to -2,
        -1 to -2, -2 to -1, -2 to 1, -1 to 2
    )

    private val BISHOP_DIRECTIONS = arrayOf(
        1 to 1, 1 to -1, -1 to 1, -1 to -1
    )

    private val ROOK_DIRECTIONS = arrayOf(
        1 to 0, -1 to 0, 0 to 1, 0 to -1
    )

    private val KING_OFFSETS = arrayOf(
        -1 to -1, 0 to -1, 1 to -1,
        -1 to 0, 1 to 0,
        -1 to 1, 0 to 1, 1 to 1
    )

    fun isInCheck(board: Board, side: Side): Boolean {
        val kingSquare = board.findKing(side) ?: return false
        return ChessAttacks.isSquareAttackedBy(board, kingSquare, side.opposite)
    }

    fun pseudoLegalMoves(position: Position): List<Move> = buildList {
        for ((from, piece) in position.board.piecesOf(position.sideToMove)) {
            appendMovesFrom(position, from, piece, this)
        }
    }

    fun pseudoLegalMovesFrom(position: Position, from: Square): List<Move> {
        val piece = position.board[from] ?: return emptyList()
        if (piece.side != position.sideToMove) return emptyList()
        return buildList { appendMovesFrom(position, from, piece, this) }
    }

    private fun appendMovesFrom(
        position: Position,
        from: Square,
        piece: ChessPiece,
        out: MutableList<Move>
    ) {
        when (piece.kind) {
            PieceKind.PAWN -> appendPawnMoves(position, from, piece.side, out)
            PieceKind.KNIGHT -> appendSteppingMoves(position.board, from, piece.side, KNIGHT_OFFSETS, out)
            PieceKind.BISHOP -> appendSlidingMoves(position.board, from, piece.side, BISHOP_DIRECTIONS, out)
            PieceKind.ROOK -> appendSlidingMoves(position.board, from, piece.side, ROOK_DIRECTIONS, out)
            PieceKind.QUEEN -> {
                appendSlidingMoves(position.board, from, piece.side, BISHOP_DIRECTIONS, out)
                appendSlidingMoves(position.board, from, piece.side, ROOK_DIRECTIONS, out)
            }
            PieceKind.KING -> appendKingMoves(position, from, piece.side, out)
        }
    }

    private fun appendPawnMoves(
        position: Position,
        from: Square,
        side: Side,
        out: MutableList<Move>
    ) {
        val board = position.board
        val dir = if (side == Side.WHITE) 1 else -1
        val startRank = if (side == Side.WHITE) 1 else 6
        val promoRank = if (side == Side.WHITE) 7 else 0

        // Avance simple y doble
        val oneStep = from.offset(0, dir)
        if (oneStep != null && board.isEmpty(oneStep)) {
            if (oneStep.rank == promoRank) {
                for (promo in PieceKind.promotionOptions) {
                    out += Move(from, oneStep, promotion = promo)
                }
            } else {
                out += Move(from, oneStep)
                if (from.rank == startRank) {
                    val twoStep = from.offset(0, dir * 2)
                    if (twoStep != null && board.isEmpty(twoStep)) {
                        out += Move(from, twoStep)
                    }
                }
            }
        }

        // Capturas diagonales (normales y al paso)
        val epTarget = position.enPassantTarget
        val epCaptureRank = if (side == Side.WHITE) 4 else 3
        for (df in intArrayOf(-1, 1)) {
            val target = from.offset(df, dir) ?: continue
            val occupant = board[target]
            if (occupant != null && occupant.side != side) {
                if (target.rank == promoRank) {
                    for (promo in PieceKind.promotionOptions) {
                        out += Move(from, target, promotion = promo)
                    }
                } else {
                    out += Move(from, target)
                }
            } else if (occupant == null && epTarget != null && target == epTarget) {
                // Solo es captura al paso si el peón está en su fila válida y el peón
                // enemigo capturable sigue presente en la casilla de paso.
                if (from.rank == epCaptureRank) {
                    val captured = board[Square(epTarget.file, epCaptureRank)]
                    if (captured != null && captured.side != side && captured.kind == PieceKind.PAWN) {
                        out += Move(from, target, isEnPassant = true)
                    }
                }
            }
        }
    }

    private fun appendSteppingMoves(
        board: Board,
        from: Square,
        side: Side,
        offsets: Array<Pair<Int, Int>>,
        out: MutableList<Move>
    ) {
        for ((df, dr) in offsets) {
            val target = from.offset(df, dr) ?: continue
            val occupant = board[target]
            if (occupant == null || occupant.side != side) {
                out += Move(from, target)
            }
        }
    }

    private fun appendSlidingMoves(
        board: Board,
        from: Square,
        side: Side,
        directions: Array<Pair<Int, Int>>,
        out: MutableList<Move>
    ) {
        for ((df, dr) in directions) {
            var cur = from.offset(df, dr)
            while (cur != null) {
                val occupant = board[cur]
                if (occupant == null) {
                    out += Move(from, cur)
                } else {
                    if (occupant.side != side) {
                        out += Move(from, cur)
                    }
                    break
                }
                cur = cur.offset(df, dr)
            }
        }
    }

    private fun appendKingMoves(
        position: Position,
        from: Square,
        side: Side,
        out: MutableList<Move>
    ) {
        appendSteppingMoves(position.board, from, side, KING_OFFSETS, out)

        // Candidatos de enroque (las casillas atacadas se validan en ChessRules).
        val homeRank = if (side == Side.WHITE) 0 else 7
        if (from.file != 4 || from.rank != homeRank) return

        val board = position.board
        val rights = position.castlingRights

        if (rights.canCastleKingSide(side)) {
            val rook = board[7, homeRank]
            if (rook != null && rook.side == side && rook.kind == PieceKind.ROOK &&
                board.isEmpty(Square(5, homeRank)) &&
                board.isEmpty(Square(6, homeRank))
            ) {
                out += Move(from, Square(6, homeRank), isCastling = true)
            }
        }

        if (rights.canCastleQueenSide(side)) {
            val rook = board[0, homeRank]
            if (rook != null && rook.side == side && rook.kind == PieceKind.ROOK &&
                board.isEmpty(Square(3, homeRank)) &&
                board.isEmpty(Square(2, homeRank)) &&
                board.isEmpty(Square(1, homeRank))
            ) {
                out += Move(from, Square(2, homeRank), isCastling = true)
            }
        }
    }
}
