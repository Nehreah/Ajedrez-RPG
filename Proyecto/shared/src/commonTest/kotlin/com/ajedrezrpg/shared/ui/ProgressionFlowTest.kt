package com.ajedrezrpg.shared.ui

import com.ajedrezrpg.shared.data.InMemoryCampaignRepository
import com.ajedrezrpg.shared.data.InMemoryKingdomRepository
import com.ajedrezrpg.shared.data.InMemoryMatchRepository
import com.ajedrezrpg.shared.data.InMemoryPreferencesRepository
import com.ajedrezrpg.shared.data.InMemoryProgressionRepository
import com.ajedrezrpg.shared.data.ProgressionCodec
import com.ajedrezrpg.shared.domain.army.ArmyFactory
import com.ajedrezrpg.shared.domain.army.SoldierOrder
import com.ajedrezrpg.shared.domain.campaign.CampaignBattleResolution
import com.ajedrezrpg.shared.domain.campaign.CampaignEngine
import com.ajedrezrpg.shared.domain.campaign.CampaignStatus
import com.ajedrezrpg.shared.domain.chess.AiEvaluationResult
import com.ajedrezrpg.shared.domain.chess.ChessRules
import com.ajedrezrpg.shared.domain.chess.GameVariant
import com.ajedrezrpg.shared.domain.chess.MatchScenario
import com.ajedrezrpg.shared.domain.chess.MatchState
import com.ajedrezrpg.shared.domain.chess.Move
import com.ajedrezrpg.shared.domain.chess.Square
import com.ajedrezrpg.shared.domain.progression.ProgressionCatalog
import com.ajedrezrpg.shared.domain.progression.ProgressionEngine
import com.ajedrezrpg.shared.domain.progression.ResourceAmount
import com.ajedrezrpg.shared.domain.progression.SoldierSpecialization
import com.ajedrezrpg.shared.domain.progression.TitleId
import com.ajedrezrpg.shared.domain.progression.TrainingCatalog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ProgressionFlowTest {

    private val kingdom = ArmyFactory.createKingdom("Nébrya", SoldierOrder.ONICE, foundedAtEpochMs = 1L)

    @Test
    fun saldoCeroEntrenaGratisPreparaYIniciaNuevaExpedicion() = runBlocking {
        val zeroCatalog = ProgressionCatalog(
            defeatReward = ResourceAmount(),
            withdrawalReward = ResourceAmount(),
            chapterClearReward = ResourceAmount(),
            trainingReward = ResourceAmount(gold = 3, supplies = 1, knowledge = 1)
        )
        val defeated = CampaignEngine.startCampaign(kingdom, "defeat_zero").copy(
            status = CampaignStatus.DEFEAT,
            resolution = CampaignBattleResolution.EXPEDITION_DEFEATED,
            activeBattle = null,
            revision = 2L
        )
        val kingdomRepo = InMemoryKingdomRepository(kingdom)
        val campaignRepo = InMemoryCampaignRepository(defeated)
        val progressionRepo = InMemoryProgressionRepository()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val holder = newHolder(
                kingdomRepo = kingdomRepo,
                campaignRepo = campaignRepo,
                progressionRepo = progressionRepo,
                scope = scope,
                catalog = zeroCatalog
            )
            holder.initialize()
            assertIs<AppRoute.Army>(holder.state.value.route)
            val loaded = holder.state.value.progression
            assertNotNull(loaded)
            assertEquals(ResourceAmount(), loaded.resources)
            assertFalse(loaded.companyPrepared)

            holder.prepareCampaignCompany()
            assertNotNull(holder.state.value.errorMessage)
            assertFalse(holder.state.value.progression!!.companyPrepared)

            holder.startCampaign()
            assertNotNull(holder.state.value.errorMessage)
            assertEquals("defeat_zero", holder.state.value.campaign?.campaignId)

            holder.openBarracks()
            assertIs<AppRoute.Barracks>(holder.state.value.route)
            val problem = TrainingCatalog.byId("training_coronation")!!
            holder.openTraining(problem.id)
            assertIs<AppRoute.Training>(holder.state.value.route)
            holder.solveTrainingProblem(problem.id, problem.solutionMove())
            assertNull(holder.state.value.errorMessage)
            assertEquals(
                ResourceAmount(gold = 3, supplies = 1, knowledge = 1),
                holder.state.value.progression!!.resources
            )
            assertTrue("training_coronation" in holder.state.value.progression!!.completedTrainingProblemIds)

            holder.prepareCampaignCompany()
            assertNull(holder.state.value.errorMessage)
            assertTrue(holder.state.value.progression!!.companyPrepared)
            assertEquals(ResourceAmount(gold = 3, supplies = 0, knowledge = 1), holder.state.value.progression!!.resources)

            holder.startCampaign()
            assertNull(holder.state.value.errorMessage)
            assertIs<AppRoute.CampaignBoard>(holder.state.value.route)
            val newCampaign = holder.state.value.campaign
            assertNotNull(newCampaign)
            assertEquals(CampaignStatus.ACTIVE, newCampaign.status)
            assertEquals(16, newCampaign.roster.aliveCount)
            assertEquals(1L, newCampaign.revision)
            assertTrue(newCampaign.campaignId != defeated.campaignId)

            // Durante la expedición activa no se gastan recursos ni se compra nada.
            val before = holder.state.value.progression!!
            val activeKingdom = holder.state.value.kingdom!!
            holder.recruitSuccessor("pawn_e2")
            assertNotNull(holder.state.value.errorMessage)
            assertEquals(before, holder.state.value.progression)
            assertEquals(activeKingdom, holder.state.value.kingdom)
            holder.purchaseSpecialization("pawn_e2", SoldierSpecialization.VANGUARD)
            assertNotNull(holder.state.value.errorMessage)
            assertEquals(before, holder.state.value.progression)

            holder.resetKingdom()
            assertNull(holder.state.value.progression)
            assertNull(progressionRepo.loadProgression())
            Unit
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun cambiarTitularPorReclutaConservaBiografiaTrasReabrirYRecuperaVeterano() = runBlocking {
        val kingdomRepo = InMemoryKingdomRepository(kingdom)
        val campaignRepo = InMemoryCampaignRepository()
        val matchRepo = InMemoryMatchRepository()
        val progressionRepo = InMemoryProgressionRepository()
        val problem = TrainingCatalog.byId("training_coronation")!!
        val originalPawn = kingdom.soldierById("pawn_e2")!!

        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val holder = newHolder(
                kingdomRepo = kingdomRepo,
                campaignRepo = campaignRepo,
                progressionRepo = progressionRepo,
                scope = scope
            )
            holder.initialize()
            val founder = holder.state.value.progression
            assertNotNull(founder)
            assertNotNull(founder.titleAward(TitleId.FOUNDER))
            assertTrue(progressionRepo.loadProgression() != null)

            // Dos entrenamientos gratuitos dan oro y provisiones para reclutar.
            holder.openBarracks()
            holder.openTraining(problem.id)
            holder.solveTrainingProblem(problem.id, problem.solutionMove())
            holder.solveTrainingProblem(problem.id, problem.solutionMove())
            assertNull(holder.state.value.errorMessage)

            holder.recruitSuccessor(originalPawn.id)
            assertNull(holder.state.value.errorMessage)
            val afterRecruit = holder.state.value.kingdom
            assertNotNull(afterRecruit)
            val successor = afterRecruit.soldierById("recruit_1_e2")
            assertNotNull(successor)
            assertEquals("e2", successor.startingSquare)
            assertEquals(16, afterRecruit.soldiers.size)
            assertEquals(16, afterRecruit.soldiers.map { it.id }.toSet().size)
            assertNull(afterRecruit.soldierById(originalPawn.id))
            val archived = holder.state.value.progression!!.historicalProfiles
                .firstOrNull { it.id == originalPawn.id }
            assertNotNull(archived)
            assertEquals(originalPawn.name, archived.name)
            assertEquals(originalPawn.bioNote, archived.bioNote)
            assertEquals(successor.id, holder.state.value.selectedArmySoldierId)
            assertEquals(afterRecruit, kingdomRepo.loadKingdom())
            val savedProgress = progressionRepo.loadProgression()
            assertNotNull(savedProgress)
            assertTrue(savedProgress.historicalProfiles.any { it.id == originalPawn.id })
            assertEquals(savedProgress, ProgressionCodec.decode(ProgressionCodec.encode(savedProgress)))
        } finally {
            scope.cancel()
        }

        // Reapertura: la biografía anterior y el sucesor con ID nuevo siguen ahí.
        val reopenedScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val reopened = newHolder(
                kingdomRepo = kingdomRepo,
                campaignRepo = campaignRepo,
                progressionRepo = progressionRepo,
                scope = reopenedScope
            )
            reopened.initialize()
            assertIs<AppRoute.Army>(reopened.state.value.route)
            val active = reopened.state.value.kingdom!!
            assertNotNull(active.soldierById("recruit_1_e2"))
            assertNull(active.soldierById(originalPawn.id))
            val historical = reopened.state.value.progression!!.historicalProfiles
            assertEquals(originalPawn.bioNote, historical.first { it.id == originalPawn.id }.bioNote)
            assertNotNull(reopened.state.value.progression!!.titleAward(TitleId.FOUNDER))

            reopened.openBarracks()
            reopened.reinstateVeteran(originalPawn.id, "recruit_1_e2")
            assertNull(reopened.state.value.errorMessage)
            val restored = reopened.state.value.kingdom!!
            assertNotNull(restored.soldierById(originalPawn.id))
            assertEquals(
                originalPawn.bioNote,
                restored.soldierById(originalPawn.id)!!.bioNote
            )
            assertNull(restored.soldierById("recruit_1_e2"))
            val restoredHistory = reopened.state.value.progression!!.historicalProfiles
            assertTrue(restoredHistory.any { it.id == "recruit_1_e2" })
            assertFalse(restoredHistory.any { it.id == originalPawn.id })
            assertEquals(16, restored.soldiers.size)
            assertTrue(ArmyFactory.validateRoster(restored.soldiers).isEmpty())
            Unit
        } finally {
            reopenedScope.cancel()
        }
    }

    @Test
    fun tituloDeDueloSeDesbloqueaYReproducirloNoDaRecursosNiVentajas() = runBlocking {
        val match = MatchState(
            matchId = "title_duel_flow",
            scenario = MatchScenario.CLASSIC_LOCAL,
            variant = GameVariant.CLASSIC,
            initialFen = "3q3k/8/8/8/8/8/8/3QK3 w - - 0 1",
            initialWhiteIdsBySquare = mapOf("d1" to "queen_d1", "e1" to "king_e1"),
            initialBlackIdsBySquare = mapOf("d8" to "enemy_queen_d8", "h8" to "enemy_king_h8"),
            revision = 0L
        )
        val kingdomRepo = InMemoryKingdomRepository(kingdom)
        val progressionRepo = InMemoryProgressionRepository()
        val matchRepo = InMemoryMatchRepository(match)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val holder = newHolder(
                kingdomRepo = kingdomRepo,
                campaignRepo = InMemoryCampaignRepository(),
                progressionRepo = progressionRepo,
                scope = scope,
                matchRepo = matchRepo,
                evaluateAi = { request ->
                    val legal = ChessRules.legalMoves(request.position)
                    if (legal.isEmpty()) {
                        null
                    } else {
                        AiEvaluationResult(
                            matchId = request.matchId,
                            revision = request.revision,
                            move = legal.first()
                        )
                    }
                }
            )
            holder.initialize()
            assertIs<AppRoute.Army>(holder.state.value.route)
            assertIs<PendingResume.Match>(holder.state.value.pendingResume)
            holder.confirmPendingResume()
            assertIs<AppRoute.MatchBoard>(holder.state.value.route)
            val resourcesBefore = holder.state.value.progression!!.resources
            assertEquals(0, resourcesBefore.total)

            holder.playPlayerMove(Move(Square.fromAlgebraic("d1"), Square.fromAlgebraic("d8")))
            assertNull(holder.state.value.errorMessage)
            val afterCapture = holder.state.value.progression!!
            val award = afterCapture.titleAward(TitleId.GIANT_SLAYER)
            assertNotNull(award)
            assertEquals("Rival de práctica", award.rival)
            assertEquals(1, award.turn)
            assertEquals(listOf("d1d8"), award.replayMoves)
            assertEquals(resourcesBefore, afterCapture.resources)
            assertEquals(0, afterCapture.resources.total)
            val saved = progressionRepo.loadProgression()
            assertNotNull(saved)
            assertEquals(afterCapture, saved)

            holder.openBarracks()
            assertIs<AppRoute.Barracks>(holder.state.value.route)
            holder.reproduceTitle(TitleId.GIANT_SLAYER)
            val reproduction = holder.state.value.reproduction
            assertNotNull(reproduction)
            assertTrue(reproduction.verified)
            assertTrue(reproduction.description.contains("No se concedieron recursos"))
            assertEquals(afterCapture, holder.state.value.progression)
            assertEquals(ResourceAmount(), holder.state.value.progression!!.resources)
            assertEquals(2, holder.state.value.progression!!.titles.size)
            assertEquals(afterCapture, progressionRepo.loadProgression())
            Unit
        } finally {
            scope.cancel()
        }
    }

    private fun newHolder(
        kingdomRepo: InMemoryKingdomRepository,
        campaignRepo: InMemoryCampaignRepository,
        progressionRepo: InMemoryProgressionRepository,
        scope: CoroutineScope,
        catalog: ProgressionCatalog = ProgressionCatalog(),
        matchRepo: InMemoryMatchRepository = InMemoryMatchRepository(),
        evaluateAi: suspend (com.ajedrezrpg.shared.domain.chess.AiEvaluationRequest) -> com.ajedrezrpg.shared.domain.chess.AiEvaluationResult? =
            { null }
    ) = AppStateHolder(
        kingdomRepository = kingdomRepo,
        preferencesRepository = InMemoryPreferencesRepository(),
        scope = scope,
        clockMs = { 10L },
        matchRepository = matchRepo,
        evaluateAi = evaluateAi,
        campaignRepository = campaignRepo,
        evaluateCampaignAi = { null },
        progressionRepository = progressionRepo,
        progressionCatalog = catalog
    )
}
