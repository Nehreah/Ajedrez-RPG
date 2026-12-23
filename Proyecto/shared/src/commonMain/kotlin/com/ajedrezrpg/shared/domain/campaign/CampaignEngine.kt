package com.ajedrezrpg.shared.domain.campaign

import com.ajedrezrpg.shared.domain.army.KingdomProfile
import com.ajedrezrpg.shared.domain.chess.ChessRules
import com.ajedrezrpg.shared.domain.chess.DrawClaim
import com.ajedrezrpg.shared.domain.chess.GameOutcome
import com.ajedrezrpg.shared.domain.chess.GameVariant
import com.ajedrezrpg.shared.domain.chess.MatchEngine
import com.ajedrezrpg.shared.domain.chess.MatchFactory
import com.ajedrezrpg.shared.domain.chess.MatchScenario
import com.ajedrezrpg.shared.domain.chess.MatchState
import com.ajedrezrpg.shared.domain.chess.Move
import com.ajedrezrpg.shared.domain.chess.PieceKind
import com.ajedrezrpg.shared.domain.chess.Position
import com.ajedrezrpg.shared.domain.chess.Side
import com.ajedrezrpg.shared.domain.chess.Square

/**
 * Transiciones puras de la campaña «La caída de Eryndor».
 */
object CampaignEngine {

    const val WHITE_KING_ID = "king_e1"
    const val WHITE_ROOK_A1_ID = "rook_a1"
    const val WHITE_ROOK_H1_ID = "rook_h1"

    private data class Placed(
        val square: Square,
        val kind: PieceKind,
        val id: String
    )

    fun startCampaign(
        kingdom: KingdomProfile,
        campaignId: String = "campaign_1"
    ): CampaignState {
        val roster = CampaignRoster.fromKingdom(kingdom)
        val battle = createChapterBattle(roster, CampaignChapter.CHAPTER_I, "${campaignId}_ch1")
        val state = CampaignState(
            campaignId = campaignId,
            chapter = CampaignChapter.CHAPTER_I,
            status = CampaignStatus.ACTIVE,
            roster = roster,
            chapterStartRoster = roster,
            chapterStartPrisoners = emptySet(),
            activeBattle = battle,
            revision = 1L
        )
        requireValid(state)
        return state
    }

    fun createChapterBattle(
        roster: CampaignRoster,
        chapter: CampaignChapter,
        matchId: String,
        forceAlternativeDeployment: Boolean = false
    ): MatchState {
        val black = enemyFormation(chapter)
        if (!forceAlternativeDeployment) {
            val whitePeople = placeWhite(roster, relocatePromoted = false)
            val primary = buildMatchStateOrNull(roster, chapter, matchId, whitePeople, black)
            if (primary != null) return primary
        }
        val fallbackPeople = placeWhite(roster, relocatePromoted = true)
        return buildMatchStateOrNull(roster, chapter, matchId, fallbackPeople, black)
            ?: error("No se pudo desplegar una posición válida para el capítulo ${chapter.roman}.")
    }

    fun position(state: CampaignState): Position {
        val battle = state.activeBattle ?: error("La campaña no tiene batalla activa.")
        return MatchFactory.reconstructPosition(battle)
    }

    fun outcome(state: CampaignState, position: Position = position(state)): GameOutcome? {
        val battle = state.activeBattle ?: return null
        return MatchEngine.outcome(battle, position)
    }

    fun applyMove(state: CampaignState, move: Move): CampaignState? {
        if (state.status != CampaignStatus.ACTIVE || state.resolution != null) return null
        val battle = state.activeBattle ?: return null
        val nextBattle = MatchEngine.applyMove(battle, move)
        return acceptBattle(state, nextBattle)
    }

    fun applyLegalMove(
        state: CampaignState,
        currentPosition: Position,
        legalMove: Move
    ): CampaignState {
        val battle = state.activeBattle ?: error("La campaña no tiene batalla activa.")
        val nextBattle = MatchEngine.applyLegalMove(battle, currentPosition, legalMove)
        return acceptBattle(state, nextBattle)
    }

