package com.ajedrezrpg.shared.domain.campaign

import com.ajedrezrpg.shared.data.InMemoryCampaignRepository
import com.ajedrezrpg.shared.domain.army.ArmyFactory
import com.ajedrezrpg.shared.domain.army.SoldierOrder
import com.ajedrezrpg.shared.domain.chess.Side
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Simulaciones locales reproducibles de la campaña completa.
 * Usan semillas fijas y el repositorio en memoria que imita el guardado entre capítulos.
 */
class CampaignSimulationTest {

    private val kingdom = ArmyFactory.createKingdom(
        name = "Nébrya",
        order = SoldierOrder.ONICE,
        foundedAtEpochMs = 1L
    )

    @Test
    fun campanaCompletaLosCuatroCapitulosConGuardadoSinResurrecciones() = runBlocking {
        val report = runRoute(WhiteRoutePolicy.CAUTIOUS, seed = 20260404L)
        assertCompletedReport(report)
        println(
            "SIM CAUTIOUS completed=${report.completedAllChapters} cleared=${report.chaptersCleared} " +
                "victories=${report.victories} moves=${report.movesPlayed} movesByChapter=${report.movesByChapter} " +
                "aiCalls=${report.aiCalls} aiMs=${report.aiElapsedMs} totalMs=${report.totalElapsedMs} " +
                "alive=${report.finalAliveCount} aliveByClass=${report.aliveByClass} " +
                "casualties=${report.casualtiesByClass} prisoners=${report.totalPrisoners} " +
                "distinctPrisoners=${report.distinctPrisonerCount} repetitions=${report.repetitions} " +
                "abandons=${report.abandons} defeats=${report.defeats} withdrawals=${report.withdrawals} " +
                "savesBetweenChapters=${report.savesBetweenChapters}"
        )
    }

    @Test
    fun rutaDeMuchasBajasTambienCompletaYSeComparaConLaRutaCauta() = runBlocking {
        val cautious = runRoute(WhiteRoutePolicy.CAUTIOUS, seed = 20260404L)
        val reckless = runRoute(WhiteRoutePolicy.RECKLESS, seed = 20260404L + 77L)
        assertCompletedReport(cautious)
        assertCompletedReport(reckless)

        val cautiousCasualties = cautious.casualtiesByClass.values.sum()
        val recklessCasualties = reckless.casualtiesByClass.values.sum()
        assertEquals(16 - cautious.finalAliveCount, cautiousCasualties)
        assertEquals(16 - reckless.finalAliveCount, recklessCasualties)
        assertTrue(
            recklessCasualties > cautiousCasualties,
            "La ruta imprudente debe acumular más bajas que la cauta " +
                "(cauta=$cautiousCasualties, imprudente=$recklessCasualties)."
        )
        assertTrue(cautious.finalAliveCount > reckless.finalAliveCount)
        assertTrue(reckless.totalPrisoners >= cautious.totalPrisoners)
        println(
            "SIM RUTAS cautiousCas=${cautiousCasualties} cautiousAlive=${cautious.finalAliveCount} " +
                "cautiousPrisoners=${cautious.totalPrisoners} cautiousRep=${cautious.repetitions} " +
                "recklessCas=${recklessCasualties} recklessAlive=${reckless.finalAliveCount} " +
                "recklessPrisoners=${reckless.totalPrisoners} recklessRep=${reckless.repetitions} " +
                "recklessMoves=${reckless.movesPlayed} recklessMovesByChapter=${reckless.movesByChapter} " +
                "recklessAiMs=${reckless.aiElapsedMs} recklessTotalMs=${reckless.totalElapsedMs}"
        )
    }

    private suspend fun runRoute(policy: WhiteRoutePolicy, seed: Long): CampaignSimulationReport {
        val repository = InMemoryCampaignRepository()
        return CampaignSimulator.runExpedition(
            kingdom = kingdom,
            repository = repository,
            config = CampaignSimulationConfig(
                seed = seed,
                maxPliesPerChapter = 200,
                whiteMaxDepth = 3,
                blackMaxDepth = 2,
                whiteTimeLimitMs = 5_000L,
                blackTimeLimitMs = 5_000L,
                whitePolicy = policy
            )
        )
    }

