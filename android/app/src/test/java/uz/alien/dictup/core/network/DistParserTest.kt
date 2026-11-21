package uz.alien.dictup.core.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DistParserTest {

    private val schema = mapOf(
        "words" to listOf("id", "word"),
        "samples" to listOf("id", "word_type_id", "sample"),
    )

    @Test
    fun splitsTablesAndMapsColumnsBySchema() {
        val text = "#words\n1,apple\n2,pear\n#samples\n10,1,An apple a day.\n"
        val tables = DistParser.parse(text, schema)
        assertEquals(listOf("words", "samples"), tables.keys.toList())
        assertEquals("pear", tables.getValue("words")[1]["word"])
        assertEquals(1, tables.getValue("samples")[0].int("word_type_id"))
    }

    @Test
    fun handlesQuotedFieldsPerRfc4180() {
        val text = "#samples\n1,2,\"Hello, \"\"world\"\"\nnext line\"\r\n"
        val row = DistParser.parse(text, schema).getValue("samples").single()
        assertEquals("Hello, \"world\"\nnext line", row["sample"])
    }

    @Test
    fun distinguishesNullFromEmpty() {
        val text = "#samples\n1,,\"\"\n"
        val row = DistParser.parse(text, schema).getValue("samples").single()
        assertNull(row["word_type_id"])
        assertEquals("", row["sample"])
    }

    @Test
    fun ignoresUnknownTablesAndQuotedHashLines() {
        val text = "#unknown\n1,x\n#words\n\"#not_a_table\",x\n3,plum"
        val words = DistParser.parse(text, schema).getValue("words")
        assertEquals(listOf("#not_a_table", "3"), words.map { it["id"] })
        assertEquals("plum", words[1]["word"])
    }
}
