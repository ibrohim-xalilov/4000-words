package uz.alien.dictup.core.domain

import uz.alien.dictup.core.model.News

/**
 * "O'qilgan" chegarasi qoidalari. Chegara: oxirgi ko'rilgan yangilik vaqti, undan keyingilari o'qilmagan.
 */
object NewsReadState {

    /**
     * Chegara hali yo'q (yangi o'rnatish) bo'lsa: butun arxiv "o'qilmagan" bo'lib chiqmasin,
     * faqat eng oxirgi xabar yangi hisoblanadi.
     *
     * @param sorted eskidan yangiga tartiblangan
     * @return yangi chegara yoki ro'yxat bo'sh bo'lsa null
     */
    fun initialLastSeen(sorted: List<News>): Long? = when {
        sorted.isEmpty() -> null
        sorted.size >= 2 -> sorted[sorted.size - 2].date
        else -> sorted.last().date - 1
    }

    fun unreadCount(news: List<News>, lastSeen: Long): Int = news.count { it.date > lastSeen }

    /** Ekran ochilgan paytdagi chegara bo'yicha birinchi o'qilmagan ("Yangi xabarlar" belgisi). */
    fun firstUnread(sorted: List<News>, lastSeen: Long): News? = sorted.firstOrNull { it.date > lastSeen }
}
