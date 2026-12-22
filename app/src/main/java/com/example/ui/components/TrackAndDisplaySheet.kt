package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AspectRatioMode
import com.example.data.local.PlayerEngineType
import com.example.data.local.ReceiverThemeStyle
import com.example.player.PlayerTelemetry
import com.example.player.TrackOption
import com.example.ui.theme.LocalReceiverVisualSpec

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TrackAndDisplayOverlay(
    telemetry: PlayerTelemetry,
    currentThemeStyle: ReceiverThemeStyle,
    currentPlayerEngine: PlayerEngineType,
    currentAspectRatio: AspectRatioMode,
    isMovie: Boolean,
    sleepTimerMinutesLeft: Int?,
    onSelectThemeStyle: (ReceiverThemeStyle) -> Unit,
    onSelectPlayerEngine: (PlayerEngineType) -> Unit,
    onSelectAudio: (TrackOption) -> Unit,
    onSelectSubtitle: (TrackOption?) -> Unit,
    onSelectAspectRatio: (AspectRatioMode) -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onSelectSleepTimer: (Int?) -> Unit,
    onClose: () -> Unit
) {
    val visualSpec = LocalReceiverVisualSpec.current
    val panelShape = RoundedCornerShape(visualSpec.panelCornerRadius)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.65f))
            .clickable(onClick = onClose),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .padding(20.dp)
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .clip(panelShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(visualSpec.osdBorderWidth, MaterialTheme.colorScheme.outline, panelShape)
                .clickable(enabled = false, onClick = {})
                .padding(18.dp)
                .verticalScroll(rememberScrollState())
                .testTag("track_display_dialog")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Player, Design & AV Options",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onClose, modifier = Modifier.testTag("close_tracks_dialog")) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_close),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(14.dp))

            // Quick Receiver Design Switcher
            SectionTitle("Receiver Design")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReceiverThemeStyle.entries.forEach { style ->
                    OptionChip(
                        label = style.displayName,
                        selected = style == currentThemeStyle,
                        onClick = { onSelectThemeStyle(style) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Quick Video Player Engine Switcher
            SectionTitle("Video Player Engine")
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                PlayerEngineType.entries.forEach { engine ->
                    TrackRowItem(
                        label = engine.displayName,
                        subtitle = engine.subtitle,
                        selected = engine == currentPlayerEngine,
                        onClick = { onSelectPlayerEngine(engine) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Aspect Ratio
            SectionTitle("Aspect Ratio")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AspectRatioMode.entries.forEach { mode ->
                    OptionChip(
                        label = mode.label,
                        selected = mode == currentAspectRatio,
                        onClick = { onSelectAspectRatio(mode) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Audio Tracks
            SectionTitle("Audio Track")
            if (telemetry.audioTracks.isEmpty()) {
                Text(
                    text = "Default stream audio",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    telemetry.audioTracks.forEach { track ->
                        TrackRowItem(
                            label = track.label,
                            subtitle = null,
                            selected = track.isSelected,
                            onClick = { onSelectAudio(track) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Subtitle Tracks
            SectionTitle("Subtitles")
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val anySubSelected = telemetry.subtitleTracks.any { it.isSelected }
                TrackRowItem(
                    label = "Off",
                    subtitle = null,
                    selected = !anySubSelected,
                    onClick = { onSelectSubtitle(null) }
                )
                telemetry.subtitleTracks.forEach { track ->
                    TrackRowItem(
                        label = track.label,
                        subtitle = null,
                        selected = track.isSelected,
                        onClick = { onSelectSubtitle(track) }
                    )
                }
            }

            if (isMovie) {
                Spacer(modifier = Modifier.height(16.dp))
                SectionTitle("Playback Speed")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { speed ->
                        OptionChip(
                            label = "${speed}x",
                            selected = telemetry.playbackSpeed == speed,
                            onClick = { onSelectSpeed(speed) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Sleep Timer
            SectionTitle("Sleep Timer")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf<Int?>(null, 15, 30, 60, 90).forEach { minutes ->
                    OptionChip(
                        label = if (minutes == null) "Off" else "${minutes}m",
                        selected = sleepTimerMinutesLeft == minutes,
                        onClick = { onSelectSleepTimer(minutes) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(bottom = 8.dp)
    )
}

@Composable
private fun OptionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val visualSpec = LocalReceiverVisualSpec.current
    ReceiverFocusableCard(
        onClick = onClick,
        isSelected = selected,
        shape = RoundedCornerShape(visualSpec.rowCornerRadius),
        unfocusedBackground = MaterialTheme.colorScheme.surfaceContainerLow,
        selectedBackground = MaterialTheme.colorScheme.primaryContainer,
        minHeight = 48.dp,
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        )
    }
}

@Composable
private fun TrackRowItem(
    label: String,
    subtitle: String?,
    selected: Boolean,
    onClick: () -> Unit
) {
    val visualSpec = LocalReceiverVisualSpec.current
    ReceiverFocusableCard(
        onClick = onClick,
        isSelected = selected,
        shape = RoundedCornerShape(visualSpec.rowCornerRadius),
        unfocusedBackground = MaterialTheme.colorScheme.surfaceContainerLow,
        selectedBackground = MaterialTheme.colorScheme.primaryContainer,
        minHeight = 48.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
