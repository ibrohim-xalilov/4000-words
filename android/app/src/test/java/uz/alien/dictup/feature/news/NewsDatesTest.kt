package uz.alien.dictup.feature.news

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class NewsDatesTest {

    private val zone = TimeZone.getTimeZone("Asia/Tashkent")

    private fun at(year: Int, month: Int, day: Int, hour: Int = 12, minute: Int = 0): Long =
        Calendar.getInstance(zone).apply {
            clear()
            set(year, month - 1, day, hour, minute)
        }.timeInMillis

    @Test
    fun `today and yesterday`() {
        val now = at(2026, 11, 21, 18)
        assertEquals("Bugun", NewsDates.day(at(2026, 11, 21, 0, 5), now, zone))
        assertEquals("Kecha", NewsDates.day(at(2026, 11, 20, 23, 59), now, zone))
    }

    @Test
    fun `yesterday across a year boundary`() {
        assertEquals("Kecha", NewsDates.day(at(2025, 12, 31), at(2026, 1, 1), zone))
    }

    @Test
    fun `same year shows day and month, other years add the year`() {
        val now = at(2026, 11, 21)
        assertEquals("11-noyabr", NewsDates.day(at(2026, 11, 11), now, zone))
        assertEquals("2025-yil 3-mart", NewsDates.day(at(2025, 3, 3), now, zone))
    }

    @Test
    fun `time is zero padded`() {
        assertEquals("09:05", NewsDates.time(at(2026, 1, 2, 9, 5), zone))
    }

    @Test
    fun `same day check`() {
        assertTrue(NewsDates.sameDay(at(2026, 5, 1, 0, 1), at(2026, 5, 1, 23, 59), zone))
        assertFalse(NewsDates.sameDay(at(2026, 5, 1, 23, 59), at(2026, 5, 2, 0, 1), zone))
    }
}
