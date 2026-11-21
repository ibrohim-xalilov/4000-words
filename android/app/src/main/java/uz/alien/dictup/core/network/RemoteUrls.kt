package uz.alien.dictup.core.network

import uz.alien.dictup.BuildConfig

/** Serverdagi (Cloudflare R2) ochiq fayllar. */
object RemoteUrls {
    /**
     * So'z rasmi: so'z ID'si serverdagi `word_type_id` ga teng. Rasm bo'lmasa server 404 qaytaradi
     * va ekranda rasm o'rnida so'zning o'zi ko'rsatiladi.
     */
    fun wordPicture(wordId: Int): String = "${BuildConfig.R2_BASE_URL}pictures/$wordId.jpg"
}
