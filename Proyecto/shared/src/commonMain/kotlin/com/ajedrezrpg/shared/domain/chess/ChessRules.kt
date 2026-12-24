package com.ajedrezrpg.shared.domain.chess

/**
 * Reglas completas del motor de ajedrez (clásico y variante sin rey enemigo).
 * Sin dependencias de Android, Compose ni persistencia.
 */
object ChessRules {

    fun legalMoves(position: Position): List<Move> {
        val candidates = ChessMoveGenerator.pseudoLegalMoves(position)
        return candidates.filter { isCandidateLegal(position, it) }
    }

    fun legalMovesFrom(position: Position, from: Square): List<Move> {
        val candidates = ChessMoveGenerator.pseudoLegalMovesFrom(position, from)
        return candidates.filter { isCandidateLegal(position, it) }
    }

    fun isLegalMove(position: Position, move: Move): Boolean =
        legalMovesFrom(position, move.from).any { it == move }

    /**
     * Aplica una jugada comprobando primero su legalidad.
     * Conserva el [PieceId] incluso al promocionar un peón.
     */
    fun applyMove(position: Position, move: Move): Position {
        val matching = legalMovesFrom(position, move.from).firstOrNull {
            it.to == move.to && it.promotion == move.promotion
        } ?: throw IllegalArgumentException(
            "Jugada ilegal ${move.uci} en el turno de ${position.sideToMove}."
        )
        return applyMoveUnchecked(position, matching)
    }

    /**
     * Aplica una jugada ya validada y devuelve la nueva [Position] con historial actualizado.
     */
    fun applyMoveUnchecked(position: Position, move: Move): Position {
        val board = position.board
        val movingPiece = board[move.from]
            ?: throw IllegalStateException("No hay pieza en ${move.from}.")
        val side = movingPiece.side
        val enemy = side.opposite

        var capturedPiece = board[move.to]
        val edits = mutableListOf<Pair<Square, ChessPiece?>>()

        // Retirar pieza del origen
        edits += move.from to null

        // Captura al paso
        if (move.isEnPassant) {
            val capturedRank = if (side == Side.WHITE) move.to.rank - 1 else move.to.rank + 1
            val capturedSquare = Square(move.to.file, capturedRank)
            capturedPiece = board[capturedSquare]
            edits += capturedSquare to null
        }

        // Pieza colocada en destino (conserva ID en promociones)
        val landedPiece = if (move.promotion != null) {
            movingPiece.copy(kind = move.promotion)
        } else {
            movingPiece
        }
        edits += move.to to landedPiece

        // Movimiento coordinado de la torre en el enroque
        if (move.isCastling) {
            val rank = move.from.rank
            if (move.to.file == 6) {
                val rook = board[7, rank]
                    ?: throw IllegalStateException("Falta la torre para enroque corto.")
                edits += Square(7, rank) to null
                edits += Square(5, rank) to rook
            } else if (move.to.file == 2) {
                val rook = board[0, rank]
                    ?: throw IllegalStateException("Falta la torre para enroque largo.")
                edits += Square(0, rank) to null
                edits += Square(3, rank) to rook
            }
        }

        val nextBoard = board.applyEdits(*edits.toTypedArray())

        // Actualizar derechos de enroque (movimiento de rey/torre o captura de torre en origen)
        var nextCastling = position.castlingRights
        if (movingPiece.kind == PieceKind.KING) {
            nextCastling = nextCastling.withoutSide(side)
        }
        if (movingPiece.kind == PieceKind.ROOK) {
            nextCastling = clearCastlingForRookSquare(nextCastling, move.from)
        }
        if (capturedPiece != null && capturedPiece.kind == PieceKind.ROOK) {
            nextCastling = clearCastlingForRookSquare(nextCastling, move.to)
        }

        // Actualizar casilla de captura al paso
        val nextEnPassant = if (
            movingPiece.kind == PieceKind.PAWN &&
            kotlin.math.abs(move.to.rank - move.from.rank) == 2
        ) {
            Square(move.from.file, (move.from.rank + move.to.rank) / 2)
        } else {
            null
        }

        val isPawnMoveOrCapture = movingPiece.kind == PieceKind.PAWN || capturedPiece != null
        val nextHalfMove = if (isPawnMoveOrCapture) 0 else position.halfMoveClock + 1
        val nextFullMove = if (side == Side.BLACK) position.fullMoveNumber + 1 else position.fullMoveNumber

        val baseHistory = if (position.positionHistory.isNotEmpty()) {
            position.positionHistory
        } else {
            listOf(position.currentKey())
        }

        val withoutHistory = Position(
            board = nextBoard,
            sideToMove = enemy,
            castlingRights = nextCastling,
            enPassantTarget = nextEnPassant,
            halfMoveClock = nextHalfMove,
            fullMoveNumber = nextFullMove,
            variant = position.variant,
            positionHistory = emptyList()
        )
        val nextHistory = if (isPawnMoveOrCapture) {
            listOf(withoutHistory.currentKey())
        } else {
            baseHistory + withoutHistory.currentKey()
        }
        return withoutHistory.copy(positionHistory = nextHistory)
    }

