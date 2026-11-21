package uz.alien.dictup.core.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import uz.alien.dictup.core.data.repository.OfflineCourseRepository
import uz.alien.dictup.core.data.repository.OfflineProgressRepository
import uz.alien.dictup.core.data.seed.AssetSeeder
import uz.alien.dictup.core.database.AppDatabase
import uz.alien.dictup.core.database.legacy.LegacyProgressImporter
import uz.alien.dictup.core.datastore.SyncPreferences
import uz.alien.dictup.core.datastore.createPreferencesDataStore
import uz.alien.dictup.core.model.Answer
import uz.alien.dictup.core.model.Course
import uz.alien.dictup.core.model.UnitRef
import java.util.UUID

/** Seed -> natija qatorlari -> eski bazadan ko'chirish -> repository'lar, haqiqiy asset'lar bilan. */
@RunWith(AndroidJUnit4::class)
class ContentPipelineTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val storeName = "test_${UUID.randomUUID()}"
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private lateinit var database: AppDatabase
    private lateinit var dataStore: DataStore<Preferences>
    private lateinit var preferences: SyncPreferences
    private lateinit var seeder: AssetSeeder

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        dataStore = createPreferencesDataStore(context, scope, fileName = storeName, legacySharedPrefsName = "${storeName}_prefs")
        preferences = SyncPreferences(dataStore)
        seeder = AssetSeeder(context.assets, Json { ignoreUnknownKeys = true }, database, preferences, Dispatchers.Default)
        context.deleteDatabase(LegacyProgressImporter.LEGACY_DATABASE_NAME)
    }

    @After
    fun tearDown() {
        database.close()
        scope.cancel()
        context.preferencesDataStoreFile(storeName).delete()
        context.deleteSharedPreferences("${storeName}_prefs")
        context.deleteDatabase(LegacyProgressImporter.LEGACY_DATABASE_NAME)
    }

    private fun count(table: String) =
        database.query("SELECT COUNT(*) FROM $table", null).use { it.moveToFirst(); it.getInt(0) }

    @Test
    fun seedsAllContentOnceAndCreatesScores() = runTest {
        assertTrue(seeder.seedIfNeeded())
        assertFalse(seeder.seedIfNeeded())
        database.scoreDao().createMissingScores()

        assertEquals(Course.totalWordCount, count("words"))
        assertEquals(Course.totalWordCount, count("native_words"))
        assertEquals(Course.totalWordCount, count("scores"))
        assertEquals(540, count("stories"))

        val unit = UnitRef.of(Course.BEGINNER, 0, 0)!!
        val words = OfflineCourseRepository(database.wordDao(), database.storyDao()).observeUnitWords(unit).first()
        assertEquals(20, words.size)
        assertEquals(1, words.first().id)
        assertEquals("about", words.first().word)
        assertEquals("haqida", words.first().nativeWord)

        val essential = OfflineCourseRepository(database.wordDao(), database.storyDao())
            .getWords(listOf(UnitRef.of(Course.ESSENTIAL, 0, 0)!!))
        assertEquals(1601, essential.first().id)
    }

    @Test
    fun reseedFixesSwappedNativeFieldsWithoutTouchingScores() = runTest {
        // Eski ilova holati: o'zbekcha so'zlar 1.0 versiyada, transkripsiya va tur almashgan
        seeder.seedIfNeeded()
        database.scoreDao().createMissingScores()
        database.openHelper.writableDatabase.execSQL(
            "UPDATE native_words SET transcription = type, type = 'null_of_uz(0)_t' WHERE id = 1"
        )
        database.openHelper.writableDatabase.execSQL("UPDATE scores SET correctCount = 4 WHERE id = 1")
        preferences.setSeedVersion("local_native_word_version_en_beginner", 1.0)

        assertTrue(seeder.seedIfNeeded())

        val (transcription, type) = database.query("SELECT transcription, type FROM native_words WHERE id = 1", null)
            .use { it.moveToFirst(); it.getString(0) to it.getString(1) }
        assertEquals("null_of_uz(0)_t", transcription)
        assertEquals("predlog", type)
        val correct = database.query("SELECT correctCount FROM scores WHERE id = 1", null)
            .use { it.moveToFirst(); it.getInt(0) }
        assertEquals(4, correct)
    }

    @Test
    fun importsLegacyProgressOnceAndDeletesOldFile() = runTest {
        seeder.seedIfNeeded()
        database.scoreDao().createMissingScores()

        val legacyFile = context.getDatabasePath(LegacyProgressImporter.LEGACY_DATABASE_NAME)
        legacyFile.parentFile?.mkdirs()
        SQLiteDatabase.openOrCreateDatabase(legacyFile, null).use { db ->
            db.execSQL("CREATE TABLE word_table (id INTEGER NOT NULL, english TEXT NOT NULL, uzbek TEXT NOT NULL, transcript TEXT NOT NULL, type TEXT NOT NULL, describe TEXT NOT NULL, sample TEXT NOT NULL, level INTEGER NOT NULL, PRIMARY KEY(id))")
            db.execSQL("INSERT INTO word_table VALUES (0, 'a', 'b', '', '', '', '', 3)")
            db.execSQL("INSERT INTO word_table VALUES (1, 'a', 'b', '', '', '', '', -2)")
            db.execSQL("INSERT INTO word_table VALUES (2, 'a', 'b', '', '', '', '', 0)")
        }

        val importer = LegacyProgressImporter(context, database, preferences, Dispatchers.IO)
        importer.importIfNeeded()

        fun score(id: Int) = database.query("SELECT correctCount, incorrectCount FROM scores WHERE id = $id", null)
            .use { it.moveToFirst(); it.getInt(0) to it.getInt(1) }
        assertEquals(3 to 0, score(1601))
        assertEquals(0 to 2, score(1602))
        assertEquals(0 to 0, score(1603))
        assertFalse(legacyFile.exists())
        assertTrue(preferences.isLegacyDatabaseImported())
    }

    @Test
    fun missingLegacyDatabaseIsNotCreated() = runTest {
        LegacyProgressImporter(context, database, preferences, Dispatchers.IO).importIfNeeded()
        assertFalse(context.getDatabasePath(LegacyProgressImporter.LEGACY_DATABASE_NAME).exists())
        assertTrue(preferences.isLegacyDatabaseImported())
    }

    @Test
    fun progressFollowsRecordedAnswers() = runTest {
        seeder.seedIfNeeded()
        database.scoreDao().createMissingScores()
        val progress = OfflineProgressRepository(database.scoreDao())

        assertEquals(List(4) { 0 }, progress.observePartProgress(Course.BEGINNER).first())

        // Birinchi unitning 20 so'ziga 5 tadan to'g'ri javob => unit 100%, bo'lim 1/20 = 5%
        progress.recordAnswers((1..20).flatMap { id -> List(5) { Answer(id, true) } })
        assertEquals(listOf(5, 0, 0, 0), progress.observePartProgress(Course.BEGINNER).first())
        val units = progress.observeUnitProgress(Course.BEGINNER, 0).first()
        assertEquals(20, units.size)
        assertEquals(100, units[0])
        assertEquals(0, units[1])
    }
}
