package uz.alien.dictup.feature.quiz

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import uz.alien.dictup.R
import uz.alien.dictup.core.ads.rememberAdsManager
import uz.alien.dictup.core.designsystem.component.ConfettiOverlay
import uz.alien.dictup.core.designsystem.component.ProgressLine
import uz.alien.dictup.core.designsystem.component.decelerateEasing
import uz.alien.dictup.core.designsystem.component.iconPatternBackground
import uz.alien.dictup.core.designsystem.component.rememberConfettiState
import uz.alien.dictup.core.designsystem.theme.AppFonts
import uz.alien.dictup.core.designsystem.theme.AppPalette
import uz.alien.dictup.core.designsystem.theme.AppShapes
import uz.alien.dictup.core.designsystem.theme.AppTextStyle
import uz.alien.dictup.core.designsystem.theme.AppTheme
import uz.alien.dictup.core.domain.QuizScore
import uz.alien.dictup.navigation.SCREEN_TRANSITION_MS

/** Test va uning natijasi (eski `QuizActivity`: natija shu ekranning o'zida chiqadi). */
@Composable
fun QuizScreen(onExit: () -> Unit, viewModel: QuizViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val sfx by viewModel.soundEffectsEnabled.collectAsStateWithLifecycle()
    val music by viewModel.musicEnabled.collectAsStateWithLifecycle()
    val audio = rememberQuizAudio()
    audio.soundEffectsVolume = if (sfx) 0.8f else 0f
    audio.musicMaxVolume = if (music) 0.32f else 0f

    val scope = rememberCoroutineScope()
    var lastDelta by remember { mutableStateOf<Int?>(null) }
    var deltaKey by remember { mutableIntStateOf(0) }
    var musicStarted by remember { mutableStateOf(false) }
    val ads = rememberAdsManager()
    val activity = LocalActivity.current
    // Natijadan oldingi reklama ochiq: qaytganda musiqa qayta yoqilmasin
    var showingAd by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            if (event is QuizEvent.Answered) {
                audio.playAnswer(event.correct)
                if (event.scoreDelta != 0) {
                    lastDelta = event.scoreDelta
                    deltaKey++
                }
            }
        }
    }
    // Musiqa: birinchi marta 6s da, qaytganda 0.4s da kuchayadi; ekrandan chiqilganda pasayadi
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        ads.preloadInterstitial()
        if (viewModel.state.value.result == null && !showingAd) {
            scope.launch { audio.fadeInMusic(if (musicStarted) 400 else 6000) }
            musicStarted = true
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { scope.launch { audio.fadeOutMusic(400) } }
    LaunchedEffect(state.result != null) {
        if (state.result != null) audio.fadeOutMusic(1000) else if (musicStarted) audio.fadeInMusic(400)
    }
    BackHandler(onBack = onExit)

    val colors = AppTheme.colors
    val confetti = rememberConfettiState()
    Box(
        Modifier
            .fillMaxSize()
            .iconPatternBackground(colors.mainBackground, colors.textNoBackground.copy(alpha = 0x26 / 255f)),
    ) {
        // Savol qismi va natija o'rnini almashadi: biri 220ms da so'nadi, so'ng ikkinchisi chiqadi
        val result = state.result
        val questionAlpha = remember { Animatable(1f) }
        val resultAlpha = remember { Animatable(0f) }
        var shownResult by remember { mutableStateOf<QuizScore?>(null) }
        LaunchedEffect(result) {
            if (result != null) {
                questionAlpha.animateTo(0f, tween(FADE_MS))
                shownResult = result
                resultAlpha.animateTo(1f, tween(FADE_MS))
            } else {
                resultAlpha.animateTo(0f, tween(FADE_MS))
                shownResult = null
                confetti.clear()
                questionAlpha.animateTo(1f, tween(FADE_MS))
            }
        }

        if (questionAlpha.value > 0f) {
            QuestionContent(
                state = state,
                lastDelta = lastDelta,
                deltaKey = deltaKey,
                onAnswer = viewModel::answer,
                onNext = {
                    if (!state.isLast) {
                        viewModel.next()
                    } else if (!showingAd && state.answeredCorrectly) {
                        // Eskisidagidek: kerak bo'lsa avval reklama (kuniga 3 tagacha), so'ng natija
                        scope.launch {
                            showingAd = true
                            try {
                                audio.fadeOutMusic(400)
                                activity?.let { ads.showInterstitial(it) }
                            } finally {
                                showingAd = false
                                viewModel.next()
                            }
                        }
                    }
                },
                modifier = Modifier.graphicsLayer { alpha = questionAlpha.value },
            )
        }
        shownResult?.let {
            ResultContent(
                score = it,
                onStarShown = audio::playStar,
                onCelebrate = { confetti.salute() },
                onRetry = viewModel::restart,
                onExit = onExit,
                modifier = Modifier.graphicsLayer { alpha = resultAlpha.value },
            )
        }
        ConfettiOverlay(confetti, Modifier.fillMaxSize())
    }
}

