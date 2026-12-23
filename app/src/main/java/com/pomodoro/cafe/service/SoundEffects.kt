package com.pomodoro.cafe.service

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.pomodoro.cafe.R

/**
 * 轻盈的 UI 提示音播放器（SoundPool 低延迟，适合短促的升级/结束音效）。
 * 在 Application 启动时预加载，点击「结束」或经验升级时即时播放。
 */
object SoundEffects {

    private var pool: SoundPool? = null
    private var levelUpId = 0

    fun init(context: Context) {
        if (pool != null) return
        try {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val p = SoundPool.Builder()
                .setMaxStreams(3)
                .setAudioAttributes(attrs)
                .build()
            levelUpId = p.load(context.applicationContext, R.raw.level_up, 1)
            pool = p
        } catch (_: Exception) { }
    }

    /** 播放轻盈的升级/结束提示音 */
    fun playLevelUp() {
        if (levelUpId == 0) return
        try {
            pool?.play(levelUpId, 0.75f, 0.75f, 1, 0, 1f)
        } catch (_: Exception) { }
    }

    fun release() {
        try { pool?.release() } catch (_: Exception) { }
        pool = null
        levelUpId = 0
    }
}
