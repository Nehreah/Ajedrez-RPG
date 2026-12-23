package com.ajedrezrpg.shared.domain.campaign

import com.ajedrezrpg.shared.domain.army.KingdomProfile
import com.ajedrezrpg.shared.domain.chess.ChessAttacks
import com.ajedrezrpg.shared.domain.chess.ChessRules
import com.ajedrezrpg.shared.domain.chess.GameOutcome
import com.ajedrezrpg.shared.domain.chess.PieceKind
import com.ajedrezrpg.shared.domain.chess.Position
import com.ajedrezrpg.shared.domain.chess.Side
import kotlin.time.TimeSource

enum class WhiteRoutePolicy {
    /** Conserva material propio y evita entregar piezas. */
    CAUTIOUS,

    /** Sacrifica material propio con tal de capturar al rival. */
    RECKLESS
}

data class CampaignSimulationConfig(
    val seed: Long = 20260404L,
    val maxPliesPerChapter: Int = 180,
    val blackTimeLimitMs: Long = 2_000L,
    val blackMaxDepth: Int = 2,
    val whiteTimeLimitMs: Long = 2_000L,
    val whiteMaxDepth: Int = 2,
    val whitePolicy: WhiteRoutePolicy = WhiteRoutePolicy.CAUTIOUS
)

data class CampaignSimulationReport(
    val completedAllChapters: Boolean,
    val chaptersCleared: List<CampaignChapter>,
    val finalState: CampaignState,
    val aliveByClass: Map<PieceKind, Int>,
    val casualtiesByClass: Map<PieceKind, Int>,
    val prisonersByChapter: Map<CampaignChapter, Int>,
    val totalPrisoners: Int,
    val distinctPrisonerCount: Int,
    val captureEvents: List<String>,
    val repetitions: Int,
    val withdrawals: Int,
    val defeats: Int,
    val abandons: Int,
    val victories: Int,
    val movesPlayed: Int,
    val aiCalls: Int,
    val aiElapsedMs: Long,
    val totalElapsedMs: Long,
    val savesBetweenChapters: Int,
    val casualtyReappeared: Boolean,
    val finalRosterSize: Int,
    val finalAliveCount: Int,
    val movesByChapter: Map<CampaignChapter, Int>,
    val repeatedPrisonerEvents: Int,
    val prisonerReappeared: Boolean
)

/**
 * Simulador local determinista para validar la campaña completa sin servicios externos.
 * Guarda y recarga el estado entre capítulos usando el [CampaignRepository] inyectado.
 */
object CampaignSimulator {

