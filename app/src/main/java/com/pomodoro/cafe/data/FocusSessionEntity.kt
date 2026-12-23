package com.pomodoro.cafe.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 一次专注增量记录：按实际专注秒数存储，用于精确统计每日学习时长。
 * dateKey 格式为本地日期 yyyy-MM-dd，方便按天聚合；跨午夜时按完成时刻归属当天。
 */
@Entity(tableName = "focus_session")
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateKey: String,
    val durationSeconds: Int,
    val completedAt: Long = System.currentTimeMillis()
)
