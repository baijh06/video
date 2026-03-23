package com.example.musicplayer.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.musicplayer.model.PlayMode
import com.example.musicplayer.model.PlayerState
import com.example.musicplayer.model.Song
import com.example.musicplayer.player.MusicPlayer
import com.example.musicplayer.player.MusicPlayerFactory
import com.example.musicplayer.player.PlaybackNavigator
import com.example.musicplayer.settings.SettingsManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * 音乐播放器ViewModel
 */
class MusicPlayerViewModel(
    private val playerFactory: MusicPlayerFactory,
    private val settingsManager: SettingsManager
) : ViewModel() {
    
    private val player: MusicPlayer = playerFactory.createPlayer()
    
    private val _playerState = MutableStateFlow(PlayerState())
    val playerState: StateFlow<PlayerState> = _playerState.asStateFlow()
    
    private val _favoriteSongIds = MutableStateFlow<Set<String>>(emptySet())
    val favoriteSongIds: StateFlow<Set<String>> = _favoriteSongIds.asStateFlow()

    private val navigator = PlaybackNavigator()
    private var pendingRestoreSongId: String? = null
    private var pendingRestorePosition: Long = 0L
    private var pendingSeekAfterPrepare: Long = 0L
    private var restoredFromHistory = false
    private var lastSavedPosition = 0L
    
    init {
        // 设置播放完成监听
        player.setOnCompletionListener {
            onPlaybackCompleted()
        }
        
        // 设置错误监听
        player.setOnErrorListener { error ->
            _playerState.update { it.copy(lastError = error) }
        }
        
        // 设置准备完成监听
        player.setOnPreparedListener {
            // 从播放器获取实际的duration
            val actualDuration = player.getDuration()
            if (pendingSeekAfterPrepare > 0L) {
                player.seekTo(pendingSeekAfterPrepare)
            }
            _playerState.update {
                it.copy(
                    duration = actualDuration,
                    currentPosition = pendingSeekAfterPrepare
                )
            }
            pendingSeekAfterPrepare = 0L
        }
        
        // 加载收藏列表
        viewModelScope.launch {
            settingsManager.getFavoriteSongIds().collect { favorites ->
                _favoriteSongIds.value = favorites
                // 更新播放列表中的收藏状态
                updatePlaylistFavoriteStatus()
            }
        }

        viewModelScope.launch {
            val savedVolume = settingsManager.getVolume().first().coerceIn(0f, 1f)
            player.setVolume(savedVolume)
            _playerState.update { it.copy(volume = savedVolume) }
        }

        viewModelScope.launch {
            val savedSpeed = settingsManager.getPlaybackSpeed().first().coerceIn(0.5f, 2f)
            player.setPlaybackSpeed(savedSpeed)
            _playerState.update { it.copy(playbackSpeed = savedSpeed) }
        }

        viewModelScope.launch {
            pendingRestoreSongId = settingsManager.getLastSongId().first()
            pendingRestorePosition = settingsManager.getLastPlayPosition().first().coerceAtLeast(0L)
        }
    }
    
    /**
     * 设置播放列表
     */
    fun setPlaylist(songs: List<Song>) {
        navigator.onPlaylistChanged()
        _playerState.update { it.copy(playlist = songs) }
        tryRestoreFromHistory(songs)
    }
    
    /**
     * 播放指定索引的歌曲
     */
    fun playSongAtIndex(index: Int, startPosition: Long = 0L) {
        val playlist = _playerState.value.playlist
        if (index in playlist.indices) {
            val song = playlist[index]
            pendingSeekAfterPrepare = startPosition.coerceAtLeast(0L)
            player.play(song)
            navigator.onSongStarted(index)
            _playerState.update {
                it.copy(
                    currentSong = song,
                    currentIndex = index,
                    isPlaying = true,
                    currentPosition = pendingSeekAfterPrepare,
                    duration = song.duration.coerceAtLeast(1000), // 至少1秒，实际值在onPrepared中更新
                    lastError = null
                )
            }

            viewModelScope.launch {
                settingsManager.setLastSongId(song.id)
                settingsManager.setLastPlayPosition(pendingSeekAfterPrepare)
            }
        }
    }
    
    /**
     * 播放/暂停
     */
    fun togglePlayPause() {
        if (_playerState.value.isPlaying) {
            player.pause()
            _playerState.update { it.copy(isPlaying = false) }
        } else {
            if (_playerState.value.currentSong != null) {
                player.resume()
                _playerState.update { it.copy(isPlaying = true) }
            } else {
                // 如果没有当前歌曲，播放第一首
                playSongAtIndex(0)
            }
        }
    }
    
    /**
     * 上一曲
     */
    fun playPrevious() {
        val currentIndex = _playerState.value.currentIndex
        val playlist = _playerState.value.playlist
        
        if (playlist.isEmpty()) return

        val newIndex = navigator.resolvePrevious(
            currentIndex = currentIndex,
            playlistSize = playlist.size,
            mode = _playerState.value.playMode
        )

        if (newIndex == -1) return
        
        playSongAtIndex(newIndex)
    }
    
    /**
     * 下一曲
     */
    fun playNext() {
        val currentIndex = _playerState.value.currentIndex
        val playlist = _playerState.value.playlist
        val playMode = _playerState.value.playMode
        
        if (playlist.isEmpty()) return

        val newIndex = navigator.resolveNext(
            currentIndex = currentIndex,
            playlistSize = playlist.size,
            mode = playMode
        )

        if (newIndex == -1) return
        
        playSongAtIndex(newIndex)
    }
    
    /**
     * 切换播放模式
     */
    fun togglePlayMode() {
        val newMode = when (_playerState.value.playMode) {
            PlayMode.SEQUENCE -> PlayMode.SHUFFLE
            PlayMode.SHUFFLE -> PlayMode.LOOP_ONE
            PlayMode.LOOP_ONE -> PlayMode.SEQUENCE
        }
        _playerState.update { it.copy(playMode = newMode) }
    }
    
    /**
     * 跳转到指定位置
     */
    fun seekTo(position: Long) {
        player.seekTo(position)
        val safePosition = position.coerceAtLeast(0L)
        _playerState.update { it.copy(currentPosition = safePosition) }
        lastSavedPosition = safePosition
        viewModelScope.launch {
            settingsManager.setLastPlayPosition(safePosition)
        }
    }
    
    /**
     * 更新当前播放位置
     */
    fun updatePosition() {
        val position = player.getCurrentPosition()
        _playerState.update { it.copy(currentPosition = position) }

        if (abs(position - lastSavedPosition) >= 2000L) {
            lastSavedPosition = position
            viewModelScope.launch {
                settingsManager.setLastPlayPosition(position)
            }
        }
    }
    
    /**
     * 设置音量
     */
    fun setVolume(volume: Float) {
        val newVolume = volume.coerceIn(0f, 1f)
        player.setVolume(newVolume)
        _playerState.update { it.copy(volume = newVolume) }
        viewModelScope.launch {
            settingsManager.setVolume(newVolume)
        }
    }
    
    /**
     * 设置播放速度
     */
    fun setPlaybackSpeed(speed: Float) {
        val safeSpeed = speed.coerceIn(0.5f, 2f)
        player.setPlaybackSpeed(safeSpeed)
        _playerState.update { it.copy(playbackSpeed = safeSpeed) }
        viewModelScope.launch {
            settingsManager.setPlaybackSpeed(safeSpeed)
        }
    }
    
    /**
     * 播放完成回调
     */
    private fun onPlaybackCompleted() {
        when (_playerState.value.playMode) {
            PlayMode.LOOP_ONE -> {
                // 单曲循环：重新播放当前歌曲
                _playerState.value.currentSong?.let {
                    playSongAtIndex(_playerState.value.currentIndex.coerceAtLeast(0))
                }
            }
            PlayMode.SEQUENCE, PlayMode.SHUFFLE -> {
                // 顺序播放和随机播放：播放下一曲
                playNext()
            }
        }
    }
    
    /**
     * 切换收藏状态
     */
    fun toggleFavorite(songId: String) {
        viewModelScope.launch {
            settingsManager.toggleFavorite(songId)
        }
    }
    
    /**
     * 检查是否已收藏
     */
    fun isFavorite(songId: String): Boolean {
        return _favoriteSongIds.value.contains(songId)
    }
    
    /**
     * 获取收藏的歌曲列表
     */
    fun getFavoriteSongs(): List<Song> {
        val favorites = _favoriteSongIds.value
        return _playerState.value.playlist.filter { favorites.contains(it.id) }
    }
    
    /**
     * 更新播放列表中的收藏状态
     */
    private fun updatePlaylistFavoriteStatus() {
        val favorites = _favoriteSongIds.value
        val updatedPlaylist = _playerState.value.playlist.map { song ->
            song.copy(isFavorite = favorites.contains(song.id))
        }
        _playerState.update { it.copy(playlist = updatedPlaylist) }
    }

    private fun tryRestoreFromHistory(playlist: List<Song>) {
        if (restoredFromHistory || playlist.isEmpty()) return

        val savedId = pendingRestoreSongId
        if (savedId.isNullOrBlank()) {
            restoredFromHistory = true
            return
        }

        val targetIndex = playlist.indexOfFirst { it.id == savedId }
        if (targetIndex == -1) {
            restoredFromHistory = true
            return
        }

        restoredFromHistory = true
        playSongAtIndex(targetIndex, pendingRestorePosition)
        pendingRestoreSongId = null
        pendingRestorePosition = 0L
    }
    
    override fun onCleared() {
        viewModelScope.launch {
            settingsManager.setLastPlayPosition(_playerState.value.currentPosition)
            settingsManager.setLastSongId(_playerState.value.currentSong?.id)
        }
        super.onCleared()
        player.release()
    }
}
