package uz.alien.dictup.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow
import uz.alien.dictup.core.model.Answer

@Dao
interface ScoreDao {

    /**
     * Har bir so'z uchun natija qatori yaratadi (agar yo'q bo'lsa). Mavjud progressga tegmaydi.
     * ID va manzil `native_words` dan olinadi (eski ilova ham shunday qilgan).
     */
    @Query(
        """
        INSERT OR IGNORE INTO scores (id, collectionId, partId, unitId, nativeWordId, correctCount, incorrectCount)
        SELECT id, collectionId, partId, unitId, id, 0, 0 FROM native_words
        """
    )
    suspend fun createMissingScores()

    @Query("UPDATE scores SET correctCount = correctCount + 1 WHERE id = :wordId")
    suspend fun incrementCorrect(wordId: Int)

    @Query("UPDATE scores SET incorrectCount = incorrectCount + 1 WHERE id = :wordId")
    suspend fun incrementIncorrect(wordId: Int)

    /** Test javoblari: atomik, bitta tranzaksiyada. */
    @Transaction
    suspend fun recordAnswers(answers: List<Answer>) {
        answers.forEach { if (it.isCorrect) incrementCorrect(it.wordId) else incrementIncorrect(it.wordId) }
    }

    @Query("UPDATE scores SET correctCount = :count WHERE id = :wordId")
    suspend fun setCorrectCount(wordId: Int, count: Int)

    @Query("UPDATE scores SET incorrectCount = :count WHERE id = :wordId")
    suspend fun setIncorrectCount(wordId: Int, count: Int)

    @Query(
        """
        SELECT partId AS groupId,
               SUM(MIN(MAX(correctCount - incorrectCount, 0), 5)) AS points,
               COUNT(*) AS words
        FROM scores
        WHERE collectionId = :collectionId
        GROUP BY partId
        ORDER BY partId
        """
    )
    fun observePartProgress(collectionId: Int): Flow<List<ProgressRow>>

    @Query(
        """
        SELECT unitId AS groupId,
               SUM(MIN(MAX(correctCount - incorrectCount, 0), 5)) AS points,
               COUNT(*) AS words
        FROM scores
        WHERE collectionId = :collectionId AND partId = :partId
        GROUP BY unitId
        ORDER BY unitId
        """
    )
    fun observeUnitProgress(collectionId: Int, partId: Int): Flow<List<ProgressRow>>
}

/**
 * Guruh (bo'lim yoki unit) bo'yicha o'zlashtirish darajalari yig'indisi (har so'z 0..5,
 * qarang: Mastery.MAX_LEVEL) va so'zlar soni.
 */
data class ProgressRow(
    val groupId: Int,
    val points: Int,
    val words: Int,
)
