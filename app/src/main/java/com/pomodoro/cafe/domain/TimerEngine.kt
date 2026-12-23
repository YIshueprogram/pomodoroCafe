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

/** 实际专注时长增量事件：按真实流逝的秒数结算经验与学习时长（不受设定时长/暂停/跳过影响） */
data class FocusDeltaEvent(
    val seconds: Int,
    val timestamp: Long
)

/** 一次专注阶段完成事件：仅用于提示（经验与时长已由 FocusDeltaEvent 按秒结算） */
data class FocusCompleteEvent(
    val minutes: Int,
    val timestamp: Long
)

/** 计时状态：单一数据源，UI 通过 StateFlow 订阅。 */
data class TimerState(
    val phase: Phase = Phase.FOCUS,
    val status: TimerStatus = TimerStatus.IDLE,
    val totalSeconds: Int = 25 * 60,      // 当前阶段总时长（秒）
    val remainingSeconds: Int = 25 * 60,  // 剩余秒数
    val completedFocusCount: Int = 0,     // 本轮已完成的专注次数
    val targetCycles: Int = 4,            // 设定的循环次数（要完成的专注轮数）
    val cycleCompleted: Boolean = false,  // 本轮循环是否已全部完成
)

/**
 * 计时快照：持久化到 SharedPreferences，用于进程被杀 / 手机重启后按真实时间恢复。
 * 核心是 lastRealMs + remainingMs，恢复时用 (now - lastRealMs) 补算真实流逝时间。
 */
data class TimerSnapshot(
    val phase: Phase,
    val status: TimerStatus,
    val totalSeconds: Int,
    val remainingMs: Long,
    val lastRealMs: Long,
    val completedFocusCount: Int,
    val targetCycles: Int,
    val cycleCompleted: Boolean,
    val focusCount: Int
)

