package uz.alien.dictup.core.model

/** Bitta dars (unit) manzili. Faqat [of] orqali yaratiladi, shuning uchun doim to'g'ri. */
@ConsistentCopyVisibility
data class UnitRef private constructor(
    val course: Course,
    val part: Int,
    val unit: Int,
) {
    companion object {
        fun of(course: Course, part: Int, unit: Int): UnitRef? =
            if (course.isValidPart(part) && course.isValidUnit(unit)) UnitRef(course, part, unit) else null

        fun of(courseId: Int, part: Int, unit: Int): UnitRef? =
            Course.fromId(courseId)?.let { of(it, part, unit) }
    }
}
