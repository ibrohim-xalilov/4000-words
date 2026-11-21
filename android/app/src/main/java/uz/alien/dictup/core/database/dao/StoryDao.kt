package uz.alien.dictup.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import uz.alien.dictup.core.database.entity.StoryEntity

@Dao
interface StoryDao {

    @Upsert
    suspend fun upsertStories(stories: List<StoryEntity>)

    @Query("SELECT * FROM stories WHERE collectionId = :collectionId AND partId = :partId AND unitId = :unitId ORDER BY id")
    suspend fun getUnitStories(collectionId: Int, partId: Int, unitId: Int): List<StoryEntity>

    @Query("DELETE FROM stories WHERE collectionId = :collectionId AND partId = :partId AND unitId = :unitId")
    suspend fun deleteUnitStories(collectionId: Int, partId: Int, unitId: Int)

    /** Unit hikoyalarini to'liq almashtiradi (server sinxroni). */
    @Transaction
    suspend fun replaceUnitStories(collectionId: Int, partId: Int, unitId: Int, stories: List<StoryEntity>) {
        deleteUnitStories(collectionId, partId, unitId)
        upsertStories(stories)
    }
}