/**
 * 真实时间驱动的计时引擎：
 * - 剩余时间以「毫秒 + 真实时间戳」为准，而非每秒 -1。即使后台协程被节流、进程被杀，
 *   恢复时用真实时间差补算，不会暂停或走慢。
 * - 专注经验/学习时长按「实际专注秒数」增量结算：用了多久就加多久，暂停/跳过/超都不偏差。
 */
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

    /** 实际专注秒数增量（供 ViewModel 按秒结算经验/学习时长，非粘性避免重复） */
    private val _focusDelta = MutableSharedFlow<FocusDeltaEvent>(extraBufferCapacity = 64)
    val focusDelta: SharedFlow<FocusDeltaEvent> = _focusDelta
    val focusDeltaSubscribers get() = _focusDelta.subscriptionCount

    /** 专注阶段完成事件（仅用于提示，非粘性避免重复） */
    private val _focusCompleted = MutableSharedFlow<FocusCompleteEvent>(extraBufferCapacity = 4)
    val focusCompleted: SharedFlow<FocusCompleteEvent> = _focusCompleted

    /** 全部循环完成事件（供 ViewModel 提示） */
    private val _allCyclesCompleted = MutableSharedFlow<Long>(extraBufferCapacity = 4)
    val allCyclesCompleted: SharedFlow<Long> = _allCyclesCompleted

    /** 状态变化回调（供 Service 持久化快照） */
    var onStateChanged: (() -> Unit)? = null

    private var focusCount = 0

    // ===== 真实时间锚点 =====
    private var remainingMs: Long = focusSeconds * 1000L
    private var lastRealMs: Long = 0L
    private var unsettledFocusMs: Long = 0L

    /** 当前阶段剩余毫秒（供通知 Chronometer 设定结束时刻，比整秒更精确） */
    val remainingMsCurrent: Long get() = remainingMs.coerceAtLeast(0L)

    /** 动态更新自定义时长与循环次数（由设置保存/启动时调用） */
    fun updateSettings(
        focusMinutes: Int,
        shortBreakMinutes: Int,
        longBreakMinutes: Int,
        cycles: Int
    ) {
        val newFocus = focusMinutes.coerceAtLeast(1) * 60
        val newShort = shortBreakMinutes.coerceAtLeast(1) * 60
        val newLong = longBreakMinutes.coerceAtLeast(1) * 60
        val safeCycles = cycles.coerceIn(1, 99)
        // 设置未变化时直接跳过，避免启动时覆盖刚恢复的计时状态
        if (newFocus == focusSeconds && newShort == shortBreakSeconds &&
            newLong == longBreakSeconds && safeCycles == _state.value.targetCycles
        ) return

        settleFocus(System.currentTimeMillis())
        focusSeconds = newFocus
        shortBreakSeconds = newShort
        longBreakSeconds = newLong

        val s = _state.value
        val newCount = if (s.completedFocusCount >= safeCycles) 0 else s.completedFocusCount
        val secs = phaseSeconds(s.phase)
        if (s.status == TimerStatus.IDLE) {
            remainingMs = secs * 1000L
        } else {
            remainingMs = remainingMs.coerceAtMost(secs * 1000L)
        }
        _state.value = s.copy(
            totalSeconds = secs,
            remainingSeconds = (remainingMs / 1000).toInt(),
            targetCycles = safeCycles,
            completedFocusCount = newCount,
            cycleCompleted = false
        )
        onStateChanged?.invoke()
    }

    /** 切换运行/暂停 */
    fun toggle() {
        val s = _state.value
        if (s.cycleCompleted) {
            startNewCycle()
            return
        }
        when (s.status) {
            TimerStatus.RUNNING -> pause()
            else -> start()
        }
    }

    fun start() {
        val s = _state.value
        if (s.cycleCompleted) {
            startNewCycle()
            return
        }
        if (s.status == TimerStatus.RUNNING) return
        val now = System.currentTimeMillis()
        lastRealMs = now
        _state.value = s.copy(status = TimerStatus.RUNNING)
        onStateChanged?.invoke()
    }

    fun pause() {
        val s = _state.value
        if (s.status != TimerStatus.RUNNING) return
        sync(System.currentTimeMillis())
        _state.value = _state.value.copy(status = TimerStatus.PAUSED)
        onStateChanged?.invoke()
    }

    /** 重新开始当前阶段（不改变已完成轮数） */
    fun reset() {
        settleFocus(System.currentTimeMillis())
        val s = _state.value
        val secs = phaseSeconds(s.phase)
        remainingMs = secs * 1000L
        lastRealMs = System.currentTimeMillis()
        _state.value = s.copy(
            totalSeconds = secs,
            remainingSeconds = secs,
            status = TimerStatus.IDLE
        )
        onStateChanged?.invoke()
    }

    /** 开启新一轮循环（清零轮数与完成标记） */
    fun startNewCycle() {
        settleFocus(System.currentTimeMillis())
        focusCount = 0
        val secs = phaseSeconds(Phase.FOCUS)
        remainingMs = secs * 1000L
        lastRealMs = System.currentTimeMillis()
        _state.value = _state.value.copy(
            phase = Phase.FOCUS,
            totalSeconds = secs,
            remainingSeconds = secs,
            completedFocusCount = 0,
            cycleCompleted = false,
            status = TimerStatus.IDLE
        )
        onStateChanged?.invoke()
    }

    /**
     * 按真实时间推进计时（由 Service 每秒调用，或恢复时调用）。
     * 返回 true 表示本阶段已结束并切换到下一阶段。
     */
    fun tick(): Boolean = sync(System.currentTimeMillis())

    /** 用任意时间戳推进（恢复/测试用），返回 true 表示阶段完成 */
    fun sync(now: Long): Boolean {
        val s = _state.value
        if (s.status != TimerStatus.RUNNING) return false

        // 首次启动或异常锚点时，重置锚点，避免把epoch差值当成专注时长
        if (lastRealMs <= 0L) {
            lastRealMs = now
            onStateChanged?.invoke()
            return false
        }
        val elapsedMs = (now - lastRealMs).coerceAtLeast(0L)
        lastRealMs = now
        // 本阶段最多只剩 remainingMs，专注时长不能超过它（防止离开几小时被超额累计）
        val phaseRemainingBefore = remainingMs.coerceAtLeast(0L)
        remainingMs -= elapsedMs

        if (s.phase == Phase.FOCUS) {
            unsettledFocusMs += elapsedMs.coerceAtMost(phaseRemainingBefore)
        }

        if (remainingMs <= 0L) {
            settleFocus(now)
            onPhaseComplete(now)
            return true
        }

        // 按秒发射真实专注增量，让经验/学习时长实时、精确累计
        if (s.phase == Phase.FOCUS) {
            val deltaSec = (unsettledFocusMs / 1000L).toInt()
            if (deltaSec > 0) {
                unsettledFocusMs -= deltaSec * 1000L
                _focusDelta.tryEmit(FocusDeltaEvent(deltaSec, now))
            }
        }

        val newRemaining = ((remainingMs + 999) / 1000).toInt()
        if (newRemaining != s.remainingSeconds) {
            _state.value = s.copy(remainingSeconds = newRemaining)
        }
        onStateChanged?.invoke()
        return false
    }

    /** 把不足 1 秒的余数结算掉（暂停/跳过/切阶段时） */
    private fun settleFocus(now: Long) {
        if (unsettledFocusMs >= 1000L) {
            val deltaSec = (unsettledFocusMs / 1000L).toInt()
            unsettledFocusMs -= deltaSec * 1000L
            _focusDelta.tryEmit(FocusDeltaEvent(deltaSec, now))
        }
        unsettledFocusMs = 0L
    }

    /** 阶段完成，切换到下一阶段 */
    private fun onPhaseComplete(now: Long) {
        val s = _state.value
        when (s.phase) {
            Phase.FOCUS -> {
                focusCount++
                val minutes = (s.totalSeconds / 60).coerceAtLeast(1)
                _focusCompleted.tryEmit(FocusCompleteEvent(minutes, now))

                if (focusCount >= s.targetCycles) {
                    _allCyclesCompleted.tryEmit(now)
                    val secs = phaseSeconds(Phase.FOCUS)
                    remainingMs = secs * 1000L
                    lastRealMs = now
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
                    val secs = phaseSeconds(next)
                    remainingMs = secs * 1000L
                    lastRealMs = now
                    _state.value = s.copy(
                        phase = next,
                        remainingSeconds = secs,
                        totalSeconds = secs,
                        completedFocusCount = focusCount,
                        status = TimerStatus.IDLE
                    )
                }
            }
            else -> {
                val secs = phaseSeconds(Phase.FOCUS)
                remainingMs = secs * 1000L
                lastRealMs = now
                _state.value = s.copy(
                    phase = Phase.FOCUS,
                    remainingSeconds = secs,
                    totalSeconds = secs,
                    status = TimerStatus.IDLE
                )
            }
        }
        onStateChanged?.invoke()
    }

    /**
     * 随时结束本次计时（结束按钮）：
     * 先把 RUNNING 期间真实流逝的专注秒数结算掉（用了多久加多久经验/学习时长），
     * 再停止计时、恢复当前阶段满时长并回到 IDLE，保留本轮已完成轮次。
     */
    fun finish() {
        val now = System.currentTimeMillis()
        val s = _state.value
        if (s.status == TimerStatus.RUNNING && lastRealMs > 0L) {
            val elapsedMs = (now - lastRealMs).coerceAtLeast(0L)
            val phaseRemainingBefore = remainingMs.coerceAtLeast(0L)
            lastRealMs = now
            remainingMs = (remainingMs - elapsedMs).coerceAtLeast(0L)
            if (s.phase == Phase.FOCUS) {
                unsettledFocusMs += elapsedMs.coerceAtMost(phaseRemainingBefore)
            }
        }
        settleFocus(now)
        val secs = phaseSeconds(s.phase)
        remainingMs = secs * 1000L
        lastRealMs = now
        _state.value = s.copy(
            totalSeconds = secs,
            remainingSeconds = secs,
            status = TimerStatus.IDLE
        )
        onStateChanged?.invoke()
    }

    /** 跳到下一阶段（跳过按钮）；已专注的真实时长会在 settleFocus 中结算 */
    fun skip() {
        if (_state.value.cycleCompleted) {
            startNewCycle()
            return
        }
        val now = System.currentTimeMillis()
        settleFocus(now)
        onPhaseComplete(now)
    }

    /** 手动切换到指定阶段 */
    fun switchPhase(phase: Phase) {
        settleFocus(System.currentTimeMillis())
        val s = _state.value
        val secs = phaseSeconds(phase)
        remainingMs = secs * 1000L
        lastRealMs = System.currentTimeMillis()
        _state.value = s.copy(
            phase = phase,
            remainingSeconds = secs,
            totalSeconds = secs,
            cycleCompleted = false,
            status = TimerStatus.IDLE
        )
        onStateChanged?.invoke()
    }

    private fun phaseSeconds(phase: Phase): Int = when (phase) {
        Phase.FOCUS -> focusSeconds
        Phase.SHORT_BREAK -> shortBreakSeconds
        Phase.LONG_BREAK -> longBreakSeconds
    }

    // ===== 快照与恢复 =====

    fun snapshot(): TimerSnapshot {
        val s = _state.value
        return TimerSnapshot(
            phase = s.phase,
            status = s.status,
            totalSeconds = s.totalSeconds,
            remainingMs = remainingMs,
            lastRealMs = lastRealMs,
            completedFocusCount = s.completedFocusCount,
            targetCycles = s.targetCycles,
            cycleCompleted = s.cycleCompleted,
            focusCount = focusCount
        )
    }

    /**
     * 从快照恢复，并按 (now - lastRealMs) 补算进程被杀/熄屏期间真实流逝的时间。
     * 返回 true 表示补算过程中有阶段完成。
     */
    fun restore(snap: TimerSnapshot, now: Long = System.currentTimeMillis()): Boolean {
        focusCount = snap.focusCount
        remainingMs = snap.remainingMs
        lastRealMs = snap.lastRealMs
        unsettledFocusMs = 0L
        _state.value = TimerState(
            phase = snap.phase,
            status = snap.status,
            totalSeconds = snap.totalSeconds,
            remainingSeconds = ((snap.remainingMs + 999) / 1000).toInt().coerceAtLeast(0),
            completedFocusCount = snap.completedFocusCount,
            targetCycles = snap.targetCycles,
            cycleCompleted = snap.cycleCompleted
        )
        return if (snap.status == TimerStatus.RUNNING) {
            sync(now)
        } else {
            onStateChanged?.invoke()
            false
        }
    }
}
