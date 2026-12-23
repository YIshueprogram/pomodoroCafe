package com.pomodoro.cafe.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pomodoro.cafe.data.DiaryEntity
import com.pomodoro.cafe.data.ScheduleEntity
import com.pomodoro.cafe.ui.MainViewModel
import com.pomodoro.cafe.ui.theme.CreamBg
import com.pomodoro.cafe.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoreScreen(viewModel: MainViewModel) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("日记", "日程", "音乐")

    Scaffold(containerColor = CreamBg) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Text(
                "更多",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
            )

            TabRow(selectedTabIndex = selectedTab) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text(title) }
                    )
                }
            }

            when (selectedTab) {
                0 -> DiaryTab(viewModel)
                1 -> ScheduleTab(viewModel)
                else -> MusicTab(viewModel)
            }
        }
    }
}

// ============ 日记 ============
@Composable
private fun DiaryTab(viewModel: MainViewModel) {
    val diaries by viewModel.diaries.collectAsState()
    val fmt = SimpleDateFormat("yyyy年MM月dd日 HH:mm", Locale.CHINA)
    var editingId by remember { mutableStateOf<Long?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { DiaryComposer(viewModel) }
        if (diaries.isEmpty()) {
            item {
                Text("还没有日记，写下第一篇吧～", color = TextSecondary)
            }
        }
        items(diaries, key = { it.id }) { diary ->
            if (editingId == diary.id) {
                DiaryForm(
                    header = "编辑日记",
                    initialTitle = diary.title,
                    initialContent = diary.content,
                    initialMood = diary.mood,
                    submitLabel = "保存修改",
                    showCancel = true,
                    onSubmit = { title, content, mood ->
                        viewModel.updateDiary(diary, title, content, mood)
                        editingId = null
                    },
                    onCancel = { editingId = null }
                )
            } else {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { editingId = diary.id },
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                diary.title.ifBlank { "无标题" },
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { editingId = diary.id }) {
                                Icon(
                                    Icons.Filled.Edit,
                                    contentDescription = "编辑",
                                    tint = TextSecondary
                                )
                            }
                            IconButton(onClick = { viewModel.deleteDiary(diary) }) {
                                Icon(
                                    Icons.Filled.Delete,
                                    contentDescription = "删除",
                                    tint = TextSecondary
                                )
                            }
                        }
                        Text(
                            "心情 " + "★".repeat(diary.mood),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(diary.content, style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            fmt.format(Date(diary.createdAt)),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DiaryComposer(viewModel: MainViewModel) {
    DiaryForm(
        header = "写日记",
        submitLabel = "保存",
        onSubmit = { title, content, mood ->
            viewModel.addDiary(title, content, mood)
        }
    )
}

/** 日记新增 / 编辑共用表单 */
@Composable
private fun DiaryForm(
    header: String,
    initialTitle: String = "",
    initialContent: String = "",
    initialMood: Int = 3,
    submitLabel: String,
    showCancel: Boolean = false,
    onSubmit: (String, String, Int) -> Unit,
    onCancel: () -> Unit = {}
) {
    var title by remember { mutableStateOf(initialTitle) }
    var content by remember { mutableStateOf(initialContent) }
    var mood by remember { mutableIntStateOf(initialMood) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(header, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                placeholder = { Text("标题") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = content,
                onValueChange = { content = it },
                placeholder = { Text("今天发生了什么…") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row {
                    (1..5).forEach { i ->
                        Text(
                            if (i <= mood) "★" else "☆",
                            modifier = Modifier
                                .padding(end = 2.dp)
                                .clickable { mood = i },
                            color = if (i <= mood) MaterialTheme.colorScheme.primary else TextSecondary,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (showCancel) {
                        OutlinedButton(onClick = onCancel) { Text("取消") }
                        Spacer(Modifier.size(8.dp))
                    }
                    Button(
                        onClick = {
                            if (title.isBlank() && content.isBlank()) return@Button
                            onSubmit(title, content, mood)
                            if (!showCancel) {
                                title = ""
                                content = ""
                            }
                        }
                    ) {
                        Text(submitLabel)
                    }
                }
            }
        }
    }
}

// ============ 日程 ============
@Composable
private fun ScheduleTab(viewModel: MainViewModel) {
    val schedules by viewModel.schedules.collectAsState()
    val fmt = SimpleDateFormat("MM月dd日 HH:mm", Locale.CHINA)
    var editingId by remember { mutableStateOf<Long?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { ScheduleComposer(viewModel) }
        if (schedules.isEmpty()) {
            item { Text("暂无日程安排", color = TextSecondary) }
        }
        items(schedules, key = { it.id }) { s ->
            if (editingId == s.id) {
                ScheduleForm(
                    header = "编辑日程",
                    initialTitle = s.title,
                    initialNote = s.note,
                    initialStartTime = s.startTime,
                    submitLabel = "保存修改",
                    showCancel = true,
                    onSubmit = { title, note, startTime ->
                        viewModel.updateSchedule(s, title, note, startTime)
                        editingId = null
                    },
                    onCancel = { editingId = null }
                )
            } else {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { editingId = s.id },
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(s.title, style = MaterialTheme.typography.titleMedium)
                            if (s.note.isNotBlank()) {
                                Text(s.note, color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                            }
                            Text(
                                fmt.format(Date(s.startTime)),
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                        IconButton(onClick = { editingId = s.id }) {
                            Icon(Icons.Filled.Edit, contentDescription = "编辑", tint = TextSecondary)
                        }
                        IconButton(onClick = { viewModel.deleteSchedule(s) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "删除", tint = TextSecondary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScheduleComposer(viewModel: MainViewModel) {
    ScheduleForm(
        header = "添加日程",
        submitLabel = "添加",
        onSubmit = { title, note, startTime ->
            viewModel.addSchedule(title, note, startTime)
        }
    )
}

/** 日程新增 / 编辑共用表单 */
@Composable
private fun ScheduleForm(
    header: String,
    initialTitle: String = "",
    initialNote: String = "",
    initialStartTime: Long = System.currentTimeMillis(),
    submitLabel: String,
    showCancel: Boolean = false,
    onSubmit: (String, String, Long) -> Unit,
    onCancel: () -> Unit = {}
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf(initialTitle) }
    var note by remember { mutableStateOf(initialNote) }
    var startTime by remember { mutableLongStateOf(initialStartTime) }
    val fmt = SimpleDateFormat("yyyy年MM月dd日 HH:mm", Locale.CHINA)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(header, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                placeholder = { Text("日程标题") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                placeholder = { Text("备注（可选）") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "时间：${fmt.format(Date(startTime))}（点击修改）",
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.clickable {
                    val cal = Calendar.getInstance().apply { timeInMillis = startTime }
                    DatePickerDialog(
                        context,
                        { _, year, month, day ->
                            cal.set(Calendar.YEAR, year)
                            cal.set(Calendar.MONTH, month)
                            cal.set(Calendar.DAY_OF_MONTH, day)
                            TimePickerDialog(
                                context,
                                { _, hour, minute ->
                                    cal.set(Calendar.HOUR_OF_DAY, hour)
                                    cal.set(Calendar.MINUTE, minute)
                                    startTime = cal.timeInMillis
                                },
                                cal.get(Calendar.HOUR_OF_DAY),
                                cal.get(Calendar.MINUTE),
                                false
                            ).show()
                        },
                        cal.get(Calendar.YEAR),
                        cal.get(Calendar.MONTH),
                        cal.get(Calendar.DAY_OF_MONTH)
                    ).show()
                }
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (showCancel) {
                    OutlinedButton(onClick = onCancel) { Text("取消") }
                }
                Button(
                    onClick = {
                        if (title.isBlank()) return@Button
                        onSubmit(title, note, startTime)
                        if (!showCancel) {
                            title = ""
                            note = ""
                            startTime = System.currentTimeMillis()
                        }
                    }
                ) {
                    Text(submitLabel)
                }
            }
        }
    }
}

// ============ 音乐 ============
@Composable
private fun MusicTab(viewModel: MainViewModel) {
    val songs by viewModel.songs.collectAsState()
    val playback by viewModel.playbackState.collectAsState()

    // 文件选择器：选择本地音频
    val launcher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.importSong(it) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // 播放控制卡片
        if (playback.currentSong != null) {
            NowPlayingCard(playback, viewModel)
            Spacer(Modifier.height(12.dp))
        }

        // 导入按钮 + 播放全部
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            androidx.compose.material3.Button(
                onClick = {
                    launcher.launch(arrayOf("audio/*"))
                },
                modifier = Modifier.weight(1f)
            ) {
                Text("导入歌曲")
            }
            if (songs.isNotEmpty()) {
                androidx.compose.material3.OutlinedButton(
                    onClick = { viewModel.playAll() },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("播放全部")
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        Text(
            "我的歌单（${songs.size}）",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        if (songs.isEmpty()) {
            Text(
                "还没有歌曲，点击「导入歌曲」从手机选择本地音乐文件。",
                color = TextSecondary,
                style = MaterialTheme.typography.bodyMedium
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(songs, key = { it.id }) { song ->
                    val isCurrent = playback.currentSong?.id == song.id
                    SongItem(
                        song = song,
                        isCurrent = isCurrent,
                        isPlaying = isCurrent && playback.isPlaying,
                        onClick = { viewModel.playSong(song) },
                        onDelete = { viewModel.deleteSong(song) }
                    )
                }
            }
        }
    }
}

@Composable
private fun NowPlayingCard(
    playback: com.pomodoro.cafe.service.PlaybackState,
    viewModel: MainViewModel
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "正在播放",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Spacer(Modifier.height(4.dp))
            Text(
                playback.currentSong?.title ?: "",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 1
            )
            Spacer(Modifier.height(8.dp))

            // 进度条
            androidx.compose.material3.Slider(
                value = playback.positionMs.toFloat().coerceAtLeast(0f),
                onValueChange = { viewModel.seekTo(it.toLong()) },
                valueRange = 0f..playback.durationMs.toFloat().coerceAtLeast(1f),
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    formatTime(playback.positionMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
                Text(
                    formatTime(playback.durationMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }

            Spacer(Modifier.height(8.dp))

            // 控制按钮
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                IconButton(onClick = { viewModel.playPrevious() }) {
                    Icon(
                        Icons.Filled.SkipPrevious,
                        contentDescription = "上一首",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                androidx.compose.material3.FilledIconButton(
                    onClick = { viewModel.togglePlay() },
                    modifier = Modifier.size(56.dp)
                ) {
                    Icon(
                        if (playback.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (playback.isPlaying) "暂停" else "播放",
                        modifier = Modifier.size(32.dp)
                    )
                }
                IconButton(onClick = { viewModel.playNext() }) {
                    Icon(
                        Icons.Filled.SkipNext,
                        contentDescription = "下一首",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }
    }
}

@Composable
private fun SongItem(
    song: com.pomodoro.cafe.data.SongEntity,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = if (isCurrent) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                if (isPlaying) Icons.Filled.Pause else Icons.Filled.MusicNote,
                contentDescription = null,
                tint = if (isCurrent) MaterialTheme.colorScheme.primary else TextSecondary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.size(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    song.title,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    song.artist,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
            IconButton(onClick = onDelete) {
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

private fun formatTime(ms: Long): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val mm = totalSec / 60
    val ss = totalSec % 60
    return String.format("%02d:%02d", mm, ss)
}
