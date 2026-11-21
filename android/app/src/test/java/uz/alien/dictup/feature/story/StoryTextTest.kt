package uz.alien.dictup.feature.story

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.LinkAnnotation
import org.junit.Assert.assertEquals
import org.junit.Test

class StoryTextTest {

    private fun build(title: String, content: String, words: List<String> = emptyList()) =
        StoryText.build(title, content, words, Color.Green) { _, _, _ -> }

    @Test
    fun splitsParagraphsAndDropsLineBreakTags() {
        assertEquals(
            listOf("A cruel lion.", "Second line joined here.", "Third."),
            StoryText.paragraphs("A cruel lion.\n\nSecond line\njoined here.<br>\n\n\n  Third.  "),
        )
    }

    @Test
    fun marksWholeWordsCaseInsensitivelyInBodyOnly() {
        val doc = build("Cruel story", "A cruel lion. Cruelty is not cruel.", listOf("cruel"))
        val links = doc.text.getLinkAnnotations(0, doc.text.length)
        // Sarlavhadagi "Cruel" va "Cruelty" belgilanmaydi
        assertEquals(2, links.size)
        links.forEach { assertEquals("cruel", doc.text.text.substring(it.start, it.end).lowercase()) }
        assertEquals("word:0", (links.first().item as LinkAnnotation.Clickable).tag)
    }

    @Test
    fun rendersSingleAsteriskAsItalicWithoutMarkers() {
        assertEquals("T\n\n    He really agreed.", build("T", "He *really* agreed.").text.text)
    }

    @Test
    fun sentencesFollowOldSplittingAndPointIntoText() {
        val doc = build("T", "One day. Two days! Is it?\n\nNew *bold* line... — ok.\n\n...")
        assertEquals(listOf("One day.", "Two days!", "Is it?", "New bold line...", "— ok."), doc.sentences)
        doc.sentences.forEachIndexed { i, sentence ->
            assertEquals(sentence, doc.text.text.substring(doc.sentenceRanges[i].first, doc.sentenceRanges[i].last + 1))
        }
    }
}
