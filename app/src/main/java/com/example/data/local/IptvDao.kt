package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface IptvDao {

    @Query("SELECT * FROM playlists ORDER BY isActive DESC, lastSyncedAt DESC")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlists WHERE isActive = 1 LIMIT 1")
    fun observeActivePlaylist(): Flow<PlaylistEntity?>

    @Query("SELECT * FROM playlists WHERE id = :playlistId LIMIT 1")
    suspend fun getPlaylistById(playlistId: Long): PlaylistEntity?

    @Query("SELECT * FROM playlists WHERE isActive = 1 LIMIT 1")
    suspend fun getActivePlaylist(): PlaylistEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Update
    suspend fun updatePlaylist(playlist: PlaylistEntity)

    @Query("UPDATE playlists SET isActive = CASE WHEN id = :playlistId THEN 1 ELSE 0 END")
    suspend fun setActivePlaylist(playlistId: Long)

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylistById(playlistId: Long)

    @Query("SELECT * FROM channels WHERE playlistId = :playlistId AND isMovie = 0 ORDER BY channelNumber ASC")
    fun observeLiveChannels(playlistId: Long): Flow<List<ChannelEntity>>

    @Query("SELECT * FROM channels WHERE playlistId = :playlistId AND isMovie = 1 ORDER BY channelNumber ASC")
    fun observeMovies(playlistId: Long): Flow<List<ChannelEntity>>

    @Query("SELECT * FROM channels WHERE playlistId = :playlistId")
    suspend fun getAllChannelsForPlaylist(playlistId: Long): List<ChannelEntity>

    @Query("SELECT * FROM channels WHERE id = :channelId LIMIT 1")
    suspend fun getChannelById(channelId: Long): ChannelEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChannels(channels: List<ChannelEntity>)

    @Query("DELETE FROM channels WHERE playlistId = :playlistId")
    suspend fun deleteChannelsForPlaylist(playlistId: Long)

    @Query("UPDATE channels SET isFavorite = :isFavorite WHERE id = :channelId")
    suspend fun setFavorite(channelId: Long, isFavorite: Boolean)

    @Query("UPDATE channels SET lastWatchedAt = :timestamp WHERE id = :channelId")
    suspend fun updateLastWatched(channelId: Long, timestamp: Long)

    @Query("SELECT * FROM playlists ORDER BY isActive DESC, lastSyncedAt DESC")
    suspend fun getAllPlaylistsOnce(): List<PlaylistEntity>

    @Query("UPDATE channels SET lastWatchedAt = 0, resumePositionMs = 0")
    suspend fun clearAllWatchHistory()

    @Query("UPDATE channels SET resumePositionMs = :positionMs, durationMs = :durationMs, lastWatchedAt = :timestamp WHERE id = :channelId")
    suspend fun updateResumePosition(channelId: Long, positionMs: Long, durationMs: Long, timestamp: Long)

    @Query("SELECT * FROM epg_programs WHERE playlistId = :playlistId AND endTimeMs > :nowMs ORDER BY startTimeMs ASC")
    fun observeUpcomingEpg(playlistId: Long, nowMs: Long): Flow<List<EpgProgramEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEpgPrograms(programs: List<EpgProgramEntity>)

    @Query("DELETE FROM epg_programs WHERE playlistId = :playlistId")
    suspend fun deleteEpgForPlaylist(playlistId: Long)

    @Transaction
    suspend fun replacePlaylistChannels(playlistId: Long, channels: List<ChannelEntity>) {
        deleteChannelsForPlaylist(playlistId)
        channels.chunked(500).forEach { batch ->
            insertChannels(batch)
        }
    }

    @Transaction
    suspend fun replacePlaylistEpg(playlistId: Long, programs: List<EpgProgramEntity>) {
        deleteEpgForPlaylist(playlistId)
        programs.chunked(500).forEach { batch ->
            insertEpgPrograms(batch)
        }
    }
}
