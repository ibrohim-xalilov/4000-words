package uz.alien.dictup.feature.lesson

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import uz.alien.dictup.core.model.isMissingContent

/** So'z kartochkasidagi matnlarni tayyorlash (eski `WordFragment` qoidalari). */
object WordFormat {

    /** `/əˈbaʊt/` -> `[əˈbaʊt]`; yo'q bo'lsa bo'sh. */
    fun transcription(value: String): String {
        if (value.isMissingContent()) return ""
        if (value.startsWith("/")) {
            val end = value.indexOf('/', 1)
            if (end != -1) return "[${value.substring(1, end)}]"
        }
        return "[$value]"
    }

    fun type(value: String): String = if (value.isMissingContent()) "" else "($value)"

    /** Misol boshidagi `→` belgisi olib tashlanadi. */
    fun sentence(value: String): String = value.removePrefix("→ ").removePrefix("→")

    /** Birinchi mavjud qiymat (inglizcha, so'ng o'zbekcha); ikkalasi ham yo'q bo'lsa null. */
    fun firstAvailable(english: String, native: String): String? = when {
        !english.isMissingContent() -> english
        !native.isMissingContent() -> native
        else -> null
    }

    /** Gapdagi o'rganilayotgan so'z va uning shakllari (trick -> tricks) qalin. */
    fun highlight(sentence: String, word: String): AnnotatedString = buildAnnotatedString {
        append(sentence)
        if (word.isBlank()) return@buildAnnotatedString
        Regex("""\b${Regex.escape(word)}\w*""", RegexOption.IGNORE_CASE).findAll(sentence).forEach {
            addStyle(SpanStyle(fontWeight = FontWeight.Bold), it.range.first, it.range.last + 1)
        }
    }
}
