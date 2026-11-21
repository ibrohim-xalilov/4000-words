package uz.alien.dictup.feature.lesson

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WordFormatTest {

    @Test
    fun transcriptionUsesBrackets() {
        assertEquals("[əˈbaʊt]", WordFormat.transcription("/əˈbaʊt/"))
        assertEquals("[kæn]", WordFormat.transcription("/kæn/ (yoki /kən/ qisqa talaffuzda)"))
        assertEquals("[raw]", WordFormat.transcription("raw"))
        assertEquals("", WordFormat.transcription("null_of_uz(0)_t"))
    }

    @Test
    fun typeAndSentence() {
        assertEquals("(noun)", WordFormat.type("noun"))
        assertEquals("", WordFormat.type(""))
        assertEquals("He left.", WordFormat.sentence("→ He left."))
    }

    @Test
    fun firstAvailablePrefersEnglish() {
        assertEquals("en", WordFormat.firstAvailable("en", "uz"))
        assertEquals("uz", WordFormat.firstAvailable("null_of_en(0)_d", "uz"))
        assertNull(WordFormat.firstAvailable("", "null_of_x"))
    }

    @Test
    fun highlightsWordForms() {
        val text = WordFormat.highlight("Tricks and a trick.", "trick")
        assertEquals(2, text.spanStyles.size)
        assertEquals("Tricks", text.text.substring(text.spanStyles[0].start, text.spanStyles[0].end))
    }
}
