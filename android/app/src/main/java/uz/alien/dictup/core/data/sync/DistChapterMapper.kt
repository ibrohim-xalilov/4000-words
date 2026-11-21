package uz.alien.dictup.core.data.sync

import uz.alien.dictup.core.database.dao.NativeWordExtras
import uz.alien.dictup.core.database.entity.NativeWordEntity
import uz.alien.dictup.core.database.entity.StoryEntity
import uz.alien.dictup.core.database.entity.WordEntity
import uz.alien.dictup.core.network.DistParser.Row

/** Bitta bob (chapter) qismidan olingan, bazaga yozishga tayyor ma'lumot. */
data class ChapterData(
    val words: List<WordEntity>,
    val nativeWords: List<NativeWordEntity>,
    /** Unit manzili -> o'sha unitning yangi hikoyalari (eski hikoyalar to'liq almashtiriladi). */
    val storiesByUnit: Map<UnitPath, List<StoryEntity>>,
)

data class UnitPath(val collection: Int, val part: Int, val unit: Int)

/**
 * Server jadvallarini ilova jadvallariga o'giradi. Sof funksiya: tarmoq va bazasiz test qilinadi.
 *
 * Moslik qoidalari:
 *  - so'z ID = `word_type_id` (ilovadagi ID bilan bir xil, natijalar saqlanadi);
 *  - collection = `courses.order`, part = `chapters.order`, unit = `units.order`;
 *  - o'zbekcha tarjima: `vocabularies.from_word_type` -> `to_word_type` (eskirganlari hisobga olinmaydi);
 *  - bir nechta inglizcha so'z bitta o'zbekcha so'zga ulansa (each/every -> "har bir"), o'zbekcha
 *    izoh/misollar inglizcha so'zlar ID tartibida taqsimlanadi;
 *  - serverda o'zbekcha so'z turi yo'q, transkripsiya esa odatda bo'sh: bunday maydonlarda
 *    ilovadagi mavjud qiymat saqlanadi;
 *  - hikoyalar faqat inglizcha, ID = [STORY_ID_OFFSET] + server ID.
 */
object DistChapterMapper {

    const val NATIVE_LANGUAGE = "uz"

    /** Server hikoyalari ilova ichidagi eski hikoya ID'lari bilan to'qnashmasligi uchun. */
    const val STORY_ID_OFFSET = 100_000

    fun map(
        common: Map<String, List<Row>>,
        tables: Map<String, List<Row>>,
        existingNative: Map<Int, NativeWordExtras>,
    ): ChapterData {
        fun rows(name: String) = tables[name].orEmpty()
        fun commonRows(name: String) = common[name].orEmpty()

        val types = commonRows("types").associate { it.int("id") to it["type"] }
        val courseOrder = commonRows("courses").associate { it.int("id") to it.int("order") }
        val chapters = commonRows("chapters").associateBy { it.int("id") }
        val englishLanguage = commonRows("languages").firstOrNull { it["language"] == "en" }?.int("id")

        val units = rows("units").associateBy { it.int("id") }
        val wordTypes = rows("word_types").associateBy { it.int("id") }
        val words = rows("words").associate { it.int("id") to it["word"] }
        val definitions = rows("definitions").sortedBy { it.int("id") }
            .groupBy({ it.int("word_type_id") }, { it["definition"] })
        val samples = rows("samples").sortedBy { it.int("id") }
            .groupBy({ it.int("word_type_id") }, { it["sample"] })
        val vocabulary = rows("vocabularies")
            .filter { it["deprecated"].let { d -> d == null || d == "0" || d.equals("false", ignoreCase = true) } }
            .associateBy { it.int("from_word_type") }

        fun pathOf(unitId: Int?): UnitPath? {
            val unit = units[unitId] ?: return null
            val chapter = chapters[unit.int("chapter_id")] ?: return null
            val collection = courseOrder[chapter.int("course_id")] ?: return null
            val part = chapter.int("order") ?: return null
            return UnitPath(collection, part, unit.int("order") ?: return null)
        }

        val nativeRank = HashMap<Int, Int>()
        vocabulary.values.groupBy { it.int("to_word_type") }.values.forEach { group ->
            group.mapNotNull { it.int("from_word_type") }.sorted()
                .forEachIndexed { rank, englishId -> nativeRank[englishId] = rank }
        }

        val englishWords = mutableListOf<WordEntity>()
        val nativeWords = mutableListOf<NativeWordEntity>()

        for (unitWord in rows("unit_words")) {
            val id = unitWord.int("word_type_id") ?: continue
            val path = pathOf(unitWord.int("unit_id")) ?: continue
            val wordType = wordTypes[id] ?: continue
            val english = words[wordType.int("word_id")] ?: continue

            englishWords += WordEntity(
                id = id,
                word = english,
                transcription = wordType["transcript"].orEmpty(),
                type = types[wordType.int("type_id")].orEmpty(),
                definition = definitions[id]?.firstOrNull().orEmpty(),
                sentence = samples[id]?.firstOrNull().orEmpty(),
                collectionId = path.collection,
                partId = path.part,
                unitId = path.unit,
            )

            val vocab = vocabulary[id] ?: continue
            val nativeTypeId = vocab.int("to_word_type")
            val nativeType = wordTypes[nativeTypeId] ?: continue
            val native = words[nativeType.int("word_id")] ?: continue
            val rank = nativeRank[id] ?: 0
            val existing = existingNative[id]

            nativeWords += NativeWordEntity(
                id = id,
                word = native,
                transcription = nativeType["transcript"]?.takeIf { it.isNotBlank() }
                    ?: existing?.transcription.orEmpty(),
                type = existing?.type.orEmpty(),
                definition = definitions[nativeTypeId].pick(rank),
                sentence = samples[nativeTypeId].pick(rank),
                collectionId = path.collection,
                partId = path.part,
                unitId = path.unit,
                nativeLanguage = NATIVE_LANGUAGE,
            )
        }

        val storiesByUnit = rows("stories")
            .filter { englishLanguage == null || it.int("language_id") == englishLanguage }
            .groupBy { pathOf(it.int("unit_id")) }
            .mapNotNull { (path, stories) ->
                path ?: return@mapNotNull null
                path to stories.mapNotNull { story ->
                    StoryEntity(
                        id = STORY_ID_OFFSET + (story.int("id") ?: return@mapNotNull null),
                        title = story["title"].orEmpty(),
                        content = story["body"].orEmpty(),
                        collectionId = path.collection,
                        partId = path.part,
                        unitId = path.unit,
                    )
                }
            }
            .toMap()

        return ChapterData(englishWords, nativeWords, storiesByUnit)
    }

    private fun List<String?>?.pick(rank: Int): String =
        (this?.getOrNull(rank) ?: this?.firstOrNull()).orEmpty()
}
