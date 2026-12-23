package com.pomodoro.cafe.domain

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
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

/** 一次专注完成事件：携带本次实际专注分钟数，供结算经验与统计 */
data class FocusCompleteEvent(
    val minutes: Int,
    val timestamp: Long
)

/**
 * 计时状态：单一数据源，UI 通过 StateFlow 订阅。
 * 借鉴 Pomidori 的纯 Kotlin 引擎设计，与前台 Service 解耦。
 */
data class TimerState(
    val phase: Phase = Phase.FOCUS,
    val status: TimerStatus = TimerStatus.IDLE,
    val totalSeconds: Int = 25 * 60,      // 当前阶段总时长（秒）
    val remainingSeconds: Int = 25 * 60,  // 剩余秒数
    val completedFocusCount: Int = 0,     // 本轮已完成的专注次数
    val targetCycles: Int = 4,            // 设定的循环次数（要完成的专注轮数）
    val cycleCompleted: Boolean = false,  // 本轮循环是否已全部完成
)

class TimerEngine(
    private var focusSeconds: Int = 25 * 60,
    private var shortBreakSeconds: Int = 5 * 60,
    private var longBreakSeconds: Int = 15 * 60,
    private val longBreakEvery: Int = 4
) {
    private val _state = MutableStateFlow(
        TimerState(
            totalSeconds = focusSeconds,
            remainingSeconds = focusSeconds,
            targetCycles = 4
        )
    )
    val state: StateFlow<TimerState> = _state.asStateFlow()

    /** 专注阶段完成事件（供 ViewModel 结算经验/卡包/统计，非粘性避免重复结算） */
    private val _focusCompleted = MutableSharedFlow<FocusCompleteEvent>(extraBufferCapacity = 4)
    val focusCompleted: SharedFlow<FocusCompleteEvent> = _focusCompleted

    /** 全部循环完成事件（供 ViewModel 提示） */
    private val _allCyclesCompleted = MutableSharedFlow<Long>(extraBufferCapacity = 4)
    val allCyclesCompleted: SharedFlow<Long> = _allCyclesCompleted

    private var focusCount = 0

    /**
     * 动态更新自定义时长与循环次数（由设置保存/启动时调用）。
     * 若当前处于静止状态，立即把当前阶段的显示时间同步为新时长。
     */
    fun updateSettings(
        focusMinutes: Int,
        shortBreakMinutes: Int,
        longBreakMinutes: Int,
        cycles: Int
    ) {
        focusSeconds = focusMinutes.coerceAtLeast(1) * 60
        shortBreakSeconds = shortBreakMinutes.coerceAtLeast(1) * 60
        longBreakSeconds = longBreakMinutes.coerceAtLeast(1) * 60
        val safeCycles = cycles.coerceIn(1, 99)

        val s = _state.value
        // 若原完成轮数已超过新的循环目标，则清零重新开始
        val newCount = if (s.completedFocusCount >= safeCycles) 0 else s.completedFocusCount
        val secs = phaseSeconds(s.phase)
        _state.value = s.copy(
            totalSeconds = secs,
            remainingSeconds = if (s.status == TimerStatus.IDLE) secs else s.remainingSeconds.coerceAtMost(secs),
            targetCycles = safeCycles,
            completedFocusCount = newCount,
            cycleCompleted = false
        )
    }

    /** 切换运行/暂停 */
    fun toggle() {
        val s = _state.value
        if (s.cycleCompleted) {
            // 已完成一整轮，再点开始时重新开启新一轮
            startNewCycle()
            return
        }
        _state.value = when (s.status) {
            TimerStatus.RUNNING -> s.copy(status = TimerStatus.PAUSED)
            else -> s.copy(status = TimerStatus.RUNNING)
        }
    }

    fun start() {
        val s = _state.value
        if (s.cycleCompleted) {
            startNewCycle()
            return
        }
        _state.value = s.copy(status = TimerStatus.RUNNING)
    }

    fun pause() {
        _state.value = _state.value.copy(status = TimerStatus.PAUSED)
    }

    /** 重新开始当前阶段（不改变已完成轮数） */
    fun reset() {
        val s = _state.value
        val secs = currentPhaseSeconds()
        _state.value = s.copy(
            totalSeconds = secs,
            remainingSeconds = secs,
            status = TimerStatus.IDLE
        )
    }

    /** 开启新一轮循环（清零轮数与完成标记） */
    fun startNewCycle() {
        focusCount = 0
        val secs = phaseSeconds(Phase.FOCUS)
        _state.value = _state.value.copy(
            phase = Phase.FOCUS,
            totalSeconds = secs,
            remainingSeconds = secs,
            completedFocusCount = 0,
            cycleCompleted = false,
            status = TimerStatus.IDLE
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
                val minutes = (s.totalSeconds / 60).coerceAtLeast(1)
                _focusCompleted.tryEmit(FocusCompleteEvent(minutes, System.currentTimeMillis()))

                if (focusCount >= s.targetCycles) {
                    // 达到设定的循环次数：整轮完成，停止计时
                    _allCyclesCompleted.tryEmit(System.currentTimeMillis())
                    val secs = phaseSeconds(Phase.FOCUS)
                    _state.value = s.copy(
                        phase = Phase.FOCUS,
                        remainingSeconds = secs,
                        totalSeconds = secs,
                        completedFocusCount = focusCount,
                        cycleCompleted = true,
                        status = TimerStatus.IDLE
                    )
                } else {
                    val next = if (focusCount % longBreakEvery == 0) Phase.LONG_BREAK else Phase.SHORT_BREAK
                    _state.value = s.copy(
                        phase = next,
                        remainingSeconds = phaseSeconds(next),
                        totalSeconds = phaseSeconds(next),
                        completedFocusCount = focusCount,
                        status = TimerStatus.IDLE
                    )
                }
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
        if (_state.value.cycleCompleted) {
            startNewCycle()
            return
        }
        onPhaseComplete()
    }

    /** 手动切换到指定阶段 */
    fun switchPhase(phase: Phase) {
        val s = _state.value
        _state.value = s.copy(
            phase = phase,
            remainingSeconds = phaseSeconds(phase),
            totalSeconds = phaseSeconds(phase),
            cycleCompleted = false,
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
