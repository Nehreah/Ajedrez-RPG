package com.ajedrezrpg.shared.data

import com.ajedrezrpg.shared.domain.words.*
import com.ajedrezrpg.shared.domain.campaign.CampaignEngine
import com.ajedrezrpg.shared.domain.campaign.CampaignRepository
import com.ajedrezrpg.shared.domain.campaign.CampaignState
import com.ajedrezrpg.shared.domain.chess.MatchFactory

/**
 * Persistencia Android de la expedición de campaña.
 * Valida roster, capítulo, batalla activa y coherencia de bajas/prisioneros.
 */
class RoomCampaignRepository(
    private val dao: CampaignDao
) : CampaignRepository, CaptiveStore {
    private suspend fun rows(state: CampaignState): List<CaseEntity> =
        Dungeon.confirmed(state).map { c ->
            val name = c.captor?.let { dao.captorName(it) ?: it }
            CaseEntity(c.id, c.chapter, c.battle, c.enemy, name, c.ply, c.answer, c.clue, c.letters)
        }

    override suspend fun cases() = dao.allCases().map { it.model() }
    override suspend fun guess(id: String, letter: Char) = dao.applyLetter(id, letter.toString()).model()


    override suspend fun loadCampaign(): CampaignState? {
        val entity = dao.getCampaign() ?: return null
        val decoded = runCatching {
            val state = CampaignCodec.decodeCampaign(
                CampaignCodec.EncodedCampaign(
                    campaignId = entity.campaignId,
                    chapterId = entity.chapterId,
                    status = entity.status,
                    resolution = entity.resolution,
                    rosterSerialized = entity.rosterSerialized,
                    chapterStartRosterSerialized = entity.chapterStartRosterSerialized,
                    prisonersSerialized = entity.prisonersSerialized,
                    chapterStartPrisonersSerialized = entity.chapterStartPrisonersSerialized,
                    completedChaptersSerialized = entity.completedChaptersSerialized,
                    battleSerialized = entity.battleSerialized,
                    revision = entity.revision
                )
            )
            val errors = CampaignEngine.validateState(state)
            require(errors.isEmpty()) { errors.joinToString(" ") }
            state.activeBattle?.let { MatchFactory.reconstructPosition(it) }
            state
        }.getOrNull()
        if (decoded == null) {
            dao.deleteCampaign()
        }
        if (decoded != null) dao.commitCampaign(null, rows(decoded))
        return decoded
    }

    override suspend fun saveCampaign(state: CampaignState) {
        val errors = CampaignEngine.validateState(state)
        require(errors.isEmpty()) {
            "Campaña inválida: ${errors.joinToString(" ")}"
        }
        state.activeBattle?.let { MatchFactory.reconstructPosition(it) }
        val encoded = CampaignCodec.encodeCampaign(state)
        dao.commitCampaign(
            CampaignEntity(
                id = 0,
                campaignId = encoded.campaignId,
                chapterId = encoded.chapterId,
                status = encoded.status,
                resolution = encoded.resolution,
                rosterSerialized = encoded.rosterSerialized,
                chapterStartRosterSerialized = encoded.chapterStartRosterSerialized,
                prisonersSerialized = encoded.prisonersSerialized,
                chapterStartPrisonersSerialized = encoded.chapterStartPrisonersSerialized,
                completedChaptersSerialized = encoded.completedChaptersSerialized,
                battleSerialized = encoded.battleSerialized,
                revision = encoded.revision
            ), if (state.resolution == null) emptyList() else rows(state)
        )
    }

    override suspend fun clearCampaign() {
        dao.resetCampaign()
    }
}
