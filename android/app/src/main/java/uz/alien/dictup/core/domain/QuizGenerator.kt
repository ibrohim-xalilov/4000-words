package uz.alien.dictup.core.domain

import uz.alien.dictup.core.model.QuizQuestion
import uz.alien.dictup.core.model.WordEntry
import kotlin.random.Random

/**
 * Test savollarini tuzadi (eski ilova qoidasi):
 *  - eng kam o'zlashtirilgan so'zlar tanlanadi (`correct - incorrect` bo'yicha; tenglar orasida tasodifiy);
 *  - tanlanganlar aralashtiriladi;
 *  - har savolga shu unitlardan tasodifiy noto'g'ri variantlar qo'shiladi;
 *  - savol yo'nalishi (o'zbekcha yoki inglizcha) har savolda tasodifiy.
 */
object QuizGenerator {

    const val DEFAULT_OPTION_COUNT = 7

    fun generate(
        pool: List<WordEntry>,
        questionCount: Int,
        optionCount: Int = DEFAULT_OPTION_COUNT,
        random: Random = Random.Default,
    ): List<QuizQuestion> {
        require(questionCount >= 0) { "questionCount < 0" }
        require(optionCount >= 1) { "optionCount < 1" }
        val words = pool.distinctBy { it.id }

        val selected = words
            .shuffled(random)
            .sortedBy { it.score } // barqaror saralash: tenglar tasodifiy tartibda qoladi
            .take(questionCount)
            .shuffled(random)

        return selected.map { target ->
            val wrong = words
                .filter { it.id != target.id }
                .shuffled(random)
                .take(optionCount - 1)
                .map { it.id }
            QuizQuestion(
                wordId = target.id,
                optionIds = (wrong + target.id).shuffled(random),
                askInNative = random.nextBoolean(),
            )
        }
    }
}
