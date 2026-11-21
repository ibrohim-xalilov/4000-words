package uz.alien.dictup.feature.news

import java.util.Calendar
import java.util.TimeZone

/** O'zbekcha sana va vaqt: "Bugun", "Kecha", "11-noyabr", "2025-yil 3-mart", "14:05". */
object NewsDates {

    private val months = arrayOf(
        "yanvar", "fevral", "mart", "aprel", "may", "iyun",
        "iyul", "avgust", "sentabr", "oktabr", "noyabr", "dekabr",
    )

    fun day(millis: Long, now: Long = System.currentTimeMillis(), zone: TimeZone = TimeZone.getDefault()): String {
        val date = calendar(millis, zone)
        val today = calendar(now, zone)
        when {
            sameDay(date, today) -> return "Bugun"
            sameDay(date, calendar(now, zone).apply { add(Calendar.DAY_OF_YEAR, -1) }) -> return "Kecha"
        }
        val base = "${date.get(Calendar.DAY_OF_MONTH)}-${months[date.get(Calendar.MONTH)]}"
        return if (date.get(Calendar.YEAR) == today.get(Calendar.YEAR)) base else "${date.get(Calendar.YEAR)}-yil $base"
    }

    fun time(millis: Long, zone: TimeZone = TimeZone.getDefault()): String {
        val c = calendar(millis, zone)
        return "%02d:%02d".format(c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE))
    }

    fun sameDay(a: Long, b: Long, zone: TimeZone = TimeZone.getDefault()): Boolean =
        sameDay(calendar(a, zone), calendar(b, zone))

    private fun sameDay(a: Calendar, b: Calendar): Boolean =
        a.get(Calendar.YEAR) == b.get(Calendar.YEAR) && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)

    private fun calendar(millis: Long, zone: TimeZone): Calendar =
        Calendar.getInstance(zone).apply { timeInMillis = millis }
}
