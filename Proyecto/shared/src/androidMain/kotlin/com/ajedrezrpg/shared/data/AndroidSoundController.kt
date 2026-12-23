package com.ajedrezrpg.shared.data

import android.media.AudioManager
import android.media.ToneGenerator
import com.ajedrezrpg.shared.design.SoundController
import com.ajedrezrpg.shared.design.SoundEffect

/**
 * Implementación Android ligera de [SoundController].
 * Respeta volúmenes separados (efectos y música), no reproduce en segundo plano
 * y no requiere archivos ni permisos externos.
 */
class AndroidSoundController : SoundController {

    private var sfxVolume: Int = 70
    private var musicVolume: Int = 40
    private var paused: Boolean = false
    private var toneGenerator: ToneGenerator? = null

    override fun updateVolumes(sfxVolume: Int, musicVolume: Int) {
        this.sfxVolume = sfxVolume.coerceIn(0, 100)
        this.musicVolume = musicVolume.coerceIn(0, 100)
        if (this.sfxVolume == 0) {
            release()
        } else if (!paused && toneGenerator != null) {
            release()
            toneGenerator = createGenerator()
        }
    }

    override fun play(effect: SoundEffect) {
        if (paused || sfxVolume <= 0) return
        val gen = toneGenerator ?: createGenerator().also { toneGenerator = it } ?: return
        val (tone, durationMs) = when (effect) {
            SoundEffect.MOVE -> ToneGenerator.TONE_PROP_BEEP to 45
            SoundEffect.CAPTURE -> ToneGenerator.TONE_PROP_BEEP2 to 85
            SoundEffect.CHECK -> ToneGenerator.TONE_PROP_ACK to 110
            SoundEffect.PROMOTION -> ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD to 140
            SoundEffect.VICTORY -> ToneGenerator.TONE_CDMA_CONFIRM to 180
            SoundEffect.CONFIRM -> ToneGenerator.TONE_PROP_BEEP to 35
        }
        runCatching { gen.startTone(tone, durationMs) }
    }

    override fun onPause() {
        paused = true
        release()
    }

    override fun onResume() {
        paused = false
    }

    override fun release() {
        runCatching { toneGenerator?.release() }
        toneGenerator = null
    }

    private fun createGenerator(): ToneGenerator? = runCatching {
        ToneGenerator(AudioManager.STREAM_MUSIC, sfxVolume.coerceIn(1, 100))
    }.getOrNull()
}
