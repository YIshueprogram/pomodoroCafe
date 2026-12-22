package com.pomodoro.cafe.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DiaryDao {
    @Query("SELECT * FROM diaries ORDER BY createdAt DESC")
    fun getAll(): Flow<List<DiaryEntity>>

    @Insert
    suspend fun insert(diary: DiaryEntity): Long

    @Delete
    suspend fun delete(diary: DiaryEntity)
}
