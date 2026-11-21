package uz.alien.dictup.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import uz.alien.dictup.core.model.Answer

class QuizScoreTest {

    private fun right(id: Int) = Answer(id, true)
    private fun wrong(id: Int) = Answer(id, false)

    @Test
    fun firstTryCorrectAddsAndRetryAfterWrongIsZero() {
        // 1: birinchi urinishda; 2: bitta xato, so'ng to'g'ri; 3: birinchi urinishda
        val score = QuizScore.from(listOf(right(1), wrong(2), right(2), right(3)))
        assertEquals(QuizScore(points = 1, questionCount = 3, firstTryCorrect = 2, wrongAttempts = 1), score)
    }

    @Test
    fun pointsNeverGoBelowZero() {
        val score = QuizScore.from(listOf(wrong(1), wrong(1), wrong(1), right(1), right(2)))
        assertEquals(1, score.points)
        assertEquals(3, score.wrongAttempts)
    }

    @Test
    fun starsByPercent() {
        assertEquals(3, QuizScore(9, 10, 9, 0).stars)
        assertEquals(2, QuizScore(6, 10, 6, 0).stars)
        assertEquals(1, QuizScore(3, 10, 3, 0).stars)
        assertEquals(0, QuizScore(2, 10, 2, 0).stars)
        assertEquals(0f, QuizScore(0, 0, 0, 0).percent)
    }
}
