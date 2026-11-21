package uz.alien.dictup.feature.pick

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import uz.alien.dictup.R
import uz.alien.dictup.core.designsystem.component.AppBar
import uz.alien.dictup.core.designsystem.component.AppBarNavigation
import uz.alien.dictup.core.designsystem.component.BottomActionButton
import uz.alien.dictup.core.designsystem.component.ProgressLine
import uz.alien.dictup.core.designsystem.component.animatedPercent
import uz.alien.dictup.core.designsystem.theme.AppPalette
import uz.alien.dictup.core.designsystem.theme.AppShapes
import uz.alien.dictup.core.designsystem.theme.AppTextStyle
import uz.alien.dictup.core.designsystem.theme.DEFAULT_TEXT_SIZE
import uz.alien.dictup.core.designsystem.theme.AppTheme
import uz.alien.dictup.core.model.Course

/** Unit tanlash (eski `PickActivity`): bo'lim tablari, bo'limlar sahifalari va "Davom etish". */
@Composable
fun PickScreen(
    onBack: () -> Unit,
    onOpenLesson: (Course, Int, Int, Int) -> Unit,
    onAllCompleted: () -> Unit,
    viewModel: PickViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val currentPart by viewModel.currentPart.collectAsStateWithLifecycle()
    val progress by viewModel.unitProgress.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is PickEvent.OpenLesson -> onOpenLesson(event.course, event.part, event.unit, event.storyNumber)
                PickEvent.AllCompleted -> {
                    Toast.makeText(context, R.string.all_lessons_completed, Toast.LENGTH_LONG).show()
                    onAllCompleted()
                }
            }
        }
    }

    val colors = AppTheme.colors
    val course = viewModel.course
    val pagerState = rememberPagerState(initialPage = currentPart) { course.partCount }
    val scope = rememberCoroutineScope()

    // Surilgan sahifa -> ViewModel; ViewModel tanlagan bo'lim ("Davom etish") -> sahifa
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.collect(viewModel::onPartShown)
    }
    LaunchedEffect(currentPart) {
        if (pagerState.currentPage != currentPart) pagerState.animateScrollToPage(currentPart)
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(colors.mainBackground),
    ) {
        AppBar(title = stringResource(R.string.pick_title), navigation = AppBarNavigation.Back, onNavigationClick = onBack)
        Column(Modifier.weight(1f).windowInsetsPadding(CONTENT_INSETS)) {
            Column(
                Modifier
                    .padding(start = 8.dp, end = 8.dp, top = 12.dp)
                    .weight(1f)
                    .fillMaxWidth()
                    .background(colors.sectionBackground, AppShapes.Corner12),
            ) {
                Row(Modifier.padding(8.dp)) {
                    repeat(course.partCount) { part ->
                        PartTab(
                            number = part + 1,
                            isCurrent = part == pagerState.currentPage,
                            onClick = { scope.launch { pagerState.animateScrollToPage(part) } },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                HorizontalPager(state = pagerState, modifier = Modifier.weight(1f)) { part ->
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(course.unitsPerPart / 10),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(course.unitsPerPart) { unit ->
                            UnitCard(
                                number = unit + 1,
                                percent = progress?.getOrNull(part)?.getOrNull(unit),
                                onClick = { viewModel.onUnitClick(unit) },
                            )
                        }
                    }
                }
            }
            BottomActionButton(
                text = stringResource(R.string.pick_continue),
                onClick = { viewModel.continueLearning() },
                fontSize = DEFAULT_TEXT_SIZE,
            )
        }
    }
}

@Composable
private fun PartTab(number: Int, isCurrent: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val colors = AppTheme.colors
    Box(
        modifier = modifier
            .padding(2.dp)
            .height(48.dp)
            .clip(AppShapes.Corner12)
            .background(if (isCurrent) colors.primary else colors.cardBackground)
            .clickable(role = Role.Tab, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = number.toString(),
            style = AppTextStyle(fontSize = 16.sp, color = if (isCurrent) AppPalette.White else colors.primaryText),
        )
    }
}

/** Unit kartasi: nom, foiz va chiziq (0 dan haqiqiy qiymatgacha to'ladi). */
@Composable
private fun UnitCard(number: Int, percent: Int?, onClick: () -> Unit) {
    val colors = AppTheme.colors
    val animated by animatedPercent(target = percent ?: 0, initial = 0)
    Column(
        Modifier
            .padding(2.dp)
            .clip(AppShapes.Corner6)
            .background(colors.cardBackground)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
    ) {
        Row(Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.unit_name, number),
                modifier = Modifier
                    .alignByBaseline()
                    .padding(top = 4.dp, bottom = 2.dp),
                style = AppTextStyle(fontSize = DEFAULT_TEXT_SIZE, color = colors.primaryText),
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = "$animated%",
                modifier = Modifier.alignByBaseline(),
                style = AppTextStyle(fontSize = 10.sp, color = colors.primaryText),
            )
        }
        ProgressLine(
            percent = animated,
            color = colors.primary,
            modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
        )
    }
}

private val CONTENT_INSETS: WindowInsets
    @Composable get() = WindowInsets.systemBars.union(WindowInsets.displayCutout)
        .only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
