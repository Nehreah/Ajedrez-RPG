package com.ajedrezrpg.shared.domain.campaign

import com.ajedrezrpg.shared.domain.army.ArmyFactory
import com.ajedrezrpg.shared.domain.army.KingdomProfile
import com.ajedrezrpg.shared.domain.army.SoldierOrder
import com.ajedrezrpg.shared.domain.chess.ChessRules
import com.ajedrezrpg.shared.domain.chess.DrawClaim
import com.ajedrezrpg.shared.domain.chess.GameOutcome
import com.ajedrezrpg.shared.domain.chess.GameVariant
import com.ajedrezrpg.shared.domain.chess.MatchFactory
import com.ajedrezrpg.shared.domain.chess.MatchScenario
import com.ajedrezrpg.shared.domain.chess.MatchState
import com.ajedrezrpg.shared.domain.chess.Move
import com.ajedrezrpg.shared.domain.chess.PieceKind
import com.ajedrezrpg.shared.domain.chess.Side
import com.ajedrezrpg.shared.domain.chess.Square
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CampaignEngineTest {

    private val kingdom: KingdomProfile =
        ArmyFactory.createKingdom("Nébrya", SoldierOrder.ONICE, foundedAtEpochMs = 1L)

    @Test
    fun capitulosTienenFormacionesReglasYPosicionesValidas() {
        val state = CampaignEngine.startCampaign(kingdom, "campaign_test")
        assertEquals(CampaignChapter.CHAPTER_I, state.chapter)
        assertEquals(CampaignStatus.ACTIVE, state.status)
        assertEquals(16, state.roster.aliveCount)
        assertTrue(CampaignEngine.validateState(state).isEmpty())

        val positionI = CampaignEngine.position(state)
        assertEquals(Side.WHITE, positionI.sideToMove)
        assertEquals(GameVariant.NO_ENEMY_KING, positionI.variant)
        assertEquals(16, positionI.board.piecesOf(Side.WHITE).size)
        assertEquals(3, positionI.board.piecesOf(Side.BLACK).size)
        assertEquals("cap1_isolde", positionI.board[Square.fromAlgebraic("d8")]?.id?.value)
        assertEquals(PieceKind.QUEEN, positionI.board[Square.fromAlgebraic("d8")]?.kind)
        assertEquals("cap1_knight_b8", positionI.board[Square.fromAlgebraic("b8")]?.id?.value)
        assertEquals("cap1_knight_g8", positionI.board[Square.fromAlgebraic("g8")]?.id?.value)
        assertTrue(CampaignEngine.outcome(state, positionI) is GameOutcome.Ongoing)

        val roster = state.roster
        val battleII = CampaignEngine.createChapterBattle(roster, CampaignChapter.CHAPTER_II, "b2")
        val posII = MatchFactory.reconstructPosition(battleII)
        assertEquals(GameVariant.NO_ENEMY_KING, posII.variant)
        assertEquals("cap2_severin", posII.board[Square.fromAlgebraic("a8")]?.id?.value)
        assertEquals("cap2_rook_h8", posII.board[Square.fromAlgebraic("h8")]?.id?.value)
        assertEquals("cap2_bishop_c8", posII.board[Square.fromAlgebraic("c8")]?.id?.value)
        assertEquals(3, posII.board.piecesOf(Side.BLACK).size)

        val battleIII = CampaignEngine.createChapterBattle(roster, CampaignChapter.CHAPTER_III, "b3")
        val posIII = MatchFactory.reconstructPosition(battleIII)
        assertEquals("cap3_bishop_f8", posIII.board[Square.fromAlgebraic("f8")]?.id?.value)
        for (file in 'a'..'h') {
            assertEquals(
                "cap3_pawn_${file}7",
                posIII.board[Square.fromAlgebraic("${file}7")]?.id?.value
            )
        }
        assertEquals(9, posIII.board.piecesOf(Side.BLACK).size)
        assertEquals(GameVariant.NO_ENEMY_KING, posIII.variant)

        val battleIV = CampaignEngine.createChapterBattle(roster, CampaignChapter.CHAPTER_IV, "b4")
        val posIV = MatchFactory.reconstructPosition(battleIV)
        assertEquals(GameVariant.CLASSIC, posIV.variant)
        assertEquals(16, posIV.board.piecesOf(Side.BLACK).size)
        assertEquals("cap4_oswald", posIV.board[Square.fromAlgebraic("e8")]?.id?.value)
        assertTrue(posIV.castlingRights.whiteKingSide)
        assertTrue(posIV.castlingRights.whiteQueenSide)
        assertTrue(posIV.castlingRights.blackKingSide)
        assertTrue(posIV.castlingRights.blackQueenSide)
        assertEquals(0, posIV.halfMoveClock)
        assertEquals(1, posIV.fullMoveNumber)
        assertEquals(null, posIV.enPassantTarget)
        assertTrue(CampaignEngine.outcome(CampaignState("x", CampaignChapter.CHAPTER_IV, CampaignStatus.ACTIVE, roster, activeBattle = battleIV), posIV) is GameOutcome.Ongoing)
    }

    @Test
    fun capturaRegistraBajaYPrisioneroSinDuplicadosYNoReaparece() {
        val roster = rosterAlive("king_e1", "queen_d1")
        val battle = customBattle(
            fen = "3q4/8/8/8/8/8/8/3QK3 w - - 0 1",
            variant = GameVariant.NO_ENEMY_KING,
            whiteIds = mapOf("e1" to "king_e1", "d1" to "queen_d1"),
            blackIds = mapOf("d8" to "cap1_isolde")
        )
        val state = CampaignState(
            campaignId = "cap_test",
            chapter = CampaignChapter.CHAPTER_I,
            status = CampaignStatus.ACTIVE,
            roster = roster,
            chapterStartRoster = roster,
            activeBattle = battle
        )
        assertTrue(CampaignEngine.validateState(state).isEmpty())

        val next = CampaignEngine.applyMove(
            state,
            Move(Square.fromAlgebraic("d1"), Square.fromAlgebraic("d8"))
        )
        assertNotNull(next)
        assertEquals(setOf("cap1_isolde"), next.prisoners)
        assertEquals(CampaignBattleResolution.CHAPTER_CLEARED, next.resolution)
        assertTrue(CampaignChapter.CHAPTER_I in next.completedChapters)
        assertTrue(CampaignEngine.validateState(next).isEmpty())
        assertEquals(roster, next.roster)

        val chapterII = CampaignEngine.nextChapter(next, "cap_test_ch2")
        assertNotNull(chapterII)
        assertEquals(CampaignChapter.CHAPTER_II, chapterII.chapter)
        assertEquals(setOf("cap1_isolde"), chapterII.prisoners)
        assertFalse(
            CampaignEngine.position(chapterII).board.piecesOf(Side.BLACK)
                .any { it.second.id.value == "cap1_isolde" }
        )
        assertTrue(CampaignEngine.validateState(chapterII).isEmpty())
    }

    @Test
    fun rivalSinJugadasSeRindeSinGenerarCautivos() {
        val roster = rosterAlive("king_e1", "knight_b1")
        val battle = customBattle(
            fen = "8/p7/N7/8/8/8/8/4K3 w - - 0 1",
            variant = GameVariant.NO_ENEMY_KING,
            whiteIds = mapOf("e1" to "king_e1", "a6" to "knight_b1"),
            blackIds = mapOf("a7" to "cap1_knight_b8")
        )
        val state = CampaignState(
            campaignId = "surrender",
            chapter = CampaignChapter.CHAPTER_I,
            status = CampaignStatus.ACTIVE,
            roster = roster,
            chapterStartRoster = roster,
            activeBattle = battle
        )
        assertTrue(CampaignEngine.validateState(state).isEmpty())

        val next = CampaignEngine.applyMove(
            state,
            Move(Square.fromAlgebraic("e1"), Square.fromAlgebraic("d1"))
        )
        assertNotNull(next)
        val position = CampaignEngine.position(next)
        assertTrue(CampaignEngine.outcome(next, position) is GameOutcome.VariantVictory)
        assertEquals(CampaignBattleResolution.CHAPTER_CLEARED, next.resolution)
        assertTrue(next.prisoners.isEmpty())
        assertTrue(
            position.board.piecesOf(Side.BLACK).any { it.second.id.value == "cap1_knight_b8" }
        )
    }

    @Test
    fun jaqueMateContraReyAliadoTerminaLaExpedicion() {
        val roster = rosterAlive("king_e1", "pawn_e2", "pawn_f2")
        val battle = customBattle(
            fen = "8/8/8/8/8/8/4q1PP/7K b - - 0 1",
            variant = GameVariant.NO_ENEMY_KING,
            whiteIds = mapOf("h1" to "king_e1", "g2" to "pawn_e2", "h2" to "pawn_f2"),
            blackIds = mapOf("e2" to "cap1_isolde")
        )
        val state = CampaignState(
            campaignId = "mate_loss",
            chapter = CampaignChapter.CHAPTER_I,
            status = CampaignStatus.ACTIVE,
            roster = roster,
            chapterStartRoster = roster,
            activeBattle = battle
        )
        val next = CampaignEngine.applyMove(
            state,
            Move(Square.fromAlgebraic("e2"), Square.fromAlgebraic("f1"))
        )
        assertNotNull(next)
        assertEquals(CampaignStatus.DEFEAT, next.status)
        assertEquals(CampaignBattleResolution.EXPEDITION_DEFEATED, next.resolution)
        assertEquals(0, next.completedChapters.size)
    }

    @Test
    fun soloReyAntesDeIVCierraPorRetirada() {
        val roster = rosterAlive("king_e1")
        val battle = customBattle(
            fen = "4q3/8/8/8/8/8/8/4K3 w - - 0 1",
            variant = GameVariant.NO_ENEMY_KING,
            whiteIds = mapOf("e1" to "king_e1"),
            blackIds = mapOf("e8" to "cap1_isolde")
        )
        val state = CampaignState(
            campaignId = "withdraw",
            chapter = CampaignChapter.CHAPTER_II,
            status = CampaignStatus.ACTIVE,
            roster = roster,
            chapterStartRoster = roster,
            activeBattle = battle
        )
        val next = CampaignEngine.applyMove(
            state,
            Move(Square.fromAlgebraic("e1"), Square.fromAlgebraic("d1"))
        )
        assertNotNull(next)
        assertEquals(CampaignStatus.WITHDRAWN, next.status)
        assertEquals(CampaignBattleResolution.EXPEDITION_WITHDRAWN, next.resolution)
        assertTrue(CampaignEngine.validateState(next).isEmpty())
    }

    @Test
    fun ahogadoAliadoEnVariantePermiteRepetirCapituloYRestaurarRecursos() {
        val fullRoster = CampaignRoster.fromKingdom(kingdom)
        val loneKing = rosterAlive("king_e1")
        val battle = customBattle(
            fen = "8/7p/8/8/8/8/2q5/K7 b - - 0 1",
            variant = GameVariant.NO_ENEMY_KING,
            whiteIds = mapOf("a1" to "king_e1"),
            blackIds = mapOf("c2" to "cap1_isolde", "h7" to "cap1_knight_g8")
        )
        val state = CampaignState(
            campaignId = "stalemate",
            chapter = CampaignChapter.CHAPTER_I,
            status = CampaignStatus.ACTIVE,
            roster = loneKing,
            chapterStartRoster = fullRoster,
            chapterStartPrisoners = emptySet(),
            activeBattle = battle
        )
        assertTrue(CampaignEngine.validateState(state).isEmpty())

        val next = CampaignEngine.applyMove(
            state,
            Move(Square.fromAlgebraic("h7"), Square.fromAlgebraic("h6"))
        )
        assertNotNull(next)
        val outcome = CampaignEngine.outcome(next)
        assertTrue(outcome is GameOutcome.Draw)
        assertEquals(CampaignBattleResolution.REPEAT_CHAPTER, next.resolution)
        assertEquals(CampaignStatus.ACTIVE, next.status)

        val retried = CampaignEngine.retryChapter(next, "repetido")
        assertNotNull(retried)
        assertEquals(CampaignChapter.CHAPTER_I, retried.chapter)
        assertEquals(16, retried.roster.aliveCount)
        assertEquals(fullRoster, retried.roster)
        assertTrue(retried.prisoners.isEmpty())
        assertEquals(null, retried.resolution)
        assertEquals("repetido", retried.activeBattle?.matchId)
        assertEquals(16, CampaignEngine.position(retried).board.piecesOf(Side.WHITE).size)
        assertTrue(CampaignEngine.validateState(retried).isEmpty())
    }

    @Test
    fun promocionConservaClaseYVuelveACasillaDePeonOSeaValidaAlternativa() {
        val base = CampaignRoster.fromKingdom(kingdom)
        val withPromotion = CampaignRoster(
            base.soldiers.map { soldier ->
                when (soldier.soldierId) {
                    "pawn_a2" -> soldier.copy(alive = false)
                    "pawn_e2" -> soldier.copy(currentKind = PieceKind.QUEEN, alive = true)
                    else -> soldier
                }
            }
        )
        val primary = CampaignEngine.createChapterBattle(
            roster = withPromotion,
            chapter = CampaignChapter.CHAPTER_II,
            matchId = "primary"
        )
        val primaryPos = MatchFactory.reconstructPosition(primary)
        val promoted = primaryPos.board[Square.fromAlgebraic("e2")]
        assertEquals("pawn_e2", promoted?.id?.value)
        assertEquals(PieceKind.QUEEN, promoted?.kind)
        assertEquals(15, primaryPos.board.piecesOf(Side.WHITE).size)

        val alternative = CampaignEngine.createChapterBattle(
            roster = withPromotion,
            chapter = CampaignChapter.CHAPTER_II,
            matchId = "alternative",
            forceAlternativeDeployment = true
        )
        val altPos = MatchFactory.reconstructPosition(alternative)
        val altPiece = altPos.board.findPieceById(com.ajedrezrpg.shared.domain.chess.PieceId("pawn_e2"))
        assertNotNull(altPiece)
        assertEquals(PieceKind.QUEEN, altPiece.second.kind)
        assertNotEquals(Square.fromAlgebraic("e2"), altPiece.first)
        assertEquals(15, altPos.board.piecesOf(Side.WHITE).size)
        assertTrue(
            CampaignEngine.validateState(
                CampaignState(
                    campaignId = "alt_check",
                    chapter = CampaignChapter.CHAPTER_II,
                    status = CampaignStatus.ACTIVE,
                    roster = withPromotion,
                    activeBattle = alternative
                )
            ).isEmpty()
        )
    }

    @Test
    fun despliegueReiniciaEnPassantContadoresYEnroqueSegunTorresOriginales() {
        val base = CampaignRoster.fromKingdom(kingdom)
        val withHoles = CampaignRoster(
            base.soldiers.map { soldier ->
                when (soldier.soldierId) {
                    "rook_h1", "pawn_a2" -> soldier.copy(alive = false)
                    else -> soldier
                }
            }
        )
        val battle = CampaignEngine.createChapterBattle(
            roster = withHoles,
            chapter = CampaignChapter.CHAPTER_IV,
            matchId = "holes"
        )
        val position = MatchFactory.reconstructPosition(battle)
        assertFalse(position.castlingRights.whiteKingSide)
        assertTrue(position.castlingRights.whiteQueenSide)
        assertTrue(position.castlingRights.blackKingSide)
        assertTrue(position.castlingRights.blackQueenSide)
        assertEquals(null, position.board[Square.fromAlgebraic("h1")])
        assertEquals(null, position.board[Square.fromAlgebraic("a2")])
        assertEquals("pawn_h2", position.board[Square.fromAlgebraic("h2")]?.id?.value)
        assertEquals(14, position.board.piecesOf(Side.WHITE).size)
        assertEquals(null, position.enPassantTarget)
        assertEquals(0, position.halfMoveClock)
        assertEquals(1, position.fullMoveNumber)
    }

    @Test
    fun peonEnemigoPromovidoMantieneIdYSeRegistraUnaSolaVezComoPrisionero() {
        val roster = rosterAlive("king_e1", "queen_d1")
        val battle = customBattle(
            fen = "8/8/8/8/8/8/4p3/KQ6 b - - 0 1",
            variant = GameVariant.NO_ENEMY_KING,
            whiteIds = mapOf("a1" to "king_e1", "b1" to "queen_d1"),
            blackIds = mapOf("e2" to "cap3_pawn_e7")
        )
        val state = CampaignState(
            campaignId = "promo_enemy",
            chapter = CampaignChapter.CHAPTER_III,
            status = CampaignStatus.ACTIVE,
            roster = roster,
            chapterStartRoster = roster,
            activeBattle = battle
        )
        assertTrue(CampaignEngine.validateState(state).isEmpty())

        val promoted = CampaignEngine.applyMove(
            state,
            Move(
                from = Square.fromAlgebraic("e2"),
                to = Square.fromAlgebraic("e1"),
                promotion = PieceKind.QUEEN
            )
        )
        assertNotNull(promoted)
        val promotedPiece = CampaignEngine.position(promoted)
            .board[Square.fromAlgebraic("e1")]
        assertEquals("cap3_pawn_e7", promotedPiece?.id?.value)
        assertEquals(PieceKind.QUEEN, promotedPiece?.kind)
        assertTrue(promoted.prisoners.isEmpty())

        val captured = CampaignEngine.applyMove(
            promoted,
            Move(Square.fromAlgebraic("b1"), Square.fromAlgebraic("e1"))
        )
        assertNotNull(captured)
        assertEquals(setOf("cap3_pawn_e7"), captured.prisoners)
        assertEquals(CampaignBattleResolution.CHAPTER_CLEARED, captured.resolution)
        assertTrue(CampaignEngine.validateState(captured).isEmpty())
    }

    @Test
    fun promocionAliadaConservaClaseEnLaExpedicionYVuelveASuCasillaOriginal() {
        val roster = rosterAlive("king_e1", "pawn_e2")
        val battle = customBattle(
            fen = "6n1/4P3/8/8/8/8/8/K7 w - - 0 1",
            variant = GameVariant.NO_ENEMY_KING,
            whiteIds = mapOf("a1" to "king_e1", "e7" to "pawn_e2"),
            blackIds = mapOf("g8" to "cap1_knight_g8")
        )
        val state = CampaignState(
            campaignId = "promo_white",
            chapter = CampaignChapter.CHAPTER_I,
            status = CampaignStatus.ACTIVE,
            roster = roster,
            chapterStartRoster = roster,
            activeBattle = battle
        )
        assertTrue(CampaignEngine.validateState(state).isEmpty())

        val promoted = CampaignEngine.applyMove(
            state,
            Move(
                from = Square.fromAlgebraic("e7"),
                to = Square.fromAlgebraic("e8"),
                promotion = PieceKind.QUEEN
            )
        )
        assertNotNull(promoted)
        val soldier = promoted.roster.soldierById("pawn_e2")
        assertNotNull(soldier)
        assertEquals(PieceKind.PAWN, soldier.originalKind)
        assertEquals(PieceKind.QUEEN, soldier.currentKind)
        assertEquals("e2", soldier.originSquare)
        assertTrue(CampaignEngine.validateState(promoted).isEmpty())

        val nextBattle = CampaignEngine.createChapterBattle(
            promoted.roster,
            CampaignChapter.CHAPTER_II,
            "promo_next"
        )
        val nextPosition = MatchFactory.reconstructPosition(nextBattle)
        val redeployed = nextPosition.board[Square.fromAlgebraic("e2")]
        assertEquals("pawn_e2", redeployed?.id?.value)
        assertEquals(PieceKind.QUEEN, redeployed?.kind)
        val stateNext = promoted.copy(
            chapter = CampaignChapter.CHAPTER_II,
            activeBattle = nextBattle,
            resolution = null
        )
        assertTrue(CampaignEngine.validateState(stateNext).isEmpty())
    }

    @Test
    fun terceraRepeticionEnVariantePermiteReclamarTablasYRepetirCapitulo() {
        val roster = rosterAlive("king_e1", "knight_g1")
        val battle = customBattle(
            fen = "6n1/8/8/8/8/8/8/4K1N1 w - - 0 1",
            variant = GameVariant.NO_ENEMY_KING,
            whiteIds = mapOf("e1" to "king_e1", "g1" to "knight_g1"),
            blackIds = mapOf("g8" to "cap1_knight_g8")
        )
        var state = CampaignState(
            campaignId = "threefold",
            chapter = CampaignChapter.CHAPTER_I,
            status = CampaignStatus.ACTIVE,
            roster = roster,
            chapterStartRoster = roster,
            activeBattle = battle
        )
        assertTrue(CampaignEngine.validateState(state).isEmpty())
        val repetitions = listOf(
            "g1f3", "g8f6", "f3g1", "f6g8",
            "g1f3", "g8f6", "f3g1", "f6g8"
        )
        for (uci in repetitions) {
            val from = Square.fromAlgebraic(uci.substring(0, 2))
            val to = Square.fromAlgebraic(uci.substring(2, 4))
            val next = CampaignEngine.applyMove(state, Move(from, to))
            assertNotNull(next, "La repetición $uci debe ser legal.")
            assertNull(next.resolution)
            state = next
        }
        val outcome = CampaignEngine.outcome(state)
        assertTrue(outcome is GameOutcome.Ongoing)
        assertTrue(DrawClaim.THREEFOLD_REPETITION in outcome.claimableDraws)

        val claimed = CampaignEngine.claimDraw(state, DrawClaim.THREEFOLD_REPETITION)
        assertNotNull(claimed)
        assertEquals(CampaignBattleResolution.REPEAT_CHAPTER, claimed.resolution)
        assertTrue(CampaignEngine.validateState(claimed).isEmpty())

        val retried = CampaignEngine.retryChapter(claimed, "retry_threefold")
        assertNotNull(retried)
        assertNull(retried.resolution)
        assertEquals("retry_threefold", retried.activeBattle?.matchId)
        assertEquals(roster, retried.roster)
        assertTrue(CampaignEngine.validateState(retried).isEmpty())
    }

    @Test
    fun tablasEnCapituloIVPorMaterialInsuficienteRepitenCapitulo() {
        val fullRoster = CampaignRoster.fromKingdom(kingdom)
        val loneKing = rosterAlive("king_e1")
        val battleIV = customBattle(
            fen = "7k/8/8/8/8/8/8/K7 w - - 0 1",
            variant = GameVariant.CLASSIC,
            whiteIds = mapOf("a1" to "king_e1"),
            blackIds = mapOf("h8" to "cap4_oswald")
        )
        val state = CampaignState(
            campaignId = "iv_draw",
            chapter = CampaignChapter.CHAPTER_IV,
            status = CampaignStatus.ACTIVE,
            roster = loneKing,
            chapterStartRoster = fullRoster,
            activeBattle = battleIV
        )
        assertTrue(CampaignEngine.validateState(state).isEmpty())

        val moved = CampaignEngine.applyMove(
            state,
            Move(Square.fromAlgebraic("a1"), Square.fromAlgebraic("a2"))
        )
        assertNotNull(moved)
        val outcome = CampaignEngine.outcome(moved)
        assertTrue(outcome is GameOutcome.Draw)
        assertEquals(CampaignBattleResolution.REPEAT_CHAPTER, moved.resolution)
        assertEquals(CampaignStatus.ACTIVE, moved.status)
        assertTrue(moved.completedChapters.isEmpty())

        val retried = CampaignEngine.retryChapter(moved, "retry_iv")
        assertNotNull(retried)
        assertNull(retried.resolution)
        assertEquals(16, retried.roster.aliveCount)
        assertEquals(fullRoster, retried.roster)
        val position = CampaignEngine.position(retried)
        assertEquals(16, position.board.piecesOf(Side.WHITE).size)
        assertEquals(16, position.board.piecesOf(Side.BLACK).size)
        assertTrue(position.castlingRights.whiteKingSide)
        assertTrue(position.castlingRights.whiteQueenSide)
        assertTrue(CampaignEngine.validateState(retried).isEmpty())
    }

    @Test
    fun rivalNuncaCapturaAlReyAliadoEnLaVariante() {
        val battle = customBattle(
            fen = "3q4/8/8/8/8/8/8/3K4 b - - 0 1",
            variant = GameVariant.NO_ENEMY_KING,
            whiteIds = mapOf("d1" to "king_e1"),
            blackIds = mapOf("d8" to "cap1_isolde")
        )
        val position = MatchFactory.reconstructPosition(battle)
        val kingSquare = Square.fromAlgebraic("d1")
        assertTrue(ChessRules.legalMovesFrom(position, Square.fromAlgebraic("d8")).none { it.to == kingSquare })
        assertTrue(ChessRules.legalMoves(position).none { it.to == kingSquare })
    }

    private fun rosterAlive(vararg aliveIds: String): CampaignRoster {
        val base = CampaignRoster.fromKingdom(kingdom)
        val aliveSet = aliveIds.toSet()
        val unknown = aliveSet - base.soldiers.map { it.soldierId }.toSet()
        check(unknown.isEmpty()) { "IDs desconocidos: $unknown" }
        return CampaignRoster(
            base.soldiers.map { soldier ->
                if (soldier.soldierId in aliveSet) {
                    soldier.copy(alive = true, currentKind = soldier.originalKind)
                } else {
                    soldier.copy(alive = false, currentKind = soldier.originalKind)
                }
            }
        )
    }

    private fun customBattle(
        fen: String,
        variant: GameVariant,
        whiteIds: Map<String, String>,
        blackIds: Map<String, String>
    ): MatchState = MatchState(
        matchId = "custom_battle",
        scenario = if (variant == GameVariant.CLASSIC) {
            MatchScenario.CLASSIC_LOCAL
        } else {
            MatchScenario.QUEEN_WITHOUT_CROWN
        },
        variant = variant,
        initialFen = fen,
        initialWhiteIdsBySquare = whiteIds,
        initialBlackIdsBySquare = blackIds
    )
}
