package uz.alien.dictup.feature.news

import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import uz.alien.dictup.core.common.AppLog
import uz.alien.dictup.core.data.news.NewsRepository
import uz.alien.dictup.core.datastore.NewsPreferences
import uz.alien.dictup.core.domain.NewsReadState
import uz.alien.dictup.core.model.News
import uz.alien.dictup.core.model.PollResult
import uz.alien.dictup.core.notifications.NewsNotifications
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

sealed interface PollState {
    data object Loading : PollState

    /** @param animate natija chiziqlari 0 dan to'lsinmi (ovoz berilgan zahoti) */
    data class Ready(val result: PollResult, val animate: Boolean) : PollState
    data object Error : PollState
}

data class NewsUiState(
    /** Eskidan yangiga. */
    val news: List<News> = emptyList(),
    /** Serverdan birinchi yangilash tugadimi ("yangiliklar yo'q" yozuvi shundan keyin). */
    val loaded: Boolean = false,
    /** Ekran ochilgan paytdagi birinchi o'qilmagan xabar ("Yangi xabarlar" belgisi shu ustida). */
    val firstUnreadId: String? = null,
    val polls: Map<String, PollState> = emptyMap(),
    /** Bildirishnoma taklifi ko'rsatilsinmi (bir marta, ruxsat berilmagan bo'lsa). */
    val askNotifications: Boolean = false,
)

sealed interface NewsEvent {
    data object VoteFailed : NewsEvent
}

@HiltViewModel
class NewsViewModel @Inject constructor(
    private val repository: NewsRepository,
    private val preferences: NewsPreferences,
    private val notifications: NewsNotifications,
) : ViewModel() {

    private val _uiState = MutableStateFlow(NewsUiState())
    val uiState: StateFlow<NewsUiState> = _uiState.asStateFlow()

    private val _events = Channel<NewsEvent>(Channel.BUFFERED)
    val events: Flow<NewsEvent> = _events.receiveAsFlow()

    init {
        viewModelScope.launch {
            // Android 13 dan oldin ruxsat so'ralmaydi, bildirishnoma o'zi ishlaydi
            val ask = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !notifications.allowedBySystem() && !preferences.notificationsAsked()
            _uiState.update { it.copy(askNotifications = ask) }
        }
        viewModelScope.launch {
            // Chegara ochilish paytida olinadi: ko'rsatilgach o'qilgan deb belgilansa ham belgi joyida qoladi
            val seenAtOpen = repository.lastSeen()
            launch {
                repository.news.collect { list ->
                    _uiState.update {
                        it.copy(
                            news = list,
                            loaded = it.loaded || list.isNotEmpty(),
                            firstUnreadId = NewsReadState.firstUnread(list, seenAtOpen)?.id,
                        )
                    }
                    repository.markAllRead()
                }
            }
            repository.refresh(force = true)
            _uiState.update { it.copy(loaded = true) }
        }
    }

    /** Taklif yoqildi yoki yopildi: qaytib ko'rsatilmaydi, keyin Sozlamalardan yoqsa bo'ladi. */
    fun answerNotifications(enable: Boolean) {
        _uiState.update { it.copy(askNotifications = false) }
        viewModelScope.launch {
            preferences.setNotificationsAsked()
            if (enable) preferences.setNotificationsEnabled(true)
        }
    }

    /** So'rovnoma birinchi marta ko'rindi: holati yuklanadi. */
    fun onPollShown(news: News) {
        if (news.poll == null || news.id in _uiState.value.polls) return
        setPoll(news.id, PollState.Loading)
        viewModelScope.launch {
            val state = try {
                PollState.Ready(repository.loadPoll(news), animate = false)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AppLog.w(TAG, e) { "loadPoll failed" }
                PollState.Error
            }
            setPoll(news.id, state)
        }
    }

    fun vote(news: News, option: Int) {
        val poll = news.poll ?: return
        val current = _uiState.value.polls[news.id]
        if (poll.closed || current is PollState.Loading) return
        setPoll(news.id, PollState.Loading)
        viewModelScope.launch {
            val state = try {
                PollState.Ready(repository.vote(news, option), animate = true)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AppLog.w(TAG, e) { "vote failed" }
                _events.send(NewsEvent.VoteFailed)
                PollState.Ready(PollResult.NotVoted, animate = false)
            }
            setPoll(news.id, state)
        }
    }

    private fun setPoll(newsId: String, state: PollState) {
        _uiState.update { it.copy(polls = it.polls + (newsId to state)) }
    }

    private companion object {
        const val TAG = "NewsViewModel"
    }
}
