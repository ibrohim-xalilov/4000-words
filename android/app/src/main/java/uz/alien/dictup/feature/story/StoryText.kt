package uz.alien.dictup.feature.story

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.LinkInteractionListener
import androidx.compose.ui.text.ParagraphStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.sp

/**
 * Chizishga tayyor hikoya.
 * @param sentences o'qish rejimi uchun gaplar (TTS shularni o'qiydi)
 * @param sentenceRanges har bir gapning [text] dagi o'rni
 */
data class StoryDocument(
    val text: AnnotatedString,
    val sentences: List<String>,
    val sentenceRanges: List<IntRange>,
)

/**
 * Hikoya matni. Ma'lumotda markdown deyarli yo'q (oddiy paragraflar, kamdan-kam `*kursiv*`),
 * shuning uchun alohida kutubxona o'rniga shu kichik formatlovchi ishlatiladi.
 */
object StoryText {

    /** Eskisidagidek har paragraf boshida chekinish. */
    private const val INDENT = "    "

    private val ITALIC = Regex("""(?<!\*)\*(?!\*)([^*\n]+?)\*(?!\*)""")
    private val SENTENCE_END = Regex("""(?<=[.!?])\s+""")

    /** `<br>` olib tashlanadi, bo'sh qatorlar bo'yicha paragraflarga bo'linadi. */
    fun paragraphs(content: String): List<String> =
        content.replace("<br>", " ")
            .split(Regex("""\n\s*\n"""))
            .map { it.trim().replace(Regex("""\s*\n\s*"""), " ") }
            .filter { it.isNotEmpty() }

    /** Paragraf gaplarga (eskisidagi qoida: `.`, `!`, `?` dan keyin); harfsiz bo'laklar tashlanadi. */
    fun sentences(paragraph: String): List<String> =
        paragraph.split(SENTENCE_END)
            .map { it.trim().replace(Regex("""\s+"""), " ") }
            .filter { part -> part.any { it.isLetterOrDigit() } }

    /**
     * Sarlavha (o'rtada, qalin) va paragraflar. Dars so'zlari (butun so'z, katta-kichik harfsiz)
     * bosiladigan: [onWordClick] so'z indeksini va matndagi o'rnini oladi.
     */
    fun build(
        title: String,
        content: String,
        words: List<String>,
        highlightColor: Color,
        onWordClick: (wordIndex: Int, start: Int, end: Int) -> Unit,
    ): StoryDocument {
        val plainParagraphs = paragraphs(content)
        val text = buildAnnotatedString {
            withStyle(ParagraphStyle(textAlign = TextAlign.Center)) {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold, fontSize = TITLE_SIZE)) { append(title) }
            }
            // Sarlavha va matn orasida eskisidagidek ikki qatorlik bo'shliq
            append("\n\n")
            val bodyStart = length
            plainParagraphs.forEachIndexed { index, paragraph ->
                if (index > 0) append("\n\n")
                append(INDENT)
                appendWithItalic(paragraph)
            }
            val body = toAnnotatedString().text.substring(bodyStart)

            val linkStyle = TextLinkStyles(
                SpanStyle(color = highlightColor, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Default),
            )
            words.forEachIndexed { wordIndex, word ->
                if (word.isBlank()) return@forEachIndexed
                Regex("""\b${Regex.escape(word)}\b""", RegexOption.IGNORE_CASE).findAll(body).forEach { match ->
                    val start = bodyStart + match.range.first
                    val end = bodyStart + match.range.last + 1
                    addLink(
                        LinkAnnotation.Clickable(
                            tag = "word:$wordIndex",
                            styles = linkStyle,
                            linkInteractionListener = LinkInteractionListener { onWordClick(wordIndex, start, end) },
                        ),
                        start,
                        end,
                    )
                }
            }
        }

        // Gaplar ko'rinadigan matndan olinadi (kursiv belgilarisiz), so'ng ketma-ket qidiriladi
        val sentences = mutableListOf<String>()
        val ranges = mutableListOf<IntRange>()
        var cursor = text.text.indexOf(INDENT).coerceAtLeast(0)
        plainParagraphs.forEach { paragraph ->
            sentences(ITALIC.replace(paragraph, "$1")).forEach { sentence ->
                val start = text.text.indexOf(sentence, cursor)
                if (start >= 0) {
                    sentences += sentence
                    ranges += start until start + sentence.length
                    cursor = start + sentence.length
                }
            }
        }
        return StoryDocument(text, sentences, ranges)
    }

    private fun AnnotatedString.Builder.appendWithItalic(text: String) {
        var last = 0
        ITALIC.findAll(text).forEach { match ->
            append(text, last, match.range.first)
            withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(match.groupValues[1]) }
            last = match.range.last + 1
        }
        append(text, last, text.length)
    }

    /** Eskisida markdown `###` sarlavha (skrinshotdan o'lchangan). */
    private val TITLE_SIZE = 18.sp
}
