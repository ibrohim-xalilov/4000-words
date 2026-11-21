package uz.alien.dictup.core.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import uz.alien.dictup.R

/** Adaptiv ikonka (`mipmap/ic_words_round`) `painterResource` bilan o'qilmaydi: bitmap'ga chiziladi. */
@Composable
fun rememberLauncherIconPainter(size: Dp): BitmapPainter {
    val context = LocalContext.current
    val px = with(LocalDensity.current) { size.roundToPx() }
    return remember(px) {
        val drawable = requireNotNull(ContextCompat.getDrawable(context, R.mipmap.ic_words_round))
        BitmapPainter(drawable.toBitmap(px, px).asImageBitmap())
    }
}
