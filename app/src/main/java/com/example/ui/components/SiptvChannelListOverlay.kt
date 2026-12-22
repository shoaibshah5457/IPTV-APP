package com.example.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.data.local.ChannelEntity
import com.example.data.local.ReceiverSettings
import com.example.data.local.ReceiverThemeStyle
import com.example.ui.NowNextEpg
import com.example.ui.theme.LocalReceiverVisualSpec

@Composable
fun SiptvChannelListOverlay(
    groups: List<String>,
    selectedGroup: String,
    channels: List<ChannelEntity>,
    currentChannel: ChannelEntity?,
    searchQuery: String,
    settings: ReceiverSettings,
    epgMap: Map<String, NowNextEpg>,
    onSelectGroup: (String) -> Unit,
    onCycleGroup: (Int) -> Unit,
    onSearchChange: (String) -> Unit,
    onChannelClick: (ChannelEntity) -> Unit,
    onToggleFavorite: (ChannelEntity) -> Unit,
    onToggleEpg: () -> Unit,
    onCycleSort: () -> Unit,
    onOpenInfo: () -> Unit,
    onOpenHubHome: () -> Unit,
    onClose: () -> Unit,
    groupCounts: Map<String, Int> = emptyMap(),
    modifier: Modifier = Modifier
) {
    val visualSpec = LocalReceiverVisualSpec.current

    when (visualSpec.style) {
        ReceiverThemeStyle.CLASSIC_FLOATING_OSD,
        ReceiverThemeStyle.MAG_TV_BOX -> {
            ClassicFloatingOsdOverlay(
                groups = groups,
                selectedGroup = selectedGroup,
                channels = channels,
                currentChannel = currentChannel,
                searchQuery = searchQuery,
                settings = settings,
                epgMap = epgMap,
                groupCounts = groupCounts,
                onSelectGroup = onSelectGroup,
                onSearchChange = onSearchChange,
                onChannelClick = onChannelClick,
                onToggleFavorite = onToggleFavorite,
                onToggleEpg = onToggleEpg,
                onCycleSort = onCycleSort,
                onOpenInfo = onOpenInfo,
                onClose = onClose,
                modifier = modifier
            )
        }

        ReceiverThemeStyle.VELVET_GLASS,
        ReceiverThemeStyle.MYTVONLINE_3 -> {
            VelvetGlassChannelOverlay(
                groups = groups,
                selectedGroup = selectedGroup,
                channels = channels,
                currentChannel = currentChannel,
                searchQuery = searchQuery,
                settings = settings,
                epgMap = epgMap,
                groupCounts = groupCounts,
                onSelectGroup = onSelectGroup,
                onSearchChange = onSearchChange,
                onChannelClick = onChannelClick,
                onToggleFavorite = onToggleFavorite,
                onClose = onClose,
                modifier = modifier
            )
        }

        ReceiverThemeStyle.HORIZON_GUIDE -> {
            HorizonGuideChannelOverlay(
                groups = groups,
                selectedGroup = selectedGroup,
                channels = channels,
                currentChannel = currentChannel,
                searchQuery = searchQuery,
                settings = settings,
                epgMap = epgMap,
                groupCounts = groupCounts,
                onSelectGroup = onSelectGroup,
                onSearchChange = onSearchChange,
                onChannelClick = onChannelClick,
                onToggleFavorite = onToggleFavorite,
                onCycleSort = onCycleSort,
                onClose = onClose,
                modifier = modifier
            )
        }
    }
}
