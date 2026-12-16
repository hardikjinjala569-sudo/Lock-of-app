package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.Splitscreen
import androidx.compose.material.icons.filled.ViewSidebar
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PictureInPictureAlt
import androidx.compose.material.icons.outlined.Splitscreen
import androidx.compose.material.icons.outlined.ViewSidebar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.system.PermissionHelper
import com.example.ui.OmniViewModel
import com.example.ui.components.InAppFloatingWindowPreview
import com.example.ui.screens.AppLockScreen
import com.example.ui.screens.FloatingWindowScreen
import com.example.ui.screens.HubScreen
import com.example.ui.screens.SidebarScreen
import com.example.ui.screens.SplitScreen
import com.example.ui.theme.OmniDockTheme

private const val ROUTE_HUB = "hub"
private const val ROUTE_APPLOCK = "applock"
private const val ROUTE_SIDEBAR = "sidebar"
private const val ROUTE_SPLIT = "split"
private const val ROUTE_FLOATING = "floating"

private data class NavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val omniTabs = listOf(
    NavTab(ROUTE_HUB, "Hub", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
    NavTab(ROUTE_APPLOCK, "Lock", Icons.Filled.Lock, Icons.Outlined.Lock),
    NavTab(ROUTE_SIDEBAR, "Sidebar", Icons.Filled.ViewSidebar, Icons.Outlined.ViewSidebar),
    NavTab(ROUTE_SPLIT, "Split", Icons.Filled.Splitscreen, Icons.Outlined.Splitscreen),
    NavTab(ROUTE_FLOATING, "Float", Icons.Filled.PictureInPictureAlt, Icons.Outlined.PictureInPictureAlt)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            OmniDockApp()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OmniDockApp(viewModel: OmniViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshPermissions()
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshPermissions()
        viewModel.refreshApps()
    }

    LaunchedEffect(uiState.statusBanner) {
        val message = uiState.statusBanner
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearBanner()
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val activeTab = omniTabs.firstOrNull { tab ->
        currentDestination?.hierarchy?.any { it.route == tab.route } == true
    } ?: omniTabs.first()

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val useDark = uiState.preferences.darkThemeOverride ?: true

    OmniDockTheme(darkTheme = useDark) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 600.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    TopAppBar(
                        title = {
                            Text(
                                text = when (activeTab.route) {
                                    ROUTE_HUB -> "OmniDock"
                                    ROUTE_APPLOCK -> "App Lock Vault"
                                    ROUTE_SIDEBAR -> "Edge Sidebar"
                                    ROUTE_SPLIT -> "Split Screen"
                                    ROUTE_FLOATING -> "Floating Window"
                                    else -> "OmniDock"
                                },
                                style = MaterialTheme.typography.titleLarge
                            )
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background
                        )
                    )
                },
                bottomBar = {
                    if (!useNavRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            omniTabs.forEach { tab ->
                                val selected = activeTab.route == tab.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    modifier = Modifier.testTag("nav_tab_${tab.route}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useNavRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            omniTabs.forEach { tab ->
                                val selected = activeTab.route == tab.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    modifier = Modifier.testTag("rail_tab_${tab.route}")
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        NavHost(
                            navController = navController,
                            startDestination = ROUTE_HUB
                        ) {
                            composable(ROUTE_HUB) {
                                HubScreen(
                                    uiState = uiState,
                                    onToggleAppLock = viewModel::toggleAppLock,
                                    onToggleSidebar = viewModel::toggleSidebar,
                                    onOpenFloatingTool = { tool -> viewModel.openFloatingTool(tool) },
                                    onNavigateToTab = { route -> navigateToTab(route) },
                                    onRequestNotificationPermission = {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                    }
                                )
                            }
                            composable(ROUTE_APPLOCK) {
                                AppLockScreen(
                                    uiState = uiState,
                                    onSetPin = viewModel::setPinCode,
                                    onToggleAppLock = viewModel::toggleAppLock,
                                    onToggleLockedPackage = viewModel::toggleLockedPackage,
                                    onSetRelockOnScreenOff = viewModel::setRelockOnScreenOff,
                                    onPreviewLockScreen = viewModel::launchLockPreview
                                )
                            }
                            composable(ROUTE_SIDEBAR) {
                                SidebarScreen(
                                    uiState = uiState,
                                    onToggleSidebar = viewModel::toggleSidebar,
                                    onSetSide = viewModel::setSidebarSide,
                                    onSetVerticalBias = viewModel::setSidebarVerticalBias,
                                    onSetOpacity = viewModel::setSidebarOpacity,
                                    onTogglePinnedPackage = viewModel::togglePinnedPackage
                                )
                            }
                            composable(ROUTE_SPLIT) {
                                SplitScreen(
                                    uiState = uiState,
                                    onAddSplitPair = viewModel::addSplitPair,
                                    onRemoveSplitPair = viewModel::removeSplitPair,
                                    onLaunchSplitPair = viewModel::launchSplitPair,
                                    onSaveQuickNote = viewModel::saveQuickNote
                                )
                            }
                            composable(ROUTE_FLOATING) {
                                FloatingWindowScreen(
                                    uiState = uiState,
                                    onOpenFloatingTool = viewModel::openFloatingTool,
                                    onCloseFloatingTool = viewModel::closeFloatingTool,
                                    onLaunchAppFloating = viewModel::launchAppFloating
                                )
                            }
                        }

                        uiState.inAppFloatingTool?.let { activePreviewTool ->
                            InAppFloatingWindowPreview(
                                toolType = activePreviewTool,
                                hasOverlayPermission = uiState.permissions.canDrawOverlays,
                                savedNote = uiState.preferences.quickNoteText,
                                onSaveNote = viewModel::saveQuickNote,
                                onPromoteToSystemOverlay = { PermissionHelper.openOverlaySettings(context) },
                                onClose = viewModel::closeInAppFloatingTool
                            )
                        }
                    }
                }
            }
        }
    }
}
