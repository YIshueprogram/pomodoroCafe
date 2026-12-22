package com.pomodoro.cafe.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** 玩家状态：等级、经验、卡包数量 */
@Entity(tableName = "player")
data class PlayerEntity(
    @PrimaryKey val id: Int = 0,
    val level: Int = 1,
    val exp: Int = 0,
    val cardPacks: Int = 0,
    val totalFocusMinutes: Int = 0
)
