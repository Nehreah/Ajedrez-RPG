package com.ajedrezrpg.shared.data

import com.ajedrezrpg.shared.domain.campaign.CampaignRepository
import com.ajedrezrpg.shared.domain.campaign.CampaignState

/**
 * Implementación en memoria para pruebas comunes/JVM. En Android se usa Room.
 */
class InMemoryCampaignRepository(
    initial: CampaignState? = null
) : CampaignRepository {

    private var current: CampaignState? = initial
    var saveCount: Int = 0
        private set

    override suspend fun loadCampaign(): CampaignState? = current

    override suspend fun saveCampaign(state: CampaignState) {
        current = state
        saveCount++
    }

    override suspend fun clearCampaign() {
        current = null
    }
}
