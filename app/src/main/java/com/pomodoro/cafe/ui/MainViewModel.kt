package com.pomodoro.cafe.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pomodoro.cafe.data.CardCatalog
import com.pomodoro.cafe.data.CardEntity
import com.pomodoro.cafe.data.DiaryEntity
import com.pomodoro.cafe.data.FocusSessionEntity
import com.pomodoro.cafe.data.PlayerEntity
import com.pomodoro.cafe.data.ScheduleEntity
import com.pomodoro.cafe.data.SongEntity
import com.pomodoro.cafe.data.TaskEntity
import com.pomodoro.cafe.data.TimerSettingsEntity
import com.pomodoro.cafe.domain.GachaEngine
import com.pomodoro.cafe.domain.TimerStatus
import com.pomodoro.cafe.service.MusicPlayer
import com.pomodoro.cafe.service.SoundEffects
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

    /** 用户自制 UR 卡列表 */
    val customCards: StateFlow<List<CardEntity>> = db.cardDao().getCustom()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val player: StateFlow<PlayerEntity> = db.playerDao().getPlayer()
        .map { it ?: PlayerEntity() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PlayerEntity())

    // ===== 计时设置与专注统计 =====
    val timerSettings: StateFlow<TimerSettingsEntity> = db.timerSettingsDao().getSettings()
        .map { it ?: TimerSettingsEntity() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TimerSettingsEntity())

    val focusSessions: StateFlow<List<FocusSessionEntity>> = db.focusSessionDao().getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** 今日累计专注分钟数（按真实秒数求和后折算分钟，向下取整） */
    val todayFocusMinutes: StateFlow<Int> = focusSessions
        .map { list -> list.filter { it.dateKey == todayKey() }.sumOf { it.durationSeconds } / 60 }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    /** 最近 7 天每日专注分钟数（从早到晚） */
    val weeklyFocusStats: StateFlow<List<DayFocusStat>> = focusSessions
        .map { list -> buildWeeklyStats(list) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** 全部历史：dateKey("yyyy-MM-dd") -> 当日专注分钟数，供学习日历查询任意一天 */
    val dailyFocusMinutes: StateFlow<Map<String, Int>> = focusSessions
        .map { list ->
            list.groupBy { it.dateKey }
                .mapValues { (_, items) -> items.sumOf { it.durationSeconds } / 60 }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    // ===== 抽卡结果提示 =====
    private val _drawResult = MutableStateFlow<CardEntity?>(null)
    val drawResult: StateFlow<CardEntity?> = _drawResult.asStateFlow()

    private val _toast = MutableStateFlow<String?>(null)
    val toast: StateFlow<String?> = _toast.asStateFlow()

    init {
        // 引擎状态恢复与按秒结算已由 PomodoroApp 常驻处理（不依赖界面存活），
        // 这里只订阅面向界面的提示事件。
        viewModelScope.launch {
            (getApplication() as com.pomodoro.cafe.PomodoroApp).globalToast.collect { msg ->
                _toast.value = msg
            }
        }
        viewModelScope.launch {
            TimerService.engine.focusCompleted.collect { event ->
                _toast.value = "专注阶段完成 +${event.minutes} 分钟，休息一下吧"
            }
        }
        viewModelScope.launch {
            TimerService.engine.allCyclesCompleted.collect { timestamp ->
                if (timestamp > 0) {
                    val cycles = timerSettings.value.cycles
                    _toast.value = "🎉 完成本轮 $cycles 次专注！点击开始可开启新一轮"
                }
            }
        }
    }

    private fun applySettingsToEngine(settings: TimerSettingsEntity) {
        TimerService.engine.updateSettings(
            focusMinutes = settings.focusMinutes,
            shortBreakMinutes = settings.shortBreakMinutes,
            longBreakMinutes = settings.longBreakMinutes,
            cycles = settings.cycles
        )
    }

    /** 保存自定义时长与循环次数，并即时生效 */
    fun saveTimerSettings(
        focusMinutes: Int,
        shortBreakMinutes: Int,
        longBreakMinutes: Int,
        cycles: Int
    ) {
        val safeFocus = focusMinutes.coerceIn(1, 180)
        val safeShort = shortBreakMinutes.coerceIn(1, 60)
        val safeLong = longBreakMinutes.coerceIn(1, 90)
        val safeCycles = cycles.coerceIn(1, 20)
        val settings = TimerSettingsEntity(
            focusMinutes = safeFocus,
            shortBreakMinutes = safeShort,
            longBreakMinutes = safeLong,
            cycles = safeCycles
        )
        viewModelScope.launch {
            db.timerSettingsDao().save(settings)
            applySettingsToEngine(settings)
            _toast.value = "已保存：专注 ${safeFocus} 分 · 循环 ${safeCycles} 轮"
        }
    }

    // ===== 计时控制 =====
    fun startTimer() {
        TimerService.start(getApplication())
        TimerService.engine.start()
        SoundEffects.playStart()
    }

    fun pauseTimer() {
        TimerService.engine.pause()
    }

    fun toggleTimer() {
        val wasRunning = TimerService.engine.state.value.status == TimerStatus.RUNNING
        TimerService.engine.toggle()
        if (!wasRunning && TimerService.engine.state.value.status == TimerStatus.RUNNING) {
            SoundEffects.playStart()
        }
    }

    fun resetTimer() {
        TimerService.engine.reset()
    }

    fun skipPhase() {
        TimerService.engine.skip()
    }

    /** 随时结束本次计时：结算真实专注时长、停止后台服务，并播放轻盈升级音效 */
    fun finishTimer() {
        TimerService.engine.finish()
        TimerService.stop(getApplication())
        SoundEffects.playLevelUp()
    }

    fun switchPhase(phase: com.pomodoro.cafe.domain.Phase) {
        TimerService.engine.switchPhase(phase)
    }

    /** 本轮全部完成后，开启新一轮循环 */
    fun startNewCycle() {
        TimerService.engine.startNewCycle()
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

    /** 修改已有日记（保留原 id 与创建时间，随时补写内容/改心情） */
    fun updateDiary(diary: DiaryEntity, title: String, content: String, mood: Int) {
        if (title.isBlank() && content.isBlank()) return
        viewModelScope.launch {
            db.diaryDao().update(
                diary.copy(title = title.trim(), content = content, mood = mood)
            )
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

    /** 修改已有日程（保留原 id 与创建时间，可改标题/备注/时间） */
    fun updateSchedule(schedule: ScheduleEntity, title: String, note: String, startTime: Long) {
        if (title.isBlank()) return
        viewModelScope.launch {
            db.scheduleDao().update(
                schedule.copy(title = title.trim(), note = note, startTime = startTime)
            )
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

    /**
     * 新建用户自制 UR 传说卡，加入抽卡池（obtained=false）。
     * 角色名、作品/IP、题材由用户填写；卡面可选从相册导入。
     */
    fun addCustomCard(name: String, series: String, genre: String, imageUri: Uri? = null) {
        viewModelScope.launch {
            try {
                val cleanName = name.trim()
                val cleanSeries = series.trim().ifBlank { "自制角色" }
                val cleanGenre = genre.trim().ifBlank { CardCatalog.Genre.CUSTOM }
                if (cleanName.isBlank()) {
                    _toast.value = "请填写角色名"
                    return@launch
                }
                val app = getApplication<Application>()
                val newId = maxOf(10000, (db.cardDao().maxCardId() ?: 0) + 1)
                var imagePath = CardCatalog.placeholderImage(newId, CardCatalog.Rarity.UR)
                if (imageUri != null) {
                    val dir = app.filesDir.resolve("cards")
                    dir.mkdirs()
                    val ext = imageUri.lastPathSegment?.substringAfterLast('.', "")
                        ?.takeIf { it.isNotBlank() && it.length <= 5 } ?: "jpg"
                    val target = dir.resolve("card_${newId}_${System.currentTimeMillis()}.$ext")
                    val input = app.contentResolver.openInputStream(imageUri)
                        ?: throw IllegalStateException("无法读取所选图片")
                    input.use { src -> target.outputStream().use { dst -> src.copyTo(dst) } }
                    imagePath = target.absolutePath
                }
                db.cardDao().insertAll(
                    listOf(
                        CardEntity(
                            cardId = newId,
                            name = cleanName,
                            rarity = CardCatalog.Rarity.UR,
                            imagePath = imagePath,
                            obtained = false,
                            series = cleanSeries,
                            genre = cleanGenre,
                            isCustom = true
                        )
                    )
                )
                _toast.value = "UR「$cleanName」已加入卡池，抽中概率约 1%"
            } catch (e: Exception) {
                _toast.value = "创建自制卡失败：${e.message}"
            }
        }
    }

    /** 删除用户自制卡（同时清理其自定义卡图文件） */
    fun deleteCustomCard(card: CardEntity) {
        if (!card.isCustom) return
        viewModelScope.launch {
            db.cardDao().delete(card)
            if (!CardCatalog.isDefaultImage(card.imagePath)) {
                try { java.io.File(card.imagePath).delete() } catch (_: Exception) { }
            }
            _toast.value = "已删除自制卡「${card.name}」"
        }
    }

    /** 为指定卡片导入自定义卡图（相册截图），拷贝进私有目录并保存路径 */
    fun importCardImage(card: CardEntity, uri: Uri) {
        viewModelScope.launch {
            try {
                val app = getApplication<Application>()
                val dir = app.filesDir.resolve("cards")
                dir.mkdirs()
                val ext = uri.lastPathSegment?.substringAfterLast('.', "")
                    ?.takeIf { it.isNotBlank() && it.length <= 5 } ?: "jpg"
                val target = dir.resolve("card_${card.cardId}_${System.currentTimeMillis()}.$ext")
                val input = app.contentResolver.openInputStream(uri)
                    ?: throw IllegalStateException("无法读取所选图片")
                input.use { src -> target.outputStream().use { dst -> src.copyTo(dst) } }
                db.cardDao().update(card.copy(imagePath = target.absolutePath))
                _toast.value = "已为「${card.name}」设置卡面"
            } catch (e: Exception) {
                _toast.value = "卡面设置失败：${e.message}"
            }
        }
    }

    /** 恢复卡片默认占位卡面 */
    fun resetCardImage(card: CardEntity) {
        viewModelScope.launch {
            db.cardDao().update(
                card.copy(imagePath = CardCatalog.placeholderImage(card.cardId, card.rarity))
            )
            _toast.value = "已恢复「${card.name}」的默认卡面"
        }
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

    /** 是否已加入电池优化白名单（未加入时国产 ROM 易在切后台后杀掉计时服务） */
    fun isIgnoringBatteryOptimizations(): Boolean {
        return try {
            val app = getApplication<Application>()
            val pm = app.getSystemService(android.content.Context.POWER_SERVICE) as android.os.PowerManager
            pm.isIgnoringBatteryOptimizations(app.packageName)
        } catch (_: Exception) {
            false
        }
    }

    override fun onCleared() {
        super.onCleared()
        MusicPlayer.release()
    }
}

/** 某一天的学习时长统计 */
data class DayFocusStat(
    val dateKey: String,
    val label: String,
    val minutes: Int,
    val isToday: Boolean
)

private fun todayKey(): String = dateKeyOf(System.currentTimeMillis())

private fun dateKeyOf(timestamp: Long): String =
    java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
        .format(java.util.Date(timestamp))

/** 生成最近 7 天（含今天）每天的专注分钟数 */
private fun buildWeeklyStats(sessions: List<FocusSessionEntity>): List<DayFocusStat> {
    val byDate = sessions.groupBy { it.dateKey }
        .mapValues { (_, list) -> list.sumOf { it.durationSeconds } / 60 }
    val fmt = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
    val cal = java.util.Calendar.getInstance()
    cal.add(java.util.Calendar.DAY_OF_YEAR, -6)
    val weekdayNames = arrayOf("日", "一", "二", "三", "四", "五", "六")
    return (0..6).map { i ->
        if (i > 0) cal.add(java.util.Calendar.DAY_OF_YEAR, 1)
        val key = fmt.format(cal.time)
        DayFocusStat(
            dateKey = key,
            label = weekdayNames[cal.get(java.util.Calendar.DAY_OF_WEEK) - 1],
            minutes = byDate[key] ?: 0,
            isToday = i == 6
        )
    }
}
