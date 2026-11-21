package uz.alien.dictup.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import uz.alien.dictup.core.database.entity.NativeWordEntity
import uz.alien.dictup.core.database.entity.WordEntity

private const val UNIT_WORDS_QUERY = """
    SELECT w.id, w.word, w.transcription, w.type, w.definition, w.sentence,
           COALESCE(n.word, '') AS nativeWord,
           COALESCE(n.definition, '') AS nativeDefinition,
           COALESCE(n.sentence, '') AS nativeSentence,
           COALESCE(s.correctCount, 0) AS correctCount,
           COALESCE(s.incorrectCount, 0) AS incorrectCount
    FROM words w
    LEFT JOIN native_words n ON n.id = w.id
    LEFT JOIN scores s ON s.id = w.id
    WHERE w.collectionId = :collectionId AND w.partId = :partId AND w.unitId = :unitId
    ORDER BY w.id
        """

@Dao
interface WordDao {

    @Upsert
    suspend fun upsertWords(words: List<WordEntity>)

    @Upsert
    suspend fun upsertNativeWords(words: List<NativeWordEntity>)

    /** So'z, tarjimasi va natijasi bitta so'rovda, ID bo'yicha bog'langan (indeks bo'yicha emas). */
    @Query(UNIT_WORDS_QUERY)
    fun observeUnitWords(collectionId: Int, partId: Int, unitId: Int): Flow<List<WordEntryRow>>

    @Query(UNIT_WORDS_QUERY)
    suspend fun getUnitWords(collectionId: Int, partId: Int, unitId: Int): List<WordEntryRow>

    /** Server sinxroni serverda yo'q maydonlarni saqlab qolishi uchun. */
    @Query("SELECT id, transcription, type FROM native_words")
    suspend fun getNativeWordExtras(): List<NativeWordExtras>

}

data class WordEntryRow(
    val id: Int,
    val word: String,
    val transcription: String,
    val type: String,
    val definition: String,
    val sentence: String,
    val nativeWord: String,
    val nativeDefinition: String,
    val nativeSentence: String,
    val correctCount: Int,
    val incorrectCount: Int,
)

data class NativeWordExtras(
    val id: Int,
    val transcription: String,
    val type: String,
)
