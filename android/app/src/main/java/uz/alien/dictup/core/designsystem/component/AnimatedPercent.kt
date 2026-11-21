package uz.alien.dictup.core.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import kotlin.math.pow
import kotlin.math.roundToInt

/** Android `DecelerateInterpolator(factor)` ning aynan o'zi: `1 - (1 - t)^(2 * factor)`. */
fun decelerateEasing(factor: Float = 1f): Easing = Easing { t -> 1f - (1f - t).pow(2f * factor) }

/** Progress bar animatsiyasi (eski `animateProgressTo`): 900 ms, sekinlashib to'xtaydi. */
const val PROGRESS_ANIMATION_MS = 900

/**
 * Foizni (0..100) joriy qiymatdan [target] gacha silliq o'zgartiradi. Birinchi kompozitsiyada
 * [initial] dan boshlanadi (masalan, eskisidagi bosh ekran kitoblari 100% dan tushadi).
 */
@Composable
fun animatedPercent(target: Int, initial: Int = target): State<Int> {
    val end = target.coerceIn(0, 100)
    val animatable = remember { Animatable(initial.coerceIn(0, 100).toFloat()) }
    LaunchedEffect(end) {
        animatable.animateTo(
            targetValue = end.toFloat(),
            animationSpec = tween(PROGRESS_ANIMATION_MS, easing = decelerateEasing(1.5f)),
        )
    }
    return remember { derivedStateOf { animatable.value.roundToInt() } }
}
