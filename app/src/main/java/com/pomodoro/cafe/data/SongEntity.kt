package com.pomodoro.cafe.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** 导入的本地歌曲 */
@Entity(tableName = "songs")
data class SongEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val artist: String = "未知艺术家",
    val localPath: String,          // 拷贝到应用私有目录后的路径
    val durationMs: Long = 0,
    val addedAt: Long = System.currentTimeMillis()
)
