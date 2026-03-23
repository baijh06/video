package com.example.musicplayer.player

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import com.example.musicplayer.model.Song
import java.io.IOException

/**
 * Android平台的音乐播放器实现
 */
class AndroidMusicPlayer(private val context: Context) : MusicPlayer {
    
    private var mediaPlayer: MediaPlayer? = null
    private var currentSong: Song? = null
    private var onCompletionListener: (() -> Unit)? = null
    private var onErrorListener: ((String) -> Unit)? = null
    private var onPreparedListener: (() -> Unit)? = null
    
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var audioFocusRequest: AudioFocusRequest? = null
    
    override fun play(song: Song) {
        try {
            // 请求音频焦点
            requestAudioFocus()
            
            // 释放之前的MediaPlayer
            release()
            
            // 创建新的MediaPlayer
            mediaPlayer = MediaPlayer().apply {
                try {
                    setDataSource(song.path)
                    
                    // 设置音频属性
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .build()
                    )
                    
                    // 设置监听器
                    setOnCompletionListener {
                        onCompletionListener?.invoke()
                    }
                    
                    setOnErrorListener { _, what, extra ->
                        val errorMsg = "MediaPlayer error: what=$what, extra=$extra"
                        onErrorListener?.invoke(errorMsg)
                        true
                    }
                    
                    setOnPreparedListener {
                        onPreparedListener?.invoke()
                    }
                    
                    prepare()
                    onPreparedListener?.invoke()
                    start()
                } catch (e: Exception) {
                    e.printStackTrace()
                    onErrorListener?.invoke("Failed to play: ${e.message}")
                    release()
                    return@play
                }
            }
            
            currentSong = song
        } catch (e: Exception) {
            e.printStackTrace()
            onErrorListener?.invoke("Error: ${e.message}")
        }
    }
    
    override fun resume() {
        requestAudioFocus()
        mediaPlayer?.start()
    }
    
    override fun pause() {
        mediaPlayer?.pause()
        abandonAudioFocus()
    }
    
    override fun stop() {
        mediaPlayer?.stop()
        abandonAudioFocus()
    }
    
    override fun seekTo(position: Long) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            mediaPlayer?.seekTo(position, MediaPlayer.SEEK_CLOSEST)
        } else {
            mediaPlayer?.seekTo(position.toInt())
        }
    }
    
    override fun getCurrentPosition(): Long {
        return mediaPlayer?.currentPosition?.toLong() ?: 0L
    }
    
    override fun getDuration(): Long {
        return mediaPlayer?.duration?.toLong() ?: 0L
    }
    
    override fun isPlaying(): Boolean {
        return try {
            mediaPlayer?.isPlaying ?: false
        } catch (e: Exception) {
            false
        }
    }
    
    override fun setVolume(volume: Float) {
        mediaPlayer?.setVolume(volume, volume)
    }
    
    override fun setPlaybackSpeed(speed: Float) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                mediaPlayer?.playbackParams = mediaPlayer?.playbackParams?.setSpeed(speed) ?: return
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
    
    override fun setOnCompletionListener(listener: (() -> Unit)?) {
        onCompletionListener = listener
    }
    
    override fun setOnErrorListener(listener: ((error: String) -> Unit)?) {
        onErrorListener = listener
    }
    
    override fun setOnPreparedListener(listener: (() -> Unit)?) {
        onPreparedListener = listener
    }
    
    override fun release() {
        mediaPlayer?.release()
        mediaPlayer = null
        currentSong = null
        abandonAudioFocus()
    }
    
    /**
     * 请求音频焦点
     */
    private fun requestAudioFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (audioFocusRequest == null) {
                audioFocusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .build()
                    )
                    .setOnAudioFocusChangeListener { focusChange ->
                        when (focusChange) {
                            AudioManager.AUDIOFOCUS_LOSS -> pause()
                            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> pause()
                            AudioManager.AUDIOFOCUS_GAIN -> resume()
                        }
                    }
                    .build()
            }
            audioFocusRequest?.let { audioManager.requestAudioFocus(it) }
        } else {
            @Suppress("DEPRECATION")
            audioManager.requestAudioFocus(
                null,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN
            )
        }
    }
    
    /**
     * 放弃音频焦点
     */
    private fun abandonAudioFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            audioFocusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
        } else {
            @Suppress("DEPRECATION")
            audioManager.abandonAudioFocus(null)
        }
    }
}
