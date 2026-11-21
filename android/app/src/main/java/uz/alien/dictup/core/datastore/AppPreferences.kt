package uz.alien.dictup.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

/** Ekranlar holati (Welcome va h.k.). */
@Singleton
class AppPreferences @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {

    /**
     * Welcome ilovaning har bir versiyasida bir marta: yangi o'rnatilganda va har yangilanishdan keyin.
     * Belgi darhol qo'yiladi (eskisidagidek): animatsiya yarmida yopilsa ham qayta ko'rsatilmaydi.
     *
     * @return shu versiyada Welcome hali ko'rsatilmagan bo'lsa true
     */
    suspend fun consumeWelcome(versionCode: Int): Boolean {
        var show = false
        dataStore.edit { prefs ->
            show = (prefs[PreferenceKeys.WELCOME_SEEN_VERSION] ?: 0) < versionCode
            if (show) prefs[PreferenceKeys.WELCOME_SEEN_VERSION] = versionCode
        }
        return show
    }

    /** Bosh ekranda oxirgi ochilgan to'plam ("keyingi dars" uchun). */
    suspend fun lastCollection(): Int = dataStore.data.first()[PreferenceKeys.LAST_COLLECTION] ?: 0

    suspend fun setLastCollection(id: Int) {
        dataStore.edit { it[PreferenceKeys.LAST_COLLECTION] = id }
    }

    /** Pick ekranida oxirgi ochilgan bo'lim ("keyingi dars" uchun). */
    suspend fun lastPart(): Int = dataStore.data.first()[PreferenceKeys.LAST_PART] ?: 0

    suspend fun setLastPart(part: Int) {
        dataStore.edit { it[PreferenceKeys.LAST_PART] = part }
    }

    /** Select ekranida oxirgi tanlangan to'plam. */
    suspend fun selectLastCollection(): Int = dataStore.data.first()[PreferenceKeys.LAST_COLLECTION_ID] ?: 0

    suspend fun setSelectLastCollection(id: Int) {
        dataStore.edit { it[PreferenceKeys.LAST_COLLECTION_ID] = id }
    }

    suspend fun selectLastPart(collection: Int): Int =
        dataStore.data.first()[PreferenceKeys.selectLastPart(collection)] ?: 0

    suspend fun setSelectLastPart(collection: Int, part: Int) {
        dataStore.edit { it[PreferenceKeys.selectLastPart(collection)] = part }
    }
}
