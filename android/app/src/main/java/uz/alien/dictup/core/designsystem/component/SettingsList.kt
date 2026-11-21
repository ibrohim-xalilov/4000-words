package uz.alien.dictup.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.alien.dictup.R
import uz.alien.dictup.core.designsystem.theme.AppFonts
import uz.alien.dictup.core.designsystem.theme.AppShapes
import uz.alien.dictup.core.designsystem.theme.AppTextStyle
import uz.alien.dictup.core.designsystem.theme.AppTheme

/*
 * Sozlamalar va "Biz haqimizda" ro'yxati qismlari (eski `SettingsSectionTitle`, `SettingsCard`,
 * `SettingsRow` uslublari).
 */

/** Bo'lim sarlavhasi: kartadan tepada, kichik qalin yozuv. */
@Composable
fun SettingsSectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier.padding(start = 8.dp, top = 20.dp, bottom = 8.dp),
        style = AppTextStyle(
            fontFamily = AppFonts.Golos, fontSize = 13.sp,
            fontWeight = FontWeight.Bold, color = AppTheme.colors.textNoBackground,
        ),
    )
}

/** Yumaloq burchakli karta; ichidagi qatorlar bosilganda ripple burchakdan chiqmaydi. */
@Composable
fun SettingsCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(AppShapes.Corner18)
            .background(AppTheme.colors.background),
        content = content,
    )
}

/** Kartadagi qatorlar orasidagi ingichka chiziq. */
@Composable
fun SettingsDivider(inset: Dp = 0.dp) {
    Box(
        Modifier
            .padding(horizontal = inset)
            .fillMaxWidth()
            .height(0.6.dp)
            .background(AppTheme.colors.backgroundRipple),
    )
}

/**
 * Butun qator bosiladi (eskisidagidek: switch kichik nishon bo'lgani uchun).
 *
 * @param checked switch'li qator uchun holat: qator `toggleable` bo'ladi (ekran o'quvchilari holatni eshitadi)
 * @param leading chapdagi ikonka yoki avatar
 * @param trailing o'ngdagi switch yoki strelka
 */
@Composable
fun SettingsRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    checked: Boolean? = null,
    leading: @Composable () -> Unit = {},
    trailing: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .then(
                if (checked != null) {
                    Modifier.toggleable(value = checked, role = Role.Switch, onValueChange = { onClick() })
                } else {
                    Modifier.clickable(role = Role.Button, onClick = onClick)
                },
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading()
        Column(Modifier.weight(1f)) {
            SettingsTitle(title)
            SettingsSubtitle(subtitle)
        }
        trailing()
    }
}

@Composable
fun SettingsTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier,
        style = AppTextStyle(fontFamily = AppFonts.Golos, fontSize = 16.sp, color = AppTheme.colors.primaryText),
    )
}

@Composable
fun SettingsSubtitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier.padding(top = 2.dp),
        style = AppTextStyle(fontFamily = AppFonts.Golos, fontSize = 13.sp, color = AppTheme.colors.textNoBackground),
    )
}

/** Qator boshidagi 24dp ikonka (drawer qatorlaridagidek). */
@Composable
fun SettingsRowIcon(@DrawableRes icon: Int) {
    Image(
        painter = painterResource(icon),
        contentDescription = null,
        modifier = Modifier
            .padding(end = 20.dp)
            .size(24.dp),
    )
}

/** Qator oxiridagi strelka (tashqi havola). */
@Composable
fun SettingsRowChevron() {
    Image(
        painter = painterResource(R.drawable.v_chevron_right),
        contentDescription = null,
        modifier = Modifier
            .padding(start = 8.dp)
            .size(24.dp),
    )
}
