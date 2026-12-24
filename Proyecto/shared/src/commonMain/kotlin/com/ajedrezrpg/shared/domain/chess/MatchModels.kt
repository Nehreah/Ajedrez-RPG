package com.ajedrezrpg.shared.domain.chess

import com.ajedrezrpg.shared.domain.army.KingdomProfile
import com.ajedrezrpg.shared.domain.army.SoldierOrder

/**
 * Escenarios jugables disponibles en la Fase 3.
 */
enum class MatchScenario(
    val id: String,
    val title: String,
    val subtitle: String,
    val variant: GameVariant,
    val enemyLeaderName: String
) {
    CLASSIC_LOCAL(
        id = "classic_local",
        title = "Partida clásica",
        subtitle = "16 vs 16 · Jaque mate",
        variant = GameVariant.CLASSIC,
        enemyLeaderName = "Rival de práctica"
    ),
    QUEEN_WITHOUT_CROWN(
        id = "queen_without_crown",
        title = "La reina sin corona",
        subtitle = "Escenario I · Captura a Isolde y sus dos caballos",
        variant = GameVariant.NO_ENEMY_KING,
        enemyLeaderName = "Isolde"
    )
}

/**
 * Movimiento registrado con identidades de pieza para reproducción y crónicas.
 */
data class RecordedMove(
    val uci: String,
    val movedPieceId: String,
    val capturedPieceId: String? = null,
    val promotion: PieceKind? = null
) {
    fun toMove(): Move {
        val clean = uci.trim().lowercase()
        require(clean.length == 4 || clean.length == 5) { "UCI inválido: '$uci'" }
        val from = Square.fromAlgebraic(clean.substring(0, 2))
        val to = Square.fromAlgebraic(clean.substring(2, 4))
        val uciPromotion = clean.getOrNull(4)?.let { fenChar ->
            PieceKind.fromFenChar(fenChar)?.takeIf { it in PieceKind.promotionOptions }
                ?: throw IllegalArgumentException("Promoción UCI inválida: '$uci'")
        }
        require(promotion == null || uciPromotion == null || promotion == uciPromotion) {
            "Promoción inconsistente en UCI '$uci'."
        }
        return Move(from = from, to = to, promotion = promotion ?: uciPromotion)
    }
}

/**
 * Estado persistible de una partida activa.
 * La `revision` crece con cada cambio aceptado para descartar respuestas obsoletas de la IA.
 */
data class MatchState(
    val matchId: String,
    val scenario: MatchScenario,
    val variant: GameVariant,
    val initialFen: String,
    val initialWhiteIdsBySquare: Map<String, String>,
    val initialBlackIdsBySquare: Map<String, String>,
    val moveHistory: List<RecordedMove> = emptyList(),
    val revision: Long = 0L,
    val lastMoveUci: String? = null,
    val boardFlipped: Boolean = false,
    val claimedDrawReason: DrawReason? = null
) {
    val lastMove: Move?
        get() = lastMoveUci?.let { runCatching { RecordedMove(it, "").toMove() }.getOrNull() }
}

/**
 * Contrato de persistencia para la partida activa.
 */
interface MatchRepository {
    suspend fun loadActiveMatch(): MatchState?
    suspend fun saveActiveMatch(match: MatchState)
    suspend fun clearActiveMatch()
}

/**
 * Fábrica y reconstructor de partidas de Fase 3.
 */
object MatchFactory {

    const val QUEEN_SCENARIO_FEN = "1n1q2n1/8/8/8/8/8/PPPPPPPP/RNBQKBNR w KQ - 0 1"

    fun enemyOrderFor(playerOrder: SoldierOrder): SoldierOrder =
        if (playerOrder == SoldierOrder.ONICE) SoldierOrder.ALBA else SoldierOrder.ONICE

