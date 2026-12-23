package com.pomodoro.cafe.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pomodoro.cafe.ui.theme.CreamBg
import com.pomodoro.cafe.ui.theme.TextSecondary
import com.pomodoro.cafe.ui.theme.TomatoRed
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * 学习日历：可翻看任意月份的专注时长热力图，点选某一天显示当天详细时长。
 * 突破「近 7 天」限制，超过 7 天的历史也能按天统计查看。
 */
@Composable
fun StudyCalendarCard(
    dailyMinutes: Map<String, Int>,
    modifier: Modifier = Modifier
) {
    val today = remember { Calendar.getInstance() }
    val todayKey = remember { dateKeyOf(today) }

    // 当前展示的年月（用该月 1 号代表）
    var displayedMonth by remember {
        mutableStateOf(
            Calendar.getInstance().apply {
                set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
            }
        )
    }
    // 选中的日期，默认今天
    var selectedKey by remember { mutableStateOf(todayKey) }

    val isCurrentMonth = displayedMonth.get(Calendar.YEAR) == today.get(Calendar.YEAR) &&
        displayedMonth.get(Calendar.MONTH) == today.get(Calendar.MONTH)
    val canGoNext = !isCurrentMonth

    val monthTitle = "${displayedMonth.get(Calendar.YEAR)} 年 ${displayedMonth.get(Calendar.MONTH) + 1} 月"
    val selectedMinutes = dailyMinutes[selectedKey] ?: 0
    val selectedLabel = prettyDate(selectedKey)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // 标题 + 月份翻页
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "学习日历",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = TextSecondary
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MonthArrow(
                        symbol = "‹",
                        enabled = true,
                        onClick = { displayedMonth = shiftMonth(displayedMonth, -1) }
                    )
                    Text(
                        monthTitle,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                    MonthArrow(
                        symbol = "›",
                        enabled = canGoNext,
                        onClick = { displayedMonth = shiftMonth(displayedMonth, 1) }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // 星期表头
            Row(modifier = Modifier.fillMaxWidth()) {
                val weekdays = arrayOf("日", "一", "二", "三", "四", "五", "六")
                weekdays.forEach { w ->
                    Text(
                        w,
                        fontSize = 11.sp,
                        color = TextSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            // 日期网格（按周分行）
            val weeks = buildMonthWeeks(displayedMonth)
            weeks.forEach { week ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    week.forEach { cell ->
                        DayCell(
                            dayOfMonth = cell.day,
                            dateKey = cell.key,
                            minutes = if (cell.key != null) dailyMinutes[cell.key] ?: 0 else 0,
                            isSelected = cell.key != null && cell.key == selectedKey,
                            isToday = cell.key != null && cell.key == todayKey,
                            onClick = { if (cell.key != null) selectedKey = cell.key },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
            }

            Spacer(Modifier.height(12.dp))

            // 选中日期的详细统计
            val detailText = when {
                selectedMinutes >= 60 -> "${selectedMinutes / 60} 小时 ${selectedMinutes % 60} 分钟"
                selectedMinutes > 0 -> "$selectedMinutes 分钟"
                else -> "暂无专注记录"
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(CreamBg)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    selectedLabel,
                    fontSize = 12.sp,
                    color = TextSecondary,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    detailText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (selectedMinutes > 0) TomatoRed else TextSecondary
                )
            }

            Spacer(Modifier.height(10.dp))
            // 热力图例
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("少", fontSize = 10.sp, color = TextSecondary)
                Spacer(Modifier.width(4.dp))
                listOf(0f, 0.25f, 0.5f, 0.75f, 1f).forEach { alpha ->
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .padding(end = 2.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(
                                if (alpha == 0f) Color(0xFFEDE6DC) else TomatoRed.copy(alpha = alpha)
                            )
                    )
                }
                Spacer(Modifier.width(4.dp))
                Text("多", fontSize = 10.sp, color = TextSecondary)
            }
        }
    }
}

@Composable
private fun MonthArrow(
    symbol: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(if (enabled) CreamBg else Color.Transparent)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            symbol,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = if (enabled) TextSecondary else Color(0xFFD8D0C6),
            lineHeight = 22.sp
        )
    }
}

@Composable
private fun DayCell(
    dayOfMonth: Int?,
    dateKey: String?,
    minutes: Int,
    isSelected: Boolean,
    isToday: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // 热力颜色：按时长分档
    val heatAlpha = when {
        minutes >= 180 -> 0.85f
        minutes >= 120 -> 0.65f
        minutes >= 60 -> 0.45f
        minutes > 0 -> 0.25f
        else -> 0f
    }
    val baseColor by animateColorAsState(
        targetValue = if (heatAlpha == 0f) Color.Transparent else TomatoRed.copy(alpha = heatAlpha),
        animationSpec = tween(300),
        label = "dayHeat_$dateKey"
    )
    val borderColor = when {
        isSelected -> TomatoRed
        isToday -> TomatoRed.copy(alpha = 0.45f)
        else -> Color.Transparent
    }

    Column(
        modifier = modifier
            .height(46.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(baseColor)
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(enabled = dayOfMonth != null, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (dayOfMonth != null) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) TomatoRed else Color.Transparent),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "$dayOfMonth",
                    fontSize = 12.sp,
                    fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                    color = when {
                        isSelected -> Color.White
                        isToday -> TomatoRed
                        heatAlpha >= 0.65f -> Color.White
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                )
            }
            // 有专注时长才显示分钟数
            Text(
                if (minutes > 0) "$minutes" else "",
                fontSize = 8.sp,
                color = if (heatAlpha >= 0.45f) Color.White else TextSecondary,
                lineHeight = 8.sp
            )
        }
    }
}

// ===== 日期工具 =====

private data class DayCellData(val day: Int?, val key: String?)

private fun dateKeyOf(cal: Calendar): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(cal.time)

private fun shiftMonth(cal: Calendar, delta: Int): Calendar =
    (cal.clone() as Calendar).apply { add(Calendar.MONTH, delta) }

private fun prettyDate(key: String): String {
    return try {
        val date = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).parse(key) ?: return key
        val cal = Calendar.getInstance().apply { time = date }
        val w = arrayOf("日", "一", "二", "三", "四", "五", "六")
        "${cal.get(Calendar.MONTH) + 1}月${cal.get(Calendar.DAY_OF_MONTH)}日 星期${w[cal.get(Calendar.DAY_OF_WEEK) - 1]}"
    } catch (_: Exception) {
        key
    }
}

/** 生成某月的日历网格：按周分行，每行 7 格，空格补 null */
private fun buildMonthWeeks(month: Calendar): List<List<DayCellData>> {
    val cal = (month.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, 1) }
    val firstWeekday = cal.get(Calendar.DAY_OF_WEEK) - 1 // 0=周日
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

    val cells = mutableListOf<DayCellData>()
    repeat(firstWeekday) { cells.add(DayCellData(null, null)) }
    for (day in 1..daysInMonth) {
        val c = (month.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, day) }
        cells.add(DayCellData(day, fmt.format(c.time)))
    }
    while (cells.size % 7 != 0) cells.add(DayCellData(null, null))

    return cells.chunked(7)
}
