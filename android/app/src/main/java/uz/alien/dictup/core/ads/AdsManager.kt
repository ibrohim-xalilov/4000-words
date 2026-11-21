package uz.alien.dictup.core.ads

import android.app.Activity
import android.content.Context
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import uz.alien.dictup.BuildConfig
import uz.alien.dictup.core.common.AppLog
import uz.alien.dictup.core.common.ApplicationScope
import uz.alien.dictup.core.common.IoDispatcher
import kotlinx.coroutines.CoroutineDispatcher
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

/** Hikoya uchun reklama taklifi: dialogda "Bugun: [shownToday] / 3" ko'rsatiladi. */
data class StoryAdOffer(val shownToday: Int)

/**
 * AdMob reklamalari (kuniga har turdan ko'pi bilan 3 ta, qarang: [AdQuotaState]):
 *  - interstitial: test natijasidan oldin;
 *  - rewarded: hikoyani o'qish rejimi, ko'rilgach o'sha hikoya bugun reklamasiz ochiladi.
 * Reklamalar oldindan yuklanadi; tayyor bo'lmasa foydalanuvchi kutdirilmaydi.
 * Faqat asosiy oqimdan chaqiriladi (AdMob talabi).
 */
@Singleton
class AdsManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val quota: AdQuotaStore,
    @ApplicationScope private val scope: CoroutineScope,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {

    private var interstitial: InterstitialAd? = null
    private var interstitialLoading = false
    private var rewarded: RewardedAd? = null
    private var rewardedLoading = false

    /** Ilova ochilganda, fonda (SDK ishga tushishi asosiy oqimni band qilmasin). */
    fun initialize() {
        scope.launch(ioDispatcher) { MobileAds.initialize(context) }
    }

    // ---------------- Interstitial ----------------

    fun preloadInterstitial() {
        if (interstitial != null || interstitialLoading) return
        scope.launch(Dispatchers.Main.immediate) {
            if (!quota.state(AdKind.Interstitial).canShow(quota.today())) return@launch
            if (interstitial != null || interstitialLoading) return@launch
            interstitialLoading = true
            InterstitialAd.load(
                context, BuildConfig.AD_INTERSTITIAL_ID, AdRequest.Builder().build(),
                object : InterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: InterstitialAd) {
                        interstitialLoading = false
                        interstitial = ad
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        interstitialLoading = false
                        AppLog.d(TAG) { "interstitial: ${error.message}" }
                    }
                },
            )
        }
    }

    /** Limit qolgan va reklama tayyor bo'lsa ko'rsatadi; yopilganda (yoki ko'rsatilmasa darhol) qaytadi. */
    suspend fun showInterstitial(activity: Activity) {
        val ad = interstitial ?: return
        if (!quota.state(AdKind.Interstitial).canShow(quota.today())) return
        interstitial = null
        suspendCancellableCoroutine { continuation ->
            ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdShowedFullScreenContent() {
                    scope.launch { quota.update(AdKind.Interstitial) { it.afterShown(quota.today()) } }
                }

                override fun onAdDismissedFullScreenContent() {
                    if (continuation.isActive) continuation.resume(Unit)
                }

                override fun onAdFailedToShowFullScreenContent(error: AdError) {
                    if (continuation.isActive) continuation.resume(Unit)
                }
            }
            ad.show(activity)
        }
    }

    // ---------------- Rewarded (hikoya) ----------------

    fun preloadRewarded() {
        if (rewarded != null || rewardedLoading) return
        scope.launch(Dispatchers.Main.immediate) {
            if (!quota.state(AdKind.StoryRewarded).canShow(quota.today())) return@launch
            if (rewarded != null || rewardedLoading) return@launch
            rewardedLoading = true
            RewardedAd.load(
                context, BuildConfig.AD_REWARDED_ID, AdRequest.Builder().build(),
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedAd) {
                        rewardedLoading = false
                        rewarded = ad
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        rewardedLoading = false
                        AppLog.d(TAG) { "rewarded: ${error.message}" }
                    }
                },
            )
        }
    }

    /**
     * Hikoyani ochishdan oldin reklama taklif qilinadimi.
     * null: darhol ochiladi (bugun reklama evaziga ochilgan, limit tugagan yoki reklama tayyor emas).
     */
    suspend fun storyOffer(storyKey: String): StoryAdOffer? {
        val today = quota.today()
        val state = quota.state(AdKind.StoryRewarded)
        if (state.isUnlocked(storyKey, today) || !state.canShow(today)) return null
        if (rewarded == null) {
            preloadRewarded()
            return null
        }
        return StoryAdOffer(state.shownToday(today))
    }

    enum class RewardedOutcome {
        /** Oxirigacha ko'rildi: hikoya ochiladi va bugun ochiq qoladi. */
        Rewarded,

        /** Oxirigacha ko'rilmay yopildi: hikoya ochilmaydi. */
        Skipped,

        /** Ko'rsatib bo'lmadi: foydalanuvchi aybdor emas, hikoya ochiladi. */
        Unavailable,
    }

    suspend fun showStoryAd(activity: Activity, storyKey: String): RewardedOutcome {
        val ad = rewarded ?: return RewardedOutcome.Unavailable
        rewarded = null
        val outcome = suspendCancellableCoroutine { continuation ->
            var earned = false
            ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    if (continuation.isActive) {
                        continuation.resume(if (earned) RewardedOutcome.Rewarded else RewardedOutcome.Skipped)
                    }
                }

                override fun onAdFailedToShowFullScreenContent(error: AdError) {
                    if (continuation.isActive) continuation.resume(RewardedOutcome.Unavailable)
                }
            }
            ad.show(activity) { earned = true }
        }
        if (outcome == RewardedOutcome.Rewarded) {
            val today = quota.today()
            quota.update(AdKind.StoryRewarded) { it.afterShown(today).afterUnlock(storyKey, today) }
        }
        preloadRewarded()
        return outcome
    }

    private companion object {
        const val TAG = "AdsManager"
    }
}
