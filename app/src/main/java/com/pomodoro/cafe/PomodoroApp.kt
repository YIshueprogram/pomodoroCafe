package com.pomodoro.cafe

import android.app.Application
import com.pomodoro.cafe.data.AppDatabase
import com.pomodoro.cafe.data.CardCatalog
import com.pomodoro.cafe.data.FocusSessionEntity
import com.pomodoro.cafe.data.PlayerEntity
import com.pomodoro.cafe.data.TimerSettingsEntity
import com.pomodoro.cafe.domain.FocusDeltaEvent
import com.pomodoro.cafe.domain.LevelSystem
import com.pomodoro.cafe.domain.TimerStatus
import com.pomodoro.cafe.service.SoundEffects
import com.pomodoro.cafe.service.TimerPersistence
import com.pomodoro.cafe.service.TimerService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PomodoroApp : Application() {
    val database by lazy { AppDatabase.getInstance(this) }

    /** 全局提示流（升级/卡包等），供 ViewModel 订阅显示 */
    val globalToast: SharedFlow<String> get() = _globalToast
    private val _globalToast = MutableSharedFlow<String>(extraBufferCapacity = 8)

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onCreate() {
        super.onCreate()
        SoundEffects.init(this)
        val engine = TimerService.engine

        // 引擎状态每次变化都落盘，进程被杀/重启后可按真实时间恢复
        engine.onStateChanged = { TimerPersistence.save(this, engine) }

        // 常驻订阅：按实际专注秒数结算经验与学习时长。
        // 用 Main.immediate 保证在 Application.onCreate 返回前就完成订阅注册，
        // 这样紧随其后的「恢复补算」产生的事件不会因没有界面/ViewModel 而丢失。
        appScope.launch {
            engine.focusDelta.collect { event -> settleFocusDelta(event) }
        }

        // 启动即恢复真实计时进度：按 (now - lastRealMs) 补算后台/熄屏/进程被杀期间流逝的时间。
        // 无论由 Activity 还是服务重建触发，Application.onCreate 总是最先执行，
        // 因此服务创建时引擎已是恢复后的正确状态，通知栏立刻显示真实剩余时间。
        appScope.launch {
            TimerPersistence.restore(this@PomodoroApp, engine)
            val settings = withContext(Dispatchers.IO) {
                seedDataIfNeeded()
                // 一次性对账：以 focus_session 真实记录为准校准累计时长/等级/经验，
                // 修复早期版本 player 已累计但每日记录缺失造成的数字不一致（卡包不回退）。
                reconcilePlayerWithSessions()
                database.timerSettingsDao().getSettings().first()
            } ?: TimerSettingsEntity()
            // 应用用户保存的自定义时长（设置无变化时短路，不会覆盖刚恢复的进度）
            engine.updateSettings(
                focusMinutes = settings.focusMinutes,
                shortBreakMinutes = settings.shortBreakMinutes,
                longBreakMinutes = settings.longBreakMinutes,
                cycles = settings.cycles
            )
            // 若恢复后仍在计时，确保前台服务已拉起，通知栏继续走时
            if (engine.state.value.status == TimerStatus.RUNNING) {
                TimerService.start(this@PomodoroApp)
            }
        }
    }

    private suspend fun seedDataIfNeeded() {
        if (database.playerDao().getPlayer().first() == null) {
            database.playerDao().insert(PlayerEntity())
        }
        // 按 cardId 与最新卡池对齐：更新角色名/稀有度/默认卡面，
        // 但保留已抽到状态、获得时间，以及用户从相册导入的自定义卡图。
        val existing = database.cardDao().getAllOnce()
        if (existing.isEmpty()) {
            database.cardDao().insertAll(CardCatalog.CARD_POOL)
            return
        }
        val byId = existing.associateBy { it.cardId }
        for (def in CardCatalog.CARD_POOL) {
            val cur = byId[def.cardId]
            if (cur == null) {
                database.cardDao().insertAll(listOf(def))
            } else {
                val keepCustomImage = !CardCatalog.isDefaultImage(cur.imagePath)
                val newImage = if (keepCustomImage) cur.imagePath else def.imagePath
                if (cur.name != def.name || cur.rarity != def.rarity || cur.imagePath != newImage) {
                    database.cardDao().update(
                        cur.copy(name = def.name, rarity = def.rarity, imagePath = newImage)
                    )
                }
            }
        }
    }

    /**
     * 以 focus_session 全部真实记录为唯一真相源，校准 player 的累计专注时长、等级与经验。
     * 这样「累计专注」与「今日学习 / 近 7 天 / 学习日历」永远严格一致，不再受历史遗留数据影响。
     * 升级时补发卡包；已获得的卡包与抽到的卡不回退。返回本次新升的等级数。
     */
    private suspend fun reconcilePlayerWithSessions(): Int {
        val p = database.playerDao().getPlayer().first() ?: PlayerEntity()
        val totalSeconds = database.focusSessionDao().totalSecondsOnce()
        val trueMinutes = (totalSeconds / 60).toInt()
        val remainder = (totalSeconds % 60).toInt()
        val result = LevelSystem.addExp(1, 0, trueMinutes * LevelSystem.EXP_PER_MINUTE)
        val levelsGained = (result.newLevel - p.level).coerceAtLeast(0)
        val updated = p.copy(
            level = result.newLevel,
            exp = result.newExp,
            totalFocusMinutes = trueMinutes,
            expRemainderSeconds = remainder,
            cardPacks = p.cardPacks + levelsGained
        )
        if (updated != p) database.playerDao().insert(updated)
        return levelsGained
    }

    /** 按实际专注秒数结算：用了多久就加多久经验与学习时长，常驻执行不依赖界面存活 */
    private suspend fun settleFocusDelta(event: FocusDeltaEvent) {
        val seconds = event.seconds.coerceAtLeast(0)
        if (seconds == 0) return
        withContext(Dispatchers.IO) {
            // 按实际秒数写入专注记录（归属到完成时刻的本地日期，跨午夜也准确）
            database.focusSessionDao().insert(
                FocusSessionEntity(
                    dateKey = dateKeyOf(event.timestamp),
                    durationSeconds = seconds,
                    completedAt = event.timestamp
                )
            )
            // 从真实记录全量推导累计时长与等级，保证 player 与 focus_session 严格一致
            val levelsGained = reconcilePlayerWithSessions()
            if (levelsGained > 0) {
                val lv = database.playerDao().getPlayer().first()?.level ?: 1
                SoundEffects.playLevelUp()
                _globalToast.tryEmit("升级啦！Lv.$lv，获得 $levelsGained 个卡包")
            }
        }
    }

    private fun dateKeyOf(timestamp: Long): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(timestamp))
}
