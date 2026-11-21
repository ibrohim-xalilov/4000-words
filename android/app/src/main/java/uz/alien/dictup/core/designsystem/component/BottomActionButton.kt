package uz.alien.dictup.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.alien.dictup.core.designsystem.theme.AppFonts
import uz.alien.dictup.core.designsystem.theme.AppPalette
import uz.alien.dictup.core.designsystem.theme.AppShapes
import uz.alien.dictup.core.designsystem.theme.AppTextStyle
import uz.alien.dictup.core.designsystem.theme.AppTheme

/**
 * Ekran pastidagi asosiy tugma (Home, Pick, Select). Eskisida tugmaning ikki yonida ko'rinmas
 * 52dp joy egallovchilar bor edi, shuning uchun tugma kengligi aynan shunday hisoblanadi.
 */
@Composable
fun BottomActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 16.sp,
    topPadding: Dp = 20.dp,
) {
    Row(modifier.fillMaxWidth().padding(top = topPadding, bottom = 24.dp)) {
        Spacer(Modifier.padding(start = 12.dp).size(52.dp))
        Box(
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .weight(1f)
                .height(52.dp)
                .clip(AppShapes.Corner12)
                .background(AppTheme.colors.secondary)
                .clickable(role = Role.Button, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = text, style = AppTextStyle(fontSize = fontSize, fontFamily = AppFonts.Golos, color = AppPalette.White))
        }
        Spacer(Modifier.padding(end = 12.dp).size(52.dp))
    }
}
