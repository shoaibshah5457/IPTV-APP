package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.ReceiverThemeStyle
import com.example.data.local.ThemeCategory
import com.example.data.local.ThemePaletteId
import com.example.ui.theme.HorizonBg
import com.example.ui.theme.HorizonSurface
import com.example.ui.theme.HorizonTealPrimary
import com.example.ui.theme.LocalReceiverVisualSpec
import com.example.ui.theme.MagAzurePrimary
import com.example.ui.theme.MagDeepNavy
import com.example.ui.theme.MagGoldAccent
import com.example.ui.theme.MagPanelNavy
import com.example.ui.theme.Mol3Bg
import com.example.ui.theme.Mol3SkyPrimary
import com.example.ui.theme.Mol3Surface
import com.example.ui.theme.OsdGoldProgramme
import com.example.ui.theme.OsdMidnightBg
import com.example.ui.theme.OsdMidnightBorder
import com.example.ui.theme.OsdMidnightSurfaceLow
import com.example.ui.theme.RemoteBlueKey
import com.example.ui.theme.RemoteGreenKey
import com.example.ui.theme.RemoteRedKey
import com.example.ui.theme.RemoteYellowKey
import com.example.ui.theme.VelvetBg
import com.example.ui.theme.VelvetIceSecondary
import com.example.ui.theme.VelvetSurface
import com.example.ui.theme.swatchForPalette

