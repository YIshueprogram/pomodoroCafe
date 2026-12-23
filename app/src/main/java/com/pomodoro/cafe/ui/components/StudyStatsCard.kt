package com.pomodoro.cafe.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pomodoro.cafe.ui.DayFocusStat
import com.pomodoro.cafe.ui.theme.AccentGold
import com.pomodoro.cafe.ui.theme.CreamBg
import com.pomodoro.cafe.ui.theme.TextSecondary
import com.pomodoro.cafe.ui.theme.TomatoRed

/** 今日学习时长 + 近 7 天柱状图，直观感受一天学了几个小时 */
@Composable
fun StudyStatsCard(
    todayMinutes: Int,
    weekly: List<DayFocusStat>,
    modifier: Modifier = Modifier
) {
    val hours = todayMinutes / 60
    val mins = todayMinutes % 60
    val todayText = when {
        hours > 0 && mins > 0 -> "$hours 小时 $mins 分钟"
        hours > 0 -> "$hours 小时"
        else -> "$mins 分钟"
    }

    // 今日进度条：以 8 小时为一个满格目标
    val dailyGoalMinutes = 8 * 60
    val goalProgress by animateFloatAsState(
        targetValue = (todayMinutes.toFloat() / dailyGoalMinutes).coerceIn(0f, 1f),
        animationSpec = tween(600),
        label = "dailyGoal"
    )

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "今日学习",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = TextSecondary
                )
                Text(
                    "目标 8 小时",
                    fontSize = 11.sp,
                    color = TextSecondary
                )
            }

            Spacer(Modifier.height(4.dp))
            Text(
                todayText,
                fontWeight = FontWeight.Bold,
                fontSize = 28.sp,
                color = TomatoRed
            )

            Spacer(Modifier.height(10.dp))
            // 今日目标进度条
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(CreamBg)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(goalProgress)
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(TomatoRed)
                )
            }

            Spacer(Modifier.height(16.dp))
            Text(
                "近 7 天",
                fontSize = 12.sp,
                color = TextSecondary,
                fontWeight = FontWeight.Medium
            )
            Spacer(Modifier.height(8.dp))

            // 近 7 天柱状图
            val maxMinutes = (weekly.maxOfOrNull { it.minutes } ?: 0).coerceAtLeast(30)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Bottom
            ) {
                weekly.forEach { day ->
                    WeekBar(
                        stat = day,
                        maxMinutes = maxMinutes
                    )
                }
            }
        }
    }
}

@Composable
private fun WeekBar(stat: DayFocusStat, maxMinutes: Int) {
    val ratio = (stat.minutes.toFloat() / maxMinutes).coerceIn(0f, 1f)
    val animatedRatio by animateFloatAsState(
        targetValue = ratio,
        animationSpec = tween(500),
        label = "bar_${stat.dateKey}"
    )
    val barHeight = (animatedRatio * 64f).dp.coerceAtLeast(4.dp)
    val barColor: Color = when {
        stat.isToday -> TomatoRed
        stat.minutes > 0 -> AccentGold
        else -> Color(0xFFE8E0D6)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Bottom
    ) {
        Text(
            if (stat.minutes > 0) "${stat.minutes}" else "",
            fontSize = 9.sp,
            color = TextSecondary,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(3.dp))
        Box(
            modifier = Modifier
                .height(barHeight)
                .width(20.dp)
                .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 2.dp, bottomEnd = 2.dp))
                .background(barColor)
        )
        Spacer(Modifier.height(5.dp))
        Text(
            if (stat.isToday) "今" else stat.label,
            fontSize = 11.sp,
            fontWeight = if (stat.isToday) FontWeight.Bold else FontWeight.Normal,
            color = if (stat.isToday) TomatoRed else TextSecondary
        )
    }
}
