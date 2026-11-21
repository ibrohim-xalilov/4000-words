package uz.alien.dictup.core.domain

import kotlinx.coroutines.flow.first
import uz.alien.dictup.core.data.repository.ProgressRepository
import uz.alien.dictup.core.datastore.AppPreferences
import uz.alien.dictup.core.model.Course
import javax.inject.Inject

/** `/next` havolasi: foydalanuvchi qayerdan davom etishi kerak. */
class ResolveNextLessonUseCase @Inject constructor(
    private val preferences: AppPreferences,
    private val progressRepository: ProgressRepository,
) {
    suspend operator fun invoke(): NextLessonTarget = NextLesson.resolve(
        lastCourseId = preferences.lastCollection(),
        lastPart = preferences.lastPart(),
        partProgress = Course.entries.associateWith { progressRepository.observePartProgress(it).first() },
    )
}
