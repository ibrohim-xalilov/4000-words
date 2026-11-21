package uz.alien.dictup.core.ads

import java.util.Calendar

/**
 * Bitta reklama turining kunlik hisobi: kuniga ko'pi bilan [DAILY_LIMIT] marta. Kun almashganda hisob 0 dan.
 * Reklama evaziga ochilgan narsalar (masalan, hikoyalar) shu kun oxirigacha ochiq qoladi.
 *
 * @param day hisob yozilgan kun ([dayOf] ko'rinishida)
 * @param unlockedDay [unlocked] yozilgan kun
 */
data class AdQuotaState(
    val day: Int = 0,
    val count: Int = 0,
    val unlockedDay: Int = 0,
    val unlocked: Set<String> = emptySet(),
) {
    fun shownToday(today: Int): Int = if (day != today) 0 else count.coerceIn(0, DAILY_LIMIT)

    fun canShow(today: Int): Boolean = shownToday(today) < DAILY_LIMIT

    /** Reklama to'liq ko'rsatildi. */
    fun afterShown(today: Int): AdQuotaState = copy(day = today, count = shownToday(today) + 1)

    fun isUnlocked(item: String, today: Int): Boolean = unlockedDay == today && item in unlocked

    fun afterUnlock(item: String, today: Int): AdQuotaState =
        copy(unlockedDay = today, unlocked = (if (unlockedDay == today) unlocked else emptySet()) + item)

    companion object {
        const val DAILY_LIMIT = 3

        /** Eskisidagi kun raqami: `yil * 1000 + yil ichidagi kun`. */
        fun dayOf(calendar: Calendar): Int =
            calendar.get(Calendar.YEAR) * 1000 + calendar.get(Calendar.DAY_OF_YEAR)
    }
}