    /**
     * Evalúa el estado de la partida distinguiendo tablas automáticas y reclamables.
     */
    fun evaluateOutcome(position: Position): GameOutcome {
        val side = position.sideToMove
        val moves = legalMoves(position)
        val inCheck = ChessMoveGenerator.isInCheck(position.board, side)

        if (position.variant == GameVariant.NO_ENEMY_KING) {
            val blackPieces = position.board.piecesOf(Side.BLACK)
            if (blackPieces.isEmpty()) {
                return GameOutcome.VariantVictory(VariantVictoryReason.ALL_ENEMIES_CAPTURED)
            }
            if (moves.isEmpty()) {
                return if (side == Side.WHITE) {
                    if (inCheck) GameOutcome.Checkmate(Side.BLACK)
                    else GameOutcome.Draw(DrawReason.STALEMATE)
                } else {
                    GameOutcome.VariantVictory(VariantVictoryReason.ENEMY_SURRENDERED)
                }
            }
        } else {
            if (moves.isEmpty()) {
                return if (inCheck) {
                    GameOutcome.Checkmate(side.opposite)
                } else {
                    GameOutcome.Draw(DrawReason.STALEMATE)
                }
            }
            if (isInsufficientMaterial(position.board)) {
                return GameOutcome.Draw(DrawReason.INSUFFICIENT_MATERIAL)
            }
        }

        // Tablas automáticas (reglas FIDE)
        val repetitions = position.repetitionCount()
        if (repetitions >= 5) {
            return GameOutcome.Draw(DrawReason.FIVEFOLD_REPETITION)
        }
        if (position.halfMoveClock >= 150) {
            return GameOutcome.Draw(DrawReason.SEVENTY_FIVE_MOVE_RULE)
        }

        // Tablas reclamables
        val claimable = buildSet {
            if (repetitions >= 3) add(DrawClaim.THREEFOLD_REPETITION)
            if (position.halfMoveClock >= 100) add(DrawClaim.FIFTY_MOVE_RULE)
        }

        return GameOutcome.Ongoing(inCheck = inCheck, claimableDraws = claimable)
    }

    /**
     * Resuelve una reclamación de tablas si la posición cumple el criterio correspondiente.
     */
    fun claimDraw(position: Position, claim: DrawClaim): GameOutcome.Draw? {
        val outcome = evaluateOutcome(position)
        if (outcome !is GameOutcome.Ongoing) return null
        if (claim !in outcome.claimableDraws) return null
        return when (claim) {
            DrawClaim.THREEFOLD_REPETITION -> GameOutcome.Draw(DrawReason.THREEFOLD_REPETITION_CLAIMED)
            DrawClaim.FIFTY_MOVE_RULE -> GameOutcome.Draw(DrawReason.FIFTY_MOVE_RULE_CLAIMED)
        }
    }

    /**
     * Comprueba insuficiencia de material básica para mate (solo en partida clásica).
     */
    fun isInsufficientMaterial(board: Board): Boolean {
        val nonKingPieces = board.pieces().filter { it.second.kind != PieceKind.KING }
        if (nonKingPieces.isEmpty()) return true
        if (nonKingPieces.size == 1) {
            val kind = nonKingPieces[0].second.kind
            return kind == PieceKind.BISHOP || kind == PieceKind.KNIGHT
        }
        if (nonKingPieces.size == 2) {
            val (sqA, pA) = nonKingPieces[0]
            val (sqB, pB) = nonKingPieces[1]
            if (pA.kind == PieceKind.BISHOP && pB.kind == PieceKind.BISHOP) {
                val colorA = (sqA.file + sqA.rank) % 2
                val colorB = (sqB.file + sqB.rank) % 2
                if (colorA == colorB) return true
            }
        }
        return false
    }

