package com.example.musicplayer.scanner

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import android.util.Log
import com.example.musicplayer.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.log10
import kotlin.math.pow

/**
 * Android平台音乐扫描器实现
 */
class AndroidMusicScanner(private val context: Context) : MusicScanner {
    
    companion object {
        private const val TAG = "AndroidMusicScanner"
        private val AUDIO_EXTENSIONS = listOf("mp3", "wav", "flac", "aac", "ogg", "m4a", "wma", "amr")
    }
    
    override suspend fun scanLocalMusic(): List<Song> = withContext(Dispatchers.IO) {
        val songs = mutableListOf<Song>()
        val uniqueSet = mutableSetOf<String>() // 用于去重：基于 path_size
        
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATA,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.SIZE
        )
        
        // 过滤：IS_MUSIC=1，时长大于10秒且文件大小大于100KB
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} = ? AND ${MediaStore.Audio.Media.DURATION} > ? AND ${MediaStore.Audio.Media.SIZE} > ?"
        val selectionArgs = arrayOf("1", "10000", "102400")  // IS_MUSIC=1, 10秒，100KB
        val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"
        
        try {
            Log.d(TAG, "开始扫描 MediaStore 音乐文件...")
            context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                sortOrder
            )?.use { cursor ->
                val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val durationColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val dataColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
                val albumIdColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val sizeColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
                
                Log.d(TAG, "MediaStore 找到 ${cursor.count} 个音频文件")
                
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idColumn)
                    val title = cursor.getString(titleColumn) ?: "未知歌曲"
                    val artist = cursor.getString(artistColumn) ?: "未知艺术家"
                    val album = cursor.getString(albumColumn)
                    val duration = cursor.getLong(durationColumn)
                    val path = cursor.getString(dataColumn) ?: ""
                    val albumId = cursor.getLong(albumIdColumn)
                    val size = cursor.getLong(sizeColumn)
                    
                    // 去重
                    val key = "${path}_$size"
                    if (uniqueSet.contains(key)) continue
                    uniqueSet.add(key)
                    
                    Log.d(TAG, "扫描到: $title - $artist ($path)")
                    
                    // 获取专辑封面URI
                    val albumArtUri = ContentUris.withAppendedId(
                        Uri.parse("content://media/external/audio/albumart"),
                        albumId
                    ).toString()
                    
                    songs.add(
                        Song(
                            id = id.toString(),
                            title = title,
                            artist = artist,
                            album = album,
                            duration = duration,
                            path = path,
                            albumArt = albumArtUri
                        )
                    )
                }
            }
            Log.d(TAG, "MediaStore 扫描完成，共 ${songs.size} 首歌曲")
        } catch (e: Exception) {
            Log.e(TAG, "MediaStore 扫描失败", e)
            e.printStackTrace()
        }
        
        // 递归扫描文件系统
        try {
            Log.d(TAG, "开始递归扫描文件系统...")
            scanFilesRecursively(getExternalStorageDir(), songs, uniqueSet)
            scanFilesRecursively(getMusicDir(), songs, uniqueSet)
            Log.d(TAG, "文件系统扫描完成，总共 ${songs.size} 首歌曲")
        } catch (e: Exception) {
            Log.e(TAG, "文件系统扫描失败", e)
            e.printStackTrace()
        }
        
        songs
    }
    
    /**
     * 递归扫描目录中的音频文件
     */
    private fun scanFilesRecursively(
        dir: File,
        songs: MutableList<Song>,
        uniqueSet: MutableSet<String>
    ) {
        if (!dir.exists() || !dir.canRead()) return
        
        val files = try {
            dir.listFiles()
        } catch (e: Exception) {
            null
        } ?: return
        
        for (file in files) {
            if (file.isDirectory) {
                // 跳过 Android 系统目录和隐藏目录
                val name = file.name
                if (name.equals("Android", ignoreCase = true) || name.startsWith(".")) {
                    continue
                }
                scanFilesRecursively(file, songs, uniqueSet)
            } else {
                // 检查文件扩展名
                val ext = file.extension.lowercase()
                if (AUDIO_EXTENSIONS.contains(ext)) {
                    val size = file.length()
                    // 过滤小于 100KB 的文件
                    if (size > 102400) {
                        val path = file.absolutePath
                        val key = "${path}_$size"
                        
                        // 去重
                        if (!uniqueSet.contains(key)) {
                            uniqueSet.add(key)
                            
                            // 从文件名提取信息
                            val fileName = file.nameWithoutExtension
                            
                            songs.add(
                                Song(
                                    id = file.absolutePath.hashCode().toString(),
                                    title = fileName,
                                    artist = "未知艺术家",
                                    album = null,
                                    duration = 0L, // 文件扫描无法获取时长
                                    path = path,
                                    albumArt = ""
                                )
                            )
                        }
                    }
                }
            }
        }
    }
    
    /**
     * 获取外部存储根目录
     */
    private fun getExternalStorageDir(): File {
        return android.os.Environment.getExternalStorageDirectory()
    }
    
    /**
     * 获取音乐目录
     */
    private fun getMusicDir(): File {
        return android.os.Environment.getExternalStoragePublicDirectory(
            android.os.Environment.DIRECTORY_MUSIC
        )
    }
    
    /**
     * 格式化文件大小
     */
    private fun formatFileSize(size: Long): String {
        if (size <= 0) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        val digitGroups = (log10(size.toDouble()) / log10(1024.0)).toInt()
        return java.text.DecimalFormat("#,##0.#").format(
            size / 1024.0.pow(digitGroups.toDouble())
        ) + " " + units[digitGroups]
    }
}
