package uz.alien.dictup.core.designsystem.component

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties

/**
 * Matndagi so'z ustida ochiladigan tarjima.
 * @param centerX so'z o'rtasi, [top] so'z qatorining yuqorisi (oyna koordinatalarida, px)
 */
@Immutable
data class WordTooltip(val text: String, val centerX: Float, val top: Float)

/**
 * Tarjima pufakchasi: so'z ustida, o'rtasi bo'yicha; ekran chetidan 8dp ichkarida (eskisidagidek).
 * Teginishlarni ushlamaydi: ostidagi matn skroll va bosilishda davom etadi.
 */
@Composable
fun WordTooltipPopup(tooltip: WordTooltip) {
    val density = LocalDensity.current
    val margin = with(density) { 8.dp.roundToPx() }
    val gap = with(density) { 4.dp.roundToPx() }
    val provider = object : PopupPositionProvider {
        override fun calculatePosition(
            anchorBounds: IntRect,
            windowSize: IntSize,
            layoutDirection: LayoutDirection,
            popupContentSize: IntSize,
        ): IntOffset {
            val x = (tooltip.centerX - popupContentSize.width / 2f).toInt()
                .coerceAtMost(windowSize.width - popupContentSize.width - margin)
                .coerceAtLeast(margin)
            val y = (tooltip.top - popupContentSize.height - gap).toInt()
            return IntOffset(x, y)
        }
    }
    Popup(popupPositionProvider = provider, properties = PopupProperties(focusable = false)) {
        TranslationBubble(tooltip.text)
    }
}

/** Ekranning istalgan joyiga teginish boshlanishi bilan [onDown] (eskisida tooltip shunda yopilardi). */
fun Modifier.onAnyPointerDown(onDown: () -> Unit): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        onDown()
    }
}
