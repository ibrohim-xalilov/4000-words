package uz.alien.dictup.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import uz.alien.dictup.core.model.Course

class NextLessonTest {

    private fun progress(beginner: Int, essential: Int) = mapOf(
        Course.BEGINNER to List(4) { beginner },
        Course.ESSENTIAL to List(6) { essential },
    )

    @Test
    fun staysInLastCourseWhileIncomplete() {
        assertEquals(
            NextLessonTarget.Part(Course.ESSENTIAL, 4),
            NextLesson.resolve(lastCourseId = 1, lastPart = 4, partProgress = progress(50, 50)),
        )
    }

    @Test
    fun switchesCourseWhenLastIsComplete() {
        assertEquals(
            NextLessonTarget.Part(Course.ESSENTIAL, 2),
            NextLesson.resolve(lastCourseId = 0, lastPart = 2, partProgress = progress(100, 10)),
        )
    }

    @Test
    fun beginnerPartOutOfRangeFallsBackToZero() {
        // Eskisida: Beginner va oxirgi bo'lim > 3 bo'lsa 0
        assertEquals(
            NextLessonTarget.Part(Course.BEGINNER, 0),
            NextLesson.resolve(lastCourseId = 1, lastPart = 5, partProgress = progress(30, 100)),
        )
    }

    @Test
    fun allCompleted() {
        assertEquals(NextLessonTarget.AllCompleted, NextLesson.resolve(0, 0, progress(100, 100)))
    }

    @Test
    fun firstIncompleteUnitSearchesCurrentThenLaterThenEarlierParts() {
        val done = List(3) { 100 }
        assertEquals(1 to 2, NextLesson.firstIncompleteUnit(1, listOf(listOf(0, 0, 0), listOf(100, 100, 40), done)))
        assertEquals(2 to 0, NextLesson.firstIncompleteUnit(1, listOf(listOf(0, 0, 0), done, listOf(10, 0, 0))))
        assertEquals(0 to 1, NextLesson.firstIncompleteUnit(2, listOf(listOf(100, 99, 0), done, done)))
        assertEquals(null, NextLesson.firstIncompleteUnit(0, listOf(done, done)))
    }
}
