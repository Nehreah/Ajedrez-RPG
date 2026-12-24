package com.ajedrezrpg.shared.domain.chess

import com.ajedrezrpg.shared.domain.army.SoldierClass

enum class Side {
    WHITE,
    BLACK;

    val opposite: Side
        get() = if (this == WHITE) BLACK else WHITE
}

enum class PieceKind(
    val fenChar: Char,
    val spanishName: String
) {
    PAWN('p', "Peón"),
    KNIGHT('n', "Caballo"),
    BISHOP('b', "Alfil"),
    ROOK('r', "Torre"),
    QUEEN('q', "Dama"),
    KING('k', "Rey");

    fun fenCharFor(side: Side): Char =
        if (side == Side.WHITE) fenChar.uppercaseChar() else fenChar

    fun toSoldierClass(): SoldierClass = when (this) {
        PAWN -> SoldierClass.PAWN
        KNIGHT -> SoldierClass.KNIGHT
        BISHOP -> SoldierClass.BISHOP
        ROOK -> SoldierClass.ROOK
        QUEEN -> SoldierClass.QUEEN
        KING -> SoldierClass.KING
    }

    companion object {
        val promotionOptions: List<PieceKind> = listOf(QUEEN, ROOK, BISHOP, KNIGHT)

        fun fromSoldierClass(soldierClass: SoldierClass): PieceKind = when (soldierClass) {
            SoldierClass.PAWN -> PAWN
            SoldierClass.KNIGHT -> KNIGHT
            SoldierClass.BISHOP -> BISHOP
            SoldierClass.ROOK -> ROOK
            SoldierClass.QUEEN -> QUEEN
            SoldierClass.KING -> KING
        }

        fun fromFenChar(c: Char): PieceKind? = entries.firstOrNull {
            it.fenChar.equals(c, ignoreCase = true)
        }
    }
}

/**
 * Identificador estable de una pieza a lo largo de toda la partida y sus promociones.
 */
data class PieceId(val value: String) {
    init {
        require(value.isNotBlank()) { "PieceId no puede estar vacío." }
    }
}

data class ChessPiece(
    val id: PieceId,
    val side: Side,
    val kind: PieceKind
)

/**
 * Casilla del tablero de 8×8.
 * `file` va de 0 (a) a 7 (h); `rank` va de 0 (fila 1) a 7 (fila 8).
 */
data class Square(val file: Int, val rank: Int) {
    init {
        require(file in 0..7) { "Columna fuera de rango: $file" }
        require(rank in 0..7) { "Fila fuera de rango: $rank" }
    }

    val index: Int
        get() = rank * 8 + file

    val algebraic: String
        get() = "${('a' + file)}${'1' + rank}"

    fun offset(df: Int, dr: Int): Square? {
        val nf = file + df
        val nr = rank + dr
        return if (nf in 0..7 && nr in 0..7) Square(nf, nr) else null
    }

    override fun toString(): String = algebraic

    companion object {
        val all: List<Square> = (0 until 64).map { fromIndex(it) }

        fun fromIndex(index: Int): Square {
            require(index in 0..63) { "Índice de casilla fuera de rango: $index" }
            return Square(file = index % 8, rank = index / 8)
        }

        fun fromAlgebraic(notation: String): Square {
            val clean = notation.trim().lowercase()
            require(clean.length == 2) { "Notación algebraica inválida: '$notation'" }
            val file = clean[0] - 'a'
            val rank = clean[1] - '1'
            require(file in 0..7 && rank in 0..7) { "Casilla inválida: '$notation'" }
            return Square(file, rank)
        }

        fun tryFromAlgebraic(notation: String): Square? = runCatching {
            fromAlgebraic(notation)
        }.getOrNull()
    }
}

