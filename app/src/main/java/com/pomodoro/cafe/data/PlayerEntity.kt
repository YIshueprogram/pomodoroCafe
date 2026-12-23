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
    val totalFocusMinutes: Int = 0,
    /** 不足 1 分钟的专注秒数余量，累积满 60 秒再结算 1 点经验，保证经验与实际时长严格一致 */
    val expRemainderSeconds: Int = 0
)
