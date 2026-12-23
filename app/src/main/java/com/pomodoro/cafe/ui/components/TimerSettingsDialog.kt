package com.pomodoro.cafe.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pomodoro.cafe.data.TimerSettingsEntity
import com.pomodoro.cafe.ui.theme.CreamBg
import com.pomodoro.cafe.ui.theme.TomatoRed

/** 自定义专注/休息时长与循环次数的设置弹窗 */
@Composable
fun TimerSettingsDialog(
    settings: TimerSettingsEntity,
    isBatteryOptimized: Boolean = true,
    onOpenBatterySettings: () -> Unit = {},
    onDismiss: () -> Unit,
    onSave: (focus: Int, shortBreak: Int, longBreak: Int, cycles: Int) -> Unit
) {
    var focus by remember { mutableIntStateOf(settings.focusMinutes) }
    var shortBreak by remember { mutableIntStateOf(settings.shortBreakMinutes) }
    var longBreak by remember { mutableIntStateOf(settings.longBreakMinutes) }
    var cycles by remember { mutableIntStateOf(settings.cycles) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                "番茄钟设置",
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp
            )
        },
        text = {
            Column {
                StepperRow("专注时长", focus, "分钟", 5..180, 5) { focus = it }
                Spacer(Modifier.height(8.dp))
                StepperRow("短休息", shortBreak, "分钟", 5..60, 5) { shortBreak = it }
                Spacer(Modifier.height(8.dp))
                StepperRow("长休息", longBreak, "分钟", 5..90, 5) { longBreak = it }
                Spacer(Modifier.height(8.dp))
                StepperRow("循环次数", cycles, "轮", 1..20, 1) { cycles = it }
                Spacer(Modifier.height(10.dp))
                Text(
                    "完成 $cycles 轮「专注 → 休息」后自动结束本轮，点击开始可开启新一轮。",
                    fontSize = 11.sp,
                    color = com.pomodoro.cafe.ui.theme.TextSecondary,
                    lineHeight = 16.sp
                )
                Spacer(Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CreamBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            "后台计时保活",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            if (isBatteryOptimized)
                                "已加入电池优化白名单，切到别的 App 也能持续计时。经验与学习时长按实际专注秒数精确累计。"
                            else
                                "检测到电池优化开启，切后台可能导致计时被冻结。点下方按钮把本 App 设为「不优化 / 允许后台运行」，并允许通知与自启动。",
                            fontSize = 11.sp,
                            color = com.pomodoro.cafe.ui.theme.TextSecondary,
                            lineHeight = 16.sp
                        )
                        if (!isBatteryOptimized) {
                            Spacer(Modifier.height(8.dp))
                            TextButton(onClick = onOpenBatterySettings) {
                                Text("去设置后台保活", fontWeight = FontWeight.Bold, color = TomatoRed)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(focus, shortBreak, longBreak, cycles)
                    onDismiss()
                }
            ) {
                Text("保存", fontWeight = FontWeight.Bold, color = TomatoRed)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消", color = com.pomodoro.cafe.ui.theme.TextSecondary)
            }
        },
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surface
    )
}

@Composable
private fun StepperRow(
    label: String,
    value: Int,
    unit: String,
    range: IntRange,
    step: Int,
    onChange: (Int) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CreamBg,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                label,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = { onChange((value - step).coerceIn(range)) },
                modifier = Modifier.size(36.dp)
            ) {
                Icon(Icons.Filled.Remove, contentDescription = "减少", modifier = Modifier.size(20.dp))
            }
            Text(
                "$value $unit",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = TomatoRed,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            IconButton(
                onClick = { onChange((value + step).coerceIn(range)) },
                modifier = Modifier.size(36.dp)
            ) {
                Icon(Icons.Filled.Add, contentDescription = "增加", modifier = Modifier.size(20.dp))
            }
        }
    }
}
