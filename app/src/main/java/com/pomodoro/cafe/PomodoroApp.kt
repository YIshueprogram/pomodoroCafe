package com.pomodoro.cafe

import android.app.Application
import com.pomodoro.cafe.data.AppDatabase

class PomodoroApp : Application() {
    val database by lazy { AppDatabase.getInstance(this) }
}
