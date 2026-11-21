package uz.alien.dictup.feature.pick

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import uz.alien.dictup.core.data.repository.ProgressRepository
import uz.alien.dictup.core.datastore.AppPreferences
import uz.alien.dictup.core.domain.NextLesson
import uz.alien.dictup.core.model.Course
import uz.alien.dictup.navigation.PickRoute
import javax.inject.Inject

sealed interface PickEvent {
    data class OpenLesson(val course: Course, val part: Int, val unit: Int, val storyNumber: Int = 0) : PickEvent

    /** Hamma unitlar 100%: test sahifasiga. */
    data object AllCompleted : PickEvent
}

@HiltViewModel
class PickViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val progressRepository: ProgressRepository,
    private val preferences: AppPreferences,
) : ViewModel() {

    private val route = savedStateHandle.toRoute<PickRoute>()
    val course: Course = Course.fromId(route.collection) ?: Course.BEGINNER

    private val _currentPart = MutableStateFlow(route.part.takeIf(course::isValidPart) ?: 0)

    /** Ko'rinib turgan bo'lim (sahifa). ViewModel uni o'zgartirsa, sahifa ham aylanadi. */
    val currentPart: StateFlow<Int> = _currentPart.asStateFlow()

    /** Har bir bo'lim unitlari foizlari; null: hali hisoblanmagan. */
    val unitProgress: StateFlow<List<List<Int>>?> = combine(
        (0 until course.partCount).map { progressRepository.observeUnitProgress(course, it) },
    ) { it.toList() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _events = Channel<PickEvent>(Channel.BUFFERED)
    val events: Flow<PickEvent> = _events.receiveAsFlow()

    init {
        // Eskisidagidek ekran ochilishi bilan joriy bo'lim "oxirgi bo'lim" bo'ladi
        onPartShown(_currentPart.value)
        // Bir martalik ishlar burilishda takrorlanmasin
        if (savedStateHandle.get<Boolean>(KEY_START_HANDLED) != true) {
            savedStateHandle[KEY_START_HANDLED] = true
            when {
                route.unit != null && course.isValidUnit(route.unit) ->
                    _events.trySend(PickEvent.OpenLesson(course, _currentPart.value, route.unit, route.storyNumber))
                // "Keyingi dars": qidiruv eskisidagidek birinchi bo'limdan boshlanadi
                route.autoOpen -> continueLearning(fromStart = true)
            }
        }
    }

    /** Sahifa almashganda (bosish yoki surish). */
    fun onPartShown(part: Int) {
        if (!course.isValidPart(part)) return
        _currentPart.value = part
        viewModelScope.launch { preferences.setLastPart(part) }
    }

    fun onUnitClick(unit: Int) {
        _events.trySend(PickEvent.OpenLesson(course, _currentPart.value, unit))
    }

    /** "Davom etish": joriy bo'limdan boshlab birinchi tugallanmagan unit. */
    fun continueLearning(fromStart: Boolean = false) {
        viewModelScope.launch {
            val start = if (fromStart) 0 else _currentPart.value
            val progress = (0 until course.partCount).map { progressRepository.observeUnitProgress(course, it).first() }
            val next = NextLesson.firstIncompleteUnit(start, progress)
            if (next == null) {
                _events.send(PickEvent.AllCompleted)
                return@launch
            }
            val (part, unit) = next
            onPartShown(part)
            _events.send(PickEvent.OpenLesson(course, part, unit))
        }
    }

    private companion object {
        const val KEY_START_HANDLED = "start_handled"
    }
}
