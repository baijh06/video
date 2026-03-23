package com.example.musicplayer.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Android平台DataStore设置管理器实现
 */
class AndroidSettingsManager(private val context: Context) : SettingsManager {
    
    private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "music_settings")
    
    companion object {
        private val PLAYBACK_SPEED = floatPreferencesKey("playback_speed")
        private val VOLUME = floatPreferencesKey("volume")
        private val LAST_PLAY_POSITION = longPreferencesKey("last_play_position")
        private val LAST_SONG_ID = stringPreferencesKey("last_song_id")
        private val FAVORITE_SONG_IDS = stringSetPreferencesKey("favorite_song_ids")
    }
    
    override fun getPlaybackSpeed(): Flow<Float> {
        return context.dataStore.data.map { preferences ->
            preferences[PLAYBACK_SPEED] ?: 1.0f
        }
    }
    
    override suspend fun setPlaybackSpeed(speed: Float) {
        context.dataStore.edit { preferences ->
            preferences[PLAYBACK_SPEED] = speed
        }
    }
    
    override fun getVolume(): Flow<Float> {
        return context.dataStore.data.map { preferences ->
            preferences[VOLUME] ?: 1.0f
        }
    }
    
    override suspend fun setVolume(volume: Float) {
        context.dataStore.edit { preferences ->
            preferences[VOLUME] = volume
        }
    }
    
    override fun getLastPlayPosition(): Flow<Long> {
        return context.dataStore.data.map { preferences ->
            preferences[LAST_PLAY_POSITION] ?: 0L
        }
    }
    
    override suspend fun setLastPlayPosition(position: Long) {
        context.dataStore.edit { preferences ->
            preferences[LAST_PLAY_POSITION] = position
        }
    }
    
    override fun getLastSongId(): Flow<String?> {
        return context.dataStore.data.map { preferences ->
            preferences[LAST_SONG_ID]
        }
    }
    
    override suspend fun setLastSongId(songId: String?) {
        context.dataStore.edit { preferences ->
            if (songId != null) {
                preferences[LAST_SONG_ID] = songId
            } else {
                preferences.remove(LAST_SONG_ID)
            }
        }
    }
    
    override fun getFavoriteSongIds(): Flow<Set<String>> {
        return context.dataStore.data.map { preferences ->
            preferences[FAVORITE_SONG_IDS] ?: emptySet()
        }
    }
    
    override suspend fun addFavorite(songId: String) {
        context.dataStore.edit { preferences ->
            val currentFavorites = preferences[FAVORITE_SONG_IDS] ?: emptySet()
            preferences[FAVORITE_SONG_IDS] = currentFavorites + songId
        }
    }
    
    override suspend fun removeFavorite(songId: String) {
        context.dataStore.edit { preferences ->
            val currentFavorites = preferences[FAVORITE_SONG_IDS] ?: emptySet()
            preferences[FAVORITE_SONG_IDS] = currentFavorites - songId
        }
    }
    
    override suspend fun toggleFavorite(songId: String) {
        context.dataStore.edit { preferences ->
            val currentFavorites = preferences[FAVORITE_SONG_IDS]?.toMutableSet() ?: mutableSetOf()
            if (currentFavorites.contains(songId)) {
                currentFavorites.remove(songId)
            } else {
                currentFavorites.add(songId)
            }
            preferences[FAVORITE_SONG_IDS] = currentFavorites
        }
    }
}
