package com.ajedrezrpg.shared.domain.campaign

import com.ajedrezrpg.shared.domain.army.ArmyFactory
import com.ajedrezrpg.shared.domain.army.SoldierOrder
import com.ajedrezrpg.shared.domain.chess.ChessMoveGenerator
import com.ajedrezrpg.shared.domain.chess.ChessRules
import com.ajedrezrpg.shared.domain.chess.GameVariant
import com.ajedrezrpg.shared.domain.chess.MatchFactory
import com.ajedrezrpg.shared.domain.chess.MatchScenario
import com.ajedrezrpg.shared.domain.chess.MatchState
import com.ajedrezrpg.shared.domain.chess.Position
import com.ajedrezrpg.shared.domain.chess.Side
import com.ajedrezrpg.shared.domain.chess.Square
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class CampaignAiTest {

    private val kingdom = ArmyFactory.createKingdom(
        name = "Nébrya",
        order = SoldierOrder.ONICE,
        foundedAtEpochMs = 1L
    )

    @Test
    fun iaPorPerfilDevuelveJugadasLegalesYDeterministasConSemillaFija() {
        val roster = CampaignRoster.fromKingdom(kingdom)
        CampaignChapter.entries.forEach { chapter ->
            val battle = CampaignEngine.createChapterBattle(roster, chapter, "ai_${chapter.id}")
            val start = MatchFactory.reconstructPosition(battle)
            val whiteMove = ChessRules.legalMoves(start).first { move ->
                move.from == Square.fromAlgebraic("a2") && move.to == Square.fromAlgebraic("a3")
            }
            val afterWhite = ChessRules.applyMoveUnchecked(start, whiteMove)
            val request = CampaignAiRequest(
                matchId = battle.matchId,
                revision = 3L,
                chapter = chapter,
                position = afterWhite,
                seed = 42L,
                timeLimitMs = 10_000L,
                maxDepth = 2
            )
            val first = CampaignAi.chooseMove(request)
            val second = CampaignAi.chooseMove(request)
            assertNotNull(first, "El capítulo ${chapter.roman} debe tener respuesta legal.")
            assertNotNull(second)
            assertEquals(chapter.aiProfile, first.profile)
            assertEquals(first.move, second.move, "La semilla fija debe repetir la jugada en ${chapter.roman}.")
            assertTrue(first.move in ChessRules.legalMoves(afterWhite))
            assertTrue(first.nodesEvaluated > 0)
            assertTrue(first.depthReached >= 1)
            if (chapter == CampaignChapter.CHAPTER_IV) {
                assertEquals(1, first.depthReached)
            }
        }
    }

    @Test
    fun limiteDeTiempoNuncaDevuelveJugadaIlegal() {
        val position = positionFromFen("r6k/8/8/8/8/8/8/4K3 b - - 0 1", GameVariant.CLASSIC)
        val result = CampaignAi.chooseMove(
            CampaignAiRequest(
                matchId = "timeout",
                revision = 1L,
                chapter = CampaignChapter.CHAPTER_II,
                position = position,
                seed = 7L,
                timeLimitMs = 0L,
                maxDepth = 4
            )
        )
        assertNotNull(result)
        assertTrue(result.move in ChessRules.legalMoves(position))
    }

    @Test
    fun oswaldEligeGananciaInmediataAunqueLaPiezaQuedeAmenazada() {
        // La dama negra puede capturar el peón de d2, defendido por el rey blanco de e1.
        // Oswald ve la ganancia inmediata y no descuenta la recaptura.
        val position = positionFromFen("k2q4/8/8/8/8/8/3P4/4K3 b - - 0 1", GameVariant.CLASSIC)
        val result = CampaignAi.chooseMove(
            CampaignAiRequest(
                matchId = "oswald",
                revision = 1L,
                chapter = CampaignChapter.CHAPTER_IV,
                position = position,
                seed = 1L,
                timeLimitMs = 1_000L,
                maxDepth = 4
            )
        )
        assertNotNull(result)
        assertEquals(Square.fromAlgebraic("d8"), result.move.from)
        assertEquals(Square.fromAlgebraic("d2"), result.move.to)
        assertEquals(CampaignAiProfile.OSWALD, result.profile)
        assertEquals(1, result.depthReached)
        assertEquals(ChessRules.legalMoves(position).size, result.nodesEvaluated, "Oswald evalúa solo los candidatos legales inmediatos.")
    }

    @Test
    fun evaluacionesPorPerfilPonderanCoordinacionYDesgaste() {
        val materialOnly = positionFromFen("7k/8/8/8/8/8/8/3QK3 w - - 0 1", GameVariant.CLASSIC)
        assertEquals(-900, CampaignEvaluation.score(materialOnly, CampaignAiProfile.OSWALD))

        val hijosBase = positionFromFen("k7/p7/8/8/8/8/8/4K3 w - - 0 1", GameVariant.CLASSIC)
        val hijosAdvanced = positionFromFen("k7/8/8/8/p7/8/8/4K3 w - - 0 1", GameVariant.CLASSIC)
        assertTrue(
            CampaignEvaluation.score(hijosAdvanced, CampaignAiProfile.HIJOS) >
                CampaignEvaluation.score(hijosBase, CampaignAiProfile.HIJOS),
            "Los hijos del reino deben valorar el avance de sus peones."
        )

        // Dama negra atacando dos piezas blancas: Isolde premia el ataque doble.
        val doubleAttack = positionFromFen("k7/8/8/8/3q4/8/1P3P2/2K5 w - - 0 1", GameVariant.CLASSIC)
        val noDoubleAttack = positionFromFen("k7/8/8/8/4q3/8/1P3P2/2K5 w - - 0 1", GameVariant.CLASSIC)
        assertTrue(
            CampaignEvaluation.score(doubleAttack, CampaignAiProfile.ISOLDE) >
                CampaignEvaluation.score(noDoubleAttack, CampaignAiProfile.ISOLDE),
            "Isolde debe preferir ataques dobles sobre piezas materiales."
        )

        // Severin premia la defensa mutua de sus piezas con movilidad comparable.
        val coordinated = positionFromFen("kr6/8/8/8/8/8/8/4K3 w - - 0 1", GameVariant.CLASSIC)
        val exposed = positionFromFen("1r5k/8/8/8/8/8/8/4K3 w - - 0 1", GameVariant.CLASSIC)
        assertTrue(
            CampaignEvaluation.score(coordinated, CampaignAiProfile.SEVERIN) >
                CampaignEvaluation.score(exposed, CampaignAiProfile.SEVERIN),
            "Severin debe preferir piezas coordinadas y defendidas."
        )
    }

    @Test
    fun busquedaConPodaEncuentraMateInmediato() {
        // Dama negra d4: Qd1 es mate ahogando al rey blanco h1 con sus peones g2 y h2.
        val position = positionFromFen("8/8/8/8/3q4/8/6PP/7K b - - 0 1", GameVariant.NO_ENEMY_KING)
        val result = CampaignAi.chooseMove(
            CampaignAiRequest(
                matchId = "mate_search",
                revision = 1L,
                chapter = CampaignChapter.CHAPTER_II,
                position = position,
                seed = 5L,
                timeLimitMs = 5_000L,
                maxDepth = 2
            )
        )
        assertNotNull(result)
        assertTrue(result.move in ChessRules.legalMoves(position))
        val after = ChessRules.applyMoveUnchecked(position, result.move)
        assertTrue(ChessMoveGenerator.isInCheck(after.board, Side.WHITE))
        assertTrue(ChessRules.legalMoves(after).isEmpty(), "La búsqueda debe encontrar el mate en uno.")
        assertFalse(result.move.from == result.move.to)
    }

    private fun positionFromFen(fen: String, variant: GameVariant): Position {
        val battle = MatchState(
            matchId = "fen_test",
            scenario = if (variant == GameVariant.CLASSIC) {
                MatchScenario.CLASSIC_LOCAL
            } else {
                MatchScenario.QUEEN_WITHOUT_CROWN
            },
            variant = variant,
            initialFen = fen,
            initialWhiteIdsBySquare = emptyMap(),
            initialBlackIdsBySquare = emptyMap()
        )
        return MatchFactory.reconstructPosition(battle)
    }
}
