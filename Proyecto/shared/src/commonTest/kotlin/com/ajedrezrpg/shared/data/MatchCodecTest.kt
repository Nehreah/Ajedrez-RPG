package com.ajedrezrpg.shared.data

import com.ajedrezrpg.shared.domain.chess.PieceKind
import com.ajedrezrpg.shared.domain.chess.RecordedMove
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class MatchCodecTest {

    @Test
    fun codificaYDecodificaMapasYJugadas() {
        val ids = mapOf("e1" to "king_e1", "e2" to "pawn_e2", "d8" to "isolde_queen")
        val encodedIds = MatchCodec.encodeSquareIds(ids)
        assertEquals(ids, MatchCodec.decodeSquareIds(encodedIds))

        val moves = listOf(
            RecordedMove(uci = "e2e4", movedPieceId = "pawn_e2"),
            RecordedMove(
                uci = "e4d5",
                movedPieceId = "pawn_e2",
                capturedPieceId = "enemy_pawn_d5"
            ),
            RecordedMove(
                uci = "e7e8q",
                movedPieceId = "pawn_e7",
                promotion = PieceKind.QUEEN
            )
        )
        assertEquals(moves, MatchCodec.decodeMoves(MatchCodec.encodeMoves(moves)))
    }

    @Test
    fun datosVaciosYCorruptosSeManejanDeFormaExplicita() {
        assertEquals(emptyMap(), MatchCodec.decodeSquareIds(""))
        assertEquals(emptyList(), MatchCodec.decodeMoves(""))

        assertFailsWith<IllegalArgumentException> {
            MatchCodec.decodeSquareIds("e2")
        }
        assertFailsWith<IllegalArgumentException> {
            MatchCodec.decodeMoves("e2e4|pawn_e2")
        }
        assertFailsWith<IllegalArgumentException> {
            MatchCodec.decodeMoves("e7e8|pawn_e7||x")
        }
    }
}
