package com.example.ui.components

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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sort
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.ChannelEntity
import com.example.data.local.ReceiverSettings
import com.example.ui.NowNextEpg
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalDeviceScreenMode
import com.example.ui.theme.resolveIsWide
import com.example.ui.theme.resolveTileColumns

/**
 * Clean Pick #1: Velvet Glass
 * Airy frosted smoked-glass side drawer with minimalist category pills, clean cards & zero clutter.
 */
@Composable
fun VelvetGlassChannelOverlay(
    groups: List<String>,
    selectedGroup: String,
    channels: List<ChannelEntity>,
    currentChannel: ChannelEntity?,
    searchQuery: String,
    settings: ReceiverSettings,
    epgMap: Map<String, NowNextEpg>,
    groupCounts: Map<String, Int>,
    onSelectGroup: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    onChannelClick: (ChannelEntity) -> Unit,
    onToggleFavorite: (ChannelEntity) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    var showSearch by remember { mutableStateOf(searchQuery.isNotEmpty()) }
    val screenMode = LocalDeviceScreenMode.current

    LaunchedEffect(selectedGroup, currentChannel?.id) {
        val id = currentChannel?.id ?: return@LaunchedEffect
        val idx = channels.indexOfFirst { it.id == id }
        if (idx >= 0) {
            listState.scrollToItem((idx - 2).coerceAtLeast(0))
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.42f))
    ) {
        val isWide = screenMode.resolveIsWide(maxWidth, autoBreakpoint = 640.dp)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(onClick = onClose)
        )

        val drawerShape = RoundedCornerShape(24.dp)
        val drawerModifier = if (isWide) {
            Modifier
                .align(Alignment.CenterStart)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(18.dp)
                .fillMaxHeight()
                .width(420.dp)
        } else {
            Modifier
                .align(Alignment.Center)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(12.dp)
                .fillMaxSize()
        }

        Column(
            modifier = drawerModifier
                .clip(drawerShape)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.90f),
                            MaterialTheme.colorScheme.background.copy(alpha = 0.92f)
                        )
                    )
                )
                .border(1.dp, Color.White.copy(alpha = 0.14f), drawerShape)
                .clickable(enabled = false, onClick = {})
                .testTag("siptv_channel_list_overlay")
        ) {
            // Minimalist Glass Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 10.dp, top = 14.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = selectedGroup,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${channels.size} channels",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = {
                        showSearch = !showSearch
                        if (!showSearch) onSearchChange("")
                    },
                    modifier = Modifier.testTag("channel_search_toggle_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = stringResource(R.string.label_search_channels),
                        tint = if (showSearch) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("close_channel_list_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_close),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (showSearch) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Search channels…") },
                    singleLine = true,
                    shape = CircleShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.15f),
                        focusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .testTag("channel_search_input")
                )
            }

            // Frosted Capsule Group Strip
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(groups, key = { it }) { group ->
                    val selected = group == selectedGroup
                    val suffix = if (settings.showGroupCounts) groupCounts[group]?.let { " $it" }.orEmpty() else ""
                    ReceiverFocusableCard(
                        onClick = { onSelectGroup(group) },
                        isSelected = selected,
                        shape = CircleShape,
                        unfocusedBackground = Color.White.copy(alpha = 0.06f),
                        selectedBackground = MaterialTheme.colorScheme.primary,
                        minHeight = 48.dp,
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.testTag("group_pill_$group")
                    ) {
                        Text(
                            text = "$group$suffix",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

            // Airy Channel Cards
            if (channels.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(R.string.label_no_channels),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(channels, key = { it.id }) { channel ->
                        val active = channel.id == currentChannel?.id
                        val nowNext = if (settings.epgEnabled && channel.tvgId.isNotBlank()) {
                            epgMap[channel.tvgId.lowercase()]
                        } else null
                        val subtitleText = nowNext?.now?.title?.takeIf { it.isNotBlank() } ?: channel.groupTitle

                        ReceiverFocusableCard(
                            onClick = { onChannelClick(channel) },
                            isSelected = active,
                            shape = RoundedCornerShape(14.dp),
                            unfocusedBackground = Color.White.copy(alpha = 0.04f),
                            selectedBackground = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                            focusedBackground = Color.White.copy(alpha = 0.12f),
                            minHeight = 58.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("channel_row_${channel.channelNumber}")
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (settings.showChannelNumbers) {
                                        Text(
                                            text = formatChannelNumber(channel.channelNumber),
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (active) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.width(34.dp)
                                        )
                                    }
                                    if (settings.showChannelLogos && channel.logoUrl.isNotBlank()) {
                                        AsyncImage(
                                            model = channel.logoUrl,
                                            contentDescription = stringResource(R.string.cd_channel_logo),
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier
                                                .size(30.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(Color.Black.copy(alpha = 0.28f))
                                                .padding(3.dp)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = channel.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = subtitleText,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(onClick = { onToggleFavorite(channel) }) {
                                        Icon(
                                            imageVector = if (channel.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                            contentDescription = "Favorite",
                                            tint = if (channel.isFavorite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                if (nowNext?.now != null) {
                                    LinearProgressIndicator(
                                        progress = { nowNext.progressFraction() },
                                        color = MaterialTheme.colorScheme.secondary,
                                        trackColor = Color.White.copy(alpha = 0.08f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp)
                                            .padding(bottom = 6.dp)
                                            .height(2.5.dp)
                                            .clip(CircleShape)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Clean Pick #2: Horizon Guide
 * Clean full-width modern TV guide with top category bar, quick sort & multi-column progress cards.
 */
@Composable
fun HorizonGuideChannelOverlay(
    groups: List<String>,
    selectedGroup: String,
    channels: List<ChannelEntity>,
    currentChannel: ChannelEntity?,
    searchQuery: String,
    settings: ReceiverSettings,
    epgMap: Map<String, NowNextEpg>,
    groupCounts: Map<String, Int>,
    onSelectGroup: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    onChannelClick: (ChannelEntity) -> Unit,
    onToggleFavorite: (ChannelEntity) -> Unit,
    onCycleSort: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showSearch by remember { mutableStateOf(searchQuery.isNotEmpty()) }
    val screenMode = LocalDeviceScreenMode.current

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.62f))
            .clickable(onClick = onClose)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(14.dp),
        contentAlignment = Alignment.Center
    ) {
        val columns = screenMode.resolveTileColumns(maxWidth)
        val panelShape = RoundedCornerShape(18.dp)

        Column(
            modifier = Modifier
                .widthIn(max = 1080.dp)
                .fillMaxWidth()
                .fillMaxHeight(0.90f)
                .clip(panelShape)
                .background(MaterialTheme.colorScheme.background.copy(alpha = 0.94f))
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, panelShape)
                .clickable(enabled = false, onClick = {})
                .testTag("siptv_channel_list_overlay")
        ) {
            // Sleek Horizon Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "TV Guide  •  $selectedGroup",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${channels.size} channels  •  ${settings.channelSortOrder.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = onCycleSort, modifier = Modifier.testTag("horizon_sort_button")) {
                    Icon(
                        imageVector = Icons.Rounded.Sort,
                        contentDescription = "Cycle sort order",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = {
                        showSearch = !showSearch
                        if (!showSearch) onSearchChange("")
                    },
                    modifier = Modifier.testTag("channel_search_toggle_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = stringResource(R.string.label_search_channels),
                        tint = if (showSearch) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onClose, modifier = Modifier.testTag("close_channel_list_button")) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_close),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (showSearch) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Search guide channels…") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                        .testTag("channel_search_input")
                )
            }

            // Clean Top Category Bar
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.65f)),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(groups, key = { it }) { group ->
                    val selected = group == selectedGroup
                    val suffix = if (settings.showGroupCounts) groupCounts[group]?.let { " ($it)" }.orEmpty() else ""
                    ReceiverFocusableCard(
                        onClick = { onSelectGroup(group) },
                        isSelected = selected,
                        shape = RoundedCornerShape(10.dp),
                        unfocusedBackground = MaterialTheme.colorScheme.surfaceContainer,
                        selectedBackground = MaterialTheme.colorScheme.primaryContainer,
                        minHeight = 48.dp,
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.testTag("group_pill_$group")
                    ) {
                        Text(
                            text = "$group$suffix",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Responsive Multi-Column Clean Guide Cards
            if (channels.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(R.string.label_no_channels),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(channels, key = { it.id }) { channel ->
                        val active = channel.id == currentChannel?.id
                        val nowNext = if (settings.epgEnabled && channel.tvgId.isNotBlank()) {
                            epgMap[channel.tvgId.lowercase()]
                        } else null
                        val nowTitle = nowNext?.now?.title?.takeIf { it.isNotBlank() } ?: channel.groupTitle
                        val nextTitle = nowNext?.next?.title?.takeIf { it.isNotBlank() }

                        ReceiverFocusableCard(
                            onClick = { onChannelClick(channel) },
                            isSelected = active,
                            shape = RoundedCornerShape(12.dp),
                            unfocusedBackground = MaterialTheme.colorScheme.surfaceContainerLow,
                            selectedBackground = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                            focusedBackground = MaterialTheme.colorScheme.surfaceContainerHigh,
                            minHeight = 76.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("channel_row_${channel.channelNumber}")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (settings.showChannelNumbers) {
                                        Text(
                                            text = formatChannelNumber(channel.channelNumber),
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(
                                                    if (active) MaterialTheme.colorScheme.primary
                                                    else MaterialTheme.colorScheme.surfaceContainerHigh
                                                )
                                                .padding(horizontal = 7.dp, vertical = 3.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                    }
                                    if (settings.showChannelLogos && channel.logoUrl.isNotBlank()) {
                                        AsyncImage(
                                            model = channel.logoUrl,
                                            contentDescription = stringResource(R.string.cd_channel_logo),
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(Color.Black.copy(alpha = 0.25f))
                                                .padding(2.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = channel.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = nowTitle,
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
                                            tint = if (channel.isFavorite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                if (nowNext?.now != null) {
                                    LinearProgressIndicator(
                                        progress = { nowNext.progressFraction() },
                                        color = MaterialTheme.colorScheme.primary,
                                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(3.dp)
                                            .clip(CircleShape)
                                    )
                                    if (nextTitle != null) {
                                        Text(
                                            text = "Next: $nextTitle",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
