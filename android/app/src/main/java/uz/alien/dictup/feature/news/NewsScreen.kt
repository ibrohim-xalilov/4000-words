package uz.alien.dictup.feature.news

import android.widget.Toast
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import uz.alien.dictup.core.designsystem.component.shimmer
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.SubcomposeAsyncImage
import uz.alien.dictup.R
import uz.alien.dictup.core.common.ExternalActions
import uz.alien.dictup.core.designsystem.component.AppBar
import uz.alien.dictup.core.designsystem.component.AppBarNavigation
import uz.alien.dictup.core.designsystem.component.decelerateEasing
import uz.alien.dictup.core.designsystem.component.iconPatternBackground
import uz.alien.dictup.core.designsystem.theme.AppFonts
import uz.alien.dictup.core.designsystem.theme.AppPalette
import uz.alien.dictup.core.designsystem.theme.AppShapes
import uz.alien.dictup.core.designsystem.theme.AppTextStyle
import uz.alien.dictup.core.designsystem.theme.AppTheme
import uz.alien.dictup.core.model.News
import uz.alien.dictup.core.model.NewsPoll
import uz.alien.dictup.core.notifications.rememberNotificationRequest
import kotlin.math.roundToInt

/** Pufakcha: pastki chap burchagi kichikroq (Telegram kanaldagidek). */
private val BubbleShape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomEnd = 18.dp, bottomStart = 6.dp)

/**
 * Yangiliklar (eski `NewsActivity`): Telegram kanal kabi lenta, eskisi tepada, yangisi pastda.
 * Ochilganda birinchi o'qilmagan xabarga (bo'lmasa eng pastiga) aylanadi.
 */
@Composable
fun NewsScreen(onBack: () -> Unit, viewModel: NewsViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                NewsEvent.VoteFailed -> Toast.makeText(context, R.string.news_vote_failed, Toast.LENGTH_SHORT).show()
            }
        }
    }

    val requestNotifications = rememberNotificationRequest(openSettings = false) { }

    NewsContent(
        state = state,
        onAnswerNotifications = { enable ->
            viewModel.answerNotifications(enable)
            if (enable) requestNotifications()
        },
        onBack = onBack,
        onPollShown = viewModel::onPollShown,
        onVote = viewModel::vote,
        onComment = { url -> ExternalActions.openTelegramLink(context, url) },
    )
}

@Composable
private fun NewsContent(
    state: NewsUiState,
    onAnswerNotifications: (Boolean) -> Unit,
    onBack: () -> Unit,
    onPollShown: (News) -> Unit,
    onVote: (News, Int) -> Unit,
    onComment: (String) -> Unit,
) {
    val colors = AppTheme.colors
    Column(
        Modifier
            .fillMaxSize()
            .background(colors.mainBackground),
    ) {
        AppBar(
            title = stringResource(R.string.news_title),
            navigation = AppBarNavigation.Back,
            onNavigationClick = onBack,
        )
        if (state.askNotifications) NotificationOffer(onAnswerNotifications)
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .iconPatternBackground(colors.mainBackground, colors.textNoBackground.copy(alpha = 0x26 / 255f)),
        ) {
            NewsList(state, onPollShown, onVote, onComment)
            if (state.loaded && state.news.isEmpty()) {
                NewsChip(
                    text = stringResource(R.string.news_empty),
                    modifier = Modifier.align(Alignment.Center),
                    fontSize = 14,
                    horizontalPadding = 14,
                    verticalPadding = 6,
                )
            }
        }
    }
}

/** Ruxsat aynan kerak joyda so'raladi: foydalanuvchi yangiliklarni o'qiyotganda, bir marta. */
@Composable
private fun NotificationOffer(onAnswer: (Boolean) -> Unit) {
    val colors = AppTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .background(colors.background)
            .padding(start = 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.news_notify_question),
            modifier = Modifier.weight(1f).padding(vertical = 12.dp),
            style = AppTextStyle(fontFamily = AppFonts.Golos, fontSize = 14.sp, color = colors.primaryText),
        )
        Box(
            Modifier
                .height(48.dp)
                .clip(AppShapes.Corner10)
                .clickable(role = Role.Button) { onAnswer(true) }
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.news_notify_enable),
                style = AppTextStyle(
                    fontFamily = AppFonts.Golos, fontSize = 15.sp,
                    fontWeight = FontWeight.Bold, color = colors.textHighlight,
                ),
            )
        }
        Box(
            Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button) { onAnswer(false) },
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(R.drawable.v_close),
                contentDescription = stringResource(R.string.news_notify_close),
                modifier = Modifier.size(18.dp),
                colorFilter = ColorFilter.tint(colors.textNoBackground),
            )
        }
    }
}

