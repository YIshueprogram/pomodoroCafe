package com.pomodoro.cafe.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FocusSessionDao {
    @Query("SELECT * FROM focus_session ORDER BY completedAt ASC")
    fun getAll(): Flow<List<FocusSessionEntity>>

    @Query("SELECT COALESCE(SUM(durationMinutes), 0) FROM focus_session WHERE dateKey = :dateKey")
    fun totalMinutesOn(dateKey: String): Flow<Int>

    @Insert
    suspend fun insert(session: FocusSessionEntity)
}
