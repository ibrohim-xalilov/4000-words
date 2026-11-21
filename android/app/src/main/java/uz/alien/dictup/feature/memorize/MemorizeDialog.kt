package uz.alien.dictup.feature.memorize

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.alien.dictup.R
import uz.alien.dictup.core.designsystem.component.AppDialog
import uz.alien.dictup.core.designsystem.component.SpoilerText
import uz.alien.dictup.core.designsystem.theme.AppFonts
import uz.alien.dictup.core.designsystem.theme.AppShapes
import uz.alien.dictup.core.designsystem.theme.AppTextStyle
import uz.alien.dictup.core.designsystem.theme.AppTheme
import uz.alien.dictup.core.model.WordEntry
import uz.alien.dictup.feature.lesson.wordScoreColor

/**
 * Unit so'zlarini yodlash dialogi (eski `MemorizeDialog`): chapda inglizcha so'z, o'ngda tarjima.
 * Ko'z tugmasi tarjimalarni spoiler bilan yashiradi; yashirilganda qatorni bosib bitta tarjimani
 * ochish/yopish mumkin (animatsiya bosilgan nuqtadan boshlanadi).
 */
@Composable
fun MemorizeDialog(words: List<WordEntry>, onDismiss: () -> Unit) {
    var hidden by rememberSaveable { mutableStateOf(false) }
    var revealed by rememberSaveable { mutableStateOf(setOf<Int>()) }
    val colors = AppTheme.colors

    AppDialog(onDismissRequest = onDismiss, widthFraction = WIDTH_FRACTION) {
        Column(Modifier.fillMaxWidth().background(colors.background, AppShapes.Corner20)) {
            Row(
                Modifier.fillMaxWidth().padding(start = 6.dp, end = 6.dp, top = 6.dp),
                horizontalArrangement = Arrangement.End,
            ) {
                IconButton(
                    icon = if (hidden) R.drawable.v_eye else R.drawable.v_eye_off,
                    description = stringResource(if (hidden) R.string.cd_show_translations else R.string.cd_hide_translations),
                    onClick = {
                        hidden = !hidden
                        revealed = emptySet()
                    },
                )
                IconButton(R.drawable.v_close, stringResource(R.string.cd_close), onDismiss)
            }
            Column(
                Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, bottom = 16.dp),
            ) {
                words.forEachIndexed { index, word ->
                    MemorizeRow(
                        word = word,
                        spoiled = hidden && index !in revealed,
                        onClick = {
                            if (hidden) revealed = if (index in revealed) revealed - index else revealed + index
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun MemorizeRow(word: WordEntry, spoiled: Boolean, onClick: () -> Unit) {
    val colors = AppTheme.colors
    // Ochilish animatsiyasi barmoq tekkan joydan boshlanadi
    var touch by remember { mutableStateOf<Offset?>(null) }
    var nativeOrigin by remember { mutableStateOf(Offset.Zero) }
    var rowOrigin by remember { mutableStateOf(Offset.Zero) }
    Row(
        Modifier
            .fillMaxWidth()
            .onGloballyPositioned { rowOrigin = it.positionInRoot() }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    touch = rowOrigin + down.position - nativeOrigin
                }
            }
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)
            .padding(vertical = 5.dp),
    ) {
        Text(
            text = word.word,
            modifier = Modifier.weight(2f).padding(end = 12.dp).alignByBaseline(),
            style = AppTextStyle(
                fontSize = 16.sp, fontFamily = AppFonts.Golos, fontWeight = FontWeight.Bold,
                color = wordScoreColor(word.score, colors.secondaryText),
            ),
        )
        SpoilerText(
            text = word.nativeWord,
            spoiled = spoiled,
            revealOrigin = touch,
            modifier = Modifier
                .weight(3f)
                .alignByBaseline()
                .onGloballyPositioned { nativeOrigin = it.positionInRoot() },
            style = AppTextStyle(
                fontSize = 16.sp, fontFamily = AppFonts.Golos, color = colors.secondaryText, textAlign = TextAlign.End,
            ),
        )
    }
}

@Composable
private fun IconButton(icon: Int, description: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(48.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = false),
                role = Role.Button,
                onClickLabel = description,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Image(painterResource(icon), contentDescription = description)
    }
}

private const val WIDTH_FRACTION = 0.92f
