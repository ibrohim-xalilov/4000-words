package uz.alien.dictup.feature.lesson

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import uz.alien.dictup.core.data.repository.CourseRepository
import uz.alien.dictup.core.model.Course
import uz.alien.dictup.core.model.Story
import uz.alien.dictup.core.model.UnitRef
import uz.alien.dictup.core.model.WordEntry
import uz.alien.dictup.core.tts.SpeechPlayer
import uz.alien.dictup.navigation.LessonRoute
import javax.inject.Inject

/** Hikoya holati: yuklanmoqda, yo'q (blok yashiriladi) yoki bor. */
sealed interface LessonStory {
    data object Loading : LessonStory
    data object None : LessonStory
    data class Available(val story: Story) : LessonStory
}

@HiltViewModel
class LessonViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    courseRepository: CourseRepository,
    private val speechPlayer: SpeechPlayer,
) : ViewModel() {

    private val route = savedStateHandle.toRoute<LessonRoute>()
    val unit: UnitRef = requireNotNull(UnitRef.of(route.collection, route.part, route.unit)) { "Invalid unit: $route" }

    /** Unit so'zlari; testdan keyin ballar o'zgarsa avtomatik yangilanadi. null: yuklanmoqda. */
    val words: StateFlow<List<WordEntry>?> = courseRepository.observeUnitWords(unit)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _story = MutableStateFlow<LessonStory>(LessonStory.Loading)

    /** Eskisidagidek faqat bitta (birinchi haqiqiy) hikoya ko'rsatiladi. */
    val story: StateFlow<LessonStory> = _story.asStateFlow()

    /** To'plamdagi keyingi unit (bo'lim oxirida keyingi bo'limning birinchisi); oxirgisida null. */
    val nextUnit: UnitRef? = nextUnitOf(unit)

    init {
        viewModelScope.launch {
            val story = courseRepository.getUnitStories(unit).firstOrNull()
            _story.value = if (story == null) LessonStory.None else LessonStory.Available(story)
        }
    }

    /** Nuqtalar TTS'da to'xtash sifatida o'qilmasin (eskisidagidek). */
    fun speak(text: String) = speechPlayer.speak(text.replace(".", " "))

    override fun onCleared() {
        speechPlayer.stop()
    }

    companion object {
        fun nextUnitOf(unit: UnitRef): UnitRef? {
            val course: Course = unit.course
            return when {
                course.isValidUnit(unit.unit + 1) -> UnitRef.of(course, unit.part, unit.unit + 1)
                course.isValidPart(unit.part + 1) -> UnitRef.of(course, unit.part + 1, 0)
                else -> null
            }
        }
    }
}
