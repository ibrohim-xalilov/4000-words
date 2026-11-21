package uz.alien.dictup.core.data.news

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import uz.alien.dictup.core.model.News
import uz.alien.dictup.core.model.NewsPoll

class NewsDocumentParserTest {

    @Test
    fun `full document`() {
        val news = NewsDocumentParser.parse(
            id = "a1",
            data = mapOf(
                "text" to "Salom",
                "image" to "https://img",
                "telegram" to "https://t.me/dictup/5",
                "poll" to mapOf("question" to "Q?", "options" to listOf("A", "B"), "closed" to true),
            ),
            date = 1000L,
        )
        assertEquals(
            News("a1", "Salom", 1000L, "https://img", "https://t.me/dictup/5", NewsPoll("Q?", listOf("A", "B"), closed = true)),
            news,
        )
    }

    @Test
    fun `deleted, dateless and empty documents are skipped`() {
        assertNull(NewsDocumentParser.parse("x", mapOf("text" to "t", "deleted" to true), 1L))
        assertNull(NewsDocumentParser.parse("x", mapOf("text" to "t"), null))
        assertNull(NewsDocumentParser.parse("x", mapOf("text" to "  ", "image" to ""), 1L))
    }

    @Test
    fun `poll with fewer than two options is ignored, blank links are null`() {
        val news = NewsDocumentParser.parse(
            "x",
            mapOf("text" to "t", "telegram" to " ", "poll" to mapOf("options" to listOf("only"))),
            1L,
        )
        assertEquals(News("x", "t", 1L), news)
    }

    @Test
    fun `image-only and poll-only posts are shown`() {
        assertEquals("i", NewsDocumentParser.parse("x", mapOf("image" to "i"), 1L)?.image)
        val poll = NewsDocumentParser.parse("x", mapOf("poll" to mapOf("options" to listOf(1, 2))), 1L)?.poll
        assertEquals(NewsPoll("", listOf("1", "2"), closed = false), poll)
    }
}