@Composable
private fun NewsList(
    state: NewsUiState,
    onPollShown: (News) -> Unit,
    onVote: (News, Int) -> Unit,
    onComment: (String) -> Unit,
) {
    val listState = rememberLazyListState()
    var scrolledInitially by rememberSaveable { mutableStateOf(false) }
    // Rasm nisbatlari ro'yxat darajasida: aylantirib qaytilganda xabar darhol to'g'ri balandlikda chiqadi
    val imageRatios = remember { mutableStateMapOf<String, Float>() }
    LaunchedEffect(state.news.isNotEmpty()) {
        if (scrolledInitially || state.news.isEmpty()) return@LaunchedEffect
        scrolledInitially = true
        val target = state.news.indexOfFirst { it.id == state.firstUnreadId }.takeIf { it >= 0 }
            ?: state.news.lastIndex
        listState.scrollToItem(target)
        // Rasmlar yuklanib xabarlar balandligi o'zgaradi: maqsad joyidan siljimasin (aks holda oxirgi
        // xabar ekrandan pastga chiqib ketadi). Foydalanuvchi o'zi aylantira boshlasa to'xtaydi.
        withTimeoutOrNull(SETTLE_MS) {
            coroutineScope {
                val userScrolled = CompletableDeferred<Unit>()
                launch {
                    listState.interactionSource.interactions.first { it is DragInteraction.Start }
                    userScrolled.complete(Unit)
                }
                launch {
                    snapshotFlow { listState.layoutInfo.visibleItemsInfo.map { it.key to it.size } }
                        .drop(1)
                        .collect { listState.scrollToItem(target) }
                }
                userScrolled.await()
                coroutineContext.cancelChildren()
            }
        }
    }

    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 6.dp, bottom = 12.dp + navBottom),
        // Xabarlar kam bo'lsa pastga yopishadi (eskisidagi stackFromEnd)
        verticalArrangement = Arrangement.Bottom,
    ) {
        itemsIndexed(state.news, key = { _, news -> news.id }) { index, news ->
            val previous = state.news.getOrNull(index - 1)
            NewsItem(
                news = news,
                showDay = previous == null || !NewsDates.sameDay(previous.date, news.date),
                showUnreadMarker = news.id == state.firstUnreadId,
                pollState = state.polls[news.id],
                imageRatios = imageRatios,
                onPollShown = { onPollShown(news) },
                onVote = { option -> onVote(news, option) },
                onComment = onComment,
            )
        }
    }
}

@Composable
private fun NewsItem(
    news: News,
    showDay: Boolean,
    showUnreadMarker: Boolean,
    pollState: PollState?,
    imageRatios: MutableMap<String, Float>,
    onPollShown: () -> Unit,
    onVote: (Int) -> Unit,
    onComment: (String) -> Unit,
) {
    val colors = AppTheme.colors
    Column(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp)) {
        if (showDay) NewsChip(NewsDates.day(news.date), Modifier.align(Alignment.CenterHorizontally).padding(vertical = 8.dp))
        if (showUnreadMarker) {
            NewsChip(stringResource(R.string.news_unread), Modifier.align(Alignment.CenterHorizontally).padding(vertical = 8.dp))
        }
        Column(
            Modifier
                .padding(end = 28.dp)
                .fillMaxWidth()
                .clip(BubbleShape)
                .background(colors.cardBackground),
        ) {
            news.image?.let { NewsImage(it, imageRatios) }
            if (news.text.isNotBlank()) {
                val style = NewsMarkdown.Style(link = colors.primary, quote = colors.textNoBackground)
                val text = remember(news.text, style) { NewsMarkdown.toAnnotatedString(news.text, style) }
                Text(
                    text = text,
                    modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 8.dp),
                    style = AppTextStyle(fontFamily = AppFonts.Golos, fontSize = 15.sp, color = colors.primaryText),
                )
            }
            news.poll?.let { poll ->
                LaunchedEffect(news.id) { onPollShown() }
                Poll(poll, pollState, onVote)
            }
            Row(
                Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val small = AppTextStyle(fontFamily = AppFonts.Golos, fontSize = 12.sp, color = colors.textNoBackground)
                Text(
                    text = news.poll?.let { pollFooter(it, pollState) }.orEmpty(),
                    modifier = Modifier.weight(1f),
                    style = small,
                )
                Text(
                    text = NewsDates.time(news.date),
                    modifier = Modifier.weight(1f),
                    style = small.copy(textAlign = TextAlign.End),
                )
            }
            news.telegram?.let { url -> CommentRow(onClick = { onComment(url) }) }
        }
    }
}

