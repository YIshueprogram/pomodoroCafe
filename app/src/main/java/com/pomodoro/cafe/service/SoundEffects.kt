package com.pomodoro.cafe.service

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.pomodoro.cafe.R

/**
 * 轻盈的电子/UI 提示音播放器（SoundPool 低延迟，适合短促的提示音效）。
 * 在 Application 启动时预加载，使用 OnLoadCompleteListener 保证「加载完成后才播放」，
 * 避免首次点击时样本尚未解码导致的静默无声。
 * 走媒体音量通道（USAGE_GAME），不受通知静音影响。
 *
 * 三个音效：
 * - timer_start    : 开始计时（仿 p3R 电子风格）
 * - level_up       : 结束本次 / 经验升级（轻盈钢片琴上行琶音）
 * - phase_complete : 阶段到点提醒休息 / 开始专注（p3R 电子感）
 */
object SoundEffects {

    private var pool: SoundPool? = null
    private var startId = 0
    private var levelUpId = 0
    private var phaseCompleteId = 0

    // 加载完成标记，以及「加载完再补播」的待播标记
    private var startLoaded = false
    private var levelUpLoaded = false
    private var phaseCompleteLoaded = false
    private var pendingStart = false
    private var pendingLevelUp = false
    private var pendingPhaseComplete = false

    fun init(context: Context) {
        if (pool != null) return
        try {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val p = SoundPool.Builder()
                .setMaxStreams(5)
                .setAudioAttributes(attrs)
                .build()
            p.setOnLoadCompleteListener { soundPool, sampleId, status ->
                if (status != 0) return@setOnLoadCompleteListener
                when (sampleId) {
                    startId -> {
                        startLoaded = true
                        if (pendingStart) { pendingStart = false; soundPool.play(startId, 0.95f, 0.95f, 1, 0, 1f) }
                    }
                    levelUpId -> {
                        levelUpLoaded = true
                        if (pendingLevelUp) { pendingLevelUp = false; soundPool.play(levelUpId, 0.95f, 0.95f, 1, 0, 1f) }
                    }
                    phaseCompleteId -> {
                        phaseCompleteLoaded = true
                        if (pendingPhaseComplete) { pendingPhaseComplete = false; soundPool.play(phaseCompleteId, 0.95f, 0.95f, 1, 0, 1f) }
                    }
                }
            }
            startId = p.load(context.applicationContext, R.raw.timer_start, 1)
            levelUpId = p.load(context.applicationContext, R.raw.level_up, 1)
            phaseCompleteId = p.load(context.applicationContext, R.raw.phase_complete, 1)
            pool = p
        } catch (_: Exception) { }
    }

    private fun play(id: Int, loaded: Boolean, onQueue: () -> Unit, volume: Float = 0.95f) {
        if (id == 0) return
        if (loaded) {
            try { pool?.play(id, volume, volume, 1, 0, 1f) } catch (_: Exception) { }
        } else {
            onQueue() // 尚未解码完成，排队等加载好后补播
        }
    }

    /** 开始计时：仿 p3R 电子风格启动音效 */
    fun playStart() {
        play(startId, startLoaded, { pendingStart = true })
    }

    /** 播放轻盈的升级 / 结束提示音 */
    fun playLevelUp() {
        play(levelUpId, levelUpLoaded, { pendingLevelUp = true })
    }

    /** 播放 p3R 电子感阶段完成提示音（提醒休息 / 开始专注） */
    fun playPhaseComplete() {
        play(phaseCompleteId, phaseCompleteLoaded, { pendingPhaseComplete = true })
    }

    fun release() {
        try { pool?.release() } catch (_: Exception) { }
        pool = null
        startId = 0
        levelUpId = 0
        phaseCompleteId = 0
        startLoaded = false
        levelUpLoaded = false
        phaseCompleteLoaded = false
        pendingStart = false
        pendingLevelUp = false
        pendingPhaseComplete = false
    }
}
