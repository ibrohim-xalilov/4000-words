package uz.alien.dictup.feature.lesson

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import kotlinx.coroutines.launch
import uz.alien.dictup.R
import uz.alien.dictup.core.designsystem.component.decelerateEasing
import uz.alien.dictup.core.designsystem.theme.AppPalette
import uz.alien.dictup.core.designsystem.theme.AppShapes
import uz.alien.dictup.core.designsystem.theme.AppTextStyle
import uz.alien.dictup.core.designsystem.theme.AppTheme
import uz.alien.dictup.core.model.WordEntry
import uz.alien.dictup.navigation.SCREEN_TRANSITION_MS
import kotlin.math.abs

/**
 * So'z kartochkalari oynasi (eski `BaseFragment`): xira fon ustida gorizontal karusel.
 *  - joriy kartochka o'rtada, qo'shnilari yonda kichikroq va xiraroq;
 *  - qo'shni kartochkani bosish unga o'tkazadi, kartochkadan tashqarini bosish yoki orqaga tugmasi yopadi;
 *  - ochilish: fade + 0.96 dan kattalashish; yopilish: fade (274ms).
 * Oxirgi sahifa: "Boshiga qaytish" va "Test bajarish".
 */
@Composable
fun WordCarousel(
    words: List<WordEntry>,
    startPage: Int,
    onSpeak: (String) -> Unit,
    onOpenQuiz: () -> Unit,
    onClosed: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val appear = remember { Animatable(0f) }
    val closing = remember { booleanArrayOf(false) }
    val close: (afterClose: () -> Unit) -> Unit = { after ->
        if (!closing[0]) {
            closing[0] = true
            scope.launch {
                appear.animateTo(0f, tween(SCREEN_TRANSITION_MS))
                onClosed()
                after()
            }
        }
    }
    LaunchedEffect(Unit) { appear.animateTo(1f, tween(SCREEN_TRANSITION_MS, easing = decelerateEasing())) }
    BackHandler { close {} }

    val pageCount = words.size + 1
    val pagerState = rememberPagerState(initialPage = startPage) { pageCount }
    val cardHeights = remember { mutableStateMapOf<Int, Int>() }

    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = appear.value }
            .background(Color(0x99000000))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { close {} },
    ) {
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = PEEK),
            pageSpacing = GAP,
            modifier = Modifier
                .fillMaxSize()
                .scale(lerp(OPEN_SCALE_FROM, 1f, appear.value)),
        ) { page ->
            val isCurrent = page == pagerState.currentPage
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val distance = abs(pagerState.offsetFrom(page)).coerceAtMost(1f)
                        val scale = 1f - NEIGHBOR_SCALE_DROP * distance
                        scaleX = scale
                        scaleY = scale
                        alpha = 1f - NEIGHBOR_ALPHA_DROP * distance
                    },
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 56.dp),
                ) {
                    if (page < words.size) {
                        WordCard(
                            word = words[page],
                            onSpeak = onSpeak,
                            modifier = Modifier.onSizeChanged { cardHeights[page] = it.height },
                        )
                    } else {
                        LastCard(
                            minHeightPx = cardHeights[page - 1] ?: 0,
                            onRestart = { scope.launch { pagerState.animateScrollToPage(0) } },
                            onOpenQuiz = { close(onOpenQuiz) },
                        )
                    }
                }
                // Qo'shni kartochkani bosish unga o'tkazadi
                if (!isCurrent) {
                    Box(
                        Modifier
                            .matchParentSize()
                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                                scope.launch { pagerState.animateScrollToPage(page) }
                            },
                    )
                }
            }
        }
        PageDots(pageCount, pagerState.currentPage, Modifier.align(Alignment.TopCenter))
    }
}

private fun PagerState.offsetFrom(page: Int): Float = (currentPage - page) + currentPageOffsetFraction

@Composable
private fun PageDots(count: Int, current: Int, modifier: Modifier) {
    if (count <= 1) return
    Row(
        modifier
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(top = 20.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(count) { index ->
            val active = index == current
            val scale by animateFloatAsState(if (active) ACTIVE_DOT_SCALE else 1f, tween(150), label = "dotScale")
            val color by animateColorAsState(
                if (active) AppTheme.colors.primary else Color(0x66FFFFFF), tween(150), label = "dotColor",
            )
            Box(
                Modifier
                    .padding(horizontal = 3.dp)
                    .size(6.dp)
                    .scale(scale)
                    .background(color, CircleShape),
            )
        }
    }
}

/** Oxirgi kartochka: balandligi oldingi so'z kartochkasiga tenglashtiriladi. */
@Composable
private fun LastCard(minHeightPx: Int, onRestart: () -> Unit, onOpenQuiz: () -> Unit) {
    val colors = AppTheme.colors
    val density = LocalDensity.current
    val buttonWidth = with(density) { 216.sp.toDp() }
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp)
            .heightIn(min = with(density) { minHeightPx.toDp() })
            .background(colors.background, AppShapes.Corner24)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
            .padding(horizontal = 16.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        CardButton(stringResource(R.string.lesson_restart), colors.primary, onRestart, Modifier.width(buttonWidth))
        CardButton(
            stringResource(R.string.lesson_open_quiz), colors.secondary, onOpenQuiz,
            Modifier.width(buttonWidth).padding(top = 4.dp),
        )
    }
}

@Composable
private fun CardButton(text: String, color: Color, onClick: () -> Unit, modifier: Modifier) {
    Button(
        onClick = onClick,
        modifier = modifier,
        colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = AppPalette.White),
    ) {
        Text(text, style = AppTextStyle(fontSize = 14.sp, color = AppPalette.White))
    }
}

private val PEEK = 48.dp
private val GAP = 4.dp
private const val NEIGHBOR_SCALE_DROP = 0.08f
private const val NEIGHBOR_ALPHA_DROP = 0.35f
private const val OPEN_SCALE_FROM = 0.96f
private const val ACTIVE_DOT_SCALE = 1.5f
