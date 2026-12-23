package com.ajedrezrpg.shared.design

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Efectos cortos locales (sin red, siempre con equivalente visual en pantalla).
 */
enum class SoundEffect {
    MOVE,
    CAPTURE,
    CHECK,
    PROMOTION,
    VICTORY,
    CONFIRM
}

/**
 * Adaptador de audio local con volúmenes separados y pausa en segundo plano.
 */
interface SoundController {
    fun updateVolumes(sfxVolume: Int, musicVolume: Int)
    fun play(effect: SoundEffect)
    fun onPause()
    fun onResume()
    fun release()
}

object NoOpSoundController : SoundController {
    override fun updateVolumes(sfxVolume: Int, musicVolume: Int) = Unit
    override fun play(effect: SoundEffect) = Unit
    override fun onPause() = Unit
    override fun onResume() = Unit
    override fun release() = Unit
}

val LocalSoundController = staticCompositionLocalOf<SoundController> { NoOpSoundController }
