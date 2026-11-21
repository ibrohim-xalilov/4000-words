package uz.alien.dictup.feature.story

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.LinkAnnotation
import org.junit.Assert.assertEquals
import org.junit.Test

class StoryTextTest {

    @Test
    fun splitsParagraphsAndDropsLineBreakTags() {
        assertEquals(
            listOf("A cruel lion.", "Second line joined here.", "Third."),
            StoryText.paragraphs("A cruel lion.\n\nSecond line\njoined here.<br>\n\n\n  Third.  "),
        )
    }

    @Test
    fun marksWholeWordsCaseInsensitivelyInBodyOnly() {
        val text = StoryText.build(
            title = "Cruel story",
            content = "A cruel lion. Cruelty is not cruel.",
            words = listOf("cruel"),
            highlightColor = Color.Green,
            onWordClick = { _, _, _ -> },
        )
        val links = text.getLinkAnnotations(0, text.length)
        // Sarlavhadagi "Cruel" va "Cruelty" belgilanmaydi
        assertEquals(2, links.size)
        links.forEach { assertEquals("cruel", text.text.substring(it.start, it.end).lowercase()) }
        assertEquals("word:0", (links.first().item as LinkAnnotation.Clickable).tag)
    }

    @Test
    fun rendersSingleAsteriskAsItalicWithoutMarkers() {
        val text = StoryText.build("T", "He *really* agreed.", emptyList(), Color.Green) { _, _, _ -> }
        assertEquals("T\n\n    He really agreed.", text.text)
    }
}
