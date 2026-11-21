package uz.alien.dictup.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/*
 * DIQQAT: jadval va ustunlar (nomi, turi, tartibi) eski ilova bazasi bilan AYNAN bir xil
 * bo'lishi shart: Room sxema xeshini tekshiradi, mos kelmasa yangilangan foydalanuvchida
 * ilova ochilmaydi. O'zgartirish faqat yangi DB versiyasi + Migration bilan.
 * Tekshiruv: AppDatabaseSchemaTest.
 */

@Entity(tableName = "words")
data class WordEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val word: String,
    val transcription: String = "",
    val type: String = "",
    val definition: String = "",
    val sentence: String = "",
    val collectionId: Int,
    val partId: Int,
    val unitId: Int,
)

@Entity(tableName = "stories")
data class StoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val content: String = "",
    val collectionId: Int,
    val partId: Int,
    val unitId: Int,
)

@Entity(tableName = "native_words")
data class NativeWordEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val word: String,
    val transcription: String = "",
    val type: String = "",
    val definition: String = "",
    val sentence: String = "",
    val collectionId: Int,
    val partId: Int,
    val unitId: Int,
    val nativeLanguage: String,
)

/** Eski ilovadan qolgan jadval: hozir o'qilmaydi va yozilmaydi, faqat sxema mosligi uchun. */
@Entity(tableName = "native_stories")
data class NativeStoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val content: String = "",
    val collectionId: Int,
    val partId: Int,
    val unitId: Int,
    val nativeLanguage: String,
)

/** Foydalanuvchi progressi. `id` = `nativeWordId` = so'z ID'si. */
@Entity(tableName = "scores")
data class ScoreEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val collectionId: Int,
    val partId: Int,
    val unitId: Int,
    val nativeWordId: Int,
    val correctCount: Int = 0,
    val incorrectCount: Int = 0,
)
