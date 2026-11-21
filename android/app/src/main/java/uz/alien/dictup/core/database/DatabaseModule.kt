package uz.alien.dictup.core.database

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import uz.alien.dictup.core.database.dao.ScoreDao
import uz.alien.dictup.core.database.dao.StoryDao
import uz.alien.dictup.core.database.dao.WordDao
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, AppDatabase.NAME).build()

    @Provides
    fun provideWordDao(database: AppDatabase): WordDao = database.wordDao()

    @Provides
    fun provideStoryDao(database: AppDatabase): StoryDao = database.storyDao()

    @Provides
    fun provideScoreDao(database: AppDatabase): ScoreDao = database.scoreDao()
}
