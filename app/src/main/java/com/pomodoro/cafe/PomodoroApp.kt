package com.pomodoro.cafe

import android.app.Application
import com.pomodoro.cafe.data.AppDatabase
import com.pomodoro.cafe.service.TimerPersistence
import com.pomodoro.cafe.service.TimerService

class PomodoroApp : Application() {
    val database by lazy { AppDatabase.getInstance(this) }

    override fun onCreate() {
        super.onCreate()
        // 引擎状态每次变化都落盘，进程被杀/重启后可按真实时间恢复
        TimerService.engine.onStateChanged = { TimerPersistence.save(this, TimerService.engine) }
    }
}
