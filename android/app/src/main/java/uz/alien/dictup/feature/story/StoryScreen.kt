package uz.alien.dictup.feature.story

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uz.alien.dictup.R
import uz.alien.dictup.core.designsystem.component.AppBar
import uz.alien.dictup.core.designsystem.component.AppBarIconAction
import uz.alien.dictup.core.designsystem.component.AppBarNavigation
import uz.alien.dictup.core.designsystem.component.AppDialog
import uz.alien.dictup.core.designsystem.component.SpeechRateControl
import uz.alien.dictup.core.designsystem.component.WordTooltip
import uz.alien.dictup.core.designsystem.component.WordTooltipPopup
import uz.alien.dictup.core.designsystem.component.onAnyPointerDown
import uz.alien.dictup.core.designsystem.theme.AppFonts
import uz.alien.dictup.core.designsystem.theme.AppShapes
import uz.alien.dictup.core.designsystem.theme.AppTextStyle
import uz.alien.dictup.core.designsystem.theme.AppTheme
import uz.alien.dictup.navigation.SCREEN_TRANSITION_MS

/** Hikoyani o'qish rejimi (eski `StoryActivity`). */
@Composable
fun StoryScreen(onBack: () -> Unit, viewModel: StoryViewModel = hiltViewModel()) {
    val story by viewModel.story.collectAsStateWithLifecycle()
    val words by viewModel.words.collectAsStateWithLifecycle()
    val playback by viewModel.playback.collectAsStateWithLifecycle()
    val speechRate by viewModel.speechRate.collectAsStateWithLifecycle()
    var tooltip by remember { mutableStateOf<WordTooltip?>(null) }
    var showSpeedDialog by rememberSaveable { mutableStateOf(false) }

    val colors = AppTheme.colors
    Box(
        Modifier
            .fillMaxSize()
            .background(colors.mainBackground)
            .onAnyPointerDown { tooltip = null },
    ) {
        Column(Modifier.fillMaxSize()) {
            AppBar(title = stringResource(R.string.story_title), navigation = AppBarNavigation.Back, onNavigationClick = onBack) {
                AppBarIconAction(R.drawable.v_speed, stringResource(R.string.story_speed), onClick = { showSpeedDialog = true })
            }
            val sideInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout).only(WindowInsetsSides.Horizontal)
            Column(Modifier.weight(1f).windowInsetsPadding(sideInsets)) {
                val current = story
                StoryCard(
                    modifier = Modifier.weight(1f),
                    highlighted = playback.current,
                ) { highlighted, onLayout ->
                    if (current != null) {
                        StoryTextView(
                            story = current,
                            words = words,
                            onWordTooltip = { tooltip = it },
                            highlightedSentence = highlighted,
                            onSentenceTap = viewModel::select,
                            onLayout = { layout, document ->
                                viewModel.onSentencesReady(document.sentences)
                                onLayout(layout, document)
                            },
                            // Eskisidagidek (Markwon) yonlarda qo'shimcha 8dp
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 24.dp),
                        )
                    }
                }
                PlayerControls(
                    isPlaying = playback.isPlaying,
                    onPrevious = viewModel::previous,
                    onToggle = viewModel::togglePlay,
                    onNext = viewModel::next,
                )
            }
        }
        tooltip?.let { WordTooltipPopup(it) }
    }

    if (showSpeedDialog) {
        SpeedDialog(
            rate = speechRate,
            onRateChange = viewModel::setSpeechRate,
            onTry = viewModel::speakSample,
            onDismiss = { showSpeedDialog = false },
        )
    }
}

/**
 * Hikoya kartasi. O'qilayotgan gap ko'rinmay qolsa, karta o'sha qatorga aylanadi
 * (pastdan 92dp joy qoldirib); o'qish tugasa boshiga qaytadi.
 */
