package uz.alien.dictup.feature.story

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import uz.alien.dictup.core.data.repository.CourseRepository
import uz.alien.dictup.core.datastore.AppPreferences
import uz.alien.dictup.core.designsystem.component.SpeechRate
import uz.alien.dictup.core.model.Story
import uz.alien.dictup.core.model.UnitRef
import uz.alien.dictup.core.model.WordEntry
import uz.alien.dictup.core.tts.SpeechPlayer
import uz.alien.dictup.navigation.StoryRoute
import javax.inject.Inject

/** O'qish holati: [current] = -1 hech qaysi gap tanlanmagan. */
data class Playback(val current: Int = -1, val isPlaying: Boolean = false)

/**
 * Hikoyani o'qish rejimi: gaplar ketma-ket ovoz chiqarib o'qiladi (eski `StoryViewModel` qoidalari bilan).
 * Har gap o'qib bo'lingach keyingisiga o'tiladi; oxirida boshiga qaytib to'xtaydi.
 */
@HiltViewModel
class StoryViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    courseRepository: CourseRepository,
    private val speechPlayer: SpeechPlayer,
    private val preferences: AppPreferences,
) : ViewModel() {

    private val route = savedStateHandle.toRoute<StoryRoute>()
    private val unit: UnitRef = requireNotNull(UnitRef.of(route.collection, route.part, route.unit))

    private val _story = MutableStateFlow<Story?>(null)
    val story: StateFlow<Story?> = _story.asStateFlow()

    val words: StateFlow<List<WordEntry>> = courseRepository.observeUnitWords(unit)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _playback = MutableStateFlow(Playback())
    val playback: StateFlow<Playback> = _playback.asStateFlow()

    /** O'qish tezligi (yuzdan birlarda, 100 = 1.0×). */
    val speechRate: StateFlow<Int> = preferences.speechRate.map { SpeechRate.fromStored(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SpeechRate.DEFAULT)

    /** Ekranda chizilgan gaplar (matn tayyor bo'lgach beriladi). */
    private var sentences: List<String> = emptyList()
    private var speaking: Job? = null

    init {
        viewModelScope.launch {
            _story.value = courseRepository.getUnitStories(unit).firstOrNull { it.id == route.storyId }
        }
    }

    fun onSentencesReady(list: List<String>) {
        sentences = list
    }

    fun togglePlay() {
        if (_playback.value.isPlaying) {
            pause()
        } else {
            _playback.update { Playback(current = if (it.current == -1) 0 else it.current, isPlaying = true) }
            speakFromCurrent()
        }
    }

    fun next() {
        val state = _playback.value
        if (state.current < sentences.lastIndex) {
            _playback.value = state.copy(current = state.current + 1)
            if (state.isPlaying) speakFromCurrent()
        } else {
            stopAtStart()
        }
    }

    fun previous() {
        val state = _playback.value
        val playing = state.isPlaying && state.current > 0
        val current = if (state.current > -1) state.current - 1 else sentences.lastIndex
        _playback.value = Playback(current, playing)
        if (playing) speakFromCurrent() else speaking?.cancel()
    }

    /** Gap bosilganda: o'qish ketayotgan bo'lsa shu gapdan davom etadi. */
    fun select(index: Int) {
        if (index !in sentences.indices) return
        _playback.update { it.copy(current = index) }
        if (_playback.value.isPlaying) speakFromCurrent()
    }

    fun setSpeechRate(hundredths: Int) {
        viewModelScope.launch { preferences.setSpeechRate(SpeechRate.toStored(hundredths)) }
    }

    fun speakSample() = speechPlayer.speak(SpeechRate.SAMPLE_SENTENCE)

    fun pause() {
        speaking?.cancel()
        _playback.update { it.copy(isPlaying = false) }
    }

    private fun stopAtStart() {
        speaking?.cancel()
        _playback.value = Playback()
    }

    private fun speakFromCurrent() {
        speaking?.cancel()
        speaking = viewModelScope.launch {
            while (true) {
                val sentence = sentences.getOrNull(_playback.value.current) ?: break
                // Nuqtalar TTS'da to'xtash sifatida o'qilmasin (eskisidagidek)
                val completed = speechPlayer.speakAndAwait(sentence.replace(".", " "))
                if (!completed || !_playback.value.isPlaying) break
                if (_playback.value.current < sentences.lastIndex) {
                    _playback.update { it.copy(current = it.current + 1) }
                } else {
                    _playback.value = Playback()
                    break
                }
            }
        }
    }

    override fun onCleared() {
        speechPlayer.stop()
    }
}
