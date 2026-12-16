package com.example.data

import android.graphics.drawable.Drawable

enum class SidebarSide {
    LEFT, RIGHT
}

enum class FloatingToolType(val title: String, val subtitle: String) {
    CALCULATOR("Calculator", "Quick math anywhere"),
    NOTES("Quick Notes", "Scratchpad synced locally"),
    TIMER("Focus Timer", "Live stopwatch & countdown")
}

data class InstalledAppInfo(
    val packageName: String,
    val label: String,
    val icon: Drawable? = null,
    val isSystemApp: Boolean = false
)

data class SplitPair(
    val id: String,
    val primaryPackage: String,
    val secondaryPackage: String,
    val title: String
)

data class PermissionStatus(
    val canDrawOverlays: Boolean = false,
    val hasUsageStats: Boolean = false,
    val hasAccessibility: Boolean = false,
    val hasNotifications: Boolean = true
)

data class OmniPreferences(
    val pinCode: String = "",
    val appLockEnabled: Boolean = false,
    val lockedPackages: Set<String> = emptySet(),
    val relockOnScreenOff: Boolean = true,
    val sidebarEnabled: Boolean = false,
    val sidebarSide: SidebarSide = SidebarSide.RIGHT,
    val sidebarVerticalBias: Float = 0.42f,
    val sidebarOpacity: Float = 0.85f,
    val sidebarPinnedPackages: List<String> = emptyList(),
    val splitPairs: List<SplitPair> = emptyList(),
    val quickNoteText: String = "",
    val darkThemeOverride: Boolean? = true
)
