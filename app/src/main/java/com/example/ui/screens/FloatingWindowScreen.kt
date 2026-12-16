package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import com.example.system.PermissionHelper
import com.example.ui.OmniUiState
import com.example.ui.components.AppDrawableIcon
import com.example.ui.components.PermissionRowCard
import com.example.ui.components.StatusBadge

@Composable
fun FloatingWindowScreen(
    uiState: OmniUiState,
    onOpenFloatingTool: (FloatingToolType, Boolean) -> Unit,
    onCloseFloatingTool: (FloatingToolType) -> Unit,
    onLaunchAppFloating: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }

    val filteredApps = remember(uiState.installedApps, searchQuery) {
        if (searchQuery.isBlank()) uiState.installedApps
        else uiState.installedApps.filter {
            it.label.contains(searchQuery, ignoreCase = true)
        }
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!uiState.permissions.canDrawOverlays) {
                item {
                    PermissionRowCard(
                        title = "Enable System-Wide Floating Windows",
                        description = "Grant Overlay permission to float Calculator, Notes & Timer over other apps",
                        granted = false,
                        icon = Icons.Default.Layers,
                        testTag = "floating_overlay_perm_button",
                        onGrantClick = { PermissionHelper.openOverlaySettings(context) }
                    )
                }
            }

            item {
                Text(
                    text = "Floating Mini-Windows",
                    style = MaterialTheme.typography.titleLarge
                )
            }

            items(FloatingToolType.entries) { tool ->
                val isActiveOverlay = uiState.activeFloatingTools.contains(tool)
                val icon = when (tool) {
                    FloatingToolType.CALCULATOR -> Icons.Default.Calculate
                    FloatingToolType.NOTES -> Icons.Default.EditNote
                    FloatingToolType.TIMER -> Icons.Default.Timer
                }

                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.dp,
                            if (isActiveOverlay) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                            MaterialTheme.shapes.large
                        )
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(46.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    icon,
                                    contentDescription = tool.title,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = tool.title,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                if (isActiveOverlay) {
                                    StatusBadge(label = "ACTIVE", active = true)
                                }
                            }
                            Text(
                                text = tool.subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (isActiveOverlay) {
                            IconButton(
                                onClick = { onCloseFloatingTool(tool) },
                                modifier = Modifier.testTag("close_float_${tool.name.lowercase()}")
                            ) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Close ${tool.title}",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        } else {
                            Button(
                                onClick = { onOpenFloatingTool(tool, false) },
                                modifier = Modifier.testTag("launch_float_${tool.name.lowercase()}")
                            ) {
                                Text("Float")
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Launch Any App in Floating Mode",
                    style = MaterialTheme.typography.titleLarge
                )
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    placeholder = { Text("Search apps to open in freeform window...") },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            items(filteredApps, key = { it.packageName }) { app ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        AppDrawableIcon(
                            drawable = app.icon,
                            contentDescription = app.label,
                            modifier = Modifier.size(38.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = app.packageName,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        FilledTonalButton(
                            onClick = { onLaunchAppFloating(app.packageName, app.label) }
                        ) {
                            Icon(
                                Icons.Default.PictureInPictureAlt,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Pop Out")
                        }
                    }
                }
            }
        }
    }
}
