package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class PlaylistSourceType {
    M3U_URL,
    M3U_LOCAL,
    XTREAM
}

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val sourceType: String, // PlaylistSourceType.name
    val m3uUrl: String = "",
    val serverUrl: String = "",
    val username: String = "",
    val password: String = "",
    val epgUrl: String = "",
    val accountStatus: String = "",
    val expiryDateFormatted: String = "",
    val maxConnections: String = "",
    val channelCount: Int = 0,
    val movieCount: Int = 0,
    val lastSyncedAt: Long = System.currentTimeMillis(),
    val isActive: Boolean = false
)

@Entity(
    tableName = "channels",
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["playlistId", "isMovie", "channelNumber"]),
        Index(value = ["playlistId", "groupTitle"]),
        Index(value = ["playlistId", "tvgId"])
    ]
)
data class ChannelEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val playlistId: Long,
    val channelNumber: Int,
    val name: String,
    val streamUrl: String,
    val groupTitle: String,
    val logoUrl: String = "",
    val tvgId: String = "",
    val isMovie: Boolean = false,
    val streamId: String = "",
    val containerExtension: String = "",
    val rating: String = "",
    val year: String = "",
    val isFavorite: Boolean = false,
    val lastWatchedAt: Long = 0L,
    val resumePositionMs: Long = 0L,
    val durationMs: Long = 0L
)

@Entity(
    tableName = "epg_programs",
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["playlistId", "tvgId", "startTimeMs"])
    ]
)
data class EpgProgramEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val playlistId: Long,
    val tvgId: String,
    val title: String,
    val description: String = "",
    val startTimeMs: Long,
    val endTimeMs: Long
)