@Composable
fun DesignLayoutPreviewCard(
    style: ReceiverThemeStyle,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val visualSpec = LocalReceiverVisualSpec.current
    ReceiverFocusableCard(
        onClick = onClick,
        isSelected = isSelected,
        shape = RoundedCornerShape(visualSpec.rowCornerRadius.coerceAtLeast(8.dp)),
        unfocusedBackground = MaterialTheme.colorScheme.surfaceContainerLow,
        selectedBackground = MaterialTheme.colorScheme.primaryContainer,
        modifier = modifier
            .fillMaxWidth()
            .testTag("select_theme_${style.name}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StructuralWireframeThumbnail(style = style)
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = style.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                    Text(
                        text = style.badge,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = style.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (isSelected) {
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Selected layout",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
fun ThemePaletteSwatchCard(
    palette: ThemePaletteId,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val swatch = remember(palette) { swatchForPalette(palette) }
    val visualSpec = LocalReceiverVisualSpec.current
    val shape = RoundedCornerShape(visualSpec.rowCornerRadius.coerceAtLeast(8.dp))

    ReceiverFocusableCard(
        onClick = onClick,
        isSelected = isSelected,
        shape = shape,
        unfocusedBackground = MaterialTheme.colorScheme.surfaceContainerLow,
        selectedBackground = MaterialTheme.colorScheme.primaryContainer,
        modifier = modifier
            .fillMaxWidth()
            .testTag("select_palette_${palette.name}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(58.dp)
                    .height(40.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(swatch.background)
                    .border(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = swatch.primary.copy(alpha = if (isSelected) 1f else 0.55f),
                        shape = RoundedCornerShape(8.dp)
                    )
                    .padding(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(swatch.secondary)
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth(0.88f)
                        .clip(RoundedCornerShape(3.dp))
                        .background(swatch.surface)
                        .padding(3.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.75f)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(swatch.primary)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.5f)
                            .height(2.5.dp)
                            .clip(CircleShape)
                            .background(swatch.onSurface.copy(alpha = 0.65f))
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = palette.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                    if (palette.isUltraLite) {
                        Text(
                            text = "FAST",
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(3.dp))
                                .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.16f))
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    } else if (palette.isLight) {
                        Text(
                            text = "LIGHT",
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(3.dp))
                                .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f))
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }
                Text(
                    text = palette.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (isSelected) {
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Selected theme",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun StructuralWireframeThumbnail(style: ReceiverThemeStyle) {
    when (style) {
        // 1. Classic Floating OSD (Floating bordered box + top tab + gold rows + bottom color keys)
        ReceiverThemeStyle.CLASSIC_FLOATING_OSD -> {
            Column(
                modifier = Modifier
                    .width(96.dp)
                    .height(58.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(OsdMidnightBg)
                    .padding(5.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .padding(start = 6.dp)
                        .width(26.dp)
                        .height(6.dp)
                        .clip(RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp))
                        .background(OsdMidnightSurfaceLow)
                        .border(0.8.dp, OsdMidnightBorder, RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp))
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(3.dp))
                        .background(OsdMidnightSurfaceLow)
                        .border(1.dp, OsdMidnightBorder, RoundedCornerShape(3.dp))
                        .padding(4.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    repeat(4) { idx ->
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(4.dp).background(if (idx == 2) RemoteRedKey else OsdGoldProgramme))
                            Box(modifier = Modifier.width(18.dp).height(3.dp).background(Color.White.copy(alpha = 0.85f)))
                            Box(modifier = Modifier.weight(1f).height(2.5.dp).background(OsdGoldProgramme.copy(alpha = 0.75f)))
                            Box(modifier = Modifier.width(9.dp).height(3.dp).background(Color.White.copy(alpha = 0.7f)))
                        }
                    }
                }
                Row(
                    modifier = Modifier.align(Alignment.End).padding(end = 6.dp, top = 1.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    listOf(RemoteRedKey, RemoteGreenKey, RemoteYellowKey, RemoteBlueKey).forEach { c ->
                        Box(modifier = Modifier.size(4.dp).background(c))
                    }
                }
            }
        }

        // 2. MyTVOnline 3 (3-pane obsidian sidebar + channel list + live PiP)
        ReceiverThemeStyle.MYTVONLINE_3 -> {
            Row(
                modifier = Modifier
                    .width(96.dp)
                    .height(58.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Mol3Bg)
                    .border(1.dp, Mol3SkyPrimary.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Column(
                    modifier = Modifier.width(16.dp).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(Mol3Surface).padding(2.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    repeat(4) { idx ->
                        Box(modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(if (idx == 0) Mol3SkyPrimary else Color.White.copy(alpha = 0.25f)))
                    }
                }
                Column(
                    modifier = Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(Mol3Surface).padding(3.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    repeat(4) { idx ->
                        Box(modifier = Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(2.dp)).background(if (idx == 1) Mol3SkyPrimary.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.12f)))
                    }
                }
                Column(
                    modifier = Modifier.width(34.dp).fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Box(modifier = Modifier.fillMaxWidth().height(24.dp).clip(RoundedCornerShape(3.dp)).background(Color.Black).border(0.8.dp, Mol3SkyPrimary, RoundedCornerShape(3.dp)))
                    Box(modifier = Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(3.dp)).background(Mol3Surface))
                }
            }
        }

        // 3. MAG TV Box (Cobalt header + 2-pane STB list & preview + 4 color footer)
        ReceiverThemeStyle.MAG_TV_BOX -> {
            Column(
                modifier = Modifier
                    .width(96.dp)
                    .height(58.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(MagDeepNavy)
                    .border(1.dp, MagAzurePrimary.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                    .padding(3.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth().height(7.dp).background(MagPanelNavy))
                Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Column(modifier = Modifier.weight(1f).fillMaxHeight().background(MagPanelNavy).padding(2.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        repeat(4) { idx ->
                            Box(modifier = Modifier.fillMaxWidth().weight(1f).background(if (idx == 1) MagAzurePrimary else Color.White.copy(alpha = 0.14f)))
                        }
                    }
                    Column(modifier = Modifier.weight(0.9f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Box(modifier = Modifier.fillMaxWidth().height(20.dp).background(Color.Black).border(0.8.dp, MagGoldAccent))
                        Box(modifier = Modifier.fillMaxWidth().weight(1f).background(MagPanelNavy))
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(RemoteRedKey, RemoteGreenKey, RemoteYellowKey, RemoteBlueKey).forEach { c ->
                        Box(modifier = Modifier.width(12.dp).height(3.dp).background(c))
                    }
                }
            }
        }

        // 4. Velvet Glass (Smoked glass left drawer floating cleanly)
        ReceiverThemeStyle.VELVET_GLASS -> {
            Box(
                modifier = Modifier
                    .width(96.dp)
                    .height(58.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(VelvetBg)
                    .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(10.dp))
                    .padding(4.dp)
            ) {
                Column(
                    modifier = Modifier
                        .width(44.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(8.dp))
                        .background(VelvetSurface.copy(alpha = 0.92f))
                        .border(0.8.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(8.dp))
                        .padding(4.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Box(modifier = Modifier.fillMaxWidth(0.65f).height(4.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.85f)))
                    repeat(3) { idx ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (idx == 0) VelvetIceSecondary.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.08f))
                        )
                    }
                }
            }
        }

        // 5. Horizon Guide (Clean top category pills + 2-column progress cards)
        ReceiverThemeStyle.HORIZON_GUIDE -> {
            Column(
                modifier = Modifier
                    .width(96.dp)
                    .height(58.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(HorizonBg)
                    .border(1.dp, HorizonTealPrimary.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                    .padding(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    repeat(3) { idx ->
                        Box(modifier = Modifier.width(22.dp).height(6.dp).clip(CircleShape).background(if (idx == 0) HorizonTealPrimary else HorizonSurface))
                    }
                }
                repeat(2) { row ->
                    Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        repeat(2) { col ->
                            val active = row == 0 && col == 0
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (active) HorizonTealPrimary.copy(alpha = 0.25f) else HorizonSurface)
                                    .border(if (active) 0.8.dp else 0.dp, if (active) HorizonTealPrimary else Color.Transparent, RoundedCornerShape(4.dp))
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DesignPickerOverlay(
    currentStyle: ReceiverThemeStyle,
    currentPalette: ThemePaletteId,
    onSelectStyle: (ReceiverThemeStyle) -> Unit,
    onSelectPalette: (ThemePaletteId) -> Unit,
    onClose: () -> Unit
) {
    val visualSpec = LocalReceiverVisualSpec.current
    val panelShape = RoundedCornerShape(visualSpec.panelCornerRadius.coerceAtLeast(14.dp))
    var activeTab by remember { mutableStateOf(0) } // 0 = 5 Clean Layouts, 1 = 8 Themes
    var selectedCategory by remember { mutableStateOf(ThemeCategory.ALL) }

    val filteredPalettes = remember(selectedCategory) {
        if (selectedCategory == ThemeCategory.ALL) {
            ThemePaletteId.entries
        } else {
            ThemePaletteId.entries.filter { it.category == selectedCategory }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .clickable(onClick = onClose),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .padding(18.dp)
                .widthIn(max = 620.dp)
                .fillMaxWidth()
                .clip(panelShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, panelShape)
                .clickable(enabled = false, onClick = {})
                .padding(18.dp)
                .testTag("design_picker_overlay")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Design Studio",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "5 clean layouts & 8 curated themes",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("close_design_picker_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_close),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReceiverFocusableCard(
                    onClick = { activeTab = 0 },
                    isSelected = activeTab == 0,
                    shape = CircleShape,
                    minHeight = 48.dp,
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.weight(1f).testTag("design_tab_layouts")
                ) {
                    Text(
                        text = "5 Clean Layouts",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (activeTab == 0) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                    )
                }
                ReceiverFocusableCard(
                    onClick = { activeTab = 1 },
                    isSelected = activeTab == 1,
                    shape = CircleShape,
                    minHeight = 48.dp,
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.weight(1f).testTag("design_tab_themes")
                ) {
                    Text(
                        text = "8 Themes",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (activeTab == 1) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(10.dp))

            if (activeTab == 0) {
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ReceiverThemeStyle.entries.forEach { style ->
                        DesignLayoutPreviewCard(
                            style = style,
                            isSelected = style == currentStyle,
                            onClick = { onSelectStyle(style) }
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ThemeCategory.entries.forEach { cat ->
                        val selected = selectedCategory == cat
                        ReceiverFocusableCard(
                            onClick = { selectedCategory = cat },
                            isSelected = selected,
                            shape = CircleShape,
                            minHeight = 48.dp,
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = cat.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    filteredPalettes.forEach { palette ->
                        ThemePaletteSwatchCard(
                            palette = palette,
                            isSelected = palette == currentPalette,
                            onClick = { onSelectPalette(palette) }
                        )
                    }
                }
            }
        }
    }
}
