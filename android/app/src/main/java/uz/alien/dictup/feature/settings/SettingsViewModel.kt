package uz.alien.dictup.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import uz.alien.dictup.core.datastore.AppPreferences
import uz.alien.dictup.core.datastore.NewsPreferences
import uz.alien.dictup.core.designsystem.component.SpeechRate
import uz.alien.dictup.core.notifications.NewsNotifications
import uz.alien.dictup.core.tts.SpeechPlayer
import javax.inject.Inject

data class SettingsUiState(
    /** Yuzdan birlarda (100 = 1.0×). */
    val speechRate: Int = SpeechRate.DEFAULT,
    val soundEffects: Boolean = true,
    val music: Boolean = true,
    /** Yangiliklar bildirishnomasi: sozlamada yoqilgan va tizim ruxsat bergan. */
    val newsNotifications: Boolean = false,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferences: AppPreferences,
    private val speechPlayer: SpeechPlayer,
    private val newsPreferences: NewsPreferences,
    private val newsNotifications: NewsNotifications,
) : ViewModel() {

    private val allowedBySystem = MutableStateFlow(newsNotifications.allowedBySystem())

    val uiState: StateFlow<SettingsUiState> = combine(
        preferences.speechRate,
        preferences.soundEffectsEnabled,
        preferences.musicEnabled,
        newsPreferences.notificationsEnabled,
        allowedBySystem,
    ) { rate, sfx, music, news, allowed ->
        SettingsUiState(SpeechRate.fromStored(rate), sfx, music, newsNotifications = news && allowed)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    /** Darhol saqlanadi va TTS'ga qo'llanadi. */
    fun setSpeechRate(hundredths: Int) {
        viewModelScope.launch { preferences.setSpeechRate(SpeechRate.toStored(hundredths)) }
    }

    /** "Sinab ko'rish": tanlangan tezlikda namunaviy gap. */
    fun speakSample() = speechPlayer.speak(SpeechRate.SAMPLE_SENTENCE)

    fun stopSpeaking() = speechPlayer.stop()

    fun toggleSoundEffects() {
        viewModelScope.launch { preferences.setSoundEffectsEnabled(!uiState.value.soundEffects) }
    }

    /** Ruxsat ilovadan tashqarida ham o'zgarishi mumkin: ekranga qaytilganda qayta tekshiriladi. */
    fun checkNotificationAccess() {
        allowedBySystem.value = newsNotifications.allowedBySystem()
    }

    /** @param requestAccess yoqilmoqchi, lekin tizim ruxsati yo'q bo'lsa chaqiriladi */
    fun toggleNewsNotifications(requestAccess: () -> Unit) {
        val enable = !uiState.value.newsNotifications
        viewModelScope.launch { newsPreferences.setNotificationsEnabled(enable) }
        if (enable && !newsNotifications.allowedBySystem()) requestAccess()
    }

    fun toggleMusic() {
        viewModelScope.launch { preferences.setMusicEnabled(!uiState.value.music) }
    }
}
