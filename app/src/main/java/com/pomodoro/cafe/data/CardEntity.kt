package com.pomodoro.cafe.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** 二次元卡片：卡包里的卡，用占位图，后续可自行截图替换 */
@Entity(tableName = "cards")
data class CardEntity(
    @PrimaryKey val cardId: Int,
    val name: String,
    val rarity: Int,        // 1=N 2=R 3=SR 4=SSR
    val imagePath: String,  // assets 内占位图路径，或本地文件路径
    val obtained: Boolean = false, // 是否已抽到
    val obtainedAt: Long = 0
)
