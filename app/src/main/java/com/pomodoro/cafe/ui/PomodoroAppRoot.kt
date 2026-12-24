package com.pomodoro.cafe.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import kotlin.math.abs
import com.pomodoro.cafe.ui.screens.CardScreen
import com.pomodoro.cafe.ui.screens.MoreScreen
import com.pomodoro.cafe.ui.screens.TaskScreen
import com.pomodoro.cafe.ui.screens.TimerScreen

private enum class Tab(val label: String) {
    TIMER("番茄钟"),
    TASK("待办"),
    CARD("卡牌"),
    MORE("更多"),
}

/**
 * 监听横向滑动手势：
 * - 只接管「水平位移占主导、且未被子控件（如横向筛选条）消费」的拖动，避免与内部滚动冲突
 * - 拖动中回调 onDrag 做跟手反馈；松手按位移或轻扫速度判定是否翻页
 */
private suspend fun PointerInputScope.detectTabSwipe(
    onDrag: (Float) -> Unit,
    onSwipe: (direction: Int) -> Unit,
) {
    val touchSlop = viewConfiguration.touchSlop
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = true)
        var locked = false
        var horizontal = false
        var aborted = false
        var totalDx = 0f
        var lastX = down.position.x
        var lastTime = System.nanoTime()
        var velocity = 0f // px / ms

        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Main)
            val change = event.changes.firstOrNull { it.id == down.id }
            if (change == null || !change.pressed) break
            val dx = change.position.x - down.position.x
            val dy = change.position.y - down.position.y
            val now = System.nanoTime()

            if (!locked) {
                // 子控件已消费（横向 chips 滚动等），让位给它
                if (event.changes.any { it.isConsumed }) {
                    aborted = true
                    break
                }
                if (abs(dx) >= touchSlop && abs(dx) > abs(dy) * 1.15f) {
                    locked = true
                    horizontal = true
                    change.consume()
                    lastX = change.position.x
                    lastTime = now
                } else if (abs(dy) >= touchSlop && abs(dy) > abs(dx)) {
                    // 纵向滚动，放弃手势
                    aborted = true
                    break
                }
            } else {
                if (event.changes.any { it.isConsumed }) {
                    aborted = true
                    break
                }
                change.consume()
                val dt = (now - lastTime) / 1_000_000f
                if (dt > 0f) velocity = (change.position.x - lastX) / dt
                lastX = change.position.x
                lastTime = now
                totalDx = dx
                onDrag(dx)
            }
        }
        onDrag(0f)
        if (horizontal && !aborted) {
            val threshold = size.width * 0.18f
            val quickFling = abs(velocity) > 0.35f && abs(totalDx) > 24f
            if (abs(totalDx) > threshold || quickFling) {
                // 手指向左滑（dx<0）→ 下一页；向右滑 → 上一页
                onSwipe(if (totalDx < 0f) 1 else -1)
            }
        }
    }
}

@Composable
fun PomodoroAppRoot(viewModel: MainViewModel = viewModel()) {
    val tabCount = Tab.entries.size
    var currentTab by remember { mutableIntStateOf(0) }
    var dragOffset by remember { mutableFloatStateOf(0f) }

    val density = LocalDensity.current
    val maxDragPx = with(density) { 44.dp.toPx() }
    val displayOffset by animateFloatAsState(
        targetValue = (dragOffset * 0.22f).coerceIn(-maxDragPx, maxDragPx),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "swipeFeedback"
    )

    fun switchBySwipe(direction: Int) {
        val next = (currentTab + direction).coerceIn(0, tabCount - 1)
        if (next != currentTab) currentTab = next
    }

    // 全局提示
    val toast = viewModel.toast.collectAsState().value

    // Toast 自动消失
    LaunchedEffect(toast) {
        if (toast != null) {
            delay(2500)
            viewModel.clearToast()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            bottomBar = {
                NavigationBar {
                    val tabs = listOf(
                        Tab.TIMER to Icons.Filled.Timer,
                        Tab.TASK to Icons.Filled.CheckCircle,
                        Tab.CARD to Icons.Filled.AutoAwesome,
                        Tab.MORE to Icons.AutoMirrored.Filled.MenuBook,
                    )
                    tabs.forEachIndexed { index, (tab, icon) ->
                        NavigationBarItem(
                            selected = currentTab == index,
                            onClick = { currentTab = index },
                            icon = { Icon(icon, contentDescription = tab.label) },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        ) { padding ->
            AnimatedContent(
                targetState = currentTab,
                transitionSpec = {
                    val forward = targetState > initialState
                    val enter = slideInHorizontally(
                        animationSpec = tween(320, easing = FastOutSlowInEasing)
                    ) { if (forward) it else -it } + fadeIn(tween(260, easing = FastOutSlowInEasing))
                    val exit = slideOutHorizontally(
                        animationSpec = tween(320, easing = FastOutSlowInEasing)
                    ) { if (forward) -it / 4 else it / 4 } + fadeOut(tween(200))
                    enter togetherWith exit
                },
                modifier = Modifier
                    .padding(padding)
                    .pointerInput(Unit) {
                        detectTabSwipe(
                            onDrag = { dragOffset = it },
                            onSwipe = { dir -> switchBySwipe(dir) }
                        )
                    }
                    .graphicsLayer { translationX = displayOffset },
                label = "tab_content"
            ) { tab ->
                when (tab) {
                    0 -> TimerScreen(viewModel)
                    1 -> TaskScreen(viewModel)
                    2 -> CardScreen(viewModel)
                    else -> MoreScreen(viewModel)
                }
            }
        }

        // 全局提示层
        GlobalOverlay(viewModel)
    }
}
