package com.ajedrezrpg.shared.ui

import com.ajedrezrpg.shared.data.InMemoryKingdomRepository
import com.ajedrezrpg.shared.data.InMemoryPreferencesRepository
import com.ajedrezrpg.shared.domain.army.ArmyFactory
import com.ajedrezrpg.shared.domain.army.ArmorStyle
import com.ajedrezrpg.shared.domain.army.PreferencesState
import com.ajedrezrpg.shared.domain.army.SoldierAppearance
import com.ajedrezrpg.shared.domain.army.SoldierClass
import com.ajedrezrpg.shared.domain.army.SoldierOrder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class AppStateHolderTest {

    @Test
    fun recorridoCompletoFundacionOrdenEjercitoYPersistenciaSimulada() = runBlocking {
        val kingdomRepo = InMemoryKingdomRepository()
        val prefsRepo = InMemoryPreferencesRepository()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val holder = AppStateHolder(kingdomRepo, prefsRepo, scope, clockMs = { 42L })
            holder.initialize()
            assertIs<AppRoute.Foundation>(holder.state.value.route)

            holder.selectSuggestedKingdomName("Nébrya")
            holder.continueToOrderSelection()
            assertIs<AppRoute.OrderSelection>(holder.state.value.route)

            holder.selectDraftOrder(SoldierOrder.ONICE)
            holder.confirmOrderSelection()
            assertIs<AppRoute.Army>(holder.state.value.route)

            val originalIds = holder.state.value.kingdom!!.soldiers.map { it.id }
            assertEquals(16, originalIds.size)

            // Renombrar dos peones, vestir a Mara de gala y cambiar de orden
            holder.renameSoldier(ArmyFactory.MARA_ID, "Mara de Nébrya")
            holder.renameSoldier("pawn_d2", "Clara")
            holder.saveSoldierAppearance(
                ArmyFactory.MARA_ID,
                SoldierClass.PAWN,
                SoldierAppearance(ArmorStyle.GALA)
            )
            holder.openOrderChange()
            holder.selectDraftOrder(SoldierOrder.ALBA)
            holder.confirmOrderSelection()

            // Simular cierre de proceso y reapertura con un nuevo AppStateHolder sobre los mismos repositorios
            val reopened = AppStateHolder(kingdomRepo, prefsRepo, scope, clockMs = { 99L })
            reopened.initialize()

            val kingdom = reopened.state.value.kingdom
            assertNotNull(kingdom)
            assertIs<AppRoute.Army>(reopened.state.value.route)
            assertEquals("Nébrya", kingdom.name)
            assertEquals(SoldierOrder.ALBA, kingdom.order)
            assertEquals(originalIds, kingdom.soldiers.map { it.id })
            assertEquals("Mara de Nébrya", kingdom.soldierById(ArmyFactory.MARA_ID)?.name)
            assertEquals("Clara", kingdom.soldierById("pawn_d2")?.name)
            assertEquals(
                ArmorStyle.GALA,
                kingdom.soldierById(ArmyFactory.MARA_ID)?.appearanceFor(SoldierClass.PAWN)?.armorStyle
            )
            // Otro peón permanece en campaña
            assertEquals(
                ArmorStyle.CAMPANA,
                kingdom.soldierById("pawn_a2")?.appearanceFor(SoldierClass.PAWN)?.armorStyle
            )
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun preferenciasLocalesSePersisten() = runBlocking {
        val kingdomRepo = InMemoryKingdomRepository()
        val prefsRepo = InMemoryPreferencesRepository(PreferencesState())
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val holder = AppStateHolder(kingdomRepo, prefsRepo, scope)
            holder.initialize()
            holder.setDarkTheme(false)
            holder.setHighContrast(true)
            holder.setReducedMotion(true)

            val loaded = prefsRepo.loadPreferences()
            assertEquals(false, loaded.darkTheme)
            assertTrue(loaded.highContrast)
            assertTrue(loaded.reducedMotion)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun navegacionYRetrocesoEntrePantallasFuncionaCorrectamente(): Unit = runBlocking {
        val kingdomRepo = InMemoryKingdomRepository()
        val prefsRepo = InMemoryPreferencesRepository()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val holder = AppStateHolder(kingdomRepo, prefsRepo, scope)
            holder.initialize()
            holder.selectSuggestedKingdomName("Aguas Frías")
            holder.quickCreateKingdom()
            assertIs<AppRoute.Army>(holder.state.value.route)

            holder.openCompany()
            assertIs<AppRoute.Company>(holder.state.value.route)

            holder.openSoldierDetail(ArmyFactory.MARA_ID)
            assertIs<AppRoute.SoldierDetail>(holder.state.value.route)

            holder.openArmory(ArmyFactory.MARA_ID)
            assertIs<AppRoute.Armory>(holder.state.value.route)

            assertTrue(holder.navigateBack())
            assertIs<AppRoute.SoldierDetail>(holder.state.value.route)

            assertTrue(holder.navigateBack())
            assertIs<AppRoute.Company>(holder.state.value.route)

            assertTrue(holder.navigateBack())
            assertIs<AppRoute.Army>(holder.state.value.route)

            holder.openDungeon()
            assertIs<AppRoute.Dungeon>(holder.state.value.route)
            assertTrue(holder.navigateBack())
            assertIs<AppRoute.Army>(holder.state.value.route)

            holder.openMatchSetup()
            assertIs<AppRoute.MatchSetup>(holder.state.value.route)
            holder.openNearbyDuel()
            assertIs<AppRoute.NearbyDuel>(holder.state.value.route)
            assertTrue(holder.navigateBack())
            assertIs<AppRoute.MatchSetup>(holder.state.value.route)
            assertTrue(holder.navigateBack())
            assertIs<AppRoute.Army>(holder.state.value.route)
            Unit
        } finally {
            scope.cancel()
        }
    }
}