    fun claimDraw(state: CampaignState, claim: DrawClaim): CampaignState? {
        if (state.status != CampaignStatus.ACTIVE || state.resolution != null) return null
        val battle = state.activeBattle ?: return null
        val nextBattle = MatchEngine.claimDraw(battle, claim) ?: return null
        return acceptBattle(state, nextBattle)
    }

    fun toggleBoardFlipped(state: CampaignState): CampaignState {
        val battle = state.activeBattle ?: return state
        return state.copy(
            activeBattle = battle.copy(boardFlipped = !battle.boardFlipped),
            revision = state.revision + 1L
        )
    }

    fun nextChapter(state: CampaignState, matchId: String): CampaignState? {
        if (state.resolution != CampaignBattleResolution.CHAPTER_CLEARED) return null
        val next = state.chapter.next ?: return null
        val battle = createChapterBattle(state.roster, next, matchId)
        return state.copy(
            chapter = next,
            status = CampaignStatus.ACTIVE,
            chapterStartRoster = state.roster,
            chapterStartPrisoners = state.prisoners,
            activeBattle = battle,
            resolution = null,
            revision = state.revision + 1L
        )
    }

    fun retryChapter(state: CampaignState, matchId: String): CampaignState? {
        if (state.resolution != CampaignBattleResolution.REPEAT_CHAPTER) return null
        val roster = state.chapterStartRoster ?: return null
        val battle = createChapterBattle(roster, state.chapter, matchId)
        return state.copy(
            status = CampaignStatus.ACTIVE,
            roster = roster,
            prisoners = state.chapterStartPrisoners,
            activeBattle = battle,
            resolution = null,
            revision = state.revision + 1L
        )
    }

    fun validateState(state: CampaignState): List<String> {
        val errors = mutableListOf<String>()
        if (state.campaignId.isBlank()) errors += "ID de campaña vacío."
        if (state.roster.soldiers.size != 16) {
            errors += "La expedición debe registrar 16 soldados (hay ${state.roster.soldiers.size})."
        }
        val duplicateIds = state.roster.soldiers
            .groupingBy { it.soldierId }
            .eachCount()
            .filterValues { it > 1 }
            .keys
        if (duplicateIds.isNotEmpty()) {
            errors += "IDs de soldado duplicados: ${duplicateIds.joinToString()}."
        }
        val duplicateSquares = state.roster.soldiers
            .groupingBy { it.originSquare }
            .eachCount()
            .filterValues { it > 1 }
            .keys
        if (duplicateSquares.isNotEmpty()) {
            errors += "Casillas de origen duplicadas: ${duplicateSquares.joinToString()}."
        }
        if (state.roster.soldiers.any { Square.tryFromAlgebraic(it.originSquare) == null }) {
            errors += "Hay casillas de origen inválidas en la expedición."
        }
        if (state.roster.aliveCount == 0) {
            errors += "La expedición no puede quedarse sin soldados vivos."
        }
        val aliveIds = state.roster.aliveSoldiers.map { it.soldierId }.toSet()
        if (state.chapterStartRoster != null) {
            val startIds = state.chapterStartRoster.soldiers
                .filter { it.alive }
                .map { it.soldierId }
                .toSet()
            if (!startIds.containsAll(aliveIds)) {
                errors += "La expedición contiene bajas resucitadas respecto al inicio del capítulo."
            }
        }
        if (!state.prisoners.containsAll(state.chapterStartPrisoners)) {
            errors += "Los prisioneros del capítulo no pueden desaparecer respecto a su entrada."
        }
        state.activeBattle?.let { battle ->
            if (battle.variant != state.chapter.variant) {
                errors += "La variante de la batalla no coincide con el capítulo."
            }
            val reconstructed = runCatching { MatchFactory.reconstructPosition(battle) }
            if (reconstructed.isFailure) {
                errors += "Batalla de campaña inválida: ${reconstructed.exceptionOrNull()?.message.orEmpty()}"
            } else {
                val position = reconstructed.getOrThrow()
                val boardWhiteIds = position.board.piecesOf(Side.WHITE)
                    .map { it.second.id.value }
                    .toSet()
                if (boardWhiteIds != aliveIds) {
                    errors += "El tablero activo no coincide con los supervivientes de la expedición."
                }
                val boardBlackIds = position.board.piecesOf(Side.BLACK)
                    .map { it.second.id.value }
                    .toSet()
                val battleBlackIds = battle.initialBlackIdsBySquare.values.toSet()
                if (!battleBlackIds.containsAll(boardBlackIds)) {
                    errors += "El tablero activo contiene piezas enemigas ajenas al capítulo."
                }
                val captured = battleBlackIds - boardBlackIds
                if (captured.any { it !in state.prisoners }) {
                    errors += "Hay prisioneros capturados sin registrar en la expedición."
                }
                if (boardBlackIds.any { it in state.prisoners }) {
                    errors += "Un prisionero aparece de nuevo sobre el tablero."
                }
            }
        }
        return errors
    }