    /**
     * Reconstruye una posición a partir de una posición inicial validada y una lista de jugadas.
     */
    fun replay(initial: Position, moves: List<Move>): Position {
        PositionValidator.requireValid(initial)
        var current = initial.withInitialHistory()
        for (move in moves) {
            current = applyMove(current, move)
        }
        return current
    }

    /**
     * Cuenta secuencias legales hasta la profundidad indicada (para pruebas perft).
     */
    fun perft(position: Position, depth: Int): Long {
        require(depth >= 0) { "La profundidad debe ser >= 0." }
        if (depth == 0) return 1L
        val moves = legalMoves(position)
        if (depth == 1) return moves.size.toLong()
        var nodes = 0L
        for (move in moves) {
            nodes += perft(applyMoveUnchecked(position, move), depth - 1)
        }
        return nodes
    }

    /**
     * Crea la posición clásica inicial con identificadores estables.
     */
    fun standardInitialPosition(
        whiteIdForSquare: (Square, PieceKind) -> PieceId = { sq, kind ->
            PieceId("w_${kind.fenChar}_${sq.algebraic}")
        },
        blackIdForSquare: (Square, PieceKind) -> PieceId = { sq, kind ->
            PieceId("b_${kind.fenChar}_${sq.algebraic}")
        }
    ): Position = fromFen(
        fen = STANDARD_START_FEN,
        variant = GameVariant.CLASSIC,
        idProvider = { sq, side, kind ->
            if (side == Side.WHITE) whiteIdForSquare(sq, kind) else blackIdForSquare(sq, kind)
        }
    )

    /**
     * Carga una posición desde FEN (útil para pruebas, escenarios y persistencia).
     * Valida siempre la posición antes de devolverla.
     */
    fun fromFen(
        fen: String,
        variant: GameVariant = GameVariant.CLASSIC,
        idProvider: (Square, Side, PieceKind) -> PieceId = { sq, side, kind ->
            val prefix = if (side == Side.WHITE) "w" else "b"
            PieceId("${prefix}_${kind.fenChar}_${sq.algebraic}")
        }
    ): Position {
        val parts = fen.trim().split(Regex("\\s+"))
        require(parts.size in 4..6) { "FEN incompleto o con campos de más: '$fen'" }

        val ranks = parts[0].split('/')
        require(ranks.size == 8) { "El tablero FEN debe tener 8 filas: '${parts[0]}'" }

        val pieceMap = mutableMapOf<Square, ChessPiece>()
        for (fenRankIndex in 0 until 8) {
            val rank = 7 - fenRankIndex
            val row = ranks[fenRankIndex]
            var file = 0
            var previousWasDigit = false
            for (ch in row) {
                if (ch in '1'..'8') {
                    require(!previousWasDigit) { "Casillas vacías consecutivas inválidas en la fila FEN '$row'." }
                    file += ch - '0'
                    previousWasDigit = true
                    require(file <= 8) { "La fila FEN ${rank + 1} supera las 8 casillas: '$row'" }
                } else {
                    require(!ch.isDigit()) { "Dígito de casilla vacía inválido en la fila FEN '$row'." }
                    previousWasDigit = false
                    val kind = PieceKind.fromFenChar(ch)
                        ?: throw IllegalArgumentException("Símbolo de pieza FEN inválido: '$ch'")
                    require(file < 8) { "La fila FEN ${rank + 1} supera las 8 casillas: '$row'" }
                    val side = if (ch.isUpperCase()) Side.WHITE else Side.BLACK
                    val sq = Square(file, rank)
                    pieceMap[sq] = ChessPiece(idProvider(sq, side, kind), side, kind)
                    file++
                }
            }
            require(file == 8) { "Fila FEN ${rank + 1} no suma 8 casillas: '$row'" }
        }

        val sideToMove = when (parts[1]) {
            "w" -> Side.WHITE
            "b" -> Side.BLACK
            else -> throw IllegalArgumentException("Turno FEN inválido: '${parts[1]}'")
        }
        val castling = CastlingRights.fromFen(parts[2])
        val enPassant = if (parts[3] == "-") {
            null
        } else {
            Square.tryFromAlgebraic(parts[3])
                ?: throw IllegalArgumentException("Casilla de captura al paso FEN inválida: '${parts[3]}'")
        }
        val halfMove = if (parts.size >= 5) {
            parts[4].toIntOrNull()
                ?: throw IllegalArgumentException("Contador de medios movimientos FEN inválido: '${parts[4]}'")
        } else {
            0
        }
        val fullMove = if (parts.size >= 6) {
            parts[5].toIntOrNull()
                ?: throw IllegalArgumentException("Número de jugada FEN inválido: '${parts[5]}'")
        } else {
            1
        }

        val position = Position(
            board = Board.fromMap(pieceMap),
            sideToMove = sideToMove,
            castlingRights = castling,
            enPassantTarget = enPassant,
            halfMoveClock = halfMove,
            fullMoveNumber = fullMove,
            variant = variant
        ).withInitialHistory()

        PositionValidator.requireValid(position)
        return position
    }

