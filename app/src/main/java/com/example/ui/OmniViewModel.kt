package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.FloatingToolType
import com.example.data.InstalledAppInfo
import com.example.data.OmniPreferences
import com.example.data.OmniRepository
import com.example.data.PermissionStatus
import com.example.data.SidebarSide
import com.example.data.SplitPair
import com.example.system.AppLaunchHelper
import com.example.system.LaunchResult
import com.example.system.LockScreenActivity
import com.example.system.OmniOverlayService
import com.example.system.PermissionHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

data class OmniUiState(
    val preferences: OmniPreferences = OmniPreferences(),
    val installedApps: List<InstalledAppInfo> = emptyList(),
    val isLoadingApps: Boolean = true,
    val permissions: PermissionStatus = PermissionStatus(),
    val activeFloatingTools: Set<FloatingToolType> = emptySet(),
    val isServiceRunning: Boolean = false,
    val inAppFloatingTool: FloatingToolType? = null,
    val statusBanner: String? = null
)

class OmniViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = OmniRepository(application.applicationContext)
    private val appContext = application.applicationContext

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    private val _isLoadingApps = MutableStateFlow(true)
    private val _permissions = MutableStateFlow(PermissionHelper.getStatus(appContext))
    private val _inAppFloatingTool = MutableStateFlow<FloatingToolType?>(null)
    private val _statusBanner = MutableStateFlow<String?>(null)

    private val localControlsFlow = combine(
        _installedApps,
        _isLoadingApps,
        _permissions,
        _inAppFloatingTool,
        _statusBanner
    ) { apps, loading, perms, inAppTool, banner ->
        LocalUiBundle(apps, loading, perms, inAppTool, banner)
    }

    val uiState: StateFlow<OmniUiState> = combine(
        repository.preferencesFlow,
        localControlsFlow,
        OmniOverlayService.activeFloatingTools,
        OmniOverlayService.isServiceRunning
    ) { prefs, local, activeTools, serviceRunning ->
        OmniUiState(
            preferences = prefs,
            installedApps = local.apps,
            isLoadingApps = local.loading,
            permissions = local.perms,
            activeFloatingTools = activeTools,
            isServiceRunning = serviceRunning,
            inAppFloatingTool = local.inAppTool,
            statusBanner = local.banner
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = OmniUiState()
    )

    init {
        refreshApps()
        refreshPermissions()
    }

    fun refreshPermissions() {
        _permissions.value = PermissionHelper.getStatus(appContext)
    }

    fun refreshApps() {
        viewModelScope.launch {
            _isLoadingApps.value = true
            _installedApps.value = repository.loadInstalledApps()
            _isLoadingApps.value = false
        }
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun setPinCode(pin: String) {
        viewModelScope.launch {
            repository.setPinCode(pin)
            _statusBanner.value = "4-digit Vault PIN saved"
        }
    }

    fun toggleAppLock(enabled: Boolean) {
        viewModelScope.launch {
            val prefs = uiState.value.preferences
            if (enabled && prefs.pinCode.length != 4) {
                _statusBanner.value = "Set a 4-digit PIN first to enable App Lock"
                return@launch
            }
            repository.setAppLockEnabled(enabled)
            if (enabled) {
                OmniOverlayService.clearUnlockedSession()
                OmniOverlayService.startOrSync(appContext)
                if (!PermissionHelper.hasUsageStatsPermission(appContext)) {
                    _statusBanner.value = "Grant Usage Access so OmniDock detects locked apps"
                } else {
                    _statusBanner.value = "App Lock Guard enabled"
                }
            } else {
                _statusBanner.value = "App Lock Guard paused"
            }
        }
    }

    fun toggleLockedPackage(packageName: String) {
        viewModelScope.launch {
            repository.toggleLockedPackage(packageName)
        }
    }

    fun setRelockOnScreenOff(enabled: Boolean) {
        viewModelScope.launch {
            repository.setRelockOnScreenOff(enabled)
        }
    }

    fun launchLockPreview() {
        appContext.startActivity(
            LockScreenActivity.createIntent(
                context = appContext,
                targetPackage = appContext.packageName,
                isTestMode = true
            )
        )
    }

    fun toggleSidebar(enabled: Boolean) {
        viewModelScope.launch {
            if (enabled && !PermissionHelper.canDrawOverlays(appContext)) {
                _statusBanner.value = "Allow 'Display over other apps' to show the Edge Sidebar"
                PermissionHelper.openOverlaySettings(appContext)
                return@launch
            }
            repository.setSidebarEnabled(enabled)
            if (enabled) {
                OmniOverlayService.startOrSync(appContext)
                _statusBanner.value = "Edge Sidebar is live on screen"
            } else {
                _statusBanner.value = "Edge Sidebar hidden"
            }
        }
    }

    fun setSidebarSide(side: SidebarSide) {
        viewModelScope.launch { repository.setSidebarSide(side) }
    }

    fun setSidebarVerticalBias(bias: Float) {
        viewModelScope.launch { repository.setSidebarVerticalBias(bias) }
    }

    fun setSidebarOpacity(opacity: Float) {
        viewModelScope.launch { repository.setSidebarOpacity(opacity) }
    }

    fun togglePinnedPackage(packageName: String) {
        viewModelScope.launch { repository.togglePinnedPackage(packageName) }
    }

    fun addSplitPair(primary: InstalledAppInfo, secondary: InstalledAppInfo) {
        viewModelScope.launch {
            val pair = SplitPair(
                id = UUID.randomUUID().toString().take(8),
                primaryPackage = primary.packageName,
                secondaryPackage = secondary.packageName,
                title = "${primary.label} + ${secondary.label}"
            )
            repository.addSplitPair(pair)
            _statusBanner.value = "Saved split pair: ${pair.title}"
        }
    }

    fun removeSplitPair(pairId: String) {
        viewModelScope.launch { repository.removeSplitPair(pairId) }
    }

    fun launchSplitPair(pair: SplitPair) {
        AppLaunchHelper.launchSplitScreenPair(
            context = appContext,
            primaryPackage = pair.primaryPackage,
            secondaryPackage = pair.secondaryPackage
        ) { result ->
            _statusBanner.value = when (result) {
                LaunchResult.SPLIT_TRIGGERED -> "Launched ${pair.title} in Split Screen"
                LaunchResult.SPLIT_FALLBACK_ADJACENT ->
                    "Opened adjacent apps. Enable Split Accessibility for auto-snap."
                else -> "Could not launch one of the selected apps"
            }
        }
    }

    fun launchAppNormal(packageName: String) {
        AppLaunchHelper.launchAppNormal(appContext, packageName)
    }

    fun launchAppFloating(packageName: String, label: String) {
        val result = AppLaunchHelper.launchAppFloating(appContext, packageName)
        _statusBanner.value = when (result) {
            LaunchResult.LAUNCHED_FREEFORM -> "Opened $label in Freeform Floating mode"
            LaunchResult.LAUNCHED_ADJACENT -> "Opened $label in multi-window mode"
            LaunchResult.LAUNCHED_NORMAL -> "Opened $label"
            else -> "Unable to open $label"
        }
    }

    fun openFloatingTool(tool: FloatingToolType, forceInApp: Boolean = false) {
        if (!forceInApp && PermissionHelper.canDrawOverlays(appContext)) {
            OmniOverlayService.openFloatingTool(appContext, tool)
            _statusBanner.value = "${tool.title} floating overlay launched"
        } else {
            _inAppFloatingTool.value = tool
            if (!forceInApp) {
                _statusBanner.value = "Opened in-app preview. Grant Overlay permission for system-wide float."
            }
        }
    }

    fun closeFloatingTool(tool: FloatingToolType) {
        OmniOverlayService.closeFloatingTool(appContext, tool)
        if (_inAppFloatingTool.value == tool) {
            _inAppFloatingTool.value = null
        }
    }

    fun closeInAppFloatingTool() {
        _inAppFloatingTool.value = null
    }

    fun saveQuickNote(text: String) {
        viewModelScope.launch {
            repository.saveQuickNote(text)
            _statusBanner.value = "Quick note saved"
        }
    }

    private data class LocalUiBundle(
        val apps: List<InstalledAppInfo>,
        val loading: Boolean,
        val perms: PermissionStatus,
        val inAppTool: FloatingToolType?,
        val banner: String?
    )
}
