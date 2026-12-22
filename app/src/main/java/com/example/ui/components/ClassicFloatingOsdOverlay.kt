package com.example.ui.components

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import com.example.ui.theme.OsdGoldProgramme
import com.example.ui.theme.RemoteBlueKey
import com.example.ui.theme.RemoteGreenKey
import com.example.ui.theme.RemoteRedKey
import com.example.ui.theme.RemoteYellowKey
import com.example.ui.theme.resolveIsWide
import kotlin.math.cos
import kotlin.math.sin

/**
 * Classic Floating OSD Channel List:
 * - Centered floating bordered dark navy/charcoal box
 * - Top-left seamlessly attached [≡ Channel Group] tab
 * - Single-row dense entries: Channel # | Crisp Logo/Icon | Bold White Name | Gold Programme | +min & Progress bar
 * - Subtle right-edge scroll track
 * - Bottom-right seamlessly attached remote color-key legend tab (Info, Favourite, EPG, Sort, Groups)
 */
@Composable
fun ClassicFloatingOsdOverlay(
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
    onToggleEpg: () -> Unit,
    onCycleSort: () -> Unit,
    onOpenInfo: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    var showGroupsMenu by remember { mutableStateOf(false) }
    var showSearch by remember { mutableStateOf(searchQuery.isNotEmpty()) }
    val screenMode = LocalDeviceScreenMode.current

    LaunchedEffect(selectedGroup, currentChannel?.id) {
        val id = currentChannel?.id ?: return@LaunchedEffect
        val idx = channels.indexOfFirst { it.id == id }
        if (idx >= 0) {
            listState.scrollToItem((idx - 3).coerceAtLeast(0))
        }
    }

    val boxBg = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.94f)
    val boxBorder = MaterialTheme.colorScheme.outline.copy(alpha = 0.9f)
    val programmeGold = if (settings.themePalette.isLight) {
        MaterialTheme.colorScheme.secondary
    } else {
        OsdGoldProgramme
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF0A1D42).copy(alpha = 0.45f),
                        Color.Black.copy(alpha = 0.72f)
                    )
                )
            )
            .clickable(onClick = onClose)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        val isWide = screenMode.resolveIsWide(maxWidth, autoBreakpoint = 640.dp)
        val containerMaxWidth = if (isWide) 820.dp else maxWidth

        Column(
            modifier = Modifier
                .widthIn(max = containerMaxWidth)
                .fillMaxWidth(if (isWide) 0.90f else 0.98f)
                .fillMaxHeight(if (isWide) 0.86f else 0.92f)
                .clickable(enabled = false, onClick = {})
                .testTag("siptv_channel_list_overlay")
        ) {
            // Top-left seamlessly attached [≡ Channel Group] tab + subtle search/close icons
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom
            ) {
                val topTabShape = RoundedCornerShape(topStart = 7.dp, topEnd = 7.dp)
                Row(
                    modifier = Modifier
                        .padding(start = 16.dp)
                        .offset(y = 1.5.dp)
                        .clip(topTabShape)
                        .background(boxBg)
                        .border(1.5.dp, boxBorder, topTabShape)
                        .minimumInteractiveComponentSize()
                        .clickable { showGroupsMenu = !showGroupsMenu }
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .testTag("osd_group_tab_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Menu,
                        contentDescription = "Select channel group",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                    val countSuffix = if (settings.showGroupCounts) {
                        groupCounts[selectedGroup]?.let { " ($it)" }.orEmpty()
                    } else {
                        ""
                    }
                    Text(
                        text = "$selectedGroup$countSuffix",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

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
                        tint = if (showSearch) programmeGold else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                    )
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("close_channel_list_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_close),
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                    )
                }
            }

            // Main Floating Bordered Channel Box
            val mainBoxShape = RoundedCornerShape(6.dp)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(mainBoxShape)
                    .background(boxBg)
                    .border(1.5.dp, boxBorder, mainBoxShape)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    if (showSearch) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = onSearchChange,
                            placeholder = { Text("Filter channels…") },
                            singleLine = true,
                            shape = RoundedCornerShape(6.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = programmeGold,
                                unfocusedBorderColor = boxBorder.copy(alpha = 0.5f),
                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surface
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("channel_search_input")
                        )
                    }

                    if (showGroupsMenu) {
                        // Clean inline Group Selector inside the floating box
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentPadding = PaddingValues(vertical = 8.dp, horizontal = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            items(groups, key = { it }) { group ->
                                val selected = group == selectedGroup
                                val count = groupCounts[group] ?: 0
                                ReceiverFocusableCard(
                                    onClick = {
                                        onSelectGroup(group)
                                        showGroupsMenu = false
                                    },
                                    isSelected = selected,
                                    shape = RoundedCornerShape(4.dp),
                                    unfocusedBackground = Color.Transparent,
                                    selectedBackground = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f),
                                    focusedBackground = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    minHeight = 48.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("osd_group_row_$group")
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
                                            color = if (selected) programmeGold else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (settings.showGroupCounts) {
                                            Text(
                                                text = "$count ch",
                                                fontFamily = JetBrainsMonoFontFamily,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else if (channels.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.label_no_channels),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(end = 10.dp),
                                contentPadding = PaddingValues(vertical = 8.dp)
                            ) {
                                items(channels, key = { it.id }) { channel ->
                                    val isPlaying = channel.id == currentChannel?.id
                                    val nowNext = if (settings.epgEnabled && channel.tvgId.isNotBlank()) {
                                        epgMap[channel.tvgId.lowercase()]
                                    } else {
                                        null
                                    }
                                    ClassicOsdChannelRow(
                                        channel = channel,
                                        isPlaying = isPlaying,
                                        settings = settings,
                                        nowNext = nowNext,
                                        programmeGold = programmeGold,
                                        isWide = isWide,
                                        onClick = { onChannelClick(channel) }
                                    )
                                }
                            }

                            // Crisp right-edge scrollbar track matching the classic OSD look
                            val totalItems = channels.size.coerceAtLeast(1)
                            val visibleCount = listState.layoutInfo.visibleItemsInfo.size.coerceAtLeast(1)
                            if (totalItems > visibleCount) {
                                val firstIndex = listState.firstVisibleItemIndex
                                val thumbFraction = (visibleCount.toFloat() / totalItems.toFloat()).coerceIn(0.08f, 0.75f)
                                val topFraction = (firstIndex.toFloat() / (totalItems - visibleCount).coerceAtLeast(1).toFloat())
                                    .coerceIn(0f, 1f) * (1f - thumbFraction)
                                Canvas(
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .padding(end = 5.dp, top = 12.dp, bottom = 12.dp)
                                        .width(4.dp)
                                        .fillMaxHeight()
                                ) {
                                    drawRoundRect(
                                        color = Color.White.copy(alpha = 0.14f),
                                        cornerRadius = CornerRadius(4f, 4f)
                                    )
                                    val thumbTop = size.height * topFraction
                                    val thumbHeight = size.height * thumbFraction
                                    drawRoundRect(
                                        color = Color.White.copy(alpha = 0.72f),
                                        topLeft = Offset(0f, thumbTop),
                                        size = Size(size.width, thumbHeight),
                                        cornerRadius = CornerRadius(4f, 4f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom-right seamlessly attached Remote Color-Key Legend Tab
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                val bottomTabShape = RoundedCornerShape(bottomStart = 7.dp, bottomEnd = 7.dp)
                Row(
                    modifier = Modifier
                        .padding(end = 16.dp)
                        .offset(y = (-1.5).dp)
                        .clip(bottomTabShape)
                        .background(boxBg)
                        .border(1.5.dp, boxBorder, bottomTabShape)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    OsdLegendKeyButton(
                        label = "Info",
                        dotColor = null,
                        onClick = onOpenInfo,
                        testTag = "osd_key_info"
                    )
                    OsdLegendKeyButton(
                        label = "Favourite",
                        dotColor = RemoteRedKey,
                        onClick = {
                            currentChannel?.let(onToggleFavorite)
                        },
                        testTag = "osd_key_favourite"
                    )
                    OsdLegendKeyButton(
                        label = if (settings.epgEnabled) "EPG On" else "EPG",
                        dotColor = RemoteGreenKey,
                        onClick = onToggleEpg,
                        testTag = "osd_key_epg"
                    )
                    OsdLegendKeyButton(
                        label = "Sort",
                        dotColor = RemoteYellowKey,
                        onClick = onCycleSort,
                        testTag = "osd_key_sort"
                    )
                    OsdLegendKeyButton(
                        label = "Groups",
                        dotColor = RemoteBlueKey,
                        onClick = { showGroupsMenu = !showGroupsMenu },
                        testTag = "osd_key_groups"
                    )
                }
            }
        }
    }
}

@Composable
private fun ClassicOsdChannelRow(
    channel: ChannelEntity,
    isPlaying: Boolean,
    settings: ReceiverSettings,
    nowNext: NowNextEpg?,
    programmeGold: Color,
    isWide: Boolean,
    onClick: () -> Unit
) {
    val nowMs = remember { System.currentTimeMillis() }
    val remainingMins: Int? = nowNext?.now?.let { prog ->
        ((prog.endTimeMs - nowMs) / 60_000L).toInt().coerceAtLeast(1)
    }
    val progress: Float = nowNext?.progressFraction(nowMs) ?: if (isPlaying) 0.55f else 0.35f
    val programmeText = nowNext?.now?.title?.takeIf { it.isNotBlank() } ?: channel.groupTitle

    ReceiverFocusableCard(
        onClick = onClick,
        isSelected = isPlaying,
        shape = RoundedCornerShape(0.dp),
        unfocusedBackground = Color.Transparent,
        selectedBackground = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
        focusedBackground = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
        minHeight = if (settings.compactChannelRows) 48.dp else 48.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("channel_row_${channel.channelNumber}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (settings.showChannelNumbers) {
                Text(
                    text = channel.channelNumber.toString(),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(34.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
            }

            if (settings.showChannelLogos) {
                if (channel.logoUrl.isNotBlank()) {
                    AsyncImage(
                        model = channel.logoUrl,
                        contentDescription = stringResource(R.string.cd_channel_logo),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(22.dp)
                            .clip(RoundedCornerShape(3.dp))
                    )
                } else {
                    GeometricChannelBadge(channelNumber = channel.channelNumber)
                }
                Spacer(modifier = Modifier.width(12.dp))
            }

            // Channel Name (bold white) + inline warm gold programme title
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = channel.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = if (isWide) 220.dp else 145.dp)
                )
                if (channel.isFavorite) {
                    Spacer(modifier = Modifier.width(5.dp))
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = "Favorite",
                        tint = programmeGold,
                        modifier = Modifier.size(14.dp)
                    )
                }
                if (programmeText.isNotBlank()) {
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = programmeText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = programmeGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            // Right side: +XX remaining mins + crisp outlined mini horizontal progress bar
            if (remainingMins != null) {
                Text(
                    text = "+$remainingMins",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(36.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            } else if (isWide) {
                Text(
                    text = if (isPlaying) "LIVE" else "",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(34.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }

            MiniOsdProgressBar(
                progress = progress,
                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f)
            )
        }
    }
}

@Composable
private fun MiniOsdProgressBar(
    progress: Float,
    tint: Color
) {
    val clamped = progress.coerceIn(0.08f, 1f)
    Canvas(
        modifier = Modifier
            .width(26.dp)
            .height(7.dp)
    ) {
        drawRect(
            color = tint,
            style = Stroke(width = 1.4.dp.toPx())
        )
        drawRect(
            color = tint,
            topLeft = Offset(0f, 0f),
            size = Size(size.width * clamped, size.height)
        )
    }
}

@Composable
private fun GeometricChannelBadge(channelNumber: Int) {
    val palette = listOf(
        Color(0xFFE53935), // Red triangle
        Color(0xFFFB8C00), // Orange square
        Color(0xFF29B6F6), // Sky star
        Color(0xFF4CAF50), // Green pentagon
        Color(0xFFE91E63), // Pink circle
        Color(0xFFFFCA28)  // Gold diamond
    )
    val shapeIndex = (channelNumber - 1).coerceAtLeast(0) % 6
    val fill = palette[shapeIndex]

    Canvas(modifier = Modifier.size(18.dp)) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        when (shapeIndex) {
            0 -> { // Triangle
                val p = Path().apply {
                    moveTo(cx, h * 0.1f)
                    lineTo(w * 0.92f, h * 0.9f)
                    lineTo(w * 0.08f, h * 0.9f)
                    close()
                }
                drawPath(p, fill)
            }
            1 -> { // Rounded square
                drawRoundRect(
                    color = fill,
                    topLeft = Offset(w * 0.12f, h * 0.12f),
                    size = Size(w * 0.76f, h * 0.76f),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                )
            }
            2 -> { // 5-point star
                val p = Path()
                val outerR = w * 0.48f
                val innerR = w * 0.22f
                for (i in 0 until 10) {
                    val angle = Math.toRadians((i * 36.0) - 90.0)
                    val r = if (i % 2 == 0) outerR else innerR
                    val x = cx + (r * cos(angle)).toFloat()
                    val y = cy + (r * sin(angle)).toFloat()
                    if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
                }
                p.close()
                drawPath(p, fill)
            }
            3 -> { // Pentagon
                val p = Path()
                val r = w * 0.46f
                for (i in 0 until 5) {
                    val angle = Math.toRadians((i * 72.0) - 90.0)
                    val x = cx + (r * cos(angle)).toFloat()
                    val y = cy + (r * sin(angle)).toFloat()
                    if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
                }
                p.close()
                drawPath(p, fill)
            }
            4 -> { // Circle
                drawCircle(color = fill, radius = w * 0.42f)
            }
            else -> { // Diamond
                val p = Path().apply {
                    moveTo(cx, h * 0.06f)
                    lineTo(w * 0.94f, cy)
                    lineTo(cx, h * 0.94f)
                    lineTo(w * 0.06f, cy)
                    close()
                }
                drawPath(p, fill)
            }
        }
    }
}

@Composable
private fun OsdLegendKeyButton(
    label: String,
    dotColor: Color?,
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
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (dotColor != null) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(dotColor)
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(14.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}
