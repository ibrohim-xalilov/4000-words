package uz.alien.dictup.feature.select

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import uz.alien.dictup.R
import uz.alien.dictup.core.designsystem.component.BottomActionButton
import uz.alien.dictup.core.designsystem.theme.AppPalette
import uz.alien.dictup.core.designsystem.theme.AppShapes
import uz.alien.dictup.core.designsystem.theme.AppTextStyle
import uz.alien.dictup.core.designsystem.theme.DEFAULT_TEXT_SIZE
import uz.alien.dictup.core.designsystem.theme.AppTheme
import uz.alien.dictup.core.model.Course
import uz.alien.dictup.navigation.QuizRoute
import kotlin.math.roundToInt

/** Test uchun unitlarni tanlash (eski `SelectActivity`). App bar'siz. */
@Composable
fun SelectScreen(
    onStartQuiz: (QuizRoute) -> Unit,
    viewModel: SelectViewModel = hiltViewModel(),
) {
    val positions by viewModel.positions.collectAsStateWithLifecycle()
    val selected by viewModel.selected.collectAsStateWithLifecycle()
    val quizCounts by viewModel.quizCounts.collectAsStateWithLifecycle()
    val progress by viewModel.progress.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val nothingSelected = stringResource(R.string.select_nothing_selected)
    val ok = stringResource(R.string.ok)

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is SelectEvent.StartQuiz -> onStartQuiz(event.route)
                SelectEvent.NothingSelected -> launch { snackbarHostState.showSnackbar(nothingSelected, actionLabel = ok) }
            }
        }
    }

    val colors = AppTheme.colors
    Box(
        Modifier
            .fillMaxSize()
            .background(colors.mainBackground),
    ) {
        val start = positions ?: return@Box
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout))) {
            val pagerState = rememberPagerState(initialPage = start.collection) { Course.entries.size }
            val scope = rememberCoroutineScope()
            LaunchedEffect(pagerState) {
                snapshotFlow { pagerState.settledPage }.collect(viewModel::onCollectionShown)
            }

            Row(
                Modifier
                    .padding(start = 12.dp, end = 12.dp, top = 8.dp)
                    .fillMaxWidth()
                    .background(colors.sectionBackground, AppShapes.Corner12)
                    .padding(8.8.dp),
            ) {
                Course.entries.forEach { course ->
                    SelectTab(
                        text = stringResource(if (course == Course.BEGINNER) R.string.drawer_beginner else R.string.drawer_essential),
                        height = 56,
                        isCurrent = pagerState.currentPage == course.id,
                        hasSelection = false,
                        onClick = { scope.launch { pagerState.animateScrollToPage(course.id) } },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            HorizontalPager(state = pagerState, modifier = Modifier.weight(1f)) { page ->
                val course = Course.entries[page]
                CollectionPage(
                    course = course,
                    initialPart = start.parts[page],
                    selected = selected,
                    quizCount = quizCounts[page],
                    progress = progress?.get(course),
                    viewModel = viewModel,
                )
            }

            BottomActionButton(
                text = stringResource(R.string.select_start),
                onClick = viewModel::startQuiz,
                topPadding = 0.dp,
            )
        }
        SnackbarHost(snackbarHostState, Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.systemBars))
    }
}

