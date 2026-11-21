package uz.alien.dictup.core.database.legacy

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteException
import androidx.room.withTransaction
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import uz.alien.dictup.core.common.AppLog
import uz.alien.dictup.core.common.IoDispatcher
import uz.alien.dictup.core.database.AppDatabase
import uz.alien.dictup.core.datastore.SyncPreferences
import javax.inject.Inject

/**
 * Juda eski ilova versiyasining bazasidan (`app_db`, `word_table`) progressni bir marta ko'chiradi.
 *
 * Qoida (eski ilovadagidek): natija ID = eski ID + [LEGACY_ID_OFFSET];
 * `level > 0` bo'lsa to'g'ri javoblar = level, `level < 0` bo'lsa xatolar = -level.
 *
 * Baza Room orqali emas, to'g'ridan-to'g'ri o'qiladi: eski sxema farq qilsa ham yiqilmaydi va
 * fayl yo'q bo'lsa bo'sh baza yaratilmaydi. Ko'chirilgach eski fayl o'chiriladi.
 */
class LegacyProgressImporter @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: AppDatabase,
    private val preferences: SyncPreferences,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {

    suspend fun importIfNeeded() {
        val file = context.getDatabasePath(LEGACY_DATABASE_NAME)
        if (preferences.isLegacyDatabaseImported()) {
            // Oldingi versiyalar ko'chirgandan keyin bo'sh faylni qoldirgan
            if (file.exists()) context.deleteDatabase(LEGACY_DATABASE_NAME)
            return
        }

        if (file.exists()) {
            val levels = readLevels(file.path)
            if (levels != null) {
                apply(levels)
                context.deleteDatabase(LEGACY_DATABASE_NAME)
            }
        }
        // O'qib bo'lmasa ham belgilanadi: har ochilishda qayta urinib, ilovani sekinlashtirmasin
        preferences.setLegacyDatabaseImported()
    }

    private suspend fun apply(levels: List<LegacyLevel>) {
        val scoreDao = database.scoreDao()
        database.withTransaction {
            levels.forEach { (legacyId, level) ->
                val wordId = legacyId + LEGACY_ID_OFFSET
                when {
                    level > 0 -> scoreDao.setCorrectCount(wordId, level)
                    level < 0 -> scoreDao.setIncorrectCount(wordId, -level)
                }
            }
        }
    }

    /** @return null, agar baza o'qilmasa */
    private suspend fun readLevels(path: String): List<LegacyLevel>? = withContext(ioDispatcher) {
        try {
            SQLiteDatabase.openDatabase(path, null, SQLiteDatabase.OPEN_READONLY).use { db ->
                db.rawQuery("SELECT id, level FROM word_table", null).use { cursor ->
                    buildList {
                        while (cursor.moveToNext()) add(LegacyLevel(cursor.getInt(0), cursor.getInt(1)))
                    }
                }
            }
        } catch (e: SQLiteException) {
            AppLog.w(TAG, e) { "Eski bazani o'qib bo'lmadi" }
            null
        }
    }

    private data class LegacyLevel(val legacyId: Int, val level: Int)

    companion object {
        const val LEGACY_DATABASE_NAME = "app_db"
        const val LEGACY_ID_OFFSET = 1601
        private const val TAG = "LegacyImport"
    }
}
