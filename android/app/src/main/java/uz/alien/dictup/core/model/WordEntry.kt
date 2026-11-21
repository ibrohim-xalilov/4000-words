package uz.alien.dictup.core.model

/** Dars va test uchun so'z: inglizcha ma'lumot, o'zbekcha tarjima va foydalanuvchi natijasi. */
data class WordEntry(
    val id: Int,
    val word: String,
    val transcription: String,
    val type: String,
    val definition: String,
    val sentence: String,
    val nativeWord: String,
    val nativeDefinition: String,
    val nativeSentence: String,
    val correctCount: Int,
    val incorrectCount: Int,
) {
    /** Xom ball (eski ilovadagi kabi chegaralanmagan). */
    val score: Int get() = correctCount - incorrectCount

    val masteryLevel: Int get() = Mastery.level(correctCount, incorrectCount)
}
