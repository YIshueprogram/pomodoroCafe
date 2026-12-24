package com.pomodoro.cafe.service

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import com.pomodoro.cafe.MainActivity
import com.pomodoro.cafe.R
import com.pomodoro.cafe.domain.TimerState
import com.pomodoro.cafe.domain.TimerStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 前台服务：驱动计时引擎，熄屏 / 切后台仍能继续计时。
 * 稳定性保障：
 * 1) 通知栏倒计时使用系统 Chronometer（由系统时钟驱动），即便后台协程被节流/冻结，
 *    通知上的 MM:SS 依然每秒跳动，不会停住；
 * 2) 前台服务 + 常驻通知，系统不会轻易回收；
 * 3) 持有 Partial WakeLock，避免 CPU 深睡导致协程 delay 被长时间冻结；
 * 4) AlarmManager 精确闹钟在阶段结束时刻唤醒服务，兜底协程被节流导致的阶段不切换；
 * 5) 引擎基于真实时间戳推进（见 TimerEngine）+ 启动即恢复快照（见 PomodoroApp），
 *    进程被杀后重建仍能按真实流逝补算，不暂停、不丢进度。
 */
class TimerService : Service() {

    companion object {
        const val CHANNEL_ID = "timer_channel"
        const val NOTIFICATION_ID = 1001
        const val ACTION_TOGGLE = "com.pomodoro.cafe.ACTION_TOGGLE"
        const val ACTION_TICK = "com.pomodoro.cafe.ACTION_TICK"

        val engine = com.pomodoro.cafe.domain.TimerEngine()

        fun start(context: Context) {
            val intent = Intent(context, TimerService::class.java)
            try {
                context.startForegroundService(intent)
            } catch (e: Exception) {
                // 某些 ROM 在后台启动前台服务会抛异常，降级为普通 startService
                try { context.startService(intent) } catch (_: Exception) { }
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, TimerService::class.java))
            cancelPhaseAlarm(context)
        }

        /** 取消阶段结束的兜底闹钟 */
        fun cancelPhaseAlarm(context: Context) {
            try {
                val am = context.getSystemService(AlarmManager::class.java)
                am.cancel(phaseAlarmPendingIntent(context))
            } catch (_: Exception) { }
        }

        private fun phaseAlarmPendingIntent(context: Context): PendingIntent {
            val intent = Intent(context, TimerService::class.java).apply { action = ACTION_TICK }
            return PendingIntent.getService(
                context, 1, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var tickJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null

    /** 通知签名去重：运行中不每秒重建通知，交给系统 Chronometer 自己走时 */
    private var lastNotificationSignature = ""

    /** 兜底闹钟去重：阶段结束时刻恒定，避免每秒重设精确闹钟被系统限流 */
    private var lastAlarmAt = 0L

    override fun onCreate() {
        super.onCreate()
        createChannel()
        startForeground(NOTIFICATION_ID, buildNotification())
        acquireWakeLock()
        startTicking()
        schedulePhaseAlarm()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_TOGGLE -> {
                val wasRunning = engine.state.value.status == TimerStatus.RUNNING
                engine.toggle()
                if (!wasRunning && engine.state.value.status == TimerStatus.RUNNING) {
                    SoundEffects.init(applicationContext)
                    SoundEffects.playStart()
                }
            }
            ACTION_TICK -> {
                lastAlarmAt = 0L // 闹钟已触发，允许重新安排
                val completed = engine.tick()
                if (completed) notifyPhaseComplete()
            }
        }
        lastNotificationSignature = ""
        startForeground(NOTIFICATION_ID, buildNotification())
        if (wakeLock?.isHeld != true) acquireWakeLock()
        schedulePhaseAlarm()
        return START_STICKY
    }

    private fun acquireWakeLock() {
        try {
            val pm = getSystemService(PowerManager::class.java)
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "PomodoroCafe::TimerWakeLock")
            wakeLock?.acquire()
        } catch (_: Exception) { }
    }

