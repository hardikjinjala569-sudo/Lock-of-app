package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.ViewSidebar
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.SidebarSide
import com.example.system.PermissionHelper
import com.example.ui.OmniUiState
import com.example.ui.components.AppDrawableIcon
import com.example.ui.components.AppPickerSheet
import com.example.ui.components.PermissionRowCard

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SidebarScreen(
    uiState: OmniUiState,
    onToggleSidebar: (Boolean) -> Unit,
    onSetSide: (SidebarSide) -> Unit,
    onSetVerticalBias: (Float) -> Unit,
    onSetOpacity: (Float) -> Unit,
    onTogglePinnedPackage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val prefs = uiState.preferences
    var showAppPicker by remember { mutableStateOf(false) }

    val pinnedApps = remember(uiState.installedApps, prefs.sidebarPinnedPackages) {
        val map = uiState.installedApps.associateBy { it.packageName }
        prefs.sidebarPinnedPackages.mapNotNull { map[it] }
    }

    if (showAppPicker) {
        AppPickerSheet(
            title = "Pin Favorite Apps",
            apps = uiState.installedApps,
            selectedPackages = prefs.sidebarPinnedPackages.toSet(),
            onDismiss = { showAppPicker = false },
            onSelectApp = { app -> onTogglePinnedPackage(app.packageName) }
        )
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f),
                            MaterialTheme.shapes.large
                        )
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.ViewSidebar,
                                    contentDescription = "Sidebar",
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Smart Edge Sidebar",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = "Swipe or tap the edge pill anywhere for apps & floating tools",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = prefs.sidebarEnabled,
                            onCheckedChange = onToggleSidebar,
                            modifier = Modifier.testTag("sidebar_master_switch")
                        )
                    }
                }
            }

            if (!uiState.permissions.canDrawOverlays) {
                item {
                    PermissionRowCard(
                        title = "Allow Display Over Other Apps",
                        description = "Required so the Edge Sidebar stays accessible above any app",
                        granted = false,
                        icon = Icons.Default.Layers,
                        testTag = "sidebar_overlay_perm_button",
                        onGrantClick = { PermissionHelper.openOverlaySettings(context) }
                    )
                }
            }

            // Live Interactive Edge Preview
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                            MaterialTheme.shapes.large
                        )
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            text = "Live Edge Position Preview",
                            style = MaterialTheme.typography.titleMedium
                        )
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(MaterialTheme.colorScheme.background)
                                .border(
                                    1.dp,
                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                    RoundedCornerShape(18.dp)
                                )
                        ) {
                            val previewHeight = maxHeight
                            val handleY = (previewHeight - 44.dp) * prefs.sidebarVerticalBias
                            val align = if (prefs.sidebarSide == SidebarSide.LEFT) {
                                Alignment.TopStart
                            } else {
                                Alignment.TopEnd
                            }

                            Text(
                                text = "${prefs.sidebarSide.name} EDGE • ${(prefs.sidebarOpacity * 100).toInt()}% OPACITY",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.align(Alignment.Center)
                            )

                            Box(
                                modifier = Modifier
                                    .align(align)
                                    .offset(y = handleY)
                                    .alpha(prefs.sidebarOpacity)
                                    .width(12.dp)
                                    .height(44.dp)
                                    .clip(
                                        if (prefs.sidebarSide == SidebarSide.RIGHT) {
                                            RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp)
                                        } else {
                                            RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp)
                                        }
                                    )
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                        }

                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            SidebarSide.entries.forEachIndexed { index, side ->
                                SegmentedButton(
                                    selected = prefs.sidebarSide == side,
                                    onClick = { onSetSide(side) },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = index,
                                        count = SidebarSide.entries.size
                                    ),
                                    modifier = Modifier.testTag("sidebar_side_${side.name.lowercase()}")
                                ) {
                                    Text(if (side == SidebarSide.LEFT) "Left Edge" else "Right Edge")
                                }
                            }
                        }

                        Column {
                            Text(
                                text = "Vertical Position (${(prefs.sidebarVerticalBias * 100).toInt()}%)",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Slider(
                                value = prefs.sidebarVerticalBias,
                                onValueChange = onSetVerticalBias,
                                valueRange = 0.15f..0.85f
                            )
                        }

                        Column {
                            Text(
                                text = "Handle Opacity (${(prefs.sidebarOpacity * 100).toInt()}%)",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Slider(
                                value = prefs.sidebarOpacity,
                                onValueChange = onSetOpacity,
                                valueRange = 0.35f..1.0f
                            )
                        }
                    }
                }
            }

            // Pinned Apps Section
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Pinned Favorites",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "${pinnedApps.size} pinned • All ${uiState.installedApps.size} apps show in Sidebar",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            FilledTonalButton(
                                onClick = { showAppPicker = true },
                                modifier = Modifier.testTag("sidebar_pin_apps_button")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Pin Apps")
                            }
                        }

                        if (pinnedApps.isEmpty()) {
                            Button(
                                onClick = { showAppPicker = true },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Pin Favorite Apps to Top")
                            }
                        } else {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                pinnedApps.forEach { app ->
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surface
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(
                                                start = 8.dp,
                                                top = 6.dp,
                                                bottom = 6.dp,
                                                end = 4.dp
                                            )
                                        ) {
                                            AppDrawableIcon(
                                                drawable = app.icon,
                                                contentDescription = app.label,
                                                modifier = Modifier.size(26.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = app.label,
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                            IconButton(
                                                onClick = { onTogglePinnedPackage(app.packageName) },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(
                                                    Icons.Default.Close,
                                                    contentDescription = "Remove ${app.label}",
                                                    modifier = Modifier.size(16.dp)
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
    }
}
