package uz.alien.dictup.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

class CourseAndMasteryTest {

    @Test
    fun wordIdRangesMatchOldApp() {
        assertEquals(1600, Course.BEGINNER.wordCount)
        assertEquals(3600, Course.ESSENTIAL.wordCount)
        assertEquals(5200, Course.totalWordCount)
        assertEquals(1, Course.BEGINNER.firstWordId)
        assertEquals(1601, Course.ESSENTIAL.firstWordId)
    }

    @Test
    fun unitRefValidatesBounds() {
        assertNotNull(UnitRef.of(0, 3, 19))
        assertNull(UnitRef.of(0, 4, 0))
        assertNull(UnitRef.of(0, 0, 20))
        assertNotNull(UnitRef.of(1, 5, 29))
        assertNull(UnitRef.of(1, 6, 0))
        assertNull(UnitRef.of(2, 0, 0))
        assertNull(UnitRef.of(0, -1, 0))
    }

    @Test
    fun masteryLevelIsClamped() {
        assertEquals(0, Mastery.level(0, 3))
        assertEquals(2, Mastery.level(3, 1))
        assertEquals(5, Mastery.level(9, 0))
    }

    @Test
    fun percentMatchesOldAlgorithm() {
        val random = Random(42)
        repeat(500) {
            val scores = List(random.nextInt(1, 80)) { random.nextInt(0, 10) to random.nextInt(0, 10) }
            val points = scores.sumOf { (c, i) -> Mastery.level(c, i) }
            assertEquals(oldPercent(scores), Mastery.percent(points, scores.size))
        }
        assertEquals(0, Mastery.percent(0, 0))
    }

    /** android-old: GetScoreOfBeginnerUseCase bilan aynan bir xil hisob. */
    private fun oldPercent(scores: List<Pair<Int, Int>>): Int {
        var progress = 0f
        scores.forEach { (c, i) -> if (c - i > 0) progress += min(c - i, 5) }
        progress = progress / scores.size / 5 * 100
        return progress.roundToInt()
    }

    @Test
    fun missingContentMarkers() {
        assertEquals(true, "null_of_uz(0)_t".isMissingContent())
        assertEquals(true, "".isMissingContent())
        assertEquals(true, null.isMissingContent())
        assertEquals(false, "about".isMissingContent())
    }
}
