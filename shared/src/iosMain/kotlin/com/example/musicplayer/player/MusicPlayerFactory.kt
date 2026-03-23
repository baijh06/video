package com.example.musicplayer.player

/**
 * iOS平台的MusicPlayerFactory实现（暂时为空）
 */
actual class MusicPlayerFactory {
    actual fun createPlayer(): MusicPlayer {
        // TODO: 实现iOS版本的播放器
        return object : MusicPlayer {
            override fun play(song: com.example.musicplayer.model.Song) {}
            override fun resume() {}
            override fun pause() {}
            override fun stop() {}
            override fun seekTo(position: Long) {}
            override fun getCurrentPosition(): Long = 0L
            override fun getDuration(): Long = 0L
            override fun isPlaying(): Boolean = false
            override fun setVolume(volume: Float) {}
            override fun setPlaybackSpeed(speed: Float) {}
            override fun setOnCompletionListener(listener: (() -> Unit)?) {}
            override fun setOnErrorListener(listener: ((error: String) -> Unit)?) {}
            override fun setOnPreparedListener(listener: (() -> Unit)?) {}
            override fun release() {}
        }
    }
}