    /** 阶段结束精确闹钟：即使后台协程被 ROM 冻结，到点也能唤醒服务结算并切换阶段 */
    private fun schedulePhaseAlarm() {
        try {
            val s = engine.state.value
            val am = getSystemService(AlarmManager::class.java)
            if (s.status != TimerStatus.RUNNING || s.cycleCompleted ||
                engine.remainingMsCurrent <= 0L
            ) {
                if (lastAlarmAt != 0L) {
                    am.cancel(phaseAlarmPendingIntent(this))
                    lastAlarmAt = 0L
                }
                return
            }
            val triggerAt = System.currentTimeMillis() + engine.remainingMsCurrent
            // 阶段未变时结束时刻基本恒定，仅当偏差超过 1 秒才重设，防止被系统限流
            if (lastAlarmAt != 0L && kotlin.math.abs(triggerAt - lastAlarmAt) < 1000L) return
            lastAlarmAt = triggerAt
            am.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAt,
                phaseAlarmPendingIntent(this)
            )
        } catch (_: Exception) { }
    }

    private fun startTicking() {
        tickJob?.cancel()
        tickJob = scope.launch {
            while (true) {
                delay(1000)
                val completed = engine.tick()
                if (wakeLock?.isHeld != true) acquireWakeLock()
                refreshNotificationIfNeeded()
                schedulePhaseAlarm()
                if (completed) {
                    notifyPhaseComplete()
                }
            }
        }
    }

    private fun createChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "番茄钟计时",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "专注计时进行中"
            setShowBadge(false)
        }
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }

    private fun notificationSignature(s: TimerState): String =
        "${s.phase}|${s.status}|${s.completedFocusCount}|${s.targetCycles}|${s.cycleCompleted}"

    private fun refreshNotificationIfNeeded() {
        val sig = notificationSignature(engine.state.value)
        if (sig != lastNotificationSignature) {
            lastNotificationSignature = sig
            updateNotification()
        }
    }

    private fun buildNotification(): Notification {
        val toggleIntent = Intent(this, TimerService::class.java).apply {
            action = ACTION_TOGGLE
        }
        val togglePending = PendingIntent.getService(
            this, 0, toggleIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val contentIntent = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val s = engine.state.value
        val mm = s.remainingSeconds / 60
        val ss = s.remainingSeconds % 60
        val timeText = String.format("%02d:%02d", mm, ss)
        val toggleLabel = if (s.status == TimerStatus.RUNNING) "暂停" else "继续"
        val contentText = if (s.cycleCompleted) {
            "本轮 ${s.targetCycles} 次专注全部完成，点击开始新一轮"
        } else {
            "第 ${s.completedFocusCount + 1}/${s.targetCycles} 轮 · 点击返回应用"
        }

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentText(contentText)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setContentIntent(contentIntent)
            .addAction(0, toggleLabel, togglePending)

        if (s.status == TimerStatus.RUNNING && !s.cycleCompleted) {
            // 系统 Chronometer 倒计时：由 SystemClock 驱动，不依赖本进程协程是否运行，
            // 因此切到后台/熄屏/ROM 冻结定时器时，通知栏时间依然每秒跳动。
            val endAt = System.currentTimeMillis() + engine.remainingMsCurrent
            builder.setShowWhen(true)
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
                .setWhen(endAt)
                .setContentTitle("${s.phase.label()} · 计时中")
        } else {
            builder.setUsesChronometer(false)
                .setShowWhen(false)
                .setContentTitle("${s.phase.label()} · $timeText")
        }
        lastNotificationSignature = notificationSignature(s)
        return builder.build()
    }

    private fun updateNotification() {
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(NOTIFICATION_ID, buildNotification())
    }

    private fun notifyPhaseComplete() {
        // p3R 电子感提示音：提醒用户休息 / 该专注了（后台到点同样会响）
        SoundEffects.init(applicationContext)
        SoundEffects.playPhaseComplete()
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
            getSystemService(android.os.VibratorManager::class.java)?.defaultVibrator
        else
            @Suppress("DEPRECATION")
            getSystemService(android.os.Vibrator::class.java)
        vibrator?.vibrate(longArrayOf(0, 200, 100, 200), -1)
    }

    override fun onDestroy() {
        tickJob?.cancel()
        cancelPhaseAlarm(this)
        try { wakeLock?.release() } catch (_: Exception) { }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
