package com.ajedrezrpg.shared.ui

import com.ajedrezrpg.shared.data.InMemoryCampaignRepository
import com.ajedrezrpg.shared.data.InMemoryKingdomRepository
import com.ajedrezrpg.shared.data.InMemoryMatchRepository
import com.ajedrezrpg.shared.data.InMemoryProgressionRepository
import com.ajedrezrpg.shared.data.InMemoryPreferencesRepository
import com.ajedrezrpg.shared.domain.FeatureFlags
import com.ajedrezrpg.shared.domain.army.ArmorStyle
import com.ajedrezrpg.shared.domain.army.ArmyFactory
import com.ajedrezrpg.shared.domain.army.SoldierAppearance
import com.ajedrezrpg.shared.domain.army.SoldierClass
import com.ajedrezrpg.shared.domain.army.SoldierOrder
import com.ajedrezrpg.shared.domain.progression.ProgressionRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class BackupAndFlagsTest {

    @Test
    fun fase10PermaneceDesactivadaPorDefecto() {
        assertFalse(FeatureFlags.PHASE_10_ENABLED)
    }

    @Test
    fun importarCopiaInvalidaNoSobrescribeDatosExistentes(): Unit = runBlocking {
        val kingdomRepo = InMemoryKingdomRepository()
        val prefsRepo = InMemoryPreferencesRepository()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val holder = AppStateHolder(kingdomRepo, prefsRepo, scope)
            holder.initialize()
            holder.selectSuggestedKingdomName("Nébrya")
            holder.continueToOrderSelection()
            holder.selectDraftOrder(SoldierOrder.ONICE)
            holder.confirmOrderSelection()
            holder.renameSoldier(ArmyFactory.MARA_ID, "Mara Original")
            holder.setSfxVolume(35)

            holder.importBackupText("ARCHIVO_CORRUPTO|99")

            assertNotNull(holder.state.value.errorMessage)
            assertEquals("Nébrya", holder.state.value.kingdom?.name)
            assertEquals(
                "Mara Original",
                holder.state.value.kingdom?.soldierById(ArmyFactory.MARA_ID)?.name
            )
            assertEquals(35, holder.state.value.preferences.sfxVolume)
        } finally {
            scope.cancel()
        }
    }


    @Test
    fun restaurarCopiaLimpiaPartidaCampanaYCuartelDelReinoAnterior(): Unit = runBlocking {
        val sourceRepo = InMemoryKingdomRepository()
        val sourcePrefs = InMemoryPreferencesRepository()
        val targetRepo = InMemoryKingdomRepository()
        val targetPrefs = InMemoryPreferencesRepository()
        val campaignRepo = InMemoryCampaignRepository()
        val matchRepo = InMemoryMatchRepository()
        val progressionRepo = InMemoryProgressionRepository()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val source = AppStateHolder(sourceRepo, sourcePrefs, scope)
            source.initialize()
            source.selectSuggestedKingdomName("Solen")
            source.quickCreateKingdom(SoldierOrder.ALBA)
            val backup = source.exportBackupText()
            assertNotNull(backup)

            val target = AppStateHolder(
                kingdomRepository = targetRepo,
                preferencesRepository = targetPrefs,
                scope = scope,
                matchRepository = matchRepo,
                campaignRepository = campaignRepo,
                progressionRepository = progressionRepo
            )
            target.initialize()
            target.selectSuggestedKingdomName("Nébrya")
            target.quickCreateKingdom(SoldierOrder.ONICE)
            target.openCampaignOverview()
            target.startCampaign()
            assertNotNull(target.state.value.campaign)
            assertNotNull(campaignRepo.loadCampaign())

            target.importBackupText(backup)
            assertEquals("Solen", target.state.value.kingdom?.name)
            assertEquals(null, target.state.value.campaign)
            assertEquals(null, target.state.value.activeMatch)
            assertEquals(null, campaignRepo.loadCampaign())
            assertEquals(null, progressionRepo.loadProgression()?.historicalProfiles?.firstOrNull())
            assertEquals(emptySet(), target.state.value.seenCampaignStoryIds)
            assertNotNull(target.state.value.progression)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun exportarYRestaurarCopiaValidaRecuperaReinoEquipoYAudio(): Unit = runBlocking {
        val sourceRepo = InMemoryKingdomRepository()
        val sourcePrefs = InMemoryPreferencesRepository()
        val targetRepo = InMemoryKingdomRepository()
        val targetPrefs = InMemoryPreferencesRepository()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val source = AppStateHolder(sourceRepo, sourcePrefs, scope, clockMs = { 77L })
            source.initialize()
            source.selectSuggestedKingdomName("Solen")
            source.continueToOrderSelection()
            source.selectDraftOrder(SoldierOrder.ALBA)
            source.confirmOrderSelection()
            source.renameSoldier(ArmyFactory.MARA_ID, "Mara de Solen")
            source.saveSoldierAppearance(
                ArmyFactory.MARA_ID,
                SoldierClass.PAWN,
                SoldierAppearance(ArmorStyle.GALA)
            )
            source.setSfxVolume(20)
            source.setMusicVolume(85)

            val backup = source.exportBackupText()
            assertNotNull(backup)
            assertTrue(backup.contains("AJEDREZ_RPG_BACKUP|1"))

            val target = AppStateHolder(targetRepo, targetPrefs, scope)
            target.initialize()
            target.importBackupText(backup)

            assertEquals("Solen", target.state.value.kingdom?.name)
            assertEquals(SoldierOrder.ALBA, target.state.value.kingdom?.order)
            assertEquals(
                "Mara de Solen",
                target.state.value.kingdom?.soldierById(ArmyFactory.MARA_ID)?.name
            )
            assertEquals(
                ArmorStyle.GALA,
                target.state.value.kingdom?.soldierById(ArmyFactory.MARA_ID)
                    ?.appearanceFor(SoldierClass.PAWN)?.armorStyle
            )
            assertEquals(20, target.state.value.preferences.sfxVolume)
            assertEquals(85, target.state.value.preferences.musicVolume)
            assertNotNull(target.state.value.statusMessage)
        } finally {
            scope.cancel()
        }
    }
}
