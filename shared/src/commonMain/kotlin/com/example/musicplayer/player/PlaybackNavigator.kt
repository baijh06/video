package com.example.musicplayer.player

import com.example.musicplayer.model.PlayMode
import kotlin.random.Random

/**
 * 负责上一曲/下一曲索引计算，避免把队列策略散落在 ViewModel。
 */
class PlaybackNavigator(
    private val random: Random = Random.Default
) {
    private val playHistory = ArrayDeque<Int>()
    private val shuffleBag = ArrayDeque<Int>()

    fun onPlaylistChanged() {
        playHistory.clear()
        shuffleBag.clear()
    }

    fun onSongStarted(index: Int) {
        if (playHistory.lastOrNull() != index) {
            playHistory.addLast(index)
            if (playHistory.size > 80) {
                playHistory.removeFirst()
            }
        }
    }

    fun resolvePrevious(currentIndex: Int, playlistSize: Int, mode: PlayMode): Int {
        if (playlistSize <= 0) return -1
        if (mode == PlayMode.LOOP_ONE) return currentIndex.coerceIn(0, playlistSize - 1)

        if (playHistory.size >= 2) {
            playHistory.removeLast()
            return playHistory.last().coerceIn(0, playlistSize - 1)
        }

        return if (currentIndex <= 0) playlistSize - 1 else currentIndex - 1
    }

    fun resolveNext(currentIndex: Int, playlistSize: Int, mode: PlayMode): Int {
        if (playlistSize <= 0) return -1

        return when (mode) {
            PlayMode.LOOP_ONE -> currentIndex.coerceIn(0, playlistSize - 1)
            PlayMode.SEQUENCE -> {
                if (currentIndex >= playlistSize - 1) 0 else currentIndex + 1
            }
            PlayMode.SHUFFLE -> resolveShuffleNext(currentIndex, playlistSize)
        }
    }

    private fun resolveShuffleNext(currentIndex: Int, playlistSize: Int): Int {
        if (playlistSize <= 1) return 0

        if (shuffleBag.isEmpty()) {
            val candidates = (0 until playlistSize)
                .filterNot { it == currentIndex }
                .shuffled(random)
            shuffleBag.addAll(candidates)
        }

        return shuffleBag.removeFirstOrNull() ?: ((currentIndex + 1) % playlistSize)
    }
}
