package uz.alien.dictup.core.network

/**
 * `dist/v1` qismidagi `.data` matnini o'qiydi.
 *
 *  - Fayl bir nechta jadvaldan iborat, har biri `#jadval_nomi` qatori bilan boshlanadi.
 *  - Qatorlar sarlavhasiz CSV (RFC 4180): qo'shtirnoq ichida vergul, `""` va yangi qator bo'lishi mumkin.
 *  - Bo'sh, qo'shtirnoqsiz qiymat (`,,`) null; `""` esa bo'sh satr.
 *  - Ustunlar tartibi `schema.json` dan olinadi.
 */
object DistParser {

    /** Bitta qator: ustun nomi -> qiymat (yo'q bo'lsa null). */
    class Row(private val values: Map<String, String?>) {
        operator fun get(column: String): String? = values[column]
        fun int(column: String): Int? = values[column]?.toIntOrNull()
    }

    /** Jadval nomi -> qatorlar (fayldagi tartibda). */
    fun parse(text: String, schema: Map<String, List<String>>): Map<String, List<Row>> {
        val result = LinkedHashMap<String, MutableList<Row>>()
        var table: String? = null
        for (fields in readCsv(text)) {
            // Bo'lim sarlavhasi: qo'shtirnoqsiz, bitta maydonli, "#" bilan boshlanadigan va sxemada bor nom
            val single = fields.singleOrNull()
            if (single != null && !single.quoted && single.value?.startsWith("#") == true) {
                val name = single.value.substring(1)
                if (name in schema) {
                    table = name
                    result.getOrPut(name) { mutableListOf() }
                    continue
                }
            }
            val name = table ?: continue
            val columns = schema[name] ?: continue
            if (fields.size == 1 && fields[0].value == null) continue // bo'sh qator
            val values = HashMap<String, String?>(columns.size)
            columns.forEachIndexed { i, column -> values[column] = fields.getOrNull(i)?.value }
            result.getValue(name).add(Row(values))
        }
        return result
    }

    private class Field(val value: String?, val quoted: Boolean)

    private fun readCsv(text: String): Sequence<List<Field>> = sequence {
        var row = mutableListOf<Field>()
        val sb = StringBuilder()
        var quoted = false   // joriy maydon qo'shtirnoq bilan boshlanganmi
        var inQuotes = false // hozir qo'shtirnoq ichidamiz
        var i = 0

        fun endField() {
            row.add(Field(if (sb.isEmpty() && !quoted) null else sb.toString(), quoted))
            sb.setLength(0)
            quoted = false
        }

        while (i < text.length) {
            val c = text[i]
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < text.length && text[i + 1] == '"') {
                        sb.append('"')
                        i++
                    } else {
                        inQuotes = false
                    }
                } else {
                    sb.append(c)
                }
            } else {
                when (c) {
                    '"' -> if (sb.isEmpty()) {
                        inQuotes = true
                        quoted = true
                    } else {
                        sb.append(c)
                    }
                    ',' -> endField()
                    '\r' -> Unit
                    '\n' -> {
                        endField()
                        yield(row)
                        row = mutableListOf()
                    }
                    else -> sb.append(c)
                }
            }
            i++
        }
        if (sb.isNotEmpty() || quoted || row.isNotEmpty()) {
            endField()
            yield(row)
        }
    }
}
