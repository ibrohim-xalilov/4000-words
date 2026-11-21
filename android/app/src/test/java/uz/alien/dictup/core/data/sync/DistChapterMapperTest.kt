package uz.alien.dictup.core.data.sync

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import uz.alien.dictup.core.database.dao.NativeWordExtras
import uz.alien.dictup.core.network.DistParser

class DistChapterMapperTest {

    private val schema = mapOf(
        "types" to listOf("id", "type"),
        "courses" to listOf("id", "order"),
        "chapters" to listOf("id", "course_id", "order"),
        "languages" to listOf("id", "language"),
        "units" to listOf("id", "chapter_id", "order"),
        "word_types" to listOf("id", "word_id", "type_id", "transcript"),
        "words" to listOf("id", "word"),
        "definitions" to listOf("id", "word_type_id", "definition"),
        "samples" to listOf("id", "word_type_id", "sample"),
        "vocabularies" to listOf("from_word_type", "to_word_type", "deprecated"),
        "unit_words" to listOf("unit_id", "word_type_id"),
        "stories" to listOf("id", "unit_id", "language_id", "title", "body"),
    )

    private val common = DistParser.parse(
        """
        #types
        1,adjective
        #courses
        7,1
        #chapters
        3,7,2
        #languages
        1,en
        2,uz
        """.trimIndent(),
        schema,
    )

    private val chapter = DistParser.parse(
        """
        #units
        50,3,4
        #words
        100,each
        101,every
        102,har bir
        #word_types
        1700,100,1,/iːtʃ/
        1701,101,1,/ˈevri/
        9000,102,1,
        #definitions
        1,1700,EN def each
        2,9000,UZ def 1
        3,9000,UZ def 2
        #samples
        1,9000,UZ sample 1
        #vocabularies
        1700,9000,0
        1701,9000,
        #unit_words
        50,1700
        50,1701
        #stories
        5,50,1,Title,Body
        6,50,2,Sarlavha,Matn
        """.trimIndent(),
        schema,
    )

    @Test
    fun mapsWordsToAppIdsAndPaths() {
        val data = DistChapterMapper.map(common, chapter, existingNative = emptyMap())
        val each = data.words.first { it.id == 1700 }
        assertEquals("each", each.word)
        assertEquals("/iːtʃ/", each.transcription)
        assertEquals("adjective", each.type)
        assertEquals("EN def each", each.definition)
        assertEquals(1, each.collectionId)
        assertEquals(2, each.partId)
        assertEquals(4, each.unitId)
    }

    @Test
    fun distributesSharedNativeDefinitionsByRank() {
        val data = DistChapterMapper.map(common, chapter, existingNative = emptyMap())
        val native = data.nativeWords.associateBy { it.id }
        assertEquals("har bir", native.getValue(1700).word)
        assertEquals("UZ def 1", native.getValue(1700).definition)
        assertEquals("UZ def 2", native.getValue(1701).definition)
        // Misol bitta: ikkinchi so'z birinchisini oladi
        assertEquals("UZ sample 1", native.getValue(1701).sentence)
    }

    @Test
    fun keepsExistingNativeFieldsMissingOnServer() {
        val existing = mapOf(1700 to NativeWordExtras(id = 1700, transcription = "old-t", type = "sifat"))
        val native = DistChapterMapper.map(common, chapter, existing).nativeWords.first { it.id == 1700 }
        assertEquals("old-t", native.transcription)
        assertEquals("sifat", native.type)
    }

    @Test
    fun keepsOnlyEnglishStoriesWithOffsetIds() {
        val stories = DistChapterMapper.map(common, chapter, emptyMap()).storiesByUnit
        val unit = stories.getValue(UnitPath(collection = 1, part = 2, unit = 4))
        assertEquals(listOf(DistChapterMapper.STORY_ID_OFFSET + 5), unit.map { it.id })
        assertEquals("Body", unit.single().content)
        assertTrue(stories.size == 1)
    }
}
