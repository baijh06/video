package com.example.musicplayer.player

/**
 * 平台相关的MusicPlayer工厂
 */
expect class MusicPlayerFactory {
    fun createPlayer(): MusicPlayer
}
