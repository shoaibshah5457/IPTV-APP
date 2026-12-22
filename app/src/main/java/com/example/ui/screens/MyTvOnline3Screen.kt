package com.example.ui.screens

import android.view.SurfaceHolder
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.exoplayer.ExoPlayer
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.ChannelEntity
import com.example.player.PlayerTelemetry
import com.example.ui.GROUP_ALL
import com.example.ui.GROUP_FAVORITES
import com.example.ui.GROUP_RECENT
import com.example.ui.NowNextEpg
import com.example.ui.ReceiverScreen
import com.example.ui.SatBoxUiState
import com.example.ui.components.ReceiverFocusableCard
import com.example.ui.components.ReceiverVideoSurface
import com.example.ui.components.formatChannelNumber
import com.example.ui.components.formatClockTime
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalDeviceScreenMode
import com.example.ui.theme.resolveIsWide
import kotlinx.coroutines.delay

/**
 * MyTVOnline 3 (MOL3) Inspired Clean Layout:
 * - Sleek obsidian glass 3-pane desktop/TV view (Groups sidebar | Channels list | Live PiP & EPG panel)
 * - Clean stacked layout on Phone mode
 */
@Composable
fun MyTvOnline3Screen(
    state: SatBoxUiState,
    exoPlayer: ExoPlayer,
    telemetry: PlayerTelemetry,
    onAttachNativeSurface: (SurfaceHolder?) -> Unit,
    onRelaunchExternal: () -> Unit,
    onRetryStream: () -> Unit,
    onSelectGroup: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    onTuneChannelPreview: (ChannelEntity) -> Unit,
    onToggleFavorite: (ChannelEntity) -> Unit,
    onEnterFullscreenLive: () -> Unit,
    onNavigate: (ReceiverScreen) -> Unit,
    onOpenDesignPicker: () -> Unit,
    onOpenTrackSheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    val current = state.currentChannel
    val channels = state.filteredLiveChannels
    val screenMode = LocalDeviceScreenMode.current
    val channelListState = rememberLazyListState()
    var showSearch by remember { mutableStateOf(state.liveSearchQuery.isNotEmpty()) }
    var clockNow by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            clockNow = System.currentTimeMillis()
            delay(15_000L)
        }
    }

    LaunchedEffect(state.selectedLiveGroup, current?.id) {
        val id = current?.id ?: return@LaunchedEffect
        val idx = channels.indexOfFirst { it.id == id }
        if (idx >= 0) {
            channelListState.scrollToItem((idx - 2).coerceAtLeast(0))
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surfaceContainerLowest
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("mytvonline3_screen")
    ) {
        val isWide = screenMode.resolveIsWide(maxWidth, autoBreakpoint = 700.dp)
        val isUltraWide = maxWidth >= 900.dp || screenMode == com.example.data.local.DeviceScreenMode.TV

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // MOL3 Sleek Top Navigation Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.92f))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.activePlaylist?.name?.ifBlank { "Live TV" } ?: "Live TV",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${state.selectedLiveGroup}  •  ${channels.size} channels",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1
                    )
                }

                IconButton(
                    onClick = {
                        showSearch = !showSearch
                        if (!showSearch) onSearchChange("")
                    },
                    modifier = Modifier.testTag("mol3_search_button")
                ) {
                    Icon(
                        imageVector = if (showSearch) Icons.Rounded.Close else Icons.Rounded.Search,
                        contentDescription = "Search channels",
                        tint = if (showSearch) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = { onNavigate(ReceiverScreen.MOVIES) }) {
                    Icon(Icons.Rounded.Movie, contentDescription = "Movies", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = { onNavigate(ReceiverScreen.SOURCES) }) {
                    Icon(Icons.Rounded.PlaylistPlay, contentDescription = "Sources", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onOpenDesignPicker, modifier = Modifier.testTag("mol3_design_button")) {
                    Icon(Icons.Rounded.Palette, contentDescription = "Design", tint = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = { onNavigate(ReceiverScreen.SETTINGS) }) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (isWide) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = formatClockTime(clockNow, state.settings.clock24Hour),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            if (showSearch) {
                OutlinedTextField(
                    value = state.liveSearchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Search Live TV channels…") },
                    singleLine = true,
                    shape = CircleShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("channel_search_input")
                )
            }

            if (isWide) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Pane 1: Sleek Group Sidebar (shown on TV / wide Tablet)
                    if (isUltraWide) {
                        Mol3GroupSidebar(
                            groups = state.liveGroups,
                            selectedGroup = state.selectedLiveGroup,
                            groupCounts = state.liveGroupCounts,
                            showCounts = state.settings.showGroupCounts,
                            onSelectGroup = onSelectGroup,
                            modifier = Modifier
                                .width(200.dp)
                                .fillMaxHeight()
                        )
                    }

                    // Pane 2: MOL3 Channel List
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.88f))
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                    ) {
                        if (!isUltraWide) {
                            Mol3HorizontalGroups(
                                groups = state.liveGroups,
                                selectedGroup = state.selectedLiveGroup,
                                groupCounts = state.liveGroupCounts,
                                showCounts = state.settings.showGroupCounts,
                                onSelectGroup = onSelectGroup
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                        Mol3ChannelList(
                            channels = channels,
                            currentChannelId = current?.id,
                            state = state,
                            listState = channelListState,
                            onChannelClick = { ch ->
                                if (ch.id == current?.id) onEnterFullscreenLive()
                                else onTuneChannelPreview(ch)
                            },
                            onToggleFavorite = onToggleFavorite,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        )
                    }

                    // Pane 3: Live PiP Video Preview & Rich Program Info
                    Mol3PreviewDetailsPane(
                        current = current,
                        nowNext = current?.let {
                            if (state.settings.epgEnabled && it.tvgId.isNotBlank()) {
                                state.epgMap[it.tvgId.lowercase()]
                            } else null
                        },
                        exoPlayer = exoPlayer,
                        telemetry = telemetry,
                        state = state,
                        clockNow = clockNow,
                        onAttachNativeSurface = onAttachNativeSurface,
                        onRelaunchExternal = onRelaunchExternal,
                        onRetryStream = onRetryStream,
                        onToggleFavorite = { current?.let(onToggleFavorite) },
                        onEnterFullscreenLive = onEnterFullscreenLive,
                        onOpenTrackSheet = onOpenTrackSheet,
                        modifier = Modifier
                            .weight(0.92f)
                            .fillMaxHeight()
                    )
                }
            } else {
                // Clean Compact Phone Mode: Top Live Preview + Group Pills + Channel List
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.Black)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                    ) {
                        ReceiverVideoSurface(
                            exoPlayer = exoPlayer,
                            telemetry = telemetry,
                            aspectRatioMode = state.settings.aspectRatio,
                            channelName = current?.name,
                            onAttachNativeSurface = onAttachNativeSurface,
                            onRelaunchExternal = onRelaunchExternal,
                            onRetry = onRetryStream,
                            onOpenChannelList = {},
                            onSwitchPlayerEngine = onOpenTrackSheet,
                            modifier = Modifier.fillMaxSize()
                        )
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilledTonalButton(
                                onClick = onEnterFullscreenLive,
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("mol3_fullscreen_button")
                            ) {
                                Icon(Icons.Rounded.Fullscreen, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Fullscreen", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }

                    Mol3HorizontalGroups(
                        groups = state.liveGroups,
                        selectedGroup = state.selectedLiveGroup,
                        groupCounts = state.liveGroupCounts,
                        showCounts = state.settings.showGroupCounts,
                        onSelectGroup = onSelectGroup
                    )

                    Mol3ChannelList(
                        channels = channels,
                        currentChannelId = current?.id,
                        state = state,
                        listState = channelListState,
                        onChannelClick = { ch ->
                            if (ch.id == current?.id) onEnterFullscreenLive()
                            else onTuneChannelPreview(ch)
                        },
                        onToggleFavorite = onToggleFavorite,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    )
                }
            }
        }
    }
}

