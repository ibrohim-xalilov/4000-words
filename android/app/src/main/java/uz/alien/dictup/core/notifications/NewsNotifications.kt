package uz.alien.dictup.core.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import com.google.firebase.messaging.FirebaseMessaging
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import uz.alien.dictup.BuildConfig
import uz.alien.dictup.R
import uz.alien.dictup.core.common.AppLog
import uz.alien.dictup.core.common.ApplicationScope
import uz.alien.dictup.core.datastore.NewsPreferences
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.cancellation.CancellationException

/**
 * Yangiliklar bildirishnomasi (Firebase Cloud Messaging). Hamma obunachiga bitta mavzu (topic) orqali
 * yuboriladi: release `news`, qolgan build'lar `news_test`, shuning uchun sinov foydalanuvchilarga bormaydi.
 */
@Singleton
class NewsNotifications @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val preferences: NewsPreferences,
    @param:ApplicationScope private val scope: CoroutineScope,
) {

    /** Ilova ishga tushganda: kanal yaratiladi, obuna sozlama bilan moslanadi va uni kuzatib boradi. */
    fun initialize() {
        createChannel()
        scope.launch {
            preferences.notificationsEnabled.distinctUntilChanged().collectLatest(::syncTopic)
        }
    }

    /** Tizim ko'rsatishga ruxsat beradimi: Android 13+ ruxsati, ilova va kanal sozlamalari. */
    fun allowedBySystem(): Boolean {
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return false
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return true
        return manager.getNotificationChannel(CHANNEL_ID)?.importance != NotificationManager.IMPORTANCE_NONE
    }

    /** Token almashganda eski obuna yo'qolishi mumkin: qaytadan obuna bo'linadi. */
    suspend fun resubscribe() {
        preferences.setSyncedTopic(null)
        syncTopic(preferences.notificationsEnabled.first())
    }

    /** Har ochilishda tarmoqqa chiqmaslik uchun oxirgi muvaffaqiyatli holat eslab qolinadi. */
    private suspend fun syncTopic(enabled: Boolean) {
        val state = "${BuildConfig.NEWS_TOPIC}:$enabled"
        if (preferences.syncedTopic() == state) return
        try {
            val messaging = FirebaseMessaging.getInstance()
            if (enabled) {
                messaging.subscribeToTopic(BuildConfig.NEWS_TOPIC).await()
            } else {
                messaging.unsubscribeFromTopic(BuildConfig.NEWS_TOPIC).await()
            }
            preferences.setSyncedTopic(state)
            AppLog.d(TAG) { "topic synced: $state" }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Keyingi ochilishda qayta uriniladi
            AppLog.w(TAG, e) { "topic sync failed" }
        }
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            CHANNEL_ID, context.getString(R.string.news_title), NotificationManager.IMPORTANCE_DEFAULT,
        )
        NotificationManagerCompat.from(context).createNotificationChannel(channel)
    }

    companion object {
        /** Manifestdagi `default_notification_channel_id` bilan bir xil. */
        const val CHANNEL_ID = "news"

        /** Bildirishnoma ma'lumoti: `open=news` bosilganda Yangiliklar ekranini ochadi. */
        const val EXTRA_OPEN = "open"
        const val OPEN_NEWS = "news"

        private const val TAG = "NewsNotifications"
    }
}