    fun requireValid(state: CampaignState) {
        val errors = validateState(state)
        require(errors.isEmpty()) { "Campaña inválida: ${errors.joinToString(" ")}" }
    }

    fun enemyFormation(chapter: CampaignChapter): Map<String, Pair<PieceKind, String>> =
        when (chapter) {
            CampaignChapter.CHAPTER_I -> mapOf(
                "d8" to (PieceKind.QUEEN to "cap1_isolde"),
                "b8" to (PieceKind.KNIGHT to "cap1_knight_b8"),
                "g8" to (PieceKind.KNIGHT to "cap1_knight_g8")
            )
            CampaignChapter.CHAPTER_II -> mapOf(
                "a8" to (PieceKind.ROOK to "cap2_severin"),
                "h8" to (PieceKind.ROOK to "cap2_rook_h8"),
                "c8" to (PieceKind.BISHOP to "cap2_bishop_c8")
            )
            CampaignChapter.CHAPTER_III -> buildMap {
                put("f8", PieceKind.BISHOP to "cap3_bishop_f8")
                for (file in 'a'..'h') {
                    put("${file}7", PieceKind.PAWN to "cap3_pawn_${file}7")
                }
            }
            CampaignChapter.CHAPTER_IV -> buildMap {
                put("a8", PieceKind.ROOK to "cap4_rook_a8")
                put("b8", PieceKind.KNIGHT to "cap4_knight_b8")
                put("c8", PieceKind.BISHOP to "cap4_bishop_c8")
                put("d8", PieceKind.QUEEN to "cap4_queen_d8")
                put("e8", PieceKind.KING to "cap4_oswald")
                put("f8", PieceKind.BISHOP to "cap4_bishop_f8")
                put("g8", PieceKind.KNIGHT to "cap4_knight_g8")
                put("h8", PieceKind.ROOK to "cap4_rook_h8")
                for (file in 'a'..'h') {
                    put("${file}7", PieceKind.PAWN to "cap4_pawn_${file}7")
                }
            }
        }

    private fun acceptBattle(state: CampaignState, nextBattle: MatchState): CampaignState {
        val synced = syncExpedition(state, nextBattle)
        val position = MatchFactory.reconstructPosition(nextBattle)
        val battleOutcome = MatchEngine.outcome(nextBattle, position)
        val resolved = resolveOutcome(synced, battleOutcome)
        return resolved.copy(revision = state.revision + 1L)
    }

