package com.ajedrezrpg.shared.domain.campaign

import com.ajedrezrpg.shared.domain.chess.ChessAttacks
import com.ajedrezrpg.shared.domain.chess.ChessMoveGenerator
import com.ajedrezrpg.shared.domain.chess.ChessRules
import com.ajedrezrpg.shared.domain.chess.GameOutcome
import com.ajedrezrpg.shared.domain.chess.GameVariant
import com.ajedrezrpg.shared.domain.chess.MatchEngine
import com.ajedrezrpg.shared.domain.chess.Move
import com.ajedrezrpg.shared.domain.chess.PieceKind
import com.ajedrezrpg.shared.domain.chess.Position
import com.ajedrezrpg.shared.domain.chess.Side
import kotlin.math.abs
import kotlin.random.Random
import kotlin.time.TimeMark
import kotlin.time.TimeSource

data class CampaignAiRequest(
    val matchId: String,
    val revision: Long,
    val chapter: CampaignChapter,
    val position: Position,
    val seed: Long = revision,
    val timeLimitMs: Long = 350L,
    val maxDepth: Int = 3
)

data class CampaignAiResult(
    val matchId: String,
    val revision: Long,
    val move: Move,
    val profile: CampaignAiProfile,
    val depthReached: Int,
    val nodesEvaluated: Int,
    val elapsedMs: Long
)

/**
 * IA de campaña offline. Comparte el generador legal de [ChessRules] y aplica
 * búsqueda con poda alfa-beta, límite de tiempo y evaluación por perfil.
 * Oswald solo puntúa ganancias inmediatas, sin ver amenazas futuras.
 */
object CampaignAi {

    private const val INF = 1_000_000
    private const val MATE = 100_000

    fun chooseMove(request: CampaignAiRequest): CampaignAiResult? {
        val position = request.position
        val legal = ChessRules.legalMoves(position)
        if (legal.isEmpty()) return null

        val start = TimeSource.Monotonic.markNow()
        val rng = Random(request.seed xor (request.chapter.aiProfile.ordinal + 1L) * 7_919L)
        val shuffledLegal = legal.shuffled(rng)
        val profile = request.chapter.aiProfile
        return if (profile == CampaignAiProfile.OSWALD) {
            chooseOswaldMove(request, shuffledLegal, start)
        } else {
            val search = AlphaBetaSearch(
                maximizingSide = Side.BLACK,
                maxDepth = request.maxDepth.coerceIn(1, 4),
                timeLimitMs = request.timeLimitMs,
                evaluator = { candidate -> CampaignEvaluation.score(candidate, profile) }
            )
            val outcome = search.search(position, shuffledLegal) ?: return null
            CampaignAiResult(
                matchId = request.matchId,
                revision = request.revision,
                move = outcome.move,
                profile = profile,
                depthReached = outcome.depthReached,
                nodesEvaluated = outcome.nodes,
                elapsedMs = start.elapsedNow().inWholeMilliseconds
            )
        }
    }

    private fun chooseOswaldMove(
        request: CampaignAiRequest,
        candidates: List<Move>,
        start: TimeMark
    ): CampaignAiResult {
        val position = request.position
        var bestMove = candidates.first()
        var bestScore = Int.MIN_VALUE
        for (move in candidates) {
            val mover = position.board[move.from]
            val captured = MatchEngine.capturedPieceAt(position, move)
            var score = 0
            if (captured != null) {
                score += materialValue(captured.kind) * 10
                // Oswald no descuenta la posible recaptura: solo ve la ganancia inmediata.
                if (mover != null) score -= materialValue(mover.kind) / 20
            }
            if (move.promotion != null) {
                score += materialValue(move.promotion) * 9
            }
            val after = ChessRules.applyMoveUnchecked(position, move)
            val enemy = position.sideToMove.opposite
            if (ChessMoveGenerator.isInCheck(after.board, enemy)) {
                score += 45
                if (ChessRules.legalMoves(after).isEmpty()) {
                    score += MATE
                }
            }
            val centerDist = abs(3.5 - move.to.file) + abs(3.5 - move.to.rank)
            score += (7 - centerDist).toInt()
            if (score > bestScore) {
                bestScore = score
                bestMove = move
            }
        }
        return CampaignAiResult(
            matchId = request.matchId,
            revision = request.revision,
            move = bestMove,
            profile = request.chapter.aiProfile,
            depthReached = 1,
            nodesEvaluated = candidates.size,
            elapsedMs = start.elapsedNow().inWholeMilliseconds
        )
    }

    internal data class SearchOutcome(
        val move: Move,
        val depthReached: Int,
        val nodes: Int,
        val elapsedMs: Long
    )

    private class SearchTimeout : RuntimeException()

