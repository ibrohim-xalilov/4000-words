package uz.alien.dictup.navigation

import uz.alien.dictup.core.model.Course

/**
 * `4000.uz` havolalari (sxemalar: `app`, `http`, `https`). Eski ilova bilan bir xil yo'llar
 * va parametrlar. `/statistics` va `/more_apps` olib tashlangan: ular noma'lum hisoblanadi.
 */
sealed interface DeepLink {
    /** `/lesson?c=&p=&u=&sn=`: unit sahifasi va hikoya raqami. */
    data class Lesson(val collection: Int, val part: Int, val unit: Int, val storyNumber: Int) : DeepLink
    data object NextLesson : DeepLink
    data object Test : DeepLink
    data object Settings : DeepLink
    data object Share : DeepLink
    data object Rate : DeepLink
    /** `/donate...`: havolaning o'zi brauzerda ochiladi. */
    data class Donate(val url: String) : DeepLink
    data object About : DeepLink
    /** Bildirishnoma bosildi (havolasi yo'q). */
    data object News : DeepLink

    companion object {
        const val HOST = "4000.uz"
        private val SCHEMES = setOf("app", "http", "https")

        /**
         * @param query `Uri.getQueryParameter` ga o'xshash: parametr qiymati yoki null
         * @return mos havola, noto'g'ri yoki noma'lum bo'lsa null
         */
        fun parse(
            scheme: String?,
            host: String?,
            path: String?,
            url: String,
            query: (String) -> String?,
        ): DeepLink? {
            if (scheme !in SCHEMES || !host.equals(HOST, ignoreCase = true)) return null
            val p = path.orEmpty()
            return when {
                p.startsWith("/lesson") -> parseLesson(query)
                p.startsWith("/next") -> NextLesson
                p.startsWith("/test") -> Test
                p.startsWith("/settings") -> Settings
                p.startsWith("/share") -> Share
                p.startsWith("/rate") -> Rate
                p.startsWith("/donate") -> Donate(url)
                p.startsWith("/about") -> About
                else -> null
            }
        }

        /** Eski qoidalar: to'plam noto'g'ri bo'lsa Beginner; bo'lim yoki unit noto'g'ri bo'lsa havola e'tiborsiz. */
        private fun parseLesson(query: (String) -> String?): Lesson? {
            fun int(name: String, default: Int) = query(name)?.toIntOrNull() ?: default
            var collection = int("c", -1)
            if (collection == -1) return null
            if (Course.fromId(collection) == null) collection = Course.BEGINNER.id
            val course = Course.fromId(collection) ?: return null
            val part = int("p", -1).takeIf(course::isValidPart) ?: return null
            val unit = int("u", -1).takeIf(course::isValidUnit) ?: return null
            val storyNumber = int("sn", 0).takeIf { it in 0 until Course.STORIES_PER_UNIT } ?: 0
            return Lesson(collection, part, unit, storyNumber)
        }
    }
}