data class CastlingRights(
    val whiteKingSide: Boolean = true,
    val whiteQueenSide: Boolean = true,
    val blackKingSide: Boolean = true,
    val blackQueenSide: Boolean = true
) {
    fun canCastleKingSide(side: Side): Boolean =
        if (side == Side.WHITE) whiteKingSide else blackKingSide

    fun canCastleQueenSide(side: Side): Boolean =
        if (side == Side.WHITE) whiteQueenSide else blackQueenSide

    fun withoutSide(side: Side): CastlingRights =
        if (side == Side.WHITE) {
            copy(whiteKingSide = false, whiteQueenSide = false)
        } else {
            copy(blackKingSide = false, blackQueenSide = false)
        }

    fun withoutKingSide(side: Side): CastlingRights =
        if (side == Side.WHITE) copy(whiteKingSide = false) else copy(blackKingSide = false)

    fun withoutQueenSide(side: Side): CastlingRights =
        if (side == Side.WHITE) copy(whiteQueenSide = false) else copy(blackQueenSide = false)

    fun toFen(): String = buildString {
        if (whiteKingSide) append('K')
        if (whiteQueenSide) append('Q')
        if (blackKingSide) append('k')
        if (blackQueenSide) append('q')
    }.ifEmpty { "-" }

    companion object {
        val NONE = CastlingRights(false, false, false, false)

        fun fromFen(fenPart: String): CastlingRights {
            if (fenPart == "-") return NONE
            require(
                fenPart.isNotEmpty() &&
                    fenPart.all { it == 'K' || it == 'Q' || it == 'k' || it == 'q' } &&
                    fenPart.toSet().size == fenPart.length
            ) { "Derechos de enroque FEN inválidos: '$fenPart'" }
            return CastlingRights(
                whiteKingSide = 'K' in fenPart,
                whiteQueenSide = 'Q' in fenPart,
                blackKingSide = 'k' in fenPart,
                blackQueenSide = 'q' in fenPart
            )
        }
    }
}

enum class GameVariant {
    /** Ajedrez clásico: ambos reyes obligatorios. */
    CLASSIC,

    /** Variante de campaña (capítulos I–III): solo el rey blanco existe y debe protegerse. */
    NO_ENEMY_KING
}

data class Move(
    val from: Square,
    val to: Square,
    val promotion: PieceKind? = null,
    val isEnPassant: Boolean = false,
    val isCastling: Boolean = false
) {
    val uci: String
        get() = buildString {
            append(from.algebraic)
            append(to.algebraic)
            if (promotion != null) append(promotion.fenChar)
        }

    override fun toString(): String = uci
}

/**
 * Tablero inmutable de 64 casillas.
 */
class Board private constructor(
    private val squares: List<ChessPiece?>
) {
    init {
        require(squares.size == 64) { "El tablero debe tener exactamente 64 casillas." }
    }

    operator fun get(square: Square): ChessPiece? = squares[square.index]

    operator fun get(file: Int, rank: Int): ChessPiece? = squares[rank * 8 + file]

    fun pieceAt(square: Square): ChessPiece? = squares[square.index]

    fun isEmpty(square: Square): Boolean = squares[square.index] == null

    fun withPiece(square: Square, piece: ChessPiece?): Board {
        if (squares[square.index] == piece) return this
        val next = squares.toMutableList()
        next[square.index] = piece
        return Board(next)
    }

    fun applyEdits(vararg edits: Pair<Square, ChessPiece?>): Board {
        val next = squares.toMutableList()
        for ((sq, piece) in edits) {
            next[sq.index] = piece
        }
        return Board(next)
    }

    fun pieces(): List<Pair<Square, ChessPiece>> = buildList {
        for (i in 0 until 64) {
            val piece = squares[i]
            if (piece != null) {
                add(Square.fromIndex(i) to piece)
            }
        }
    }

    fun piecesOf(side: Side): List<Pair<Square, ChessPiece>> = buildList {
        for (i in 0 until 64) {
            val piece = squares[i]
            if (piece != null && piece.side == side) {
                add(Square.fromIndex(i) to piece)
            }
        }
    }

    fun findKing(side: Side): Square? {
        for (i in 0 until 64) {
            val piece = squares[i]
            if (piece != null && piece.side == side && piece.kind == PieceKind.KING) {
                return Square.fromIndex(i)
            }
        }
        return null
    }

    fun findPieceById(id: PieceId): Pair<Square, ChessPiece>? {
        for (i in 0 until 64) {
            val piece = squares[i]
            if (piece != null && piece.id == id) {
                return Square.fromIndex(i) to piece
            }
        }
        return null
    }

    fun placementFen(): String = buildString {
        for (rank in 7 downTo 0) {
            var emptyRun = 0
            for (file in 0..7) {
                val piece = squares[rank * 8 + file]
                if (piece == null) {
                    emptyRun++
                } else {
                    if (emptyRun > 0) {
                        append(emptyRun)
                        emptyRun = 0
                    }
                    append(piece.kind.fenCharFor(piece.side))
                }
            }
            if (emptyRun > 0) append(emptyRun)
            if (rank > 0) append('/')
        }
    }

    override fun equals(other: Any?): Boolean =
        other is Board && squares == other.squares

    override fun hashCode(): Int = squares.hashCode()

    companion object {
        val EMPTY: Board = Board(List(64) { null })

        fun fromMap(map: Map<Square, ChessPiece>): Board {
            val list = MutableList<ChessPiece?>(64) { null }
            for ((sq, piece) in map) {
                list[sq.index] = piece
            }
            return Board(list)
        }
    }
}

