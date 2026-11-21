package uz.alien.dictup.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import uz.alien.dictup.core.database.dao.ScoreDao
import uz.alien.dictup.core.database.dao.StoryDao
import uz.alien.dictup.core.database.dao.WordDao
import uz.alien.dictup.core.database.entity.NativeStoryEntity
import uz.alien.dictup.core.database.entity.NativeWordEntity
import uz.alien.dictup.core.database.entity.ScoreEntity
import uz.alien.dictup.core.database.entity.StoryEntity
import uz.alien.dictup.core.database.entity.WordEntity

/**
 * Eski ilova bazasi (`app_database`, v1). Versiyani oshirishda albatta Migration yoziladi:
 * destructive fallback ishlatilmaydi, chunki `scores` foydalanuvchi progressi.
 */
@Database(
    entities = [
        WordEntity::class,
        StoryEntity::class,
        NativeWordEntity::class,
        NativeStoryEntity::class,
        ScoreEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun wordDao(): WordDao
    abstract fun storyDao(): StoryDao
    abstract fun scoreDao(): ScoreDao

    companion object {
        const val NAME = "app_database"
    }
}