    private fun syncExpedition(state: CampaignState, nextBattle: MatchState): CampaignState {
        val position = MatchFactory.reconstructPosition(nextBattle)
        val whiteById = position.board.piecesOf(Side.WHITE)
            .associate { it.second.id.value to it.second.kind }
        val roster = CampaignRoster(
            state.roster.soldiers.map { soldier ->
                if (!soldier.alive) {
                    soldier
                } else {
                    val kind = whiteById[soldier.soldierId]
                    if (kind == null) {
                        soldier.copy(alive = false)
                    } else {
                        soldier.copy(currentKind = kind)
                    }
                }
            }
        )
        val remainingBlackIds = position.board.piecesOf(Side.BLACK)
            .map { it.second.id.value }
            .toSet()
        val capturedNow = nextBattle.initialBlackIdsBySquare.values.toSet() - remainingBlackIds
        return state.copy(
            activeBattle = nextBattle,
            roster = roster,
            prisoners = state.prisoners + capturedNow
        )
    }

    private fun resolveOutcome(
        state: CampaignState,
        battleOutcome: GameOutcome
    ): CampaignState = when (battleOutcome) {
        is GameOutcome.Ongoing -> {
            if (state.chapter.order < CampaignChapter.CHAPTER_IV.order &&
                state.roster.aliveKingOnly
            ) {
                state.copy(
                    status = CampaignStatus.WITHDRAWN,
                    resolution = CampaignBattleResolution.EXPEDITION_WITHDRAWN
                )
            } else {
                state.copy(resolution = null)
            }
        }
        is GameOutcome.Checkmate -> {
            if (battleOutcome.winner == Side.WHITE) {
                completeVictory(state)
            } else {
                state.copy(
                    status = CampaignStatus.DEFEAT,
                    resolution = CampaignBattleResolution.EXPEDITION_DEFEATED
                )
            }
        }
        is GameOutcome.VariantVictory -> completeVictory(state)
        is GameOutcome.Draw -> state.copy(
            status = CampaignStatus.ACTIVE,
            resolution = CampaignBattleResolution.REPEAT_CHAPTER
        )
    }

    private fun completeVictory(state: CampaignState): CampaignState {
        val completed = state.completedChapters + state.chapter
        return when {
            state.chapter == CampaignChapter.CHAPTER_IV -> state.copy(
                status = CampaignStatus.VICTORY,
                completedChapters = completed,
                resolution = CampaignBattleResolution.EXPEDITION_COMPLETED
            )
            state.roster.aliveKingOnly -> state.copy(
                status = CampaignStatus.WITHDRAWN,
                completedChapters = completed,
                resolution = CampaignBattleResolution.EXPEDITION_WITHDRAWN
            )
            else -> state.copy(
                status = CampaignStatus.ACTIVE,
                completedChapters = completed,
                resolution = CampaignBattleResolution.CHAPTER_CLEARED
            )
        }
    }

    private fun placeWhite(
        roster: CampaignRoster,
        relocatePromoted: Boolean
    ): List<Placed> {
        val alive = roster.aliveSoldiers
        val occupied = mutableMapOf<Square, CampaignSoldier>()
        val result = mutableListOf<Placed>()

        fun place(soldier: CampaignSoldier, square: Square) {
            occupied[square] = soldier
            result += Placed(
                square = square,
                kind = soldier.currentKind,
                id = soldier.soldierId
            )
        }

        if (!relocatePromoted) {
            for (soldier in alive) {
                val preferred = Square.tryFromAlgebraic(soldier.originSquare)
                if (preferred != null && preferred !in occupied) {
                    place(soldier, preferred)
                }
            }
            val pending = alive.filter { soldier ->
                result.none { it.id == soldier.soldierId }
            }
            val freeSquares = allOriginSquares().filter { it !in occupied }
            for ((index, soldier) in pending.withIndex()) {
                val square = freeSquares.getOrNull(index)
                    ?: error("No hay casilla libre para desplegar a ${soldier.soldierId}.")
                place(soldier, square)
            }
        } else {
            val stable = alive.filter { !it.isPromoted }
            for (soldier in stable) {
                val square = Square.tryFromAlgebraic(soldier.originSquare)
                    ?: error("Casilla origen inválida para ${soldier.soldierId}.")
                if (square in occupied) {
                    error("Conflicto de despliegue para ${soldier.soldierId}.")
                }
                place(soldier, square)
            }
            val promoted = alive.filter { it.isPromoted }
            val freeSquares = allOriginSquares().filter { it !in occupied }
            for ((index, soldier) in promoted.withIndex()) {
                val square = freeSquares.getOrNull(index)
                    ?: error("No hay casilla libre para la promoción de ${soldier.soldierId}.")
                place(soldier, square)
            }
        }
        return result
    }

