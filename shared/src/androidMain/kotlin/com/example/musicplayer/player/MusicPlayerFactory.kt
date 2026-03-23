package com.example.musicplayer.player

import android.content.Context

/**
 * Android平台的MusicPlayerFactory实现
 */
actual class MusicPlayerFactory(private val context: Context) {
    actual fun createPlayer(): MusicPlayer {
        return AndroidMusicPlayer(context)
    }
}
