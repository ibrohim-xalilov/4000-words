package uz.alien.dictup.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.alien.dictup.core.designsystem.theme.AppTextStyle
import uz.alien.dictup.R
import uz.alien.dictup.core.designsystem.theme.AppFonts
import uz.alien.dictup.core.designsystem.theme.AppTheme

/** Chapdagi navigatsiya tugmasi: bosh ekranda menyu (☰), qolganlarida orqaga (←). */
enum class AppBarNavigation { Menu, Back }

/**
 * Ilova bo'ylab yagona app bar (eski `AppBar` view + `base_activity` dagi konteyner):
 * chapda navigatsiya, o'rtada sarlavha, o'ngda ekranga xos action'lar.
 * Status bar va kamera kesimi uchun bo'shliqni o'zi oladi.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppBar(
    title: String,
    navigation: AppBarNavigation?,
    onNavigationClick: () -> Unit,
    modifier: Modifier = Modifier,
    showNavigationBadge: Boolean = false,
    onTitleLongClick: (() -> Unit)? = null,
    windowInsets: WindowInsets = AppBarDefaults.windowInsets,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val colors = AppTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.mainBackground)
            .windowInsetsPadding(windowInsets)
            .height(AppBarDefaults.Height),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (navigation != null) {
            NavigationButton(navigation, showNavigationBadge, onNavigationClick)
        }
        Text(
            text = title,
            modifier = Modifier
                .weight(1f)
                .then(
                    if (onTitleLongClick != null) {
                        Modifier.combinedClickable(
                            interactionSource = null,
                            indication = null,
                            onClick = {},
                            onLongClick = onTitleLongClick,
                        )
                    } else {
                        Modifier
                    }
                ),
            style = AppTextStyle(fontFamily = AppFonts.Golos, fontSize = 18.sp, color = colors.secondaryText),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Row(
            modifier = Modifier.padding(end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = actions,
        )
    }
}

@Composable
private fun NavigationButton(navigation: AppBarNavigation, showBadge: Boolean, onClick: () -> Unit) {
    val (icon, description) = when (navigation) {
        AppBarNavigation.Menu -> R.drawable.v_bars to stringResource(R.string.cd_open_menu)
        AppBarNavigation.Back -> R.drawable.v_arrow_back to stringResource(R.string.cd_back)
    }
    // Eskisida fon shaffof edi: bosilganda ripple ko'rinmaydi
    Box(
        modifier = Modifier
            .padding(horizontal = 12.dp)
            .size(48.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClickLabel = description,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Image(painter = painterResource(icon), contentDescription = description)
        if (showBadge) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 9.dp, end = 7.dp)
                    .size(12.dp)
                    .background(AppTheme.colors.newsBadge, CircleShape)
                    .border(2.dp, AppTheme.colors.mainBackground, CircleShape),
            )
        }
    }
}

/** O'ngdagi ikonka-tugma (48dp, chegarasiz ripple). */
@Composable
fun AppBarIconAction(
    @DrawableRes icon: Int,
    contentDescription: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = false),
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Image(painter = painterResource(icon), contentDescription = contentDescription)
    }
}

/** O'ngdagi yozuvli tugma (masalan, "Keyingi unit ›"); [icon] yozuvdan keyin. */
@Composable
fun AppBarTextAction(
    text: String,
    onClick: () -> Unit,
    @DrawableRes icon: Int? = null,
) {
    val color = AppTheme.colors.primary
    Row(
        modifier = Modifier
            .height(40.dp)
            .clickable(onClick = onClick, role = Role.Button)
            .padding(start = 12.dp, end = if (icon != null) 4.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = text, style = AppTextStyle(fontFamily = AppFonts.Golos, fontSize = 16.sp, color = color))
        if (icon != null) {
            Icon(painter = painterResource(icon), contentDescription = null, tint = color)
        }
    }
}

object AppBarDefaults {
    /** `?attr/actionBarSize` (Material3) */
    val Height = 64.dp

    /** Eskisidagidek: tepada status bar, yonlarda tizim panellari va kamera kesimi. */
    val windowInsets: WindowInsets
        @Composable get() = WindowInsets.systemBars.union(WindowInsets.displayCutout)
            .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
}
