package uz.alien.dictup.core.datastore

import android.content.Context
import androidx.core.content.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

/** Eski SharedPreferences qiymatlari DataStore'ga kalit nomlari bilan ko'chadi, keraksizlari o'chadi. */
@RunWith(AndroidJUnit4::class)
class SharedPreferencesMigrationTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val name = "test_${UUID.randomUUID()}"
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    @After
    fun tearDown() {
        scope.cancel()
        context.preferencesDataStoreFile(name).delete()
        context.deleteSharedPreferences("${name}_prefs")
    }

    @Test
    fun migratesKeptKeysAndDropsObsoleteOnes() = runTest {
        context.getSharedPreferences("${name}_prefs", Context.MODE_PRIVATE).edit(commit = true) {
            putInt("WELCOME_SEEN_VERSION", 31)
            putInt("LAST_COLLECTION", 1)
            putString("news_vote_abc", "2")
            putInt("INSETS_TOP", 88)
            putBoolean("IS_FIRST_TIME", false)
        }

        val store = createPreferencesDataStore(context, scope, fileName = name, legacySharedPrefsName = "${name}_prefs")
        val prefs = store.data.first()

        assertEquals(31, prefs[PreferenceKeys.WELCOME_SEEN_VERSION])
        assertEquals(1, prefs[PreferenceKeys.LAST_COLLECTION])
        assertEquals("2", prefs[stringPreferencesKey("news_vote_abc")])
        assertNull(prefs[intPreferencesKey("INSETS_TOP")])
        assertFalse(prefs.asMap().keys.any { it.name == "IS_FIRST_TIME" })
        // Eski fayl bo'shatiladi
        assertEquals(0, context.getSharedPreferences("${name}_prefs", Context.MODE_PRIVATE).all.size)
    }
}
