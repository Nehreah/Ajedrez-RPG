package com.ajedrezrpg.shared.domain.progression

import com.ajedrezrpg.shared.domain.chess.ChessRules
import com.ajedrezrpg.shared.domain.chess.PositionValidator
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TrainingCatalogTest {

    @Test
    fun todosLosProblemasTienenSolucionLegalYExplicacionDidactica() {
        assertTrue(TrainingCatalog.problems.isNotEmpty())
        assertTrue(TrainingCatalog.problems.none { it.id.isBlank() })
        assertEquals(
            TrainingCatalog.problems.size,
            TrainingCatalog.problems.map { it.id }.toSet().size,
            "Los IDs de entrenamiento deben ser únicos."
        )
        assertEquals(
            TrainingKind.entries.toSet(),
            TrainingCatalog.problems.map { it.kind }.toSet(),
            "Cada tipo de entrenamiento debe tener al menos un problema."
        )

        TrainingCatalog.problems.forEach { problem ->
            assertTrue(problem.title.isNotBlank(), "${problem.id} sin título")
            assertTrue(problem.prompt.isNotBlank(), "${problem.id} sin enunciado")
            assertTrue(problem.hint.isNotBlank(), "${problem.id} sin pista")
            assertTrue(problem.lesson.isNotBlank(), "${problem.id} sin idea clave")
            assertTrue(problem.explanation.isNotBlank(), "${problem.id} sin explicación de acierto")

            val position = ChessRules.fromFen(problem.fen)
            assertTrue(
                PositionValidator.validate(position).isEmpty(),
                "${problem.id} tiene un FEN inválido: ${PositionValidator.validate(position)}"
            )
            val solution = problem.solutionMove()
            val legal = ChessRules.legalMovesFrom(position, solution.from).firstOrNull {
                it.to == solution.to && it.promotion == solution.promotion
            }
            assertNotNull(legal, "${problem.id} propone una solución ilegal: ${solution.uci}")
            assertTrue(problem.isSolution(legal), "${problem.id}: isSolution debe reconocer su jugada")
            val next = ChessRules.applyMove(position, solution)
            assertTrue(
                PositionValidator.validate(next).isEmpty(),
                "${problem.id} deja una posición inválida tras resolver."
            )
        }
    }

    @Test
    fun rutaAvanzaEnOrdenYRecomiendaLaSiguienteLeccionPendiente() {
        val problems = TrainingCatalog.problems
        val first = problems.first()
        val second = problems[1]
        val last = problems.last()

        assertEquals(0, TrainingCatalog.indexOf(first.id))
        assertEquals(first, TrainingCatalog.byId(first.id))
        assertNull(TrainingCatalog.byId("training_inexistente"))
        assertNull(TrainingCatalog.previousProblem(first.id))
        assertEquals(second, TrainingCatalog.nextProblem(first.id))
        assertEquals(second, TrainingCatalog.previousProblem(problems[2].id))
        assertNull(TrainingCatalog.nextProblem(last.id))
        assertNull(TrainingCatalog.nextProblem("training_inexistente"))

        assertEquals(first, TrainingCatalog.nextUnsolved(emptySet()))
        assertEquals(
            problems[2],
            TrainingCatalog.nextUnsolved(setOf(first.id, second.id))
        )
        assertNull(TrainingCatalog.nextUnsolved(problems.map { it.id }.toSet()))
        assertEquals(0, TrainingCatalog.solvedCount(emptySet()))
        assertEquals(2, TrainingCatalog.solvedCount(setOf(first.id, last.id)))
        assertEquals(problems.size, TrainingCatalog.solvedCount(problems.map { it.id }.toSet()))
    }
}
