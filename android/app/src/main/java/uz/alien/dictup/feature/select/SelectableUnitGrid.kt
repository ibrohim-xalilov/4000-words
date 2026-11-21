package uz.alien.dictup.feature.select

import android.view.SoundEffectConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import uz.alien.dictup.R
import uz.alien.dictup.core.designsystem.component.ProgressLine
import uz.alien.dictup.core.designsystem.component.animatedPercent
import uz.alien.dictup.core.designsystem.theme.AppPalette
import uz.alien.dictup.core.designsystem.theme.AppShapes
import uz.alien.dictup.core.designsystem.theme.AppTextStyle
import uz.alien.dictup.core.designsystem.theme.DEFAULT_TEXT_SIZE
import uz.alien.dictup.core.designsystem.theme.AppTheme

/**
 * Tanlanadigan unitlar to'ri (eski `SelectableRecyclerView`):
 *  - bosish: unit tanlanadi yoki bekor qilinadi;
 *  - uzoq bosish va sudrash: barmoq o'tgan unitlar birinchi unitning teskari holatiga o'tadi;
 *  - sudrash paytida chetga yaqinlashilsa, ro'yxat har 274ms da bitta qatorga aylanadi.
 */
@Composable
fun SelectableUnitGrid(
    columns: Int,
    unitCount: Int,
    isSelected: (Int) -> Boolean,
    progress: (Int) -> Int?,
    onToggle: (Int) -> Unit,
    onSetSelected: (Int, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val gridState = rememberLazyGridState()
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val currentIsSelected by rememberUpdatedState(isSelected)

    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        state = gridState,
        contentPadding = PaddingValues(start = 8.8.dp, end = 8.8.dp, top = 4.dp, bottom = 8.dp),
        modifier = modifier
            .fillMaxSize()
            .pointerInput(gridState) {
                var autoScroll: Job? = null
                var lastY = 0f
                fun stopAutoScroll() {
                    autoScroll?.cancel()
                    autoScroll = null
                }
                fun updateAutoScroll() {
                    val itemHeight = gridState.layoutInfo.visibleItemsInfo.firstOrNull()?.size?.height ?: return
                    val threshold = itemHeight / 2f
                    val nearEdge = lastY < threshold || lastY > size.height - threshold
                    if (nearEdge && autoScroll == null) {
                        autoScroll = scope.launch {
                            while (isActive) {
                                val dy = if (lastY < threshold) -itemHeight.toFloat() else itemHeight.toFloat()
                                gridState.animateScrollBy(dy)
                                delay(AUTO_SCROLL_INTERVAL_MS)
                            }
                        }
                    } else if (!nearEdge) {
                        stopAutoScroll()
                    }
                }
                // Hodisalar Initial bosqichda olinadi: tanlash boshlangach grid va sahifalar skroli
                // ularni ko'rmaydi (eskisida canScroll* orqali bloklangan edi).
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    if (!awaitLongPress(down)) return@awaitEachGesture
                    // Uzoq bosish: birinchi unitning teskari holati butun sudrash davomida qo'llanadi
                    val first = gridState.itemAt(down.position) ?: return@awaitEachGesture
                    view.playSoundEffect(SoundEffectConstants.CLICK)
                    val selecting = !currentIsSelected(first)
                    onSetSelected(first, selecting)
                    lastY = down.position.y
                    updateAutoScroll()
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        change.consume()
                        if (!change.pressed) break
                        lastY = change.position.y
                        gridState.itemAt(change.position)?.let { onSetSelected(it, selecting) }
                        updateAutoScroll()
                    }
                    stopAutoScroll()
                }
            },
    ) {
        items(unitCount) { unit ->
            UnitSelectCard(
                number = unit + 1,
                selected = isSelected(unit),
                percent = progress(unit),
                onClick = {
                    view.playSoundEffect(SoundEffectConstants.CLICK)
                    onToggle(unit)
                },
            )
        }
    }
}

/**
 * Barmoq [down] joyida uzoq turdimi (siljimasdan, qo'yib yubormasdan). Hodisalar Initial bosqichda
 * kuzatiladi va iste'mol qilinmaydi: oddiy bosish va skroll o'z holicha ishlayveradi.
 */
private suspend fun AwaitPointerEventScope.awaitLongPress(down: PointerInputChange): Boolean =
    withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
        var cancelled = false
        while (!cancelled) {
            val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id }
            val moved = change != null && (change.position - down.position).getDistance() > viewConfiguration.touchSlop
            cancelled = change == null || !change.pressed || moved
        }
        false
    } ?: true

private fun LazyGridState.itemAt(offset: Offset): Int? = layoutInfo.visibleItemsInfo.firstOrNull {
    offset.x >= it.offset.x && offset.x < it.offset.x + it.size.width &&
        offset.y >= it.offset.y && offset.y < it.offset.y + it.size.height
}?.index

@Composable
private fun UnitSelectCard(number: Int, selected: Boolean, percent: Int?, onClick: () -> Unit) {
    val colors = AppTheme.colors
    val stroke by animateColorAsState(
        targetValue = if (selected) colors.primary else colors.cardBackground,
        animationSpec = tween(SELECTION_ANIMATION_MS),
        label = "unitStroke",
    )
    val animated by animatedPercent(target = percent ?: 0, initial = 0)
    Column(
        Modifier
            .padding(1.6.dp)
            .clip(AppShapes.Corner6)
            .background(colors.cardBackground)
            .border(2.dp, stroke, AppShapes.Corner6)
            .clickable(onClick = onClick),
    ) {
        Row(Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.unit_name, number),
                modifier = Modifier
                    .alignByBaseline()
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                style = AppTextStyle(fontSize = DEFAULT_TEXT_SIZE, color = colors.primaryText),
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = "$animated%",
                modifier = Modifier
                    .alignByBaseline()
                    .padding(horizontal = 8.dp),
                style = AppTextStyle(fontSize = 10.sp, color = colors.primaryText),
            )
        }
        ProgressLine(
            percent = animated,
            color = AppPalette.Green500,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 8.dp, bottom = 4.dp),
        )
    }
}

private const val AUTO_SCROLL_INTERVAL_MS = 274L
private const val SELECTION_ANIMATION_MS = 137
