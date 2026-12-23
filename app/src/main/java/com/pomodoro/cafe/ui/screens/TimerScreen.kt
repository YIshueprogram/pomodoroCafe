package com.pomodoro.cafe.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pomodoro.cafe.domain.Phase
import com.pomodoro.cafe.domain.TimerStatus
import com.pomodoro.cafe.ui.MainViewModel
import com.pomodoro.cafe.ui.components.StudyCalendarCard
import com.pomodoro.cafe.ui.components.StudyStatsCard
import com.pomodoro.cafe.ui.components.TimerSettingsDialog
import com.pomodoro.cafe.ui.theme.CreamBg
import com.pomodoro.cafe.ui.theme.TeaGreen
import com.pomodoro.cafe.ui.theme.TextSecondary
import com.pomodoro.cafe.ui.theme.TomatoRed

@Composable
fun TimerScreen(viewModel: MainViewModel) {
    val state by viewModel.timerState.collectAsState()
    val player by viewModel.player.collectAsState()
    val settings by viewModel.timerSettings.collectAsState()
    val todayMinutes by viewModel.todayFocusMinutes.collectAsState()
    val weekly by viewModel.weeklyFocusStats.collectAsState()
    val dailyMinutes by viewModel.dailyFocusMinutes.collectAsState()

    var showSettings by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val isBatteryOptimized = viewModel.isIgnoringBatteryOptimizations()

    val isFocus = state.phase == Phase.FOCUS
    val phaseColor = if (state.cycleCompleted) TeaGreen else if (isFocus) TomatoRed else TeaGreen

    // 平滑过渡动画
    val animatedColor by animateColorAsState(
        targetValue = phaseColor,
        animationSpec = tween(500),
        label = "phaseColor"
    )

    val progress = if (state.cycleCompleted) {
        1f
    } else if (state.totalSeconds > 0) {
        state.remainingSeconds.toFloat() / state.totalSeconds.toFloat()
    } else 1f

    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(300),
        label = "progress"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamBg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(20.dp))

        // 顶部标题 + 设置按钮
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "番茄咖啡",
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            IconButton(onClick = { showSettings = true }) {
                Icon(
                    Icons.Filled.Settings,
                    contentDescription = "番茄钟设置",
                    tint = TextSecondary
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // 等级 + 卡包
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        "Lv.${player.level}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        "累计专注 ${player.totalFocusMinutes} 分钟",
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        "🎁 卡包 ×${player.cardPacks}",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        "经验 ${player.exp}",
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // 今日学习时长 + 近 7 天柱状图
        StudyStatsCard(todayMinutes = todayMinutes, weekly = weekly)

        Spacer(Modifier.height(14.dp))

        // 学习日历：翻看任意月份的每日专注时长
        StudyCalendarCard(dailyMinutes = dailyMinutes)

        Spacer(Modifier.height(20.dp))

        // 阶段切换 chips
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Phase.entries.forEach { phase ->
                val selected = state.phase == phase
                FilterChip(
                    selected = selected,
                    onClick = { viewModel.switchPhase(phase) },
                    label = { Text(phase.label()) }
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // 循环轮次进度
        val currentRound = (state.completedFocusCount + 1).coerceAtMost(state.targetCycles)
        Text(
            if (state.cycleCompleted) {
                "🎉 本轮 ${state.targetCycles} 次专注全部完成"
            } else {
                "第 $currentRound / ${state.targetCycles} 轮 · 专注 ${settings.focusMinutes} 分 / 休息 ${settings.shortBreakMinutes} 分"
            },
            fontSize = 12.sp,
            color = TextSecondary
        )
        if (state.targetCycles <= 10) {
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (0 until state.targetCycles).forEach { i ->
                    val done = i < state.completedFocusCount
                    val active = i == state.completedFocusCount && !state.cycleCompleted
                    Box(
                        modifier = Modifier
                            .size(if (active) 10.dp else 8.dp)
                            .background(
                                color = when {
                                    done || state.cycleCompleted -> TeaGreen
                                    active -> TomatoRed
                                    else -> Color(0xFFDDD4C8)
                                },
                                shape = CircleShape
                            )
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // 计时圆环
        Box(contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.size(260.dp)) {
                val strokeWidth = 16.dp.toPx()
                val inset = strokeWidth / 2
                val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)

                // 背景环
                drawArc(
                    color = animatedColor.copy(alpha = 0.15f),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(strokeWidth, cap = StrokeCap.Round)
                )
                // 进度环
                drawArc(
                    color = animatedColor,
                    startAngle = -90f,
                    sweepAngle = 360f * animatedProgress,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(strokeWidth, cap = StrokeCap.Round)
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val mm = state.remainingSeconds / 60
                val ss = state.remainingSeconds % 60
                Text(
                    String.format("%02d:%02d", mm, ss),
                    fontSize = 52.sp,
                    fontWeight = FontWeight.Bold,
                    color = animatedColor
                )
                Text(
                    if (state.cycleCompleted) "已完成" else state.phase.label(),
                    fontSize = 15.sp,
                    color = TextSecondary
                )
            }
        }

        Spacer(Modifier.height(24.dp))

        // 控制按钮
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = { viewModel.resetTimer() },
                shape = CircleShape,
                modifier = Modifier.size(64.dp)
            ) {
                Text("重置", fontSize = 13.sp)
            }

            Button(
                onClick = {
                    when {
                        state.cycleCompleted -> viewModel.startNewCycle()
                        state.status == TimerStatus.RUNNING -> viewModel.pauseTimer()
                        else -> viewModel.startTimer()
                    }
                },
                shape = CircleShape,
                modifier = Modifier.size(96.dp),
                colors = ButtonDefaults.buttonColors(containerColor = animatedColor)
            ) {
                Text(
                    when {
                        state.cycleCompleted -> "新一轮"
                        state.status == TimerStatus.RUNNING -> "暂停"
                        else -> "开始"
                    },
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            OutlinedButton(
                onClick = { viewModel.skipPhase() },
                shape = CircleShape,
                modifier = Modifier.size(64.dp)
            ) {
                Text("跳过", fontSize = 13.sp)
            }
        }

        Spacer(Modifier.height(16.dp))

        // 随时结束本次计时：结算已专注时长并播放轻盈升级音效
        OutlinedButton(
            onClick = { viewModel.finishTimer() },
            shape = RoundedCornerShape(24.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = TomatoRed
            ),
            modifier = Modifier
                .fillMaxWidth(0.6f)
                .height(44.dp)
        ) {
            Text("结束本次", fontSize = 14.sp, fontWeight = FontWeight.Medium)
        }

        Spacer(Modifier.height(28.dp))
    }

    // 自定义设置弹窗
    if (showSettings) {
        TimerSettingsDialog(
            settings = settings,
            isBatteryOptimized = isBatteryOptimized,
            onOpenBatterySettings = {
                try {
                    val intent = android.content.Intent(
                        android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS
                    ).apply {
                        data = android.net.Uri.parse("package:${context.packageName}")
                    }
                    context.startActivity(intent)
                } catch (_: Exception) {
                    // 部分 ROM 不支持该 action，降级到电池优化设置列表
                    try {
                        context.startActivity(
                            android.content.Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                        )
                    } catch (_: Exception) { }
                }
            },
            onDismiss = { showSettings = false },
            onSave = { focus, short, long, cycles ->
                viewModel.saveTimerSettings(focus, short, long, cycles)
            }
        )
    }
}
