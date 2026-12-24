package com.pomodoro.cafe.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** 二次元卡片：卡包里的卡，用占位图，后续可自行截图替换；也支持用户自制 UR 传说卡 */
@Entity(tableName = "cards")
data class CardEntity(
    @PrimaryKey val cardId: Int,
    val name: String,
    val rarity: Int,        // 1=N 2=R 3=SR 4=SSR 5=UR（用户自制）
    val imagePath: String,  // assets 内占位图路径，或本地文件路径
    val obtained: Boolean = false, // 是否已抽到
    val obtainedAt: Long = 0,
    val series: String = "",       // 用户自制卡填写的作品/IP（内置卡留空，走 CardCatalog 映射）
    val genre: String = "",        // 用户自制卡填写的题材（内置卡留空，走 CardCatalog 映射）
    val isCustom: Boolean = false  // 是否用户自制卡
)