    internal class AlphaBetaSearch(
        private val maximizingSide: Side,
        private val maxDepth: Int,
        private val timeLimitMs: Long,
        private val evaluator: (Position) -> Int
    ) {
        private var nodes = 0L
        private val start = TimeSource.Monotonic.markNow()

        fun search(position: Position, initialMoves: List<Move>): SearchOutcome? {
            if (initialMoves.isEmpty()) return null
            var ordered = orderMoves(position, initialMoves)
            var bestMove = ordered.first()
            var bestDepth = 0
            try {
                for (depth in 1..maxDepth) {
                    val previous = ordered
                    var alpha = -INF
                    var iterationBestMove = ordered.first()
                    var iterationBestScore = -INF
                    val scored = mutableListOf<Pair<Move, Int>>()
                    for (move in ordered) {
                        checkDeadline()
                        val child = ChessRules.applyMoveUnchecked(position, move)
                        val score = alphaBeta(child, depth - 1, alpha, INF)
                        scored += move to score
                        if (score > iterationBestScore) {
                            iterationBestScore = score
                            iterationBestMove = move
                        }
                        if (score > alpha) alpha = score
                    }
                    bestMove = iterationBestMove
                    bestDepth = depth
                    ordered = scored
                        .sortedByDescending { it.second }
                        .map { it.first }
                        .let { bestSorted ->
                            val rest = previous.filter { prev -> bestSorted.none { it == prev } }
                            bestSorted + rest
                        }
                    if (iterationBestScore >= MATE - 200 || iterationBestScore <= -MATE + 200) {
                        break
                    }
                }
            } catch (_: SearchTimeout) {
                // Se conserva la mejor jugada de la última profundidad completada.
            }
            return SearchOutcome(
                move = bestMove,
                depthReached = bestDepth,
                nodes = nodes.toInt(),
                elapsedMs = start.elapsedNow().inWholeMilliseconds
            )
        }

        private fun alphaBeta(position: Position, depth: Int, alpha: Int, beta: Int): Int {
            nodes++
            checkDeadline()
            if (depth <= 0) return leafScore(position)
            val legal = ChessRules.legalMoves(position)
            if (legal.isEmpty()) return terminalScore(position)
            val ordered = orderMoves(position, legal)
            return if (position.sideToMove == maximizingSide) {
                var best = -INF
                var localAlpha = alpha
                for (move in ordered) {
                    val child = ChessRules.applyMoveUnchecked(position, move)
                    val value = alphaBeta(child, depth - 1, localAlpha, beta)
                    if (value > best) best = value
                    if (best > localAlpha) localAlpha = best
                    if (localAlpha >= beta) break
                }
                best
            } else {
                var best = INF
                var localBeta = beta
                for (move in ordered) {
                    val child = ChessRules.applyMoveUnchecked(position, move)
                    val value = alphaBeta(child, depth - 1, alpha, localBeta)
                    if (value < best) best = value
                    if (best < localBeta) localBeta = best
                    if (alpha >= localBeta) break
                }
                best
            }
        }

        private fun leafScore(position: Position): Int {
            if (position.variant == GameVariant.NO_ENEMY_KING &&
                position.board.piecesOf(Side.BLACK).isEmpty()
            ) {
                return scoreForWinner(Side.WHITE)
            }
            if (ChessMoveGenerator.isInCheck(position.board, position.sideToMove)) {
                val legal = ChessRules.legalMoves(position)
                if (legal.isEmpty()) return scoreForWinner(position.sideToMove.opposite)
            }
            return evaluator(position)
        }

        private fun terminalScore(position: Position): Int {
            val side = position.sideToMove
            if (position.variant == GameVariant.NO_ENEMY_KING) {
                if (position.board.piecesOf(Side.BLACK).isEmpty()) return scoreForWinner(Side.WHITE)
                return if (side == Side.WHITE) {
                    if (ChessMoveGenerator.isInCheck(position.board, Side.WHITE)) {
                        scoreForWinner(Side.BLACK)
                    } else {
                        0
                    }
                } else {
                    // El rival se rinde: sus supervivientes se retiran sin cautivos.
                    scoreForWinner(Side.WHITE)
                }
            }
            return if (ChessMoveGenerator.isInCheck(position.board, side)) {
                scoreForWinner(side.opposite)
            } else {
                0
            }
        }

        private fun scoreForWinner(winner: Side): Int =
            if (winner == maximizingSide) MATE else -MATE

        private fun checkDeadline() {
            if (start.elapsedNow().inWholeMilliseconds >= timeLimitMs) {
                throw SearchTimeout()
            }
        }
    }

    private fun orderMoves(position: Position, moves: List<Move>): List<Move> =
        moves.sortedByDescending { move -> moveOrderingScore(position, move) }

    private fun moveOrderingScore(position: Position, move: Move): Int {
        var score = 0
        if (move.promotion != null) {
            score += 8_000 + materialValue(move.promotion)
        }
        val captured = MatchEngine.capturedPieceAt(position, move)
        if (captured != null) {
            val mover = position.board[move.from]
            score += 1_000 + materialValue(captured.kind) * 10 -
                (mover?.let { materialValue(it.kind) } ?: 0)
        }
        if (move.isCastling) score += 150
        return score
    }

