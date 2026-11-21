package uz.alien.dictup.core.designsystem.component

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import uz.alien.dictup.core.designsystem.theme.AppTheme

/**
 * Yuklanish skeleti ("shimmer"): asosiy rang ustidan och chiziq qiya yo'nalishda yuguradi.
 * Animatsiya faqat chizish bosqichida o'qiladi, shuning uchun qayta kompozitsiya bo'lmaydi.
 */
@Composable
fun Modifier.shimmer(
    base: Color = AppTheme.colors.innerBackground,
    highlight: Color = AppTheme.colors.background,
): Modifier {
    val progress = rememberInfiniteTransition(label = "shimmer").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(SHIMMER_MS, easing = LinearEasing), RepeatMode.Restart),
        label = "shimmerProgress",
    )
    return this.drawBehind {
        val band = size.width.coerceAtLeast(size.height)
        // Chiziq chap tashqaridan o'ng tashqarigacha o'tadi
        val x = -band + progress.value * (size.width + 2 * band)
        drawRect(
            Brush.linearGradient(
                colors = listOf(base, highlight, base),
                start = Offset(x, 0f),
                end = Offset(x + band, size.height),
            ),
        )
    }
}

private const val SHIMMER_MS = 1200
