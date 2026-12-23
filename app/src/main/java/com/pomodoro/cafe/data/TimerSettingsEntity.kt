package com.pomodoro.cafe.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** 番茄钟自定义设置（单例，id=0） */
@Entity(tableName = "timer_settings")
data class TimerSettingsEntity(
    @PrimaryKey val id: Int = 0,
    val focusMinutes: Int = 25,      // 专注时长（分钟）
    val shortBreakMinutes: Int = 5,  // 短休息时长（分钟）
    val longBreakMinutes: Int = 15,  // 长休息时长（分钟）
    val cycles: Int = 4              // 循环次数（要完成的专注轮数）
)
