package com.pomodoro.cafe.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** 日记 */
@Entity(tableName = "diaries")
data class DiaryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val content: String,
    val mood: Int = 3, // 1-5 心情等级
    val createdAt: Long = System.currentTimeMillis()
)
