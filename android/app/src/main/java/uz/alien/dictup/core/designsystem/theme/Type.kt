package uz.alien.dictup.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import uz.alien.dictup.R

object AppFonts {
    /**
     * Ilovaning asosiy shrifti (eski layoutlarda `@font/golos`). Fayl variable (`wght` 400..900), lekin
     * eski `TextView` `textStyle="bold"` ni sun'iy qalinlashtirish bilan chizgan (glif kengliklari
     * o'lchab tekshirildi). Shuning uchun bu yerda ham bitta shrift va sun'iy qalinlik.
     */
    val Golos = FontFamily(Font(R.font.golos))
}

/**
 * Eski `TextView` bilan bir xil o'lchov: shrift ichki bo'shlig'i (includeFontPadding) yoqilgan,
 * qo'shimcha qator balandligi va harf oralig'i yo'q. Shunda matn bloklari balandligi eskisiday chiqadi.
 * Shrift berilmasa, eski ilovadagidek tizim shrifti ishlatiladi.
 */
/** Eski layoutlarda `textSize` berilmagan matnlar o'lchami (o'lchab tekshirilgan). */
val DEFAULT_TEXT_SIZE = 14.sp

internal val BaseTextStyle = TextStyle(
    fontSize = DEFAULT_TEXT_SIZE,
    letterSpacing = TextUnit.Unspecified,
    lineHeight = TextUnit.Unspecified,
    platformStyle = PlatformTextStyle(includeFontPadding = true),
)

/**
 * Ilovadagi matn uslublari shu orqali yaratiladi: [BaseTextStyle] (TextView o'lchovlari) ustiga.
 * `TextStyle(...)` to'g'ridan-to'g'ri ishlatilmaydi: u `includeFontPadding` ni o'chirib qo'yadi va
 * matn balandligi eski ilovadagidan farq qiladi.
 */
fun AppTextStyle(
    fontSize: TextUnit,
    color: Color = Color.Unspecified,
    fontFamily: FontFamily? = null,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign = TextAlign.Unspecified,
    letterSpacing: TextUnit = TextUnit.Unspecified,
): TextStyle = BaseTextStyle.copy(
    fontSize = fontSize,
    color = color,
    fontFamily = fontFamily,
    fontWeight = fontWeight,
    textAlign = textAlign,
    letterSpacing = letterSpacing,
)

/** Material komponentlari uchun: hamma uslub [BaseTextStyle] asosida, faqat o'lchami Material'niki. */
internal val AppTypography: Typography = Typography().let { m3 ->
    fun TextStyle.neutral() = BaseTextStyle.copy(fontSize = fontSize, fontWeight = fontWeight)
    Typography(
        displayLarge = m3.displayLarge.neutral(),
        displayMedium = m3.displayMedium.neutral(),
        displaySmall = m3.displaySmall.neutral(),
        headlineLarge = m3.headlineLarge.neutral(),
        headlineMedium = m3.headlineMedium.neutral(),
        headlineSmall = m3.headlineSmall.neutral(),
        titleLarge = m3.titleLarge.neutral(),
        titleMedium = m3.titleMedium.neutral(),
        titleSmall = m3.titleSmall.neutral(),
        bodyLarge = m3.bodyLarge.neutral(),
        bodyMedium = m3.bodyMedium.neutral(),
        bodySmall = m3.bodySmall.neutral(),
        labelLarge = m3.labelLarge.neutral(),
        labelMedium = m3.labelMedium.neutral(),
        labelSmall = m3.labelSmall.neutral(),
    )
}
