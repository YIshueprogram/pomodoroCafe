package com.pomodoro.cafe.service

import android.content.Context
import com.pomodoro.cafe.domain.Phase
import com.pomodoro.cafe.domain.TimerEngine
import com.pomodoro.cafe.domain.TimerSnapshot
import com.pomodoro.cafe.domain.TimerStatus
import org.json.JSONObject

/**
 * 计时状态持久化：把引擎快照写入 SharedPreferences。
 * 进程被系统杀掉 / 手机重启后，用真实时间戳补算流逝时间，保证后台计时不暂停、不丢进度。
 */
object TimerPersistence {
    private const val PREF_NAME = "timer_persistence"
    private const val KEY_SNAPSHOT = "snapshot"

    fun save(context: Context, engine: TimerEngine) {
        val s = engine.snapshot()
        val json = JSONObject().apply {
            put("phase", s.phase.name)
            put("status", s.status.name)
            put("totalSeconds", s.totalSeconds)
            put("remainingMs", s.remainingMs)
            put("lastRealMs", s.lastRealMs)
            put("completedFocusCount", s.completedFocusCount)
            put("targetCycles", s.targetCycles)
            put("cycleCompleted", s.cycleCompleted)
            put("focusCount", s.focusCount)
        }
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SNAPSHOT, json.toString())
            .apply()
    }

    /** 恢复引擎状态并补算真实流逝时间；返回是否发生了阶段完成 */
    fun restore(context: Context, engine: TimerEngine): Boolean {
        val raw = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_SNAPSHOT, null) ?: return false
        return try {
            val json = JSONObject(raw)
            val snap = TimerSnapshot(
                phase = Phase.valueOf(json.getString("phase")),
                status = TimerStatus.valueOf(json.getString("status")),
                totalSeconds = json.getInt("totalSeconds"),
                remainingMs = json.getLong("remainingMs"),
                lastRealMs = json.getLong("lastRealMs"),
                completedFocusCount = json.getInt("completedFocusCount"),
                targetCycles = json.getInt("targetCycles"),
                cycleCompleted = json.getBoolean("cycleCompleted"),
                focusCount = json.getInt("focusCount")
            )
            engine.restore(snap)
        } catch (_: Exception) {
            false
        }
    }
}
