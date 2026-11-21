package uz.alien.dictup.core.domain

import uz.alien.dictup.core.model.Answer

/**
 * Test ballini hisoblash qoidasi (test va natija ekrani shundan foydalanadi):
 *  - savolga birinchi urinishda to'g'ri javob +1;
 *  - har bir noto'g'ri urinish −1;
 *  - xatodan keyin topilgan to'g'ri javob 0.
 * Ball hech qachon 0 dan pastga tushmaydi.
 */
data class QuizScore(
    val points: Int,
    val questionCount: Int,
    val firstTryCorrect: Int,
    val wrongAttempts: Int,
) {
    val percent: Float
        get() = if (questionCount == 0) 0f else (points * 100f / questionCount).coerceIn(0f, 100f)

    /** Natija yulduzlari (0–3): 90%+ 3, 60%+ 2, 30%+ 1. */
    val stars: Int
        get() = when {
            percent >= 90f -> 3
            percent >= 60f -> 2
            percent >= 30f -> 1
            else -> 0
        }

    companion object {
        fun apply(points: Int, delta: Int): Int = (points + delta).coerceAtLeast(0)

        /** Bitta urinish uchun ball. [hadWrongBefore]: shu savolda oldin xato qilinganmi. */
        fun delta(isCorrect: Boolean, hadWrongBefore: Boolean): Int = when {
            !isCorrect -> -1
            hadWrongBefore -> 0
            else -> 1
        }

        /** Urinishlar ketma-ketligidan (savollar tartibida) yakuniy natija. */
        fun from(attempts: List<Answer>): QuizScore {
            var points = 0
            var questions = 0
            var firstTry = 0
            var wrong = 0
            var hadWrong = false
            attempts.forEach {
                points = apply(points, delta(it.isCorrect, hadWrong))
                if (it.isCorrect) {
                    questions++
                    if (!hadWrong) firstTry++
                    hadWrong = false
                } else {
                    wrong++
                    hadWrong = true
                }
            }
            return QuizScore(points, questions, firstTry, wrong)
        }
    }
}
