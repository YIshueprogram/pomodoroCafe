package com.pomodoro.cafe.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 一次专注记录：用于统计「今日学了多久」以及历史每日学习时长。
 * dateKey 格式为本地日期 yyyy-MM-dd，方便按天聚合。
 */
@Entity(tableName = "focus_session")
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateKey: String,
    val durationMinutes: Int,
    val completedAt: Long = System.currentTimeMillis()
)
