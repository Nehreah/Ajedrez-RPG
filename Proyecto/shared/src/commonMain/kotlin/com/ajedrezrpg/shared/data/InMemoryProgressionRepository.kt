package com.ajedrezrpg.shared.data

import com.ajedrezrpg.shared.domain.progression.ArmyProgression
import com.ajedrezrpg.shared.domain.progression.ProgressionEngine
import com.ajedrezrpg.shared.domain.progression.ProgressionRepository

/**
 * Implementación en memoria del cuartel para pruebas comunes y JVM.
 */
class InMemoryProgressionRepository(
    initial: ArmyProgression? = null
) : ProgressionRepository {

    private var current: ArmyProgression? = initial
    var saveCount: Int = 0
        private set

    override suspend fun loadProgression(): ArmyProgression? = current

    override suspend fun saveProgression(progression: ArmyProgression) {
        val errors = ProgressionEngine.validateProgression(progression)
        require(errors.isEmpty()) { "Progreso inválido: ${errors.joinToString(" ")}" }
        current = progression
        saveCount++
    }

    override suspend fun clearProgression() {
        current = null
    }
}
