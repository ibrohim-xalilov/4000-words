package uz.alien.dictup.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import uz.alien.dictup.core.datastore.AppPreferences
import uz.alien.dictup.core.designsystem.component.SpeechRate
import uz.alien.dictup.core.tts.SpeechPlayer
import javax.inject.Inject

data class SettingsUiState(
    /** Yuzdan birlarda (100 = 1.0×). */
    val speechRate: Int = SpeechRate.DEFAULT,
    val soundEffects: Boolean = true,
    val music: Boolean = true,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferences: AppPreferences,
    private val speechPlayer: SpeechPlayer,
) : ViewModel() {

    val uiState: StateFlow<SettingsUiState> = combine(
        preferences.speechRate,
        preferences.soundEffectsEnabled,
        preferences.musicEnabled,
    ) { rate, sfx, music ->
        SettingsUiState(SpeechRate.fromStored(rate), sfx, music)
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

    fun toggleMusic() {
        viewModelScope.launch { preferences.setMusicEnabled(!uiState.value.music) }
    }
}