    suspend fun runExpedition(
        kingdom: KingdomProfile,
        repository: CampaignRepository,
        config: CampaignSimulationConfig = CampaignSimulationConfig()
    ): CampaignSimulationReport {
        val start = TimeSource.Monotonic.markNow()
        val initial = CampaignEngine.startCampaign(kingdom)
        repository.saveCampaign(initial)
        var state = repository.loadCampaign() ?: error("No se pudo recargar la campaña inicial.")
        var movesPlayed = 0
        var aiCalls = 0
        var aiElapsed = 0L
        var repetitions = 0
        var withdrawals = 0
        var defeats = 0
        var abandons = 0
        var victories = 0
        var savesBetweenChapters = 0
        var casualtyReappeared = false
        var prisonerReappeared = false
        val captureEvents = mutableListOf<String>()
        val cleared = mutableListOf<CampaignChapter>()
        val prisonersAtChapter = mutableMapOf<CampaignChapter, Int>()
        val deadIds = mutableSetOf<String>()
        val movesByChapter = mutableMapOf<CampaignChapter, Int>()
        var attemptCaptureStart = 0

        var pliesThisChapter = 0
        var activeChapter = state.chapter
        var guard = 0
        while (guard++ < 4_000) {
            val resolution = state.resolution
            if (resolution != null) {
                repository.saveCampaign(state)
                when (resolution) {
                    CampaignBattleResolution.CHAPTER_CLEARED -> {
                        cleared += state.chapter
                        prisonersAtChapter[state.chapter] = state.prisoners.size
                        recordDead(state, deadIds)
                        val next = CampaignEngine.nextChapter(
                            state,
                            matchId = "${state.campaignId}_${state.chapter.next?.id ?: "end"}_${movesPlayed}"
                        ) ?: error("No se pudo avanzar de capítulo.")
                        state = next
                        repository.saveCampaign(state)
                        val reloaded = repository.loadCampaign()
                            ?: error("No se pudo recargar el capítulo guardado.")
                        state = reloaded
                        savesBetweenChapters++
                        val errors = CampaignEngine.validateState(state)
                        check(errors.isEmpty()) { "Estado inválido entre capítulos: ${errors.joinToString()}" }
                        val boardIds = CampaignEngine.position(state).board.piecesOf(Side.WHITE)
                            .map { it.second.id.value }
                        if (deadIds.any { it in boardIds }) casualtyReappeared = true
                        if (prisonerOnBoard(state)) prisonerReappeared = true
                        pliesThisChapter = 0
                        activeChapter = state.chapter
                        attemptCaptureStart = captureEvents.size
                    }
                    CampaignBattleResolution.REPEAT_CHAPTER -> {
                        repetitions++
                        while (captureEvents.size > attemptCaptureStart) {
                            captureEvents.removeLast()
                        }
                        state = CampaignEngine.retryChapter(
                            state,
                            matchId = "${state.campaignId}_${state.chapter.id}_retry_${movesPlayed}_$repetitions"
                        ) ?: error("No se pudo repetir el capítulo.")
                        repository.saveCampaign(state)
                        state = repository.loadCampaign() ?: state
                        val boardIds = CampaignEngine.position(state).board.piecesOf(Side.WHITE)
                            .map { it.second.id.value }
                        if (deadIds.any { it in boardIds }) casualtyReappeared = true
                        if (prisonerOnBoard(state)) prisonerReappeared = true
                        pliesThisChapter = 0
                    }
                    CampaignBattleResolution.EXPEDITION_COMPLETED -> {
                        victories++
                        recordDead(state, deadIds)
                        prisonersAtChapter[state.chapter] = state.prisoners.size
                        cleared += state.chapter
                        break
                    }
                    CampaignBattleResolution.EXPEDITION_WITHDRAWN -> {
                        withdrawals++
                        recordDead(state, deadIds)
                        prisonersAtChapter[state.chapter] = state.prisoners.size
                        break
                    }
                    CampaignBattleResolution.EXPEDITION_DEFEATED -> {
                        defeats++
                        recordDead(state, deadIds)
                        prisonersAtChapter[state.chapter] = state.prisoners.size
                        break
                    }
                }
                continue
            }
            if (state.status != CampaignStatus.ACTIVE) break
            if (state.chapter != activeChapter) {
                activeChapter = state.chapter
                pliesThisChapter = 0
            }
            if (pliesThisChapter >= config.maxPliesPerChapter) {
                abandons++
                break
            }
            val battle = state.activeBattle ?: break
            val position = CampaignEngine.position(state)
            val outcome = CampaignEngine.outcome(state, position)
            if (outcome !is GameOutcome.Ongoing) {
                // Una partida terminal sin resolución persistida se considera abandonada.
                abandons++
                break
            }
            val move = if (position.sideToMove == Side.WHITE) {
                chooseWhiteMove(
                    position = position,
                    state = state,
                    config = config,
                    seed = config.seed + movesPlayed * 31L
                )
            } else {
                val request = CampaignAiRequest(
                    matchId = battle.matchId,
                    revision = battle.revision,
                    chapter = state.chapter,
                    position = position,
                    seed = config.seed + movesPlayed * 31L,
                    timeLimitMs = config.blackTimeLimitMs,
                    maxDepth = config.blackMaxDepth
                )
                val aiStart = TimeSource.Monotonic.markNow()
                val result = CampaignAi.chooseMove(request)
                aiElapsed += aiStart.elapsedNow().inWholeMilliseconds
                aiCalls++
                result?.move
            } ?: break
            val next = CampaignEngine.applyMove(state, move)
                ?: error("La simulación produjo una jugada no aplicable: ${move.uci}")
            recordNewCaptures(state, next, captureEvents)
            state = next
            movesPlayed++
            pliesThisChapter++
            movesByChapter[state.chapter] = (movesByChapter[state.chapter] ?: 0) + 1
            repository.saveCampaign(state)
            state = repository.loadCampaign() ?: state
        }

        recordDead(state, deadIds)
        val allSoldiers = state.roster.soldiers
        val casualtiesByClass = allSoldiers
            .filter { !it.alive }
            .groupingBy { it.originalKind }
            .eachCount()
        val aliveByClass = allSoldiers
            .filter { it.alive }
            .groupingBy { it.originalKind }
            .eachCount()
        val distinctPrisoners = state.prisoners.size
        val repeatedPrisonerEvents = captureEvents.size - captureEvents.distinct().size
        return CampaignSimulationReport(
            completedAllChapters = state.status == CampaignStatus.VICTORY &&
                cleared.toSet() == CampaignChapter.entries.toSet() &&
                state.prisoners.size == captureEvents.distinct().size &&
                repeatedPrisonerEvents == 0,
            chaptersCleared = cleared.distinct(),
            finalState = state,
            aliveByClass = aliveByClass,
            casualtiesByClass = casualtiesByClass,
            prisonersByChapter = prisonersAtChapter.toMap(),
            totalPrisoners = state.prisoners.size,
            distinctPrisonerCount = distinctPrisoners,
            captureEvents = captureEvents.toList(),
            repetitions = repetitions,
            withdrawals = withdrawals,
            defeats = defeats,
            abandons = abandons,
            victories = victories,
            movesPlayed = movesPlayed,
            aiCalls = aiCalls,
            aiElapsedMs = aiElapsed,
            totalElapsedMs = start.elapsedNow().inWholeMilliseconds,
            savesBetweenChapters = savesBetweenChapters,
            casualtyReappeared = casualtyReappeared,
            finalRosterSize = allSoldiers.size,
            finalAliveCount = state.roster.aliveCount,
            movesByChapter = movesByChapter.toMap(),
            repeatedPrisonerEvents = repeatedPrisonerEvents,
            prisonerReappeared = prisonerReappeared || prisonerOnBoard(state)
        )
    }

