package com.example.musicplayer.settings

import kotlinx.coroutines.flow.Flow

/**
 * 设置管理器接口
 */
interface SettingsManager {
    /**
     * 获取播放速度
     */
    fun getPlaybackSpeed(): Flow<Float>
    
    /**
     * 设置播放速度
     */
    suspend fun setPlaybackSpeed(speed: Float)
    
    /**
     * 获取音量
     */
    fun getVolume(): Flow<Float>
    
    /**
     * 设置音量
     */
    suspend fun setVolume(volume: Float)
    
    /**
     * 获取上次播放位置
     */
    fun getLastPlayPosition(): Flow<Long>
    
    /**
     * 设置上次播放位置
     */
    suspend fun setLastPlayPosition(position: Long)
    
    /**
     * 获取上次播放歌曲ID
     */
    fun getLastSongId(): Flow<String?>
    
    /**
     * 设置上次播放歌曲ID
     */
    suspend fun setLastSongId(songId: String?)
    
    /**
     * 获取收藏歌曲ID列表
     */
    fun getFavoriteSongIds(): Flow<Set<String>>
    
    /**
     * 添加收藏
     */
    suspend fun addFavorite(songId: String)
    
    /**
     * 取消收藏
     */
    suspend fun removeFavorite(songId: String)
    
    /**
     * 切换收藏状态
     */
    suspend fun toggleFavorite(songId: String)
}