/**
 * Clave canónica para detectar repetición de posiciones (sin identidades ni relojes).
 */
data class PositionKey(
    val placement: String,
    val sideToMove: Side,
    val castlingRights: CastlingRights,
    val effectiveEnPassantTarget: Square?
)

data class Position(
    val board: Board,
    val sideToMove: Side = Side.WHITE,
    val castlingRights: CastlingRights = CastlingRights.NONE,
    val enPassantTarget: Square? = null,
    val halfMoveClock: Int = 0,
    val fullMoveNumber: Int = 1,
    val variant: GameVariant = GameVariant.CLASSIC,
    val positionHistory: List<PositionKey> = emptyList()
) {
    /**
     * Calcula la clave actual. Si [positionHistory] está vacío, se puede inicializar
     * con esta clave al crear una posición nueva.
     */
    fun currentKey(): PositionKey = PositionKey(
        placement = board.placementFen(),
        sideToMove = sideToMove,
        castlingRights = castlingRights,
        effectiveEnPassantTarget = effectiveEnPassantForRepetition()
    )

    fun withInitialHistory(): Position =
        if (positionHistory.isNotEmpty()) this else copy(positionHistory = listOf(currentKey()))

    fun repetitionCount(): Int {
        val key = currentKey()
        val history = if (positionHistory.isNotEmpty()) positionHistory else listOf(key)
        return history.count { it == key }
    }

    private fun effectiveEnPassantForRepetition(): Square? {
        val ep = enPassantTarget ?: return null
        val pawnRank = if (sideToMove == Side.WHITE) ep.rank - 1 else ep.rank + 1
        if (pawnRank !in 0..7) return null
        for (df in intArrayOf(-1, 1)) {
            val attackerFile = ep.file + df
            if (attackerFile in 0..7) {
                val piece = board[attackerFile, pawnRank]
                if (piece != null && piece.side == sideToMove && piece.kind == PieceKind.PAWN) {
                    return ep
                }
            }
        }
        return null
    }
}

enum class DrawClaim {
    THREEFOLD_REPETITION,
    FIFTY_MOVE_RULE
}

enum class DrawReason {
    STALEMATE,
    INSUFFICIENT_MATERIAL,
    FIVEFOLD_REPETITION,
    SEVENTY_FIVE_MOVE_RULE,
    THREEFOLD_REPETITION_CLAIMED,
    FIFTY_MOVE_RULE_CLAIMED
}

enum class VariantVictoryReason {
    ALL_ENEMIES_CAPTURED,
    ENEMY_SURRENDERED
}

sealed interface GameOutcome {
    data class Ongoing(
        val inCheck: Boolean,
        val claimableDraws: Set<DrawClaim>
    ) : GameOutcome

    data class Checkmate(val winner: Side) : GameOutcome

    data class Draw(val reason: DrawReason) : GameOutcome

    data class VariantVictory(val reason: VariantVictoryReason) : GameOutcome
}
