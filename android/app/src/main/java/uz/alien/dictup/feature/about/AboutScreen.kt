package uz.alien.dictup.feature.about

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.alien.dictup.BuildConfig
import uz.alien.dictup.R
import uz.alien.dictup.core.common.ExternalActions
import uz.alien.dictup.core.designsystem.component.AppBar
import uz.alien.dictup.core.designsystem.component.AppBarNavigation
import uz.alien.dictup.core.designsystem.component.SettingsCard
import uz.alien.dictup.core.designsystem.component.SettingsDivider
import uz.alien.dictup.core.designsystem.component.SettingsRow
import uz.alien.dictup.core.designsystem.component.SettingsRowChevron
import uz.alien.dictup.core.designsystem.component.SettingsRowIcon
import uz.alien.dictup.core.designsystem.component.SettingsSectionTitle
import uz.alien.dictup.core.designsystem.component.rememberLauncherIconPainter
import uz.alien.dictup.core.designsystem.theme.AppFonts
import uz.alien.dictup.core.designsystem.theme.AppTextStyle
import uz.alien.dictup.core.designsystem.theme.AppTheme

private const val DEVELOPER_TELEGRAM = "ibrohim_xalilov"
private const val CONTENT_SPECIALIST_TELEGRAM = "olimxolbekov"
private const val CHANNEL_TELEGRAM = "dictup"

/** Biz haqimizda (eski `AboutActivity`): ilova haqida, loyiha jamoasi va bog'lanish. */
@Composable
fun AboutScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val colors = AppTheme.colors
    Column(
        Modifier
            .fillMaxSize()
            .background(colors.mainBackground),
    ) {
        AppBar(
            title = stringResource(R.string.about_title),
            navigation = AppBarNavigation.Back,
            onNavigationClick = onBack,
        )
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
                .padding(WindowInsets.navigationBars.asPaddingValues()),
        ) {
            AppHeader()

            SettingsSectionTitle(stringResource(R.string.about_team))
            SettingsCard {
                SettingsRow(
                    title = stringResource(R.string.about_developer_name),
                    subtitle = stringResource(R.string.about_developer_role),
                    onClick = { ExternalActions.openTelegram(context, DEVELOPER_TELEGRAM) },
                    // Shaffof rasm: kunduzgi va tungi mavzuga o'zi moslashadi
                    leading = { Avatar(R.drawable.about_avatar_developer, circle = false) },
                    trailing = { SettingsRowChevron() },
                )
                SettingsDivider()
                SettingsRow(
                    title = stringResource(R.string.about_content_name),
                    subtitle = stringResource(R.string.about_content_role),
                    onClick = { ExternalActions.openTelegram(context, CONTENT_SPECIALIST_TELEGRAM) },
                    leading = { Avatar(R.drawable.about_avatar_content, circle = true) },
                    trailing = { SettingsRowChevron() },
                )
            }

            SettingsSectionTitle(stringResource(R.string.about_contact))
            SettingsCard {
                SettingsRow(
                    title = stringResource(R.string.about_channel),
                    subtitle = stringResource(R.string.about_channel_summary),
                    onClick = { ExternalActions.openTelegram(context, CHANNEL_TELEGRAM) },
                    leading = { SettingsRowIcon(R.drawable.v_send) },
                    trailing = { SettingsRowChevron() },
                )
                SettingsDivider()
                SettingsRow(
                    title = stringResource(R.string.about_rate),
                    subtitle = stringResource(R.string.about_rate_summary),
                    onClick = { ExternalActions.openPlayStore(context) },
                    leading = { SettingsRowIcon(R.drawable.v_star_rounded) },
                    trailing = { SettingsRowChevron() },
                )
            }

            Text(
                text = stringResource(R.string.about_footer),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 28.dp),
                style = AppTextStyle(
                    fontFamily = AppFonts.Golos, fontSize = 13.sp,
                    color = colors.textNoBackground, textAlign = TextAlign.Center,
                ),
            )
        }
    }
}

@Composable
private fun AppHeader() {
    val colors = AppTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 16.dp, bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            painter = rememberLauncherIconPainter(96.dp),
            contentDescription = null,
            modifier = Modifier.size(96.dp),
        )
        Text(
            text = stringResource(R.string.welcome_brand),
            modifier = Modifier.padding(top = 14.dp),
            style = AppTextStyle(
                fontFamily = AppFonts.Golos, fontSize = 26.sp,
                fontWeight = FontWeight.Bold, color = colors.primaryText,
            ),
        )
        Text(
            text = stringResource(R.string.about_description),
            modifier = Modifier.padding(top = 4.dp),
            style = AppTextStyle(
                fontFamily = AppFonts.Golos, fontSize = 15.sp,
                color = colors.secondaryText, textAlign = TextAlign.Center,
            ),
        )
        Text(
            text = stringResource(R.string.drawer_version, BuildConfig.VERSION_NAME),
            modifier = Modifier
                .padding(top = 12.dp)
                .background(colors.cardBackground, CircleShape)
                .padding(horizontal = 12.dp, vertical = 4.dp),
            style = AppTextStyle(fontFamily = AppFonts.Golos, fontSize = 13.sp, color = colors.textNoBackground),
        )
    }
}

@Composable
private fun Avatar(@DrawableRes image: Int, circle: Boolean) {
    Image(
        painter = painterResource(image),
        contentDescription = null,
        contentScale = if (circle) ContentScale.Crop else ContentScale.Fit,
        modifier = Modifier
            .padding(end = 16.dp)
            .size(56.dp)
            .then(if (circle) Modifier.clip(CircleShape) else Modifier),
    )
}
