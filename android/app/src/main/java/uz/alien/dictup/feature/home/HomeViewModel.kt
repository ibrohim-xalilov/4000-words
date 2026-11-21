package uz.alien.dictup.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import uz.alien.dictup.core.data.repository.ProgressRepository
import uz.alien.dictup.core.model.Course
import javax.inject.Inject

/** Drawer sarlavhasidagi umumiy o'zlashtirish: har to'plam bo'limlari foizlarining o'rtachasi. */
data class DrawerProgress(val beginner: Int = 0, val essential: Int = 0)

data class HomeUiState(
    val drawerProgress: DrawerProgress = DrawerProgress(),
    /** O'qilmagan yangiliklar (10-bosqichda Yangiliklar bilan ulanadi). */
    val unreadNews: Int = 0,
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    progressRepository: ProgressRepository,
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = combine(
        progressRepository.observePartProgress(Course.BEGINNER),
        progressRepository.observePartProgress(Course.ESSENTIAL),
    ) { beginner, essential ->
        HomeUiState(drawerProgress = DrawerProgress(beginner.averagePercent(), essential.averagePercent()))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())
}

/** Eskisidagidek butun sonli o'rtacha. */
private fun List<Int>.averagePercent(): Int = if (isEmpty()) 0 else sum() / size
