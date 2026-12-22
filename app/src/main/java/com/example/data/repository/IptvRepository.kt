package com.example.data.repository

import com.example.data.local.ChannelEntity
import com.example.data.local.EpgProgramEntity
import com.example.data.local.IptvDao
import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistSourceType
import com.example.data.local.SettingsStore
import com.example.data.local.XtreamStreamFormat
import com.example.data.remote.M3uParser
import com.example.data.remote.ParsedChannelItem
import com.example.data.remote.UrlValidator
import com.example.data.remote.XmltvParser
import com.example.data.remote.XtreamClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.io.InputStream
import java.util.concurrent.TimeUnit

class IptvRepository(
    private val dao: IptvDao,
    private val settingsStore: SettingsStore
) {

    val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val xtreamClient = XtreamClient(httpClient)

    val playlistsFlow: Flow<List<PlaylistEntity>> = dao.observePlaylists()
    val activePlaylistFlow: Flow<PlaylistEntity?> = dao.observeActivePlaylist()

    fun observeLiveChannels(playlistId: Long): Flow<List<ChannelEntity>> =
        dao.observeLiveChannels(playlistId)

    fun observeMovies(playlistId: Long): Flow<List<ChannelEntity>> =
        dao.observeMovies(playlistId)

    fun observeUpcomingEpg(playlistId: Long): Flow<List<EpgProgramEntity>> =
        dao.observeUpcomingEpg(playlistId, System.currentTimeMillis() - 60_000L)

    suspend fun getAllPlaylistsOnce(): List<PlaylistEntity> = withContext(Dispatchers.IO) {
        dao.getAllPlaylistsOnce()
    }

    suspend fun clearAllWatchHistory() = withContext(Dispatchers.IO) {
        dao.clearAllWatchHistory()
    }

    suspend fun clearAllEpg() = withContext(Dispatchers.IO) {
        dao.getAllPlaylistsOnce().forEach { dao.deleteEpgForPlaylist(it.id) }
    }

    suspend fun addM3uUrlPlaylist(
        name: String,
        rawUrl: String,
        customEpgUrl: String
    ): PlaylistEntity = withContext(Dispatchers.IO) {
        val validUrl = UrlValidator.normalizeHttpUrl(rawUrl)
            ?: throw IllegalArgumentException("Please enter a valid http:// or https:// M3U playlist URL.")
        val validCustomEpg = customEpgUrl.trim().takeIf {
            it.isNotBlank() && UrlValidator.normalizeHttpUrl(it) != null
        }.orEmpty()

        val settings = settingsStore.settingsFlow.first()
        val parsed = downloadAndParseM3u(validUrl.toString(), settings.customUserAgent)
        if (parsed.channels.isEmpty()) {
            throw IOException("No playable channels or movies were found in this M3U playlist.")
        }

        val resolvedName = name.trim().ifBlank { validUrl.host }
        val resolvedEpg = validCustomEpg.ifBlank { parsed.detectedEpgUrl }
        val liveCount = parsed.channels.count { !it.isMovie }
        val movieCount = parsed.channels.count { it.isMovie }

        val playlistId = dao.insertPlaylist(
            PlaylistEntity(
                name = resolvedName,
                sourceType = PlaylistSourceType.M3U_URL.name,
                m3uUrl = validUrl.toString(),
                epgUrl = resolvedEpg,
                channelCount = liveCount,
                movieCount = movieCount,
                lastSyncedAt = System.currentTimeMillis(),
                isActive = true
            )
        )
        dao.setActivePlaylist(playlistId)
        val entities = parsed.channels.map { it.toEntity(playlistId) }
        dao.replacePlaylistChannels(playlistId, entities)

        val saved = dao.getPlaylistById(playlistId)!!
        if (settings.epgEnabled && resolvedEpg.isNotBlank()) {
            runCatching { syncEpgForPlaylist(saved) }
        }
        saved
    }

    suspend fun importLocalM3uPlaylist(
        name: String,
        inputStream: InputStream,
        customEpgUrl: String = ""
    ): PlaylistEntity = withContext(Dispatchers.IO) {
        val parsed = M3uParser.parse(inputStream)
        if (parsed.channels.isEmpty()) {
            throw IOException("The selected M3U file does not contain any valid streams.")
        }
        val resolvedEpg = customEpgUrl.trim()
            .takeIf { it.isNotBlank() && UrlValidator.normalizeHttpUrl(it) != null }
            ?: parsed.detectedEpgUrl

        val liveCount = parsed.channels.count { !it.isMovie }
        val movieCount = parsed.channels.count { it.isMovie }

        val playlistId = dao.insertPlaylist(
            PlaylistEntity(
                name = name.trim().ifBlank { "Local M3U Playlist" },
                sourceType = PlaylistSourceType.M3U_LOCAL.name,
                epgUrl = resolvedEpg,
                channelCount = liveCount,
                movieCount = movieCount,
                lastSyncedAt = System.currentTimeMillis(),
                isActive = true
            )
        )
        dao.setActivePlaylist(playlistId)
        dao.replacePlaylistChannels(playlistId, parsed.channels.map { it.toEntity(playlistId) })
        dao.getPlaylistById(playlistId)!!
    }

    suspend fun addXtreamPlaylist(
        name: String,
        rawServerUrl: String,
        username: String,
        password: String,
        customEpgUrl: String = ""
    ): PlaylistEntity = withContext(Dispatchers.IO) {
        val normalizedServer = UrlValidator.normalizeBaseServerUrl(rawServerUrl)
            ?: throw IllegalArgumentException("Please enter a valid Xtream server URL (e.g. http://server:8080).")
        val cleanUser = username.trim()
        val cleanPass = password.trim()
        if (cleanUser.isEmpty() || cleanPass.isEmpty()) {
            throw IllegalArgumentException("Username and password are required.")
        }

        val settings = settingsStore.settingsFlow.first()
        val syncResult = xtreamClient.fetchAccountAndStreams(
            rawServerUrl = normalizedServer,
            username = cleanUser,
            password = cleanPass,
            streamFormat = settings.xtreamStreamFormat,
            userAgent = settings.customUserAgent
        )
        if (syncResult.channels.isEmpty()) {
            throw IOException("Connected to Xtream server, but no live channels or movies were returned.")
        }

        val resolvedEpg = customEpgUrl.trim()
            .takeIf { it.isNotBlank() && UrlValidator.normalizeHttpUrl(it) != null }
            ?: syncResult.epgUrl

        val liveCount = syncResult.channels.count { !it.isMovie }
        val movieCount = syncResult.channels.count { it.isMovie }

        val playlistId = dao.insertPlaylist(
            PlaylistEntity(
                name = name.trim().ifBlank { UrlValidator.redactUrlForDisplay(normalizedServer) },
                sourceType = PlaylistSourceType.XTREAM.name,
                serverUrl = normalizedServer,
                username = cleanUser,
                password = cleanPass,
                epgUrl = resolvedEpg,
                accountStatus = syncResult.account.status,
                expiryDateFormatted = syncResult.account.expiryFormatted,
                maxConnections = syncResult.account.maxConnections,
                channelCount = liveCount,
                movieCount = movieCount,
                lastSyncedAt = System.currentTimeMillis(),
                isActive = true
            )
        )
        dao.setActivePlaylist(playlistId)
        dao.replacePlaylistChannels(playlistId, syncResult.channels.map { it.toEntity(playlistId) })

        val saved = dao.getPlaylistById(playlistId)!!
        if (settings.epgEnabled && resolvedEpg.isNotBlank()) {
            runCatching { syncEpgForPlaylist(saved) }
        }
        saved
    }

    suspend fun refreshPlaylist(playlistId: Long): PlaylistEntity = withContext(Dispatchers.IO) {
        val playlist = dao.getPlaylistById(playlistId)
            ?: throw IOException("Playlist not found.")
        val settings = settingsStore.settingsFlow.first()
        val existingChannels = dao.getAllChannelsForPlaylist(playlistId)
        val preservedState = existingChannels.associateBy { it.streamUrl }

        val updatedPlaylist: PlaylistEntity
        val newParsedItems: List<ParsedChannelItem>

        when (playlist.sourceType) {
            PlaylistSourceType.M3U_URL.name -> {
                val parsed = downloadAndParseM3u(playlist.m3uUrl, settings.customUserAgent)
                if (parsed.channels.isEmpty()) {
                    throw IOException("Refreshed playlist contained no channels.")
                }
                newParsedItems = parsed.channels
                updatedPlaylist = playlist.copy(
                    epgUrl = playlist.epgUrl.ifBlank { parsed.detectedEpgUrl },
                    channelCount = parsed.channels.count { !it.isMovie },
                    movieCount = parsed.channels.count { it.isMovie },
                    lastSyncedAt = System.currentTimeMillis()
                )
            }

            PlaylistSourceType.XTREAM.name -> {
                val syncResult = xtreamClient.fetchAccountAndStreams(
                    rawServerUrl = playlist.serverUrl,
                    username = playlist.username,
                    password = playlist.password,
                    streamFormat = settings.xtreamStreamFormat,
                    userAgent = settings.customUserAgent
                )
                newParsedItems = syncResult.channels
                updatedPlaylist = playlist.copy(
                    epgUrl = playlist.epgUrl.ifBlank { syncResult.epgUrl },
                    accountStatus = syncResult.account.status,
                    expiryDateFormatted = syncResult.account.expiryFormatted,
                    maxConnections = syncResult.account.maxConnections,
                    channelCount = syncResult.channels.count { !it.isMovie },
                    movieCount = syncResult.channels.count { it.isMovie },
                    lastSyncedAt = System.currentTimeMillis()
                )
            }

            else -> {
                throw IOException("Local M3U files cannot be refreshed from a remote URL. Import the updated file instead.")
            }
        }

        val mergedEntities = newParsedItems.map { item ->
            val old = preservedState[item.streamUrl]
            item.toEntity(playlistId).copy(
                isFavorite = old?.isFavorite ?: false,
                lastWatchedAt = old?.lastWatchedAt ?: 0L,
                resumePositionMs = old?.resumePositionMs ?: 0L,
                durationMs = old?.durationMs ?: 0L
            )
        }

        dao.updatePlaylist(updatedPlaylist)
        dao.replacePlaylistChannels(playlistId, mergedEntities)
        if (settings.epgEnabled && updatedPlaylist.epgUrl.isNotBlank()) {
            runCatching { syncEpgForPlaylist(updatedPlaylist) }
        }
        updatedPlaylist
    }

    suspend fun syncEpgForPlaylist(playlist: PlaylistEntity): Int = withContext(Dispatchers.IO) {
        val epgUrl = playlist.epgUrl.trim()
        val validUrl = UrlValidator.normalizeHttpUrl(epgUrl)
            ?: throw IllegalArgumentException("No valid XMLTV EPG URL is configured for this playlist.")

        val settings = settingsStore.settingsFlow.first()
        val existingChannels = dao.getAllChannelsForPlaylist(playlist.id)
        val tvgIds = existingChannels.mapNotNull { it.tvgId.takeIf(String::isNotBlank) }.toSet()

        val request = Request.Builder()
            .url(validUrl)
            .header("User-Agent", settings.customUserAgent)
            .build()

        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("EPG server returned HTTP ${response.code}")
            }
            val bodyStream = response.body?.byteStream()
                ?: throw IOException("Empty EPG response")
            val programs = XmltvParser.parse(bodyStream, playlist.id, tvgIds)
            dao.replacePlaylistEpg(playlist.id, programs)
            programs.size
        }
    }

    suspend fun updatePlaylistEpgUrl(playlistId: Long, epgUrl: String) = withContext(Dispatchers.IO) {
        val playlist = dao.getPlaylistById(playlistId) ?: return@withContext
        val trimmed = epgUrl.trim()
        if (trimmed.isNotEmpty() && UrlValidator.normalizeHttpUrl(trimmed) == null) {
            throw IllegalArgumentException("Invalid XMLTV EPG URL.")
        }
        dao.updatePlaylist(playlist.copy(epgUrl = trimmed))
    }

    suspend fun clearEpgForPlaylist(playlistId: Long) = withContext(Dispatchers.IO) {
        dao.deleteEpgForPlaylist(playlistId)
    }

    suspend fun switchActivePlaylist(playlistId: Long) = withContext(Dispatchers.IO) {
        dao.setActivePlaylist(playlistId)
    }

    suspend fun deletePlaylist(playlistId: Long) = withContext(Dispatchers.IO) {
        val wasActive = dao.getPlaylistById(playlistId)?.isActive == true
        dao.deletePlaylistById(playlistId)
        if (wasActive) {
            val remaining = dao.observePlaylists().first()
            remaining.firstOrNull()?.let { dao.setActivePlaylist(it.id) }
        }
    }

    suspend fun toggleFavorite(channel: ChannelEntity) = withContext(Dispatchers.IO) {
        dao.setFavorite(channel.id, !channel.isFavorite)
    }

    suspend fun markWatched(channelId: Long) = withContext(Dispatchers.IO) {
        dao.updateLastWatched(channelId, System.currentTimeMillis())
        settingsStore.setLastChannelIds(channelId, -1L)
    }

    suspend fun saveMovieProgress(channelId: Long, positionMs: Long, durationMs: Long) =
        withContext(Dispatchers.IO) {
            dao.updateResumePosition(channelId, positionMs, durationMs, System.currentTimeMillis())
        }

    suspend fun rebuildXtreamUrlsForFormat(playlistId: Long, format: XtreamStreamFormat) =
        withContext(Dispatchers.IO) {
            val playlist = dao.getPlaylistById(playlistId) ?: return@withContext
            if (playlist.sourceType != PlaylistSourceType.XTREAM.name) return@withContext
            val existing = dao.getAllChannelsForPlaylist(playlistId)
            val updated = existing.map { ch ->
                if (!ch.isMovie) {
                    val base = ch.streamUrl.substringBeforeLast('.')
                    ch.copy(
                        streamUrl = "$base.${format.extension}",
                        containerExtension = format.extension
                    )
                } else {
                    ch
                }
            }
            dao.replacePlaylistChannels(playlistId, updated)
        }

    private fun downloadAndParseM3u(url: String, userAgent: String) =
        httpClient.newCall(
            Request.Builder()
                .url(url)
                .header("User-Agent", userAgent)
                .build()
        ).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("Failed to download M3U playlist (HTTP ${response.code}).")
            }
            val stream = response.body?.byteStream()
                ?: throw IOException("Playlist response body was empty.")
            M3uParser.parse(stream)
        }

    private fun ParsedChannelItem.toEntity(playlistId: Long): ChannelEntity {
        val ratingValue = if (isMovie) tvgId else ""
        val epgTvgId = if (isMovie) "" else tvgId
        return ChannelEntity(
            playlistId = playlistId,
            channelNumber = channelNumber,
            name = name,
            streamUrl = streamUrl,
            groupTitle = groupTitle,
            logoUrl = logoUrl,
            tvgId = epgTvgId,
            isMovie = isMovie,
            containerExtension = containerExtension,
            rating = ratingValue
        )
    }
}
