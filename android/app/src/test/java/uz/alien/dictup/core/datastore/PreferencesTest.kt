package uz.alien.dictup.core.datastore

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import uz.alien.dictup.core.data.repository.toPercents
import uz.alien.dictup.core.database.dao.ProgressRow

class PreferencesTest {

    @Test
    fun distHashesRoundTripInOldFormat() {
        val hashes = mapOf("common.data.gz" to "abc", "c1/ch2.data.gz" to "d=e")
        val raw = SyncPreferences.encodeHashes(hashes)
        assertEquals("common.data.gz=abc\nc1/ch2.data.gz=d=e", raw)
        assertEquals(hashes, SyncPreferences.decodeHashes(raw))
        assertEquals(emptyMap<String, String>(), SyncPreferences.decodeHashes(""))
    }

    @Test
    fun obsoleteKeysAreRecognised() {
        assertTrue(ObsoleteKeysCleanup.isObsolete("INSETS_TOP"))
        assertTrue(ObsoleteKeysCleanup.isObsolete("word_version_en_beginner"))
        assertTrue(ObsoleteKeysCleanup.isObsolete("LAST_PART_ID_kotlinx.coroutines.flow.StateFlowImpl@1a2b"))
        assertFalse(ObsoleteKeysCleanup.isObsolete("local_word_version_en_beginner"))
        assertFalse(ObsoleteKeysCleanup.isObsolete("news_vote_abc"))
        assertFalse(ObsoleteKeysCleanup.isObsolete("ad_quota_story_rewarded_count"))
        assertFalse(ObsoleteKeysCleanup.isObsolete("tts_speed"))
    }

    @Test
    fun progressRowsArePlacedByGroupIndex() {
        val rows = listOf(ProgressRow(groupId = 2, points = 50, words = 20))
        assertEquals(listOf(0, 0, 50, 0), rows.toPercents(4))
    }
}
