package uz.alien.dictup.core.data.sync

import android.os.SystemClock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import uz.alien.dictup.core.common.AppLog
import uz.alien.dictup.core.common.ApplicationScope
import uz.alien.dictup.core.data.seed.AssetSeeder
import uz.alien.dictup.core.database.dao.ScoreDao
import uz.alien.dictup.core.database.legacy.LegacyProgressImporter
import uz.alien.dictup.core.datastore.SyncPreferences
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Ma'lumotlarni tayyorlashning yagona kirish nuqtasi. Bir vaqtda faqat bitta sinxron ishlaydi.
 *
 * 1. Mahalliy (har jarayonda bir marta): asset seed -> har so'zga natija qatori -> eski bazadan ko'chirish.
 * 2. Server (`dist/v1`): ko'pi bilan [REMOTE_SYNC_INTERVAL_MS] da bir marta.
 */
@Singleton
class ContentSyncManager @Inject constructor(
    private val seeder: AssetSeeder,
    private val scoreDao: ScoreDao,
    private val legacyImporter: LegacyProgressImporter,
    private val distSynchronizer: DistSynchronizer,
    private val preferences: SyncPreferences,
    @ApplicationScope private val scope: CoroutineScope,
) {
    private val mutex = Mutex()
    private var lastRemoteSyncAt: Long? = null

    private val _isLocalContentReady = MutableStateFlow(false)

    /** Mahalliy ma'lumot tayyor (birinchi ochilishda ekranlar shuni kutishi mumkin). */
    val isLocalContentReady: StateFlow<Boolean> = _isLocalContentReady.asStateFlow()

    /** Fonda sinxron boshlaydi. Ekran yopilsa ham to'xtamaydi. */
    fun requestSync() {
        scope.launch { sync() }
    }

    suspend fun sync() = mutex.withLock {
        if (!_isLocalContentReady.value) {
            attempt("local") { prepareLocalContent() }
            _isLocalContentReady.value = true
        }
        val now = SystemClock.elapsedRealtime()
        val last = lastRemoteSyncAt
        if (last == null || now - last >= REMOTE_SYNC_INTERVAL_MS) {
            lastRemoteSyncAt = now
            attempt("remote") { distSynchronizer.sync() }
        }
    }

    private suspend fun prepareLocalContent() {
        val reseeded = seeder.seedIfNeeded()
        // Ichki ma'lumot qayta yozilgan bo'lsa, serverdagi tuzatishlar ustidan yozilib ketdi:
        // keyingi server sinxroni hammasini qaytadan qo'llaydi.
        if (reseeded) preferences.clearDistPartHashes()
        scoreDao.createMissingScores()
        legacyImporter.importIfNeeded()
    }

    /** Sinxron xatosi ilovani to'xtatmaydi: mavjud ma'lumot bilan ishlash davom etadi. */
    private suspend fun attempt(name: String, block: suspend () -> Unit) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLog.w(TAG, e) { "Sync step '$name' failed" }
        }
    }

    private companion object {
        const val TAG = "ContentSync"
        const val REMOTE_SYNC_INTERVAL_MS = 15 * 60 * 1000L
    }
}
