package uz.alien.dictup.core.notifications

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import uz.alien.dictup.core.common.ApplicationScope
import uz.alien.dictup.core.data.news.NewsRepository
import javax.inject.Inject

/**
 * Ilova fonda yoki yopiq bo'lsa bildirishnomani tizim o'zi ko'rsatadi, bu servis chaqirilmaydi.
 * Ilova ochiq paytida esa darsni bo'lmaymiz: xabar yuklanadi va "o'qilmagan" belgisi chiqadi.
 */
@AndroidEntryPoint
class NewsMessagingService : FirebaseMessagingService() {

    @Inject
    lateinit var newsRepository: NewsRepository

    @Inject
    lateinit var newsNotifications: NewsNotifications

    @Inject
    @ApplicationScope
    lateinit var scope: CoroutineScope

    override fun onMessageReceived(message: RemoteMessage) {
        scope.launch { newsRepository.refresh(force = true) }
    }

    override fun onNewToken(token: String) {
        scope.launch { newsNotifications.resubscribe() }
    }
}