/** Sana va "Yangi xabarlar" belgisi: yarim shaffof "tabletka". */
@Composable
private fun NewsChip(
    text: String,
    modifier: Modifier = Modifier,
    fontSize: Int = 13,
    horizontalPadding: Int = 12,
    verticalPadding: Int = 4,
) {
    Text(
        text = text,
        modifier = modifier
            .background(AppTheme.colors.newsChip, CircleShape)
            .padding(horizontal = horizontalPadding.dp, vertical = verticalPadding.dp),
        style = AppTextStyle(fontFamily = AppFonts.Golos, fontSize = fontSize.sp, color = AppPalette.White),
    )
}

/**
 * Rasm o'z nisbatida (juda baland yoki juda keng bo'lsa kesiladi). Yuklanguncha 16:9 joyda skelet;
 * nisbat [ratios] da saqlanadi, shuning uchun qayta ko'ringanda balandlik sakramaydi.
 */
@Composable
private fun NewsImage(url: String, ratios: MutableMap<String, Float>) {
    var failed by remember(url) { mutableStateOf(false) }
    if (failed) return
    val heightRatio = ratios[url] ?: DEFAULT_IMAGE_RATIO
    SubcomposeAsyncImage(
        model = url,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f / heightRatio),
        loading = { Box(Modifier.fillMaxSize().shimmer()) },
        onSuccess = { success ->
            val image = success.result.image
            if (image.width > 0 && image.height > 0) {
                ratios[url] = (image.height.toFloat() / image.width).coerceIn(MIN_IMAGE_RATIO, MAX_IMAGE_RATIO)
            }
        },
        onError = { failed = true },
    )
}

private const val DEFAULT_IMAGE_RATIO = 9f / 16f
private const val MIN_IMAGE_RATIO = 0.4f
private const val MAX_IMAGE_RATIO = 1.25f

/** Ochilgandan keyin rasmlar yuklanguncha ro'yxat maqsad xabarda ushlab turiladigan eng uzoq vaqt. */
private const val SETTLE_MS = 6_000L

@Composable
private fun Poll(poll: NewsPoll, state: PollState?, onVote: (Int) -> Unit) {
    val colors = AppTheme.colors
    val ready = state as? PollState.Ready
    val result = ready?.result
    val showResults = result != null && (result.myVote != null || poll.closed)
    val loading = state == null || state is PollState.Loading
    Column(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 8.dp)) {
        if (poll.question.isNotBlank()) {
            Text(
                text = poll.question,
                style = AppTextStyle(
                    fontFamily = AppFonts.Golos, fontSize = 15.sp,
                    fontWeight = FontWeight.Bold, color = colors.primaryText,
                ),
            )
        }
        Text(
            text = stringResource(if (poll.closed) R.string.news_poll_closed else R.string.news_poll_anonymous),
            style = AppTextStyle(fontFamily = AppFonts.Golos, fontSize = 12.sp, color = colors.textNoBackground),
        )
        Column(Modifier.padding(top = 2.dp)) {
            poll.options.forEachIndexed { index, option ->
                PollOption(
                    text = option,
                    result = if (showResults) {
                        OptionResult(
                            fraction = result.fraction(index),
                            mine = result.myVote == index,
                            animate = ready.animate,
                        )
                    } else {
                        null
                    },
                    enabled = !poll.closed && !loading,
                    dimmed = !showResults && state is PollState.Loading,
                    onClick = { onVote(index) },
                )
            }
        }
    }
}

