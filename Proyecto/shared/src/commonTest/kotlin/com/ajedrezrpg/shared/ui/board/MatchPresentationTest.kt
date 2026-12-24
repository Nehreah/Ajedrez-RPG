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
import com.ajedrezrpg.shared.domain.chess.Move
import com.ajedrezrpg.shared.domain.chess.PieceId
import com.ajedrezrpg.shared.domain.chess.PieceKind
import com.ajedrezrpg.shared.domain.chess.Side
import com.ajedrezrpg.shared.domain.chess.Square
import com.ajedrezrpg.shared.domain.chess.VariantVictoryReason
import kotlin.test.Test
import kotlin.test.assertEquals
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
}
