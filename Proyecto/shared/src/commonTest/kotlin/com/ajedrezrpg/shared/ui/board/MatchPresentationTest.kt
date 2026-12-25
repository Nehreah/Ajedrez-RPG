package com.ajedrezrpg.shared.ui.board

import com.ajedrezrpg.shared.design.SpriteCatalog
import com.ajedrezrpg.shared.domain.army.ArmorStyle
import com.ajedrezrpg.shared.domain.army.ArmyFactory
import com.ajedrezrpg.shared.domain.army.SoldierAppearance
import com.ajedrezrpg.shared.domain.army.SoldierClass
import com.ajedrezrpg.shared.domain.army.SoldierOrder
import com.ajedrezrpg.shared.domain.army.SoldierSpriteSpec
import com.ajedrezrpg.shared.domain.chess.ChessPiece
import com.ajedrezrpg.shared.domain.chess.ChessRules
import com.ajedrezrpg.shared.domain.chess.DrawReason
import com.ajedrezrpg.shared.domain.chess.GameOutcome
import com.ajedrezrpg.shared.domain.chess.MatchEngine
import com.ajedrezrpg.shared.domain.chess.MatchFactory
import com.ajedrezrpg.shared.domain.chess.MatchScenario
import com.ajedrezrpg.shared.domain.chess.MatchState
import com.ajedrezrpg.shared.domain.chess.Move
import com.ajedrezrpg.shared.domain.chess.PieceId
import com.ajedrezrpg.shared.domain.chess.PieceKind
import com.ajedrezrpg.shared.domain.chess.Side
import com.ajedrezrpg.shared.domain.chess.Square
import com.ajedrezrpg.shared.domain.chess.VariantVictoryReason
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MatchPresentationTest {

    @Test
    fun orientacionDelTableroYCoordenadasSonReversibles() {
        val normal = displayedBoardRows(boardFlipped = false)
        assertEquals("a8", normal.first().first().algebraic)
        assertEquals("h1", normal.last().last().algebraic)
        assertEquals(listOf("a", "b", "c", "d", "e", "f", "g", "h"), displayedFileLabels(false))
        assertEquals(listOf("8", "7", "6", "5", "4", "3", "2", "1"), displayedRankLabels(false))

        val flipped = displayedBoardRows(boardFlipped = true)
        assertEquals("h1", flipped.first().first().algebraic)
        assertEquals("a8", flipped.last().last().algebraic)
        assertEquals(listOf("h", "g", "f", "e", "d", "c", "b", "a"), displayedFileLabels(true))
        assertEquals(listOf("1", "2", "3", "4", "5", "6", "7", "8"), displayedRankLabels(true))
        assertEquals(64, normal.flatten().distinct().size)
        assertEquals(64, flipped.flatten().distinct().size)
    }

    @Test
    fun tableroSeAdaptaAlAnchoDisponibleYQuedaAcotado() {
        assertEquals(298f, boardGridSizeDp(320f))
        assertEquals(560f, boardGridSizeDp(720f))
        assertEquals(0f, boardGridSizeDp(10f))
        assertEquals(92f, boardGridSizeDp(114f))
    }

    @Test
    fun capturaYultimaJugadaSeRegistranPorTurno() {
        val kingdom = ArmyFactory.createKingdom("Nébrya", SoldierOrder.ONICE, foundedAtEpochMs = 1L)
        var match = MatchFactory.createMatch(MatchScenario.CLASSIC_LOCAL, kingdom, "m1")
        match = MatchEngine.applyMove(match, Move(Square.fromAlgebraic("e2"), Square.fromAlgebraic("e4")))
        match = MatchEngine.applyMove(match, Move(Square.fromAlgebraic("d7"), Square.fromAlgebraic("d5")))
        match = MatchEngine.applyMove(match, Move(Square.fromAlgebraic("e4"), Square.fromAlgebraic("d5")))

        assertEquals(1, capturedCount(match, Side.WHITE))
        assertEquals(0, capturedCount(match, Side.BLACK))
        assertTrue(lastMoveWasCapture(match))
        assertTrue(lastMoveDescription(match, kingdom)?.contains("captura") == true)
    }

    @Test
    fun fichaYRetratoDistingueBandoYUsaAtuendoDelSoldado() {
        val base = ArmyFactory.createKingdom("Nébrya", SoldierOrder.ONICE, foundedAtEpochMs = 1L)
        val kingdom = base.updateSoldierAppearance(
            ArmyFactory.MARA_ID,
            SoldierClass.PAWN,
            SoldierAppearance(ArmorStyle.GALA)
        )
        val mara = ChessPiece(PieceId(ArmyFactory.MARA_ID), Side.WHITE, PieceKind.PAWN)
        val isolde = ChessPiece(PieceId("isolde_queen"), Side.BLACK, PieceKind.QUEEN)

        val maraDescription = describePiece(kingdom, mara)
        assertEquals("Tu ejército", maraDescription.sideLabel)
        assertEquals("Mara", maraDescription.characterName)
        assertTrue("Peón" in maraDescription.kindLabel)

        val isoldeDescription = describePiece(kingdom, isolde)
        assertEquals("Ejército rival", isoldeDescription.sideLabel)
        assertEquals("Isolde", isoldeDescription.characterName)
        assertTrue("Dama" in isoldeDescription.kindLabel)

        val maraSpec = spriteSpecForPiece(kingdom, mara)
        assertEquals(SoldierOrder.ONICE, maraSpec.order)
        assertEquals(ArmorStyle.GALA, maraSpec.armorStyle)
        val enemySpec = spriteSpecForPiece(kingdom, isolde)
        assertEquals(SoldierOrder.ALBA, enemySpec.order)
        assertEquals(ArmorStyle.CAMPANA, enemySpec.armorStyle)
    }

    @Test
    fun resultadoYultimaJugadaSeDescribenEnEspanol() {
        assertEquals(
            "¡Victoria!",
            describeOutcome(GameOutcome.Checkmate(Side.WHITE))?.headline
        )
        assertEquals(
            "Derrota",
            describeOutcome(GameOutcome.Checkmate(Side.BLACK))?.headline
        )
        val draw = describeOutcome(GameOutcome.Draw(DrawReason.STALEMATE))
        assertEquals("Tablas", draw?.headline)
        assertTrue(draw?.detail?.contains("Ahogado") == true)
        val variant = describeOutcome(
            GameOutcome.VariantVictory(VariantVictoryReason.ENEMY_SURRENDERED)
        )
        assertEquals("¡Victoria!", variant?.headline)
        assertTrue(variant?.detail?.contains("se rinde") == true)

        val kingdom = ArmyFactory.createKingdom("Nébrya", SoldierOrder.ONICE, foundedAtEpochMs = 1L)
        val match = MatchFactory.createMatch(MatchScenario.CLASSIC_LOCAL, kingdom, "m1")
        val moved = MatchEngine.applyMove(match, Move(Square.fromAlgebraic("e2"), Square.fromAlgebraic("e4")))
        val lastMoveText = lastMoveDescription(moved, kingdom)
        assertEquals("Última jugada: Mara de e2 a e4", lastMoveText)
    }

    @Test
    fun catalogoResuelveVariantesAusentesConRespaldoPorClase() {
        val gala = SoldierSpriteSpec(SoldierOrder.ONICE, SoldierClass.PAWN, ArmorStyle.GALA)
        assertEquals("onice_raso_gala", SpriteCatalog.fallbackKey(gala, setOf("onice_raso_gala")))
        assertEquals("onice_raso_campana", SpriteCatalog.fallbackKey(gala, setOf("onice_raso_campana")))
        assertEquals("alba_raso_campana", SpriteCatalog.fallbackKey(gala, setOf("alba_raso_campana")))
        assertEquals(null, SpriteCatalog.fallbackKey(gala, emptySet()))
    }

    @Test
    fun avisosDeTableroYAtajoDeEnroqueFuncionanCorrectamente() {
        val castlePos = ChessRules.fromFen("4k3/8/8/8/8/8/8/R3K2R w KQ - 0 1")
        val castleOutcome = ChessRules.evaluateOutcome(castlePos)

        // Al seleccionar el rey con enroque disponible aparece aviso claro
        val kingNotice = explainBoardSelection(
            position = castlePos,
            outcome = castleOutcome,
            selectedSquare = Square.fromAlgebraic("e1"),
            canInteract = true,
            aiThinking = false
        )
        assertTrue(kingNotice?.message?.contains("Enroque disponible") == true)

        // Tocar rey (e1) y luego torre (h1) ejecuta enroque corto
        val tapCastleShort = handleBoardSquareTap(
            position = castlePos,
            outcome = castleOutcome,
            currentSelection = Square.fromAlgebraic("e1"),
            tappedSquare = Square.fromAlgebraic("h1"),
            canInteract = true,
            aiThinking = false
        )
        assertTrue(tapCastleShort is BoardTapResult.ExecuteMove)
        assertTrue((tapCastleShort as BoardTapResult.ExecuteMove).move.isCastling)
        assertEquals("g1", tapCastleShort.move.to.algebraic)

        // Tocar casilla vacía sin selección muestra aviso
        val emptyTap = handleBoardSquareTap(
            position = castlePos,
            outcome = castleOutcome,
            currentSelection = null,
            tappedSquare = Square.fromAlgebraic("d4"),
            canInteract = true,
            aiThinking = false
        )
        assertTrue(emptyTap is BoardTapResult.Select)
        assertTrue((emptyTap as BoardTapResult.Select).notice?.message?.contains("vacía") == true)

        // Enroque bloqueado por casilla atacada explica el motivo
        val attackedCastlePos = ChessRules.fromFen("4kr2/8/8/8/8/8/8/R3K2R w KQ - 0 1")
        val attackedNotice = explainIllegalBoardMove(
            position = attackedCastlePos,
            outcome = ChessRules.evaluateOutcome(attackedCastlePos),
            from = Square.fromAlgebraic("e1"),
            to = Square.fromAlgebraic("g1"),
            canInteract = true,
            aiThinking = false
        )
        assertTrue(attackedNotice.isWarning)
        assertTrue(attackedNotice.message.contains("pasaría por f1"))

        // Torre bloqueada en línea recta indica exactamente qué casilla bloquea el paso
        val rookBlockedPos = ChessRules.fromFen("4k3/8/8/8/8/8/P7/R3K3 w - - 0 1")
        val rookBlockedNotice = explainIllegalBoardMove(
            position = rookBlockedPos,
            outcome = ChessRules.evaluateOutcome(rookBlockedPos),
            from = Square.fromAlgebraic("a1"),
            to = Square.fromAlgebraic("a5"),
            canInteract = true,
            aiThinking = false
        )
        assertTrue(rookBlockedNotice.isWarning)
        assertTrue(rookBlockedNotice.message.contains("a2"))
        assertTrue(rookBlockedNotice.message.contains("bloqueando"))

        // Torre libre en línea recta sí puede moverse en cualquier dirección ortogonal
        val rookFreePos = ChessRules.fromFen("4k3/8/8/8/3R4/8/8/4K3 w - - 0 1")
        val rookFreeOutcome = ChessRules.evaluateOutcome(rookFreePos)
        for (target in listOf("d8", "d1", "a4", "h4")) {
            val tap = handleBoardSquareTap(
                position = rookFreePos,
                outcome = rookFreeOutcome,
                currentSelection = Square.fromAlgebraic("d4"),
                tappedSquare = Square.fromAlgebraic(target),
                canInteract = true,
                aiThinking = false
            )
            assertTrue(tap is BoardTapResult.ExecuteMove, "La torre en d4 debe poder moverse a $target")
        }
    }

    @Test
    fun toqueDuranteAnimacionSeAsientaSinResolverCasillaEquivocada() {
        val move = Move(Square.fromAlgebraic("e2"), Square.fromAlgebraic("e4"))
        val total = boardMoveAnimationTotalMs(attack = false)
        assertEquals(420L, total)
        assertTrue(isBoardMoveAnimationPending(elapsedMs = 0L, totalMs = total, lastMove = move, reducedMotion = false))
        assertTrue(isBoardMoveAnimationPending(elapsedMs = total - 1, totalMs = total, lastMove = move, reducedMotion = false))
        assertFalse(isBoardMoveAnimationPending(elapsedMs = total, totalMs = total, lastMove = move, reducedMotion = false))
        assertFalse(isBoardMoveAnimationPending(elapsedMs = 100L, totalMs = total, lastMove = move, reducedMotion = true))
        assertFalse(isBoardMoveAnimationPending(elapsedMs = 100L, totalMs = total, lastMove = null, reducedMotion = false))
        assertEquals(0f, boardMoveAnimationProgress(0L))
        assertEquals(0.5f, boardMoveAnimationProgress(210L))
        assertEquals(1f, boardMoveAnimationProgress(420L))
        assertEquals(1, boardMoveAnimationFrame(0L))
        assertEquals(5, boardMoveAnimationFrame(400L))
        assertEquals(0, boardMoveAnimationFrame(420L))
    }

    @Test
    fun animacionDeAtaqueOcurreTrasElDesplazamientoYReconstruyeLaCapturaAlPaso() {
        val move = Move(Square.fromAlgebraic("d1"), Square.fromAlgebraic("d8"))
        val noAttack = boardMoveAnimationTotalMs(attack = false)
        val withAttack = boardMoveAnimationTotalMs(attack = true)
        assertEquals(740L, withAttack)
        assertFalse(isBoardMoveAnimationPending(elapsedMs = noAttack, totalMs = noAttack, lastMove = move, reducedMotion = false))
        assertTrue(isBoardMoveAnimationPending(elapsedMs = noAttack, totalMs = withAttack, lastMove = move, reducedMotion = false))
        assertTrue(isBoardMoveAnimationPending(elapsedMs = withAttack - 1, totalMs = withAttack, lastMove = move, reducedMotion = false))
        assertFalse(isBoardMoveAnimationPending(elapsedMs = withAttack, totalMs = withAttack, lastMove = move, reducedMotion = false))
        assertNull(boardAttackAnimationProgress(BOARD_MOVE_ANIMATION_MS - 1, attack = true))
        assertEquals(0f, boardAttackAnimationProgress(BOARD_MOVE_ANIMATION_MS, attack = true))
        assertEquals(0.5f, boardAttackAnimationProgress(BOARD_MOVE_ANIMATION_MS + 160L, attack = true))
        assertEquals(1f, boardAttackAnimationProgress(withAttack, attack = true))
        assertNull(boardAttackAnimationProgress(BOARD_MOVE_ANIMATION_MS + 10L, attack = false))
        assertEquals(0f to -1f, attackLungeDirection(move, null, isCapture = true, boardFlipped = false))
        assertEquals(0f to 1f, attackLungeDirection(move, null, isCapture = true, boardFlipped = true))

        val enPassant = MatchState(
            matchId = "ep_anim",
            scenario = MatchScenario.CLASSIC_LOCAL,
            variant = com.ajedrezrpg.shared.domain.chess.GameVariant.CLASSIC,
            initialFen = "4k3/8/8/3pP3/8/8/8/4K3 w - d6 0 1",
            initialWhiteIdsBySquare = mapOf("e1" to "king_e1", "e5" to "pawn_e5"),
            initialBlackIdsBySquare = mapOf("e8" to "enemy_king_e8", "d5" to "enemy_pawn_d5")
        )
        val after = MatchEngine.applyMove(
            enPassant,
            Move(Square.fromAlgebraic("e5"), Square.fromAlgebraic("d6"))
        )
        val captured = capturedUnitForLastMove(after)
        assertNotNull(captured)
        assertEquals(Square.fromAlgebraic("d5"), captured.square)
        assertEquals(Side.BLACK, captured.piece.side)
        assertEquals(PieceKind.PAWN, captured.piece.kind)
    }

    @Test
    fun movimientosLegalesDePeonAlPasoYEnroqueSonIntuitivos() {
        // Captura al paso tocando peón origen y casilla destino vacía.
        val epPos = ChessRules.fromFen("4k3/8/8/3pP3/8/8/8/4K3 w - d6 0 1")
        val epOutcome = ChessRules.evaluateOutcome(epPos)
        val epTap = handleBoardSquareTap(
            position = epPos,
            outcome = epOutcome,
            currentSelection = Square.fromAlgebraic("e5"),
            tappedSquare = Square.fromAlgebraic("d6"),
            canInteract = true,
            aiThinking = false
        )
        val epMove = (epTap as BoardTapResult.ExecuteMove).move
        assertTrue(epMove.isEnPassant)
        assertEquals("e5d6", epMove.uci)

        // Tocar un peón que corona y luego la casilla de promoción pide elegir pieza.
        val promoPos = ChessRules.fromFen("7k/4P3/8/8/8/8/8/4K3 w - - 0 1")
        val promoOutcome = ChessRules.evaluateOutcome(promoPos)
        val promoSelect = handleBoardSquareTap(
            position = promoPos,
            outcome = promoOutcome,
            currentSelection = null,
            tappedSquare = Square.fromAlgebraic("e7"),
            canInteract = true,
            aiThinking = false
        )
        assertEquals(Square.fromAlgebraic("e7"), (promoSelect as BoardTapResult.Select).square)
        val promoRequest = handleBoardSquareTap(
            position = promoPos,
            outcome = promoOutcome,
            currentSelection = Square.fromAlgebraic("e7"),
            tappedSquare = Square.fromAlgebraic("e8"),
            canInteract = true,
            aiThinking = false
        )
        assertTrue(promoRequest is BoardTapResult.RequestPromotion)
        assertEquals("e7", (promoRequest as BoardTapResult.RequestPromotion).from.algebraic)
        assertEquals("e8", promoRequest.to.algebraic)

        // Un destino ilegal mantiene la selección y explica el motivo.
        val illegalTap = handleBoardSquareTap(
            position = epPos,
            outcome = epOutcome,
            currentSelection = Square.fromAlgebraic("e5"),
            tappedSquare = Square.fromAlgebraic("e7"),
            canInteract = true,
            aiThinking = false
        )
        val kept = illegalTap as BoardTapResult.Select
        assertEquals(Square.fromAlgebraic("e5"), kept.square)
        assertTrue(kept.notice?.isWarning == true)
        assertTrue(kept.notice?.message?.contains("peón") == true)
    }

    @Test
    fun avisosDePeonYDeTurnoExplicanConClaridad() {
        val pos = ChessRules.fromFen("4k3/8/8/8/8/4p3/4P3/4K3 w - - 0 1")
        val outcome = ChessRules.evaluateOutcome(pos)
        val blocked = explainIllegalBoardMove(
            position = pos,
            outcome = outcome,
            from = Square.fromAlgebraic("e2"),
            to = Square.fromAlgebraic("e3"),
            canInteract = true,
            aiThinking = false
        )
        assertTrue(blocked.isWarning)
        assertTrue(blocked.message.contains("ocupada"))

        val emptyDiagonal = ChessRules.fromFen("4k3/8/8/8/8/8/4P3/4K3 w - - 0 1")
        val emptyCapture = explainIllegalBoardMove(
            position = emptyDiagonal,
            outcome = ChessRules.evaluateOutcome(emptyDiagonal),
            from = Square.fromAlgebraic("e2"),
            to = Square.fromAlgebraic("d3"),
            canInteract = true,
            aiThinking = false
        )
        assertTrue(emptyCapture.message.contains("no hay pieza enemiga"))

        val doublePushBlocked = explainIllegalBoardMove(
            position = emptyDiagonal,
            outcome = ChessRules.evaluateOutcome(emptyDiagonal),
            from = Square.fromAlgebraic("e2"),
            to = Square.fromAlgebraic("e5"),
            canInteract = true,
            aiThinking = false
        )
        assertTrue(doublePushBlocked.message.contains("solo avanza"))

        // El doble avance con una pieza en la casilla intermedia señala el bloqueo real.
        val blockedDoublePos = ChessRules.fromFen("4k3/8/8/8/8/4n3/4P3/4K3 w - - 0 1")
        val blockedDouble = explainIllegalBoardMove(
            position = blockedDoublePos,
            outcome = ChessRules.evaluateOutcome(blockedDoublePos),
            from = Square.fromAlgebraic("e2"),
            to = Square.fromAlgebraic("e4"),
            canInteract = true,
            aiThinking = false
        )
        assertTrue(blockedDouble.isWarning)
        assertTrue(blockedDouble.message.contains("e3"))
        assertTrue(blockedDouble.message.contains("bloqueando"))

        val notYourTurn = explainBoardSelection(
            position = emptyDiagonal,
            outcome = ChessRules.evaluateOutcome(emptyDiagonal),
            selectedSquare = Square.fromAlgebraic("e2"),
            canInteract = false,
            aiThinking = false
        )
        assertEquals("No es tu turno.", notYourTurn?.message)
        assertTrue(notYourTurn?.isWarning == true)
    }
}
