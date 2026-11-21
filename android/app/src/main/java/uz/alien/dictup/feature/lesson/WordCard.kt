package uz.alien.dictup.feature.lesson

import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.SubcomposeAsyncImage
import androidx.compose.ui.graphics.lerp
import uz.alien.dictup.core.designsystem.component.shimmer
import uz.alien.dictup.R
import uz.alien.dictup.core.designsystem.theme.AppFonts
import uz.alien.dictup.core.designsystem.theme.AppPalette
import uz.alien.dictup.core.designsystem.theme.AppShapes
import uz.alien.dictup.core.designsystem.theme.AppTextStyle
import uz.alien.dictup.core.designsystem.theme.AppTheme
import uz.alien.dictup.core.model.WordEntry
import uz.alien.dictup.core.model.isMissingContent
import uz.alien.dictup.core.network.RemoteUrls

/** So'z rangi: takrorlash kerak (ball < 0), yodlangan (≥ 5) yoki oddiy. */
@Composable
fun wordScoreColor(score: Int, default: androidx.compose.ui.graphics.Color) = when {
    score < 0 -> AppPalette.Red500
    score >= 5 -> AppTheme.colors.textHighlight
    else -> default
}

/**
 * Karuseldagi so'z kartochkasi (eski `lesson_fragment_word`): rasm, so'z, transkripsiya va tur,
 * tarjima, ma'no va misol. Ma'no va misolni bosish inglizcha/o'zbekchasini almashtiradi.
 */
@Composable
fun WordCard(word: WordEntry, onSpeak: (String) -> Unit, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val context = LocalContext.current
    val noTranslation = stringResource(R.string.lesson_no_translation)
    val speakWord = { onSpeak(word.word) }

    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp)
            .clip(AppShapes.Corner24)
            .background(colors.background)
            // Kartochka ichidagi bo'sh joyga bosish oynani yopmasin
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 18.dp),
    ) {
        WordImage(word, onClick = { if (!word.sentence.isMissingContent()) onSpeak(WordFormat.sentence(word.sentence)) })

        Row(Modifier.padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = word.word,
                modifier = Modifier.weight(1f).padding(start = 4.dp).clickable(onClick = speakWord),
                style = AppTextStyle(
                    fontSize = 24.sp, fontFamily = AppFonts.Golos, fontWeight = FontWeight.Bold,
                    color = wordScoreColor(word.score, colors.primaryText),
                ),
            )
            SpeakerButton(size = 44.dp, description = stringResource(R.string.cd_speak_word), onClick = speakWord)
        }
        Row(Modifier.padding(start = 4.dp, top = 2.dp).clickable(onClick = speakWord)) {
            Text(
                WordFormat.transcription(word.transcription),
                style = AppTextStyle(fontSize = 15.sp, fontFamily = AppFonts.Golos, color = colors.secondaryText),
            )
            Text(
                WordFormat.type(word.type),
                modifier = Modifier.padding(start = 8.dp),
                style = AppTextStyle(fontSize = 15.sp, fontFamily = AppFonts.Golos, color = colors.textNoBackground)
                    .copy(fontStyle = FontStyle.Italic),
            )
        }
        Text(
            text = word.nativeWord,
            modifier = Modifier
                .padding(top = 10.dp)
                .clip(AppShapes.Corner12)
                .background(colors.ripple)
                .clickable(onClick = speakWord)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            style = AppTextStyle(fontSize = 17.sp, fontFamily = AppFonts.Golos, color = colors.primaryText),
        )

        // Ma'nosi: bosilsa inglizcha <-> o'zbekcha
        if (WordFormat.firstAvailable(word.definition, word.nativeDefinition) != null) {
            var showNative by rememberSaveable(word.id) { mutableStateOf(word.definition.isMissingContent()) }
            BodyRow(
                text = androidx.compose.ui.text.AnnotatedString(if (showNative) word.nativeDefinition else word.definition),
                topPadding = 14.dp,
                speakDescription = stringResource(R.string.cd_speak_definition),
                onTextClick = {
                    val target = if (showNative) word.definition else word.nativeDefinition
                    if (target.isMissingContent()) {
                        Toast.makeText(context, noTranslation, Toast.LENGTH_SHORT).show()
                    } else {
                        showNative = !showNative
                    }
                },
                onSpeak = { if (!word.definition.isMissingContent()) onSpeak(word.definition) },
            )
        }

        // Misol: o'rganilayotgan so'z qalin; bosilsa inglizcha <-> o'zbekcha
        val firstSentence = WordFormat.firstAvailable(word.sentence, word.nativeSentence)
        if (firstSentence != null) {
            var showNative by rememberSaveable(word.id) { mutableStateOf(firstSentence != word.sentence) }
            val shown = WordFormat.sentence(if (showNative) word.nativeSentence else word.sentence)
            BodyRow(
                text = if (showNative) androidx.compose.ui.text.AnnotatedString(shown) else WordFormat.highlight(shown, word.word),
                topPadding = 12.dp,
                speakDescription = stringResource(R.string.cd_speak_sentence),
                onTextClick = {
                    if (word.nativeSentence.isMissingContent() || word.sentence.isMissingContent()) {
                        Toast.makeText(context, noTranslation, Toast.LENGTH_SHORT).show()
                    } else {
                        showNative = !showNative
                    }
                },
                onSpeak = { if (!word.sentence.isMissingContent()) onSpeak(WordFormat.sentence(word.sentence)) },
            )
        }
    }
}

