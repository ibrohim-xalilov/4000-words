package uz.alien.dictup.core.data.seed

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import uz.alien.dictup.core.model.Course
import uz.alien.dictup.core.model.isMissingContent
import java.io.File

/** Ilova ichidagi haqiqiy JSON fayllar bilan. */
class AssetContentTest {

    private val json = Json { ignoreUnknownKeys = true }

    private fun asset(name: String) = File("src/main/assets/$name").readText()

    @Test
    fun everySeedFileParsesWithExpectedCounts() {
        AssetSeeder.DATASETS.forEach { dataset ->
            val text = asset(dataset.file)
            val size = when (dataset.kind) {
                AssetSeeder.Kind.STORIES -> AssetContent.parseStories(json, text, dataset.course).size
                else -> AssetContent.parseWords(json, text, dataset.course).size
            }
            assertTrue("${dataset.file}: $size", size > 0)
        }
    }

    @Test
    fun englishAndNativeWordsLineUpById() {
        for ((en, uz, course) in listOf(
            Triple("b-words.json", "b-u-words.json", Course.BEGINNER),
            Triple("e-words.json", "e-u-words.json", Course.ESSENTIAL),
        )) {
            val english = AssetContent.parseWords(json, asset(en), course)
            val native = AssetContent.parseWords(json, asset(uz), course)
            assertEquals(english.map { it.part to it.unit }, native.map { it.part to it.unit })
        }
    }

    @Test
    fun firstBeginnerWordMatchesOldAppIdOne() {
        val first = AssetContent.parseWords(json, asset("b-words.json"), Course.BEGINNER).first()
        assertEquals("about", first.item.w)
        assertEquals("/əˈbaʊt/", first.item.t) // t = transkripsiya
        assertEquals("preposition", first.item.tp) // tp = so'z turi
        val native = AssetContent.parseWords(json, asset("b-u-words.json"), Course.BEGINNER).first()
        assertEquals("haqida", native.item.w)
        assertTrue(native.item.t.isMissingContent())
        assertEquals("predlog", native.item.tp)
    }

    @Test
    fun seedVersionKeysMatchOldApp() {
        assertEquals(
            setOf(
                "local_word_version_en_beginner", "local_native_word_version_en_beginner",
                "local_word_version_en_essential", "local_native_word_version_en_essential",
                "local_story_version_en_essential",
            ),
            AssetSeeder.DATASETS.map { it.versionKey }.toSet(),
        )
    }
}
