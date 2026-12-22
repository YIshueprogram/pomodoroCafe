package com.pomodoro.cafe.service

import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.pomodoro.cafe.data.SongEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

/** 播放状态 */
data class PlaybackState(
    val isPlaying: Boolean = false,
    val currentSong: SongEntity? = null,
    val positionMs: Long = 0,
    val durationMs: Long = 0
)

/**
 * 音乐播放器（单例）：基于 Media3 ExoPlayer，供 UI 直接使用。
 */
object MusicPlayer {

    private var player: ExoPlayer? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var progressJob: Job? = null

    private val _state = MutableStateFlow(PlaybackState())
    val state: StateFlow<PlaybackState> = _state.asStateFlow()

    /** 当前播放列表 */
    private var playlist: List<SongEntity> = emptyList()
    private var currentIndex = -1

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.value = _state.value.copy(isPlaying = isPlaying)
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            // 切歌时更新当前歌曲
            val idx = player?.currentMediaItemIndex ?: -1
            if (idx in playlist.indices) {
                currentIndex = idx
                _state.value = _state.value.copy(currentSong = playlist[idx])
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_ENDED) {
                playNext()
            }
        }
    }

    private fun ensurePlayer(context: Context): ExoPlayer {
        return player ?: ExoPlayer.Builder(context).build().also { p ->
            p.addListener(listener)
            player = p
            // 定时刷新进度
            startProgressUpdater(p)
        }
    }

    private fun startProgressUpdater(p: ExoPlayer) {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (true) {
                delay(500)
                if (p.isPlaying) {
                    _state.value = _state.value.copy(
                        positionMs = p.currentPosition,
                        durationMs = p.duration.takeIf { it > 0 } ?: _state.value.durationMs
                    )
                }
            }
        }
    }

    /** 设置播放列表并播放指定歌曲 */
    fun play(context: Context, songs: List<SongEntity>, startIndex: Int = 0) {
        if (songs.isEmpty()) return
        playlist = songs
        currentIndex = startIndex.coerceIn(0, songs.size - 1)

        val p = ensurePlayer(context)
        p.setMediaItems(
            songs.map { MediaItem.fromUri(Uri.fromFile(File(it.localPath))) },
            currentIndex,
            0
        )
        p.prepare()
        p.play()
        _state.value = PlaybackState(
            isPlaying = true,
            currentSong = songs[currentIndex],
            durationMs = songs[currentIndex].durationMs
        )
    }

    /** 播放/暂停切换 */
    fun toggle(context: Context) {
        val p = ensurePlayer(context)
        if (p.isPlaying) p.pause() else p.play()
    }

    fun pause(context: Context) {
        ensurePlayer(context).pause()
    }

    fun resume(context: Context) {
        ensurePlayer(context).play()
    }

    /** 播放指定歌曲 */
    fun playSong(context: Context, song: SongEntity) {
        val idx = playlist.indexOfFirst { it.id == song.id }
        if (idx >= 0) {
            play(context, playlist, idx)
        } else {
            play(context, listOf(song), 0)
        }
    }

    fun playNext() {
        if (playlist.isEmpty()) return
        val next = (currentIndex + 1) % playlist.size
        player?.seekTo(next, 0)
        player?.play()
    }

    fun playPrevious() {
        if (playlist.isEmpty()) return
        val prev = if (currentIndex - 1 < 0) playlist.size - 1 else currentIndex - 1
        player?.seekTo(prev, 0)
        player?.play()
    }

    fun seekTo(positionMs: Long) {
        player?.seekTo(positionMs)
    }

    fun release() {
        progressJob?.cancel()
        player?.release()
        player = null
        _state.value = PlaybackState()
    }
}
