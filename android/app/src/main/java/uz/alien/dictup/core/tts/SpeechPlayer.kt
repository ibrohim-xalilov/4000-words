package uz.alien.dictup.core.tts

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import uz.alien.dictup.core.common.ApplicationScope
import uz.alien.dictup.core.datastore.AppPreferences
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/** Inglizcha matnni ovoz chiqarib o'qish. */
interface SpeechPlayer {
    /** Oldingi o'qishni to'xtatib, [text] ni o'qiydi. */
    fun speak(text: String)

    /**
     * [text] ni o'qiydi va tugashini kutadi (hikoyani gapma-gap o'qish uchun).
     * Bekor qilinsa yoki yangi o'qish boshlansa, o'qish to'xtaydi.
     * @return oxirigacha o'qildimi
     */
    suspend fun speakAndAwait(text: String): Boolean

    fun stop()
}

/**
 * [TextToSpeech] ustidagi yagona o'qituvchi. Tezlik va balandlik sozlamalari darhol qo'llanadi.
 * Har bir o'qishning o'z identifikatori bor: eskisidagidek bitta umumiy callback boshqa chaqiruvchining
 * natijasini "o'g'irlab" ketmaydi.
 */
@Singleton
class AndroidSpeechPlayer @Inject constructor(
    @ApplicationContext context: Context,
    preferences: AppPreferences,
    @ApplicationScope scope: CoroutineScope,
) : SpeechPlayer {

    private val ready = CompletableDeferred<Boolean>()
    private val pending = ConcurrentHashMap<String, CompletableDeferred<Boolean>>()

    private val tts = TextToSpeech(context) { status ->
        ready.complete(status == TextToSpeech.SUCCESS)
    }

    init {
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String) = Unit
            override fun onDone(utteranceId: String) {
                pending.remove(utteranceId)?.complete(true)
            }
            override fun onStop(utteranceId: String, interrupted: Boolean) {
                pending.remove(utteranceId)?.complete(false)
            }
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String) {
                pending.remove(utteranceId)?.complete(false)
            }
        })
        scope.launch {
            if (!ready.await()) return@launch
            tts.language = Locale.US
            combine(preferences.speechRate, preferences.speechPitch, ::Pair).collect { (rate, pitch) ->
                tts.setSpeechRate(rate)
                tts.setPitch(pitch)
            }
        }
    }

    override fun speak(text: String) {
        enqueue(text)
    }

    override suspend fun speakAndAwait(text: String): Boolean {
        if (!ready.await()) return false
        val (id, done) = enqueue(text)
        return try {
            done.await()
        } catch (e: CancellationException) {
            // Faqat o'zi hali o'qilayotgan bo'lsa to'xtatadi: yangi o'qishni tasodifan to'xtatib qo'ymasin
            if (pending.remove(id) != null) tts.stop()
            throw e
        }
    }

    override fun stop() {
        tts.stop()
        pending.values.forEach { it.complete(false) }
        pending.clear()
    }

    private fun enqueue(text: String): Pair<String, CompletableDeferred<Boolean>> {
        val id = UUID.randomUUID().toString()
        val done = CompletableDeferred<Boolean>()
        // QUEUE_FLUSH oldingisini to'xtatadi: uning kutuvchisi ham "to'xtatildi" natijasini oladi
        pending.values.forEach { it.complete(false) }
        pending.clear()
        pending[id] = done
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, id)
        return id to done
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class SpeechModule {
    @Binds
    abstract fun bindSpeechPlayer(impl: AndroidSpeechPlayer): SpeechPlayer
}
