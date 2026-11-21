package uz.alien.dictup.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import uz.alien.dictup.core.designsystem.theme.AppTheme

/** Eski `LinearProgressIndicator` (4dp, yumaloq uchlar, trek va to'lgan qism orasida bo'shliqsiz). */
@Composable
fun ProgressLine(
    percent: Int,
    color: Color,
    modifier: Modifier = Modifier,
    trackColor: Color = AppTheme.colors.track,
    thickness: Dp = 4.dp,
) {
    Box(
        modifier
            .height(thickness)
            .clip(CircleShape)
            .background(trackColor),
    ) {
        if (percent > 0) {
            Box(
                Modifier
                    .fillMaxWidth(percent.coerceAtMost(100) / 100f)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(color),
            )
        }
    }
}
