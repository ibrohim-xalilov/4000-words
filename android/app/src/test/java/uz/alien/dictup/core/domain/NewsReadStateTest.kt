package uz.alien.dictup.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import uz.alien.dictup.core.model.News
import uz.alien.dictup.core.model.PollResult

class NewsReadStateTest {

    private fun news(date: Long) = News(id = "n$date", text = "t", date = date)

    @Test
    fun `fresh install marks only the newest post unread`() {
        assertEquals(20L, NewsReadState.initialLastSeen(listOf(news(10), news(20), news(30))))
        assertEquals(9L, NewsReadState.initialLastSeen(listOf(news(10))))
        assertNull(NewsReadState.initialLastSeen(emptyList()))
    }

    @Test
    fun `unread count and first unread`() {
        val list = listOf(news(10), news(20), news(30))
        assertEquals(2, NewsReadState.unreadCount(list, lastSeen = 10))
        assertEquals("n20", NewsReadState.firstUnread(list, lastSeen = 10)?.id)
        assertNull(NewsReadState.firstUnread(list, lastSeen = 30))
    }

    @Test
    fun `poll fractions`() {
        val result = PollResult(myVote = 0, counts = listOf(3, 1, 0))
        assertEquals(4L, result.total)
        assertEquals(0.75f, result.fraction(0))
        assertEquals(0f, result.fraction(2))
        assertEquals(0f, result.fraction(5))
        assertEquals(0f, PollResult(null, listOf(0, 0)).fraction(0))
    }
}
