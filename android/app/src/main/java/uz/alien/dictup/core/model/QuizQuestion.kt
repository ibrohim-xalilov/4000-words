package uz.alien.dictup.core.model

/**
 * @param wordId so'ralayotgan so'z
 * @param optionIds variantlar (so'z ID'lari), [wordId] ham ichida
 * @param askInNative true bo'lsa savol o'zbekcha, variantlar inglizcha (aks holda teskari)
 */
data class QuizQuestion(
    val wordId: Int,
    val optionIds: List<Int>,
    val askInNative: Boolean,
)
