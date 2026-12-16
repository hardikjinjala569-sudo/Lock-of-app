package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Splitscreen
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.FloatingToolType
import com.example.data.InstalledAppInfo
import com.example.data.SplitPair
import com.example.system.PermissionHelper
import com.example.ui.OmniUiState
import com.example.ui.components.AppDrawableIcon
import com.example.ui.components.AppPickerSheet
import com.example.ui.components.MiniCalculatorWidget
import com.example.ui.components.MiniNotesWidget
import com.example.ui.components.MiniTimerWidget
import com.example.ui.components.PermissionRowCard

private enum class PickerSlot { PRIMARY, SECONDARY }

@Composable
fun SplitScreen(
    uiState: OmniUiState,
    onAddSplitPair: (InstalledAppInfo, InstalledAppInfo) -> Unit,
    onRemoveSplitPair: (String) -> Unit,
    onLaunchSplitPair: (SplitPair) -> Unit,
    onSaveQuickNote: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appsByPkg = remember(uiState.installedApps) {
        uiState.installedApps.associateBy { it.packageName }
    }

    var primaryApp by remember { mutableStateOf<InstalledAppInfo?>(null) }
    var secondaryApp by remember { mutableStateOf<InstalledAppInfo?>(null) }
    var activePickerSlot by remember { mutableStateOf<PickerSlot?>(null) }

    var topPaneTool by remember { mutableStateOf(FloatingToolType.NOTES) }
    var bottomPaneTool by remember { mutableStateOf(FloatingToolType.CALCULATOR) }

    activePickerSlot?.let { slot ->
        AppPickerSheet(
            title = if (slot == PickerSlot.PRIMARY) "Pick Top / Left App" else "Pick Bottom / Right App",
            apps = uiState.installedApps,
            selectedPackages = setOfNotNull(primaryApp?.packageName, secondaryApp?.packageName),
            onDismiss = { activePickerSlot = null },
            onSelectApp = { app ->
                if (slot == PickerSlot.PRIMARY) primaryApp = app else secondaryApp = app
                activePickerSlot = null
            }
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
            if (!uiState.permissions.hasAccessibility) {
                item {
                    PermissionRowCard(
                        title = "Enable Split Screen Accessibility",
                        description = "Allows OmniDock to snap two apps into native Android Split Screen automatically",
                        granted = false,
                        icon = Icons.Default.AccessibilityNew,
                        testTag = "split_accessibility_perm_button",
                        onGrantClick = { PermissionHelper.openAccessibilitySettings(context) }
                    )
                }
            }

            // Create Split Pair Builder
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f),
                            MaterialTheme.shapes.large
                        )
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Splitscreen,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Create App Split Pair",
                                style = MaterialTheme.typography.titleLarge
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            AppSlotCard(
                                label = "App 1",
                                app = primaryApp,
                                onClick = { activePickerSlot = PickerSlot.PRIMARY },
                                testTag = "split_pick_primary",
                                modifier = Modifier.weight(1f)
                            )
                            AppSlotCard(
                                label = "App 2",
                                app = secondaryApp,
                                onClick = { activePickerSlot = PickerSlot.SECONDARY },
                                testTag = "split_pick_secondary",
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Button(
                            onClick = {
                                val first = primaryApp
                                val second = secondaryApp
                                if (first != null && second != null) {
                                    onAddSplitPair(first, second)
                                    primaryApp = null
                                    secondaryApp = null
                                }
                            },
                            enabled = primaryApp != null && secondaryApp != null &&
                                primaryApp?.packageName != secondaryApp?.packageName,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("save_split_pair_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save Split Pair")
                        }
                    }
                }
            }

            if (uiState.preferences.splitPairs.isNotEmpty()) {
                item {
                    Text(
                        text = "Saved App Pairs",
                        style = MaterialTheme.typography.titleLarge
                    )
                }

                items(uiState.preferences.splitPairs, key = { it.id }) { pair ->
                    val first = appsByPkg[pair.primaryPackage]
                    val second = appsByPkg[pair.secondaryPackage]
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(14.dp)
                        ) {
                            AppDrawableIcon(
                                drawable = first?.icon,
                                contentDescription = first?.label,
                                modifier = Modifier.size(34.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            AppDrawableIcon(
                                drawable = second?.icon,
                                contentDescription = second?.label,
                                modifier = Modifier.size(34.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = pair.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Dual-window shortcut",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            FilledTonalButton(
                                onClick = { onLaunchSplitPair(pair) },
                                modifier = Modifier.testTag("launch_pair_${pair.id}")
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Split")
                            }
                            IconButton(onClick = { onRemoveSplitPair(pair.id) }) {
                                Icon(
                                    Icons.Default.DeleteOutline,
                                    contentDescription = "Delete pair",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Instant In-App Dual-Pane Split Workspace
            item {
                Text(
                    text = "Dual-Pane Workspace",
                    style = MaterialTheme.typography.titleLarge
                )
            }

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
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            FloatingToolType.entries.forEach { tool ->
                                FilterChip(
                                    selected = topPaneTool == tool,
                                    onClick = { topPaneTool = tool },
                                    label = { Text("Pane 1: ${tool.title}") }
                                )
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            FloatingToolType.entries.forEach { tool ->
                                FilterChip(
                                    selected = bottomPaneTool == tool,
                                    onClick = { bottomPaneTool = tool },
                                    label = { Text("Pane 2: ${tool.title}") }
                                )
                            }
                        }

                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            val sideBySide = maxWidth >= 540.dp
                            if (sideBySide) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    SplitWorkspacePane(
                                        tool = topPaneTool,
                                        savedNote = uiState.preferences.quickNoteText,
                                        onSaveNote = onSaveQuickNote,
                                        modifier = Modifier.weight(1f)
                                    )
                                    SplitWorkspacePane(
                                        tool = bottomPaneTool,
                                        savedNote = uiState.preferences.quickNoteText,
                                        onSaveNote = onSaveQuickNote,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    SplitWorkspacePane(
                                        tool = topPaneTool,
                                        savedNote = uiState.preferences.quickNoteText,
                                        onSaveNote = onSaveQuickNote,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    SplitWorkspacePane(
                                        tool = bottomPaneTool,
                                        savedNote = uiState.preferences.quickNoteText,
                                        onSaveNote = onSaveQuickNote,
                                        modifier = Modifier.fillMaxWidth()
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

@Composable
private fun AppSlotCard(
    label: String,
    app: InstalledAppInfo?,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier
            .border(
                1.dp,
                MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                MaterialTheme.shapes.medium
            )
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(12.dp)
        ) {
            AppDrawableIcon(
                drawable = app?.icon,
                contentDescription = app?.label ?: label,
                modifier = Modifier.size(34.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = app?.label ?: "Choose app",
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SplitWorkspacePane(
    tool: FloatingToolType,
    savedNote: String,
    onSaveNote: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        modifier = modifier.border(
            1.dp,
            MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
            RoundedCornerShape(16.dp)
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = tool.title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))
            when (tool) {
                FloatingToolType.CALCULATOR -> MiniCalculatorWidget()
                FloatingToolType.NOTES -> MiniNotesWidget(savedNote = savedNote, onSaveNote = onSaveNote)
                FloatingToolType.TIMER -> MiniTimerWidget()
            }
        }
    }
}
