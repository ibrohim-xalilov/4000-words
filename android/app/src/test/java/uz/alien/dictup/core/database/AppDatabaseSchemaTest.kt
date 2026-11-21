package uz.alien.dictup.core.database

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

/**
 * Yangi baza sxemasi eski ilova (v5.3.0) bazasi bilan aynan bir xilligini tekshiradi.
 * Xesh mos kelmasa, yangilangan foydalanuvchida Room bazani ochmaydi (ilova yiqiladi).
 */
class AppDatabaseSchemaTest {

    private val schema = File("schemas/uz.alien.dictup.core.database.AppDatabase/1.json")
        .readText()
        .let { Json.parseToJsonElement(it).jsonObject.getValue("database").jsonObject }

    @Test
    fun identityHashMatchesOldApp() {
        assertEquals(OLD_APP_IDENTITY_HASH, schema.getValue("identityHash").jsonPrimitive.content)
    }

    @Test
    fun versionMatchesOldApp() {
        assertEquals(1, schema.getValue("version").jsonPrimitive.int)
    }

    private companion object {
        /** android-old: AppDatabase_Impl (RoomOpenDelegate) dan olingan. */
        const val OLD_APP_IDENTITY_HASH = "87ff9022dfc86c1203d8112deb1fc752"
    }
}
