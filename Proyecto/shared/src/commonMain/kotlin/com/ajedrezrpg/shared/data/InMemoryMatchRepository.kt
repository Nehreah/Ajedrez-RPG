package com.ajedrezrpg.shared.data

import com.ajedrezrpg.shared.domain.chess.MatchRepository
import com.ajedrezrpg.shared.domain.chess.MatchState

/**
 * Implementación en memoria de [MatchRepository] para pruebas comunes y JVM.
 * En Android se sustituye por la implementación Room.
 */
class InMemoryMatchRepository(
    initialMatch: MatchState? = null
) : MatchRepository {

    private var current: MatchState? = initialMatch

    override suspend fun loadActiveMatch(): MatchState? = current

    override suspend fun saveActiveMatch(match: MatchState) {
        current = match
    }

    override suspend fun clearActiveMatch() {
        current = null
    }
}
