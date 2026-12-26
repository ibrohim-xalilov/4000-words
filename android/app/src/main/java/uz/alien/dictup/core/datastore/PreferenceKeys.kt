package uz.alien.dictup.core.datastore

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey

/**
 * Barcha saqlanadigan sozlamalar kalitlari. Nomlar eski ilovadan, O'ZGARTIRILMAYDI:
 * yangilangan foydalanuvchida qiymatlar aynan shu nomlar bilan turibdi.
 */
object PreferenceKeys {

    /** DataStore fayli (eski ilovada ham `data_store`). */
    const val DATA_STORE_NAME = "data_store"

    /** Eski SharedPreferences fayli: bir marta DataStore'ga ko'chiriladi va o'chiriladi. */
    const val LEGACY_SHARED_PREFS_NAME = "SHARED_PREFS"

    // ---- Ma'lumotlar (seed, sinxron, eski bazadan ko'chirish)
    val IS_LEGACY_DB_MIGRATED = booleanPreferencesKey("is_legacy_db_migrated")

    /** Har bir qism uchun oxirgi qo'llangan sha256: `path=hash` qatorlari. */
    val DIST_PART_HASHES = stringPreferencesKey("dist_v1_part_hashes")

    fun seedVersion(name: String) = doublePreferencesKey(name)

    // ---- Ekranlar (keyingi bosqichlarda ishlatiladi)
    val WELCOME_SEEN_VERSION = intPreferencesKey("WELCOME_SEEN_VERSION")
    val LAST_COLLECTION = intPreferencesKey("LAST_COLLECTION")
    val LAST_PART = intPreferencesKey("LAST_PART")
    val LAST_COLLECTION_ID = intPreferencesKey("LAST_COLLECTION_ID")

    /**
     * Select ekranida har to'plamning oxirgi bo'limi. Eskisida kalit xato yasalgani uchun
     * hech qachon tiklanmasdi (qarang: [OBSOLETE_KEY_PREFIXES]); endi yangi nom bilan ishlaydi.
     */
    fun selectLastPart(collection: Int) = intPreferencesKey("SELECT_LAST_PART_$collection")

    // ---- Sozlamalar
    val TTS_PITCH = floatPreferencesKey("tts_pitch")
    val TTS_SPEED = floatPreferencesKey("tts_speed")
    val IS_SFX_AVAILABLE = booleanPreferencesKey("is_sfx_available")
    val IS_BG_MUSIC_AVAILABLE = booleanPreferencesKey("is_bg_music_available")

    // ---- Yangiliklar (eskisida SHARED_PREFS da edi, ko'chirish bilan shu yerga keladi)
    /** Oxirgi ko'rilgan yangilik vaqti: undan keyingilari o'qilmagan. */
    val NEWS_LAST_SEEN = longPreferencesKey("news_last_seen")

    /** Oxirgi to'liq yangilash (tahrir va o'chirishlar ham olinadi) vaqti. */
    val NEWS_LAST_FULL_SYNC = longPreferencesKey("news_last_full_sync")

    /** Yangi xabar haqida bildirishnoma (yozilmagan bo'lsa yoqilgan). */
    val NEWS_NOTIFICATIONS = booleanPreferencesKey("news_notifications")

    /** Oxirgi muvaffaqiyatli obuna holati: `mavzu:true|false`. */
    val NEWS_SYNCED_TOPIC = stringPreferencesKey("news_synced_topic")

    /** Yangiliklar ekranidagi "bildirishnoma yuboraylikmi" savoliga javob berilgan. */
    val NEWS_NOTIFICATIONS_ASKED = booleanPreferencesKey("news_notifications_asked")

    /** So'rovnomadagi o'z ovozi (variant raqami). */
    fun newsVote(newsId: String) = intPreferencesKey("news_vote_$newsId")

    /**
     * Eski ilovada yozilgan, lekin endi hech qayerda o'qilmaydigan kalitlar.
     * Ko'chirishdan keyin o'chiriladi.
     */
    val OBSOLETE_KEYS = setOf(
        "INSETS_LEFT", "INSETS_TOP", "INSETS_RIGHT", "INSETS_BOTTOM",
        "IS_FIRST_TIME",
        "last_shown_ad_time", "daily_shown_add_count",
        "username", "last_sync_time", "quiz_lang", "quiz_variant_count",
        // Endi seed qilinmaydigan hikoyalar (ilova ichidagi fayllarda faqat bo'sh belgilar bor edi)
        "local_story_version_en_beginner",
        "local_native_story_version_en_beginner",
        "local_native_story_version_en_essential",
    )

    /** Eski, endi ishlatilmaydigan kalitlar oilalari (prefiks bo'yicha). */
    val OBSOLETE_KEY_PREFIXES = listOf(
        // Server versiyalari: eski kesh mexanizmi olib tashlangan
        "word_version_", "story_version_", "native_word_version_", "native_story_version_",
        // Eski SelectViewModel'dagi xato: kalitga StateFlow obyekti yozilib ketgan
        "LAST_PART_ID_",
    )
}
