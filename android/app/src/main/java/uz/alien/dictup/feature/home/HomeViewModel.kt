package uz.alien.dictup.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import uz.alien.dictup.core.data.news.NewsRepository
import uz.alien.dictup.core.data.repository.ProgressRepository
import uz.alien.dictup.core.datastore.AppPreferences
import uz.alien.dictup.core.model.Course
import javax.inject.Inject

/** Drawer sarlavhasidagi umumiy o'zlashtirish: har to'plam bo'limlari foizlarining o'rtachasi. */
data class DrawerProgress(val beginner: Int = 0, val essential: Int = 0)

data class HomeUiState(
    /** Har bir kitob (bo'lim) foizi; null: hali hisoblanmagan (chiziq 100% da turadi). */
    val beginnerBooks: List<Int>? = null,
    val essentialBooks: List<Int>? = null,
    val drawerProgress: DrawerProgress = DrawerProgress(),
    /** O'qilmagan yangiliklar: drawer'da son, menyu tugmasi ustida nuqta. */
    val unreadNews: Int = 0,
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    progressRepository: ProgressRepository,
    private val preferences: AppPreferences,
    private val newsRepository: NewsRepository,
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = combine(
        progressRepository.observePartProgress(Course.BEGINNER),
        progressRepository.observePartProgress(Course.ESSENTIAL),
        newsRepository.unreadCount,
    ) { beginner, essential, unread ->
        HomeUiState(
            beginnerBooks = beginner,
            essentialBooks = essential,
            drawerProgress = DrawerProgress(beginner.averagePercent(), essential.averagePercent()),
            unreadNews = unread,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    /** Bosh ekran ko'ringanda: yangi postlar (repository o'zi tez-tez so'ramaydi). */
    fun refreshNews() {
        viewModelScope.launch { newsRepository.refresh() }
    }

    /** Kitob bosilganda: "keyingi dars" uchun oxirgi to'plam eslab qolinadi. */
    fun onBookOpened(course: Course) {
        viewModelScope.launch { preferences.setLastCollection(course.id) }
    }
}

/** Eskisidagidek butun sonli o'rtacha. */
private fun List<Int>.averagePercent(): Int = if (isEmpty()) 0 else sum() / size
