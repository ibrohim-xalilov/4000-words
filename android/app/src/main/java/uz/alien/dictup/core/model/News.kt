package uz.alien.dictup.core.model

/**
 * Yangilik / e'lon (Firestore: `news/{id}`). Telegram kanal xabari kabi ko'rinadi.
 *
 * @param text Markdown matn (bo'sh bo'lishi mumkin: faqat rasm yoki so'rovnoma)
 * @param date e'lon vaqti (millisekund)
 * @param image rasm havolasi
 * @param telegram Telegram'dagi xuddi shu post havolasi ("Izoh qoldirish" tugmasi uchun)
 */
data class News(
    val id: String,
    val text: String,
    val date: Long,
    val image: String? = null,
    val telegram: String? = null,
    val poll: NewsPoll? = null,
)

data class NewsPoll(
    val question: String,
    val options: List<String>,
    val closed: Boolean,
)

/**
 * So'rovnoma holati: o'z ovozi va har variant bo'yicha ovozlar soni.
 * Ovoz berilmaguncha (yoki so'rovnoma yopilmaguncha) [counts] bo'sh: natija ko'rsatilmaydi.
 */
data class PollResult(val myVote: Int?, val counts: List<Long>) {
    val total: Long get() = counts.sum()

    fun fraction(option: Int): Float {
        val total = total
        return if (total == 0L) 0f else counts.getOrElse(option) { 0L }.toFloat() / total
    }

    companion object {
        val NotVoted = PollResult(myVote = null, counts = emptyList())
    }
}
