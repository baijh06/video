package com.example.musicplayer.model

/**
 * 播放器状态
 */
data class PlayerState(
    val isPlaying: Boolean = false,
    val currentSong: Song? = null,
    val currentPosition: Long = 0, // 当前播放位置（毫秒）
    val duration: Long = 0,        // 总时长（毫秒）
    val playMode: PlayMode = PlayMode.SEQUENCE,
    val playlist: List<Song> = emptyList(),
    val currentIndex: Int = -1,
    val volume: Float = 1.0f,      // 音量（0.0 - 1.0）
    val playbackSpeed: Float = 1.0f,
    val lastError: String? = null
)
