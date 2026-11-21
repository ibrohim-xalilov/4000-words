package uz.alien.dictup.feature.lesson

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uz.alien.dictup.R
import uz.alien.dictup.core.designsystem.component.shimmer
import uz.alien.dictup.core.designsystem.component.AppBar
import uz.alien.dictup.core.designsystem.component.AppBarNavigation
import uz.alien.dictup.core.designsystem.component.AppBarTextAction
import uz.alien.dictup.core.designsystem.component.WordTooltip
import uz.alien.dictup.core.designsystem.component.WordTooltipPopup
import uz.alien.dictup.core.designsystem.component.onAnyPointerDown
import uz.alien.dictup.core.designsystem.theme.AppFonts
import uz.alien.dictup.core.designsystem.theme.AppPalette
import uz.alien.dictup.core.designsystem.theme.AppShapes
import uz.alien.dictup.core.designsystem.theme.AppTextStyle
import uz.alien.dictup.core.designsystem.theme.AppTheme
import uz.alien.dictup.core.model.Course
import uz.alien.dictup.core.model.Story
import uz.alien.dictup.core.model.UnitRef
import uz.alien.dictup.core.model.WordEntry
import uz.alien.dictup.feature.memorize.MemorizeDialog
import uz.alien.dictup.feature.story.StoryTextView

/** Unit darsi (eski `LessonActivity`): so'zlar, "So'zlarni yodlash" va hikoya. */
@Composable
fun LessonScreen(
    onBack: () -> Unit,
    onOpenUnit: (UnitRef) -> Unit,
    onOpenStory: (UnitRef, Story) -> Unit,
    onOpenQuiz: (UnitRef) -> Unit,
    viewModel: LessonViewModel = hiltViewModel(),
) {
    val words by viewModel.words.collectAsStateWithLifecycle()
    val story by viewModel.story.collectAsStateWithLifecycle()
    val unit = viewModel.unit
    val next = viewModel.nextUnit

    var carouselPage by rememberSaveable { mutableStateOf<Int?>(null) }
    var showMemorize by rememberSaveable { mutableStateOf(false) }
    var tooltip by remember { mutableStateOf<WordTooltip?>(null) }
    val availableStory = (story as? LessonStory.Available)?.story
    val openStoryWithAd = rememberStoryAdGate(onOpenStory)
    val openStory = { availableStory?.let { openStoryWithAd(unit, it) } }

    val colors = AppTheme.colors
    Box(
        Modifier
            .fillMaxSize()
            .background(colors.mainBackground)
            .onAnyPointerDown { tooltip = null },
    ) {
        Column(Modifier.fillMaxSize()) {
            AppBar(
                title = stringResource(R.string.unit_name, unit.unit + 1),
                navigation = AppBarNavigation.Back,
                onNavigationClick = onBack,
                onTitleLongClick = { openStory() },
            ) {
                if (next != null) {
                    AppBarTextAction(
                        text = stringResource(R.string.lesson_next_unit),
                        icon = R.drawable.v_chevron_right,
                        onClick = { onOpenUnit(next) },
                    )
                }
            }
            LessonBody(
                words = words,
                story = story,
                onWordClick = { carouselPage = it },
                onMemorize = { if (!words.isNullOrEmpty()) showMemorize = true },
                onStoryWordClick = { tooltip = it },
                onReadStory = { openStory() },
                modifier = Modifier.weight(1f),
            )
        }

        val currentWords = words
        val page = carouselPage
        if (page != null && !currentWords.isNullOrEmpty()) {
            WordCarousel(
                words = currentWords,
                startPage = page.coerceIn(0, currentWords.size),
                onSpeak = viewModel::speak,
                onOpenQuiz = { onOpenQuiz(unit) },
                onClosed = { carouselPage = null },
            )
        }
        tooltip?.let { WordTooltipPopup(it) }
    }

    if (showMemorize) {
        MemorizeDialog(words = words.orEmpty(), onDismiss = { showMemorize = false })
    }
}

