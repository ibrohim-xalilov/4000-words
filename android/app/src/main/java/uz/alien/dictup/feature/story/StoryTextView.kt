package uz.alien.dictup.feature.story

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.sp
import uz.alien.dictup.core.designsystem.component.WordTooltip
import uz.alien.dictup.core.designsystem.theme.AppFonts
import uz.alien.dictup.core.designsystem.theme.AppTextStyle
import uz.alien.dictup.core.designsystem.theme.AppTheme
import uz.alien.dictup.core.model.Story
import uz.alien.dictup.core.model.WordEntry

/**
 * Hikoya matni (darsda va o'qish rejimida). Dars so'zlari bosilsa, so'z ustida tarjima chiqadi.
 *
 * @param highlightedSentence o'qilayotgan gap (-1: yo'q)
 * @param onSentenceTap berilsa, gapni bosish shu gapni tanlaydi (o'qish rejimi)
 * @param onLayout matn joylashuvi va gaplar: o'qilayotgan gapga skroll qilish uchun
 */
@Composable
fun StoryTextView(
    story: Story,
    words: List<WordEntry>,
    onWordTooltip: (WordTooltip) -> Unit,
    modifier: Modifier = Modifier,
    highlightedSentence: Int = -1,
    onSentenceTap: ((Int) -> Unit)? = null,
    onLayout: (TextLayoutResult, StoryDocument) -> Unit = { _, _ -> },
) {
    val colors = AppTheme.colors
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    var coordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val currentTooltip by rememberUpdatedState(onWordTooltip)
    val currentSentenceTap by rememberUpdatedState(onSentenceTap)

    val document = remember(story, words, colors.textHighlight) {
        StoryText.build(story.title, story.content, words.map { it.word }, colors.textHighlight) { index, start, end ->
            val l = layout ?: return@build
            val c = coordinates ?: return@build
            val first = l.getBoundingBox(start)
            val last = l.getBoundingBox(end - 1)
            val top = l.getLineTop(l.getLineForOffset(start))
            val anchor = c.localToWindow(Offset((first.left + last.right) / 2f, top))
            currentTooltip(WordTooltip(words[index].nativeWord, anchor.x, anchor.y))
        }
    }
    val text = remember(document, highlightedSentence, colors.textSelected) {
        val range = document.sentenceRanges.getOrNull(highlightedSentence)
        if (range == null) {
            document.text
        } else {
            AnnotatedString.Builder(document.text).apply {
                addStyle(SpanStyle(background = colors.textSelected), range.first, range.last + 1)
            }.toAnnotatedString()
        }
    }

    Text(
        text = text,
        modifier = modifier
            .onGloballyPositioned { coordinates = it }
            .then(
                if (onSentenceTap == null) {
                    Modifier
                } else {
                    // So'zlar o'z havolasi bilan ishlaydi; qolgan joyni bosish shu gapni tanlaydi
                    Modifier.pointerInput(document) {
                        detectTapGestures { position ->
                            val l = layout ?: return@detectTapGestures
                            val offset = l.getOffsetForPosition(position)
                            val sentence = document.sentenceRanges.indexOfFirst { offset in it }
                            if (sentence >= 0) currentSentenceTap?.invoke(sentence)
                        }
                    }
                },
            ),
        onTextLayout = {
            layout = it
            onLayout(it, document)
        },
        style = AppTextStyle(fontSize = 16.sp, fontFamily = AppFonts.Golos, color = colors.primaryText),
    )
}
