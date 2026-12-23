package com.ajedrezrpg.shared.domain.chess

import kotlin.test.*
import com.ajedrezrpg.shared.domain.army.*

class DuelRulesTest {
    private val profile = ArmyFactory.createKingdom("Nébrya", SoldierOrder.ONICE)
    private val white = DuelRules.decode(DuelRules.roster(profile), Side.WHITE)
    private val black = DuelRules.decode(DuelRules.roster(profile), Side.BLACK)
    private val initial = DuelRules.start(white, black)

    @Test fun independentIdentitiesAndBlackOrientation() {
        val position = MatchEngine.position(initial)
        assertEquals(32, (initial.initialWhiteIdsBySquare.values + initial.initialBlackIdsBySquare.values).toSet().size)
        assertEquals("BLACKe2", position.board[Square.fromAlgebraic("e7")]?.id?.value)
        assertEquals(white.soldierById("WHITEe2")?.name, black.soldierById("BLACKe2")?.name)
        assertFails { DuelRules.decode("invalid", Side.BLACK) }
    }

    @Test fun rejectIllegalWrongTurnDuplicateAndSkipped() {
        assertFails { DuelRules.play(initial, Side.WHITE, 0, "e2e5") }
        assertFails { DuelRules.play(initial, Side.BLACK, 0, "e2e4") }
        assertFails { DuelRules.play(initial, Side.WHITE, 1, "e2e4") }
        val next = DuelRules.play(initial, Side.WHITE, 0, "e2e4")
        assertFails { DuelRules.play(next, Side.WHITE, 0, "e2e4") }
        assertFails { DuelRules.play(next, Side.BLACK, 0, "e7e5") }
    }

    @Test fun recoverOnlyOneMissingMoveWithCommonPrefix() {
        val seen = listOf("e2e4")
        val next = DuelRules.play(initial, Side.WHITE, 0, seen.single())
        assertEquals(next, DuelRules.resume(initial, emptyList(), seen, Side.WHITE))
        assertEquals(next, DuelRules.resume(next, seen, emptyList(), Side.BLACK))
        assertEquals(next, DuelRules.resume(next, seen, seen, Side.WHITE))
        assertFails { DuelRules.resume(next, seen, listOf("d2d4"), Side.WHITE) }
        assertFails { DuelRules.resume(initial, emptyList(), seen, Side.BLACK) }
        assertFails { DuelRules.resume(initial, emptyList(), seen + "e7e5", Side.WHITE) }
    }

    @Test fun identicalMateOnBothPhones() {
        var a = initial
        var b = initial.copy(boardFlipped = true)
        for ((i, move) in listOf("f2f3","e7e5","g2g4","d8h4").withIndex()) {
            val turn = if (i % 2 == 0) Side.WHITE else Side.BLACK
            a = DuelRules.play(a, turn, i.toLong(), move)
            b = DuelRules.play(b, turn, i.toLong(), move)
        }
        assertEquals(a.moveHistory, b.moveHistory)
        assertEquals(GameOutcome.Checkmate(Side.BLACK), MatchEngine.outcome(b))
        assertFails { DuelRules.play(a, Side.WHITE, 4, "a2a3") }
    }
}