    private fun allOriginSquares(): List<Square> = buildList {
        for (rank in 0..1) {
            for (file in 0..7) add(Square(file, rank))
        }
    }

    private fun buildMatchStateOrNull(
        roster: CampaignRoster,
        chapter: CampaignChapter,
        matchId: String,
        white: List<Placed>,
        blackMap: Map<String, Pair<PieceKind, String>>
    ): MatchState? {
        val black = blackMap.map { (squareText, pair) ->
            Placed(
                square = Square.fromAlgebraic(squareText),
                kind = pair.first,
                id = pair.second
            )
        }
        val whiteById = white.associateBy { it.id }
        val kingPlaced = whiteById[WHITE_KING_ID]
        val castlingWhiteKing = kingPlaced?.square == Square(4, 0)
        val canWhiteKingSide = castlingWhiteKing &&
            whiteById[WHITE_ROOK_H1_ID]?.square == Square(7, 0)
        val canWhiteQueenSide = castlingWhiteKing &&
            whiteById[WHITE_ROOK_A1_ID]?.square == Square(0, 0)
        val blackKingPlaced = black.any { it.kind == PieceKind.KING && it.square == Square(4, 7) }
        val canBlackKingSide = chapter.variant == GameVariant.CLASSIC && blackKingPlaced &&
            black.any { it.kind == PieceKind.ROOK && it.square == Square(7, 7) }
        val canBlackQueenSide = chapter.variant == GameVariant.CLASSIC && blackKingPlaced &&
            black.any { it.kind == PieceKind.ROOK && it.square == Square(0, 7) }

        val castling = buildString {
            if (canWhiteKingSide) append('K')
            if (canWhiteQueenSide) append('Q')
            if (canBlackKingSide) append('k')
            if (canBlackQueenSide) append('q')
        }.ifEmpty { "-" }

        val placement = buildString {
            for (rank in 7 downTo 0) {
                var empty = 0
                for (file in 0..7) {
                    val square = Square(file, rank)
                    val piece = white.firstOrNull { it.square == square }
                        ?: black.firstOrNull { it.square == square }
                    if (piece == null) {
                        empty++
                    } else {
                        if (empty > 0) {
                            append(empty)
                            empty = 0
                        }
                        val side = if (white.any { it.square == square }) Side.WHITE else Side.BLACK
                        append(piece.kind.fenCharFor(side))
                    }
                }
                if (empty > 0) append(empty)
                if (rank > 0) append('/')
            }
        }
        val fen = "$placement w $castling - 0 1"
        val battle = MatchState(
            matchId = matchId,
            scenario = if (chapter.variant == GameVariant.CLASSIC) {
                MatchScenario.CLASSIC_LOCAL
            } else {
                MatchScenario.QUEEN_WITHOUT_CROWN
            },
            variant = chapter.variant,
            initialFen = fen,
            initialWhiteIdsBySquare = white.associate { it.square.algebraic to it.id },
            initialBlackIdsBySquare = black.associate { it.square.algebraic to it.id }
        )
        return runCatching {
            MatchFactory.reconstructPosition(battle)
            CampaignEngine.requireValid(
                CampaignState(
                    campaignId = "deployment_check",
                    chapter = chapter,
                    status = CampaignStatus.ACTIVE,
                    roster = roster,
                    activeBattle = battle
                )
            )
            battle
        }.getOrNull()
    }
}
