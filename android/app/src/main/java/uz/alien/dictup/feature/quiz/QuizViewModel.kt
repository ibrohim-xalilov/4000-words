package uz.alien.dictup.feature.quiz

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import uz.alien.dictup.core.common.ApplicationScope
import uz.alien.dictup.core.data.repository.CourseRepository
import uz.alien.dictup.core.data.repository.ProgressRepository
import uz.alien.dictup.core.datastore.AppPreferences
import uz.alien.dictup.core.domain.QuizGenerator
import uz.alien.dictup.core.domain.QuizScore
import uz.alien.dictup.core.model.Answer
import uz.alien.dictup.core.model.QuizQuestion
import uz.alien.dictup.core.model.UnitRef
import uz.alien.dictup.core.model.WordEntry
import uz.alien.dictup.navigation.QuizRoute
import javax.inject.Inject

enum class OptionStatus { NotAnswered, Correct, Wrong }

data class QuizOption(val wordId: Int, val text: String, val status: OptionStatus = OptionStatus.NotAnswered)

/** Test holati. [result] bo'lsa, natija ko'rsatiladi. */
data class QuizUiState(
    val index: Int = 0,
    val total: Int = 0,
    val question: String = "",
    val options: List<QuizOption> = emptyList(),
    val answeredCorrectly: Boolean = false,
    val score: Int = 0,
    /** Progress chizig'i: to'g'ri javob topilgan savollar ulushi (0..100). */
    val progress: Int = 0,
    val result: QuizScore? = null,
) {
    val isLast: Boolean get() = index == total - 1
}

sealed interface QuizEvent {
    data class Answered(val correct: Boolean, val scoreDelta: Int) : QuizEvent
}

@HiltViewModel
class QuizViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val courseRepository: CourseRepository,
    private val progressRepository: ProgressRepository,
    preferences: AppPreferences,
    /** Natija ekran yopilsa ham oxirigacha yozilishi uchun. */
    @ApplicationScope private val appScope: CoroutineScope,
) : ViewModel() {

    private val route = savedStateHandle.toRoute<QuizRoute>()
    private val units: List<UnitRef> = route.parts.zip(route.units).mapNotNull { (part, unit) ->
        UnitRef.of(route.collection, part, unit)
    }

    private val _state = MutableStateFlow(QuizUiState())
    val state: StateFlow<QuizUiState> = _state.asStateFlow()

    private val _events = Channel<QuizEvent>(Channel.BUFFERED)
    val events: Flow<QuizEvent> = _events.receiveAsFlow()

    val soundEffectsEnabled: StateFlow<Boolean> = preferences.soundEffectsEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)
    val musicEnabled: StateFlow<Boolean> = preferences.musicEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    private var words: Map<Int, WordEntry> = emptyMap()
    private var questions: List<QuizQuestion> = emptyList()
    private val answers = mutableListOf<Answer>()
    private var hadWrongOnCurrent = false

    init {
        viewModelScope.launch {
            val pool = courseRepository.getWords(units)
            words = pool.associateBy { it.id }
            start(pool)
        }
    }

    fun answer(wordId: Int) {
        val state = _state.value
        if (state.answeredCorrectly || state.result != null) return
        val option = state.options.firstOrNull { it.wordId == wordId } ?: return
        if (option.status != OptionStatus.NotAnswered) return

        val question = questions[state.index]
        val correct = wordId == question.wordId
        answers += Answer(question.wordId, correct)
        val delta = QuizScore.delta(correct, hadWrongOnCurrent)
        if (!correct) hadWrongOnCurrent = true
        val score = QuizScore.apply(state.score, delta)

        _state.value = state.copy(
            options = state.options.map {
                if (it.wordId == wordId) it.copy(status = if (correct) OptionStatus.Correct else OptionStatus.Wrong) else it
            },
            answeredCorrectly = correct,
            score = score,
            progress = if (correct) (state.index + 1) * 100 / state.total else state.progress,
        )
        _events.trySend(QuizEvent.Answered(correct, score - state.score))
    }

    /** "Keyingi" yoki oxirgi savolda "Natijani ko'rish". */
    fun next() {
        val state = _state.value
        if (!state.answeredCorrectly) return
        if (state.isLast) finish() else showQuestion(state.index + 1)
    }

    /** "Qayta boshlash": shu unitlardan yangi test. */
    fun restart() {
        start(words.values.toList())
    }

    private fun start(pool: List<WordEntry>) {
        questions = QuizGenerator.generate(pool, route.questionCount)
        answers.clear()
        _state.value = QuizUiState(total = questions.size)
        if (questions.isNotEmpty()) showQuestion(0)
    }

    private fun showQuestion(index: Int) {
        val question = questions[index]
        val target = words[question.wordId] ?: return
        hadWrongOnCurrent = false
        _state.update {
            it.copy(
                index = index,
                // Savol bir tilda, variantlar ikkinchisida
                question = if (question.askInNative) target.nativeWord else target.word,
                options = question.optionIds.mapNotNull { id ->
                    words[id]?.let { QuizOption(id, if (question.askInNative) it.word else it.nativeWord) }
                },
                answeredCorrectly = false,
            )
        }
    }

    /** Natija bir marta hisoblanadi va har bir urinish so'z natijasiga yoziladi. */
    private fun finish() {
        val recorded = answers.toList()
        _state.update { it.copy(result = QuizScore.from(recorded)) }
        appScope.launch { progressRepository.recordAnswers(recorded) }
    }
}
