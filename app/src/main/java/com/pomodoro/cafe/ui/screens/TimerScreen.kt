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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pomodoro.cafe.domain.Phase
import com.pomodoro.cafe.domain.TimerStatus
import com.pomodoro.cafe.ui.MainViewModel
import com.pomodoro.cafe.ui.theme.CreamBg
import com.pomodoro.cafe.ui.theme.TeaGreen
import com.pomodoro.cafe.ui.theme.TomatoRed
import com.pomodoro.cafe.ui.theme.TextSecondary

@Composable
fun TimerScreen(viewModel: MainViewModel) {
    val state by viewModel.timerState.collectAsState()
    val player by viewModel.player.collectAsState()

    val isFocus = state.phase == Phase.FOCUS
    val phaseColor = if (isFocus) TomatoRed else TeaGreen

    // 平滑过渡动画
    val animatedColor by animateColorAsState(
        targetValue = phaseColor,
        animationSpec = tween(500),
        label = "phaseColor"
    )

    val progress = if (state.totalSeconds > 0) {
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
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(24.dp))

        // 顶部：等级 + 卡包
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
                        "专注 ${player.totalFocusMinutes} 分钟",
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

        Spacer(Modifier.height(32.dp))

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

        Spacer(Modifier.height(24.dp))

        // 计时圆环
        Box(contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.size(280.dp)) {
                val strokeWidth = 18.dp.toPx()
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
                    fontSize = 56.sp,
                    fontWeight = FontWeight.Bold,
                    color = animatedColor
                )
                Text(
                    state.phase.label(),
                    fontSize = 16.sp,
                    color = TextSecondary
                )
            }
        }

        Spacer(Modifier.height(32.dp))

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
                    if (state.status == TimerStatus.RUNNING) {
                        viewModel.pauseTimer()
                    } else {
                        viewModel.startTimer()
                    }
                },
                shape = CircleShape,
                modifier = Modifier.size(96.dp),
                colors = ButtonDefaults.buttonColors(containerColor = animatedColor)
            ) {
                Text(
                    if (state.status == TimerStatus.RUNNING) "暂停" else "开始",
                    fontSize = 18.sp,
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
    }
}
