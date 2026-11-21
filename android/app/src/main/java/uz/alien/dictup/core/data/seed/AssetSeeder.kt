package uz.alien.dictup.core.data.seed

import android.content.res.AssetManager
import androidx.room.withTransaction
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import uz.alien.dictup.core.common.DefaultDispatcher
import uz.alien.dictup.core.database.AppDatabase
import uz.alien.dictup.core.database.entity.NativeWordEntity
import uz.alien.dictup.core.database.entity.StoryEntity
import uz.alien.dictup.core.database.entity.WordEntity
import uz.alien.dictup.core.datastore.SyncPreferences
import uz.alien.dictup.core.model.Course
import javax.inject.Inject

/**
 * Bazani ilova ichidagi JSON'lar bilan to'ldiradi. Har bir to'plam o'z versiyasi bilan:
 * saqlangan versiya [Dataset.version] dan kichik bo'lsa, to'plam qaytadan yoziladi
 * (bitta tranzaksiyada). Natijalar (`scores`) jadvaliga tegilmaydi.
 */
class AssetSeeder @Inject constructor(
    private val assets: AssetManager,
    private val json: Json,
    private val database: AppDatabase,
    private val preferences: SyncPreferences,
    @DefaultDispatcher private val defaultDispatcher: CoroutineDispatcher,
) {

    enum class Kind { WORDS, NATIVE_WORDS, STORIES }

    /**
     * @param versionKey DataStore kaliti (eski ilova bilan bir xil nom)
     * @param version shu ma'lumotning joriy versiyasi. Oshirilsa, mavjud foydalanuvchilarda qayta yoziladi.
     * @param firstId to'plamdagi birinchi yozuv ID'si
     */
    data class Dataset(
        val file: String,
        val kind: Kind,
        val course: Course,
        val versionKey: String,
        val version: Double,
        val firstId: Int,
    )

    /** @return hech bo'lmaganda bitta to'plam qayta yozilgan bo'lsa true */
    suspend fun seedIfNeeded(): Boolean {
        var reseeded = false
        for (dataset in DATASETS) {
            if (preferences.seedVersion(dataset.versionKey) >= dataset.version) continue
            seed(dataset)
            preferences.setSeedVersion(dataset.versionKey, dataset.version)
            reseeded = true
        }
        return reseeded
    }

    private suspend fun seed(dataset: Dataset) {
        val text = withContext(defaultDispatcher) {
            assets.open(dataset.file).bufferedReader(Charsets.UTF_8).use { it.readText() }
        }
        val wordDao = database.wordDao()
        val storyDao = database.storyDao()
        when (dataset.kind) {
            Kind.WORDS -> {
                val rows = withContext(defaultDispatcher) { toWords(dataset, text) }
                database.withTransaction { wordDao.upsertWords(rows) }
            }
            Kind.NATIVE_WORDS -> {
                val rows = withContext(defaultDispatcher) { toNativeWords(dataset, text) }
                database.withTransaction { wordDao.upsertNativeWords(rows) }
            }
            Kind.STORIES -> {
                val rows = withContext(defaultDispatcher) { toStories(dataset, text) }
                database.withTransaction { storyDao.upsertStories(rows) }
            }
        }
    }

    private fun toWords(dataset: Dataset, text: String) =
        AssetContent.parseWords(json, text, dataset.course).mapIndexed { index, (part, unit, w) ->
            WordEntity(
                id = dataset.firstId + index,
                word = w.w,
                transcription = w.t,
                type = w.tp,
                definition = w.d,
                sentence = w.s,
                collectionId = dataset.course.id,
                partId = part,
                unitId = unit,
            )
        }

    private fun toNativeWords(dataset: Dataset, text: String) =
        AssetContent.parseWords(json, text, dataset.course).mapIndexed { index, (part, unit, w) ->
            NativeWordEntity(
                id = dataset.firstId + index,
                word = w.w,
                transcription = w.t,
                type = w.tp,
                definition = w.d,
                sentence = w.s,
                collectionId = dataset.course.id,
                partId = part,
                unitId = unit,
                nativeLanguage = NATIVE_LANGUAGE,
            )
        }

    private fun toStories(dataset: Dataset, text: String) =
        AssetContent.parseStories(json, text, dataset.course).mapIndexed { index, (part, unit, s) ->
            StoryEntity(
                id = dataset.firstId + index,
                title = s.h,
                content = s.b,
                collectionId = dataset.course.id,
                partId = part,
                unitId = unit,
            )
        }

    companion object {
        private const val NATIVE_LANGUAGE = "uz"

        /** Eski ilovada Essential hikoyalari 241 dan boshlangan (1..240 Beginner uchun band edi). */
        private const val ESSENTIAL_FIRST_STORY_ID = 241

        val DATASETS = listOf(
            Dataset(
                file = "b-words.json", kind = Kind.WORDS, course = Course.BEGINNER,
                versionKey = "local_word_version_en_beginner", version = 1.0,
                firstId = Course.BEGINNER.firstWordId,
            ),
            // 2.0: eski ilovada transkripsiya va so'z turi joyi almashib yozilgan, qayta yoziladi
            Dataset(
                file = "b-u-words.json", kind = Kind.NATIVE_WORDS, course = Course.BEGINNER,
                versionKey = "local_native_word_version_en_beginner", version = 2.0,
                firstId = Course.BEGINNER.firstWordId,
            ),
            Dataset(
                file = "e-words.json", kind = Kind.WORDS, course = Course.ESSENTIAL,
                versionKey = "local_word_version_en_essential", version = 1.0,
                firstId = Course.ESSENTIAL.firstWordId,
            ),
            Dataset(
                file = "e-u-words.json", kind = Kind.NATIVE_WORDS, course = Course.ESSENTIAL,
                versionKey = "local_native_word_version_en_essential", version = 2.0,
                firstId = Course.ESSENTIAL.firstWordId,
            ),
            Dataset(
                file = "e-stories.json", kind = Kind.STORIES, course = Course.ESSENTIAL,
                versionKey = "local_story_version_en_essential", version = 1.0,
                firstId = ESSENTIAL_FIRST_STORY_ID,
            ),
        )
    }
}