    fun toFen(position: Position): String = buildString {
        append(position.board.placementFen())
        append(' ')
        append(if (position.sideToMove == Side.WHITE) 'w' else 'b')
        append(' ')
        append(position.castlingRights.toFen())
        append(' ')
        append(position.enPassantTarget?.algebraic ?: "-")
        append(' ')
        append(position.halfMoveClock)
        append(' ')
        append(position.fullMoveNumber)
    }

    private fun isCandidateLegal(position: Position, move: Move): Boolean {
        val side = position.sideToMove
        val enemy = side.opposite

        // En la variante sin rey enemigo, las negras nunca pueden capturar al rey blanco.
        if (position.variant == GameVariant.NO_ENEMY_KING && side == Side.BLACK) {
            val whiteKingSq = position.board.findKing(Side.WHITE)
            if (move.to == whiteKingSq) return false
            return true
        }

        // Enroque: no se puede salir de jaque, pasar por casilla atacada ni llegar a jaque.
        if (move.isCastling) {
            if (ChessMoveGenerator.isInCheck(position.board, side)) return false
            val rank = move.from.rank
            val passingFile = if (move.to.file == 6) 5 else 3
            if (ChessAttacks.isSquareAttackedBy(position.board, Square(passingFile, rank), enemy)) {
                return false
            }
            if (ChessAttacks.isSquareAttackedBy(position.board, move.to, enemy)) {
                return false
            }
        }

        // Simular el movimiento y comprobar que el propio rey no queda en jaque.
        val after = applyBoardOnly(position.board, move)
        return !ChessMoveGenerator.isInCheck(after, side)
    }

    private fun applyBoardOnly(board: Board, move: Move): Board {
        val moving = board[move.from] ?: return board
        val edits = mutableListOf<Pair<Square, ChessPiece?>>()
        edits += move.from to null

        if (move.isEnPassant) {
            val capturedRank = if (moving.side == Side.WHITE) move.to.rank - 1 else move.to.rank + 1
            edits += Square(move.to.file, capturedRank) to null
        }

        edits += move.to to if (move.promotion != null) moving.copy(kind = move.promotion) else moving

        if (move.isCastling) {
            val rank = move.from.rank
            if (move.to.file == 6) {
                edits += Square(7, rank) to null
                edits += Square(5, rank) to board[7, rank]
            } else if (move.to.file == 2) {
                edits += Square(0, rank) to null
                edits += Square(3, rank) to board[0, rank]
            }
        }
        return board.applyEdits(*edits.toTypedArray())
    }

    private fun clearCastlingForRookSquare(
        rights: CastlingRights,
        square: Square
    ): CastlingRights = when (square.algebraic) {
        "h1" -> rights.withoutKingSide(Side.WHITE)
        "a1" -> rights.withoutQueenSide(Side.WHITE)
        "h8" -> rights.withoutKingSide(Side.BLACK)
        "a8" -> rights.withoutQueenSide(Side.BLACK)
        else -> rights
    }

    const val STANDARD_START_FEN =
        "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"
}