    fun createMatch(
        scenario: MatchScenario,
        kingdom: KingdomProfile,
        matchId: String = "match_${scenario.id}_1"
    ): MatchState {
        val initialFen = when (scenario) {
            MatchScenario.CLASSIC_LOCAL -> ChessRules.STANDARD_START_FEN
            MatchScenario.QUEEN_WITHOUT_CROWN -> QUEEN_SCENARIO_FEN
        }
        val whiteIds = kingdom.soldiers.associate { it.startingSquare to it.id }
        val blackIds = buildBlackIds(scenario)
        val state = MatchState(
            matchId = matchId,
            scenario = scenario,
            variant = scenario.variant,
            initialFen = initialFen,
            initialWhiteIdsBySquare = whiteIds,
            initialBlackIdsBySquare = blackIds,
            moveHistory = emptyList(),
            revision = 0L,
            lastMoveUci = null,
            boardFlipped = false
        )
        // Validar inmediatamente la posición inicial generada.
        reconstructPosition(state)
        return state
    }

    /**
     * Reconstruye y valida la [Position] actual desde la posición inicial y el historial.
     */
    fun reconstructPosition(match: MatchState): Position {
        val initial = ChessRules.fromFen(
            fen = match.initialFen,
            variant = match.variant,
            idProvider = { square, side, kind ->
                val map = if (side == Side.WHITE) {
                    match.initialWhiteIdsBySquare
                } else {
                    match.initialBlackIdsBySquare
                }
                val rawId = map[square.algebraic]
                    ?: "${if (side == Side.WHITE) "w" else "b"}_${kind.fenChar}_${square.algebraic}"
                PieceId(rawId)
            }
        )
        val moves = match.moveHistory.map { it.toMove() }
        return ChessRules.replay(initial, moves)
    }

    private fun buildBlackIds(scenario: MatchScenario): Map<String, String> = when (scenario) {
        MatchScenario.CLASSIC_LOCAL -> buildMap {
            put("a8", "enemy_rook_a8")
            put("b8", "enemy_knight_b8")
            put("c8", "enemy_bishop_c8")
            put("d8", "enemy_queen_d8")
            put("e8", "enemy_king_e8")
            put("f8", "enemy_bishop_f8")
            put("g8", "enemy_knight_g8")
            put("h8", "enemy_rook_h8")
            for (file in 'a'..'h') {
                put("${file}7", "enemy_pawn_${file}7")
            }
        }
        MatchScenario.QUEEN_WITHOUT_CROWN -> mapOf(
            "d8" to "isolde_queen",
            "b8" to "isolde_knight_b8",
            "g8" to "isolde_knight_g8"
        )
    }

    fun enemyDisplayName(pieceId: String): String = when (pieceId) {
        "isolde_queen", "cap1_isolde" -> "Isolde"
        "isolde_knight_b8", "cap1_knight_b8" -> "Caballero Oeste"
        "isolde_knight_g8", "cap1_knight_g8" -> "Caballero Este"
        "cap2_severin" -> "Severin"
        "cap2_rook_h8" -> "Torre de la Puerta Este"
        "cap2_bishop_c8" -> "Alfil de la Puerta"
        "cap3_bishop_f8" -> "Alfil de los Hijos"
        "cap4_oswald" -> "Oswald"
        else -> when {
            pieceId.startsWith("cap3_pawn_") -> "Hijo del reino"
            pieceId.startsWith("cap4_pawn_") -> "Peón de Oswald"
            pieceId.startsWith("cap4_rook_") -> "Torre de Oswald"
            pieceId.startsWith("cap4_knight_") -> "Caballo de Oswald"
            pieceId.startsWith("cap4_bishop_") -> "Alfil de Oswald"
            pieceId.startsWith("cap4_queen_") -> "Dama de Oswald"
            pieceId.startsWith("enemy_king") -> "Rey rival"
            pieceId.startsWith("enemy_queen") -> "Dama rival"
            pieceId.startsWith("enemy_rook") -> "Torre rival"
            pieceId.startsWith("enemy_bishop") -> "Alfil rival"
            pieceId.startsWith("enemy_knight") -> "Caballo rival"
            pieceId.startsWith("enemy_pawn") -> "Soldado rival"
            else -> "Rival"
        }
    }
}
