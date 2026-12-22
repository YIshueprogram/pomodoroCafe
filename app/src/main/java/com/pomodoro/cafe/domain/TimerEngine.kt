package com.pomodoro.cafe.domain

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** 计时阶段 */
enum class Phase {
    FOCUS, SHORT_BREAK, LONG_BREAK;

    fun label(): String = when (this) {
        FOCUS -> "专注"
        SHORT_BREAK -> "短休息"
        LONG_BREAK -> "长休息"
    }
}

/** 计时器运行状态 */
enum class TimerStatus {
    IDLE, RUNNING, PAUSED
}

/**
 * 计时状态：单一数据源，UI 通过 StateFlow 订阅。
 * 借鉴 Pomidori 的纯 Kotlin 引擎设计，与前台 Service 解耦。
 */
data class TimerState(
    val phase: Phase = Phase.FOCUS,
    val status: TimerStatus = TimerStatus.IDLE,
    val totalSeconds: Int = 25 * 60,      // 当前阶段总时长（秒）
    val remainingSeconds: Int = 25 * 60,  // 剩余秒数
    val completedFocusCount: Int = 0,     // 已完成的专注次数（本轮）
)

class TimerEngine(
    private val focusSeconds: Int = 25 * 60,
    private val shortBreakSeconds: Int = 5 * 60,
    private val longBreakSeconds: Int = 15 * 60,
    private val longBreakEvery: Int = 4
) {
    private val _state = MutableStateFlow(TimerState())
    val state: StateFlow<TimerState> = _state.asStateFlow()

    /** 专注阶段完成事件（供 ViewModel 结算经验/卡包） */
    private val _focusCompleted = MutableStateFlow(0L)
    val focusCompleted: StateFlow<Long> = _focusCompleted.asStateFlow()

    private var focusCount = 0

    /** 切换运行/暂停 */
    fun toggle() {
        val s = _state.value
        _state.value = when (s.status) {
            TimerStatus.RUNNING -> s.copy(status = TimerStatus.PAUSED)
            else -> s.copy(status = TimerStatus.RUNNING)
        }
    }

    fun start() {
        _state.value = _state.value.copy(status = TimerStatus.RUNNING)
    }

    fun pause() {
        _state.value = _state.value.copy(status = TimerStatus.PAUSED)
    }

    fun reset() {
        _state.value = TimerState(
            phase = _state.value.phase,
            totalSeconds = currentPhaseSeconds(),
            remainingSeconds = currentPhaseSeconds()
        )
    }

    /** 每秒调用一次（由 Service 驱动） */
    fun tick(): Boolean {
        val s = _state.value
        if (s.status != TimerStatus.RUNNING) return false
        val remaining = s.remainingSeconds - 1
        return if (remaining <= 0) {
            onPhaseComplete()
            true
        } else {
            _state.value = s.copy(remainingSeconds = remaining)
            false
        }
    }

    /** 阶段完成，切换到下一阶段 */
    private fun onPhaseComplete() {
        val s = _state.value
        when (s.phase) {
            Phase.FOCUS -> {
                focusCount++
                _focusCompleted.value = System.currentTimeMillis() // 通知专注完成
                val next = if (focusCount % longBreakEvery == 0) Phase.LONG_BREAK else Phase.SHORT_BREAK
                _state.value = s.copy(
                    phase = next,
                    remainingSeconds = phaseSeconds(next),
                    totalSeconds = phaseSeconds(next),
                    completedFocusCount = focusCount,
                    status = TimerStatus.IDLE
                )
            }
            else -> {
                _state.value = s.copy(
                    phase = Phase.FOCUS,
                    remainingSeconds = phaseSeconds(Phase.FOCUS),
                    totalSeconds = phaseSeconds(Phase.FOCUS),
                    status = TimerStatus.IDLE
                )
            }
        }
    }

    /** 跳到下一阶段（跳过按钮） */
    fun skip() {
        onPhaseComplete()
    }

    /** 手动切换到指定阶段 */
    fun switchPhase(phase: Phase) {
        val s = _state.value
        _state.value = s.copy(
            phase = phase,
            remainingSeconds = phaseSeconds(phase),
            totalSeconds = phaseSeconds(phase),
            status = TimerStatus.IDLE
        )
    }

    private fun currentPhaseSeconds(): Int = phaseSeconds(_state.value.phase)

    private fun phaseSeconds(phase: Phase): Int = when (phase) {
        Phase.FOCUS -> focusSeconds
        Phase.SHORT_BREAK -> shortBreakSeconds
        Phase.LONG_BREAK -> longBreakSeconds
    }
}
