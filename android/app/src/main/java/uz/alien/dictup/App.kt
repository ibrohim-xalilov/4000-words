package uz.alien.dictup

import android.app.Application
import androidx.work.WorkManager
import dagger.hilt.android.HiltAndroidApp
import uz.alien.dictup.core.ads.AdsManager
import uz.alien.dictup.core.data.sync.ContentSyncManager
import uz.alien.dictup.core.notifications.NewsNotifications
import javax.inject.Inject

@HiltAndroidApp
class App : Application() {

    @Inject
    lateinit var contentSyncManager: ContentSyncManager

    @Inject
    lateinit var adsManager: AdsManager

    @Inject
    lateinit var newsNotifications: NewsNotifications

    override fun onCreate() {
        super.onCreate()
        // Firestore'dan oldin: so'rovlar App Check tokeni bilan ketadi
        AppCheckSetup.install()
        // Eski versiyalardagi davriy sinxron ishi: endi yo'q, navbatda qolgan bo'lsa bekor qilinadi.
        WorkManager.getInstance(this).cancelUniqueWork(LEGACY_SYNC_WORK)
        contentSyncManager.requestSync()
        adsManager.initialize()
        newsNotifications.initialize()
    }

    private companion object {
        const val LEGACY_SYNC_WORK = "internet_sync_work"
    }
}