@Composable
private fun LessonBody(
    /** null: bazadan hali kelmagan (skelet ko'rsatiladi). */
    words: List<WordEntry>?,
    story: LessonStory,
    onWordClick: (Int) -> Unit,
    onMemorize: () -> Unit,
    onStoryWordClick: (WordTooltip) -> Unit,
    onReadStory: () -> Unit,
    modifier: Modifier,
) {
    val colors = AppTheme.colors
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val available = story as? LessonStory.Available

    // Kontent navigatsiya paneli ostigacha cho'ziladi (eskisida drawsBehindNavigationBar)
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout).only(WindowInsetsSides.Horizontal)),
    ) {
        val viewport = maxHeight
        var topHeightPx by remember { mutableIntStateOf(0) }
        val density = LocalDensity.current
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Column(Modifier.onSizeChanged { topHeightPx = it.height }) {
                WordGrid(words, onWordClick)
                Box(
                    Modifier
                        .padding(horizontal = 10.4.dp)
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(AppShapes.Corner12)
                        .background(colors.secondary)
                        .clickable(role = Role.Button, onClick = onMemorize),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        stringResource(R.string.lesson_memorize),
                        style = AppTextStyle(fontSize = 16.sp, fontFamily = AppFonts.Golos, color = AppPalette.White),
                    )
                }
            }
            when (story) {
                is LessonStory.Available -> StoryCard(
                    story = story.story,
                    words = words.orEmpty(),
                    bottomPadding = navBottom,
                    onWordClick = onStoryWordClick,
                    // Karta ekranning qolgan qismini to'ldiradi (eskisida layout_constraintHeight_min="wrap")
                    modifier = Modifier.heightIn(min = viewport - with(density) { topHeightPx.toDp() }),
                )
                else -> Spacer(Modifier.height(navBottom))
            }
        }

        if (available != null) {
            NavigationFade(Modifier.align(Alignment.BottomCenter), navBottom)
            FloatingActionButton(
                onClick = onReadStory,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 20.dp, bottom = 20.dp + navBottom),
                containerColor = colors.primary,
                contentColor = AppPalette.White,
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 3.dp, pressedElevation = 5.dp),
            ) {
                Icon(painterResource(R.drawable.v_headphones), contentDescription = stringResource(R.string.cd_listen_story))
            }
        }
    }
}

@Composable
private fun WordGrid(words: List<WordEntry>?, onWordClick: (Int) -> Unit) {
    // Eskisida pastki margin tugmaga ta'sir qilmagan (ConstraintLayout'da faqat tepa bog'langan)
    Column(Modifier.padding(top = 12.dp).padding(8.8.dp)) {
        if (words == null) {
            // Har unitda 20 ta so'z: joy oldindan band qilinadi, "So'zlarni yodlash" tugmasi sakramaydi
            repeat(Course.WORDS_PER_UNIT / 2) {
                Row {
                    WordChipSkeleton(Modifier.weight(1f))
                    WordChipSkeleton(Modifier.weight(1f))
                }
            }
            return@Column
        }
        words.chunked(2).forEachIndexed { row, pair ->
            Row {
                pair.forEachIndexed { column, word ->
                    WordChip(word, onClick = { onWordClick(row * 2 + column) }, modifier = Modifier.weight(1f))
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

/** So'z chipi: o'ng yuqorida holat nuqtasi (yodlangan yoki takrorlash kerak). */
@Composable
private fun WordChip(word: WordEntry, onClick: () -> Unit, modifier: Modifier) {
    val colors = AppTheme.colors
    val dot = when {
        word.score < 0 -> colors.wordReview
        word.score >= 5 -> colors.textHighlight
        else -> null
    }
    Text(
        text = word.word,
        modifier = modifier
            .padding(1.6.dp)
            .clip(AppShapes.Corner6)
            .background(colors.background)
            .drawBehind {
                if (dot != null) {
                    val r = 3.dp.toPx()
                    drawCircle(dot, r, Offset(size.width - 4.dp.toPx() - r, 4.dp.toPx() + r))
                }
            }
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 4.dp),
        style = AppTextStyle(fontSize = 16.sp, color = colors.secondaryText, textAlign = TextAlign.Center),
    )
}

/** So'z chipi o'rnidagi skelet: balandligi aynan chipnikidek (ko'rinmas matn bilan o'lchanadi). */
@Composable
private fun WordChipSkeleton(modifier: Modifier) {
    Text(
        text = "",
        modifier = modifier
            .padding(1.6.dp)
            .clip(AppShapes.Corner6)
            .shimmer()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        style = AppTextStyle(fontSize = 16.sp, color = Color.Transparent, textAlign = TextAlign.Center),
    )
}

/** Hikoya kartasi: sarlavha va matn, dars so'zlari ajratilgan (bosilsa tarjima chiqadi). */
@Composable
private fun StoryCard(
    story: Story,
    words: List<WordEntry>,
    bottomPadding: androidx.compose.ui.unit.Dp,
    onWordClick: (WordTooltip) -> Unit,
    modifier: Modifier,
) {
    val colors = AppTheme.colors
    Column(
        modifier
            .padding(top = 12.dp)
            .fillMaxWidth()
            .background(colors.background, AppShapes.Corner12)
            .padding(12.dp)
            .padding(bottom = bottomPadding),
    ) {
        StoryTextView(
            story = story,
            words = words,
            onWordTooltip = onWordClick,
            modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 24.dp, bottom = 24.dp + 88.dp),
        )
    }
}

/** Navigatsiya paneli ostida matn aralashmasin: pastdan fon rangiga silliq so'nish (panel + 32dp). */
@Composable
private fun NavigationFade(modifier: Modifier, navBottom: androidx.compose.ui.unit.Dp) {
    if (navBottom <= 0.dp) return
    val bg = AppTheme.colors.background
    Box(
        modifier
            .fillMaxWidth()
            .height(navBottom + 32.dp)
            .background(
                Brush.verticalGradient(
                    listOf(bg.copy(alpha = 0f), bg.copy(alpha = 0x80 / 255f), bg.copy(alpha = 0xE6 / 255f), bg),
                ),
            ),
    )
}
