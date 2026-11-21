package uz.alien.dictup.core.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import uz.alien.dictup.core.database.dao.ProgressRow
import uz.alien.dictup.core.database.dao.ScoreDao
import uz.alien.dictup.core.model.Answer
import uz.alien.dictup.core.model.Course
import uz.alien.dictup.core.model.Mastery
import javax.inject.Inject

/** Foydalanuvchi progressi (foizlar 0..100). Natijalar o'zgarsa Flow'lar avtomatik yangilanadi. */
interface ProgressRepository {

    /** Har bir bo'lim foizi; ro'yxat uzunligi = [Course.partCount]. */
    fun observePartProgress(course: Course): Flow<List<Int>>

    /** Bo'limdagi har bir unit foizi; ro'yxat uzunligi = [Course.unitsPerPart]. */
    fun observeUnitProgress(course: Course, part: Int): Flow<List<Int>>

    /** Test javoblarini saqlaydi: har javob shu so'zga +1 to'g'ri yoki +1 xato. */
    suspend fun recordAnswers(answers: List<Answer>)
}

class OfflineProgressRepository @Inject constructor(
    private val scoreDao: ScoreDao,
) : ProgressRepository {

    override fun observePartProgress(course: Course): Flow<List<Int>> =
        scoreDao.observePartProgress(course.id)
            .map { it.toPercents(course.partCount) }
            .distinctUntilChanged()

    override fun observeUnitProgress(course: Course, part: Int): Flow<List<Int>> =
        scoreDao.observeUnitProgress(course.id, part)
            .map { it.toPercents(course.unitsPerPart) }
            .distinctUntilChanged()

    override suspend fun recordAnswers(answers: List<Answer>) {
        if (answers.isNotEmpty()) scoreDao.recordAnswers(answers)
    }
}

/** Guruh raqami bo'yicha joylashtiradi; ma'lumoti yo'q guruh 0%. */
internal fun List<ProgressRow>.toPercents(size: Int): List<Int> {
    val byGroup = associateBy { it.groupId }
    return List(size) { index -> byGroup[index]?.let { Mastery.percent(it.points, it.words) } ?: 0 }
}
