package uz.alien.dictup.feature.home

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import uz.alien.dictup.core.designsystem.theme.AppTextStyle
import uz.alien.dictup.BuildConfig
import uz.alien.dictup.R
import uz.alien.dictup.core.designsystem.component.PROGRESS_ANIMATION_MS
import uz.alien.dictup.core.designsystem.component.decelerateEasing
import uz.alien.dictup.core.designsystem.theme.AppFonts
import uz.alien.dictup.core.designsystem.theme.AppPalette
import uz.alien.dictup.core.designsystem.theme.AppTheme
import kotlin.math.roundToInt

/** Drawer menyusi amallari. */
data class DrawerActions(
    val onSubscribe: () -> Unit,
    val onNews: () -> Unit,
    val onSettings: () -> Unit,
    val onAbout: () -> Unit,
    val onVersion: () -> Unit,
)

/**
 * Drawer mazmuni (eski `base_navigation`): yashil sarlavha, o'zlashtirish foizlari va menyu.
 *
 * @param progressVisible drawer ochila boshlaganda true: chiziqlar 0 dan haqiqiy foizgacha to'ladi;
 *   yopilganda false: darhol 0 ga qaytadi (keyingi ochilishda yana to'lishi uchun)
 */
@Composable
fun AppDrawerContent(
    progress: DrawerProgress,
    progressVisible: Boolean,
    unreadNews: Int,
    actions: DrawerActions,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxHeight()) {
        DrawerHeader(progress, progressVisible)
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 12.dp, end = 12.dp, top = 12.dp),
        ) {
            DrawerRow(R.drawable.v_send, stringResource(R.string.drawer_subscribe), actions.onSubscribe)
            DrawerRow(R.drawable.v_campaign, stringResource(R.string.drawer_news), actions.onNews) {
                if (unreadNews > 0) NewsCountBadge(unreadNews)
            }
            DrawerRow(R.drawable.v_settings, stringResource(R.string.drawer_settings), actions.onSettings)
            DrawerRow(R.drawable.v_info, stringResource(R.string.drawer_about), actions.onAbout)
        }
        Text(
            text = stringResource(R.string.drawer_version, BuildConfig.VERSION_NAME),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = actions.onVersion,
                )
                .padding(8.dp)
                .padding(WindowInsets.navigationBars.asPaddingValues()),
            style = AppTextStyle(
                fontFamily = AppFonts.Golos,
                fontSize = 12.sp,
                color = AppTheme.colors.textNoBackground,
                textAlign = TextAlign.Center,
            ),
        )
    }
}

@Composable
private fun DrawerHeader(progress: DrawerProgress, progressVisible: Boolean) {
    val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clipToBounds()
            .background(AppTheme.colors.primary)
            .drawBehind {
                // Bezak doiralari: eskisidagi translation qiymatlaridan hisoblangan markazlar
                val circle = Color(0x40FFFFFF)
                drawCircle(circle, radius = 100.dp.toPx(), center = Offset(size.width, statusBar.toPx()))
                drawCircle(circle, radius = 64.dp.toPx(), center = Offset(0f, size.height - 20.dp.toPx()))
            },
    ) {
        // Eskisida sarlavha balandligi 200dp li bezak doirasini ham o'z ichiga olgan (ConstraintLayout wrap_content)
        Column(
            Modifier
                .padding(start = 20.dp, end = 20.dp, bottom = 20.dp, top = statusBar)
                .heightIn(min = 200.dp),
        ) {
            Row(Modifier.padding(top = 24.dp), verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = rememberRoundLauncherIcon(56),
                    contentDescription = null,
                    modifier = Modifier.size(56.dp),
                )
                Column(Modifier.padding(start = 14.dp)) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = AppTextStyle(
                            fontFamily = AppFonts.Golos, fontSize = 20.sp,
                            fontWeight = FontWeight.Bold, color = AppPalette.White,
                        ),
                    )
                    Text(
                        text = stringResource(R.string.drawer_subtitle),
                        style = AppTextStyle(fontFamily = AppFonts.Golos, fontSize = 13.sp, color = Color(0xCCFFFFFF)),
                    )
                }
            }
            MasteryBar(
                label = stringResource(R.string.drawer_beginner),
                percent = progress.beginner,
                visible = progressVisible,
                modifier = Modifier.padding(top = 24.dp),
            )
            MasteryBar(
                label = stringResource(R.string.drawer_essential),
                percent = progress.essential,
                visible = progressVisible,
                modifier = Modifier.padding(top = 14.dp),
            )
        }
    }
}

@Composable
private fun MasteryBar(label: String, percent: Int, visible: Boolean, modifier: Modifier) {
    val animated = remember { Animatable(0f) }
    LaunchedEffect(visible, percent) {
        if (visible) {
            animated.animateTo(percent.coerceIn(0, 100).toFloat(), tween(PROGRESS_ANIMATION_MS, easing = decelerateEasing(1.5f)))
        } else {
            animated.snapTo(0f)
        }
    }
    val value = animated.value.roundToInt()
    Column(modifier.fillMaxWidth()) {
        Row {
            Text(
                text = label,
                modifier = Modifier.weight(1f),
                style = AppTextStyle(fontFamily = AppFonts.Golos, fontSize = 14.sp, color = Color(0xE6FFFFFF)),
            )
            Text(
                text = "$value%",
                style = AppTextStyle(
                    fontFamily = AppFonts.Golos, fontSize = 14.sp,
                    fontWeight = FontWeight.Bold, color = AppPalette.White,
                ),
            )
        }
        Box(
            Modifier
                .padding(top = 6.dp)
                .fillMaxWidth()
                .height(8.dp)
                .background(Color(0x33FFFFFF), RoundedCornerShape(4.dp)),
        ) {
            if (value > 0) {
                Box(
                    Modifier
                        .fillMaxWidth(value / 100f)
                        .fillMaxHeight()
                        .background(AppPalette.White, RoundedCornerShape(4.dp)),
                )
            }
        }
    }
}

@Composable
private fun DrawerRow(
    @DrawableRes icon: Int,
    title: String,
    onClick: () -> Unit,
    trailing: @Composable () -> Unit = {},
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            painter = painterResource(icon),
            contentDescription = null,
            modifier = Modifier
                .padding(end = 20.dp)
                .size(24.dp),
        )
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            style = AppTextStyle(fontFamily = AppFonts.Golos, fontSize = 16.sp, color = AppTheme.colors.primaryText),
        )
        trailing()
    }
}

@Composable
private fun NewsCountBadge(count: Int) {
    Box(
        modifier = Modifier
            .height(22.dp)
            .widthIn(min = 22.dp)
            .background(AppTheme.colors.newsBadge, CircleShape)
            .padding(horizontal = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = if (count > 99) "99+" else count.toString(),
            style = AppTextStyle(
                fontFamily = AppFonts.Golos, fontSize = 12.sp,
                fontWeight = FontWeight.Bold, color = AppPalette.White,
            ),
        )
    }
}

/** Adaptiv ikonka (`mipmap/ic_words_round`) `painterResource` bilan o'qilmaydi: bitmap'ga chiziladi. */
@Composable
private fun rememberRoundLauncherIcon(sizeDp: Int): BitmapPainter {
    val context = LocalContext.current
    val px = with(LocalDensity.current) { sizeDp.dp.roundToPx() }
    return remember(px) {
        val drawable = requireNotNull(ContextCompat.getDrawable(context, R.mipmap.ic_words_round))
        BitmapPainter(drawable.toBitmap(px, px).asImageBitmap())
    }
}
