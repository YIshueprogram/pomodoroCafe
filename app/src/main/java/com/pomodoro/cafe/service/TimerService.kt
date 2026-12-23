package com.pomodoro.cafe.service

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
 * 1) 前台服务 + 常驻通知，系统不会轻易回收；
 * 2) 持有 Partial WakeLock，避免 CPU 深睡导致协程 delay 被长时间冻结；
 * 3) 引擎基于真实时间戳推进（见 TimerEngine），即便协程被节流也能按真实流逝补算；
 * 4) START_STICKY + 状态持久化（见 TimerPersistence），进程被杀后重建并恢复。
 */
class TimerService : Service() {

    companion object {
        const val CHANNEL_ID = "timer_channel"
        const val NOTIFICATION_ID = 1001
        const val ACTION_TOGGLE = "com.pomodoro.cafe.ACTION_TOGGLE"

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
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var tickJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
        startForeground(NOTIFICATION_ID, buildNotification())
        acquireWakeLock()
        startTicking()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_TOGGLE -> engine.toggle()
        }
        startForeground(NOTIFICATION_ID, buildNotification())
        if (wakeLock?.isHeld != true) acquireWakeLock()
        return START_STICKY
    }

    private fun acquireWakeLock() {
        try {
            val pm = getSystemService(PowerManager::class.java)
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "PomodoroCafe::TimerWakeLock")
            wakeLock?.acquire()
        } catch (_: Exception) { }
    }

    private fun startTicking() {
        tickJob?.cancel()
        tickJob = scope.launch {
            while (true) {
                delay(1000)
                val completed = engine.tick()
                updateNotification()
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

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("${s.phase.label()} · $timeText")
            .setContentText(contentText)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setContentIntent(contentIntent)
            .addAction(0, toggleLabel, togglePending)
            .build()
    }

    private fun updateNotification() {
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(NOTIFICATION_ID, buildNotification())
    }

    private fun notifyPhaseComplete() {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
            getSystemService(android.os.VibratorManager::class.java)?.defaultVibrator
        else
            @Suppress("DEPRECATION")
            getSystemService(android.os.Vibrator::class.java)
        vibrator?.vibrate(longArrayOf(0, 200, 100, 200), -1)
    }

    override fun onDestroy() {
        tickJob?.cancel()
        try { wakeLock?.release() } catch (_: Exception) { }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