@Composable
private fun StoryCard(
    modifier: Modifier,
    highlighted: Int,
    content: @Composable (Int, (TextLayoutResult, StoryDocument) -> Unit) -> Unit,
) {
    val scroll = rememberScrollState()
    val density = LocalDensity.current
    var viewport by remember { mutableIntStateOf(0) }
    var layout by remember { mutableStateOf<Pair<TextLayoutResult, StoryDocument>?>(null) }
    val textTop = with(density) { 24.dp.roundToPx() }
    val bottomMargin = with(density) { 92.dp.roundToPx() }

    LaunchedEffect(highlighted, layout) {
        val (l, document) = layout ?: return@LaunchedEffect
        val range = document.sentenceRanges.getOrNull(highlighted)
        if (range == null) {
            scroll.animateScrollTo(0, tween(SCREEN_TRANSITION_MS * 5))
            return@LaunchedEffect
        }
        val line = l.getLineForOffset(range.first)
        val top = textTop + l.getLineTop(line).toInt()
        val bottom = textTop + l.getLineBottom(line).toInt()
        val delta = when {
            top < scroll.value -> top - scroll.value
            bottom > scroll.value + viewport - bottomMargin -> bottom - (scroll.value + viewport - bottomMargin)
            else -> 0
        }
        if (delta != 0) scroll.animateScrollBy(delta.toFloat(), tween(SCREEN_TRANSITION_MS * 2))
    }

    Box(
        modifier
            .padding(vertical = 12.dp)
            .fillMaxWidth()
            .background(AppTheme.colors.background, AppShapes.Corner12)
            .padding(horizontal = 12.dp)
            .onSizeChanged { viewport = it.height },
    ) {
        Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
            content(highlighted) { l, d -> layout = l to d }
        }
    }
}

/** Pastki panel: oldingi gap, o'qish/pauza, keyingi gap. Fon navigatsiya paneli ostigacha boradi. */
@Composable
private fun PlayerControls(isPlaying: Boolean, onPrevious: () -> Unit, onToggle: () -> Unit, onNext: () -> Unit) {
    val colors = AppTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .background(colors.background, AppShapes.Corner12)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(vertical = 24.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ControlButton(R.drawable.v_skip_previous, stringResource(R.string.story_previous), onPrevious)
        Spacer(Modifier.width(32.dp))
        Box(
            Modifier
                .clip(CircleShape)
                .background(colors.primary)
                .clickable(role = Role.Button, onClick = onToggle)
                .padding(12.dp),
        ) {
            Image(
                painterResource(if (isPlaying) R.drawable.v_pause else R.drawable.v_play),
                contentDescription = stringResource(if (isPlaying) R.string.story_pause else R.string.story_play),
            )
        }
        Spacer(Modifier.width(32.dp))
        ControlButton(R.drawable.v_skip_next, stringResource(R.string.story_next), onNext)
    }
}

@Composable
private fun ControlButton(@DrawableRes icon: Int, description: String, onClick: () -> Unit) {
    Box(
        Modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = false),
                role = Role.Button,
                onClick = onClick,
            )
            .padding(8.dp),
    ) {
        Image(painterResource(icon), contentDescription = description)
    }
}

/** O'qish tezligi dialogi (eski `story_dialog_speed`): qiymat darhol saqlanadi va qo'llanadi. */
@Composable
private fun SpeedDialog(rate: Int, onRateChange: (Int) -> Unit, onTry: () -> Unit, onDismiss: () -> Unit) {
    val colors = AppTheme.colors
    AppDialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(colors.background, AppShapes.Corner16)
                .padding(16.dp)
                .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 12.dp),
        ) {
            Text(
                stringResource(R.string.story_speed),
                style = AppTextStyle(fontSize = 18.sp, fontFamily = AppFonts.Golos, fontWeight = FontWeight.Bold, color = colors.primaryText),
            )
            SpeechRateControl(rate = rate, onRateChange = onRateChange, modifier = Modifier.padding(top = 16.dp))
            Row(
                Modifier.fillMaxWidth().padding(top = 16.dp),
                horizontalArrangement = Arrangement.End,
            ) {
                DialogTextButton(stringResource(R.string.story_try), colors.secondaryText, bold = false, onClick = onTry)
                DialogTextButton(stringResource(R.string.ok), colors.primary, bold = true, onClick = onDismiss)
            }
        }
    }
}

@Composable
private fun DialogTextButton(text: String, color: androidx.compose.ui.graphics.Color, bold: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .padding(start = 4.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(
            text,
            style = AppTextStyle(
                fontSize = 15.sp, fontFamily = AppFonts.Golos, color = color,
                fontWeight = if (bold) FontWeight.Bold else null,
            ),
        )
    }
}
