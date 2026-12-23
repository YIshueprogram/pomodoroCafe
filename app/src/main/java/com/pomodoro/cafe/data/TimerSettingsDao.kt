package com.pomodoro.cafe.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TimerSettingsDao {
    @Query("SELECT * FROM timer_settings WHERE id = 0")
    fun getSettings(): Flow<TimerSettingsEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(settings: TimerSettingsEntity)
}
