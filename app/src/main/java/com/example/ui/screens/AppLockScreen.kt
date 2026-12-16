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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Password
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.system.PermissionHelper
import com.example.ui.OmniUiState
import com.example.ui.components.AppDrawableIcon
import com.example.ui.components.PermissionRowCard
import com.example.ui.components.PinSetupDialog
import com.example.ui.components.StatusBadge

private enum class AppFilter { ALL, LOCKED, USER_ONLY }

@Composable
fun AppLockScreen(
    uiState: OmniUiState,
    onSetPin: (String) -> Unit,
    onToggleAppLock: (Boolean) -> Unit,
    onToggleLockedPackage: (String) -> Unit,
    onSetRelockOnScreenOff: (Boolean) -> Unit,
    onPreviewLockScreen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val prefs = uiState.preferences
    var showPinDialog by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(AppFilter.ALL) }

    val filteredApps = remember(uiState.installedApps, searchQuery, selectedFilter, prefs.lockedPackages) {
        uiState.installedApps.filter { app ->
            val matchesQuery = searchQuery.isBlank() ||
                app.label.contains(searchQuery, ignoreCase = true)
            val matchesFilter = when (selectedFilter) {
                AppFilter.ALL -> true
                AppFilter.LOCKED -> prefs.lockedPackages.contains(app.packageName)
                AppFilter.USER_ONLY -> !app.isSystemApp
            }
            matchesQuery && matchesFilter
        }
    }

    if (showPinDialog) {
        PinSetupDialog(
            hasExistingPin = prefs.pinCode.length == 4,
            onDismiss = { showPinDialog = false },
            onSavePin = onSetPin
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                            MaterialTheme.shapes.large
                        )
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
                                    text = "App Lock Guard",
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Text(
                                    text = if (prefs.pinCode.length == 4) {
                                        "${prefs.lockedPackages.size} apps protected with 4-digit PIN"
                                    } else {
                                        "Create a 4-digit PIN to start protecting apps"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = prefs.appLockEnabled,
                                onCheckedChange = { enabled ->
                                    if (enabled && prefs.pinCode.length != 4) {
                                        showPinDialog = true
                                    } else {
                                        onToggleAppLock(enabled)
                                    }
                                },
                                modifier = Modifier.testTag("applock_master_switch")
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = { showPinDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("set_pin_button")
                            ) {
                                Icon(Icons.Default.Password, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (prefs.pinCode.length == 4) "Change PIN" else "Set PIN")
                            }
                            FilledTonalButton(
                                onClick = {
                                    if (prefs.pinCode.length != 4) showPinDialog = true
                                    else onPreviewLockScreen()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("preview_lock_button")
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Test Lock")
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Re-lock apps when screen turns off",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Switch(
                                checked = prefs.relockOnScreenOff,
                                onCheckedChange = onSetRelockOnScreenOff
                            )
                        }
                    }
                }
            }

            if (!uiState.permissions.hasUsageStats) {
                item {
                    PermissionRowCard(
                        title = "Enable Usage Access",
                        description = "Required so App Lock detects when you open a locked app",
                        granted = false,
                        icon = Icons.Default.QueryStats,
                        testTag = "applock_usage_perm_button",
                        onGrantClick = { PermissionHelper.openUsageAccessSettings(context) }
                    )
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    placeholder = { Text("Search apps to lock...") },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("applock_search_input")
                )
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedFilter == AppFilter.ALL,
                        onClick = { selectedFilter = AppFilter.ALL },
                        label = { Text("All (${uiState.installedApps.size})") }
                    )
                    FilterChip(
                        selected = selectedFilter == AppFilter.LOCKED,
                        onClick = { selectedFilter = AppFilter.LOCKED },
                        label = { Text("Locked (${prefs.lockedPackages.size})") }
                    )
                    FilterChip(
                        selected = selectedFilter == AppFilter.USER_ONLY,
                        onClick = { selectedFilter = AppFilter.USER_ONLY },
                        label = { Text("Downloaded") }
                    )
                }
            }

            if (uiState.isLoadingApps) {
                item {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp)
                    ) {
                        CircularProgressIndicator()
                    }
                }
            } else if (filteredApps.isEmpty()) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Icon(
                                Icons.Default.LockOpen,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "No matching apps found",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                }
            } else {
                items(filteredApps, key = { it.packageName }) { app ->
                    val isLocked = prefs.lockedPackages.contains(app.packageName)
                    Surface(
                        onClick = { onToggleLockedPackage(app.packageName) },
                        shape = MaterialTheme.shapes.medium,
                        color = if (isLocked) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = 1.dp,
                                color = if (isLocked) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                                shape = MaterialTheme.shapes.medium
                            )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            AppDrawableIcon(
                                drawable = app.icon,
                                contentDescription = app.label,
                                modifier = Modifier.size(42.dp)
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
                            Spacer(modifier = Modifier.width(8.dp))
                            if (isLocked) {
                                StatusBadge(label = "LOCKED", active = true)
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Icon(
                                imageVector = if (isLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                                contentDescription = if (isLocked) "Locked" else "Unlocked",
                                tint = if (isLocked) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
