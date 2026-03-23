package com.example.musicplayer.scanner

import com.example.musicplayer.model.Song

/**
 * 音乐扫描器接口 - 平台相关实现
 */
interface MusicScanner {
    /**
     * 扫描本地音乐文件
     */
    suspend fun scanLocalMusic(): List<Song>
}
