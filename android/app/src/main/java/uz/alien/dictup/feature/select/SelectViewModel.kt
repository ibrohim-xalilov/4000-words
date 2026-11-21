package uz.alien.dictup.feature.select

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import uz.alien.dictup.core.data.repository.ProgressRepository
import uz.alien.dictup.core.datastore.AppPreferences
import uz.alien.dictup.core.model.Course
import uz.alien.dictup.navigation.QuizRoute
import javax.inject.Inject
import kotlin.random.Random

/** Tanlangan unit manzili. */
data class UnitKey(val collection: Int, val part: Int, val unit: Int)

/** Ekran ochilgandagi joylashuv: oxirgi to'plam va har to'plamning oxirgi bo'limi. */
data class SelectPositions(val collection: Int, val parts: List<Int>)

/** Har to'plam uchun test soni (5 qadam bilan) va uning yuqori chegarasi. */
data class QuizCount(val value: Int = DEFAULT_QUIZ_COUNT, val max: Int = DEFAULT_QUIZ_COUNT)

sealed interface SelectEvent {
    data class StartQuiz(val route: QuizRoute) : SelectEvent
    data object NothingSelected : SelectEvent
}

@HiltViewModel
class SelectViewModel @Inject constructor(
    progressRepository: ProgressRepository,
    private val preferences: AppPreferences,
) : ViewModel() {

    private val _positions = MutableStateFlow<SelectPositions?>(null)

    /** null: hali o'qilmagan (sahifalar to'g'ri joydan ochilishi uchun kutiladi). */
    val positions: StateFlow<SelectPositions?> = _positions.asStateFlow()

    private var currentCollection = 0
    private val currentParts = IntArray(Course.entries.size)

    private val _selected = MutableStateFlow<Set<UnitKey>>(emptySet())
    val selected: StateFlow<Set<UnitKey>> = _selected.asStateFlow()

    private val _quizCounts = MutableStateFlow(List(Course.entries.size) { QuizCount() })
    val quizCounts: StateFlow<List<QuizCount>> = _quizCounts.asStateFlow()

    /** To'plam -> bo'lim -> unit foizlari. */
    val progress: StateFlow<Map<Course, List<List<Int>>>?> = combine(
        Course.entries.flatMap { course ->
            (0 until course.partCount).map { part -> progressRepository.observeUnitProgress(course, part) }
        },
    ) { all ->
        var index = 0
        Course.entries.associateWith { course -> List(course.partCount) { all[index++] } }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _events = Channel<SelectEvent>(Channel.BUFFERED)
    val events: Flow<SelectEvent> = _events.receiveAsFlow()

    init {
        viewModelScope.launch {
            val collection = preferences.selectLastCollection().takeIf { Course.fromId(it) != null } ?: 0
            val parts = Course.entries.map { course ->
                preferences.selectLastPart(course.id).takeIf(course::isValidPart) ?: 0
            }
            currentCollection = collection
            parts.forEachIndexed { i, p -> currentParts[i] = p }
            _positions.value = SelectPositions(collection, parts)
        }
    }

    fun onCollectionShown(collection: Int) {
        if (Course.fromId(collection) == null) return
        currentCollection = collection
        viewModelScope.launch { preferences.setSelectLastCollection(collection) }
    }

    fun onPartShown(collection: Int, part: Int) {
        val course = Course.fromId(collection) ?: return
        if (!course.isValidPart(part)) return
        currentParts[collection] = part
        viewModelScope.launch { preferences.setSelectLastPart(collection, part) }
    }

    fun toggle(key: UnitKey) = updateSelection { if (key in it) it - key else it + key }

    /** Sudrab tanlash: barmoq o'tgan unitlar [selected] holatiga keltiriladi. */
    fun setSelected(key: UnitKey, selected: Boolean) = updateSelection { if (selected) it + key else it - key }

    fun selectAll() = updateCurrentPart { units, _ -> units }

    fun clearAll() = updateCurrentPart { _, _ -> emptySet() }

    fun invertAll() = updateCurrentPart { units, current -> units - current }

    fun randomSelect(random: Random = Random.Default) = updateCurrentPart { units, _ ->
        units.filterTo(mutableSetOf()) { random.nextBoolean() }
    }

    fun setQuizCount(collection: Int, value: Int) {
        _quizCounts.update { counts ->
            counts.mapIndexed { i, c -> if (i == collection) c.copy(value = value.coerceIn(MIN_QUIZ_COUNT, c.max)) else c }
        }
    }

    fun startQuiz() {
        val units = _selected.value.filter { it.collection == currentCollection }.sortedWith(compareBy({ it.part }, { it.unit }))
        if (units.isEmpty()) {
            _events.trySend(SelectEvent.NothingSelected)
            return
        }
        _events.trySend(
            SelectEvent.StartQuiz(
                QuizRoute(
                    collection = currentCollection,
                    parts = units.map { it.part },
                    units = units.map { it.unit },
                    questionCount = _quizCounts.value[currentCollection].value,
                ),
            ),
        )
    }

    /** Joriy bo'lim unitlariga amal: (bo'limdagi hamma unitlar, ulardan tanlanganlari) -> yangi tanlov. */
    private fun updateCurrentPart(transform: (Set<UnitKey>, Set<UnitKey>) -> Set<UnitKey>) {
        val course = Course.fromId(currentCollection) ?: return
        val part = currentParts[currentCollection]
        val units = (0 until course.unitsPerPart).mapTo(mutableSetOf()) { UnitKey(course.id, part, it) }
        updateSelection { selected -> (selected - units) + transform(units, selected intersect units) }
    }

    private fun updateSelection(transform: (Set<UnitKey>) -> Set<UnitKey>) {
        _selected.update(transform)
        updateQuizLimits()
    }

    /** Eskisidagi qoida: 1..6 ta unit tanlansa, eng ko'pi = unitlar × 20; qiymat chegaradan oshmaydi. */
    private fun updateQuizLimits() {
        val selected = _selected.value
        _quizCounts.update { counts ->
            counts.mapIndexed { collection, count ->
                val units = selected.count { it.collection == collection }
                if (units in 1..MAX_UNITS_FOR_LIMIT) {
                    val max = units * QUESTIONS_PER_UNIT
                    QuizCount(value = count.value.coerceAtMost(max), max = max)
                } else {
                    count
                }
            }
        }
    }
}

const val MIN_QUIZ_COUNT = 5
const val QUIZ_COUNT_STEP = 5
private const val DEFAULT_QUIZ_COUNT = 20
private const val QUESTIONS_PER_UNIT = 20
private const val MAX_UNITS_FOR_LIMIT = 6
