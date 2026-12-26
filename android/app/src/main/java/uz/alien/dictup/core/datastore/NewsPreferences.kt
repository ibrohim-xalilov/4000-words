package uz.alien.dictup.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/** Yangiliklar holati: o'qilgan chegarasi, oxirgi to'liq yangilash va so'rovnomadagi ovozlar. */
@Singleton
class NewsPreferences @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {

    /** null: chegara hali qo'yilmagan (yangi o'rnatish). */
    val lastSeen: Flow<Long?> = dataStore.data.map { it[PreferenceKeys.NEWS_LAST_SEEN] }

    suspend fun lastSeenNow(): Long? = lastSeen.first()

    /** Chegarani faqat oldinga suradi. */
    suspend fun advanceLastSeen(value: Long) {
        dataStore.edit { prefs ->
            val current = prefs[PreferenceKeys.NEWS_LAST_SEEN]
            if (current == null || value > current) prefs[PreferenceKeys.NEWS_LAST_SEEN] = value
        }
    }

    suspend fun lastFullSync(): Long = dataStore.data.first()[PreferenceKeys.NEWS_LAST_FULL_SYNC] ?: 0L

    suspend fun setLastFullSync(value: Long) {
        dataStore.edit { it[PreferenceKeys.NEWS_LAST_FULL_SYNC] = value }
    }

    val notificationsEnabled: Flow<Boolean> = dataStore.data.map { it[PreferenceKeys.NEWS_NOTIFICATIONS] ?: true }

    suspend fun setNotificationsEnabled(value: Boolean) {
        dataStore.edit { it[PreferenceKeys.NEWS_NOTIFICATIONS] = value }
    }

    suspend fun syncedTopic(): String? = dataStore.data.first()[PreferenceKeys.NEWS_SYNCED_TOPIC]

    suspend fun setSyncedTopic(value: String?) {
        dataStore.edit { prefs ->
            if (value == null) prefs.remove(PreferenceKeys.NEWS_SYNCED_TOPIC) else prefs[PreferenceKeys.NEWS_SYNCED_TOPIC] = value
        }
    }

    suspend fun notificationsAsked(): Boolean = dataStore.data.first()[PreferenceKeys.NEWS_NOTIFICATIONS_ASKED] ?: false

    suspend fun setNotificationsAsked() {
        dataStore.edit { it[PreferenceKeys.NEWS_NOTIFICATIONS_ASKED] = true }
    }

    suspend fun myVote(newsId: String): Int? =
        dataStore.data.first()[PreferenceKeys.newsVote(newsId)]?.takeIf { it >= 0 }

    suspend fun setMyVote(newsId: String, option: Int) {
        dataStore.edit { it[PreferenceKeys.newsVote(newsId)] = option }
    }
}
