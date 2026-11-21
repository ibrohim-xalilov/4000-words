package uz.alien.dictup.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.alien.dictup.core.designsystem.theme.AppTextStyle
import uz.alien.dictup.R
import uz.alien.dictup.core.designsystem.component.AppBar
import uz.alien.dictup.core.designsystem.component.AppBarIconAction
import uz.alien.dictup.core.designsystem.component.AppBarNavigation
import uz.alien.dictup.core.designsystem.component.AppBarTextAction
import uz.alien.dictup.core.designsystem.component.AppDialog
import uz.alien.dictup.core.designsystem.component.ConfettiOverlay
import uz.alien.dictup.core.designsystem.component.SpeechRate
import uz.alien.dictup.core.designsystem.component.SpeechRateControl
import uz.alien.dictup.core.designsystem.component.SpoilerText
import uz.alien.dictup.core.designsystem.component.TranslationBubble
import uz.alien.dictup.core.designsystem.component.animatedPercent
import uz.alien.dictup.core.designsystem.component.iconPatternBackground
import uz.alien.dictup.core.designsystem.component.rememberConfettiState
import uz.alien.dictup.core.designsystem.theme.AppFonts
import uz.alien.dictup.core.designsystem.theme.AppShapes
import uz.alien.dictup.core.designsystem.theme.AppTheme

/**
 * Dizayn tizimi komponentlari bir sahifada: Android Studio preview'da va debug build'dagi
 * galereya ekranida (`DesignSystemCatalogActivity`) eski ilova bilan solishtirish uchun.
 */
@Composable
fun DesignSystemCatalog(modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val confetti = rememberConfettiState()
    var showDialog by remember { mutableStateOf(false) }
    var rate by remember { mutableIntStateOf(SpeechRate.DEFAULT) }
    var spoiled by remember { mutableStateOf(true) }
    var percentTarget by remember { mutableIntStateOf(35) }
    val percent by animatedPercent(target = percentTarget, initial = 100)

    Box(modifier.fillMaxSize().background(colors.mainBackground)) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            AppBar(title = "Vocabulary Books", navigation = AppBarNavigation.Menu, onNavigationClick = {}, showNavigationBadge = true)
            AppBar(
                title = "Unit 1",
                navigation = AppBarNavigation.Back,
                onNavigationClick = {},
                windowInsets = androidx.compose.foundation.layout.WindowInsets(0),
            ) {
                AppBarTextAction(text = "Keyingi unit", icon = R.drawable.v_chevron_right, onClick = {})
                AppBarIconAction(icon = R.drawable.v_speed, contentDescription = "O'qish tezligi", onClick = {})
            }

            Column(Modifier.padding(16.dp)) {
                Label("SpeechRateControl")
                SpeechRateControl(rate = rate, onRateChange = { rate = it })

                Label("TranslationBubble")
                TranslationBubble("haqida, to'g'risida")

                Label("SpoilerText (bosing)")
                SpoilerText(
                    text = "qo'rqqan, cho'chigan, juda qo'rqib ketgan",
                    spoiled = spoiled,
                    modifier = Modifier.clickable { spoiled = !spoiled },
                    style = AppTextStyle(fontFamily = AppFonts.Golos, fontSize = 16.sp, color = colors.secondaryText),
                )

                Label("animatedPercent: $percent% (bosing)")
                LinearProgressIndicator(
                    progress = { percent / 100f },
                    modifier = Modifier.fillMaxWidth().clickable { percentTarget = (percentTarget + 30) % 101 },
                    color = colors.primary,
                    trackColor = colors.track,
                )

                Label("iconPatternBackground")
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .iconPatternBackground(colors.mainBackground, colors.textNoBackground.copy(alpha = 0x26 / 255f)),
                )

                Row(Modifier.padding(top = 16.dp)) {
                    CatalogButton("Konfetti") { confetti.salute() }
                    Spacer(Modifier.width(12.dp))
                    CatalogButton("Dialog") { showDialog = true }
                }
            }
        }
        ConfettiOverlay(confetti, Modifier.fillMaxSize())
    }

    if (showDialog) {
        AppDialog(onDismissRequest = { showDialog = false }) {
            Column(Modifier.background(colors.background, AppShapes.Corner16).padding(24.dp)) {
                Text("O'qish tezligi", style = AppTextStyle(fontFamily = AppFonts.Golos, fontSize = 18.sp, fontWeight = FontWeight.Bold))
                Spacer(Modifier.height(16.dp))
                SpeechRateControl(rate = rate, onRateChange = { rate = it })
            }
        }
    }
}

@Composable
private fun Label(text: String) {
    Text(
        text = text,
        modifier = Modifier.padding(top = 20.dp, bottom = 8.dp),
        style = AppTextStyle(fontFamily = AppFonts.Golos, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AppTheme.colors.textNoBackground),
    )
}

@Composable
private fun CatalogButton(text: String, onClick: () -> Unit) {
    Box(
        Modifier
            .background(AppTheme.colors.secondary, AppShapes.Corner12)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 10.dp),
    ) {
        Text(text, style = AppTextStyle(fontFamily = AppFonts.Golos, fontSize = 16.sp, color = AppTheme.colors.background))
    }
}

@Preview(name = "Light", heightDp = 1100)
@Composable
private fun CatalogLightPreview() {
    AppTheme(darkTheme = false) { DesignSystemCatalog() }
}

@Preview(name = "Dark", heightDp = 1100)
@Composable
private fun CatalogDarkPreview() {
    AppTheme(darkTheme = true) { DesignSystemCatalog() }
}