@Composable
private fun CollectionPage(
    course: Course,
    initialPart: Int,
    selected: Set<UnitKey>,
    quizCount: QuizCount,
    progress: List<List<Int>>?,
    viewModel: SelectViewModel,
) {
    val colors = AppTheme.colors
    val partPager = rememberPagerState(initialPage = initialPart) { course.partCount }
    val scope = rememberCoroutineScope()
    LaunchedEffect(partPager) {
        snapshotFlow { partPager.settledPage }.collect { viewModel.onPartShown(course.id, it) }
    }

    Column(
        Modifier
            .padding(start = 12.dp, end = 12.dp, top = 16.dp, bottom = 20.dp)
            .fillMaxSize()
            .background(colors.sectionBackground, AppShapes.Corner12),
    ) {
        Row(Modifier.padding(start = 8.8.dp, end = 8.8.dp, top = 8.8.dp, bottom = 3.2.dp)) {
            repeat(course.partCount) { part ->
                SelectTab(
                    text = (part + 1).toString(),
                    height = 48,
                    isCurrent = partPager.currentPage == part,
                    hasSelection = selected.any { it.collection == course.id && it.part == part },
                    onClick = { scope.launch { partPager.animateScrollToPage(part) } },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Row(Modifier.padding(horizontal = 8.8.dp, vertical = 8.dp)) {
            ActionButton(stringResource(R.string.select_clear_all), AppPalette.Red500, viewModel::clearAll, Modifier.weight(1f))
            ActionButton(stringResource(R.string.select_invert), AppPalette.Orange500, viewModel::invertAll, Modifier.weight(1f))
            ActionButton(stringResource(R.string.select_random), AppPalette.Yellow700, { viewModel.randomSelect() }, Modifier.weight(1f))
            ActionButton(stringResource(R.string.select_all), AppPalette.Green500, viewModel::selectAll, Modifier.weight(1f))
        }
        HorizontalPager(state = partPager, modifier = Modifier.weight(1f)) { part ->
            SelectableUnitGrid(
                columns = course.unitsPerPart / 10,
                unitCount = course.unitsPerPart,
                isSelected = { UnitKey(course.id, part, it) in selected },
                progress = { progress?.getOrNull(part)?.getOrNull(it) },
                onToggle = { viewModel.toggle(UnitKey(course.id, part, it)) },
                onSetSelected = { unit, value -> viewModel.setSelected(UnitKey(course.id, part, unit), value) },
            )
        }
        QuizCountBar(
            count = quizCount,
            onChange = { viewModel.setQuizCount(course.id, it) },
            modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
        )
    }
}

@Composable
private fun SelectTab(
    text: String,
    height: Int,
    isCurrent: Boolean,
    hasSelection: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val colors = AppTheme.colors
    Box(
        modifier = modifier
            .padding(1.6.dp)
            .height(height.dp)
            .clip(AppShapes.Corner12)
            .background(if (isCurrent) colors.secondary else colors.cardBackground)
            .then(if (hasSelection && !isCurrent) Modifier.border(2.dp, colors.primary, AppShapes.Corner12) else Modifier)
            .clickable(role = Role.Tab, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = AppTextStyle(fontSize = 16.sp, color = if (isCurrent) AppPalette.White else colors.primaryText))
    }
}

@Composable
private fun ActionButton(text: String, color: Color, onClick: () -> Unit, modifier: Modifier) {
    Box(
        modifier = modifier
            .padding(horizontal = 1.6.dp)
            .clip(AppShapes.Corner6)
            .background(color)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = AppTextStyle(fontSize = DEFAULT_TEXT_SIZE, color = AppPalette.White, textAlign = TextAlign.Center))
    }
}

/** Test soni: 5 qadam bilan, eng ko'pi tanlangan unitlarga bog'liq. */
@Composable
private fun QuizCountBar(count: QuizCount, onChange: (Int) -> Unit, modifier: Modifier) {
    val colors = AppTheme.colors
    val steps = ((count.max - MIN_QUIZ_COUNT) / QUIZ_COUNT_STEP - 1).coerceAtLeast(0)
    Row(
        modifier
            .fillMaxWidth()
            .background(colors.cardBackground, AppShapes.Corner6),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Slider(
            value = count.value.toFloat(),
            onValueChange = { onChange((it / QUIZ_COUNT_STEP).roundToInt() * QUIZ_COUNT_STEP) },
            valueRange = MIN_QUIZ_COUNT.toFloat()..count.max.toFloat(),
            steps = steps,
            modifier = Modifier.weight(1f).padding(horizontal = 16.dp),
            colors = SliderDefaults.colors(
                thumbColor = colors.primary,
                activeTrackColor = colors.primary,
                inactiveTrackColor = colors.track,
                activeTickColor = AppPalette.White,
                inactiveTickColor = colors.primary,
            ),
        )
        Text(
            text = count.value.toString(),
            modifier = Modifier.padding(end = 12.dp).width(24.dp),
            style = AppTextStyle(fontSize = DEFAULT_TEXT_SIZE, color = colors.primaryText, textAlign = TextAlign.End),
        )
    }
}
