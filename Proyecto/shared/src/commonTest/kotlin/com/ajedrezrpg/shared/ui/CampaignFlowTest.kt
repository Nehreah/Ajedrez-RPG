package com.ajedrezrpg.shared.ui

import com.ajedrezrpg.shared.data.InMemoryCampaignRepository
import com.ajedrezrpg.shared.data.InMemoryKingdomRepository
import com.ajedrezrpg.shared.data.InMemoryMatchRepository
import com.ajedrezrpg.shared.data.InMemoryPreferencesRepository
import com.ajedrezrpg.shared.domain.army.ArmyFactory
import com.ajedrezrpg.shared.domain.army.SoldierOrder
import com.ajedrezrpg.shared.domain.campaign.CampaignAiRequest
import com.ajedrezrpg.shared.domain.campaign.CampaignAiResult
import com.ajedrezrpg.shared.domain.campaign.CampaignBattleResolution
import com.ajedrezrpg.shared.domain.campaign.CampaignChapter
import com.ajedrezrpg.shared.domain.campaign.CampaignEngine
import com.ajedrezrpg.shared.domain.campaign.CampaignRoster
import com.ajedrezrpg.shared.domain.campaign.CampaignState
import com.ajedrezrpg.shared.domain.campaign.CampaignStatus
import com.ajedrezrpg.shared.domain.campaign.shouldAutoAdvanceCampaign
import com.ajedrezrpg.shared.domain.chess.ChessRules
import com.ajedrezrpg.shared.domain.chess.GameVariant
import com.ajedrezrpg.shared.domain.chess.MatchScenario
import com.ajedrezrpg.shared.domain.chess.MatchState
import com.ajedrezrpg.shared.domain.chess.Move
import com.ajedrezrpg.shared.domain.chess.Side
import com.ajedrezrpg.shared.domain.chess.Square
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CampaignFlowTest {

    private val kingdom = ArmyFactory.createKingdom("Nébrya", SoldierOrder.ONICE, foundedAtEpochMs = 1L)

    @Test
    fun campanaGuardaCadaJugadaYRespondeUnaSolaVez() = runBlocking {
        val kingdomRepo = InMemoryKingdomRepository(kingdom)
        val campaignRepo = InMemoryCampaignRepository()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val holder = newHolder(kingdomRepo, campaignRepo, scope)
            holder.initialize()
            assertIs<AppRoute.Army>(holder.state.value.route)

            holder.openCampaignOverview()
            assertIs<AppRoute.CampaignOverview>(holder.state.value.route)
            assertEquals(listOf(AppRoute.Army), holder.state.value.backStack)

            holder.startCampaign()
            assertIs<AppRoute.CampaignBoard>(holder.state.value.route)
            val started = holder.state.value.campaign
            assertNotNull(started)
            assertEquals(CampaignChapter.CHAPTER_I, started.chapter)
            assertEquals(1L, started.revision)
            assertEquals(started, campaignRepo.loadCampaign())
            assertEquals(Side.WHITE, holder.state.value.campaignPosition?.sideToMove)

            holder.playCampaignMove(Move(Square.fromAlgebraic("d2"), Square.fromAlgebraic("d4")))
            val afterRound = holder.state.value.campaign
            assertNotNull(afterRound)
            assertEquals(2, afterRound.activeBattle?.moveHistory?.size)
            assertEquals(3L, afterRound.revision)
            assertFalse(holder.state.value.campaignAiThinking)
            assertEquals(afterRound, campaignRepo.loadCampaign())
            assertEquals(Side.WHITE, holder.state.value.campaignPosition?.sideToMove)

            // No se lanza otra respuesta rival en turno del jugador.
            holder.retryCampaignAiResponse()
            assertEquals(2, holder.state.value.campaign?.activeBattle?.moveHistory?.size)

            // Mover piezas negras desde la UI no altera la campaña.
            holder.playCampaignMove(Move(Square.fromAlgebraic("e7"), Square.fromAlgebraic("e5")))
            assertEquals(2, holder.state.value.campaign?.activeBattle?.moveHistory?.size)
            assertNotNull(holder.state.value.errorMessage)

            holder.toggleCampaignFlip()
            assertTrue(holder.state.value.campaign?.activeBattle?.boardFlipped == true)
            assertTrue(campaignRepo.loadCampaign()?.activeBattle?.boardFlipped == true)

            assertTrue(holder.navigateBack())
            assertIs<AppRoute.CampaignOverview>(holder.state.value.route)
            holder.continueCampaign()
            assertIs<AppRoute.CampaignBoard>(holder.state.value.route)
            assertEquals(afterRound.activeBattle?.moveHistory?.size, holder.state.value.campaign?.activeBattle?.moveHistory?.size)

            holder.resetKingdom()
            assertNull(holder.state.value.campaign)
            assertNull(campaignRepo.loadCampaign())
            assertIs<AppRoute.Foundation>(holder.state.value.route)
            Unit
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun cierreDuranteTurnoRivalReanudaCapituloConUnaSolaRespuesta() = runBlocking {
        val kingdomRepo = InMemoryKingdomRepository(kingdom)
        val campaignRepo = InMemoryCampaignRepository()
        val pendingAi = CompletableDeferred<CampaignAiResult?>()
        val firstScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val firstHolder = AppStateHolder(
                kingdomRepository = kingdomRepo,
                preferencesRepository = InMemoryPreferencesRepository(),
                scope = firstScope,
                clockMs = { 10L },
                matchRepository = InMemoryMatchRepository(),
                campaignRepository = campaignRepo,
                evaluateCampaignAi = { pendingAi.await() }
            )
            firstHolder.initialize()
            firstHolder.openCampaignOverview()
            firstHolder.startCampaign()
            firstHolder.playCampaignMove(Move(Square.fromAlgebraic("d2"), Square.fromAlgebraic("d4")))
            assertTrue(firstHolder.state.value.campaignAiThinking)

            val savedDuringRival = campaignRepo.loadCampaign()
            assertNotNull(savedDuringRival)
            assertEquals(1, savedDuringRival.activeBattle?.moveHistory?.size)
            assertEquals(2L, savedDuringRival.revision)
            assertEquals(Side.BLACK, CampaignEngine.position(savedDuringRival).sideToMove)
            assertEquals(1, firstHolder.state.value.campaign?.activeBattle?.moveHistory?.size)
        } finally {
            firstScope.cancel()
        }

        val secondScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val reopened = newHolder(kingdomRepo, campaignRepo, secondScope)
            reopened.initialize()
            assertIs<AppRoute.Army>(reopened.state.value.route)
            assertIs<PendingResume.Campaign>(reopened.state.value.pendingResume)
            assertFalse(reopened.state.value.campaignAiThinking)
            assertEquals(1, reopened.state.value.campaign?.activeBattle?.moveHistory?.size)
            assertEquals(1, campaignRepo.loadCampaign()?.activeBattle?.moveHistory?.size)
            assertEquals(Side.BLACK, reopened.state.value.campaignPosition?.sideToMove)

            reopened.confirmPendingResume()
            assertIs<AppRoute.CampaignBoard>(reopened.state.value.route)
            assertNull(reopened.state.value.pendingResume)
            assertEquals(listOf(AppRoute.Army, AppRoute.CampaignOverview), reopened.state.value.backStack)
            val resumed = reopened.state.value.campaign
            assertNotNull(resumed)
            assertEquals(2, resumed.activeBattle?.moveHistory?.size)
            assertEquals(3L, resumed.revision)
            assertFalse(reopened.state.value.campaignAiThinking)
            assertEquals(Side.WHITE, reopened.state.value.campaignPosition?.sideToMove)
            assertEquals(resumed, campaignRepo.loadCampaign())
        } finally {
            secondScope.cancel()
        }
    }

    @Test
    fun respuestaDeExpedicionAnteriorSeDescarta() = runBlocking {
        val kingdomRepo = InMemoryKingdomRepository(kingdom)
        val campaignRepo = InMemoryCampaignRepository()
        val pendingAi = CompletableDeferred<CampaignAiResult?>()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val holder = AppStateHolder(
                kingdomRepository = kingdomRepo,
                preferencesRepository = InMemoryPreferencesRepository(),
                scope = scope,
                clockMs = { 10L },
                matchRepository = InMemoryMatchRepository(),
                campaignRepository = campaignRepo,
                evaluateCampaignAi = { pendingAi.await() }
            )
            holder.initialize()
            holder.openCampaignOverview()
            holder.startCampaign()
            holder.playCampaignMove(Move(Square.fromAlgebraic("d2"), Square.fromAlgebraic("d4")))
            val oldCampaign = holder.state.value.campaign
            val oldPosition = holder.state.value.campaignPosition
            assertNotNull(oldCampaign)
            assertNotNull(oldPosition)
            assertEquals(2L, oldCampaign.revision)
            val staleMove = ChessRules.legalMoves(oldPosition).first()
            val staleResult = CampaignAiResult(
                matchId = oldCampaign.campaignId,
                revision = oldCampaign.revision,
                move = staleMove,
                profile = oldCampaign.chapter.aiProfile,
                depthReached = 1,
                nodesEvaluated = 1,
                elapsedMs = 0L
            )

            holder.startCampaign()
            val newCampaign = holder.state.value.campaign
            assertNotNull(newCampaign)
            assertTrue(newCampaign.campaignId != oldCampaign.campaignId)
            assertEquals(1L, newCampaign.revision)
            assertEquals(0, newCampaign.activeBattle?.moveHistory?.size)

            holder.applyCampaignAiResult(staleResult)
            val afterDiscard = holder.state.value.campaign
            assertEquals(newCampaign, afterDiscard)
            assertEquals(0, afterDiscard?.activeBattle?.moveHistory?.size)
            assertEquals(newCampaign, campaignRepo.loadCampaign())
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun capituloSuperadoAvanzaConSupervivientesYRepeticionRestauraLaEntrada() = runBlocking {
        val kingdomRepo = InMemoryKingdomRepository(kingdom)
        val fullRoster = CampaignRoster.fromKingdom(kingdom)
        val survivors = CampaignRoster(
            fullRoster.soldiers.map { soldier ->
                if (soldier.soldierId in setOf("king_e1", "queen_d1")) soldier else soldier.copy(alive = false)
            }
        )
        val battleI = MatchState(
            matchId = "near_clear",
            scenario = MatchScenario.QUEEN_WITHOUT_CROWN,
            variant = GameVariant.NO_ENEMY_KING,
            initialFen = "3q4/8/8/8/8/8/8/3QK3 w - - 0 1",
            initialWhiteIdsBySquare = mapOf("e1" to "king_e1", "d1" to "queen_d1"),
            initialBlackIdsBySquare = mapOf("d8" to "cap1_isolde")
        )
        val nearClear = CampaignState(
            campaignId = "campaign_flow_clear",
            chapter = CampaignChapter.CHAPTER_I,
            status = CampaignStatus.ACTIVE,
            roster = survivors,
            chapterStartRoster = fullRoster,
            activeBattle = battleI,
            revision = 5L
        )
        assertTrue(CampaignEngine.validateState(nearClear).isEmpty())

        val campaignRepo = InMemoryCampaignRepository(nearClear)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val holder = newHolder(kingdomRepo, campaignRepo, scope)
            holder.initialize()
            assertIs<AppRoute.Army>(holder.state.value.route)
            assertIs<PendingResume.Campaign>(holder.state.value.pendingResume)
            holder.confirmPendingResume()
            assertIs<AppRoute.CampaignBoard>(holder.state.value.route)

            holder.playCampaignMove(Move(Square.fromAlgebraic("d1"), Square.fromAlgebraic("d8")))
            val cleared = holder.state.value.campaign
            assertNotNull(cleared)
            assertEquals(CampaignBattleResolution.CHAPTER_CLEARED, cleared.resolution)
            assertTrue(CampaignChapter.CHAPTER_I in cleared.completedChapters)
            assertEquals(setOf("cap1_isolde"), cleared.prisoners)
            assertEquals(2, cleared.roster.aliveCount)

            holder.nextCampaignChapter()
            val next = holder.state.value.campaign
            assertNotNull(next)
            assertEquals(CampaignChapter.CHAPTER_II, next.chapter)
            assertNull(next.resolution)
            assertEquals(2, next.roster.aliveCount)
            assertEquals(setOf("cap1_isolde"), next.prisoners)
            assertTrue(CampaignEngine.validateState(next).isEmpty())
            assertEquals(Side.WHITE, holder.state.value.campaignPosition?.sideToMove)
            assertEquals(next, campaignRepo.loadCampaign())
            assertEquals(survivors, next.chapterStartRoster)
        } finally {
            scope.cancel()
        }

        // Repetición de capítulo: se restaura la plantilla de entrada y no se acumulan cautivos.
        val loneKing = CampaignRoster(
            fullRoster.soldiers.map { soldier ->
                if (soldier.soldierId == "king_e1") soldier else soldier.copy(alive = false)
            }
        )
        val stalemateBattle = MatchState(
            matchId = "stalemate_battle",
            scenario = MatchScenario.QUEEN_WITHOUT_CROWN,
            variant = GameVariant.NO_ENEMY_KING,
            initialFen = "8/7n/8/8/8/8/8/K7 w - - 0 1",
            initialWhiteIdsBySquare = mapOf("a1" to "king_e1"),
            initialBlackIdsBySquare = mapOf("h7" to "cap1_knight_g8")
        )
        val repeatState = CampaignState(
            campaignId = "campaign_flow_repeat",
            chapter = CampaignChapter.CHAPTER_I,
            status = CampaignStatus.ACTIVE,
            roster = loneKing,
            chapterStartRoster = fullRoster,
            prisoners = setOf("cap1_isolde"),
            chapterStartPrisoners = emptySet(),
            activeBattle = stalemateBattle,
            resolution = CampaignBattleResolution.REPEAT_CHAPTER,
            revision = 8L
        )
        assertTrue(CampaignEngine.validateState(repeatState).isEmpty())
        val repeatRepo = InMemoryCampaignRepository(repeatState)
        val repeatScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val holder = newHolder(kingdomRepo, repeatRepo, repeatScope)
            holder.initialize()
            assertIs<AppRoute.Army>(holder.state.value.route)
            assertIs<PendingResume.Campaign>(holder.state.value.pendingResume)
            holder.confirmPendingResume()
            assertIs<AppRoute.CampaignBoard>(holder.state.value.route)
            holder.retryCampaignChapter()
            val retried = holder.state.value.campaign
            assertNotNull(retried)
            assertNull(retried.resolution)
            assertEquals(fullRoster, retried.roster)
            assertEquals(16, retried.roster.aliveCount)
            assertTrue(retried.prisoners.isEmpty())
            assertTrue(CampaignEngine.validateState(retried).isEmpty())
            assertEquals(16, holder.state.value.campaignPosition?.board?.piecesOf(Side.WHITE)?.size)
            assertEquals(retried, repeatRepo.loadCampaign())
        } finally {
            repeatScope.cancel()
        }
    }

    @Test
    fun elegirNoConservaExpedicionYSePuedeContinuarDesdeCampana() = runBlocking {
        val campaign = CampaignEngine.startCampaign(kingdom, "no_continue_campaign").copy(revision = 2L)
        val campaignRepo = InMemoryCampaignRepository(campaign)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val holder = newHolder(InMemoryKingdomRepository(kingdom), campaignRepo, scope, evaluateAi = null)
            holder.initialize()
            assertIs<AppRoute.Army>(holder.state.value.route)
            assertIs<PendingResume.Campaign>(holder.state.value.pendingResume)
            assertFalse(holder.state.value.campaignAiThinking)

            holder.dismissPendingResume()
            assertIs<AppRoute.Army>(holder.state.value.route)
            assertNull(holder.state.value.pendingResume)
            assertEquals(campaign, holder.state.value.campaign)
            assertEquals(campaign, campaignRepo.loadCampaign())

            holder.openCampaignOverview()
            assertIs<AppRoute.CampaignOverview>(holder.state.value.route)
            holder.continueCampaign()
            assertIs<AppRoute.CampaignBoard>(holder.state.value.route)
            assertEquals(listOf(AppRoute.Army, AppRoute.CampaignOverview), holder.state.value.backStack)
            assertEquals(campaign, holder.state.value.campaign)
            assertEquals(campaign, campaignRepo.loadCampaign())
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun victoriaDeCapituloConSiguienteNivelSeAvanzaAutomaticamente() = runBlocking {
        val kingdomRepo = InMemoryKingdomRepository(kingdom)
        val fullRoster = CampaignRoster.fromKingdom(kingdom)
        val survivors = CampaignRoster(
            fullRoster.soldiers.map { soldier ->
                if (soldier.soldierId in setOf("king_e1", "queen_d1")) soldier else soldier.copy(alive = false)
            }
        )
        val battleI = MatchState(
            matchId = "auto_clear",
            scenario = MatchScenario.QUEEN_WITHOUT_CROWN,
            variant = GameVariant.NO_ENEMY_KING,
            initialFen = "3q4/8/8/8/8/8/8/3QK3 w - - 0 1",
            initialWhiteIdsBySquare = mapOf("e1" to "king_e1", "d1" to "queen_d1"),
            initialBlackIdsBySquare = mapOf("d8" to "cap1_isolde")
        )
        val nearClear = CampaignState(
            campaignId = "campaign_auto_clear",
            chapter = CampaignChapter.CHAPTER_I,
            status = CampaignStatus.ACTIVE,
            roster = survivors,
            chapterStartRoster = fullRoster,
            activeBattle = battleI,
            revision = 5L
        )
        val campaignRepo = InMemoryCampaignRepository(nearClear)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val holder = newHolder(
                kingdomRepo = kingdomRepo,
                campaignRepo = campaignRepo,
                scope = scope,
                evaluateAi = null,
                campaignAutoAdvanceDelayMs = 0L
            )
            holder.initialize()
            holder.confirmPendingResume()
            assertIs<AppRoute.CampaignBoard>(holder.state.value.route)

            holder.playCampaignMove(Move(Square.fromAlgebraic("d1"), Square.fromAlgebraic("d8")))
            val next = withTimeout(2_000L) {
                while (holder.state.value.campaign?.chapter != CampaignChapter.CHAPTER_II) {
                    delay(1L)
                }
                holder.state.value.campaign
            }
            assertNotNull(next)
            assertEquals(CampaignChapter.CHAPTER_II, next.chapter)
            assertNull(next.resolution)
            assertEquals(CampaignStatus.ACTIVE, next.status)
            assertEquals(7L, next.revision)
            assertEquals(setOf("cap1_isolde"), next.prisoners)
            assertEquals(2, next.roster.aliveCount)
            assertTrue(CampaignEngine.validateState(next).isEmpty())
            assertEquals(next, campaignRepo.loadCampaign())
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun capituloSuperadoGuardadoNoAvanzaHastaConfirmarContinuar() = runBlocking {
        val kingdomRepo = InMemoryKingdomRepository(kingdom)
        val fullRoster = CampaignRoster.fromKingdom(kingdom)
        val survivors = CampaignRoster(
            fullRoster.soldiers.map { soldier ->
                if (soldier.soldierId in setOf("king_e1", "queen_d1")) soldier else soldier.copy(alive = false)
            }
        )
        val nearClear = CampaignState(
            campaignId = "campaign_saved_clear",
            chapter = CampaignChapter.CHAPTER_I,
            status = CampaignStatus.ACTIVE,
            roster = survivors,
            chapterStartRoster = fullRoster,
            activeBattle = MatchState(
                matchId = "saved_clear",
                scenario = MatchScenario.QUEEN_WITHOUT_CROWN,
                variant = GameVariant.NO_ENEMY_KING,
                initialFen = "3q4/8/8/8/8/8/8/3QK3 w - - 0 1",
                initialWhiteIdsBySquare = mapOf("e1" to "king_e1", "d1" to "queen_d1"),
                initialBlackIdsBySquare = mapOf("d8" to "cap1_isolde")
            ),
            revision = 5L
        )
        val cleared = CampaignEngine.applyLegalMove(
            nearClear,
            CampaignEngine.position(nearClear),
            Move(Square.fromAlgebraic("d1"), Square.fromAlgebraic("d8"))
        )
        assertEquals(CampaignBattleResolution.CHAPTER_CLEARED, cleared.resolution)
        val campaignRepo = InMemoryCampaignRepository(cleared)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val holder = newHolder(
                kingdomRepo = kingdomRepo,
                campaignRepo = campaignRepo,
                scope = scope,
                evaluateAi = null,
                campaignAutoAdvanceDelayMs = 0L
            )
            holder.initialize()
            assertIs<AppRoute.Army>(holder.state.value.route)
            assertIs<PendingResume.Campaign>(holder.state.value.pendingResume)
            delay(50L)
            assertEquals(AppRoute.Army, holder.state.value.route)
            assertEquals(cleared, holder.state.value.campaign)
            assertEquals(cleared, campaignRepo.loadCampaign())

            holder.confirmPendingResume()
            assertIs<AppRoute.CampaignBoard>(holder.state.value.route)
            val next = withTimeout(2_000L) {
                while (holder.state.value.campaign?.chapter != CampaignChapter.CHAPTER_II) {
                    delay(1L)
                }
                holder.state.value.campaign
            }
            assertNotNull(next)
            assertEquals(cleared.revision + 1L, next.revision)
            assertNull(next.resolution)
            assertEquals(next, campaignRepo.loadCampaign())
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun shouldAutoAdvanceCampaignSoloTrasVictoriaConSiguienteNivel() {
        assertTrue(shouldAutoAdvanceCampaign(CampaignBattleResolution.CHAPTER_CLEARED, CampaignChapter.CHAPTER_I))
        assertTrue(shouldAutoAdvanceCampaign(CampaignBattleResolution.CHAPTER_CLEARED, CampaignChapter.CHAPTER_II))
        assertTrue(shouldAutoAdvanceCampaign(CampaignBattleResolution.CHAPTER_CLEARED, CampaignChapter.CHAPTER_III))
        assertFalse(shouldAutoAdvanceCampaign(CampaignBattleResolution.CHAPTER_CLEARED, CampaignChapter.CHAPTER_IV))
        assertFalse(shouldAutoAdvanceCampaign(CampaignBattleResolution.EXPEDITION_COMPLETED, CampaignChapter.CHAPTER_IV))
        assertFalse(shouldAutoAdvanceCampaign(CampaignBattleResolution.REPEAT_CHAPTER, CampaignChapter.CHAPTER_I))
        assertFalse(shouldAutoAdvanceCampaign(null, CampaignChapter.CHAPTER_I))
    }

    private fun newHolder(
        kingdomRepo: InMemoryKingdomRepository,
        campaignRepo: InMemoryCampaignRepository,
        scope: CoroutineScope,
        evaluateAi: (suspend (CampaignAiRequest) -> CampaignAiResult?)? = { request -> immediateAi(request) },
        campaignAutoAdvanceDelayMs: Long = 1_200L
    ) = AppStateHolder(
        kingdomRepository = kingdomRepo,
        preferencesRepository = InMemoryPreferencesRepository(),
        scope = scope,
        clockMs = { 10L },
        matchRepository = InMemoryMatchRepository(),
        campaignRepository = campaignRepo,
        evaluateCampaignAi = evaluateAi ?: { error("No debe lanzarse la IA al abrir ni al elegir No.") },
        campaignAutoAdvanceDelayMs = campaignAutoAdvanceDelayMs
    )

    private fun immediateAi(request: CampaignAiRequest): CampaignAiResult? {
        val legal = ChessRules.legalMoves(request.position)
        if (legal.isEmpty()) return null
        return CampaignAiResult(
            matchId = request.matchId,
            revision = request.revision,
            move = legal.first(),
            profile = request.chapter.aiProfile,
            depthReached = 1,
            nodesEvaluated = legal.size,
            elapsedMs = 0L
        )
    }
}