@Composable
private fun QuestionContent(
    state: QuizUiState,
    lastDelta: Int?,
    deltaKey: Int,
    onAnswer: (Int) -> Unit,
    onNext: () -> Unit,
    modifier: Modifier,
) {
    val colors = AppTheme.colors
    val progress by animateIntAsState(state.progress, tween(SCREEN_TRANSITION_MS * 2), label = "quizProgress")
    Column(modifier.fillMaxSize()) {
        Column(Modifier.windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout).only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))) {
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 20.dp)) {
                Text(
                    "${(state.index + 1).coerceAtMost(state.total.coerceAtLeast(1))} / ${state.total}",
                    modifier = Modifier.alignByBaseline(),
                    style = AppTextStyle(fontSize = 16.sp, fontFamily = AppFonts.Golos, color = colors.secondaryText),
                )
                Spacer(Modifier.weight(1f))
                ScoreDelta(lastDelta, deltaKey, Modifier.alignByBaseline().padding(end = 8.dp))
                Text(
                    stringResource(R.string.quiz_score, state.score),
                    modifier = Modifier.alignByBaseline(),
                    style = AppTextStyle(fontSize = 16.sp, fontFamily = AppFonts.Golos, fontWeight = FontWeight.Bold, color = colors.primaryText),
                )
            }
            ProgressLine(
                percent = progress,
                color = colors.primary,
                thickness = 6.dp,
                modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 14.dp),
            )
        }
        Column(
            Modifier
                .padding(start = 20.dp, end = 20.dp, top = 20.dp)
                .fillMaxWidth()
                .background(colors.background, AppShapes.Corner24)
                .padding(horizontal = 20.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                state.question,
                modifier = Modifier.fillMaxWidth(),
                style = AppTextStyle(
                    fontSize = 26.sp, fontFamily = AppFonts.Golos, fontWeight = FontWeight.Bold,
                    color = colors.primaryText, textAlign = TextAlign.Center,
                ),
            )
            Text(
                stringResource(R.string.quiz_prompt),
                modifier = Modifier.padding(top = 8.dp),
                style = AppTextStyle(fontSize = 14.sp, fontFamily = AppFonts.Golos, color = colors.textNoBackground),
            )
        }
        // Variantlar pastda, bosh barmoq yetadigan joyda; sig'masa skroll bo'ladi
        Box(Modifier.weight(1f).padding(top = 12.dp), contentAlignment = Alignment.BottomCenter) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(vertical = 4.dp)) {
                state.options.forEach { option -> OptionItem(option, onClick = { onAnswer(option.wordId) }) }
            }
        }
        Box(
            Modifier
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.displayCutout).only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                .padding(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 20.dp),
        ) {
            QuizButton(
                text = stringResource(if (state.isLast) R.string.quiz_show_result else R.string.quiz_next),
                enabled = state.answeredCorrectly,
                onClick = onNext,
            )
        }
    }
}

