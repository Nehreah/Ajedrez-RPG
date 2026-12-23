package com.ajedrezrpg.shared.data

import com.ajedrezrpg.shared.domain.progression.ArmyProgression
import com.ajedrezrpg.shared.domain.progression.ProgressionEngine
import com.ajedrezrpg.shared.domain.progression.ProgressionRepository

/**
 * Persistencia Android del cuartel: recursos, memoria histórica, títulos y
 * entrenamiento. Si la fila está corrupta se elimina para no bloquear la app.
 */
class RoomProgressionRepository(
    private val dao: ProgressionDao
) : ProgressionRepository {

    override suspend fun loadProgression(): ArmyProgression? {
        val entity = dao.getProgression() ?: return null
        val decoded = runCatching {
            ProgressionCodec.decode(entity.serialized)
        }.getOrNull()
        if (decoded == null) {
            dao.deleteProgression()
        }
        return decoded
    }

    override suspend fun saveProgression(progression: ArmyProgression) {
        val errors = ProgressionEngine.validateProgression(progression)
        require(errors.isEmpty()) { "Progreso inválido: ${errors.joinToString(" ")}" }
        dao.upsertProgression(
            ArmyProgressionEntity(
                id = 0,
                serialized = ProgressionCodec.encode(progression)
            )
        )
    }

    override suspend fun clearProgression() {
        dao.deleteProgression()
    }
}
