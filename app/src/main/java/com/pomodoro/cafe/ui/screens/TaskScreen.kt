package com.pomodoro.cafe.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.pomodoro.cafe.data.TaskEntity
import com.pomodoro.cafe.ui.MainViewModel
import com.pomodoro.cafe.ui.theme.CreamBg
import com.pomodoro.cafe.ui.theme.TeaGreen
import com.pomodoro.cafe.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskScreen(viewModel: MainViewModel) {
    val tasks by viewModel.tasks.collectAsState()
    var showInput by remember { mutableStateOf(false) }
    var newTitle by remember { mutableStateOf("") }

    val pending = tasks.filter { !it.isDone }
    val done = tasks.filter { it.isDone }

    Scaffold(
        containerColor = CreamBg,
        floatingActionButton = {
            FloatingActionButton(onClick = { showInput = true }) {
                Icon(Icons.Filled.Add, contentDescription = "添加任务")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp)
        ) {
            Text(
                "今日待办",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(top = 24.dp, bottom = 8.dp)
            )

            // 输入框
            AnimatedVisibility(visible = showInput) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = newTitle,
                        onValueChange = { newTitle = it },
                        placeholder = { Text("输入任务…") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    IconButton(
                        onClick = {
                            viewModel.addTask(newTitle)
                            newTitle = ""
                            showInput = false
                        }
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "确认")
                    }
                }
            }

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(top = 8.dp)
            ) {
                // 未完成任务
                items(pending, key = { it.id }) { task ->
                    TaskItem(task, viewModel)
                }
                // 已完成任务
                if (done.isNotEmpty()) {
                    item {
                        Text(
                            "已完成",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary,
                            modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)
                        )
                    }
                }
                items(done, key = { it.id }) { task ->
                    TaskItem(task, viewModel)
                }
            }
        }
    }
}

@Composable
private fun TaskItem(task: TaskEntity, viewModel: MainViewModel) {
    val done = task.isDone
    val checkColor by animateColorAsState(
        targetValue = if (done) TeaGreen else MaterialTheme.colorScheme.outline,
        animationSpec = tween(300),
        label = "checkColor"
    )
    val scale by animateFloatAsState(
        targetValue = if (done) 1.1f else 1f,
        animationSpec = tween(300),
        label = "checkScale"
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (done) MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)
            else MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 可交互打钩按钮
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .background(checkColor, CircleShape)
                    .scale(scale)
                    .clickable { viewModel.toggleTask(task) },
                contentAlignment = Alignment.Center
            ) {
                if (done) {
                    Icon(
                        Icons.Filled.Check,
                        contentDescription = "已完成",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(Modifier.size(12.dp))

            Text(
                task.title,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyLarge,
                textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None,
                color = if (done) TextSecondary else MaterialTheme.colorScheme.onSurface
            )

            IconButton(onClick = { viewModel.deleteTask(task) }) {
                Icon(
                    Icons.Filled.Delete,
                    contentDescription = "删除",
                    tint = TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
