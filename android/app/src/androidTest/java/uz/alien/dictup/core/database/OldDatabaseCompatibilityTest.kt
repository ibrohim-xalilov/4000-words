package uz.alien.dictup.core.database

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import android.database.sqlite.SQLiteDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import uz.alien.dictup.core.model.Answer

/**
 * Eski ilova (v5.3.0) yaratgan bazani yangi ilova ochishi: aynan eski CREATE so'rovlari va
 * eski identity hash bilan yozilgan fayl Room tomonidan qabul qilinadi va progress saqlanadi.
 */
@RunWith(AndroidJUnit4::class)
class OldDatabaseCompatibilityTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val name = "old_app_compat_test.db"

    @Before
    fun createOldAppDatabase() {
        context.deleteDatabase(name)
        val file = context.getDatabasePath(name).also { it.parentFile?.mkdirs() }
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            OLD_CREATE_STATEMENTS.forEach(db::execSQL)
            db.execSQL("INSERT INTO room_master_table (id, identity_hash) VALUES (42, '$OLD_IDENTITY_HASH')")
            db.execSQL("INSERT INTO native_words VALUES (1, 'haqida', '', '', '', '', 0, 0, 0, 'uz')")
            db.execSQL("INSERT INTO native_words VALUES (2, 'qila olmoq', '', '', '', '', 0, 0, 0, 'uz')")
            db.execSQL("INSERT INTO scores VALUES (1, 0, 0, 0, 1, 7, 2)")
            db.version = 1
        }
    }

    @After
    fun cleanUp() {
        context.deleteDatabase(name)
    }

    @Test
    fun roomOpensOldDatabaseAndKeepsProgress() = runTest {
        val database = Room.databaseBuilder(context, AppDatabase::class.java, name).build()
        try {
            val scoreDao = database.scoreDao()
            scoreDao.createMissingScores() // mavjud natijaga tegmasligi kerak
            scoreDao.recordAnswers(listOf(Answer(1, true), Answer(2, false), Answer(2, false)))

            val rows = database.query("SELECT id, correctCount, incorrectCount FROM scores ORDER BY id", null).use {
                buildList { while (it.moveToNext()) add(Triple(it.getInt(0), it.getInt(1), it.getInt(2))) }
            }
            assertEquals(listOf(Triple(1, 8, 2), Triple(2, 0, 2)), rows)

            // Bo'lim foizi: so'z 1 darajasi min(8-2, 5) = 5, so'z 2 darajasi 0 => 5 / 2 / 5 = 50%
            val part = scoreDao.observePartProgress(0).first().single()
            assertEquals(5, part.points)
            assertEquals(2, part.words)
        } finally {
            database.close()
        }
    }

    private companion object {
        const val OLD_IDENTITY_HASH = "87ff9022dfc86c1203d8112deb1fc752"

        /** android-old: AppDatabase_Impl dan aynan ko'chirilgan. */
        val OLD_CREATE_STATEMENTS = listOf(
            "CREATE TABLE IF NOT EXISTS `words` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `word` TEXT NOT NULL, `transcription` TEXT NOT NULL, `type` TEXT NOT NULL, `definition` TEXT NOT NULL, `sentence` TEXT NOT NULL, `collectionId` INTEGER NOT NULL, `partId` INTEGER NOT NULL, `unitId` INTEGER NOT NULL)",
            "CREATE TABLE IF NOT EXISTS `stories` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `content` TEXT NOT NULL, `collectionId` INTEGER NOT NULL, `partId` INTEGER NOT NULL, `unitId` INTEGER NOT NULL)",
            "CREATE TABLE IF NOT EXISTS `native_words` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `word` TEXT NOT NULL, `transcription` TEXT NOT NULL, `type` TEXT NOT NULL, `definition` TEXT NOT NULL, `sentence` TEXT NOT NULL, `collectionId` INTEGER NOT NULL, `partId` INTEGER NOT NULL, `unitId` INTEGER NOT NULL, `nativeLanguage` TEXT NOT NULL)",
            "CREATE TABLE IF NOT EXISTS `native_stories` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `content` TEXT NOT NULL, `collectionId` INTEGER NOT NULL, `partId` INTEGER NOT NULL, `unitId` INTEGER NOT NULL, `nativeLanguage` TEXT NOT NULL)",
            "CREATE TABLE IF NOT EXISTS `scores` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `collectionId` INTEGER NOT NULL, `partId` INTEGER NOT NULL, `unitId` INTEGER NOT NULL, `nativeWordId` INTEGER NOT NULL, `correctCount` INTEGER NOT NULL, `incorrectCount` INTEGER NOT NULL)",
            "CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)",
        )
    }
}
