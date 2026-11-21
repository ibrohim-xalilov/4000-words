package uz.alien.dictup.core.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import uz.alien.dictup.core.database.dao.StoryDao
import uz.alien.dictup.core.database.dao.WordDao
import uz.alien.dictup.core.database.dao.WordEntryRow
import uz.alien.dictup.core.model.Story
import uz.alien.dictup.core.model.UnitRef
import uz.alien.dictup.core.model.WordEntry
import uz.alien.dictup.core.model.isMissingContent
import javax.inject.Inject

/** Darslar mazmuni: so'zlar (tarjima va natija bilan) va hikoyalar. */
interface CourseRepository {

    /** Unit so'zlari. Natijalar o'zgarsa (testdan keyin) qayta chiqadi. */
    fun observeUnitWords(unit: UnitRef): Flow<List<WordEntry>>

    /** Bir nechta unit so'zlari (test uchun), unitlar tartibida. */
    suspend fun getWords(units: List<UnitRef>): List<WordEntry>

    /** Unitning haqiqiy hikoyalari (bo'sh belgili yozuvlarsiz), ID tartibida. */
    suspend fun getUnitStories(unit: UnitRef): List<Story>
}

class OfflineCourseRepository @Inject constructor(
    private val wordDao: WordDao,
    private val storyDao: StoryDao,
) : CourseRepository {

    override fun observeUnitWords(unit: UnitRef): Flow<List<WordEntry>> =
        wordDao.observeUnitWords(unit.course.id, unit.part, unit.unit).map { rows -> rows.map { it.toModel() } }

    override suspend fun getWords(units: List<UnitRef>): List<WordEntry> =
        units.distinct().flatMap { unit ->
            wordDao.getUnitWords(unit.course.id, unit.part, unit.unit).map { it.toModel() }
        }

    override suspend fun getUnitStories(unit: UnitRef): List<Story> =
        storyDao.getUnitStories(unit.course.id, unit.part, unit.unit)
            .filterNot { it.title.isMissingContent() }
            .map { Story(id = it.id, title = it.title, content = it.content) }
}

private fun WordEntryRow.toModel() = WordEntry(
    id = id,
    word = word,
    transcription = transcription,
    type = type,
    definition = definition,
    sentence = sentence,
    nativeWord = nativeWord,
    nativeDefinition = nativeDefinition,
    nativeSentence = nativeSentence,
    correctCount = correctCount,
    incorrectCount = incorrectCount,
)
