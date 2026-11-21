package uz.alien.dictup.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DeepLinkTest {

    private fun parse(url: String): DeepLink? {
        val scheme = url.substringBefore("://")
        val rest = url.substringAfter("://")
        val host = rest.substringBefore('/').substringBefore('?')
        val path = rest.removePrefix(host).substringBefore('?')
        val query = rest.substringAfter('?', "").split('&').filter { '=' in it }
            .associate { it.substringBefore('=') to it.substringAfter('=') }
        return DeepLink.parse(scheme, host, path, url) { query[it] }
    }

    @Test
    fun lessonWithValidParameters() {
        assertEquals(DeepLink.Lesson(1, 5, 29, 2), parse("https://4000.uz/lesson?c=1&p=5&u=29&sn=2"))
        assertEquals(DeepLink.Lesson(0, 3, 19, 0), parse("app://4000.uz/lesson?c=0&p=3&u=19"))
    }

    @Test
    fun lessonFallbacksMatchOldApp() {
        // Noto'g'ri to'plam -> Beginner
        assertEquals(DeepLink.Lesson(0, 1, 2, 0), parse("https://4000.uz/lesson?c=7&p=1&u=2"))
        // Noto'g'ri hikoya raqami -> 0
        assertEquals(DeepLink.Lesson(0, 1, 2, 0), parse("https://4000.uz/lesson?c=0&p=1&u=2&sn=9"))
        // To'plam yo'q, yoki bo'lim/unit chegaradan tashqarida -> e'tiborsiz
        assertNull(parse("https://4000.uz/lesson?p=1&u=2"))
        assertNull(parse("https://4000.uz/lesson?c=0&p=4&u=2"))
        assertNull(parse("https://4000.uz/lesson?c=0&p=1&u=20"))
        assertEquals(DeepLink.Lesson(1, 1, 29, 0), parse("https://4000.uz/lesson?c=1&p=1&u=29"))
    }

    @Test
    fun simplePaths() {
        assertEquals(DeepLink.NextLesson, parse("https://4000.uz/next"))
        assertEquals(DeepLink.Test, parse("http://4000.uz/test"))
        assertEquals(DeepLink.Settings, parse("https://4000.uz/settings?anything=1"))
        assertEquals(DeepLink.Share, parse("https://4000.uz/share"))
        assertEquals(DeepLink.Rate, parse("https://4000.uz/rate"))
        assertEquals(DeepLink.About, parse("https://4000.uz/about"))
        assertEquals(DeepLink.Donate("https://4000.uz/donate/x"), parse("https://4000.uz/donate/x"))
    }

    @Test
    fun removedAndForeignLinksAreIgnored() {
        assertNull(parse("https://4000.uz/statistics"))
        assertNull(parse("https://4000.uz/more_apps"))
        assertNull(parse("https://4000.uz/"))
        assertNull(parse("https://example.com/lesson?c=0&p=0&u=0"))
        assertNull(parse("ftp://4000.uz/test"))
    }
}
