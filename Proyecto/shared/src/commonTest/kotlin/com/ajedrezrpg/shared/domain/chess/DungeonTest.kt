package com.ajedrezrpg.shared.domain.chess

import kotlin.test.*
import com.ajedrezrpg.shared.domain.army.*
import com.ajedrezrpg.shared.domain.campaign.*
import com.ajedrezrpg.shared.domain.words.*

class DungeonTest {
    private val item = Captive("id","I","b","cap1_isolde","Mara",1,"AÑO DÍA","Pista")
    @Test fun accentsAndSpaces() {
        val one = item.guess('á')
        assertEquals("A _ _   _ _ A", one.mask)
        assertEquals(one, one.guess('a'))
        assertEquals(5, one.guess('N').remaining)
        assertEquals(6, one.guess('Ñ').remaining)
        val won = "añoDia".fold(item) { c, k -> c.guess(k) }
        assertEquals(Verdict.PARDON, won.verdict)
        assertEquals(won, won.guess('X'))
    }
    @Test fun finalAttemptAndRepeat() {
        val last = "BCFGH".fold(item) { c, k -> c.guess(k) }
        assertEquals(1, last.remaining)
        assertEquals(last, last.guess('H'))
        val end = last.guess('J')
        assertEquals(Verdict.SENTENCE, end.verdict)
        assertEquals(end, end.guess('A'))
    }
    @Test fun capturesOnlyAfterClosure() {
        val campaign = CampaignEngine.startCampaign(ArmyFactory.createKingdom("Alba", SoldierOrder.ALBA))
        val move = RecordedMove("e2d8", "pawn_e2","cap1_isolde")
        val sample = campaign.copy(prisoners=setOf("cap1_isolde","cap4_oswald"),
            activeBattle=campaign.activeBattle!!.copy(moveHistory=listOf(move)))
        assertTrue(Dungeon.confirmed(sample).isEmpty())
        assertTrue(Dungeon.confirmed(sample.copy(resolution=CampaignBattleResolution.REPEAT_CHAPTER)).isEmpty())
        val closedState = sample.copy(resolution=CampaignBattleResolution.CHAPTER_CLEARED)
        val entry = Dungeon.confirmed(closedState).single()
        assertEquals("pawn_e2",entry.captor)
        assertEquals(1,entry.ply)
        assertEquals(entry,Dungeon.confirmed(closedState).single())
        assertNotEquals(entry.id,Dungeon.confirmed(closedState.copy(campaignId="new")).single().id)
    }
}
