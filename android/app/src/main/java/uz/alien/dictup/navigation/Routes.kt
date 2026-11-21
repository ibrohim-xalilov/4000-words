package uz.alien.dictup.navigation

import kotlinx.serialization.Serializable

/*
 * Ekranlar manzillari. Route'da faqat ID'lar: ma'lumot ekranning o'zida repository'dan olinadi
 * (eskisidagidek katta ro'yxatlar intent orqali uzatilmaydi).
 */

@Serializable
data object HomeRoute

/** Har versiyada bir marta, Home ustida. */
@Serializable
data object WelcomeRoute

/**
 * @param unit berilsa, shu unit darhol ochiladi (deep link)
 * @param storyNumber [unit] bilan birga: ochiladigan hikoya
 * @param autoOpen "keyingi dars": bo'limdagi birinchi tugallanmagan unit ochiladi
 */
@Serializable
data class PickRoute(
    val collection: Int,
    val part: Int,
    val unit: Int? = null,
    val storyNumber: Int = 0,
    val autoOpen: Boolean = false,
)

@Serializable
data object SelectRoute

/** Unit darsi (so'zlar va hikoyalar). [storyNumber]: ochiladigan hikoya (deep link). */
@Serializable
data class LessonRoute(
    val collection: Int,
    val part: Int,
    val unit: Int,
    val storyNumber: Int = 0,
)

/** Hikoyani o'qish rejimi. */
@Serializable
data class StoryRoute(
    val collection: Int,
    val part: Int,
    val unit: Int,
    val storyId: Int,
)

/**
 * Test. Tanlangan unitlar bitta to'plamdan: [parts] va [units] bir xil uzunlikda, juft-juft.
 */
@Serializable
data class QuizRoute(
    val collection: Int,
    val parts: List<Int>,
    val units: List<Int>,
    val questionCount: Int,
)

@Serializable
data object SettingsRoute

@Serializable
data object AboutRoute

@Serializable
data object NewsRoute
