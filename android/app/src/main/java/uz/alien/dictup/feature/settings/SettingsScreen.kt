package uz.alien.dictup.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uz.alien.dictup.R
import uz.alien.dictup.core.designsystem.component.AppBar
import uz.alien.dictup.core.designsystem.component.AppBarNavigation
import uz.alien.dictup.core.designsystem.component.SettingsCard
import uz.alien.dictup.core.designsystem.component.SettingsDivider
import uz.alien.dictup.core.designsystem.component.SettingsRow
import uz.alien.dictup.core.designsystem.component.SettingsRowIcon
import uz.alien.dictup.core.designsystem.component.SettingsSectionTitle
import uz.alien.dictup.core.designsystem.component.SettingsSubtitle
import uz.alien.dictup.core.designsystem.component.SettingsTitle
import uz.alien.dictup.core.designsystem.component.SpeechRateControl
import uz.alien.dictup.core.designsystem.theme.AppFonts
import uz.alien.dictup.core.designsystem.theme.AppPalette
import uz.alien.dictup.core.designsystem.theme.AppTextStyle
import uz.alien.dictup.core.designsystem.theme.AppTheme
import uz.alien.dictup.core.notifications.rememberNotificationRequest

/** Sozlamalar (eski `SettingActivity`): o'qish tezligi, test ovoz effektlari va fon musiqasi. */
@Composable
fun SettingsScreen(onBack: () -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // Ekrandan chiqilganda namunaviy gap o'qilishda davom etmasin
    LifecycleStartEffect(viewModel) { onStopOrDispose { viewModel.stopSpeaking() } }
    LifecycleResumeEffect(viewModel) {
        viewModel.checkNotificationAccess()
        onPauseOrDispose { }
    }
    val requestNotifications = rememberNotificationRequest(openSettings = true, viewModel::checkNotificationAccess)

    SettingsContent(
        state = state,
        onBack = onBack,
        onSpeechRateChange = viewModel::setSpeechRate,
        onTrySpeech = viewModel::speakSample,
        onToggleSoundEffects = viewModel::toggleSoundEffects,
        onToggleMusic = viewModel::toggleMusic,
        onToggleNews = { viewModel.toggleNewsNotifications(requestNotifications) },
    )
}

@Composable
private fun SettingsContent(
    state: SettingsUiState,
    onBack: () -> Unit,
    onSpeechRateChange: (Int) -> Unit,
    onTrySpeech: () -> Unit,
    onToggleSoundEffects: () -> Unit,
    onToggleMusic: () -> Unit,
    onToggleNews: () -> Unit,
) {
    val colors = AppTheme.colors
    Column(
        Modifier
            .fillMaxSize()
            .background(colors.mainBackground),
    ) {
        AppBar(
            title = stringResource(R.string.settings_title),
            navigation = AppBarNavigation.Back,
            onNavigationClick = onBack,
        )
        // Ro'yxat navigatsiya paneli ostigacha boradi, oxirida panel balandligicha bo'shliq
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
                .padding(WindowInsets.navigationBars.asPaddingValues()),
        ) {
            SettingsSectionTitle(stringResource(R.string.settings_voice))
            SettingsCard {
                Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp)) {
                    SettingsTitle(stringResource(R.string.settings_speed))
                    SettingsSubtitle(stringResource(R.string.settings_speed_summary))
                    SpeechRateControl(
                        rate = state.speechRate,
                        onRateChange = onSpeechRateChange,
                        modifier = Modifier.padding(top = 16.dp),
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.End)
                            .padding(top = 8.dp)
                            .height(40.dp)
                            .clickable(role = Role.Button, onClick = onTrySpeech)
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.story_try),
                            style = AppTextStyle(fontFamily = AppFonts.Golos, fontSize = 15.sp, color = colors.secondaryText),
                        )
                    }
                }
            }

            SettingsSectionTitle(stringResource(R.string.settings_sounds))
            SettingsCard {
                SettingsRow(
                    title = stringResource(R.string.settings_sfx),
                    subtitle = stringResource(R.string.settings_sfx_summary),
                    onClick = onToggleSoundEffects,
                    checked = state.soundEffects,
                    leading = { SettingsRowIcon(R.drawable.v_touch) },
                    trailing = { SettingsSwitch(state.soundEffects) },
                )
                SettingsDivider(inset = 16.dp)
                SettingsRow(
                    title = stringResource(R.string.settings_music),
                    subtitle = stringResource(R.string.settings_music_summary),
                    onClick = onToggleMusic,
                    checked = state.music,
                    leading = { SettingsRowIcon(R.drawable.v_music) },
                    trailing = { SettingsSwitch(state.music) },
                )
            }

            SettingsSectionTitle(stringResource(R.string.settings_notifications))
            SettingsCard {
                SettingsRow(
                    title = stringResource(R.string.settings_news),
                    subtitle = stringResource(R.string.settings_news_summary),
                    onClick = onToggleNews,
                    checked = state.newsNotifications,
                    leading = { SettingsRowIcon(R.drawable.v_campaign) },
                    trailing = { SettingsSwitch(state.newsNotifications) },
                )
            }
        }
    }
}

/** Faqat holatni ko'rsatadi: bosish butun qatorda. Ranglar eski Material3 mavzusidan. */
@Composable
private fun SettingsSwitch(checked: Boolean) {
    val colors = AppTheme.colors
    Switch(
        checked = checked,
        onCheckedChange = null,
        modifier = Modifier.padding(start = 12.dp),
        colors = SwitchDefaults.colors(
            checkedThumbColor = AppPalette.White,
            checkedTrackColor = colors.primary,
            checkedBorderColor = colors.primary,
            uncheckedThumbColor = colors.textNoBackground,
            uncheckedTrackColor = colors.innerBackground,
            uncheckedBorderColor = colors.textNoBackground,
        ),
    )
}
