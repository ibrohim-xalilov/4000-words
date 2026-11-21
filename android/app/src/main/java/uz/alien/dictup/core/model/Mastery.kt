package uz.alien.dictup.core.model

import kotlin.math.roundToInt

/**
 * So'zni o'zlashtirish darajasi: `correct - incorrect`, 0..[MAX_LEVEL] oralig'ida.
 * To'plam, bo'lim va unit foizlari shu darajalarning o'rtachasi.
 */
object Mastery {
    const val MAX_LEVEL = 5

    fun level(correctCount: Int, incorrectCount: Int): Int =
        (correctCount - incorrectCount).coerceIn(0, MAX_LEVEL)

    /**
     * @param points so'zlar darajalari yig'indisi
     * @param words so'zlar soni
     * @return 0..100. Hisob eski ilovadagidek Float bilan (yaxlitlash bir xil chiqishi uchun).
     */
    fun percent(points: Int, words: Int): Int {
        if (words <= 0) return 0
        return (points.toFloat() / words / MAX_LEVEL * 100).roundToInt()
    }
}
