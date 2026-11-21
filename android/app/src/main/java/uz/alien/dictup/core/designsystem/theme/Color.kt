package uz.alien.dictup.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Ilova ranglari (eski `values/colors.xml` va `values-night/colors.xml` dan, faqat ishlatiladiganlari).
 * Nomlar eski resurs nomlariga mos, shuning uchun eski layout bilan solishtirish oson.
 */
@Immutable
data class AppColors(
    val isDark: Boolean,
    // Fonlar
    val mainBackground: Color,
    val background: Color,
    val innerBackground: Color,
    val sectionBackground: Color,
    val cardBackground: Color,
    val layer: Color,
    // Asosiy
    val primary: Color,
    val secondary: Color,
    val brand: Color,
    val ripple: Color,
    val backgroundRipple: Color,
    val track: Color,
    // Matn
    val primaryText: Color,
    val secondaryText: Color,
    val textHighlight: Color,
    val textSelected: Color,
    val textNoBackground: Color,
    val wordReview: Color,
    // Test
    val quizWrong: Color,
    val quizNextDisabled: Color,
    val resultStar: Color,
    // Yangiliklar
    val newsBadge: Color,
    val newsChip: Color,
    val newsPollFill: Color,
    val newsPollOption: Color,
    val newsDivider: Color,
    // Kitob muqovalari rangi (bosh ekran)
    val beginnerBooks: List<Color>,
    val essentialBooks: List<Color>,
)

/** Rejimga bog'liq bo'lmagan ranglar. */
object AppPalette {
    val White = Color(0xFFFFFFFF)
    val Black = Color(0xFF000000)
    val Red500 = Color(0xFFF44336)
    val Red700 = Color(0xFFD32F2F)
    val Orange500 = Color(0xFFFF9800)
    val Green500 = Color(0xFF4CAF50)
    val Yellow700 = Color(0xFFFBC02D)
    val Start = Color(0xFFE57373)
    val WelcomeForeground = Color(0xFFFFFFFF)
    val SplashBackgroundLight = Color(0xFF29C258)
    val SplashBackgroundDark = Color(0xFF2F3645)

    /** So'z tarjimasi tooltip'i foni (`#a0000000`). */
    val TooltipBackground = Color(0xA0000000)
}

val LightAppColors = AppColors(
    isDark = false,
    mainBackground = Color(0xFFF3ECDF),
    background = Color(0xFFFBF6EC),
    innerBackground = Color(0xFFEFE6D6),
    sectionBackground = Color(0xFFECE2D0),
    cardBackground = Color(0xFFFBF6EC),
    layer = Color(0x00000000),
    primary = Color(0xFF1E9E48),
    secondary = Color(0xFF1E9E48),
    brand = Color(0xFF1E9E48),
    ripple = Color(0xFFD3F4DD),
    backgroundRipple = Color(0x1A3B2F20),
    track = Color(0xFFE4D9C6),
    primaryText = Color(0xFF2B241B),
    secondaryText = Color(0xFF3B3226),
    textHighlight = Color(0xFF1E9E48),
    textSelected = Color(0x661E9E48),
    textNoBackground = Color(0xFF7A6E5D),
    wordReview = Color(0xFFF0A030),
    quizWrong = Color(0xFFE5484D),
    quizNextDisabled = Color(0xFFA3D2AE),
    resultStar = Color(0xFFFFC23D),
    newsBadge = Color(0xFFFF9F1C),
    newsChip = Color(0x8C6F5B45),
    newsPollFill = Color(0x2E1E9E48),
    newsPollOption = Color(0x0D2B241B),
    newsDivider = Color(0x1A2B241B),
    beginnerBooks = listOf(Color(0xFF4CAF50), Color(0xFFFFC107), Color(0xFFFF9800), Color(0xFFF44336)),
    essentialBooks = listOf(
        Color(0xFF4CAF50), Color(0xFFFF5722), Color(0xFF2196F3),
        Color(0xFF9C27B0), Color(0xFF009688), Color(0xFF3F51B5),
    ),
)

val DarkAppColors = AppColors(
    isDark = true,
    mainBackground = Color(0xFF0F1115),
    background = Color(0xFF171A1F),
    innerBackground = Color(0xFF22262D),
    sectionBackground = Color(0xFF171A1F),
    cardBackground = Color(0xFF262A32),
    layer = Color(0x20808080),
    primary = Color(0xFF29C258),
    secondary = Color(0xFF29C258),
    brand = Color(0xFFFFFFFF),
    ripple = Color(0xFF1E5A33),
    backgroundRipple = Color(0x26FFFFFF),
    // Eski ilovada tungi qiymat berilmagan: kunduzgisi ishlatilgan
    track = Color(0xFFE4D9C6),
    primaryText = Color(0xFFF3F4F6),
    secondaryText = Color(0xFFE5E7EB),
    textHighlight = Color(0xFF5AD687),
    textSelected = Color(0x665AD687),
    textNoBackground = Color(0xFF9CA3AF),
    wordReview = Color(0xFFF5B451),
    quizWrong = Color(0xFFE5534B),
    quizNextDisabled = Color(0xFF1C4A2C),
    resultStar = Color(0xFFFFCA45),
    newsBadge = Color(0xFFFFAE3D),
    newsChip = Color(0x99262A32),
    newsPollFill = Color(0x3D5AD687),
    newsPollOption = Color(0x0FFFFFFF),
    newsDivider = Color(0x1AFFFFFF),
    beginnerBooks = listOf(Color(0xFF388E3C), Color(0xFFFBC02D), Color(0xFFF57C00), Color(0xFFE64A19)),
    essentialBooks = listOf(
        Color(0xFF76A259), Color(0xFFFF9546), Color(0xFF66A2C8),
        Color(0xFFC07BE2), Color(0xFF3BB6A6), Color(0xFF6D80EB),
    ),
)

val LocalAppColors = staticCompositionLocalOf { LightAppColors }
