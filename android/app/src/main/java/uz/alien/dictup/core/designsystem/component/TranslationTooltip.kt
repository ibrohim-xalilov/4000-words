package uz.alien.dictup.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.alien.dictup.core.designsystem.theme.AppTextStyle
import uz.alien.dictup.core.designsystem.theme.AppPalette
import uz.alien.dictup.core.designsystem.theme.AppShapes

/** So'z ustida chiqadigan tarjima "pufakchasi" (eski `lesson_tooltip_translation`). */
@Composable
fun TranslationBubble(text: String, modifier: Modifier = Modifier) {
    // Eskisida gorizontal bo'shliq `16sp` bilan berilgan: shrift kattalashsa u ham kattalashadi
    val horizontal = with(LocalDensity.current) { 16.sp.toDp() }
    Text(
        text = text,
        modifier = modifier
            .background(AppPalette.TooltipBackground, AppShapes.Corner20)
            .padding(horizontal = horizontal, vertical = 8.dp),
        style = AppTextStyle(fontSize = 14.sp, color = AppPalette.White),
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
}