@Composable
private fun OptionItem(option: QuizOption, onClick: () -> Unit) {
    val colors = AppTheme.colors
    val (background, textColor) = when (option.status) {
        OptionStatus.Correct -> colors.primary to AppPalette.White
        OptionStatus.Wrong -> colors.quizWrong to AppPalette.White
        OptionStatus.NotAnswered -> colors.background to colors.primaryText
    }
    Text(
        text = option.text,
        modifier = Modifier
            .padding(horizontal = 20.dp, vertical = 3.dp)
            .fillMaxWidth()
            .clip(AppShapes.Corner10)
            .background(background)
            .clickable(enabled = option.status == OptionStatus.NotAnswered, role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        style = AppTextStyle(fontSize = 16.sp, fontFamily = AppFonts.Golos, color = textColor, textAlign = TextAlign.Center),
    )
}

/** Ball yonida "+1" (yashil) yoki "−1" (qizil): pastdan chiqib, qisqa turib, yuqoriga so'nadi. */
@Composable
private fun ScoreDelta(delta: Int?, key: Int, modifier: Modifier) {
    val alpha = remember { Animatable(0f) }
    val offsetDp = remember { Animatable(0f) }
    LaunchedEffect(key) {
        if (delta == null) return@LaunchedEffect
        alpha.snapTo(0f)
        offsetDp.snapTo(8f)
        launch { alpha.animateTo(1f, tween(180)) }
        offsetDp.animateTo(0f, tween(180))
        delay(550)
        launch { alpha.animateTo(0f, tween(350)) }
        offsetDp.animateTo(-6f, tween(350))
    }
    val value = delta ?: return
    Text(
        text = if (value > 0) "+$value" else "−${-value}",
        modifier = modifier.graphicsLayer {
            this.alpha = alpha.value
            translationY = offsetDp.value * density
        },
        style = AppTextStyle(
            fontSize = 16.sp, fontFamily = AppFonts.Golos, fontWeight = FontWeight.Bold,
            color = if (value > 0) AppTheme.colors.primary else AppPalette.Red700,
        ),
    )
}

@Composable
private fun QuizButton(text: String, enabled: Boolean, onClick: () -> Unit) {
    val colors = AppTheme.colors
    Box(
        Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(AppShapes.Corner16)
            .background(if (enabled) colors.primary else colors.quizNextDisabled)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            style = AppTextStyle(
                fontSize = 17.sp, fontFamily = AppFonts.Golos, fontWeight = FontWeight.Bold,
                color = if (enabled) AppPalette.White else AppPalette.White.copy(alpha = 0xCC / 255f),
            ),
        )
    }
}

/** Natija: yulduzlar, ball (0 dan sanaladi), baho, hisob va tugmalar. 3 yulduzda salyut. */
@Composable
private fun ResultContent(
    score: QuizScore,
    /** Yulduz chiqqanda (0..2): ovozi uchun. */
    onStarShown: (Int) -> Unit,
    onCelebrate: () -> Unit,
    onRetry: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier,
) {
    val colors = AppTheme.colors
    val counted = remember(score) { Animatable(0f) }
    val stars = remember(score) { List(3) { Animatable(0f) } }
    var litCount by remember(score) { mutableIntStateOf(0) }
    LaunchedEffect(score) {
        counted.animateTo(
            score.points.toFloat(),
            tween((score.points * 90).coerceIn(250, 900), easing = decelerateEasing()),
        )
        repeat(score.stars) { i ->
            launch {
                delay(i * 280L)
                litCount = i + 1
                onStarShown(i)
                stars[i].snapTo(0.3f)
                stars[i].animateTo(1f, tween(380, easing = OvershootEasing))
                if (i == 2) {
                    delay(200)
                    onCelebrate()
                }
            }
        }
    }
    val (title, message) = resultTexts(score)

    Column(
        modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout))
            .padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.weight(1f))
        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.Top) {
            ResultStar(76.dp, lit = litCount >= 1, scale = stars[0].value.takeIf { litCount >= 1 } ?: 1f, rotation = -12f, topPadding = 28.dp)
            ResultStar(104.dp, lit = litCount >= 2, scale = stars[1].value.takeIf { litCount >= 2 } ?: 1f, rotation = 0f, topPadding = 0.dp, horizontalPadding = 4.dp)
            ResultStar(76.dp, lit = litCount >= 3, scale = stars[2].value.takeIf { litCount >= 3 } ?: 1f, rotation = 12f, topPadding = 28.dp)
        }
        Text(
            "${counted.value.toInt()} / ${score.questionCount}",
            modifier = Modifier.padding(top = 2.dp),
            style = AppTextStyle(fontSize = 44.sp, fontFamily = AppFonts.Golos, fontWeight = FontWeight.Bold, color = colors.primaryText),
        )
        Text(stringResource(R.string.quiz_points), style = AppTextStyle(fontSize = 14.sp, fontFamily = AppFonts.Golos, color = colors.textNoBackground))
        Text(
            stringResource(title),
            modifier = Modifier.padding(top = 28.dp),
            style = AppTextStyle(fontSize = 24.sp, fontFamily = AppFonts.Golos, fontWeight = FontWeight.Bold, color = colors.primaryText, textAlign = TextAlign.Center),
        )
        Text(
            stringResource(message),
            modifier = Modifier.padding(top = 6.dp),
            style = AppTextStyle(fontSize = 15.sp, fontFamily = AppFonts.Golos, color = colors.secondaryText, textAlign = TextAlign.Center),
        )
        Row(Modifier.fillMaxWidth().padding(top = 28.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard(score.firstTryCorrect.toString(), stringResource(R.string.quiz_stat_first_try), colors.primaryText, Modifier.weight(1f))
            StatCard(
                score.wrongAttempts.toString(), stringResource(R.string.quiz_stat_wrong),
                if (score.wrongAttempts > 0) colors.quizWrong else colors.primaryText, Modifier.weight(1f),
            )
            StatCard(score.questionCount.toString(), stringResource(R.string.quiz_stat_total), colors.primaryText, Modifier.weight(1f))
        }
        Spacer(Modifier.weight(1.4f))
        QuizButton(stringResource(R.string.quiz_retry), enabled = true, onClick = onRetry)
        Box(
            Modifier
                .padding(top = 6.dp)
                .fillMaxWidth()
                .height(52.dp)
                .clip(AppShapes.Corner16)
                .clickable(role = Role.Button, onClick = onExit),
            contentAlignment = Alignment.Center,
        ) {
            Text(stringResource(R.string.quiz_exit), style = AppTextStyle(fontSize = 16.sp, fontFamily = AppFonts.Golos, color = colors.secondaryText))
        }
    }
}

