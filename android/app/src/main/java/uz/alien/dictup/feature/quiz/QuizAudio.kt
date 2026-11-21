package uz.alien.dictup.feature.quiz

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.delay
import uz.alien.dictup.R

/**
 * Test ovozlari: to'g'ri/xato effektlari, natijadagi yulduz ovozlari va fonda takrorlanuvchi musiqa.
 * Musiqa sekin kuchayib (fade-in) boshlanadi va sekin pasayib to'xtaydi.
 */
class QuizAudio(context: Context) {

    private val soundPool = SoundPool.Builder()
        .setMaxStreams(3)
        .setAudioAttributes(attributes(AudioAttributes.CONTENT_TYPE_SONIFICATION))
        .build()
    private val correctSound = soundPool.load(context, R.raw.correct, 1)
    private val wrongSound = soundPool.load(context, R.raw.wrong, 1)

    /** Natijada har yulduz chiqqanda (kalimba, har biri bir pog'ona balandroq; `tools/sounds`). */
    private val starSounds = listOf(R.raw.result_star_1, R.raw.result_star_2, R.raw.result_star_3)
        .map { soundPool.load(context, it, 1) }

    private val music: MediaPlayer? = MediaPlayer.create(
        context, R.raw.quiz_loop, attributes(AudioAttributes.CONTENT_TYPE_MUSIC), 0,
    )?.apply { isLooping = true }

    /** Sozlamalarga qarab: o'chirilgan bo'lsa ovoz 0. */
    var soundEffectsVolume = SFX_VOLUME
    var musicMaxVolume = MUSIC_VOLUME

    fun playAnswer(correct: Boolean) {
        soundPool.play(if (correct) correctSound else wrongSound, soundEffectsVolume, soundEffectsVolume, 1, 0, 1f)
    }

    /** @param index 0..2 */
    fun playStar(index: Int) {
        val sound = starSounds.getOrNull(index) ?: return
        soundPool.play(sound, soundEffectsVolume, soundEffectsVolume, 1, 0, 1f)
    }

    /** Musiqa 0 dan [musicMaxVolume] gacha [durationMs] ichida kuchayadi. */
    suspend fun fadeInMusic(durationMs: Long) {
        val player = music ?: return
        player.setVolume(0f, 0f)
        player.start()
        ramp(durationMs) { player.setVolume(musicMaxVolume * it, musicMaxVolume * it) }
    }

    /** Musiqa [durationMs] ichida pasayib, pauza qilinadi. */
    suspend fun fadeOutMusic(durationMs: Long) {
        val player = music ?: return
        if (!player.isPlaying) return
        ramp(durationMs) { player.setVolume(musicMaxVolume * (1 - it), musicMaxVolume * (1 - it)) }
        player.pause()
    }

    fun release() {
        soundPool.release()
        music?.release()
    }

    private suspend fun ramp(durationMs: Long, apply: (Float) -> Unit) {
        repeat(FADE_STEPS) { step ->
            apply((step + 1f) / FADE_STEPS)
            delay(durationMs / FADE_STEPS)
        }
    }

    private companion object {
        const val SFX_VOLUME = 0.8f
        const val MUSIC_VOLUME = 0.32f
        const val FADE_STEPS = 30

        fun attributes(contentType: Int): AudioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(contentType)
            .build()
    }
}

@Composable
fun rememberQuizAudio(): QuizAudio {
    val context = LocalContext.current
    val audio = remember { QuizAudio(context) }
    DisposableEffect(audio) { onDispose { audio.release() } }
    return audio
}
