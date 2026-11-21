package uz.alien.dictup.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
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
}
