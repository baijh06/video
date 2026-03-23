package com.example.musicplayer.player

import com.example.musicplayer.model.Song

/**
 * 跨平台音乐播放器接口
 */
interface MusicPlayer {
    
    /**
     * 播放指定歌曲
     */
    fun play(song: Song)
    
    /**
     * 继续播放
     */
    fun resume()
    
    /**
     * 暂停播放
     */
    fun pause()
    
    /**
     * 停止播放
     */
    fun stop()
    
    /**
     * 跳转到指定位置（毫秒）
     */
    fun seekTo(position: Long)
    
    /**
     * 获取当前播放位置（毫秒）
     */
    fun getCurrentPosition(): Long
    
    /**
     * 获取总时长（毫秒）
     */
    fun getDuration(): Long
    
    /**
     * 是否正在播放
     */
    fun isPlaying(): Boolean
    
    /**
     * 设置音量（0.0 - 1.0）
     */
    fun setVolume(volume: Float)
    
    /**
     * 设置播放速度（0.5 - 2.0）
     */
    fun setPlaybackSpeed(speed: Float)
    
    /**
     * 设置播放完成监听器
     */
    fun setOnCompletionListener(listener: (() -> Unit)?)
    
    /**
     * 设置错误监听器
     */
    fun setOnErrorListener(listener: ((error: String) -> Unit)?)
    
    /**
     * 设置准备完成监听器
     */
    fun setOnPreparedListener(listener: (() -> Unit)?)
    
    /**
     * 释放资源
     */
    fun release()
}
