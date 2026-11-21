package uz.alien.dictup.core.ads

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton

/** Reklama turlari. Kalit nomlari eskisidan: yangilangan foydalanuvchining bugungi hisobi saqlanadi. */
enum class AdKind(val key: String) {
    /** Test tugaganda, natijadan oldin. */
    Interstitial("interstitial"),

    /** Hikoyani o'qish rejimi (rewarded). */
    StoryRewarded("story_rewarded"),
}

/** [AdQuotaState] ni DataStore'da saqlaydi (eskisida SharedPreferences'da edi, ko'chirish bilan keladi). */
@Singleton
class AdQuotaStore @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {

    fun today(): Int = AdQuotaState.dayOf(Calendar.getInstance())

    suspend fun state(kind: AdKind): AdQuotaState = read(dataStore.data.first(), kind)

    suspend fun update(kind: AdKind, transform: (AdQuotaState) -> AdQuotaState) {
        dataStore.edit { prefs ->
            val next = transform(read(prefs, kind))
            val keys = Keys(kind)
            prefs[keys.day] = next.day
            prefs[keys.count] = next.count
            prefs[keys.unlockedDay] = next.unlockedDay
            prefs[keys.unlocked] = next.unlocked.joinToString(SEPARATOR)
        }
    }

    private fun read(prefs: Preferences, kind: AdKind): AdQuotaState {
        val keys = Keys(kind)
        val unlocked = prefs[keys.unlocked].orEmpty()
        return AdQuotaState(
            day = prefs[keys.day] ?: 0,
            count = prefs[keys.count] ?: 0,
            unlockedDay = prefs[keys.unlockedDay] ?: 0,
            unlocked = if (unlocked.isEmpty()) emptySet() else unlocked.split(SEPARATOR).toSet(),
        )
    }

    private class Keys(kind: AdKind) {
        val day = intPreferencesKey("ad_quota_${kind.key}_day")
        val count = intPreferencesKey("ad_quota_${kind.key}_count")
        val unlockedDay = intPreferencesKey("ad_quota_${kind.key}_unlocked_day")
        val unlocked = stringPreferencesKey("ad_quota_${kind.key}_unlocked")
    }

    private companion object {
        const val SEPARATOR = "\u0001"
    }
}
