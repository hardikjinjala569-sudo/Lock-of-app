package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material.icons.filled.Splitscreen
import androidx.compose.material.icons.filled.ViewSidebar
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.FloatingToolType
import com.example.system.PermissionHelper
import com.example.ui.OmniUiState
import com.example.ui.components.PermissionRowCard
import com.example.ui.components.StatusBadge

@Composable
fun HubScreen(
    uiState: OmniUiState,
    onToggleAppLock: (Boolean) -> Unit,
    onToggleSidebar: (Boolean) -> Unit,
    onOpenFloatingTool: (FloatingToolType) -> Unit,
    onNavigateToTab: (String) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val prefs = uiState.preferences
    val perms = uiState.permissions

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
                HeroCommandCard(
                    appLockOn = prefs.appLockEnabled,
                    sidebarOn = prefs.sidebarEnabled,
                    floatingCount = uiState.activeFloatingTools.size,
                    splitPairsCount = prefs.splitPairs.size
                )
            }

            item {
                Text(
                    text = "Core Modules",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ModuleBentoCard(
                            title = "App Lock",
                            subtitle = if (prefs.lockedPackages.isEmpty()) "Select apps to lock"
                            else "${prefs.lockedPackages.size} apps locked",
                            icon = Icons.Default.Lock,
                            accentColor = MaterialTheme.colorScheme.primary,
                            checked = prefs.appLockEnabled,
                            onCheckedChange = onToggleAppLock,
                            onCardClick = { onNavigateToTab("applock") },
                            cardTag = "hub_applock_card",
                            switchTag = "hub_applock_switch",
                            modifier = Modifier.weight(1f)
                        )
                        ModuleBentoCard(
                            title = "Edge Sidebar",
                            subtitle = "${prefs.sidebarSide.name.lowercase().replaceFirstChar { it.uppercase() }} • ${prefs.sidebarPinnedPackages.size} pins",
                            icon = Icons.Default.ViewSidebar,
                            accentColor = MaterialTheme.colorScheme.secondary,
                            checked = prefs.sidebarEnabled,
                            onCheckedChange = onToggleSidebar,
                            onCardClick = { onNavigateToTab("sidebar") },
                            cardTag = "hub_sidebar_card",
                            switchTag = "hub_sidebar_switch",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ActionBentoCard(
                            title = "Split Screen",
                            subtitle = "${prefs.splitPairs.size} saved pairs + Dual pane",
                            badge = "Ready",
                            icon = Icons.Default.Splitscreen,
                            accentColor = MaterialTheme.colorScheme.tertiary,
                            onClick = { onNavigateToTab("split") },
                            testTag = "hub_split_card",
                            modifier = Modifier.weight(1f)
                        )
                        ActionBentoCard(
                            title = "Floating Window",
                            subtitle = if (uiState.activeFloatingTools.isEmpty()) "Calc, Notes, Timer & Apps"
                            else "${uiState.activeFloatingTools.size} active overlays",
                            badge = if (uiState.activeFloatingTools.isNotEmpty()) "Live" else "Open",
                            icon = Icons.Default.PictureInPictureAlt,
                            accentColor = MaterialTheme.colorScheme.primary,
                            onClick = { onNavigateToTab("floating") },
                            testTag = "hub_floating_card",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            item {
                Text(
                    text = "Quick Floating Launch",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FloatingToolType.entries.forEach { tool ->
                        val active = uiState.activeFloatingTools.contains(tool)
                        Surface(
                            onClick = { onOpenFloatingTool(tool) },
                            shape = MaterialTheme.shapes.medium,
                            color = if (active) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_float_${tool.name.lowercase()}")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = tool.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (active) MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (active) "Active" else "Tap to float",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "System Permissions",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    PermissionRowCard(
                        title = "Display Over Other Apps",
                        description = "Required for Edge Sidebar & system-wide Floating Windows",
                        granted = perms.canDrawOverlays,
                        icon = Icons.Default.Layers,
                        testTag = "perm_overlay_button",
                        onGrantClick = { PermissionHelper.openOverlaySettings(context) }
                    )
                    PermissionRowCard(
                        title = "Usage Access",
                        description = "Required for App Lock to detect protected apps opening",
                        granted = perms.hasUsageStats,
                        icon = Icons.Default.QueryStats,
                        testTag = "perm_usage_button",
                        onGrantClick = { PermissionHelper.openUsageAccessSettings(context) }
                    )
                    PermissionRowCard(
                        title = "Split Screen Accessibility",
                        description = "Enables one-tap native Split Screen snap for app pairs",
                        granted = perms.hasAccessibility,
                        icon = Icons.Default.AccessibilityNew,
                        testTag = "perm_accessibility_button",
                        onGrantClick = { PermissionHelper.openAccessibilitySettings(context) }
                    )
                    if (!perms.hasNotifications) {
                        PermissionRowCard(
                            title = "Service Notifications",
                            description = "Keeps background overlay & lock guard reliable",
                            granted = false,
                            icon = Icons.Default.NotificationsActive,
                            testTag = "perm_notification_button",
                            onGrantClick = onRequestNotificationPermission
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroCommandCard(
    appLockOn: Boolean,
    sidebarOn: Boolean,
    floatingCount: Int,
    splitPairsCount: Int
) {
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .height(176.dp)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                shape = MaterialTheme.shapes.extraLarge
            )
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = R.drawable.img_omnidock_hero_1797344689955),
                contentDescription = "OmniDock multitasking hero background",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color(0xEE090D16),
                                Color(0xBB0E1422),
                                Color(0x66090D16)
                            )
                        )
                    )
            )
            Column(
                verticalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusBadge(
                        label = if (appLockOn) "LOCK ACTIVE" else "LOCK OFF",
                        active = appLockOn
                    )
                    StatusBadge(
                        label = if (sidebarOn) "SIDEBAR LIVE" else "SIDEBAR OFF",
                        active = sidebarOn
                    )
                }

                Column {
                    Text(
                        text = "OmniDock Suite",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "$floatingCount floating • $splitPairsCount split pairs configured",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFCBD5E1)
                    )
                }
            }
        }
    }
}

@Composable
private fun ModuleBentoCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onCardClick: () -> Unit,
    cardTag: String,
    switchTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onCardClick,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        modifier = modifier
            .border(
                width = 1.dp,
                color = if (checked) accentColor.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                shape = MaterialTheme.shapes.large
            )
            .testTag(cardTag)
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
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = accentColor.copy(alpha = 0.18f),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = title, tint = accentColor)
                    }
                }
                Switch(
                    checked = checked,
                    onCheckedChange = onCheckedChange,
                    modifier = Modifier.testTag(switchTag)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ActionBentoCard(
    title: String,
    subtitle: String,
    badge: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        modifier = modifier
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                shape = MaterialTheme.shapes.large
            )
            .testTag(testTag)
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
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = accentColor.copy(alpha = 0.18f),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = title, tint = accentColor)
                    }
                }
                StatusBadge(label = badge, active = badge == "Live")
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
