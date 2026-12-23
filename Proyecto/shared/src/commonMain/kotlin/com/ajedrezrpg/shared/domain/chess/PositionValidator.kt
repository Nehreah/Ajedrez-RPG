package com.ajedrezrpg.shared.domain.chess

/**
 * Valida la integridad de una posición antes de jugarla, reproducirla o cargarla.
 */
object PositionValidator {

    fun validate(position: Position): List<String> {
        val errors = mutableListOf<String>()
        val allPieces = position.board.pieces()
        val seenIds = mutableSetOf<PieceId>()
        val duplicateIds = mutableSetOf<PieceId>()
        var whiteKings = 0
        var blackKings = 0

        for ((square, piece) in allPieces) {
            if (!seenIds.add(piece.id)) {
                duplicateIds.add(piece.id)
            }
            if (piece.kind == PieceKind.KING) {
                if (piece.side == Side.WHITE) whiteKings++ else blackKings++
            }
            if (piece.kind == PieceKind.PAWN && (square.rank == 0 || square.rank == 7)) {
                errors += "Peón en fila prohibida: ${piece.id.value} en $square."
            }
        }

        if (duplicateIds.isNotEmpty()) {
            errors += "Identificadores de pieza duplicados: ${duplicateIds.joinToString { it.value }}."
        }

        when (position.variant) {
            GameVariant.CLASSIC -> {
                if (whiteKings != 1) {
                    errors += "En partida clásica debe haber exactamente un rey blanco (hay $whiteKings)."
                }
                if (blackKings != 1) {
                    errors += "En partida clásica debe haber exactamente un rey negro (hay $blackKings)."
                }
                // El bando que NO mueve no puede estar ya en jaque.
                val waitingSide = position.sideToMove.opposite
                val waitingKing = position.board.findKing(waitingSide)
                if (waitingKing != null && ChessAttacks.isSquareAttackedBy(position.board, waitingKing, position.sideToMove)) {
                    errors += "El rey de $waitingSide está siendo atacado en el turno de ${position.sideToMove}."
                }
            }
            GameVariant.NO_ENEMY_KING -> {
                if (whiteKings != 1) {
                    errors += "En la variante sin rey enemigo debe haber exactamente un rey blanco (hay $whiteKings)."
                }
                if (blackKings != 0) {
                    errors += "En la variante sin rey enemigo no puede haber rey negro (hay $blackKings)."
                }
            }
        }

        // Validar derechos de enroque coherentes con la presencia de rey y torre en origen.
        val rights = position.castlingRights
        if (rights.whiteKingSide || rights.whiteQueenSide) {
            val whiteKing = position.board[4, 0]
            if (whiteKing == null || whiteKing.side != Side.WHITE || whiteKing.kind != PieceKind.KING) {
                errors += "Derechos de enroque blancos inválidos: falta el rey blanco en e1."
            }
        }
        if (rights.whiteKingSide) {
            val rook = position.board[7, 0]
            if (rook == null || rook.side != Side.WHITE || rook.kind != PieceKind.ROOK) {
                errors += "Enroque corto blanco inválido: falta la torre blanca en h1."
            }
        }
        if (rights.whiteQueenSide) {
            val rook = position.board[0, 0]
            if (rook == null || rook.side != Side.WHITE || rook.kind != PieceKind.ROOK) {
                errors += "Enroque largo blanco inválido: falta la torre blanca en a1."
            }
        }
        if (rights.blackKingSide || rights.blackQueenSide) {
            if (position.variant == GameVariant.NO_ENEMY_KING) {
                errors += "La variante sin rey enemigo no admite enroque negro."
            } else {
                val blackKing = position.board[4, 7]
                if (blackKing == null || blackKing.side != Side.BLACK || blackKing.kind != PieceKind.KING) {
                    errors += "Derechos de enroque negros inválidos: falta el rey negro en e8."
                }
            }
        }
        if (rights.blackKingSide) {
            val rook = position.board[7, 7]
            if (rook == null || rook.side != Side.BLACK || rook.kind != PieceKind.ROOK) {
                errors += "Enroque corto negro inválido: falta la torre negra en h8."
            }
        }
        if (rights.blackQueenSide) {
            val rook = position.board[0, 7]
            if (rook == null || rook.side != Side.BLACK || rook.kind != PieceKind.ROOK) {
                errors += "Enroque largo negro inválido: falta la torre negra en a8."
            }
        }

        // Validar captura al paso.
        val ep = position.enPassantTarget
        if (ep != null) {
            val expectedRank = if (position.sideToMove == Side.WHITE) 5 else 2
            if (ep.rank != expectedRank) {
                errors += "Casilla de captura al paso $ep incompatible con el turno de ${position.sideToMove}."
            }
            if (!position.board.isEmpty(ep)) {
                errors += "La casilla de captura al paso $ep debe estar vacía."
            }
            val capturedRank = if (position.sideToMove == Side.WHITE) 4 else 3
            val capturedPiece = position.board[ep.file, capturedRank]
            if (capturedPiece == null || capturedPiece.side != position.sideToMove.opposite || capturedPiece.kind != PieceKind.PAWN) {
                errors += "Falta el peón enemigo capturable al paso para $ep."
            }
        }

        if (position.halfMoveClock < 0) {
            errors += "El contador de medio movimiento no puede ser negativo."
        }
        if (position.fullMoveNumber < 1) {
            errors += "El número de jugada debe ser >= 1."
        }

        return errors
    }

    fun requireValid(position: Position) {
        val errors = validate(position)
        require(errors.isEmpty()) {
            "Posición inválida: ${errors.joinToString(" ")}"
        }
    }
}
