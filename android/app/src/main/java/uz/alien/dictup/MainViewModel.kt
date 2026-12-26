package uz.alien.dictup

import android.content.Intent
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
import kotlinx.coroutines.launch
import uz.alien.dictup.core.data.news.NewsRepository
import uz.alien.dictup.core.data.sync.ContentSyncManager
import uz.alien.dictup.core.datastore.AppPreferences
import uz.alien.dictup.core.domain.NextLessonTarget
import uz.alien.dictup.core.domain.ResolveNextLessonUseCase
import uz.alien.dictup.core.notifications.NewsNotifications
import uz.alien.dictup.navigation.DeepLink
import javax.inject.Inject

/** Ilova ochilishidagi holat: splash shu tayyor bo'lguncha turadi. */
sealed interface LaunchState {
    data object Loading : LaunchState
    data class Ready(val showWelcome: Boolean) : LaunchState
}

@HiltViewModel
class MainViewModel @Inject constructor(
    contentSyncManager: ContentSyncManager,
    appPreferences: AppPreferences,
    private val newsRepository: NewsRepository,
    private val resolveNextLessonUseCase: ResolveNextLessonUseCase,
) : ViewModel() {

    suspend fun resolveNextLesson(): NextLessonTarget = resolveNextLessonUseCase()

    private val showWelcome = MutableStateFlow<Boolean?>(null)

    init {
        viewModelScope.launch { showWelcome.value = appPreferences.consumeWelcome(BuildConfig.VERSION_CODE) }
    }

    /** Birinchi ochilishda ma'lumot bazaga yozilguncha va Welcome qarori chiqquncha [LaunchState.Loading]. */
    val launchState: StateFlow<LaunchState> = combine(
        contentSyncManager.isLocalContentReady,
        showWelcome.asStateFlow(),
    ) { contentReady, welcome ->
        if (contentReady && welcome != null) LaunchState.Ready(welcome) else LaunchState.Loading
    }.stateIn(viewModelScope, SharingStarted.Eagerly, LaunchState.Loading)

    private val _deepLinks = Channel<DeepLink>(Channel.BUFFERED)

    /** Har bir havola bir marta, navigatsiya tayyor bo'lgach bajariladi. */
    val deepLinks: Flow<DeepLink> = _deepLinks.receiveAsFlow()

    fun onIntent(intent: Intent?) {
        if (intent?.getStringExtra(NewsNotifications.EXTRA_OPEN) == NewsNotifications.OPEN_NEWS) {
            // "Oxirgi ilovalar"dan qaytilganda tizim eski intentni qayta beradi: Yangiliklar yana ochilmasin
            if (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return
            _deepLinks.trySend(DeepLink.News)
            // Yangiliklar allaqachon ochiq bo'lsa ham yangi xabar darhol chiqsin
            viewModelScope.launch { newsRepository.refresh(force = true) }
            return
        }
        if (intent?.action != Intent.ACTION_VIEW) return
        val uri = intent.data ?: return
        val link = DeepLink.parse(uri.scheme, uri.host, uri.path, uri.toString(), uri::getQueryParameter)
        if (link != null) _deepLinks.trySend(link)
    }
}
