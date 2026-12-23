package com.ajedrezrpg.shared.data

import com.ajedrezrpg.shared.domain.army.ArmyFactory
import com.ajedrezrpg.shared.domain.army.SoldierOrder
import com.ajedrezrpg.shared.domain.campaign.CampaignChapter
import com.ajedrezrpg.shared.domain.campaign.CampaignEngine
import com.ajedrezrpg.shared.domain.campaign.CampaignRoster
import com.ajedrezrpg.shared.domain.campaign.CampaignState
import com.ajedrezrpg.shared.domain.campaign.CampaignStatus
import com.ajedrezrpg.shared.domain.chess.Move
import com.ajedrezrpg.shared.domain.chess.PieceKind
import com.ajedrezrpg.shared.domain.chess.Square
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class CampaignCodecTest {

    private val kingdom = ArmyFactory.createKingdom("Nébrya", SoldierOrder.ONICE, foundedAtEpochMs = 1L)

    @Test
    fun idaYVueltaConservaExpedicionCompletaYBatallaActiva() {
        val initial = CampaignEngine.startCampaign(kingdom, "codec_campaign")
        val moved = CampaignEngine.applyMove(
            initial,
            Move(Square.fromAlgebraic("d2"), Square.fromAlgebraic("d4"))
        )
        assertNotNull(moved)
        val flipped = CampaignEngine.toggleBoardFlipped(moved)
        val roundTrip = CampaignCodec.decodeCampaign(CampaignCodec.encodeCampaign(flipped))
        assertEquals(flipped, roundTrip)
        assertEquals(flipped.roster, roundTrip.roster)
        assertEquals(flipped.activeBattle, roundTrip.activeBattle)
        assertTrue(roundTrip.activeBattle?.boardFlipped == true)
        assertTrue(CampaignEngine.validateState(roundTrip).isEmpty())
    }

    @Test
    fun idaYVueltaConservaPromocionesBajasYPrisioneros() {
        val base = CampaignRoster.fromKingdom(kingdom)
        val roster = CampaignRoster(
            base.soldiers.map { soldier ->
                when (soldier.soldierId) {
                    "pawn_e2" -> soldier.copy(currentKind = PieceKind.QUEEN)
                    "pawn_a2" -> soldier.copy(alive = false)
                    "pawn_b2" -> soldier.copy(currentKind = PieceKind.KNIGHT, alive = true)
                    else -> soldier
                }
            }
        )
        val state = CampaignState(
            campaignId = "campaign_roster",
            chapter = CampaignChapter.CHAPTER_III,
            status = CampaignStatus.ACTIVE,
            roster = roster,
            chapterStartRoster = CampaignRoster.fromKingdom(kingdom),
            prisoners = setOf("cap1_isolde", "cap3_pawn_e7"),
            chapterStartPrisoners = setOf("cap1_isolde"),
            completedChapters = setOf(CampaignChapter.CHAPTER_I, CampaignChapter.CHAPTER_II),
            activeBattle = null,
            resolution = null,
            revision = 17L
        )
        val decoded = CampaignCodec.decodeCampaign(CampaignCodec.encodeCampaign(state))
        assertEquals(state, decoded)
        val promoted = decoded.roster.soldierById("pawn_e2")
        assertNotNull(promoted)
        assertEquals("e2", promoted.originSquare)
        assertEquals(PieceKind.QUEEN, promoted.currentKind)
        assertEquals(PieceKind.PAWN, promoted.originalKind)
        assertTrue(promoted.isPromoted)
        assertTrue(decoded.prisoners.containsAll(decoded.chapterStartPrisoners))
    }

    @Test
    fun datosCorruptosSeRechazanSinAceptarExpedicionesInvalidas() {
        val encoded = CampaignCodec.encodeCampaign(CampaignEngine.startCampaign(kingdom))
        assertFailsWith<IllegalArgumentException> {
            CampaignCodec.decodeCampaign(encoded.copy(chapterId = "chapter_unknown"))
        }
        assertFailsWith<IllegalArgumentException> {
            CampaignCodec.decodeCampaign(encoded.copy(status = "UNKNOWN"))
        }
        assertFailsWith<IllegalArgumentException> {
            CampaignCodec.decodeCampaign(encoded.copy(resolution = "UNKNOWN"))
        }
        assertFailsWith<IllegalArgumentException> {
            CampaignCodec.decodeCampaign(encoded.copy(rosterSerialized = "soldado_corrupto"))
        }
        assertFailsWith<IllegalArgumentException> {
            CampaignCodec.decodeRoster("king_e1|e1|KING|KING|maybe")
        }
        assertFailsWith<IllegalArgumentException> {
            CampaignCodec.decodeRoster("king_e1|e1|PAWN_NOT|PAWN|1")
        }
        assertFailsWith<IllegalArgumentException> {
            CampaignCodec.decodeBattle("solo\ncampos")
        }
        assertFailsWith<IllegalArgumentException> {
            CampaignCodec.decodeChapters("chapter_1;chapter_99")
        }
    }
}
