package com.ajedrezrpg.shared.data

import com.ajedrezrpg.shared.domain.chess.DrawReason
import com.ajedrezrpg.shared.domain.chess.MatchFactory
import com.ajedrezrpg.shared.domain.chess.MatchRepository
import com.ajedrezrpg.shared.domain.chess.MatchScenario
import com.ajedrezrpg.shared.domain.chess.MatchState

/**
 * Persistencia Android de la partida activa en Room.
 * Valida siempre el historial antes de devolver o guardar una partida.
 */
class RoomMatchRepository(
    private val dao: MatchDao
) : MatchRepository {

    override suspend fun loadActiveMatch(): MatchState? {
        val entity = dao.getActiveMatch() ?: return null
        val scenario = MatchScenario.entries.firstOrNull { it.id == entity.scenarioId }
        if (scenario == null) {
            dao.deleteActiveMatch()
            return null
        }
        val decoded = runCatching {
            val drawReason = entity.claimedDrawReason?.let { raw ->
                DrawReason.entries.firstOrNull { it.name == raw }
                    ?: error("Motivo de tablas persistido desconocido: $raw")
            }
            val state = MatchState(
                matchId = entity.matchId,
                scenario = scenario,
                variant = scenario.variant,
                initialFen = entity.initialFen,
                initialWhiteIdsBySquare = MatchCodec.decodeSquareIds(entity.whiteIdsSerialized),
                initialBlackIdsBySquare = MatchCodec.decodeSquareIds(entity.blackIdsSerialized),
                moveHistory = MatchCodec.decodeMoves(entity.movesSerialized),
                revision = entity.revision,
                lastMoveUci = entity.lastMoveUci,
                boardFlipped = entity.boardFlipped,
                claimedDrawReason = drawReason
            )
            MatchFactory.reconstructPosition(state)
            state
        }.getOrNull()
        if (decoded == null) {
            dao.deleteActiveMatch()
        }
        return decoded
    }

    override suspend fun saveActiveMatch(match: MatchState) {
        MatchFactory.reconstructPosition(match)
        dao.upsertActiveMatch(
            MatchEntity(
                id = 0,
                matchId = match.matchId,
                scenarioId = match.scenario.id,
                initialFen = match.initialFen,
                whiteIdsSerialized = MatchCodec.encodeSquareIds(match.initialWhiteIdsBySquare),
                blackIdsSerialized = MatchCodec.encodeSquareIds(match.initialBlackIdsBySquare),
                movesSerialized = MatchCodec.encodeMoves(match.moveHistory),
                revision = match.revision,
                lastMoveUci = match.lastMoveUci,
                boardFlipped = match.boardFlipped,
                claimedDrawReason = match.claimedDrawReason?.name
            )
        )
    }

    override suspend fun clearActiveMatch() {
        dao.deleteActiveMatch()
    }
}
