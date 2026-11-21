package uz.alien.dictup.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

/** Ma'lumotlarni tayyorlash va server sinxroni holati. */
@Singleton
class SyncPreferences @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {

    suspend fun seedVersion(name: String): Double =
        dataStore.data.first()[PreferenceKeys.seedVersion(name)] ?: 0.0

    suspend fun setSeedVersion(name: String, version: Double) {
        dataStore.edit { it[PreferenceKeys.seedVersion(name)] = version }
    }

    suspend fun isLegacyDatabaseImported(): Boolean =
        dataStore.data.first()[PreferenceKeys.IS_LEGACY_DB_MIGRATED] ?: false

    suspend fun setLegacyDatabaseImported() {
        dataStore.edit { it[PreferenceKeys.IS_LEGACY_DB_MIGRATED] = true }
    }

    suspend fun distPartHashes(): Map<String, String> =
        decodeHashes(dataStore.data.first()[PreferenceKeys.DIST_PART_HASHES].orEmpty())

    suspend fun setDistPartHashes(hashes: Map<String, String>) {
        dataStore.edit { it[PreferenceKeys.DIST_PART_HASHES] = encodeHashes(hashes) }
    }

    /** Keyingi sinxronda serverdagi barcha qismlar qaytadan qo'llanadi. */
    suspend fun clearDistPartHashes() {
        dataStore.edit { it.remove(PreferenceKeys.DIST_PART_HASHES) }
    }

    internal companion object {
        // Eski ilova bilan bir xil format: har qatorda `path=hash`
        fun encodeHashes(hashes: Map<String, String>): String =
            hashes.entries.joinToString("\n") { "${it.key}=${it.value}" }

        fun decodeHashes(raw: String): Map<String, String> =
            raw.lineSequence()
                .mapNotNull { line -> line.split('=', limit = 2).takeIf { it.size == 2 } }
                .associate { it[0] to it[1] }
    }
}
