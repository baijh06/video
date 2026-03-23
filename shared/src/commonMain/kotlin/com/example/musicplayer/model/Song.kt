package com.example.musicplayer.model

/**
 * 音乐数据模型
 */
data class Song(
    val id: String,
    val title: String,
    val artist: String,
    val album: String? = null,
    val duration: Long = 0, // 时长（毫秒）
    val path: String = "",
    val albumArt: String? = null,
    val isFavorite: Boolean = false
)
