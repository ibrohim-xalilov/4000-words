package uz.alien.dictup.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.alien.dictup.core.designsystem.theme.AppTextStyle
import uz.alien.dictup.R
import uz.alien.dictup.core.designsystem.theme.AppFonts
import uz.alien.dictup.core.designsystem.theme.AppPalette
import uz.alien.dictup.core.designsystem.theme.AppShapes
import uz.alien.dictup.core.designsystem.theme.AppTheme
import java.util.Locale
import kotlin.math.roundToInt

/**
 * O'qish (TTS) tezligi. Float xatolari to'planmasligi uchun yuzdan birlarda (100 = 1.0×).
 */
object SpeechRate {
    const val MIN = 40
    const val MAX = 125
    const val STEP = 5
    const val DEFAULT = 100
    val PRESETS = listOf(50, 75, 100, 125)

    /** "Sinab ko'rish" tugmasi o'qiydigan namunaviy gap. */
    const val SAMPLE_SENTENCE = "This is how fast the story will be read aloud."

    /** Saqlangan qiymatdan. 0 yoki manfiy: hali sozlanmagan, 1.0×. */
    fun fromStored(rate: Float): Int =
        if (rate <= 0f) DEFAULT else (rate * 100).roundToInt().coerceIn(MIN, MAX)

    fun toStored(hundredths: Int): Float = hundredths.coerceIn(MIN, MAX) / 100f

    /** 100 -> "1.00×" (short: "1.0×"), 75 -> "0.75×" */
    fun format(hundredths: Int, short: Boolean): String {
        val value = hundredths / 100f
        return if (short && hundredths % 10 == 0) String.format(Locale.US, "%.1f×", value)
        else String.format(Locale.US, "%.2f×", value)
    }
}

/**
 * Tezlik boshqaruvi: [−] 1.00× [+] va tayyor tezliklar qatori (eski `view_speech_rate`).
 * Sozlamalar ekrani va hikoya dialogi bir xil ishlatadi.
 */
@Composable
fun SpeechRateControl(
    rate: Int,
    onRateChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    fun select(value: Int) = onRateChange(value.coerceIn(SpeechRate.MIN, SpeechRate.MAX))

    Column(modifier = modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            StepButton(
                symbol = "−",
                description = stringResource(R.string.cd_speech_slower),
                enabled = rate > SpeechRate.MIN,
                onClick = { select(rate - SpeechRate.STEP) },
            )
            Text(
                text = SpeechRate.format(rate, short = false),
                modifier = Modifier.weight(1f),
                style = AppTextStyle(
                    fontFamily = AppFonts.Golos,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.secondaryText,
                    textAlign = TextAlign.Center,
                ),
            )
            StepButton(
                symbol = "+",
                description = stringResource(R.string.cd_speech_faster),
                enabled = rate < SpeechRate.MAX,
                onClick = { select(rate + SpeechRate.STEP) },
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 20.dp)
                .height(44.dp),
        ) {
            SpeechRate.PRESETS.forEach { preset ->
                val selected = preset == rate
                val label = SpeechRate.format(preset, short = true)
                val description = stringResource(R.string.cd_speech_preset, label)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(horizontal = 3.dp)
                        .clip(AppShapes.Corner12)
                        .background(if (selected) colors.primary else colors.innerBackground)
                        .clickable(role = Role.Button) { select(preset) }
                        .semantics {
                            this.selected = selected
                            contentDescription = description
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = AppTextStyle(
                            fontFamily = AppFonts.Golos,
                            fontSize = 15.sp,
                            color = if (selected) AppPalette.White else colors.secondaryText,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun StepButton(symbol: String, description: String, enabled: Boolean, onClick: () -> Unit) {
    val colors = AppTheme.colors
    Box(
        modifier = Modifier
            .size(52.dp)
            .clip(CircleShape)
            .background(if (enabled) colors.primary else colors.innerBackground)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = symbol,
            style = AppTextStyle(fontFamily = AppFonts.Golos, fontSize = 28.sp, color = AppPalette.White),
        )
    }
}
