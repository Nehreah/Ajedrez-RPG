package com.ajedrezrpg.shared.domain.chess

import com.ajedrezrpg.shared.domain.army.ArmyFactory
import com.ajedrezrpg.shared.domain.army.SoldierOrder
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MatchEngineTest {

    @Test
    fun fabricaEscenariosValidosConIdentidadesDelReino() {
        val kingdom = ArmyFactory.createKingdom("Nébrya", SoldierOrder.ONICE, foundedAtEpochMs = 1L)

        val classic = MatchFactory.createMatch(MatchScenario.CLASSIC_LOCAL, kingdom, "classic")
        val classicPosition = MatchEngine.position(classic)
        assertEquals(GameVariant.CLASSIC, classic.variant)
        assertEquals("pawn_e2", classicPosition.board[Square.fromAlgebraic("e2")]?.id?.value)
        assertEquals("enemy_king_e8", classicPosition.board[Square.fromAlgebraic("e8")]?.id?.value)
        assertEquals(16, classicPosition.board.piecesOf(Side.WHITE).size)
        assertEquals(16, classicPosition.board.piecesOf(Side.BLACK).size)

        val queen = MatchFactory.createMatch(MatchScenario.QUEEN_WITHOUT_CROWN, kingdom, "queen")
        val queenPosition = MatchEngine.position(queen)
        assertEquals(GameVariant.NO_ENEMY_KING, queen.variant)
        assertEquals(3, queenPosition.board.piecesOf(Side.BLACK).size)
        assertEquals("isolde_queen", queenPosition.board[Square.fromAlgebraic("d8")]?.id?.value)
        assertTrue(MatchEngine.outcome(queen, queenPosition) is GameOutcome.Ongoing)
    }

    @Test
    fun jugadaDeMaraConservaIdentidadYRevisión() {
        val kingdom = ArmyFactory.createKingdom("Nébrya", SoldierOrder.ONICE, foundedAtEpochMs = 1L)
        val match = MatchFactory.createMatch(MatchScenario.CLASSIC_LOCAL, kingdom, "match_1")

        val next = MatchEngine.applyMove(match, Move(Square.fromAlgebraic("e2"), Square.fromAlgebraic("e4")))
        val position = MatchEngine.position(next)

        assertEquals(1L, next.revision)
        assertEquals("e2e4", next.lastMoveUci)
        assertEquals(1, next.moveHistory.size)
        assertEquals("pawn_e2", next.moveHistory.single().movedPieceId)
        assertEquals("pawn_e2", position.board[Square.fromAlgebraic("e4")]?.id?.value)
        assertNull(position.board[Square.fromAlgebraic("e2")])
        assertEquals(Side.BLACK, position.sideToMove)
    }

    @Test
    fun capturaAlPasoRegistraLaPiezaCapturadaCorrecta() {
        val match = customMatch(
            fen = "4k3/8/8/3pP3/8/8/8/4K3 w - d6 0 1",
            white = mapOf("e1" to "white_king_e1", "e5" to "pawn_e5"),
            black = mapOf("e8" to "enemy_king_e8", "d5" to "enemy_pawn_d5")
        )

        val next = MatchEngine.applyMove(match, Move(Square.fromAlgebraic("e5"), Square.fromAlgebraic("d6")))
        val position = MatchEngine.position(next)

        assertEquals("enemy_pawn_d5", next.moveHistory.single().capturedPieceId)
        assertNull(position.board[Square.fromAlgebraic("d5")])
        assertEquals("pawn_e5", position.board[Square.fromAlgebraic("d6")]?.id?.value)
    }

    @Test
    fun capturaRegistraIdDeLaPiezaEnemiga() {
        val match = customMatch(
            fen = "k3r3/8/8/8/8/8/4Q3/4K3 w - - 0 1",
            white = mapOf("e1" to "white_king_e1", "e2" to "white_queen_e2"),
            black = mapOf("a8" to "enemy_king_a8", "e8" to "enemy_rook_e8")
        )

        val next = MatchEngine.applyMove(match, Move(Square.fromAlgebraic("e2"), Square.fromAlgebraic("e8")))
        val position = MatchEngine.position(next)

        assertEquals("enemy_rook_e8", next.moveHistory.single().capturedPieceId)
        val queen = position.board[Square.fromAlgebraic("e8")]
        assertEquals("white_queen_e2", queen?.id?.value)
        assertEquals(PieceKind.QUEEN, queen?.kind)
        assertEquals(1L, next.revision)
    }

    @Test
    fun promocionConservaIdyRegistraTipoElegido() {
        val match = customMatch(
            fen = "7k/4P3/8/8/8/8/8/4K3 w - - 0 1",
            white = mapOf("e1" to "white_king_e1", "e7" to "pawn_e7"),
            black = mapOf("h8" to "enemy_king_h8")
        )

        val next = MatchEngine.applyMove(
            match,
            Move(
                from = Square.fromAlgebraic("e7"),
                to = Square.fromAlgebraic("e8"),
                promotion = PieceKind.QUEEN
            )
        )
        val position = MatchEngine.position(next)

        val promoted = position.board[Square.fromAlgebraic("e8")]
        assertNotNull(promoted)
        assertEquals("pawn_e7", promoted.id.value)
        assertEquals(PieceKind.QUEEN, promoted.kind)
        assertEquals(PieceKind.QUEEN, next.moveHistory.single().promotion)
        assertEquals("e7e8q", next.moveHistory.single().uci)
        // Reproducir desde el estado persistible mantiene la identidad y la promoción.
        assertEquals(position.board[Square.fromAlgebraic("e8")]?.id, MatchEngine.position(next).board[Square.fromAlgebraic("e8")]?.id)
    }

    @Test
    fun reclamacionDeTablasValidaYGuardaMotivo() {
        val match = customMatch(
            fen = "7k/8/8/8/8/8/4R3/4K3 w - - 100 1",
            white = mapOf("e1" to "white_king_e1", "e2" to "white_rook_e2"),
            black = mapOf("h8" to "enemy_king_h8")
        )
        val outcome = MatchEngine.outcome(match)
        val ongoing = outcome as GameOutcome.Ongoing
        assertTrue(DrawClaim.FIFTY_MOVE_RULE in ongoing.claimableDraws)

        assertNull(MatchEngine.claimDraw(match, DrawClaim.THREEFOLD_REPETITION))

        val claimed = MatchEngine.claimDraw(match, DrawClaim.FIFTY_MOVE_RULE)
        assertNotNull(claimed)
        assertEquals(1L, claimed.revision)
        assertEquals(DrawReason.FIFTY_MOVE_RULE_CLAIMED, claimed.claimedDrawReason)
        assertEquals(
            GameOutcome.Draw(DrawReason.FIFTY_MOVE_RULE_CLAIMED),
            MatchEngine.outcome(claimed)
        )
    }

    private fun customMatch(
        fen: String,
        white: Map<String, String>,
        black: Map<String, String>
    ): MatchState = MatchState(
        matchId = "custom",
        scenario = MatchScenario.CLASSIC_LOCAL,
        variant = GameVariant.CLASSIC,
        initialFen = fen,
        initialWhiteIdsBySquare = white,
        initialBlackIdsBySquare = black
    )
}
