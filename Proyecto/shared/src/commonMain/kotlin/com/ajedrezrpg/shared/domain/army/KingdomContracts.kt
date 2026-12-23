package com.ajedrezrpg.shared.domain.army

/**
 * Preferencias locales del dispositivo (independientes del progreso del reino).
 */
data class PreferencesState(
    val darkTheme: Boolean = true,
    val reducedMotion: Boolean = false,
    val highContrast: Boolean = false,
    val sfxVolume: Int = 70,
    val musicVolume: Int = 40
)

/**
 * Contrato de persistencia del reino y sus 16 soldados.
 * Las implementaciones en memoria (pruebas/JVM) y Room (Android) deben respetar
 * las mismas invariantes de identidad y actualización atómica.
 */
interface KingdomRepository {
    suspend fun loadKingdom(): KingdomProfile?
    suspend fun saveKingdom(kingdom: KingdomProfile)
    suspend fun updateOrder(order: SoldierOrder): KingdomProfile?
    suspend fun renameSoldier(soldierId: String, newName: String): KingdomProfile?
    suspend fun updateSoldierAppearance(
        soldierId: String,
        soldierClass: SoldierClass,
        appearance: SoldierAppearance
    ): KingdomProfile?
    suspend fun clear()
}

/**
 * Contrato de preferencias locales.
 * En Android puede implementarse con SharedPreferences o DataStore Preferences
 * sin afectar al dominio ni a las pantallas.
 */
interface PreferencesRepository {
    suspend fun loadPreferences(): PreferencesState
    suspend fun savePreferences(preferences: PreferencesState)
}
