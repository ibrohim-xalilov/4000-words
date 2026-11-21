package uz.alien.dictup.core.datastore

import androidx.datastore.core.DataMigration
import androidx.datastore.preferences.core.Preferences

/** Eski ilovadan qolgan, endi ishlatilmaydigan kalitlarni o'chiradi (qarang: [PreferenceKeys.OBSOLETE_KEYS]). */
internal object ObsoleteKeysCleanup : DataMigration<Preferences> {

    override suspend fun shouldMigrate(currentData: Preferences): Boolean =
        currentData.asMap().keys.any { isObsolete(it.name) }

    override suspend fun migrate(currentData: Preferences): Preferences {
        val mutable = currentData.toMutablePreferences()
        currentData.asMap().keys.filter { isObsolete(it.name) }.forEach { mutable.remove(it) }
        return mutable.toPreferences()
    }

    override suspend fun cleanUp() = Unit

    fun isObsolete(name: String): Boolean =
        name in PreferenceKeys.OBSOLETE_KEYS ||
            PreferenceKeys.OBSOLETE_KEY_PREFIXES.any { name.startsWith(it) }
}
