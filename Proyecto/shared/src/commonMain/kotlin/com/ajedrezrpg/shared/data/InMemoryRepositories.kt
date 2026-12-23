package com.ajedrezrpg.shared.data

import com.ajedrezrpg.shared.domain.army.ArmyFactory
import com.ajedrezrpg.shared.domain.army.KingdomProfile
import com.ajedrezrpg.shared.domain.army.KingdomRepository
import com.ajedrezrpg.shared.domain.army.PreferencesRepository
import com.ajedrezrpg.shared.domain.army.PreferencesState
import com.ajedrezrpg.shared.domain.army.SoldierAppearance
import com.ajedrezrpg.shared.domain.army.SoldierClass
import com.ajedrezrpg.shared.domain.army.SoldierOrder

/**
 * Implementación en memoria de [KingdomRepository] para pruebas comunes, JVM
 * y previsualización sin base de datos física.
 */
class InMemoryKingdomRepository(
    initialKingdom: KingdomProfile? = null
) : KingdomRepository {

    private var current: KingdomProfile? = initialKingdom

    override suspend fun loadKingdom(): KingdomProfile? = current

    override suspend fun saveKingdom(kingdom: KingdomProfile) {
        val errors = ArmyFactory.validateRoster(kingdom.soldiers)
        require(errors.isEmpty()) {
            "Plantilla de reino inválida: ${errors.joinToString(" ")}"
        }
        current = kingdom
    }

    override suspend fun updateOrder(order: SoldierOrder): KingdomProfile? {
        val existing = current ?: return null
        val updated = existing.updateOrder(order)
        current = updated
        return updated
    }

    override suspend fun renameSoldier(soldierId: String, newName: String): KingdomProfile? {
        val existing = current ?: return null
        val updated = existing.renameSoldier(soldierId, newName)
        current = updated
        return updated
    }

    override suspend fun updateSoldierAppearance(
        soldierId: String,
        soldierClass: SoldierClass,
        appearance: SoldierAppearance
    ): KingdomProfile? {
        val existing = current ?: return null
        val updated = existing.updateSoldierAppearance(soldierId, soldierClass, appearance)
        current = updated
        return updated
    }

    override suspend fun clear() {
        current = null
    }
}

/**
 * Implementación en memoria de [PreferencesRepository] para pruebas y JVM.
 */
class InMemoryPreferencesRepository(
    initial: PreferencesState = PreferencesState()
) : PreferencesRepository {

    private var current: PreferencesState = initial

    override suspend fun loadPreferences(): PreferencesState = current

    override suspend fun savePreferences(preferences: PreferencesState) {
        current = preferences
    }
}
