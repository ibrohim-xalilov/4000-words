package uz.alien.dictup.feature.news

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.em
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NewsMarkdownTest {

    private val style = NewsMarkdown.Style(link = Color.Green, quote = Color.Gray)

    private fun render(markdown: String): AnnotatedString = NewsMarkdown.toAnnotatedString(markdown, style)

    private fun AnnotatedString.styledText(predicate: (androidx.compose.ui.text.SpanStyle) -> Boolean): List<String> =
        spanStyles.filter { predicate(it.item) }.map { text.substring(it.start, it.end) }

    private fun AnnotatedString.links(): List<Pair<String, String>> =
        getLinkAnnotations(0, length).map { range ->
            text.substring(range.start, range.end) to (range.item as LinkAnnotation.Url).url
        }

    @Test
    fun `every line break is kept like in Telegram`() {
        assertEquals("one\ntwo", render("one\ntwo").text)
    }

    @Test
    fun `paragraph gap is a half-height empty line`() {
        val result = render("one\n\n\ntwo")
        assertEquals("one\n\ntwo", result.text)
        val gap = result.spanStyles.single { it.item.fontSize == 0.45.em }
        assertEquals(4, gap.start)
        assertEquals(5, gap.end)
    }

    @Test
    fun `bold italic strike and code`() {
        val result = render("**b** *i* _u_ ~~s~~ `c`")
        assertEquals("b i u s c", result.text)
        assertEquals(listOf("b"), result.styledText { it.fontWeight == FontWeight.Bold })
        assertEquals(listOf("i", "u"), result.styledText { it.fontStyle == FontStyle.Italic })
        assertEquals(listOf("s"), result.styledText { it.textDecoration == TextDecoration.LineThrough })
        assertEquals(listOf("c"), result.styledText { it.fontFamily != null })
    }

    @Test
    fun `nested emphasis`() {
        val result = render("**bold *both***")
        assertEquals("bold both", result.text)
        assertEquals(listOf("both"), result.styledText { it.fontStyle == FontStyle.Italic })
    }

    @Test
    fun `unclosed markers and snake_case stay as text`() {
        assertEquals("2 * 3 = 6 and snake_case_name", render("2 * 3 = 6 and snake_case_name").text)
        assertEquals("**not closed", render("**not closed").text)
    }

    @Test
    fun `escaped markers are literal`() {
        assertEquals("*star* and _under_", render("""\*star\* and \_under\_""").text)
    }

    @Test
    fun `markdown links autolinks and bare urls`() {
        val result = render("[Kanal](https://t.me/dictup), <https://4000.uz> va https://example.com/a.")
        assertEquals("Kanal, https://4000.uz va https://example.com/a.", result.text)
        assertEquals(
            listOf(
                "Kanal" to "https://t.me/dictup",
                "https://4000.uz" to "https://4000.uz",
                "https://example.com/a" to "https://example.com/a",
            ),
            result.links(),
        )
    }

    @Test
    fun `lists get bullets and keep numbers`() {
        assertEquals("•  one\n•  two\n1. first", render("- one\n* two\n1. first").text)
    }

    @Test
    fun `headings are bold and larger`() {
        val result = render("## Yangilik\nmatn")
        assertEquals("Yangilik\nmatn", result.text)
        val heading = result.spanStyles.single { it.item.fontWeight == FontWeight.Bold }
        assertEquals(1.5.em, heading.item.fontSize)
        assertEquals("Yangilik", result.text.substring(heading.start, heading.end))
    }

    @Test
    fun `quote marker is removed`() {
        val result = render("> iqtibos")
        assertEquals("iqtibos", result.text)
        assertTrue(result.spanStyles.any { it.item.color == Color.Gray })
    }

    @Test
    fun `code fence keeps blank lines inside one block`() {
        val result = render("```\na\n\nb\n```")
        assertEquals("a\n\nb", result.text)
        assertTrue(result.spanStyles.none { it.item.fontSize == 0.45.em })
    }
}
