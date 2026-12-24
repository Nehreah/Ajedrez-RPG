package com.ajedrezrpg.shared.domain.chess

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ChessEngineTest {

    @Test
    fun perftPosicionInicialProfundidades123() {
        val start = ChessRules.standardInitialPosition()

        assertEquals(20L, ChessRules.perft(start, 1))
        assertEquals(400L, ChessRules.perft(start, 2))
        assertEquals(8_902L, ChessRules.perft(start, 3))
    }

    @Test
    fun perftKiwipeteProfundidades1Y2() {
        // Posición clásica de prueba con enroques, capturas y clavadas.
        val kiwipete = ChessRules.fromFen(
            "r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 1"
        )
        assertEquals(48L, ChessRules.perft(kiwipete, 1))
        assertEquals(2_039L, ChessRules.perft(kiwipete, 2))
    }

    @Test
    fun capturaAlPasoQueExponeAlReyEnFilaSeRechaza() {
        // Rey blanco en a5, peón blanco en d5, peón negro en e5 (al paso e6), torre negra en h5.
        val fen = "4k3/8/8/K2pP2r/8/8/8/8 w - d6 0 1"
        val pos = ChessRules.fromFen(fen)
        val epMoves = ChessRules.legalMovesFrom(pos, Square.fromAlgebraic("e5"))
            .filter { it.isEnPassant }

        assertTrue(epMoves.isEmpty(), "La captura al paso e5xd6 dejaría al rey en a5 expuesto a la torre de h5.")
    }

    @Test
    fun capturaAlPasoLegalRetiraPeonCorrecto() {
        val fen = "4k3/8/8/3pP3/8/8/8/4K3 w - d6 0 1"
        val pos = ChessRules.fromFen(fen)
        val ep = ChessRules.legalMovesFrom(pos, Square.fromAlgebraic("e5"))
            .firstOrNull { it.isEnPassant }
        assertNotNull(ep)
        assertEquals("e5d6", ep.uci)

        val after = ChessRules.applyMove(pos, ep)
        assertNull(after.board[Square.fromAlgebraic("d5")])
        assertEquals(PieceKind.PAWN, after.board[Square.fromAlgebraic("d6")]?.kind)
        assertEquals(Side.WHITE, after.board[Square.fromAlgebraic("d6")]?.side)
        assertNull(after.enPassantTarget)
    }

    @Test
    fun enroquePorCasillaAtacadaOEnJaqueSeRechaza() {
        // Torre negra en f8 ataca f1 (casilla de paso del enroque corto blanco).
        val attackedPassing = ChessRules.fromFen("4kr2/8/8/8/8/8/8/R3K2R w KQ - 0 1")
        val kingMoves = ChessRules.legalMovesFrom(attackedPassing, Square.fromAlgebraic("e1"))
        assertFalse(kingMoves.any { it.isCastling && it.to.algebraic == "g1" })
        assertTrue(kingMoves.any { it.isCastling && it.to.algebraic == "c1" })

        // Rey en jaque no puede enrocar a ningún lado.
        val inCheck = ChessRules.fromFen("4r1k1/8/8/8/8/8/8/R3K2R w KQ - 0 1")
        val checkedMoves = ChessRules.legalMovesFrom(inCheck, Square.fromAlgebraic("e1"))
        assertFalse(checkedMoves.any { it.isCastling })
    }

    @Test
    fun capturaDeTorreEnOrigenRevocaDerechoDeEnroque() {
        val pos = ChessRules.fromFen("4k2r/8/8/8/8/8/8/4K2R w k - 0 1")
        val capture = Move(Square.fromAlgebraic("h1"), Square.fromAlgebraic("h8"))
        val after = ChessRules.applyMove(pos, capture)
        assertFalse(after.castlingRights.blackKingSide)
    }

    @Test
    fun promocionGeneraCuatroOpcionesYConservaPieceId() {
        val maraId = PieceId("pawn_e2")
        val pos = ChessRules.fromFen(
            fen = "k2r4/4P3/8/8/8/8/8/4K3 w - - 0 1",
            idProvider = { sq, side, kind ->
                if (side == Side.WHITE && kind == PieceKind.PAWN && sq.algebraic == "e7") maraId
                else PieceId("${if (side == Side.WHITE) "w" else "b"}_${kind.fenChar}_${sq.algebraic}")
            }
        )
        val moves = ChessRules.legalMovesFrom(pos, Square.fromAlgebraic("e7"))
        val advancePromotions = moves.filter { it.to.algebraic == "e8" }.mapNotNull { it.promotion }.toSet()
        val capturePromotions = moves.filter { it.to.algebraic == "d8" }.mapNotNull { it.promotion }.toSet()
        val expected = setOf(PieceKind.QUEEN, PieceKind.ROOK, PieceKind.BISHOP, PieceKind.KNIGHT)
        assertEquals(expected, advancePromotions)
        assertEquals(expected, capturePromotions)

        val promoted = ChessRules.applyMove(
            pos,
            Move(Square.fromAlgebraic("e7"), Square.fromAlgebraic("e8"), promotion = PieceKind.QUEEN)
        )
        val landed = promoted.board[Square.fromAlgebraic("e8")]
        assertNotNull(landed)
        assertEquals(maraId, landed.id)
        assertEquals(PieceKind.QUEEN, landed.kind)

        val capturedPromo = ChessRules.applyMove(
            pos,
            Move(Square.fromAlgebraic("e7"), Square.fromAlgebraic("d8"), promotion = PieceKind.BISHOP)
        )
        val landedCapture = capturedPromo.board[Square.fromAlgebraic("d8")]
        assertNotNull(landedCapture)
        assertEquals(maraId, landedCapture.id)
        assertEquals(PieceKind.BISHOP, landedCapture.kind)
    }

    @Test
    fun reproducirHistorialReconstruyePosicionEIdentidades() {
        val start = ChessRules.standardInitialPosition(
            whiteIdForSquare = { sq, _ -> if (sq.algebraic == "e2") PieceId("pawn_e2") else PieceId("w_${sq.algebraic}") }
        )
        val moves = listOf(
            Move(Square.fromAlgebraic("e2"), Square.fromAlgebraic("e4")),
            Move(Square.fromAlgebraic("e7"), Square.fromAlgebraic("e5")),
            Move(Square.fromAlgebraic("g1"), Square.fromAlgebraic("f3")),
            Move(Square.fromAlgebraic("b8"), Square.fromAlgebraic("c6"))
        )
        val replayed = ChessRules.replay(start, moves)

        assertEquals(PieceId("pawn_e2"), replayed.board[Square.fromAlgebraic("e4")]?.id)
        assertEquals(Side.WHITE, replayed.sideToMove)
        assertEquals(3, replayed.fullMoveNumber)
        assertEquals(2, replayed.halfMoveClock)
        assertEquals(ChessRules.toFen(replayed), "r1bqkbnr/pppp1ppp/2n5/4p3/4P3/5N2/PPPP1PPP/RNBQKB1R w KQkq - 2 3")
    }

    @Test
    fun validadorRechazaClasicaSinReyesYAceptaVarianteSinReyEnemigo() {
        assertFailsWith<IllegalArgumentException> {
            ChessRules.fromFen("8/8/8/8/8/8/8/4K3 w - - 0 1", GameVariant.CLASSIC)
        }

        val queenChapter = ChessRules.fromFen("1n1q2n1/8/8/8/8/8/PPPPPPPP/RNBQKBNR w KQ - 0 1", GameVariant.NO_ENEMY_KING)
        assertTrue(PositionValidator.validate(queenChapter).isEmpty())
    }

    @Test
    fun varianteSinReyEnemigoImpideCapturarReyYDetectaVictoriaYRendicion() {
        // Dama negra frente al rey blanco: no puede capturarlo.
        val facingKing = ChessRules.fromFen("8/8/8/8/8/8/4q3/4K3 b - - 0 1", GameVariant.NO_ENEMY_KING)
        val blackMoves = ChessRules.legalMoves(facingKing)
        assertFalse(blackMoves.any { it.to.algebraic == "e1" })

        // Sin piezas negras -> victoria.
        val cleared = ChessRules.fromFen("8/8/8/8/8/8/8/4K3 w - - 0 1", GameVariant.NO_ENEMY_KING)
        assertEquals(
            GameOutcome.VariantVictory(VariantVictoryReason.ALL_ENEMIES_CAPTURED),
            ChessRules.evaluateOutcome(cleared)
        )

        // Peón negro bloqueado y sin jugadas -> se rinde.
        val blocked = ChessRules.fromFen("8/8/8/8/8/p7/P7/4K3 b - - 0 1", GameVariant.NO_ENEMY_KING)
        assertEquals(
            GameOutcome.VariantVictory(VariantVictoryReason.ENEMY_SURRENDERED),
            ChessRules.evaluateOutcome(blocked)
        )
    }

    @Test
    fun distingueMateAhogadoTablasReclamablesYAutomaticas() {
        // Mate del pastor (blanco da mate en f7).
        val mate = ChessRules.fromFen("r1bqkb1r/pppp1Qpp/2n2n2/4p3/2B1P3/8/PPPP1PPP/RNB1K1NR b KQkq - 0 4")
        assertEquals(GameOutcome.Checkmate(Side.WHITE), ChessRules.evaluateOutcome(mate))

        // Ahogado.
        val stalemate = ChessRules.fromFen("7k/5Q2/6K1/8/8/8/8/8 b - - 0 1")
        assertEquals(GameOutcome.Draw(DrawReason.STALEMATE), ChessRules.evaluateOutcome(stalemate))

        // Material insuficiente (rey + alfil vs rey).
        val insufficient = ChessRules.fromFen("4k3/8/8/8/8/8/8/4KB2 w - - 0 1")
        assertEquals(GameOutcome.Draw(DrawReason.INSUFFICIENT_MATERIAL), ChessRules.evaluateOutcome(insufficient))

        // Regla de 50 movimientos reclamable (halfMoveClock = 100) vs 75 automática (150).
        val fifty = ChessRules.fromFen("4k3/8/8/8/8/8/8/4KR2 w - - 100 60")
        val ongoingFifty = assertIs<GameOutcome.Ongoing>(ChessRules.evaluateOutcome(fifty))
        assertTrue(DrawClaim.FIFTY_MOVE_RULE in ongoingFifty.claimableDraws)
        assertEquals(
            GameOutcome.Draw(DrawReason.FIFTY_MOVE_RULE_CLAIMED),
            ChessRules.claimDraw(fifty, DrawClaim.FIFTY_MOVE_RULE)
        )

        val seventyFive = ChessRules.fromFen("4k3/8/8/8/8/8/8/4KR2 w - - 150 85")
        assertEquals(
            GameOutcome.Draw(DrawReason.SEVENTY_FIVE_MOVE_RULE),
            ChessRules.evaluateOutcome(seventyFive)
        )

        // Triple repetición reclamable y quíntuple automática.
        var pos = ChessRules.fromFen("4k3/8/8/8/8/8/8/4KR2 w - - 0 1")
        val cycle = listOf(
            Move(Square.fromAlgebraic("f1"), Square.fromAlgebraic("f2")),
            Move(Square.fromAlgebraic("e8"), Square.fromAlgebraic("d8")),
            Move(Square.fromAlgebraic("f2"), Square.fromAlgebraic("f1")),
            Move(Square.fromAlgebraic("d8"), Square.fromAlgebraic("e8"))
        )
        repeat(2) {
            for (m in cycle) pos = ChessRules.applyMove(pos, m)
        }
        val threefold = assertIs<GameOutcome.Ongoing>(ChessRules.evaluateOutcome(pos))
        assertTrue(DrawClaim.THREEFOLD_REPETITION in threefold.claimableDraws)

        repeat(2) {
            for (m in cycle) pos = ChessRules.applyMove(pos, m)
        }
        assertEquals(
            GameOutcome.Draw(DrawReason.FIVEFOLD_REPETITION),
            ChessRules.evaluateOutcome(pos)
        )
    }

    @Test
    fun reyCapturaLaTorreAtacanteOEscapaPorLasEsquinasLibres() {
        val kingPos = ChessRules.fromFen("4k3/8/8/8/8/8/4r3/4K3 w - - 0 1")
        val kingTargets = ChessRules.legalMovesFrom(kingPos, Square.fromAlgebraic("e1")).map { it.to.algebraic }.toSet()
        assertEquals(setOf("e2", "d1", "f1"), kingTargets)
    }

    @Test
    fun todasLasPiezasRespetanSusReglasDeMovimientoYCaptura() {
        // 1. Peón: avance 1, avance 2 desde fila inicial, captura diagonal y bloqueo frontal.
        val pawnPos = ChessRules.fromFen("4k3/8/8/8/8/3p4/4P3/4K3 w - - 0 1")
        val pawnTargets = ChessRules.legalMovesFrom(pawnPos, Square.fromAlgebraic("e2")).map { it.to.algebraic }.toSet()
        assertEquals(setOf("e3", "e4", "d3"), pawnTargets)

        // 2. Caballo: 8 saltos en L incluso rodeado de piezas aliadas.
        val knightPos = ChessRules.fromFen("4k3/8/8/3PPP2/3PNP2/3PPP2/8/4K3 w - - 0 1")
        val knightTargets = ChessRules.legalMovesFrom(knightPos, Square.fromAlgebraic("e4")).map { it.to.algebraic }.toSet()
        assertEquals(setOf("d6", "f6", "c5", "g5", "c3", "g3", "d2", "f2"), knightTargets)

        // 3. Alfil: 4 diagonales con bloqueo aliado y captura enemiga.
        val bishopPos = ChessRules.fromFen("4k3/8/6p1/8/4B3/3P4/8/4K3 w - - 0 1")
        val bishopTargets = ChessRules.legalMovesFrom(bishopPos, Square.fromAlgebraic("e4")).map { it.to.algebraic }.toSet()
        assertEquals(setOf("f5", "g6", "d5", "c6", "b7", "a8", "f3", "g2", "h1"), bishopTargets)

        // 4. Torre: 4 direcciones en línea recta con bloqueo aliado y captura enemiga.
        val rookPos = ChessRules.fromFen("4k3/8/4p3/8/1P2R3/8/4P3/4K3 w - - 0 1")
        val rookTargets = ChessRules.legalMovesFrom(rookPos, Square.fromAlgebraic("e4")).map { it.to.algebraic }.toSet()
        assertEquals(setOf("e5", "e6", "e3", "d4", "c4", "f4", "g4", "h4"), rookTargets)

        // 5. Dama: 8 direcciones (ortogonales + diagonales) sin atravesar piezas.
        val queenPos = ChessRules.fromFen("4k3/8/4p3/8/3PQ3/8/8/4K3 w - - 0 1")
        val queenTargets = ChessRules.legalMovesFrom(queenPos, Square.fromAlgebraic("e4")).map { it.to.algebraic }.toSet()
        assertTrue("e5" in queenTargets && "e6" in queenTargets && "e7" !in queenTargets)
        assertTrue("c4" !in queenTargets && "d4" !in queenTargets)
        assertTrue("a8" in queenTargets && "h7" in queenTargets && "h1" in queenTargets)

        // 6. Rey: adyacentes libres y captura de la torre atacante.
        val kingPos = ChessRules.fromFen("4k3/8/8/8/8/8/4r3/4K3 w - - 0 1")
        val kingTargets = ChessRules.legalMovesFrom(kingPos, Square.fromAlgebraic("e1")).map { it.to.algebraic }.toSet()
        assertEquals(setOf("e2", "d1", "f1"), kingTargets)
    }

    @Test
    fun perftProfundidadesAdicionalesCoincidenConValoresConocidos() {
        val start = ChessRules.standardInitialPosition()
        assertEquals(197_281L, ChessRules.perft(start, 4))

        val kiwipete = ChessRules.fromFen(
            "r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 1"
        )
        assertEquals(97_862L, ChessRules.perft(kiwipete, 3))
    }

    @Test
    fun capturaAlPasoNoSeGeneraSinPeonEnemigoCapturable() {
        // Posición construida en memoria con un objetivo al paso incoherente:
        // el peón blanco en b2 no puede capturar al paso hacia c3.
        val whitePawn = ChessRules.fromFen("4k3/8/8/8/8/8/1P6/4K3 w - - 0 1")
        val bogusRank = whitePawn.copy(enPassantTarget = Square.fromAlgebraic("c3"))
        val rankMoves = ChessMoveGenerator.pseudoLegalMovesFrom(bogusRank, Square.fromAlgebraic("b2"))
        assertFalse(rankMoves.any { it.isEnPassant })
        assertEquals(setOf("b3", "b4"), rankMoves.map { it.to.algebraic }.toSet())

        // Objetivo al paso en la fila correcta, pero la casilla del peón capturado está vacía.
        val noCapturedPawn = ChessRules.fromFen("4k3/8/8/4P3/8/8/8/4K3 w - - 0 1")
            .copy(enPassantTarget = Square.fromAlgebraic("d6"))
        val emptyCaptureMoves = ChessMoveGenerator.pseudoLegalMovesFrom(
            noCapturedPawn,
            Square.fromAlgebraic("e5")
        )
        assertFalse(emptyCaptureMoves.any { it.isEnPassant })

        // Objetivo al paso en la fila correcta, pero el peón de esa casilla es propio.
        val ownPawnBlocking = ChessRules.fromFen("4k3/8/8/3PP3/8/8/8/4K3 w - - 0 1")
            .copy(enPassantTarget = Square.fromAlgebraic("d6"))
        val bogusCaptureMoves = ChessMoveGenerator.pseudoLegalMovesFrom(
            ownPawnBlocking,
            Square.fromAlgebraic("e5")
        )
        assertFalse(bogusCaptureMoves.any { it.isEnPassant })
    }

    @Test
    fun fenInvalidoSeRechazaSinSilenciarLosCamposOpcionales() {
        val malformed = listOf(
            "4k3/8/8/8/8/8/8/4K3 w KQX - 0 1",
            "4k3/8/8/8/8/8/8/4K3 w KK - 0 1",
            "4k3/8/8/8/8/8/8/4K3 w - - abc 1",
            "4k3/8/8/8/8/8/8/4K3 w - - 0 xyz",
            "4k3/8/8/8/8/8/8/4K3 w - - 0 0",
            "44/8/8/3k4/8/8/8/4K3 w - - 0 1",
            "80/8/8/3k4/8/8/8/4K3 w - - 0 1",
            "4k3/8/8/8/8/8/8/4K3 w - - 0 1 extra"
        )
        malformed.forEach { fen ->
            assertFailsWith<IllegalArgumentException>("Debe rechazar FEN '$fen'") {
                ChessRules.fromFen(fen)
            }
        }

        // FEN de cuatro campos sigue cargando con contadores por defecto.
        val shortFen = ChessRules.fromFen("4k3/8/8/8/8/8/8/4K3 w - -")
        assertEquals(0, shortFen.halfMoveClock)
        assertEquals(1, shortFen.fullMoveNumber)
    }

    @Test
    fun registroDeJugadaValidaUciYRechazaPromocionesInvalidas() {
        assertEquals(
            Move(Square.fromAlgebraic("e7"), Square.fromAlgebraic("e8"), promotion = PieceKind.QUEEN),
            RecordedMove("e7e8q", "pawn_e7").toMove()
        )
        assertEquals(
            Move(Square.fromAlgebraic("e2"), Square.fromAlgebraic("e4")),
            RecordedMove("e2e4", "pawn_e2").toMove()
        )
        listOf("e2e", "e2e4x", "e7e8k", "e7e8p", "e7e8z", "i2e4").forEach { uci ->
            assertFailsWith<IllegalArgumentException>("Debe rechazar UCI '$uci'") {
                RecordedMove(uci, "pawn").toMove()
            }
        }
        assertFailsWith<IllegalArgumentException> {
            RecordedMove("e7e8q", "pawn_e7", promotion = PieceKind.ROOK).toMove()
        }
    }
}