@Composable
private fun WordImage(word: WordEntry, onClick: () -> Unit) {
    val colors = AppTheme.colors
    Box(
        Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(AppShapes.Corner16)
            .background(colors.ripple)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick),
    ) {
        SubcomposeAsyncImage(
            model = RemoteUrls.wordPicture(word.id),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
            // Rasm yuklanguncha skelet (kartaning yashil fonida och chiziq yuguradi)
            loading = {
                Box(
                    Modifier
                        .fillMaxSize()
                        .shimmer(base = colors.ripple, highlight = lerp(colors.ripple, AppPalette.White, 0.45f)),
                )
            },
            // Rasm yo'q bo'lsa: rasm o'rnida so'zning o'zi
            error = {
                Box(Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                    BasicText(
                        text = word.word,
                        maxLines = if (word.word.trim().contains(' ')) 2 else 1,
                        autoSize = TextAutoSize.StepBased(minFontSize = 14.sp, maxFontSize = 32.sp),
                        style = AppTextStyle(
                            fontSize = 32.sp, fontFamily = AppFonts.Golos, fontWeight = FontWeight.Bold,
                            color = colors.primary, textAlign = TextAlign.Center,
                        ),
                    )
                }
            },
        )
    }
}

/** Ma'no yoki misol qatori: matn (eski `WordCardBody`) va o'ngda tovush tugmasi. */
@Composable
private fun BodyRow(
    text: androidx.compose.ui.text.AnnotatedString,
    topPadding: Dp,
    speakDescription: String,
    onTextClick: () -> Unit,
    onSpeak: () -> Unit,
) {
    Row(Modifier.padding(top = topPadding), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = text,
            modifier = Modifier
                .weight(1f)
                .padding(start = 4.dp)
                .clickable(onClick = onTextClick),
            style = AppTextStyle(fontSize = 15.sp, fontFamily = AppFonts.Golos, color = AppTheme.colors.primaryText),
        )
        SpeakerButton(size = 40.dp, description = speakDescription, onClick = onSpeak, iconPadding = 8.dp)
    }
}

@Composable
private fun SpeakerButton(
    size: Dp,
    description: String,
    onClick: () -> Unit,
    iconPadding: Dp = 0.dp,
    @DrawableRes icon: Int = R.drawable.v_speaker,
) {
    Box(
        Modifier
            .size(size)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = false),
                role = Role.Button,
                onClickLabel = description,
                onClick = onClick,
            )
            .padding(iconPadding),
        contentAlignment = Alignment.Center,
    ) {
        Image(painterResource(icon), contentDescription = description)
    }
}
