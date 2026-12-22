package com.pomodoro.cafe.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MenuBook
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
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

@Composable
fun PomodoroAppRoot(viewModel: MainViewModel = viewModel()) {
    var currentTab by remember { mutableIntStateOf(0) }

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
                        Tab.MORE to Icons.Filled.MenuBook,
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
                    fadeIn(tween(250)) togetherWith fadeOut(tween(250))
                },
                modifier = Modifier.padding(padding),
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
