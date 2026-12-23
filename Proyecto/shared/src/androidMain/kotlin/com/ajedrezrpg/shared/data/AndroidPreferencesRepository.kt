package com.ajedrezrpg.shared.data

import android.content.Context
import com.ajedrezrpg.shared.domain.army.PreferencesRepository
import com.ajedrezrpg.shared.domain.army.PreferencesState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Preferencias locales en Android respaldadas por SharedPreferences.
 *
 * Implementa el contrato [PreferencesRepository] para poder sustituirse por
 * DataStore Preferences sin cambiar dominio ni pantallas cuando la dependencia
 * esté disponible en el entorno de compilación.
 */
class AndroidPreferencesRepository(
    context: Context
) : PreferencesRepository {

    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    override suspend fun loadPreferences(): PreferencesState = withContext(Dispatchers.IO) {
        PreferencesState(
            darkTheme = prefs.getBoolean(KEY_DARK_THEME, true),
            reducedMotion = prefs.getBoolean(KEY_REDUCED_MOTION, false),
            highContrast = prefs.getBoolean(KEY_HIGH_CONTRAST, false),
            sfxVolume = prefs.getInt(KEY_SFX_VOLUME, 70).coerceIn(0, 100),
            musicVolume = prefs.getInt(KEY_MUSIC_VOLUME, 40).coerceIn(0, 100)
        )
    }

    override suspend fun savePreferences(preferences: PreferencesState) = withContext(Dispatchers.IO) {
        prefs.edit()
            .putBoolean(KEY_DARK_THEME, preferences.darkTheme)
            .putBoolean(KEY_REDUCED_MOTION, preferences.reducedMotion)
            .putBoolean(KEY_HIGH_CONTRAST, preferences.highContrast)
            .putInt(KEY_SFX_VOLUME, preferences.sfxVolume.coerceIn(0, 100))
            .putInt(KEY_MUSIC_VOLUME, preferences.musicVolume.coerceIn(0, 100))
            .apply()
    }

    private companion object {
        const val PREFS_NAME = "ajedrez_rpg_preferences"
        const val KEY_DARK_THEME = "dark_theme"
        const val KEY_REDUCED_MOTION = "reduced_motion"
        const val KEY_HIGH_CONTRAST = "high_contrast"
        const val KEY_SFX_VOLUME = "sfx_volume"
        const val KEY_MUSIC_VOLUME = "music_volume"
    }
}
