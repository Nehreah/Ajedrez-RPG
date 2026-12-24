package com.ajedrezrpg.shared.ui

import com.ajedrezrpg.shared.data.InMemoryKingdomRepository
import com.ajedrezrpg.shared.data.InMemoryMatchRepository
import com.ajedrezrpg.shared.data.InMemoryPreferencesRepository
import com.ajedrezrpg.shared.domain.army.ArmyFactory
import com.ajedrezrpg.shared.domain.army.SoldierOrder
import com.ajedrezrpg.shared.domain.chess.AiEvaluationRequest
import com.ajedrezrpg.shared.domain.chess.AiEvaluationResult
import com.ajedrezrpg.shared.domain.chess.DrawClaim
import com.ajedrezrpg.shared.domain.chess.DrawReason
import com.ajedrezrpg.shared.domain.chess.GameOutcome
import com.ajedrezrpg.shared.domain.chess.GameVariant
import com.ajedrezrpg.shared.domain.chess.MatchEngine
import com.ajedrezrpg.shared.domain.chess.MatchScenario
import com.ajedrezrpg.shared.domain.chess.MatchState
import com.ajedrezrpg.shared.domain.chess.Move
import com.ajedrezrpg.shared.domain.chess.PieceKind
import com.ajedrezrpg.shared.domain.chess.Side
import com.ajedrezrpg.shared.domain.chess.SimpleChessAi
import com.ajedrezrpg.shared.domain.chess.Square
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MatchFlowTest {

    @Test
    fun partidaGuardaCadaJugadaYRespondeUnaSolaVez() = runBlocking {
        val kingdomRepo = InMemoryKingdomRepository(createKingdom())
        val prefsRepo = InMemoryPreferencesRepository()
        val matchRepo = InMemoryMatchRepository()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val holder = AppStateHolder(
                kingdomRepository = kingdomRepo,
                preferencesRepository = prefsRepo,
                scope = scope,
                clockMs = { 10L },
                matchRepository = matchRepo,
                evaluateAi = { request -> SimpleChessAi.chooseMove(request) }
            )
            holder.initialize()
            assertIs<AppRoute.Army>(holder.state.value.route)

            holder.openMatchSetup()
            assertIs<AppRoute.MatchSetup>(holder.state.value.route)

            holder.startNewMatch(MatchScenario.CLASSIC_LOCAL)
            assertIs<AppRoute.MatchBoard>(holder.state.value.route)
            val initial = holder.state.value.activeMatch
            assertNotNull(initial)
            assertEquals(0L, initial.revision)

            holder.playPlayerMove(Move(Square.fromAlgebraic("e2"), Square.fromAlgebraic("e4")))

            val afterRound = holder.state.value.activeMatch
            assertNotNull(afterRound)
            assertEquals(2, afterRound.moveHistory.size)
            assertEquals(2L, afterRound.revision)
            assertEquals("pawn_e2", afterRound.moveHistory.first().movedPieceId)
            assertFalse(holder.state.value.aiThinking)
            assertEquals(afterRound, matchRepo.loadActiveMatch())
            assertEquals(Side.WHITE, MatchEngine.position(afterRound).sideToMove)

            // No se dispara una segunda respuesta de la IA en turno del jugador.
            holder.retryAiResponse()
            assertEquals(2, holder.state.value.activeMatch?.moveHistory?.size)

            // Intentar mover piezas negras desde la UI del jugador no altera la partida.
            holder.playPlayerMove(Move(Square.fromAlgebraic("e7"), Square.fromAlgebraic("e5")))
            assertEquals(2, holder.state.value.activeMatch?.moveHistory?.size)
            assertNotNull(holder.state.value.errorMessage)

            holder.toggleBoardFlip()
            assertTrue(holder.state.value.activeMatch?.boardFlipped == true)
            assertTrue(matchRepo.loadActiveMatch()?.boardFlipped == true)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun cierreDuranteTurnoRivalSeReanudaConUnaSolaRespuesta() = runBlocking {
        val kingdomRepo = InMemoryKingdomRepository(createKingdom())
        val prefsRepo = InMemoryPreferencesRepository()
        val matchRepo = InMemoryMatchRepository()
        val pendingAi = CompletableDeferred<AiEvaluationResult?>()
        val firstScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val firstHolder = AppStateHolder(
                kingdomRepository = kingdomRepo,
                preferencesRepository = prefsRepo,
                scope = firstScope,
                clockMs = { 10L },
                matchRepository = matchRepo,
                evaluateAi = { pendingAi.await() }
            )
            firstHolder.initialize()
            firstHolder.startNewMatch(MatchScenario.QUEEN_WITHOUT_CROWN)
            firstHolder.playPlayerMove(Move(Square.fromAlgebraic("e2"), Square.fromAlgebraic("e4")))

            assertTrue(firstHolder.state.value.aiThinking)
            val savedDuringRival = matchRepo.loadActiveMatch()
            assertNotNull(savedDuringRival)
            assertEquals(1, savedDuringRival.moveHistory.size)
            assertEquals(1L, savedDuringRival.revision)
            assertEquals(Side.BLACK, MatchEngine.position(savedDuringRival).sideToMove)
            assertEquals(1, firstHolder.state.value.activeMatch?.moveHistory?.size)
        } finally {
            firstScope.cancel()
        }

        val secondScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val reopened = AppStateHolder(
                kingdomRepository = kingdomRepo,
                preferencesRepository = prefsRepo,
                scope = secondScope,
                clockMs = { 99L },
                matchRepository = matchRepo,
                evaluateAi = { request -> SimpleChessAi.chooseMove(request) }
            )
            reopened.initialize()

            assertIs<AppRoute.Army>(reopened.state.value.route)
            assertIs<PendingResume.Match>(reopened.state.value.pendingResume)
            assertFalse(reopened.state.value.aiThinking)
            assertEquals(1, reopened.state.value.activeMatch?.moveHistory?.size)
            assertEquals(1, matchRepo.loadActiveMatch()?.moveHistory?.size)
            assertEquals(Side.BLACK, reopened.state.value.matchPosition?.sideToMove)

            reopened.confirmPendingResume()
            assertIs<AppRoute.MatchBoard>(reopened.state.value.route)
            assertNull(reopened.state.value.pendingResume)
            assertEquals(listOf(AppRoute.Army, AppRoute.MatchSetup), reopened.state.value.backStack)
            val resumed = reopened.state.value.activeMatch
            assertNotNull(resumed)
            assertEquals(2, resumed.moveHistory.size)
            assertEquals(2L, resumed.revision)
            assertFalse(reopened.state.value.aiThinking)
            assertEquals(Side.WHITE, reopened.state.value.matchPosition?.sideToMove)
            assertEquals(resumed, matchRepo.loadActiveMatch())
        } finally {
            secondScope.cancel()
        }
    }

    @Test
    fun respuestaDeIaDePartidaAnteriorSeDescarta() = runBlocking {
        val kingdomRepo = InMemoryKingdomRepository(createKingdom())
        val prefsRepo = InMemoryPreferencesRepository()
        val matchRepo = InMemoryMatchRepository()
        val pendingAi = CompletableDeferred<AiEvaluationResult?>()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val holder = AppStateHolder(
                kingdomRepository = kingdomRepo,
                preferencesRepository = prefsRepo,
                scope = scope,
                clockMs = { 10L },
                matchRepository = matchRepo,
                evaluateAi = { pendingAi.await() }
            )
            holder.initialize()
            holder.startNewMatch(MatchScenario.CLASSIC_LOCAL)
            holder.playPlayerMove(Move(Square.fromAlgebraic("e2"), Square.fromAlgebraic("e4")))

            val oldMatch = holder.state.value.activeMatch
            assertNotNull(oldMatch)
            assertEquals(1L, oldMatch.revision)
            val oldPosition = holder.state.value.matchPosition
            assertNotNull(oldPosition)
            val staleResult = SimpleChessAi.chooseMove(
                AiEvaluationRequest(
                    matchId = oldMatch.matchId,
                    revision = oldMatch.revision,
                    position = oldPosition
                )
            )
            assertNotNull(staleResult)

            holder.startNewMatch(MatchScenario.QUEEN_WITHOUT_CROWN)
            val newMatch = holder.state.value.activeMatch
            assertNotNull(newMatch)
            assertEquals(MatchScenario.QUEEN_WITHOUT_CROWN, newMatch.scenario)
            assertEquals(0L, newMatch.revision)
            assertEquals(0, newMatch.moveHistory.size)

            holder.applyAiResult(staleResult)
            val afterDiscard = holder.state.value.activeMatch
            assertEquals(newMatch, afterDiscard)
            assertEquals(0, afterDiscard?.moveHistory?.size)
            assertEquals(newMatch, matchRepo.loadActiveMatch())
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun promocionDesdePartidaGuardadaConservaIdYSeGuardaAntesDeResponder() = runBlocking {
        val kingdomRepo = InMemoryKingdomRepository(createKingdom())
        val prefsRepo = InMemoryPreferencesRepository()
        val matchRepo = InMemoryMatchRepository()
        val saved = MatchState(
            matchId = "promotion_match",
            scenario = MatchScenario.CLASSIC_LOCAL,
            variant = GameVariant.CLASSIC,
            initialFen = "7k/4P3/8/8/8/8/8/4K3 w - - 0 1",
            initialWhiteIdsBySquare = mapOf("e1" to "white_king_e1", "e7" to "pawn_e7"),
            initialBlackIdsBySquare = mapOf("h8" to "enemy_king_h8")
        )
        matchRepo.saveActiveMatch(saved)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val holder = AppStateHolder(
                kingdomRepository = kingdomRepo,
                preferencesRepository = prefsRepo,
                scope = scope,
                clockMs = { 10L },
                matchRepository = matchRepo,
                evaluateAi = { request -> SimpleChessAi.chooseMove(request) }
            )
            holder.initialize()
            assertIs<AppRoute.Army>(holder.state.value.route)
            assertIs<PendingResume.Match>(holder.state.value.pendingResume)
            holder.confirmPendingResume()
            assertIs<AppRoute.MatchBoard>(holder.state.value.route)

            holder.playPlayerMove(
                Move(
                    from = Square.fromAlgebraic("e7"),
                    to = Square.fromAlgebraic("e8"),
                    promotion = PieceKind.QUEEN
                )
            )

            val after = holder.state.value.activeMatch
            assertNotNull(after)
            assertEquals(PieceKind.QUEEN, after.moveHistory.first().promotion)
            assertEquals("pawn_e7", after.moveHistory.first().movedPieceId)
            assertEquals(2, after.moveHistory.size)
            assertEquals(2L, after.revision)
            assertEquals(after, matchRepo.loadActiveMatch())
            val promoted = MatchEngine.position(after).board[Square.fromAlgebraic("e8")]
            assertEquals("pawn_e7", promoted?.id?.value)
            assertEquals(PieceKind.QUEEN, promoted?.kind)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun falloDelRivalConservaJugadaYPermiteReintentar() = runBlocking {
        val kingdomRepo = InMemoryKingdomRepository(createKingdom())
        val prefsRepo = InMemoryPreferencesRepository()
        val matchRepo = InMemoryMatchRepository()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        var failAi = true
        try {
            val holder = AppStateHolder(
                kingdomRepository = kingdomRepo,
                preferencesRepository = prefsRepo,
                scope = scope,
                clockMs = { 10L },
                matchRepository = matchRepo,
                evaluateAi = { request ->
                    if (failAi) error("Cálculo interrumpido") else SimpleChessAi.chooseMove(request)
                }
            )
            holder.initialize()
            holder.startNewMatch(MatchScenario.CLASSIC_LOCAL)
            holder.playPlayerMove(Move(Square.fromAlgebraic("e2"), Square.fromAlgebraic("e4")))

            val afterFailure = holder.state.value.activeMatch
            assertNotNull(afterFailure)
            assertEquals(1, afterFailure.moveHistory.size)
            assertEquals(1L, afterFailure.revision)
            assertFalse(holder.state.value.aiThinking)
            assertNotNull(holder.state.value.errorMessage)
            assertEquals(afterFailure, matchRepo.loadActiveMatch())

            failAi = false
            holder.retryAiResponse()
            val afterRetry = holder.state.value.activeMatch
            assertNotNull(afterRetry)
            assertEquals(2, afterRetry.moveHistory.size)
            assertEquals(2L, afterRetry.revision)
            assertFalse(holder.state.value.aiThinking)
            assertEquals(null, holder.state.value.errorMessage)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun jugadaIlegalDelRivalSeDescartaYPermiteReintentar() = runBlocking {
        val kingdomRepo = InMemoryKingdomRepository(createKingdom())
        val prefsRepo = InMemoryPreferencesRepository()
        val matchRepo = InMemoryMatchRepository()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        var returnIllegal = true
        try {
            val holder = AppStateHolder(
                kingdomRepository = kingdomRepo,
                preferencesRepository = prefsRepo,
                scope = scope,
                clockMs = { 10L },
                matchRepository = matchRepo,
                evaluateAi = { request ->
                    if (returnIllegal) {
                        AiEvaluationResult(
                            matchId = request.matchId,
                            revision = request.revision,
                            move = Move(Square.fromAlgebraic("e7"), Square.fromAlgebraic("e2"))
                        )
                    } else {
                        SimpleChessAi.chooseMove(request)
                    }
                }
            )
            holder.initialize()
            holder.startNewMatch(MatchScenario.CLASSIC_LOCAL)
            holder.playPlayerMove(Move(Square.fromAlgebraic("e2"), Square.fromAlgebraic("e4")))

            val afterIllegal = holder.state.value.activeMatch
            assertNotNull(afterIllegal)
            assertEquals(1, afterIllegal.moveHistory.size)
            assertEquals(1L, afterIllegal.revision)
            assertEquals(Side.BLACK, MatchEngine.position(afterIllegal).sideToMove)
            assertFalse(holder.state.value.aiThinking)
            assertNotNull(holder.state.value.errorMessage)
            assertEquals(afterIllegal, matchRepo.loadActiveMatch())

            returnIllegal = false
            holder.retryAiResponse()
            val afterRetry = holder.state.value.activeMatch
            assertNotNull(afterRetry)
            assertEquals(2, afterRetry.moveHistory.size)
            assertEquals(2L, afterRetry.revision)
            assertEquals(Side.WHITE, MatchEngine.position(afterRetry).sideToMove)
            assertFalse(holder.state.value.aiThinking)
            assertEquals(null, holder.state.value.errorMessage)
            assertEquals(afterRetry, matchRepo.loadActiveMatch())
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun reclamacionDeTablasSePersisteYBloqueaNuevasJugadas() = runBlocking {
        val kingdomRepo = InMemoryKingdomRepository(createKingdom())
        val prefsRepo = InMemoryPreferencesRepository()
        val matchRepo = InMemoryMatchRepository()
        val saved = MatchState(
            matchId = "fifty_move_match",
            scenario = MatchScenario.CLASSIC_LOCAL,
            variant = GameVariant.CLASSIC,
            initialFen = "4k3/8/8/8/8/8/8/4KR2 w - - 100 60",
            initialWhiteIdsBySquare = mapOf("e1" to "white_king_e1", "f1" to "white_rook_f1"),
            initialBlackIdsBySquare = mapOf("e8" to "enemy_king_e8")
        )
        matchRepo.saveActiveMatch(saved)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val holder = AppStateHolder(
                kingdomRepository = kingdomRepo,
                preferencesRepository = prefsRepo,
                scope = scope,
                clockMs = { 10L },
                matchRepository = matchRepo,
                evaluateAi = { request -> SimpleChessAi.chooseMove(request) }
            )
            holder.initialize()
            assertIs<AppRoute.Army>(holder.state.value.route)
            assertIs<PendingResume.Match>(holder.state.value.pendingResume)
            holder.confirmPendingResume()
            assertIs<AppRoute.MatchBoard>(holder.state.value.route)

            holder.claimDraw(DrawClaim.FIFTY_MOVE_RULE)
            val afterClaim = holder.state.value.activeMatch
            assertNotNull(afterClaim)
            assertEquals(1L, afterClaim.revision)
            assertEquals(DrawReason.FIFTY_MOVE_RULE_CLAIMED, afterClaim.claimedDrawReason)
            assertIs<GameOutcome.Draw>(holder.state.value.matchOutcome)
            assertEquals(afterClaim, matchRepo.loadActiveMatch())

            // Tras reclamar tablas no se aceptan más jugadas ni una segunda reclamación.
            holder.playPlayerMove(Move(Square.fromAlgebraic("f1"), Square.fromAlgebraic("f2")))
            assertEquals(0, holder.state.value.activeMatch?.moveHistory?.size)
            holder.claimDraw(DrawClaim.FIFTY_MOVE_RULE)
            assertEquals(1L, holder.state.value.activeMatch?.revision)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun elegirNoConservaPartidaGuardadaYPermiteContinuarDesdeJugarPartida() = runBlocking {
        val kingdomRepo = InMemoryKingdomRepository(createKingdom())
        val matchRepo = InMemoryMatchRepository()
        val saved = MatchState(
            matchId = "no_continue_match",
            scenario = MatchScenario.CLASSIC_LOCAL,
            variant = GameVariant.CLASSIC,
            initialFen = "7k/8/8/8/8/8/4P3/4K3 w - - 0 1",
            initialWhiteIdsBySquare = mapOf("e1" to "king_e1", "e2" to "pawn_e2"),
            initialBlackIdsBySquare = mapOf("h8" to "enemy_king_h8")
        )
        matchRepo.saveActiveMatch(saved)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val holder = AppStateHolder(
                kingdomRepository = kingdomRepo,
                preferencesRepository = InMemoryPreferencesRepository(),
                scope = scope,
                clockMs = { 10L },
                matchRepository = matchRepo,
                evaluateAi = { error("No debe lanzarse la IA al abrir ni al elegir No.") }
            )
            holder.initialize()
            assertIs<AppRoute.Army>(holder.state.value.route)
            assertIs<PendingResume.Match>(holder.state.value.pendingResume)

            holder.dismissPendingResume()
            assertIs<AppRoute.Army>(holder.state.value.route)
            assertNull(holder.state.value.pendingResume)
            assertEquals(saved, holder.state.value.activeMatch)
            assertEquals(saved, matchRepo.loadActiveMatch())

            holder.openMatchSetup()
            assertIs<AppRoute.MatchSetup>(holder.state.value.route)
            holder.openActiveMatch()
            assertIs<AppRoute.MatchBoard>(holder.state.value.route)
            assertEquals(listOf(AppRoute.Army, AppRoute.MatchSetup), holder.state.value.backStack)
            assertEquals(saved, holder.state.value.activeMatch)
            assertEquals(saved, matchRepo.loadActiveMatch())
        } finally {
            scope.cancel()
        }
    }

    private fun createKingdom() = ArmyFactory.createKingdom(
        name = "Nébrya",
        order = SoldierOrder.ONICE,
        foundedAtEpochMs = 1L
    )
}
