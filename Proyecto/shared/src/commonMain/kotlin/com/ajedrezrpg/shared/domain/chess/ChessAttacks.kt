package com.ajedrezrpg.shared.domain.chess

/**
 * Cálculo puro de ataques sobre el tablero.
 * Compartido entre partidas clásicas y variantes sin rey enemigo.
 */
object ChessAttacks {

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

    fun isSquareAttackedBy(board: Board, target: Square, attacker: Side): Boolean {
        // Peones enemigos que atacarían `target`
        val pawnRank = if (attacker == Side.WHITE) target.rank - 1 else target.rank + 1
        if (pawnRank in 0..7) {
            for (df in intArrayOf(-1, 1)) {
                val f = target.file + df
                if (f in 0..7) {
                    val piece = board[f, pawnRank]
                    if (piece != null && piece.side == attacker && piece.kind == PieceKind.PAWN) {
                        return true
                    }
                }
            }
        }

        // Caballos
        for ((df, dr) in KNIGHT_OFFSETS) {
            val sq = target.offset(df, dr) ?: continue
            val piece = board[sq]
            if (piece != null && piece.side == attacker && piece.kind == PieceKind.KNIGHT) {
                return true
            }
        }

        // Diagonales (alfil o dama)
        for ((df, dr) in BISHOP_DIRECTIONS) {
            if (rayHitsAttacker(board, target, df, dr, attacker, PieceKind.BISHOP, PieceKind.QUEEN)) {
                return true
            }
        }

        // Ortogonales (torre o dama)
        for ((df, dr) in ROOK_DIRECTIONS) {
            if (rayHitsAttacker(board, target, df, dr, attacker, PieceKind.ROOK, PieceKind.QUEEN)) {
                return true
            }
        }

        // Rey
        for ((df, dr) in KING_OFFSETS) {
            val sq = target.offset(df, dr) ?: continue
            val piece = board[sq]
            if (piece != null && piece.side == attacker && piece.kind == PieceKind.KING) {
                return true
            }
        }

        return false
    }

    fun attackedSquaresByPiece(board: Board, from: Square, piece: ChessPiece): List<Square> =
        when (piece.kind) {
            PieceKind.PAWN -> {
                val dr = if (piece.side == Side.WHITE) 1 else -1
                buildList {
                    from.offset(-1, dr)?.let { add(it) }
                    from.offset(1, dr)?.let { add(it) }
                }
            }
            PieceKind.KNIGHT -> buildList {
                for ((df, dr) in KNIGHT_OFFSETS) {
                    from.offset(df, dr)?.let { add(it) }
                }
            }
            PieceKind.BISHOP -> raySquares(board, from, BISHOP_DIRECTIONS)
            PieceKind.ROOK -> raySquares(board, from, ROOK_DIRECTIONS)
            PieceKind.QUEEN -> raySquares(board, from, BISHOP_DIRECTIONS) + raySquares(board, from, ROOK_DIRECTIONS)
            PieceKind.KING -> buildList {
                for ((df, dr) in KING_OFFSETS) {
                    from.offset(df, dr)?.let { add(it) }
                }
            }
        }

    private fun rayHitsAttacker(
        board: Board,
        origin: Square,
        df: Int,
        dr: Int,
        attacker: Side,
        kindA: PieceKind,
        kindB: PieceKind
    ): Boolean {
        var cur = origin.offset(df, dr)
        while (cur != null) {
            val piece = board[cur]
            if (piece != null) {
                return piece.side == attacker && (piece.kind == kindA || piece.kind == kindB)
            }
            cur = cur.offset(df, dr)
        }
        return false
    }

    private fun raySquares(
        board: Board,
        origin: Square,
        directions: Array<Pair<Int, Int>>
    ): List<Square> = buildList {
        for ((df, dr) in directions) {
            var cur = origin.offset(df, dr)
            while (cur != null) {
                add(cur)
                if (!board.isEmpty(cur)) break
                cur = cur.offset(df, dr)
            }
        }
    }
}
