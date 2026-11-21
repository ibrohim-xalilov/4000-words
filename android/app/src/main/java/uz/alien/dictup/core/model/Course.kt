package uz.alien.dictup.core.model

/**
 * Ilovadagi ikki to'plam va ularning tuzilishi. Barcha "sehrli sonlar" (bo'lim/unit soni,
 * so'z ID oralig'i) faqat shu yerda.
 *
 * So'z ID sxemasi eski ilova bilan bir xil va o'zgarmaydi: `words`, `native_words` va
 * `scores` jadvallarida bitta so'z bitta ID'ga ega (serverdagi `word_type_id`).
 */
enum class Course(
    val id: Int,
    val partCount: Int,
    val unitsPerPart: Int,
) {
    BEGINNER(id = 0, partCount = 4, unitsPerPart = 20),
    ESSENTIAL(id = 1, partCount = 6, unitsPerPart = 30);

    val wordCount: Int get() = partCount * unitsPerPart * WORDS_PER_UNIT

    /** Shu to'plamdagi birinchi so'z ID'si (Beginner 1..1600, Essential 1601..5200). */
    val firstWordId: Int
        get() = 1 + entries.takeWhile { it != this }.sumOf { it.wordCount }

    fun isValidPart(part: Int): Boolean = part in 0 until partCount

    fun isValidUnit(unit: Int): Boolean = unit in 0 until unitsPerPart

    companion object {
        const val WORDS_PER_UNIT = 20
        const val STORIES_PER_UNIT = 3

        val totalWordCount: Int get() = entries.sumOf { it.wordCount }

        fun fromId(id: Int): Course? = entries.firstOrNull { it.id == id }
    }
}