    private fun assertCompletedReport(report: CampaignSimulationReport) {
        assertTrue(report.completedAllChapters, "La expedición debe completar los cuatro capítulos.")
        assertEquals(CampaignChapter.entries.toSet(), report.chaptersCleared.toSet())
        assertEquals(CampaignStatus.VICTORY, report.finalState.status)
        assertEquals(CampaignBattleResolution.EXPEDITION_COMPLETED, report.finalState.resolution)
        assertEquals(3, report.savesBetweenChapters)
        assertEquals(4, report.finalState.completedChapters.size)
        assertFalse(report.casualtyReappeared, "Una baja no puede reaparecer en un capítulo posterior.")
        assertFalse(report.prisonerReappeared, "Un prisionero no puede reaparecer sobre el tablero.")
        assertEquals(0, report.repeatedPrisonerEvents, "No se pueden duplicar eventos de prisionero.")
        assertEquals(report.totalPrisoners, report.distinctPrisonerCount)
        assertEquals(report.totalPrisoners, report.captureEvents.distinct().size)
        assertEquals(report.captureEvents.size, report.captureEvents.distinct().size)
        assertEquals(0, report.abandons)
        assertEquals(0, report.defeats)
        assertEquals(0, report.withdrawals)
        assertEquals(1, report.victories)
        assertTrue(report.aiCalls > 0)
        assertTrue(report.aiElapsedMs >= 0L)
        assertTrue(report.totalElapsedMs >= report.aiElapsedMs)
        assertTrue(report.movesPlayed > 0)

        val final = report.finalState
        assertEquals(16, final.roster.soldiers.size)
        assertEquals(16, report.finalRosterSize)
        assertEquals(final.roster.aliveCount, report.finalAliveCount)
        assertEquals(report.finalAliveCount, report.aliveByClass.values.sum())
        assertEquals(16 - report.finalAliveCount, report.casualtiesByClass.values.sum())
        val aliveIds = final.roster.aliveSoldiers.map { it.soldierId }.toSet()
        assertTrue(needsKing(final.roster), "El rey debe seguir vivo al completar la campaña.")
        val finalBoard = CampaignEngine.position(final).board
        val whiteOnBoard = finalBoard.piecesOf(Side.WHITE).map { it.second.id.value }.toSet()
        val blackOnBoard = finalBoard.piecesOf(Side.BLACK).map { it.second.id.value }.toSet()
        assertEquals(aliveIds, whiteOnBoard)
        assertTrue(blackOnBoard.none { it in final.prisoners }, "Un prisionero no puede volver al tablero.")
        assertEquals(16, final.roster.soldiers.map { it.soldierId }.distinct().size)
        val originalIds = CampaignRoster.fromKingdom(kingdom).soldiers.map { it.soldierId }.toSet()
        assertEquals(originalIds, final.roster.soldiers.map { it.soldierId }.toSet())
        val originalOrigins = CampaignRoster.fromKingdom(kingdom).soldiers
            .associate { it.soldierId to it.originSquare }
        final.roster.soldiers.forEach { soldier ->
            assertEquals(originalOrigins[soldier.soldierId], soldier.originSquare)
        }

        CampaignChapter.entries.forEach { chapter ->
            val moves = report.movesByChapter[chapter] ?: 0
            assertTrue(
                moves >= 8,
                "El capítulo ${chapter.roman} no puede resolverse con una apertura trivial (moves=$moves)."
            )
        }
        report.prisonersByChapter.forEach { (_, prisoners) ->
            assertTrue(prisoners <= 31)
        }
    }

    private fun needsKing(roster: CampaignRoster): Boolean =
        roster.soldiers.any { it.originalKind == com.ajedrezrpg.shared.domain.chess.PieceKind.KING && it.alive }
}