@Composable
private fun Mol3GroupSidebar(
    groups: List<String>,
    selectedGroup: String,
    groupCounts: Map<String, Int>,
    showCounts: Boolean,
    onSelectGroup: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.88f))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
        contentPadding = PaddingValues(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        items(groups, key = { it }) { group ->
            val selected = group == selectedGroup
            ReceiverFocusableCard(
                onClick = { onSelectGroup(group) },
                isSelected = selected,
                shape = RoundedCornerShape(10.dp),
                unfocusedBackground = Color.Transparent,
                selectedBackground = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f),
                focusedBackground = MaterialTheme.colorScheme.surfaceContainerHigh,
                minHeight = 48.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mol3_group_$group")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (selected) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(20.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    val icon = when (group) {
                        GROUP_ALL -> Icons.Rounded.LiveTv
                        GROUP_FAVORITES -> Icons.Rounded.Star
                        GROUP_RECENT -> Icons.Rounded.History
                        else -> null
                    }
                    if (icon != null) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(
                        text = group,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (showCounts) {
                        groupCounts[group]?.let { count ->
                            Text(
                                text = count.toString(),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Mol3HorizontalGroups(
    groups: List<String>,
    selectedGroup: String,
    groupCounts: Map<String, Int>,
    showCounts: Boolean,
    onSelectGroup: (String) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        items(groups, key = { it }) { group ->
            val selected = group == selectedGroup
            val suffix = if (showCounts) groupCounts[group]?.let { " ($it)" }.orEmpty() else ""
            ReceiverFocusableCard(
                onClick = { onSelectGroup(group) },
                isSelected = selected,
                shape = CircleShape,
                minHeight = 48.dp,
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "$group$suffix",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 14.dp)
                )
            }
        }
    }
}

@Composable
private fun Mol3ChannelList(
    channels: List<ChannelEntity>,
    currentChannelId: Long?,
    state: SatBoxUiState,
    listState: androidx.compose.foundation.lazy.LazyListState,
    onChannelClick: (ChannelEntity) -> Unit,
    onToggleFavorite: (ChannelEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    if (channels.isEmpty()) {
        Box(modifier = modifier.padding(24.dp), contentAlignment = Alignment.Center) {
            Text(
                text = stringResource(R.string.label_no_channels),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    LazyColumn(
        state = listState,
        modifier = modifier,
        contentPadding = PaddingValues(8.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        items(channels, key = { it.id }) { channel ->
            val active = channel.id == currentChannelId
            val nowNext = if (state.settings.epgEnabled && channel.tvgId.isNotBlank()) {
                state.epgMap[channel.tvgId.lowercase()]
            } else null
            val subtitleText = nowNext?.now?.title?.takeIf { it.isNotBlank() } ?: channel.groupTitle

            ReceiverFocusableCard(
                onClick = { onChannelClick(channel) },
                isSelected = active,
                shape = RoundedCornerShape(10.dp),
                unfocusedBackground = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                selectedBackground = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                focusedBackground = MaterialTheme.colorScheme.surfaceContainerHigh,
                minHeight = 56.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("channel_row_${channel.channelNumber}")
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 10.dp, end = 4.dp, top = 7.dp, bottom = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (state.settings.showChannelNumbers) {
                            Text(
                                text = formatChannelNumber(channel.channelNumber),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.width(38.dp)
                            )
                        }
                        if (state.settings.showChannelLogos && channel.logoUrl.isNotBlank()) {
                            AsyncImage(
                                model = channel.logoUrl,
                                contentDescription = stringResource(R.string.cd_channel_logo),
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color.Black.copy(alpha = 0.25f))
                                    .padding(2.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = channel.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = subtitleText,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { onToggleFavorite(channel) }) {
                            Icon(
                                imageVector = if (channel.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                contentDescription = "Favorite",
                                tint = if (channel.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (nowNext?.now != null) {
                        LinearProgressIndicator(
                            progress = { nowNext.progressFraction() },
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Mol3PreviewDetailsPane(
    current: ChannelEntity?,
    nowNext: NowNextEpg?,
    exoPlayer: ExoPlayer,
    telemetry: PlayerTelemetry,
    state: SatBoxUiState,
    clockNow: Long,
    onAttachNativeSurface: (SurfaceHolder?) -> Unit,
    onRelaunchExternal: () -> Unit,
    onRetryStream: () -> Unit,
    onToggleFavorite: () -> Unit,
    onEnterFullscreenLive: () -> Unit,
    onOpenTrackSheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.90f))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Live PiP Video Frame (tap to go fullscreen)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.Black)
                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                .clickable(onClick = onEnterFullscreenLive)
        ) {
            ReceiverVideoSurface(
                exoPlayer = exoPlayer,
                telemetry = telemetry,
                aspectRatioMode = state.settings.aspectRatio,
                channelName = current?.name,
                onAttachNativeSurface = onAttachNativeSurface,
                onRelaunchExternal = onRelaunchExternal,
                onRetry = onRetryStream,
                onOpenChannelList = {},
                onSwitchPlayerEngine = onOpenTrackSheet,
                modifier = Modifier.fillMaxSize()
            )
            // Subtle LIVE indicator badge
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.65f))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.tertiary)
                )
                Text(
                    text = "LIVE",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }

        // Channel Identity & Telemetry Pills
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (current != null && state.settings.showChannelNumbers) {
                    Text(
                        text = formatChannelNumber(current.channelNumber),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.primary)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
                Text(
                    text = current?.name ?: "Select a channel",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
            if (current != null) {
                Text(
                    text = listOfNotNull(
                        current.groupTitle,
                        telemetry.signalSummary.takeIf { state.settings.showSignalTelemetry && it.isNotBlank() }
                    ).joinToString("  •  "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Program Info Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.72f))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (nowNext?.now != null) {
                Text(
                    text = "NOW PLAYING",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = nowNext.now.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                LinearProgressIndicator(
                    progress = { nowNext.progressFraction(clockNow) },
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(CircleShape)
                )
                if (nowNext.next != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "NEXT: ${nowNext.next.title}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                Text(
                    text = "QUICK TIP",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Tap a channel once to preview live here, or tap it again (or press Fullscreen) to watch full screen.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Primary Action Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onEnterFullscreenLive,
                shape = CircleShape,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("mol3_fullscreen_button")
            ) {
                Icon(Icons.Rounded.Fullscreen, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Watch Fullscreen")
            }
            FilledTonalButton(
                onClick = onToggleFavorite,
                shape = CircleShape,
                modifier = Modifier.height(48.dp)
            ) {
                Icon(
                    imageVector = if (current?.isFavorite == true) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    contentDescription = "Favorite",
                    modifier = Modifier.size(18.dp)
                )
            }
            FilledTonalButton(
                onClick = onOpenTrackSheet,
                shape = CircleShape,
                modifier = Modifier.height(48.dp)
            ) {
                Icon(Icons.Rounded.Tune, contentDescription = "Player options", modifier = Modifier.size(18.dp))
            }
        }
    }
}
