package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.List
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.data.local.ReceiverThemeStyle
import com.example.player.PlayerTelemetry
import com.example.ui.NowNextEpg
import com.example.ui.ReceiverScreen
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalReceiverVisualSpec
import com.example.ui.theme.OsdGoldProgramme
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ReceiverInfoBannerOverlay(
    channel: ChannelEntity?,
    playlistName: String,
    telemetry: PlayerTelemetry,
    settings: ReceiverSettings,
    nowNextEpg: NowNextEpg?,
    sleepTimerMinutesLeft: Int?,
    onOpenChannelList: () -> Unit,
    onOpenDesignPicker: () -> Unit,
    onZapPrevious: () -> Unit,
    onZapNext: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSeekBy: (Long) -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenTracks: () -> Unit,
    onCycleAspectRatio: () -> Unit,
    onLockControls: () -> Unit,
    onNavigate: (ReceiverScreen) -> Unit,
    modifier: Modifier = Modifier
) {
    val visualSpec = LocalReceiverVisualSpec.current
    var clockNow by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            clockNow = System.currentTimeMillis()
            delay(15_000L)
        }
    }

    val isGlassPill = visualSpec.style == ReceiverThemeStyle.VELVET_GLASS
    val isFloatingOsd = visualSpec.style == ReceiverThemeStyle.CLASSIC_FLOATING_OSD
    val isMag = visualSpec.style == ReceiverThemeStyle.MAG_TV_BOX
    val isDashboardStyle = visualSpec.style.isPersistentDashboard

    val panelShape = RoundedCornerShape(
        when (visualSpec.style) {
            ReceiverThemeStyle.CLASSIC_FLOATING_OSD -> 6.dp
            ReceiverThemeStyle.MAG_TV_BOX -> 4.dp
            ReceiverThemeStyle.VELVET_GLASS -> 24.dp
            else -> 16.dp
        }
    )
    val pillShape: Shape = if (isFloatingOsd || isMag) RoundedCornerShape(4.dp) else CircleShape
    val borderColor = when {
        isGlassPill -> Color.White.copy(alpha = 0.16f)
        isFloatingOsd -> MaterialTheme.colorScheme.outline.copy(alpha = 0.9f)
        else -> MaterialTheme.colorScheme.outlineVariant
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Clean Top Utility Bar
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent)))
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isDashboardStyle) {
                FilledTonalButton(
                    onClick = { onNavigate(ReceiverScreen.HUB_HOME) },
                    shape = pillShape,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("osd_back_to_hub_button")
                ) {
                    Icon(Icons.Rounded.Home, contentDescription = "Portal", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isMag) "Portal" else "Guide")
                }
                Spacer(modifier = Modifier.width(10.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = playlistName.ifBlank { "LumaTV" },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = visualSpec.style.displayName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TopOsdIconButton(Icons.Rounded.Movie, "Movies", { onNavigate(ReceiverScreen.MOVIES) }, "osd_nav_movies")
                TopOsdIconButton(Icons.Rounded.PlaylistPlay, "Sources", { onNavigate(ReceiverScreen.SOURCES) }, "osd_nav_sources")
                TopOsdIconButton(Icons.Rounded.Palette, "Design", onOpenDesignPicker, "osd_nav_design")
                TopOsdIconButton(Icons.Rounded.Settings, "Settings", { onNavigate(ReceiverScreen.SETTINGS) }, "osd_nav_settings")
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = formatClockTime(clockNow, settings.clock24Hour),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    modifier = Modifier
                        .clip(pillShape)
                        .background(Color.Black.copy(alpha = 0.65f))
                        .border(1.dp, borderColor.copy(alpha = 0.5f), pillShape)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }

        // Clean Bottom Info OSD Card tailored to the selected layout
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.80f))))
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = if (isGlassPill || isFloatingOsd) 820.dp else 1080.dp)
                    .fillMaxWidth()
                    .clip(panelShape)
                    .background(
                        MaterialTheme.colorScheme.surfaceContainerLow.copy(
                            alpha = visualSpec.osdBackgroundAlpha
                        )
                    )
                    .border(visualSpec.osdBorderWidth, borderColor, panelShape)
                    .testTag("receiver_info_banner")
            ) {
                if (isMag) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp)
                            .background(MaterialTheme.colorScheme.primary)
                    )
                }

                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (channel != null && !channel.isMovie && settings.showChannelNumbers) {
                            Box(
                                modifier = Modifier
                                    .clip(pillShape)
                                    .background(
                                        if (isFloatingOsd) MaterialTheme.colorScheme.surfaceContainerHigh
                                        else MaterialTheme.colorScheme.primaryContainer
                                    )
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (isFloatingOsd) channel.channelNumber.toString() else formatChannelNumber(channel.channelNumber),
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    color = if (isFloatingOsd) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                        }

                        if (channel != null && settings.showChannelLogos && channel.logoUrl.isNotBlank()) {
                            AsyncImage(
                                model = channel.logoUrl,
                                contentDescription = stringResource(R.string.cd_channel_logo),
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color.Black.copy(alpha = 0.25f))
                                    .padding(3.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = channel?.name ?: stringResource(R.string.hint_press_ok),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (channel?.isMovie == true) "MOVIE" else "LIVE",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                                if (channel != null) {
                                    Text(
                                        text = "•  ${channel.groupTitle}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isFloatingOsd) OsdGoldProgramme else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (settings.showSignalTelemetry && telemetry.signalSummary.isNotBlank()) {
                                    Text(
                                        text = "•  ${telemetry.signalSummary}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary,
                                        maxLines = 1
                                    )
                                }
                                if (sleepTimerMinutesLeft != null) {
                                    Text(
                                        text = "•  Sleep ${sleepTimerMinutesLeft}m",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        if (channel != null) {
                            IconButton(
                                onClick = onToggleFavorite,
                                modifier = Modifier.testTag("infobar_favorite_button")
                            ) {
                                Icon(
                                    imageVector = if (channel.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                    contentDescription = stringResource(R.string.cd_favorite),
                                    tint = if (channel.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Optional EPG Now / Next Progress Strip
                    if (settings.epgEnabled && channel?.isMovie != true && nowNextEpg != null && (nowNextEpg.now != null || nowNextEpg.next != null)) {
                        Spacer(modifier = Modifier.height(8.dp))
                        val nowProg = nowNextEpg.now
                        val nextProg = nowNextEpg.next
                        if (nowProg != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = nowProg.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = if (isFloatingOsd) OsdGoldProgramme else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "${formatClockTime(nowProg.startTimeMs, settings.clock24Hour)} – ${formatClockTime(nowProg.endTimeMs, settings.clock24Hour)}",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { nowNextEpg.progressFraction(clockNow) },
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .clip(CircleShape)
                            )
                        }
                        if (nextProg != null) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Next: ${nextProg.title}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // VOD Seek Bar (for Movies)
                    if (channel?.isMovie == true && telemetry.durationMs > 0L) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = formatDuration(telemetry.positionMs),
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Slider(
                                value = (telemetry.positionMs.toFloat() / telemetry.durationMs.toFloat()).coerceIn(0f, 1f),
                                onValueChange = { frac -> onSeekTo((frac * telemetry.durationMs).toLong()) },
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.primary,
                                    activeTrackColor = MaterialTheme.colorScheme.primary,
                                    inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 8.dp)
                            )
                            Text(
                                text = formatDuration(telemetry.durationMs),
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Clean Action Strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        InfobarActionPill(
                            icon = Icons.Rounded.List,
                            label = "Channels",
                            highlighted = true,
                            pillShape = pillShape,
                            onClick = onOpenChannelList,
                            testTag = "infobar_channels_button"
                        )
                        if (channel?.isMovie == true) {
                            InfobarActionPill(Icons.Rounded.FastRewind, "-10s", pillShape = pillShape, onClick = { onSeekBy(-10_000L) }, testTag = "infobar_rewind_button")
                            InfobarActionPill(
                                icon = if (telemetry.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                label = if (telemetry.isPlaying) "Pause" else "Play",
                                pillShape = pillShape,
                                onClick = onTogglePlayPause,
                                testTag = "infobar_play_pause_button"
                            )
                            InfobarActionPill(Icons.Rounded.FastForward, "+10s", pillShape = pillShape, onClick = { onSeekBy(10_000L) }, testTag = "infobar_forward_button")
                        } else {
                            InfobarActionPill(Icons.Rounded.KeyboardArrowDown, "CH-", pillShape = pillShape, onClick = onZapPrevious, testTag = "infobar_ch_prev_button")
                            InfobarActionPill(Icons.Rounded.KeyboardArrowUp, "CH+", pillShape = pillShape, onClick = onZapNext, testTag = "infobar_ch_next_button")
                            InfobarActionPill(
                                icon = if (telemetry.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                label = if (telemetry.isPlaying) "Pause" else "Play",
                                pillShape = pillShape,
                                onClick = onTogglePlayPause,
                                testTag = "infobar_play_pause_button"
                            )
                        }
                        InfobarActionPill(Icons.Rounded.Tune, "Player", pillShape = pillShape, onClick = onOpenTracks, testTag = "infobar_tracks_button")
                        InfobarActionPill(Icons.Rounded.AspectRatio, settings.aspectRatio.label, pillShape = pillShape, onClick = onCycleAspectRatio, testTag = "infobar_aspect_button")
                        InfobarActionPill(Icons.Rounded.Lock, "Lock", pillShape = pillShape, onClick = onLockControls, testTag = "infobar_lock_button")
                    }
                }
            }
        }
    }
}

@Composable
private fun TopOsdIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    testTag: String
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White.copy(alpha = 0.90f),
            modifier = Modifier.size(21.dp)
        )
    }
}

@Composable
private fun InfobarActionPill(
    icon: ImageVector,
    label: String,
    highlighted: Boolean = false,
    pillShape: Shape = CircleShape,
    onClick: () -> Unit,
    testTag: String
) {
    ReceiverFocusableCard(
        onClick = onClick,
        isSelected = highlighted,
        shape = pillShape,
        unfocusedBackground = MaterialTheme.colorScheme.surfaceContainer,
        selectedBackground = MaterialTheme.colorScheme.primaryContainer,
        focusedBackground = MaterialTheme.colorScheme.surfaceContainerHigh,
        minHeight = 48.dp,
        contentAlignment = Alignment.Center,
        modifier = Modifier.testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (highlighted) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (highlighted) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

fun formatDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val h = totalSec / 3600L
    val m = (totalSec % 3600L) / 60L
    val s = totalSec % 60L
    return if (h > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", h, m, s)
    } else {
        String.format(Locale.US, "%02d:%02d", m, s)
    }
}
