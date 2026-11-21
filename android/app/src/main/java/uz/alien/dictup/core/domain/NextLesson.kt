package uz.alien.dictup.core.domain

import uz.alien.dictup.core.model.Course

/** "Keyingi dars" qayerdan davom etadi. */
sealed interface NextLessonTarget {
    /** Shu bo'lim ochiladi va undagi birinchi tugallanmagan unit avtomatik ochiladi. */
    data class Part(val course: Course, val part: Int) : NextLessonTarget

    /** Hamma darslar 100%: test sahifasiga yo'naltiriladi. */
    data object AllCompleted : NextLessonTarget
}

/**
 * Eski ilova qoidasi: oxirgi ochilgan to'plamda tugallanmagan bo'lim bo'lsa o'sha to'plam,
 * aks holda ikkinchisi. Bo'lim sifatida oxirgi ochilgan bo'lim olinadi (Beginner'da yo'q bo'lsa 0).
 *
 * @param partProgress har bir to'plam bo'limlari foizlari
 */
object NextLesson {

    fun resolve(lastCourseId: Int, lastPart: Int, partProgress: Map<Course, List<Int>>): NextLessonTarget {
        fun incomplete(course: Course) = partProgress[course].orEmpty().any { it < 100 }

        val last = Course.fromId(lastCourseId) ?: Course.BEGINNER
        val other = if (last == Course.BEGINNER) Course.ESSENTIAL else Course.BEGINNER
        val course = when {
            incomplete(last) -> last
            incomplete(other) -> other
            else -> return NextLessonTarget.AllCompleted
        }
        val part = if (course.isValidPart(lastPart)) lastPart else 0
        return NextLessonTarget.Part(course, part)
    }

    /**
     * To'plam ichida birinchi tugallanmagan unit (Pick ekranidagi "Davom etish"):
     * avval joriy bo'lim, so'ng keyingilari, oxirida oldingilari.
     *
     * @param unitProgress bo'lim -> unitlar foizlari
     * @return (bo'lim, unit) yoki hammasi 100% bo'lsa null
     */
    fun firstIncompleteUnit(startPart: Int, unitProgress: List<List<Int>>): Pair<Int, Int>? {
        val order = (startPart until unitProgress.size) + (0 until startPart.coerceAtMost(unitProgress.size))
        for (part in order) {
            val unit = unitProgress[part].indexOfFirst { it < 100 }
            if (unit != -1) return part to unit
        }
        return null
    }
}
