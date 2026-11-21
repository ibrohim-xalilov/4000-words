package uz.alien.dictup.core.data.news

import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.AggregateSource
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import uz.alien.dictup.core.common.AppLog
import uz.alien.dictup.core.datastore.NewsPreferences
import uz.alien.dictup.core.domain.NewsReadState
import uz.alien.dictup.core.model.News
import uz.alien.dictup.core.model.PollResult
import java.io.IOException
import java.util.Date
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.cancellation.CancellationException

/**
 * Yangiliklar va so'rovnomalar (Cloud Firestore).
 *
 * Tejamkor o'qish: ro'yxat Firestore'ning lokal keshidan olinadi. Serverdan odatda faqat yangi postlar
 * (`date` > eng oxirgisi) so'raladi; tahrir va o'chirishlarni olish uchun to'liq yangilash kuniga bir marta.
 * So'rovnomada `news/{id}/votes/{uid}` hujjati: bir foydalanuvchi, bitta ovoz (anonim kirish bilan).
 */
@Singleton
class NewsRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth,
    private val preferences: NewsPreferences,
) {

    private val newsCollection get() = firestore.collection(COLLECTION)

    private val _news = MutableStateFlow<List<News>>(emptyList())

    /** Eskidan yangiga tartiblangan (Telegram kanaldagidek). */
    val news: StateFlow<List<News>> = _news.asStateFlow()

    val unreadCount: Flow<Int> = combine(news, preferences.lastSeen) { list, seen ->
        if (seen == null) 0 else NewsReadState.unreadCount(list, seen)
    }

    private val refreshMutex = Mutex()
    private var lastRefresh = 0L

    suspend fun lastSeen(): Long = preferences.lastSeenNow() ?: 0L

    /** @param force vaqt cheklovisiz (yangiliklar ekrani ochilganda) */
    suspend fun refresh(force: Boolean = false) = refreshMutex.withLock {
        val now = System.currentTimeMillis()
        if (!force && now - lastRefresh < MIN_REFRESH_INTERVAL_MS && _news.value.isNotEmpty()) return@withLock

        // Avval darhol keshdan, keyin serverdan
        readCache()?.let { publish(it) }
        try {
            if (now - preferences.lastFullSync() > FULL_SYNC_INTERVAL_MS) {
                latestQuery().get(Source.SERVER).await()
                preferences.setLastFullSync(now)
            } else {
                val newest = _news.value.maxOfOrNull { it.date } ?: 0L
                newsCollection.whereGreaterThan(FIELD_DATE, Timestamp(Date(newest))).get(Source.SERVER).await()
            }
            lastRefresh = now
            readCache()?.let { publish(it) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLog.w(TAG, e) { "refresh failed" }
        }
    }

    /** Yangiliklar ekrani ko'rsatdi: hammasi o'qilgan. */
    suspend fun markAllRead() {
        val newest = _news.value.maxOfOrNull { it.date } ?: return
        preferences.advanceLastSeen(newest)
    }

    // ---------------- So'rovnoma ----------------

    /** O'z ovozi va natija. Ovoz bermagan bo'lsa natija faqat yopilgan so'rovnomada ko'rsatiladi. */
    suspend fun loadPoll(news: News): PollResult {
        val poll = requireNotNull(news.poll)
        val myVote = preferences.myVote(news.id) ?: votes(news.id).document(uid()).get().await()
            .getLong(FIELD_OPTION)?.toInt()
            ?.also { preferences.setMyVote(news.id, it) }
        return when {
            myVote != null -> PollResult(myVote, countVotes(news.id, poll.options.size))
            poll.closed -> PollResult(null, countVotes(news.id, poll.options.size))
            else -> PollResult.NotVoted
        }
    }

    /**
     * Ovoz beradi (keyin o'zgartirib bo'lmaydi).
     * Server rad etsa (masalan, boshqa o'rnatishda allaqachon ovoz berilgan) joriy holat qayta o'qiladi.
     */
    suspend fun vote(news: News, option: Int): PollResult {
        val poll = requireNotNull(news.poll)
        return try {
            // Firestore oflayn yozuvni server tasdiqlaguncha kutadi: cheksiz "yuklanmoqda" bo'lmasin
            withTimeout(VOTE_TIMEOUT_MS) {
                votes(news.id).document(uid())
                    .set(mapOf(FIELD_OPTION to option, "at" to FieldValue.serverTimestamp()))
                    .await()
            }
            preferences.setMyVote(news.id, option)
            PollResult(option, countVotes(news.id, poll.options.size))
        } catch (_: FirebaseFirestoreException) {
            loadPoll(news)
        } catch (e: TimeoutCancellationException) {
            // Chaqiruvchi bekor qilinganidan farqlash uchun oddiy xatoga aylantiriladi
            throw IOException("Vote timed out", e)
        }
    }

    private suspend fun countVotes(newsId: String, optionCount: Int): List<Long> = coroutineScope {
        val votes = votes(newsId)
        (0 until optionCount).map { option ->
            async { votes.whereEqualTo(FIELD_OPTION, option).count().get(AggregateSource.SERVER).await().count }
        }.awaitAll()
    }

    private suspend fun uid(): String {
        auth.currentUser?.let { return it.uid }
        return checkNotNull(auth.signInAnonymously().await().user?.uid) { "Anonymous sign-in failed" }
    }

    private fun votes(newsId: String) = newsCollection.document(newsId).collection(VOTES)

    private fun latestQuery() = newsCollection.orderBy(FIELD_DATE, Query.Direction.DESCENDING).limit(LIMIT)

    private suspend fun readCache(): List<News>? = try {
        latestQuery().get(Source.CACHE).await().documents.mapNotNull(::parse)
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }

    private suspend fun publish(list: List<News>) {
        val sorted = list.sortedBy { it.date }
        if (preferences.lastSeenNow() == null) {
            NewsReadState.initialLastSeen(sorted)?.let { preferences.advanceLastSeen(it) }
        }
        _news.value = sorted
    }

    private fun parse(doc: DocumentSnapshot): News? =
        NewsDocumentParser.parse(doc.id, doc.data.orEmpty(), doc.getTimestamp(FIELD_DATE)?.toDate()?.time)

    private companion object {
        const val TAG = "NewsRepository"
        const val COLLECTION = "news"
        const val VOTES = "votes"
        const val FIELD_DATE = "date"
        const val FIELD_OPTION = "option"
        const val LIMIT = 30L
        const val MIN_REFRESH_INTERVAL_MS = 10 * 60 * 1000L
        const val FULL_SYNC_INTERVAL_MS = 24 * 60 * 60 * 1000L
        const val VOTE_TIMEOUT_MS = 15_000L
    }
}