    private fun prisonerOnBoard(state: CampaignState): Boolean {
        if (state.prisoners.isEmpty()) return false
        val battle = state.activeBattle ?: return false
        val position = runCatching { CampaignEngine.position(state) }.getOrNull() ?: return false
        val blackIds = position.board.piecesOf(Side.BLACK).map { it.second.id.value }.toSet()
        return blackIds.any { it in state.prisoners }
    }

    private fun recordDead(state: CampaignState, dead: MutableSet<String>) {
        state.roster.soldiers.filter { !it.alive }.forEach { dead += it.soldierId }
    }

    private fun recordNewCaptures(previous: CampaignState, next: CampaignState, events: MutableList<String>) {
        val added = next.prisoners - previous.prisoners
        events += added
    }

    private fun chooseWhiteMove(
        position: Position,
        state: CampaignState,
        config: CampaignSimulationConfig,
        seed: Long
    ): com.ajedrezrpg.shared.domain.chess.Move? {
        val legal = ChessRules.legalMoves(position)
        if (legal.isEmpty()) return null
        if (config.whiteMaxDepth <= 1) {
            return legal.maxByOrNull { move ->
                val after = ChessRules.applyMoveUnchecked(position, move)
                WhiteEvaluation.score(after, config.whitePolicy)
            }
        }
        val search = CampaignAi.AlphaBetaSearch(
            maximizingSide = Side.WHITE,
            maxDepth = config.whiteMaxDepth.coerceIn(1, 4),
            timeLimitMs = config.whiteTimeLimitMs,
            evaluator = { candidate -> WhiteEvaluation.score(candidate, config.whitePolicy) }
        )
        val rng = kotlin.random.Random(seed)
        val shuffled = legal.shuffled(rng)
        val result = search.search(position, shuffled)
        return result?.move ?: shuffled.firstOrNull()
    }
}

/**
 * Evaluación de las blancas usada solo por las simulaciones locales de la campaña.
 */
object WhiteEvaluation {
    fun score(position: Position, policy: WhiteRoutePolicy): Int {
        val white = position.board.piecesOf(Side.WHITE)
        val black = position.board.piecesOf(Side.BLACK)
        val whiteMaterial = white.sumOf { CampaignAi.materialValue(it.second.kind) }
        val blackMaterial = black.sumOf { CampaignAi.materialValue(it.second.kind) }
        var score = when (policy) {
            WhiteRoutePolicy.CAUTIOUS -> (whiteMaterial * 2) - blackMaterial
            WhiteRoutePolicy.RECKLESS -> whiteMaterial / 3 - (blackMaterial * 2)
        }
        // Peones blancos avanzando hacia la promoción.
        for ((square, piece) in white) {
            if (piece.kind == PieceKind.PAWN) {
                score += square.rank * 12
                if (square.rank >= 6) score += 220
            }
            val centerDist = kotlin.math.abs(3.5 - square.file) + kotlin.math.abs(3.5 - square.rank)
            score += ((7 - centerDist) * 2).toInt()
            if (piece.kind != PieceKind.KING &&
                ChessAttacks.isSquareAttackedBy(position.board, square, Side.BLACK)
            ) {
                if (policy == WhiteRoutePolicy.CAUTIOUS) {
                    score -= CampaignAi.materialValue(piece.kind) / 3
                } else {
                    score += 5
                }
            }
        }
        return score
    }
}
