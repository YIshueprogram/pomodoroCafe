package com.pomodoro.cafe.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CardDao {
    @Query("SELECT * FROM cards ORDER BY rarity DESC, cardId ASC")
    fun getAll(): Flow<List<CardEntity>>

    @Query("SELECT * FROM cards")
    suspend fun getAllOnce(): List<CardEntity>

    @Query("SELECT * FROM cards WHERE obtained = 1 ORDER BY obtainedAt DESC")
    fun getObtained(): Flow<List<CardEntity>>

    @Query("SELECT * FROM cards WHERE obtained = 0 ORDER BY cardId ASC")
    suspend fun getUnobtained(): List<CardEntity>

    @Query("SELECT COUNT(*) FROM cards")
    suspend fun totalCount(): Int

    @Query("SELECT COUNT(*) FROM cards WHERE obtained = 1")
    suspend fun obtainedCount(): Int

    @Query("SELECT * FROM cards WHERE isCustom = 1 ORDER BY cardId DESC")
    fun getCustom(): Flow<List<CardEntity>>

    @Query("SELECT MAX(cardId) FROM cards")
    suspend fun maxCardId(): Int?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(cards: List<CardEntity>)

    @Update
    suspend fun update(card: CardEntity)

    @Delete
    suspend fun delete(card: CardEntity)

    @Query("UPDATE cards SET obtained = 1, obtainedAt = :time WHERE cardId = :id")
    suspend fun markObtained(id: Int, time: Long)
}
