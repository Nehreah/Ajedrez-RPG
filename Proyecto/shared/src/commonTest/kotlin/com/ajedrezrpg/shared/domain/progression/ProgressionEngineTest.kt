package com.ajedrezrpg.shared.domain.progression

import com.ajedrezrpg.shared.domain.army.ArmyFactory
import com.ajedrezrpg.shared.domain.army.SoldierClass
import com.ajedrezrpg.shared.domain.army.SoldierOrder
import com.ajedrezrpg.shared.domain.campaign.CampaignBattleResolution
import com.ajedrezrpg.shared.domain.campaign.CampaignChapter
import com.ajedrezrpg.shared.domain.campaign.CampaignEngine
import com.ajedrezrpg.shared.domain.campaign.CampaignStatus
import com.ajedrezrpg.shared.domain.chess.GameVariant
import com.ajedrezrpg.shared.domain.chess.MatchScenario
import com.ajedrezrpg.shared.domain.chess.MatchState
import com.ajedrezrpg.shared.domain.chess.PieceKind
import com.ajedrezrpg.shared.domain.chess.RecordedMove
import com.ajedrezrpg.shared.domain.chess.Square
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ProgressionEngineTest {

    private val kingdom = ArmyFactory.createKingdom(
        name = "Nébrya",
        order = SoldierOrder.ONICE,
        foundedAtEpochMs = 1L
    )
    private val catalog = ProgressionCatalog()

    @Test
    fun fundacionDesbloqueaFundadorYGuardaEventoVerificable() {
        val progression = ProgressionEngine.initialProgression(kingdom, catalog)
        assertTrue(ProgressionEngine.validateProgression(progression).isEmpty())
        assertEquals(0, progression.resources.total)
        assertTrue(progression.companyPrepared)
        val founder = progression.titleAward(TitleId.FOUNDER)
        assertNotNull(founder)
        assertEquals("founder:${kingdom.id}", founder.eventId)
        assertEquals("—", founder.rival)
        assertEquals(0, founder.turn)
        assertTrue(founder.replayMoves.isEmpty())
        assertTrue(founder.chronicleText.contains(kingdom.name))
        assertTrue(founder.chronicleText.contains(kingdom.order.displayName))
        val reproduction = ProgressionEngine.reproduceCapture(progression, TitleId.FOUNDER)
        assertTrue(reproduction.verified)
        assertEquals(progression, progression)
    }

    @Test
    fun entrenamientoCubreCoronacionTenedorClavadaYMateYSinCoste() {
        assertEquals(
            TrainingKind.entries.toSet(),
            TrainingCatalog.problems.map { it.kind }.toSet()
        )
        var progression = ProgressionEngine.initialProgression(kingdom, catalog)

        TrainingCatalog.problems.forEach { problem ->
            val solved = ProgressionEngine.solveTraining(
                progression = progression,
                problemId = problem.id,
                move = problem.solutionMove(),
                catalog = catalog
            ).value
            assertNotNull(solved)
            assertEquals(problem, solved.problem)
            assertEquals(catalog.trainingReward, solved.reward)
            assertEquals(progression.resources + catalog.trainingReward, solved.progression.resources)
            assertTrue(problem.id in solved.progression.completedTrainingProblemIds)
            progression = solved.progression
        }

        val beforeRepeat = progression
        val repeated = ProgressionEngine.solveTraining(
            progression = progression,
            problemId = "training_coronation",
            move = TrainingCatalog.byId("training_coronation")!!.solutionMove(),
            catalog = catalog
        ).value
        assertNotNull(repeated)
        assertEquals(beforeRepeat.resources + catalog.trainingReward, repeated.progression.resources)
        assertEquals(beforeRepeat.completedTrainingProblemIds, repeated.progression.completedTrainingProblemIds)

        val wrongButLegal = ProgressionEngine.solveTraining(
            progression = progression,
            problemId = "training_coronation",
            move = com.ajedrezrpg.shared.domain.chess.Move(
                from = Square.fromAlgebraic("a7"),
                to = Square.fromAlgebraic("a8"),
                promotion = PieceKind.KNIGHT
            ),
            catalog = catalog
        )
        assertNull(wrongButLegal.value)
        assertNotNull(wrongButLegal.error)
        assertTrue(ProgressionEngine.validateProgression(progression).isEmpty())
        println("Firma de entrenamiento: ${progression.completedTrainingProblemIds.size} problemas resueltos.")
    }

    @Test
    fun reclutaSucesorConservaBiografiaOriginalYVeteranoVuelveConSuId() {
        val initial = ProgressionEngine.initialProgression(kingdom, catalog)
            .copy(resources = ResourceAmount(gold = 18, supplies = 5, knowledge = 4))
        val oldPawn = kingdom.soldierById("pawn_e2")
        assertNotNull(oldPawn)

        val first = ProgressionEngine.recruitSuccessor(
            kingdom = kingdom,
            progression = initial,
            slotSoldierId = oldPawn.id,
            campaign = null,
            catalog = catalog
        ).value
        assertNotNull(first)
        assertFalse(first.isVeteranReturn)
        assertNotEquals(oldPawn.id, first.addedSoldier.id)
        assertEquals("e2", first.addedSoldier.startingSquare)
        assertEquals(SoldierClass.PAWN, first.addedSoldier.baseClass)
        assertEquals(initial.resources.minusOrNull(catalog.recruitCost)!!, first.progression.resources)
        assertEquals(2, first.progression.nextRecruitNumber)
        assertTrue(first.progression.historicalProfiles.any { it.id == oldPawn.id })
        val archived = first.progression.historicalProfiles.first { it.id == oldPawn.id }
        assertEquals(oldPawn.name, archived.name)
        assertEquals(oldPawn.bioNote, archived.bioNote)
        assertEquals(oldPawn.traits, archived.traits)
        assertNull(first.kingdom.soldierById(oldPawn.id))
        assertNotNull(first.kingdom.soldierById(first.addedSoldier.id))
        assertTrue(ArmyFactory.validateRoster(first.kingdom.soldiers).isEmpty())
        assertTrue(ProgressionEngine.validateProgression(first.progression).isEmpty())

        // Reclutamiento repetido en la misma casilla: nunca duplica IDs ni sobrescribe biografías.
        val second = ProgressionEngine.recruitSuccessor(
            kingdom = first.kingdom,
            progression = first.progression,
            slotSoldierId = first.addedSoldier.id,
            campaign = null,
            catalog = catalog
        ).value
        assertNotNull(second)
        assertNotEquals(first.addedSoldier.id, second.addedSoldier.id)
        assertNotEquals(oldPawn.id, second.addedSoldier.id)
        assertEquals(2, second.progression.historicalProfiles.map { it.id }.distinct().size)
        assertTrue(second.progression.historicalProfiles.any { it.id == first.addedSoldier.id })
        assertTrue(second.progression.historicalProfiles.any { it.id == oldPawn.id })
        assertTrue(ProgressionEngine.validateProgression(second.progression).isEmpty())
        assertTrue(ArmyFactory.validateRoster(second.kingdom.soldiers).isEmpty())

        // Un veterano vuelve con su ID y biografía originales; el sucesor pasa a memoria.
        val retired = ProgressionEngine.reinstateVeteran(
            kingdom = second.kingdom,
            progression = second.progression,
            historicalSoldierId = oldPawn.id,
            slotSoldierId = second.addedSoldier.id,
            campaign = null
        ).value
        assertNotNull(retired)
        assertTrue(retired.isVeteranReturn)
        assertEquals(oldPawn.id, retired.addedSoldier.id)
        assertEquals(oldPawn.bioNote, retired.addedSoldier.bioNote)
        assertEquals(second.addedSoldier.id, retired.archivedSoldier.id)
        assertEquals(second.progression.resources, retired.progression.resources)
        assertTrue(retired.progression.historicalProfiles.any { it.id == second.addedSoldier.id })
        assertFalse(retired.progression.historicalProfiles.any { it.id == oldPawn.id })
        assertTrue(ArmyFactory.validateRoster(retired.kingdom.soldiers).isEmpty())

        val incompatible = ProgressionEngine.reinstateVeteran(
            kingdom = retired.kingdom,
            progression = retired.progression,
            historicalSoldierId = second.addedSoldier.id,
            slotSoldierId = "king_e1",
            campaign = null
        )
        assertNull(incompatible.value)
        assertNotNull(incompatible.error)
    }

    @Test
    fun gastoBloqueadoDuranteCampanaYConSaldoInsuficiente() {
        val active = CampaignEngine.startCampaign(kingdom, "active_campaign")
        val rich = ProgressionEngine.initialProgression(kingdom, catalog)
            .copy(resources = ResourceAmount(gold = 20, supplies = 5, knowledge = 5))
        val recruit = ProgressionEngine.recruitSuccessor(kingdom, rich, "pawn_e2", active, catalog)
        assertNull(recruit.value)
        assertNotNull(recruit.error)
        val prepare = ProgressionEngine.prepareCompany(rich.copy(companyPrepared = false), active, catalog)
        assertNull(prepare.value)
        assertNotNull(prepare.error)
        val spec = ProgressionEngine.purchaseSpecialization(
            rich,
            "pawn_e2",
            SoldierSpecialization.VANGUARD,
            active,
            catalog
        )
        assertNull(spec.value)
        assertNotNull(spec.error)

        val poor = ProgressionEngine.initialProgression(kingdom, catalog)
        val noGold = ProgressionEngine.recruitSuccessor(kingdom, poor, "pawn_e2", null, catalog)
        assertNull(noGold.value)
        assertNotNull(noGold.error)
        val noSupplies = ProgressionEngine.prepareCompany(poor.copy(companyPrepared = false), null, catalog)
        assertNull(noSupplies.value)
        assertNotNull(noSupplies.error)
        val noKnowledge = ProgressionEngine.purchaseSpecialization(
            poor,
            "pawn_e2",
            SoldierSpecialization.TACTICIAN,
            null,
            catalog
        )
        assertNull(noKnowledge.value)
        assertNotNull(noKnowledge.error)
    }

    @Test
    fun saldoCeroTieneViaGratuitaParaPrepararYReclutarSinEsperas() {
        var progression = ProgressionEngine.initialProgression(kingdom, catalog)
            .copy(resources = ResourceAmount(), companyPrepared = false)
        assertNull(ProgressionEngine.prepareCompany(progression, null, catalog).value)

        var solvedCount = 0
        while (!progression.resources.canAfford(catalog.companyPreparationCost)) {
            val solved = ProgressionEngine.solveTraining(
                progression,
                "training_mate",
                TrainingCatalog.byId("training_mate")!!.solutionMove(),
                catalog
            ).value
            assertNotNull(solved)
            progression = solved.progression
            solvedCount++
            assertTrue(solvedCount < 20)
        }
        val prepared = ProgressionEngine.prepareCompany(progression, null, catalog).value
        assertNotNull(prepared)
        progression = prepared
        assertTrue(progression.companyPrepared)
        assertTrue(progression.resources.gold >= 0)
        assertTrue(progression.resources.supplies >= 0)
        assertTrue(progression.resources.knowledge >= 0)

        while (!progression.resources.canAfford(catalog.recruitCost)) {
            val solved = ProgressionEngine.solveTraining(
                progression,
                "training_fork",
                TrainingCatalog.byId("training_fork")!!.solutionMove(),
                catalog
            ).value
            assertNotNull(solved)
            progression = solved.progression
        }
        val recruited = ProgressionEngine.recruitSuccessor(kingdom, progression, "pawn_a2", null, catalog).value
        assertNotNull(recruited)
        assertTrue(ArmyFactory.validateRoster(recruited.kingdom.soldiers).isEmpty())
        assertTrue(recruited.progression.resources.gold >= 0)
        assertTrue(recruited.progression.resources.supplies >= 0)
        assertTrue(solvedCount > 0)
    }

    @Test
    fun catalogoEditableAplicaLosCostesYPremiosConfigurados() {
        val custom = ProgressionCatalog(
            recruitCost = ResourceAmount(gold = 1, supplies = 1),
            companyPreparationCost = ResourceAmount(supplies = 2),
            specializationCost = ResourceAmount(knowledge = 2),
            trainingReward = ResourceAmount(gold = 2, supplies = 2, knowledge = 2),
            chapterClearReward = ResourceAmount(gold = 1),
            victoryReward = ResourceAmount(gold = 4, supplies = 1, knowledge = 1),
            defeatReward = ResourceAmount(gold = 1, supplies = 1, knowledge = 1),
            withdrawalReward = ResourceAmount(gold = 1)
        )
        var progression = ProgressionEngine.initialProgression(kingdom, custom)
        val solved = ProgressionEngine.solveTraining(
            progression,
            "training_pin",
            TrainingCatalog.byId("training_pin")!!.solutionMove(),
            custom
        ).value
        assertNotNull(solved)
        progression = solved.progression
        assertEquals(ResourceAmount(gold = 2, supplies = 2, knowledge = 2), progression.resources)

        val spec = ProgressionEngine.purchaseSpecialization(
            progression,
            "pawn_e2",
            SoldierSpecialization.TACTICIAN,
            null,
            custom
        ).value
        assertNotNull(spec)
        assertEquals(ResourceAmount(gold = 2, supplies = 2, knowledge = 0), spec.resources)
        assertEquals(SoldierSpecialization.TACTICIAN, spec.specializationFor("pawn_e2"))
        val repeated = ProgressionEngine.purchaseSpecialization(
            spec,
            "pawn_e2",
            SoldierSpecialization.TACTICIAN,
            null,
            custom
        ).value
        assertNotNull(repeated)
        assertEquals(spec.resources, repeated.resources)

        val recruited = ProgressionEngine.recruitSuccessor(kingdom, spec, "pawn_e2", null, custom).value
        assertNotNull(recruited)
        assertEquals(ResourceAmount(gold = 1, supplies = 1, knowledge = 0), recruited.progression.resources)
        val trainedAgain = ProgressionEngine.solveTraining(
            recruited.progression,
            "training_fork",
            TrainingCatalog.byId("training_fork")!!.solutionMove(),
            custom
        ).value
        assertNotNull(trainedAgain)
        assertEquals(ResourceAmount(gold = 3, supplies = 3, knowledge = 2), trainedAgain.progression.resources)
        val prepared = ProgressionEngine.prepareCompany(
            trainedAgain.progression.copy(companyPrepared = false),
            null,
            custom
        ).value
        assertNotNull(prepared)
        assertEquals(ResourceAmount(gold = 3, supplies = 1, knowledge = 2), prepared.resources)

        val victoryCampaign = CampaignEngine.startCampaign(kingdom, "victory_custom").copy(
            status = CampaignStatus.VICTORY,
            resolution = CampaignBattleResolution.EXPEDITION_COMPLETED,
            completedChapters = setOf(CampaignChapter.CHAPTER_I),
            activeBattle = null
        )
        val victory = ProgressionEngine.reconcileCampaign(prepared, victoryCampaign, kingdom, custom).value
        assertNotNull(victory)
        assertEquals(
            ResourceAmount(gold = 3 + 1 + 4, supplies = 1 + 1, knowledge = 2 + 1),
            victory.progression.resources
        )
    }

    @Test
    fun diezDerrotasReaperturaYReclutamientoRepetidoSinSaldosNegativos() {
        var progression = ProgressionEngine.initialProgression(kingdom, catalog)
        var currentKingdom = kingdom
        val recruitedIds = mutableSetOf<String>()
        val archivedIds = mutableSetOf<String>()
        val solved = TrainingCatalog.byId("training_mate")!!.solutionMove()

        repeat(10) { cycle ->
            val campaign = CampaignEngine.startCampaign(kingdom, "defeat_${cycle + 1}").copy(
                status = CampaignStatus.DEFEAT,
                resolution = CampaignBattleResolution.EXPEDITION_DEFEATED,
                activeBattle = null,
                revision = 2L * (cycle + 1)
            )
            val firstOpen = ProgressionEngine.reconcileCampaign(progression, campaign, currentKingdom, catalog).value
            assertNotNull(firstOpen)
            assertEquals(catalog.defeatReward, firstOpen.rewardApplied)
            progression = firstOpen.progression
            assertFalse(progression.companyPrepared)
            assertTrue(progression.resources.gold >= 0)
            assertTrue(progression.resources.supplies >= 0)
            assertTrue(progression.resources.knowledge >= 0)

            // Reabrir el mismo resultado no vuelve a conceder premios.
            val reopened = ProgressionEngine.reconcileCampaign(progression, campaign, currentKingdom, catalog).value
            assertNotNull(reopened)
            assertEquals(0, reopened.rewardApplied.total)
            assertEquals(progression, reopened.progression)

            var safety = 0
            while (!progression.resources.canAfford(catalog.recruitCost)) {
                val trained = ProgressionEngine.solveTraining(
                    progression,
                    "training_coronation",
                    TrainingCatalog.byId("training_coronation")!!.solutionMove(),
                    catalog
                ).value
                assertNotNull(trained)
                progression = trained.progression
                safety++
                assertTrue(safety < 20, "No debe haber bloqueo en el ciclo $cycle")
            }
            val slotId = currentKingdom.soldiers
                .first { it.startingSquare == "a2" && it.baseClass == SoldierClass.PAWN }
                .id
            val recruit = ProgressionEngine.recruitSuccessor(
                kingdom = currentKingdom,
                progression = progression,
                slotSoldierId = slotId,
                campaign = null,
                catalog = catalog
            ).value
            assertNotNull(recruit)
            currentKingdom = recruit.kingdom
            progression = recruit.progression
            recruitedIds += recruit.addedSoldier.id
            archivedIds += recruit.archivedSoldier.id
            assertTrue(ProgressionEngine.validateProgression(progression).isEmpty())
            assertTrue(ArmyFactory.validateRoster(currentKingdom.soldiers).isEmpty())
            assertTrue(progression.resources.gold >= 0)
            assertTrue(progression.resources.supplies >= 0)

            var prepareSafety = 0
            while (!progression.resources.canAfford(catalog.companyPreparationCost)) {
                val trained = ProgressionEngine.solveTraining(
                    progression,
                    "training_pin",
                    TrainingCatalog.byId("training_pin")!!.solutionMove(),
                    catalog
                ).value
                assertNotNull(trained)
                progression = trained.progression
                prepareSafety++
                assertTrue(prepareSafety < 20)
            }
            val prepared = ProgressionEngine.prepareCompany(progression, null, catalog).value
            assertNotNull(prepared)
            progression = prepared
            assertTrue(progression.companyPrepared)
            assertTrue(progression.resources.supplies >= 0)
            // La preparación sobrevive a reabrir de nuevo la campaña anterior.
            val reopenedAfterPrepare = ProgressionEngine.reconcileCampaign(
                progression,
                campaign,
                currentKingdom,
                catalog
            ).value
            assertNotNull(reopenedAfterPrepare)
            assertEquals(progression, reopenedAfterPrepare.progression)
            progression = reopenedAfterPrepare.progression
            assertTrue(progression.companyPrepared)
        }

        assertEquals(10, recruitedIds.size)
        assertEquals(10, progression.nextRecruitNumber - 1)
        assertTrue(archivedIds.isNotEmpty())
        assertEquals(
            progression.historicalProfiles.size,
            progression.historicalProfiles.map { it.id }.distinct().size
        )
        assertTrue(ProgressionEngine.validateProgression(progression).isEmpty())
        assertTrue(ArmyFactory.validateRoster(currentKingdom.soldiers).isEmpty())
        println(
            "Simulación Fase 5: 10 derrotas, ${recruitedIds.size} reclutas únicos, " +
                "${progression.historicalProfiles.size} biografías archivadas, saldo final " +
                progression.resources.describe()
        )
    }

    @Test
    fun titulosVerificablesGuardanRivalTurnoRepeticionYReproduccionNoDaRecursos() {
        val base = ProgressionEngine.initialProgression(kingdom, catalog)
            .copy(resources = ResourceAmount(gold = 2, supplies = 1, knowledge = 1))
        val queen = kingdom.soldierById("queen_d1")
        assertNotNull(queen)
        val queenMatch = MatchState(
            matchId = "title_giant",
            scenario = MatchScenario.CLASSIC_LOCAL,
            variant = GameVariant.CLASSIC,
            initialFen = "3q3k/8/8/8/8/8/8/3QK3 w - - 0 1",
            initialWhiteIdsBySquare = mapOf("d1" to "queen_d1", "e1" to "king_e1"),
            initialBlackIdsBySquare = mapOf("d8" to "enemy_queen_d8", "h8" to "enemy_king_h8"),
            moveHistory = listOf(
                RecordedMove(
                    uci = "d1d8",
                    movedPieceId = "queen_d1",
                    capturedPieceId = "enemy_queen_d8"
                )
            ),
            revision = 1L,
            lastMoveUci = "d1d8"
        )
        val giantUpdate = ProgressionEngine.reconcileMatch(
            progression = base,
            match = queenMatch,
            rival = "Isolde",
            kingdom = kingdom
        ).value
        assertNotNull(giantUpdate)
        assertEquals(listOf(TitleId.GIANT_SLAYER), giantUpdate.unlockedTitles)
        assertEquals(base.resources, giantUpdate.progression.resources)
        assertEquals(0, giantUpdate.rewardApplied.total)
        val giantAward = giantUpdate.progression.titleAward(TitleId.GIANT_SLAYER)
        assertNotNull(giantAward)
        assertEquals("Isolde", giantAward.rival)
        assertEquals(1, giantAward.turn)
        assertEquals(queenMatch.initialFen, giantAward.replayInitialFen)
        assertEquals(listOf("d1d8"), giantAward.replayMoves)
        assertEquals(PieceKind.QUEEN, giantAward.capturedKind)
        assertTrue(giantAward.chronicleText.contains(queen.name))
        assertTrue(giantAward.chronicleText.contains("Isolde"))
        assertTrue(giantAward.chronicleText.contains("turno 1"))

        val repeated = ProgressionEngine.reconcileMatch(
            progression = giantUpdate.progression,
            match = queenMatch,
            rival = "Isolde",
            kingdom = kingdom
        ).value
        assertNotNull(repeated)
        assertTrue(repeated.unlockedTitles.isEmpty())
        assertEquals(giantUpdate.progression, repeated.progression)

        val pawnMatch = MatchState(
            matchId = "title_ascend",
            scenario = MatchScenario.CLASSIC_LOCAL,
            variant = GameVariant.CLASSIC,
            initialFen = "7k/P7/8/8/8/8/8/4K3 w - - 0 1",
            initialWhiteIdsBySquare = mapOf("a7" to "pawn_a2", "e1" to "king_e1"),
            initialBlackIdsBySquare = mapOf("h8" to "enemy_king_h8"),
            moveHistory = listOf(
                RecordedMove(
                    uci = "a7a8q",
                    movedPieceId = "pawn_a2",
                    promotion = PieceKind.QUEEN
                )
            ),
            revision = 1L,
            lastMoveUci = "a7a8q"
        )
        val ascendedUpdate = ProgressionEngine.reconcileMatch(
            progression = giantUpdate.progression,
            match = pawnMatch,
            rival = "Oswald",
            kingdom = kingdom
        ).value
        assertNotNull(ascendedUpdate)
        assertEquals(listOf(TitleId.ASCENDED), ascendedUpdate.unlockedTitles)
        val ascendedAward = ascendedUpdate.progression.titleAward(TitleId.ASCENDED)
        assertNotNull(ascendedAward)
        assertEquals("Oswald", ascendedAward.rival)
        assertEquals(1, ascendedAward.turn)
        assertEquals(listOf("a7a8q"), ascendedAward.replayMoves)
        assertTrue(ascendedAward.chronicleText.contains("Ascendido"))

        val beforeReproduction = ascendedUpdate.progression
        val giantReproduction = ProgressionEngine.reproduceCapture(beforeReproduction, TitleId.GIANT_SLAYER)
        assertTrue(giantReproduction.verified)
        assertTrue(giantReproduction.description.contains("No se concedieron recursos"))
        val ascendedReproduction = ProgressionEngine.reproduceCapture(beforeReproduction, TitleId.ASCENDED)
        assertTrue(ascendedReproduction.verified)
        assertEquals(beforeReproduction, ascendedUpdate.progression)
        assertEquals(beforeReproduction.resources, base.resources)
        assertEquals(beforeReproduction.titles.size, 3)

        val corrupted = beforeReproduction.copy(
            titles = beforeReproduction.titles.map { award ->
                if (award.title == TitleId.GIANT_SLAYER) {
                    award.copy(replayMoves = listOf("a2a3"))
                } else {
                    award
                }
            }
        )
        assertFalse(ProgressionEngine.reproduceCapture(corrupted, TitleId.GIANT_SLAYER).verified)
        assertTrue(ProgressionEngine.reproduceCapture(beforeReproduction, TitleId.FOUNDER).verified)
    }

    @Test
    fun reconciliacionDeCapitulosYVictoriaEsIdempotente() {
        val initial = ProgressionEngine.initialProgression(kingdom, catalog)
        val campaign = CampaignEngine.startCampaign(kingdom, "victory_full").copy(
            status = CampaignStatus.VICTORY,
            resolution = CampaignBattleResolution.EXPEDITION_COMPLETED,
            completedChapters = setOf(
                CampaignChapter.CHAPTER_I,
                CampaignChapter.CHAPTER_II,
                CampaignChapter.CHAPTER_III,
                CampaignChapter.CHAPTER_IV
            ),
            activeBattle = null
        )
        val first = ProgressionEngine.reconcileCampaign(initial, campaign, kingdom, catalog).value
        assertNotNull(first)
        assertEquals(false, first.progression.companyPrepared)
        assertEquals(
            ResourceAmount(
                gold = 4 * catalog.chapterClearReward.gold + catalog.victoryReward.gold,
                supplies = 4 * catalog.chapterClearReward.supplies + catalog.victoryReward.supplies,
                knowledge = 4 * catalog.chapterClearReward.knowledge + catalog.victoryReward.knowledge
            ),
            first.progression.resources
        )
        val second = ProgressionEngine.reconcileCampaign(first.progression, campaign, kingdom, catalog).value
        assertNotNull(second)
        assertEquals(0, second.rewardApplied.total)
        assertEquals(first.progression, second.progression)
    }
}
