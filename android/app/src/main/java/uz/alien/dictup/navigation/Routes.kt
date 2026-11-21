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

@Serializable
data object SettingsRoute

@Serializable
data object AboutRoute

@Serializable
data object NewsRoute
