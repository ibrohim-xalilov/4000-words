package uz.alien.dictup.feature.lesson

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import uz.alien.dictup.core.model.Course
import uz.alien.dictup.core.model.UnitRef

class NextUnitTest {

    private fun unit(course: Course, part: Int, unit: Int) = UnitRef.of(course, part, unit)!!

    @Test
    fun nextUnitWithinPart() {
        assertEquals(unit(Course.BEGINNER, 0, 1), LessonViewModel.nextUnitOf(unit(Course.BEGINNER, 0, 0)))
    }

    @Test
    fun lastUnitOfPartMovesToNextPart() {
        assertEquals(unit(Course.ESSENTIAL, 3, 0), LessonViewModel.nextUnitOf(unit(Course.ESSENTIAL, 2, 29)))
    }

    @Test
    fun lastUnitOfCourseHasNoNext() {
        assertNull(LessonViewModel.nextUnitOf(unit(Course.BEGINNER, 3, 19)))
        assertNull(LessonViewModel.nextUnitOf(unit(Course.ESSENTIAL, 5, 29)))
    }
}