@Composable
private fun ResultStar(size: Dp, lit: Boolean, scale: Float, rotation: Float, topPadding: Dp, horizontalPadding: Dp = 0.dp) {
    androidx.compose.foundation.Image(
        painter = painterResource(R.drawable.v_result_star),
        contentDescription = null,
        colorFilter = ColorFilter.tint(if (lit) AppTheme.colors.resultStar else AppTheme.colors.track),
        modifier = Modifier
            .padding(top = topPadding, start = horizontalPadding, end = horizontalPadding)
            .size(size)
            .graphicsLayer {
                rotationZ = rotation
                scaleX = scale
                scaleY = scale
            },
    )
}

@Composable
private fun StatCard(value: String, label: String, valueColor: Color, modifier: Modifier) {
    Column(
        modifier
            .background(AppTheme.colors.background, RoundedCornerShape(18.dp))
            .padding(horizontal = 6.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, style = AppTextStyle(fontSize = 22.sp, fontFamily = AppFonts.Golos, fontWeight = FontWeight.Bold, color = valueColor))
        Text(
            label,
            modifier = Modifier.padding(top = 2.dp),
            style = AppTextStyle(fontSize = 12.sp, fontFamily = AppFonts.Golos, color = AppTheme.colors.textNoBackground, textAlign = TextAlign.Center),
        )
    }
}

private fun resultTexts(score: QuizScore): Pair<Int, Int> = when {
    score.percent >= 100f -> R.string.quiz_result_perfect to R.string.quiz_result_perfect_message
    score.stars == 3 -> R.string.quiz_result_great to R.string.quiz_result_great_message
    score.stars == 2 -> R.string.quiz_result_good to R.string.quiz_result_good_message
    score.stars == 1 -> R.string.quiz_result_ok to R.string.quiz_result_ok_message
    else -> R.string.quiz_result_practice to R.string.quiz_result_practice_message
}

/** Android `OvershootInterpolator(3f)`. */
private val OvershootEasing = Easing { t ->
    val x = t - 1f
    x * x * ((OVERSHOOT_TENSION + 1) * x + OVERSHOOT_TENSION) + 1f
}

private const val OVERSHOOT_TENSION = 3f
private const val FADE_MS = 220
