package uz.alien.dictup.core.data.sync

import androidx.room.withTransaction
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import uz.alien.dictup.core.common.DefaultDispatcher
import uz.alien.dictup.core.database.AppDatabase
import uz.alien.dictup.core.datastore.SyncPreferences
import uz.alien.dictup.core.network.DistParser
import uz.alien.dictup.core.network.DistRemoteDataSource
import javax.inject.Inject

/**
 * Serverdagi `dist/v1` dan so'z va hikoyalar tuzatishlarini oladi: faqat hash'i o'zgargan qismlar.
 *
 * Har bir qism bitta tranzaksiyada yoziladi va hash faqat muvaffaqiyatdan keyin saqlanadi:
 * yarim yo'lda uzilsa, keyingi sinxronda o'sha qism qaytadan qo'llanadi.
 */
class DistSynchronizer @Inject constructor(
    private val remote: DistRemoteDataSource,
    private val database: AppDatabase,
    private val preferences: SyncPreferences,
    @DefaultDispatcher private val defaultDispatcher: CoroutineDispatcher,
) {

    /** @return qo'llangan qismlar soni */
    suspend fun sync(): Int {
        val manifest = remote.manifest()
        val hashes = preferences.distPartHashes().toMutableMap()
        val changed = manifest.parts.filter {
            it.kind == "data" && it.path != DistRemoteDataSource.COMMON_PATH && hashes[it.path] != it.sha256
        }
        if (changed.isEmpty()) return 0

        val schema = remote.schema()
        // common (turlar, kurslar, boblar) har bir bobni joylashtirish uchun kerak
        val commonPart = manifest.parts.first { it.path == DistRemoteDataSource.COMMON_PATH }
        val common = parse(remote.partText(commonPart), schema)

        val wordDao = database.wordDao()
        val storyDao = database.storyDao()
        for (part in changed) {
            val tables = parse(remote.partText(part), schema)
            val existingNative = wordDao.getNativeWordExtras().associateBy { it.id }
            val chapter = withContext(defaultDispatcher) {
                DistChapterMapper.map(common, tables, existingNative)
            }
            database.withTransaction {
                if (chapter.words.isNotEmpty()) wordDao.upsertWords(chapter.words)
                if (chapter.nativeWords.isNotEmpty()) wordDao.upsertNativeWords(chapter.nativeWords)
                chapter.storiesByUnit.forEach { (path, stories) ->
                    storyDao.replaceUnitStories(path.collection, path.part, path.unit, stories)
                }
            }
            hashes[part.path] = part.sha256
            hashes[commonPart.path] = commonPart.sha256
            preferences.setDistPartHashes(hashes)
        }
        return changed.size
    }

    private suspend fun parse(text: String, schema: Map<String, List<String>>) =
        withContext(defaultDispatcher) { DistParser.parse(text, schema) }
}
