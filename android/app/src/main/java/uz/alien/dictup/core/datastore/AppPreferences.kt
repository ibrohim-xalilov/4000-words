package uz.alien.dictup.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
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

    /** O'qish tezligi (1.0 = oddiy). Eskisida sozlanmagan bo'lsa 0 qo'llanardi; endi 1.0. */
    val speechRate: Flow<Float> = dataStore.data.map { it[PreferenceKeys.TTS_SPEED].orNormal() }

    val speechPitch: Flow<Float> = dataStore.data.map { it[PreferenceKeys.TTS_PITCH].orNormal() }

    suspend fun setSpeechRate(rate: Float) {
        dataStore.edit { it[PreferenceKeys.TTS_SPEED] = rate }
    }

    /** Test ovoz effektlari (to'g'ri/xato). Standart: yoqilgan. */
    val soundEffectsEnabled: Flow<Boolean> = dataStore.data.map { it[PreferenceKeys.IS_SFX_AVAILABLE] ?: true }

    /** Test fon musiqasi. Standart: yoqilgan. */
    val musicEnabled: Flow<Boolean> = dataStore.data.map { it[PreferenceKeys.IS_BG_MUSIC_AVAILABLE] ?: true }

    suspend fun setSoundEffectsEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferenceKeys.IS_SFX_AVAILABLE] = enabled }
    }

    suspend fun setMusicEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferenceKeys.IS_BG_MUSIC_AVAILABLE] = enabled }
    }

    private fun Float?.orNormal(): Float = if (this == null || this <= 0f) 1f else this
}
