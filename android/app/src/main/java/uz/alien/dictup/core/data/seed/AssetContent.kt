package uz.alien.dictup.core.data.seed

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import uz.alien.dictup.core.model.Course

/** Ilova ichidagi so'z yozuvi (`assets/b-words.json` va shu kabilar). */
@Serializable
data class AssetWord(
    val w: String,
    /** Transkripsiya */
    val t: String,
    /** So'z turi */
    val tp: String,
    val d: String,
    val s: String,
)

@Serializable
data class AssetStory(
    val h: String,
    val b: String,
)

/** Bo'lim va unit tartibida joylashgan yozuv (ID'lar shu tartibda beriladi). */
data class Placed<T>(val part: Int, val unit: Int, val item: T)

/**
 * Asset JSON'larini o'qiydi. Tuzilmasi: `{part: {unit: [...]}}` (so'zlar) va
 * `{part: {unit: {index: {...}}}}` (hikoyalar). Kalitlar raqam sifatida tartiblanadi.
 */
object AssetContent {

    fun parseWords(json: Json, text: String, course: Course): List<Placed<AssetWord>> {
        val tree = json.decodeFromString<Map<String, Map<String, List<AssetWord>>>>(text)
        val placed = tree.sortedByNumber().flatMap { (part, units) ->
            units.sortedByNumber().flatMap { (unit, words) -> words.map { Placed(part, unit, it) } }
        }
        validate(placed, course, Course.WORDS_PER_UNIT)
        return placed
    }

    fun parseStories(json: Json, text: String, course: Course): List<Placed<AssetStory>> {
        val tree = json.decodeFromString<Map<String, Map<String, Map<String, AssetStory>>>>(text)
        val placed = tree.sortedByNumber().flatMap { (part, units) ->
            units.sortedByNumber().flatMap { (unit, stories) ->
                stories.sortedByNumber().map { (_, story) -> Placed(part, unit, story) }
            }
        }
        validate(placed, course, Course.STORIES_PER_UNIT)
        return placed
    }

    private fun <V> Map<String, V>.sortedByNumber(): List<Pair<Int, V>> =
        map { (key, value) -> (key.toIntOrNull() ?: error("Raqam bo'lmagan kalit: $key")) to value }
            .sortedBy { it.first }

    /** Fayl to'liq va to'g'ri tuzilganmi: noto'g'ri fayl bilan ID'lar siljib ketmasin. */
    private fun validate(placed: List<Placed<*>>, course: Course, perUnit: Int) {
        val expected = course.partCount * course.unitsPerPart * perUnit
        check(placed.size == expected) { "${course.name}: $expected ta yozuv kutilgan, ${placed.size} ta topildi" }
        check(placed.all { course.isValidPart(it.part) && course.isValidUnit(it.unit) }) {
            "${course.name}: noto'g'ri bo'lim yoki unit raqami"
        }
    }
}
