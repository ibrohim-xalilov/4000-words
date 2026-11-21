package uz.alien.dictup.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import uz.alien.dictup.core.model.WordEntry
import kotlin.random.Random

class QuizGeneratorTest {

    private fun word(id: Int, correct: Int = 0, incorrect: Int = 0) = WordEntry(
        id = id, word = "w$id", transcription = "", type = "", definition = "", sentence = "",
        nativeWord = "n$id", nativeDefinition = "", nativeSentence = "",
        correctCount = correct, incorrectCount = incorrect,
    )

    @Test
    fun picksLeastMasteredWords() {
        val pool = (1..40).map { word(it, correct = if (it <= 10) 0 else 5) }
        val questions = QuizGenerator.generate(pool, questionCount = 10, random = Random(1))
        assertEquals((1..10).toSet(), questions.map { it.wordId }.toSet())
    }

    @Test
    fun everyQuestionHasDistinctOptionsIncludingAnswer() {
        val pool = (1..40).map { word(it) }
        val questions = QuizGenerator.generate(pool, questionCount = 20, random = Random(7))
        assertEquals(20, questions.size)
        assertEquals(20, questions.map { it.wordId }.distinct().size)
        questions.forEach { q ->
            assertEquals(QuizGenerator.DEFAULT_OPTION_COUNT, q.optionIds.size)
            assertEquals(q.optionIds.size, q.optionIds.distinct().size)
            assertTrue(q.wordId in q.optionIds)
            assertTrue(q.optionIds.all { id -> pool.any { it.id == id } })
        }
    }

    @Test
    fun smallPoolLimitsQuestionsAndOptions() {
        val pool = (1..3).map { word(it) }
        val questions = QuizGenerator.generate(pool, questionCount = 10, random = Random(3))
        assertEquals(3, questions.size)
        questions.forEach { assertEquals(3, it.optionIds.size) }
    }

    @Test
    fun emptyPoolGivesNoQuestions() {
        assertTrue(QuizGenerator.generate(emptyList(), questionCount = 5).isEmpty())
    }
}
