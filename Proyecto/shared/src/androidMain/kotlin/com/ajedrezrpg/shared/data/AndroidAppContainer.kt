package com.ajedrezrpg.shared.data

import android.content.Context
import com.ajedrezrpg.shared.design.SoundController
import com.ajedrezrpg.shared.domain.army.KingdomRepository
import com.ajedrezrpg.shared.domain.army.PreferencesRepository
import com.ajedrezrpg.shared.domain.campaign.CampaignRepository
import com.ajedrezrpg.shared.domain.chess.MatchRepository
import com.ajedrezrpg.shared.domain.progression.ProgressionRepository

/**
 * Contenedor manual de dependencias para Android.
 * Oculta los tipos de Room detrás de los contratos del dominio.
 */
class AndroidAppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val database by lazy { AjedrezDatabase.create(appContext) }

    val kingdomRepository: KingdomRepository by lazy {
        RoomKingdomRepository(database.kingdomDao())
    }

    val preferencesRepository: PreferencesRepository by lazy {
        AndroidPreferencesRepository(appContext)
    }

    val matchRepository: MatchRepository by lazy {
        RoomMatchRepository(database.matchDao())
    }

    val campaignRepository: CampaignRepository by lazy {
        RoomCampaignRepository(database.campaignDao())
    }

    val progressionRepository: ProgressionRepository by lazy {
        RoomProgressionRepository(database.progressionDao())
    }

    val soundController: SoundController by lazy {
        AndroidSoundController()
    }
}
