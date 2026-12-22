package com.example.ui.screens

import android.view.SurfaceHolder
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import com.example.ui.ReceiverScreen
import com.example.ui.SatBoxUiState
import com.example.ui.components.ReceiverFocusableCard
import com.example.ui.components.ReceiverVideoSurface
import com.example.ui.components.formatChannelNumber
import com.example.ui.components.formatClockTime
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalDeviceScreenMode
import com.example.ui.theme.RemoteBlueKey
import com.example.ui.theme.RemoteGreenKey
import com.example.ui.theme.RemoteRedKey
import com.example.ui.theme.RemoteYellowKey
import com.example.ui.theme.resolveIsWide
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * MAG TV Box (Infomir / Ministra / Stalker Portal) Classic STB Layout:
 * - Signature Cobalt Portal Top Bar with Group Title, Date & Clock
 * - Crisp 2-pane STB body: Left numbered channel table (or inline Group view) + Right framed Live Preview & EPG Box
 * - Classic 4-color remote key footer bar (Red=Groups, Green=Fav, Yellow=Sort, Blue=Fullscreen)
 */
@Composable
fun MagTvBoxScreen(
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
    onCycleSort: () -> Unit,
    onEnterFullscreenLive: () -> Unit,
    onNavigate: (ReceiverScreen) -> Unit,
    onOpenDesignPicker: () -> Unit,
    onOpenTrackSheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    val current = state.currentChannel
    val channels = state.filteredLiveChannels
    val screenMode = LocalDeviceScreenMode.current
    val listState = rememberLazyListState()
    var showGroupsPane by remember { mutableStateOf(false) }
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
            listState.scrollToItem((idx - 2).coerceAtLeast(0))
        }
    }

    val dateText = remember(clockNow / 60_000L) {
        SimpleDateFormat("EEE, dd MMM", Locale.getDefault()).format(Date(clockNow))
    }

    val nowNext = current?.let {
        if (state.settings.epgEnabled && it.tvgId.isNotBlank()) {
            state.epgMap[it.tvgId.lowercase()]
        } else null
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("mag_tv_box_screen")
    ) {
        val isWide = screenMode.resolveIsWide(maxWidth, autoBreakpoint = 680.dp)

        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Classic MAG Cobalt Portal Header Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                MaterialTheme.colorScheme.surfaceContainer,
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            )
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(MaterialTheme.colorScheme.primary)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "TV",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (showGroupsPane) "TV / CATEGORIES" else "TV / ${state.selectedLiveGroup.uppercase()}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${channels.size} channels  •  Sort: ${state.settings.channelSortOrder.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }

                IconButton(
                    onClick = {
                        showSearch = !showSearch
                        if (!showSearch) onSearchChange("")
                    },
                    modifier = Modifier.testTag("mag_search_button")
                ) {
                    Icon(
                        imageVector = if (showSearch) Icons.Rounded.Close else Icons.Rounded.Search,
                        contentDescription = "Search",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = formatClockTime(clockNow, state.settings.clock24Hour),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = dateText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            // Sharp 2.dp STB accent line
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(MaterialTheme.colorScheme.primary)
            )

            if (showSearch) {
                OutlinedTextField(
                    value = state.liveSearchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Search channel number or name…") },
                    singleLine = true,
                    shape = RoundedCornerShape(4.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("channel_search_input")
                )
            }

            // 2. Classic 2-Pane STB Content Body
            if (isWide) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Left Pane: Numbered Channel Table OR Category List
                    MagLeftTablePane(
                        showGroups = showGroupsPane,
                        groups = state.liveGroups,
                        selectedGroup = state.selectedLiveGroup,
                        groupCounts = state.liveGroupCounts,
                        channels = channels,
                        currentChannelId = current?.id,
                        state = state,
                        listState = listState,
                        onSelectGroup = {
                            onSelectGroup(it)
                            showGroupsPane = false
                        },
                        onChannelClick = { ch ->
                            if (ch.id == current?.id) onEnterFullscreenLive()
                            else onTuneChannelPreview(ch)
                        },
                        onToggleFavorite = onToggleFavorite,
                        modifier = Modifier
                            .weight(0.52f)
                            .fillMaxHeight()
                    )

                    // Right Pane: Framed 16:9 Live Preview Window + Structured Now/Next Info Box
                    MagRightMonitorAndEpgPane(
                        current = current,
                        nowNext = nowNext,
                        exoPlayer = exoPlayer,
                        telemetry = telemetry,
                        state = state,
                        clockNow = clockNow,
                        onAttachNativeSurface = onAttachNativeSurface,
                        onRelaunchExternal = onRelaunchExternal,
                        onRetryStream = onRetryStream,
                        onEnterFullscreenLive = onEnterFullscreenLive,
                        onOpenTrackSheet = onOpenTrackSheet,
                        modifier = Modifier
                            .weight(0.48f)
                            .fillMaxHeight()
                    )
                }
            } else {
                // Stacked Phone Mode
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.Black)
                            .border(1.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(4.dp))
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
                    }
                    MagLeftTablePane(
                        showGroups = showGroupsPane,
                        groups = state.liveGroups,
                        selectedGroup = state.selectedLiveGroup,
                        groupCounts = state.liveGroupCounts,
                        channels = channels,
                        currentChannelId = current?.id,
                        state = state,
                        listState = listState,
                        onSelectGroup = {
                            onSelectGroup(it)
                            showGroupsPane = false
                        },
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
            }

            // 3. Authentic MAG Bottom Color-Key STB Footer Bar
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MagColorKeyButton(
                        color = RemoteRedKey,
                        label = if (showGroupsPane) "Channels" else "Groups",
                        onClick = { showGroupsPane = !showGroupsPane },
                        testTag = "mag_key_groups"
                    )
                    MagColorKeyButton(
                        color = RemoteGreenKey,
                        label = "Favorite",
                        onClick = { current?.let(onToggleFavorite) },
                        testTag = "mag_key_favorite"
                    )
                    MagColorKeyButton(
                        color = RemoteYellowKey,
                        label = "Sort",
                        onClick = onCycleSort,
                        testTag = "mag_key_sort"
                    )
                    MagColorKeyButton(
                        color = RemoteBlueKey,
                        label = "Fullscreen",
                        onClick = onEnterFullscreenLive,
                        testTag = "mag_key_fullscreen"
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { onNavigate(ReceiverScreen.MOVIES) }) {
                        Icon(Icons.Rounded.Movie, contentDescription = "Movies", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { onNavigate(ReceiverScreen.SOURCES) }) {
                        Icon(Icons.Rounded.PlaylistPlay, contentDescription = "Sources", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = onOpenDesignPicker, modifier = Modifier.testTag("mag_design_button")) {
                        Icon(Icons.Rounded.Palette, contentDescription = "Design", tint = MaterialTheme.colorScheme.secondary)
                    }
                    IconButton(onClick = { onNavigate(ReceiverScreen.SETTINGS) }) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun MagLeftTablePane(
    showGroups: Boolean,
    groups: List<String>,
    selectedGroup: String,
    groupCounts: Map<String, Int>,
    channels: List<ChannelEntity>,
    currentChannelId: Long?,
    state: SatBoxUiState,
    listState: androidx.compose.foundation.lazy.LazyListState,
    onSelectGroup: (String) -> Unit,
    onChannelClick: (ChannelEntity) -> Unit,
    onToggleFavorite: (ChannelEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
    ) {
        if (showGroups) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                items(groups, key = { it }) { group ->
                    val selected = group == selectedGroup
                    ReceiverFocusableCard(
                        onClick = { onSelectGroup(group) },
                        isSelected = selected,
                        shape = RoundedCornerShape(0.dp),
                        unfocusedBackground = Color.Transparent,
                        selectedBackground = MaterialTheme.colorScheme.primaryContainer,
                        focusedBackground = MaterialTheme.colorScheme.surfaceContainerHigh,
                        minHeight = 48.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = group,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            if (state.settings.showGroupCounts) {
                                Text(
                                    text = "${groupCounts[group] ?: 0}",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                }
            }
        } else if (channels.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(R.string.label_no_channels),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize()
            ) {
                items(channels, key = { it.id }) { channel ->
                    val active = channel.id == currentChannelId
                    ReceiverFocusableCard(
                        onClick = { onChannelClick(channel) },
                        isSelected = active,
                        shape = RoundedCornerShape(0.dp),
                        unfocusedBackground = Color.Transparent,
                        selectedBackground = MaterialTheme.colorScheme.primaryContainer,
                        focusedBackground = MaterialTheme.colorScheme.surfaceContainerHigh,
                        minHeight = 48.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("channel_row_${channel.channelNumber}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (active) {
                                Box(
                                    modifier = Modifier
                                        .width(4.dp)
                                        .height(24.dp)
                                        .background(MaterialTheme.colorScheme.secondary)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            if (state.settings.showChannelNumbers) {
                                Text(
                                    text = formatChannelNumber(channel.channelNumber),
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = if (active) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.width(42.dp)
                                )
                            }
                            if (state.settings.showChannelLogos && channel.logoUrl.isNotBlank()) {
                                AsyncImage(
                                    model = channel.logoUrl,
                                    contentDescription = stringResource(R.string.cd_channel_logo),
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                            }
                            Text(
                                text = channel.name,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { onToggleFavorite(channel) }) {
                                Icon(
                                    imageVector = if (channel.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                    contentDescription = "Favorite",
                                    tint = if (channel.isFavorite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                }
            }
        }
    }
}

@Composable
private fun MagRightMonitorAndEpgPane(
    current: ChannelEntity?,
    nowNext: com.example.ui.NowNextEpg?,
    exoPlayer: ExoPlayer,
    telemetry: PlayerTelemetry,
    state: SatBoxUiState,
    clockNow: Long,
    onAttachNativeSurface: (SurfaceHolder?) -> Unit,
    onRelaunchExternal: () -> Unit,
    onRetryStream: () -> Unit,
    onEnterFullscreenLive: () -> Unit,
    onOpenTrackSheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Framed 16:9 STB Video Preview
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(4.dp))
                .background(Color.Black)
                .border(1.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(4.dp))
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
            Text(
                text = "TAP FOR FULLSCREEN",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color.Black.copy(alpha = 0.65f))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }

        // Structured MAG Program & Stream Info Box
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(4.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (current != null && state.settings.showChannelNumbers) {
                    Text(
                        text = formatChannelNumber(current.channelNumber),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                Text(
                    text = current?.name ?: "No Channel Selected",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            if (nowNext?.now != null) {
                Text(
                    text = "NOW  •  ${nowNext.now.title}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                LinearProgressIndicator(
                    progress = { nowNext.progressFraction(clockNow) },
                    color = MaterialTheme.colorScheme.secondary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                )
                if (nowNext.next != null) {
                    Text(
                        text = "NEXT  •  ${nowNext.next.title}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                Text(
                    text = "Category: ${current?.groupTitle ?: state.selectedLiveGroup}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (state.settings.showSignalTelemetry && telemetry.signalSummary.isNotBlank()) {
                    Text(
                        text = "Signal: ${telemetry.signalSummary}",
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    text = "Press OK twice on a channel or press Blue (Fullscreen) to watch full screen.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                )
            }
        }
    }
}

@Composable
private fun MagColorKeyButton(
    color: Color,
    label: String,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(11.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}
