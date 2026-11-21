package uz.alien.dictup.core.ads

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class AdQuotaStateTest {

    private val today = 2026325
    private val tomorrow = 2026326

    @Test
    fun `three ads per day, then blocked until the next day`() {
        var state = AdQuotaState()
        repeat(3) {
            assertTrue(state.canShow(today))
            state = state.afterShown(today)
        }
        assertEquals(3, state.shownToday(today))
        assertFalse(state.canShow(today))
        assertEquals(0, state.shownToday(tomorrow))
        assertTrue(state.canShow(tomorrow))
        assertEquals(1, state.afterShown(tomorrow).shownToday(tomorrow))
    }

    @Test
    fun `unlocked items last only for the day`() {
        val state = AdQuotaState().afterUnlock("0:1:2:Title", today).afterUnlock("0:1:3:Other", today)
        assertTrue(state.isUnlocked("0:1:2:Title", today))
        assertTrue(state.isUnlocked("0:1:3:Other", today))
        assertFalse(state.isUnlocked("0:1:2:Title", tomorrow))
        val next = state.afterUnlock("x", tomorrow)
        assertEquals(setOf("x"), next.unlocked)
    }

    @Test
    fun `corrupted count is clamped`() {
        assertEquals(3, AdQuotaState(day = today, count = 99).shownToday(today))
        assertEquals(0, AdQuotaState(day = today, count = -5).shownToday(today))
    }

    @Test
    fun `day number matches the old format`() {
        val calendar = Calendar.getInstance().apply {
            clear()
            set(2026, Calendar.FEBRUARY, 1)
        }
        assertEquals(2026032, AdQuotaState.dayOf(calendar))
    }
}
