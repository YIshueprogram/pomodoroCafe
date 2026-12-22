package com.pomodoro.cafe.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pomodoro.cafe.data.CardCatalog
import com.pomodoro.cafe.data.CardEntity
import com.pomodoro.cafe.data.DiaryEntity
import com.pomodoro.cafe.data.PlayerEntity
import com.pomodoro.cafe.data.ScheduleEntity
import com.pomodoro.cafe.data.SongEntity
import com.pomodoro.cafe.data.TaskEntity
import com.pomodoro.cafe.domain.GachaEngine
import com.pomodoro.cafe.domain.LevelSystem
import com.pomodoro.cafe.service.MusicPlayer
import com.pomodoro.cafe.service.TimerService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * 主 ViewModel：整合所有数据流与业务逻辑。
 */
class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val db = (app as com.pomodoro.cafe.PomodoroApp).database

    // ===== 计时状态（来自 Service 单例引擎） =====
    val timerState = TimerService.engine.state

    // ===== 数据流 =====
    val tasks: StateFlow<List<TaskEntity>> = db.taskDao().getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val diaries: StateFlow<List<DiaryEntity>> = db.diaryDao().getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val schedules: StateFlow<List<ScheduleEntity>> = db.scheduleDao().getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val songs: StateFlow<List<SongEntity>> = db.songDao().getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** 播放状态 */
    val playbackState = MusicPlayer.state

    val cards: StateFlow<List<CardEntity>> = db.cardDao().getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val player: StateFlow<PlayerEntity> = db.playerDao().getPlayer()
        .map { it ?: PlayerEntity() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PlayerEntity())

    // ===== 抽卡结果提示 =====
    private val _drawResult = MutableStateFlow<CardEntity?>(null)
    val drawResult: StateFlow<CardEntity?> = _drawResult.asStateFlow()

    private val _toast = MutableStateFlow<String?>(null)
    val toast: StateFlow<String?> = _toast.asStateFlow()

    init {
        viewModelScope.launch {
            seedDataIfNeeded()
        }
        // 监听专注完成事件，自动结算经验/卡包
        viewModelScope.launch {
            TimerService.engine.focusCompleted.collect { timestamp ->
                if (timestamp > 0) {
                    onFocusCompleted()
                }
            }
        }
    }

    /** 首次启动：写入初始玩家和卡池 */
    private suspend fun seedDataIfNeeded() {
        if (db.playerDao().getPlayer().first() == null) {
            db.playerDao().insert(PlayerEntity())
        }
        if (db.cardDao().totalCount() == 0) {
            db.cardDao().insertAll(CardCatalog.CARD_POOL)
        }
    }

    // ===== 计时控制 =====
    fun startTimer() {
        TimerService.start(getApplication())
        TimerService.engine.start()
    }

    fun pauseTimer() {
        TimerService.engine.pause()
    }

    fun toggleTimer() {
        TimerService.engine.toggle()
    }

    fun resetTimer() {
        TimerService.engine.reset()
    }

    fun skipPhase() {
        TimerService.engine.skip()
    }

    fun switchPhase(phase: com.pomodoro.cafe.domain.Phase) {
        TimerService.engine.switchPhase(phase)
    }

    /** 专注阶段完成：结算经验 + 升级给卡包 */
    fun onFocusCompleted() {
        viewModelScope.launch {
            val p = db.playerDao().getPlayer().first() ?: PlayerEntity()
            // 一次专注默认 25 分钟经验
            val minutes = 25
            val result = LevelSystem.addExp(p.level, p.exp, minutes * LevelSystem.EXP_PER_MINUTE)
            val packsGained = result.levelsGained // 每升 1 级给 1 个卡包
            val updated = p.copy(
                level = result.newLevel,
                exp = result.newExp,
                cardPacks = p.cardPacks + packsGained,
                totalFocusMinutes = p.totalFocusMinutes + minutes
            )
            db.playerDao().insert(updated)
            if (packsGained > 0) {
                _toast.value = "升级啦！Lv.${result.newLevel}，获得 ${packsGained} 个卡包"
            } else {
                _toast.value = "专注完成 +${minutes} 经验"
            }
        }
    }

    // ===== 任务 =====
    fun addTask(title: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            db.taskDao().insert(TaskEntity(title = title.trim()))
        }
    }

    fun toggleTask(task: TaskEntity) {
        viewModelScope.launch {
            db.taskDao().setDone(task.id, !task.isDone)
        }
    }

    fun deleteTask(task: TaskEntity) {
        viewModelScope.launch {
            db.taskDao().delete(task)
        }
    }

    // ===== 日记 =====
    fun addDiary(title: String, content: String, mood: Int) {
        if (title.isBlank() && content.isBlank()) return
        viewModelScope.launch {
            db.diaryDao().insert(DiaryEntity(title = title.trim(), content = content, mood = mood))
        }
    }

    fun deleteDiary(diary: DiaryEntity) {
        viewModelScope.launch {
            db.diaryDao().delete(diary)
        }
    }

    // ===== 日程 =====
    fun addSchedule(title: String, note: String, startTime: Long) {
        if (title.isBlank()) return
        viewModelScope.launch {
            db.scheduleDao().insert(ScheduleEntity(title = title.trim(), note = note, startTime = startTime))
        }
    }

    fun deleteSchedule(schedule: ScheduleEntity) {
        viewModelScope.launch {
            db.scheduleDao().delete(schedule)
        }
    }

    // ===== 抽卡 =====
    fun drawCard() {
        viewModelScope.launch {
            val p = db.playerDao().getPlayer().first() ?: return@launch
            if (p.cardPacks <= 0) {
                _toast.value = "卡包不足，先去专注升级吧！"
                return@launch
            }
            val unobtained = db.cardDao().getUnobtained()
            if (unobtained.isEmpty()) {
                _toast.value = "你已经集齐全部卡片啦！"
                return@launch
            }
            val card = GachaEngine.draw(unobtained) ?: return@launch
            db.cardDao().markObtained(card.cardId, System.currentTimeMillis())
            db.playerDao().insert(p.copy(cardPacks = p.cardPacks - 1))
            _drawResult.value = card
        }
    }

    fun clearDrawResult() {
        _drawResult.value = null
    }

    fun clearToast() {
        _toast.value = null
    }

    // ===== 卡片仓库进度 =====
    val cardProgress: StateFlow<Pair<Int, Int>> = cards
        .map { list -> list.count { it.obtained } to list.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0 to 0)

    // ===== 音乐 =====
    /**
     * 导入本地歌曲：从 Uri 读取文件，拷贝到应用私有目录，写入数据库。
     */
    fun importSong(uri: Uri) {
        viewModelScope.launch {
            try {
                val app = getApplication<Application>()
                val resolver = app.contentResolver
                val info = querySongInfo(uri)

                // 拷贝到应用私有目录（保留原扩展名）
                val dir = app.filesDir.resolve("music")
                dir.mkdirs()
                val ext = info.extension ?: "mp3"
                val fileName = "song_${System.currentTimeMillis()}.$ext"
                val target = dir.resolve(fileName)

                val input = resolver.openInputStream(uri)
                    ?: throw IllegalStateException("无法读取所选文件")
                input.use { src ->
                    target.outputStream().use { dst ->
                        src.copyTo(dst)
                    }
                }

                db.songDao().insert(
                    SongEntity(
                        title = info.title,
                        artist = info.artist,
                        localPath = target.absolutePath,
                        durationMs = info.durationMs
                    )
                )
                _toast.value = "已导入：${info.title}"
            } catch (e: Exception) {
                _toast.value = "导入失败：${e.message}"
            }
        }
    }

    private data class SongInfo(
        val title: String,
        val artist: String,
        val extension: String?,
        val durationMs: Long
    )

    /** 从 MediaStore 查询歌曲元信息（标题、艺术家、时长、扩展名） */
    private fun querySongInfo(uri: Uri): SongInfo {
        return try {
            val resolver = getApplication<Application>().contentResolver
            val cursor = resolver.query(
                uri,
                arrayOf(
                    android.provider.MediaStore.Audio.AudioColumns.TITLE,
                    android.provider.MediaStore.Audio.AudioColumns.ARTIST,
                    android.provider.MediaStore.Audio.AudioColumns.DURATION,
                    android.provider.MediaStore.Audio.AudioColumns.DISPLAY_NAME
                ),
                null, null, null
            )
            cursor?.use {
                if (it.moveToFirst()) {
                    val titleIdx = it.getColumnIndex(android.provider.MediaStore.Audio.AudioColumns.TITLE)
                    val artistIdx = it.getColumnIndex(android.provider.MediaStore.Audio.AudioColumns.ARTIST)
                    val durIdx = it.getColumnIndex(android.provider.MediaStore.Audio.AudioColumns.DURATION)
                    val nameIdx = it.getColumnIndex(android.provider.MediaStore.Audio.AudioColumns.DISPLAY_NAME)

                    val title = if (titleIdx >= 0) it.getString(titleIdx) else null
                    val artist = if (artistIdx >= 0) it.getString(artistIdx) else "未知艺术家"
                    val duration = if (durIdx >= 0) it.getLong(durIdx) else 0L
                    val displayName = if (nameIdx >= 0) it.getString(nameIdx) else null

                    SongInfo(
                        title = title?.takeIf { t -> t.isNotBlank() } ?: displayName?.substringBeforeLast('.') ?: "未知歌曲",
                        artist = artist?.takeIf { a -> a.isNotBlank() } ?: "未知艺术家",
                        extension = displayName?.substringAfterLast('.', "")?.takeIf { it.isNotBlank() }
                            ?: uri.lastPathSegment?.substringAfterLast('.', "")?.takeIf { it.isNotBlank() },
                        durationMs = duration
                    )
                } else {
                    fallbackSongInfo(uri)
                }
            } ?: fallbackSongInfo(uri)
        } catch (e: Exception) {
            fallbackSongInfo(uri)
        }
    }

    private fun fallbackSongInfo(uri: Uri): SongInfo {
        val last = uri.lastPathSegment ?: "unknown"
        return SongInfo(
            title = last.substringBeforeLast('.'),
            artist = "未知艺术家",
            extension = last.substringAfterLast('.', "").takeIf { it.isNotBlank() },
            durationMs = 0
        )
    }

    fun playSong(song: SongEntity) {
        // 用完整歌单播放，定位到该曲，这样「上一首/下一首」能遍历整个歌单
        val list = songs.value
        if (list.isNotEmpty()) {
            val idx = list.indexOfFirst { it.id == song.id }
            MusicPlayer.play(getApplication(), list, if (idx >= 0) idx else 0)
        } else {
            MusicPlayer.playSong(getApplication(), song)
        }
    }

    fun playAll() {
        val list = songs.value
        if (list.isNotEmpty()) {
            MusicPlayer.play(getApplication(), list, 0)
        }
    }

    fun togglePlay() {
        MusicPlayer.toggle(getApplication())
    }

    fun playNext() {
        MusicPlayer.playNext()
    }

    fun playPrevious() {
        MusicPlayer.playPrevious()
    }

    fun seekTo(positionMs: Long) {
        MusicPlayer.seekTo(positionMs)
    }

    fun deleteSong(song: SongEntity) {
        viewModelScope.launch {
            db.songDao().delete(song)
            // 删除文件
            try {
                java.io.File(song.localPath).delete()
            } catch (_: Exception) { }
            // 如果删的是正在播放的歌，停止
            if (MusicPlayer.state.value.currentSong?.id == song.id) {
                MusicPlayer.release()
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        MusicPlayer.release()
    }
}
