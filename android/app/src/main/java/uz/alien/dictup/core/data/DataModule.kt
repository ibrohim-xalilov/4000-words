package uz.alien.dictup.core.data

import android.content.Context
import android.content.res.AssetManager
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import uz.alien.dictup.core.data.repository.CourseRepository
import uz.alien.dictup.core.data.repository.OfflineCourseRepository
import uz.alien.dictup.core.data.repository.OfflineProgressRepository
import uz.alien.dictup.core.data.repository.ProgressRepository

@Module
@InstallIn(SingletonComponent::class)
abstract class DataModule {

    @Binds
    abstract fun bindCourseRepository(impl: OfflineCourseRepository): CourseRepository

    @Binds
    abstract fun bindProgressRepository(impl: OfflineProgressRepository): ProgressRepository

    companion object {
        @Provides
        fun provideAssetManager(@ApplicationContext context: Context): AssetManager = context.assets
    }
}