private class OptionResult(val fraction: Float, val mine: Boolean, val animate: Boolean)

/** Variant: ovoz berilmaguncha doiracha, keyin foiz va natija chizig'i. */
@Composable
private fun PollOption(text: String, result: OptionResult?, enabled: Boolean, dimmed: Boolean, onClick: () -> Unit) {
    val colors = AppTheme.colors
    val fill = remember { Animatable(0f) }
    LaunchedEffect(result?.fraction, result?.animate) {
        when {
            result == null -> fill.snapTo(0f)
            result.animate -> {
                fill.snapTo(0f)
                fill.animateTo(result.fraction, tween(600, easing = decelerateEasing(1.6f)))
            }
            else -> fill.snapTo(result.fraction)
        }
    }
    val fillColor = colors.newsPollFill
    Row(
        modifier = Modifier
            .padding(top = 5.dp)
            .alpha(if (dimmed) 0.6f else 1f)
            .fillMaxWidth()
            .heightIn(min = 36.dp)
            .clip(AppShapes.Corner10)
            .background(colors.newsPollOption)
            .drawBehind {
                if (fill.value > 0f) {
                    drawRoundRect(
                        color = fillColor,
                        size = Size(size.width * fill.value, size.height),
                        cornerRadius = CornerRadius(10.dp.toPx()),
                    )
                }
            }
            .then(if (result == null && enabled) Modifier.clickable(role = Role.RadioButton, onClick = onClick) else Modifier)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (result == null) {
            Box(Modifier.size(16.dp).border(1.5.dp, colors.textNoBackground, CircleShape))
        } else {
            Text(
                text = "${(result.fraction * 100).roundToInt()}%",
                modifier = Modifier.width(38.dp),
                style = AppTextStyle(
                    fontFamily = AppFonts.Golos, fontSize = 13.sp,
                    fontWeight = FontWeight.Bold, color = colors.primaryText,
                ),
            )
        }
        Text(
            text = text,
            modifier = Modifier.weight(1f).padding(start = 8.dp),
            style = AppTextStyle(fontFamily = AppFonts.Golos, fontSize = 14.sp, color = colors.primaryText),
        )
        if (result?.mine == true) {
            Image(
                painter = painterResource(R.drawable.v_check),
                contentDescription = null,
                modifier = Modifier.padding(start = 8.dp).size(16.dp),
            )
        }
    }
}

@Composable
private fun pollFooter(poll: NewsPoll, state: PollState?): String {
    val result = (state as? PollState.Ready)?.result
    val showResults = result != null && (result.myVote != null || poll.closed)
    return when {
        state is PollState.Error -> stringResource(R.string.news_poll_error)
        showResults && result.total == 0L -> stringResource(R.string.news_poll_no_votes)
        showResults -> stringResource(R.string.news_poll_votes, result.total.toInt())
        state == null || state is PollState.Loading -> stringResource(R.string.news_poll_loading)
        else -> stringResource(R.string.news_poll_vote)
    }
}

/** Telegram'dagi xuddi shu post: izohlar o'sha yerda. Tepada chetlardan ichkarida ingichka chiziq. */
@Composable
private fun CommentRow(onClick: () -> Unit) {
    val colors = AppTheme.colors
    val divider = colors.newsDivider
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(40.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .drawBehind {
                val inset = 12.dp.toPx()
                drawRect(
                    color = divider,
                    topLeft = Offset(inset, 0f),
                    size = Size(size.width - 2 * inset, 0.6.dp.toPx()),
                )
            }
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(painterResource(R.drawable.v_comment), contentDescription = null, modifier = Modifier.size(18.dp))
        Text(
            text = stringResource(R.string.news_comment),
            modifier = Modifier.weight(1f).padding(start = 10.dp),
            style = AppTextStyle(fontFamily = AppFonts.Golos, fontSize = 14.sp, color = colors.primary),
        )
        Image(painterResource(R.drawable.v_chevron_right), contentDescription = null, modifier = Modifier.size(18.dp))
    }
}