    internal fun materialValue(kind: PieceKind): Int = when (kind) {
        PieceKind.PAWN -> 100
        PieceKind.KNIGHT -> 320
        PieceKind.BISHOP -> 330
        PieceKind.ROOK -> 500
        PieceKind.QUEEN -> 900
        PieceKind.KING -> 0
    }
}

/**
 * Evaluación estática por perfil desde la perspectiva de las negras.
 */
object CampaignEvaluation {

    fun score(position: Position, profile: CampaignAiProfile): Int {
        val black = position.board.piecesOf(Side.BLACK)
        val white = position.board.piecesOf(Side.WHITE)
        var score = black.sumOf { CampaignAi.materialValue(it.second.kind) } -
            white.sumOf { CampaignAi.materialValue(it.second.kind) }

        score += when (profile) {
            CampaignAiProfile.ISOLDE -> isoldeScore(position, black, white)
            CampaignAiProfile.SEVERIN -> severinScore(position, black)
            CampaignAiProfile.HIJOS -> hijosScore(position, black)
            CampaignAiProfile.OSWALD -> 0
        }
        return score
    }

    /** Isolde: ataques dobles, amenazas materiales y seguridad de su dama. */
    private fun isoldeScore(
        position: Position,
        black: List<Pair<com.ajedrezrpg.shared.domain.chess.Square, com.ajedrezrpg.shared.domain.chess.ChessPiece>>,
        white: List<Pair<com.ajedrezrpg.shared.domain.chess.Square, com.ajedrezrpg.shared.domain.chess.ChessPiece>>
    ): Int {
        val board = position.board
        val whiteBySquare = white.associate { it.first to it.second }
        var bonus = 0
        for ((square, piece) in black) {
            val targets = ChessAttacks.attackedSquaresByPiece(board, square, piece)
                .mapNotNull { whiteBySquare[it] }
                .filter { it.kind != PieceKind.KING }
            if (targets.size >= 2) {
                bonus += 45 * (targets.size - 1)
                bonus += targets.sumOf { CampaignAi.materialValue(it.kind) } / 25
            }
            targets.forEach { target ->
                val targetValue = CampaignAi.materialValue(target.kind)
                val ownValue = CampaignAi.materialValue(piece.kind)
                if (targetValue >= ownValue) bonus += (targetValue - ownValue) / 10
            }
            if (piece.kind == PieceKind.QUEEN &&
                ChessAttacks.isSquareAttackedBy(board, square, Side.WHITE)
            ) {
                bonus -= 90
            }
        }
        return bonus
    }

    /** Severin: coordinación de líneas, movilidad de torres/alfil y defensa mutua. */
    private fun severinScore(
        position: Position,
        black: List<Pair<com.ajedrezrpg.shared.domain.chess.Square, com.ajedrezrpg.shared.domain.chess.ChessPiece>>
    ): Int {
        val board = position.board
        val white = position.board.piecesOf(Side.WHITE)
        var bonus = 0
        val attacksByTarget = mutableMapOf<com.ajedrezrpg.shared.domain.chess.Square, Int>()
        for ((square, piece) in black) {
            val attackedSquares = ChessAttacks.attackedSquaresByPiece(board, square, piece)
            if (piece.kind == PieceKind.ROOK || piece.kind == PieceKind.BISHOP) {
                bonus += attackedSquares.size * 3
            } else if (piece.kind == PieceKind.QUEEN) {
                bonus += attackedSquares.size
            }
            if (ChessAttacks.isSquareAttackedBy(board, square, Side.BLACK)) {
                bonus += 14
            } else if (ChessAttacks.isSquareAttackedBy(board, square, Side.WHITE)) {
                bonus -= CampaignAi.materialValue(piece.kind) / 5
            }
            attackedSquares.forEach { target ->
                if (white.any { it.first == target }) {
                    attacksByTarget[target] = (attacksByTarget[target] ?: 0) + 1
                }
            }
        }
        bonus += attacksByTarget.values.count { it >= 2 } * 25
        return bonus
    }

    /** Hijos del reino: avance protegido de peones y carrera de promoción. */
    private fun hijosScore(
        position: Position,
        black: List<Pair<com.ajedrezrpg.shared.domain.chess.Square, com.ajedrezrpg.shared.domain.chess.ChessPiece>>
    ): Int {
        val board = position.board
        var bonus = 0
        for ((square, piece) in black) {
            if (piece.kind == PieceKind.PAWN) {
                val advance = (6 - square.rank).coerceAtLeast(0)
                bonus += advance * 16
                if (square.rank <= 2) bonus += 200
                if (square.rank <= 1) bonus += 350
                if (ChessAttacks.isSquareAttackedBy(board, square, Side.BLACK)) {
                    bonus += 22
                }
            } else if (piece.kind == PieceKind.BISHOP) {
                bonus += ChessAttacks.attackedSquaresByPiece(board, square, piece).size * 3
                if (ChessAttacks.isSquareAttackedBy(board, square, Side.BLACK)) {
                    bonus += 10
                }
            }
        }
        return bonus
    }
}
