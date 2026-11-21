package uz.alien.dictup.feature.home

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.alien.dictup.R
import uz.alien.dictup.core.designsystem.component.animatedPercent
import uz.alien.dictup.core.designsystem.theme.AppFonts
import uz.alien.dictup.core.designsystem.theme.AppPalette
import uz.alien.dictup.core.designsystem.theme.AppShapes
import uz.alien.dictup.core.designsystem.theme.AppTextStyle
import uz.alien.dictup.core.designsystem.theme.AppTheme
import uz.alien.dictup.core.model.Course

/** Kitob muqovalari (bo'lim tartibida). */
private val BEGINNER_COVERS = listOf(R.drawable.beginner_1, R.drawable.beginner_2, R.drawable.beginner_3, R.drawable.beginner_4)
private val ESSENTIAL_COVERS = listOf(
    R.drawable.book_0, R.drawable.book_1, R.drawable.book_2,
    R.drawable.book_3, R.drawable.book_4, R.drawable.book_5,
)

/** Natija hisoblanguncha chiziqlar shu qiymatda turadi, so'ng haqiqiysiga tushadi (eskisidagidek). */
private const val PROGRESS_START = 100

/** Bosh ekran mazmuni (eski `home_activity`): ikki bo'lim kitoblari va "Test bajarish" tugmasi. */
@Composable
fun HomeContent(
    beginnerBooks: List<Int>?,
    essentialBooks: List<Int>?,
    onBookClick: (Course, Int) -> Unit,
    onTestClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    Column(modifier) {
        BookSection(
            title = stringResource(R.string.home_beginner_book),
            modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 12.dp),
        ) {
            BookGrid(columns = 4, count = Course.BEGINNER.partCount) { part ->
                BookCard(
                    cover = BEGINNER_COVERS[part],
                    color = colors.beginnerBooks[part],
                    percent = beginnerBooks?.getOrNull(part),
                    cardCorner = 10.dp,
                    imageCorner = 8.dp,
                    aspectRatio = 1f,
                    progressWidth = 32.dp,
                    bottomMargin = 4.dp,
                    onClick = { onBookClick(Course.BEGINNER, part) },
                )
            }
        }
        BookSection(
            title = stringResource(R.string.home_essential_book),
            modifier = Modifier
                .padding(start = 12.dp, end = 12.dp, top = 12.dp)
                .weight(1f),
        ) {
            BookGrid(columns = 3, count = Course.ESSENTIAL.partCount) { part ->
                BookCard(
                    cover = ESSENTIAL_COVERS[part],
                    color = colors.essentialBooks[part],
                    percent = essentialBooks?.getOrNull(part),
                    cardCorner = 12.dp,
                    imageCorner = 10.dp,
                    aspectRatio = 3f / 4f,
                    progressWidth = 40.dp,
                    bottomMargin = 12.dp,
                    onClick = { onBookClick(Course.ESSENTIAL, part) },
                )
            }
        }
        // Eskisida tugma ikki yonida ko'rinmas 52dp joy egallovchilar bor edi
        Row(Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 24.dp)) {
            Spacer(Modifier.padding(start = 12.dp).size(52.dp))
            Box(
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .weight(1f)
                    .height(52.dp)
                    .clip(AppShapes.Corner12)
                    .background(colors.secondary)
                    .clickable(role = Role.Button, onClick = onTestClick),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.home_test_button),
                    style = AppTextStyle(fontSize = 16.sp, fontFamily = AppFonts.Golos, color = AppPalette.White),
                )
            }
            Spacer(Modifier.padding(end = 12.dp).size(52.dp))
        }
    }
}

@Composable
private fun BookSection(title: String, modifier: Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .background(AppTheme.colors.sectionBackground, AppShapes.Corner12),
    ) {
        Text(
            text = title,
            modifier = Modifier.padding(start = 20.dp, top = 12.dp),
            style = AppTextStyle(fontSize = 16.sp, fontFamily = AppFonts.Golos, color = AppTheme.colors.secondaryText),
        )
        content()
    }
}

/** Skroll bo'lmaydigan to'r (eskisida RecyclerView + skrolsiz GridLayoutManager). */
@Composable
private fun BookGrid(columns: Int, count: Int, item: @Composable (Int) -> Unit) {
    Column(Modifier.padding(8.dp)) {
        (0 until count).chunked(columns).forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                row.forEach { index -> Box(Modifier.weight(1f)) { item(index) } }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun BookCard(
    @DrawableRes cover: Int,
    color: Color,
    percent: Int?,
    cardCorner: Dp,
    imageCorner: Dp,
    aspectRatio: Float,
    progressWidth: Dp,
    bottomMargin: Dp,
    onClick: () -> Unit,
) {
    val colors = AppTheme.colors
    val progress by animatedPercent(target = percent ?: PROGRESS_START, initial = PROGRESS_START)
    Column(
        modifier = Modifier
            .padding(start = 2.dp, end = 2.dp, top = 2.dp, bottom = bottomMargin)
            .fillMaxWidth()
            .clip(RoundedCornerShape(cardCorner))
            .background(colors.cardBackground)
            .clickable(role = Role.Button, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .padding(start = 4.dp, end = 4.dp, top = 4.dp)
                .fillMaxWidth()
                .aspectRatio(aspectRatio),
        ) {
            Image(
                painter = painterResource(cover),
                contentDescription = null,
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(imageCorner))
                    .background(color),
                contentScale = ContentScale.FillBounds,
            )
            // Tungi rejimda muqovani biroz xiralashtiruvchi qatlam (kunduzi shaffof)
            Box(
                Modifier
                    .matchParentSize()
                    .clip(AppShapes.Corner10)
                    .background(colors.layer),
            )
        }
        BookProgress(
            percent = progress,
            color = color,
            modifier = Modifier
                .padding(top = 12.dp, bottom = 3.2.dp)
                .width(progressWidth),
        )
    }
}

/** Eski `LinearProgressIndicator` (trek 4dp, yumaloq uchlar, bo'shliqsiz). */
@Composable
private fun BookProgress(percent: Int, color: Color, modifier: Modifier) {
    Box(
        modifier
            .height(4.dp)
            .clip(CircleShape)
            .background(AppTheme.colors.track),
    ) {
        if (percent > 0) {
            Box(
                Modifier
                    .fillMaxWidth(percent / 100f)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(color),
            )
        }
    }
}
