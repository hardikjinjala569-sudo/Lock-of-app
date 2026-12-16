package com.example.data

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

private val Context.omniDataStore: DataStore<Preferences> by preferencesDataStore(name = "omnidock_prefs")

class OmniRepository(private val context: Context) {

    private object Keys {
        val PIN_CODE = stringPreferencesKey("pin_code")
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val LOCKED_PACKAGES = stringSetPreferencesKey("locked_packages")
        val RELOCK_SCREEN_OFF = booleanPreferencesKey("relock_screen_off")
        val SIDEBAR_ENABLED = booleanPreferencesKey("sidebar_enabled")
        val SIDEBAR_SIDE = stringPreferencesKey("sidebar_side")
        val SIDEBAR_VERTICAL_BIAS = floatPreferencesKey("sidebar_vertical_bias")
        val SIDEBAR_OPACITY = floatPreferencesKey("sidebar_opacity")
        val SIDEBAR_PINNED_PACKAGES = stringPreferencesKey("sidebar_pinned_packages")
        val SPLIT_PAIRS = stringPreferencesKey("split_pairs")
        val QUICK_NOTE_TEXT = stringPreferencesKey("quick_note_text")
        val DARK_THEME = stringPreferencesKey("dark_theme_mode")
    }

    val preferencesFlow: Flow<OmniPreferences> = context.omniDataStore.data.map { prefs ->
        val pinnedRaw = prefs[Keys.SIDEBAR_PINNED_PACKAGES].orEmpty()
        val pinnedList = if (pinnedRaw.isBlank()) emptyList()
        else pinnedRaw.split("|").filter { it.isNotBlank() }

        val pairsRaw = prefs[Keys.SPLIT_PAIRS].orEmpty()
        val pairs = if (pairsRaw.isBlank()) emptyList()
        else pairsRaw.split("\n").mapNotNull { line ->
            val parts = line.split("::")
            if (parts.size >= 4) {
                SplitPair(
                    id = parts[0],
                    primaryPackage = parts[1],
                    secondaryPackage = parts[2],
                    title = parts[3]
                )
            } else null
        }

        val themeMode = when (prefs[Keys.DARK_THEME]) {
            "light" -> false
            "system" -> null
            else -> true
        }

        OmniPreferences(
            pinCode = prefs[Keys.PIN_CODE].orEmpty(),
            appLockEnabled = prefs[Keys.APP_LOCK_ENABLED] ?: false,
            lockedPackages = prefs[Keys.LOCKED_PACKAGES] ?: emptySet(),
            relockOnScreenOff = prefs[Keys.RELOCK_SCREEN_OFF] ?: true,
            sidebarEnabled = prefs[Keys.SIDEBAR_ENABLED] ?: false,
            sidebarSide = if (prefs[Keys.SIDEBAR_SIDE] == SidebarSide.LEFT.name) SidebarSide.LEFT else SidebarSide.RIGHT,
            sidebarVerticalBias = prefs[Keys.SIDEBAR_VERTICAL_BIAS] ?: 0.42f,
            sidebarOpacity = prefs[Keys.SIDEBAR_OPACITY] ?: 0.85f,
            sidebarPinnedPackages = pinnedList,
            splitPairs = pairs,
            quickNoteText = prefs[Keys.QUICK_NOTE_TEXT].orEmpty(),
            darkThemeOverride = themeMode
        )
    }

    suspend fun setPinCode(pin: String) {
        context.omniDataStore.edit { it[Keys.PIN_CODE] = pin }
    }

    suspend fun setAppLockEnabled(enabled: Boolean) {
        context.omniDataStore.edit { it[Keys.APP_LOCK_ENABLED] = enabled }
    }

    suspend fun toggleLockedPackage(packageName: String) {
        context.omniDataStore.edit { prefs ->
            val current = prefs[Keys.LOCKED_PACKAGES]?.toMutableSet() ?: mutableSetOf()
            if (current.contains(packageName)) current.remove(packageName) else current.add(packageName)
            prefs[Keys.LOCKED_PACKAGES] = current
        }
    }

    suspend fun setRelockOnScreenOff(enabled: Boolean) {
        context.omniDataStore.edit { it[Keys.RELOCK_SCREEN_OFF] = enabled }
    }

    suspend fun setSidebarEnabled(enabled: Boolean) {
        context.omniDataStore.edit { it[Keys.SIDEBAR_ENABLED] = enabled }
    }

    suspend fun setSidebarSide(side: SidebarSide) {
        context.omniDataStore.edit { it[Keys.SIDEBAR_SIDE] = side.name }
    }

    suspend fun setSidebarVerticalBias(bias: Float) {
        context.omniDataStore.edit { it[Keys.SIDEBAR_VERTICAL_BIAS] = bias.coerceIn(0.15f, 0.85f) }
    }

    suspend fun setSidebarOpacity(opacity: Float) {
        context.omniDataStore.edit { it[Keys.SIDEBAR_OPACITY] = opacity.coerceIn(0.3f, 1.0f) }
    }

    suspend fun togglePinnedPackage(packageName: String) {
        context.omniDataStore.edit { prefs ->
            val current = prefs[Keys.SIDEBAR_PINNED_PACKAGES]
                ?.split("|")
                ?.filter { it.isNotBlank() }
                ?.toMutableList()
                ?: mutableListOf()
            if (current.contains(packageName)) {
                current.remove(packageName)
            } else {
                current.add(packageName)
            }
            prefs[Keys.SIDEBAR_PINNED_PACKAGES] = current.joinToString("|")
        }
    }

    suspend fun addSplitPair(pair: SplitPair) {
        context.omniDataStore.edit { prefs ->
            val existing = prefs[Keys.SPLIT_PAIRS].orEmpty()
                .split("\n")
                .filter { it.isNotBlank() }
                .toMutableList()
            val encoded = "${pair.id}::${pair.primaryPackage}::${pair.secondaryPackage}::${pair.title.replace("::", " ")}"
            existing.add(0, encoded)
            prefs[Keys.SPLIT_PAIRS] = existing.joinToString("\n")
        }
    }

    suspend fun removeSplitPair(pairId: String) {
        context.omniDataStore.edit { prefs ->
            val filtered = prefs[Keys.SPLIT_PAIRS].orEmpty()
                .split("\n")
                .filter { it.isNotBlank() && !it.startsWith("$pairId::") }
            prefs[Keys.SPLIT_PAIRS] = filtered.joinToString("\n")
        }
    }

    suspend fun saveQuickNote(text: String) {
        context.omniDataStore.edit { it[Keys.QUICK_NOTE_TEXT] = text }
    }

    suspend fun loadInstalledApps(): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val launcherIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val selfPackage = context.packageName
        val discovered = linkedMapOf<String, InstalledAppInfo>()

        val resolveInfos = buildList {
            addAll(runCatching { pm.queryIntentActivities(launcherIntent, 0) }.getOrDefault(emptyList()))
            addAll(runCatching { pm.queryIntentActivities(launcherIntent, PackageManager.MATCH_ALL) }.getOrDefault(emptyList()))
        }

        for (resolveInfo in resolveInfos) {
            val pkg = resolveInfo.activityInfo?.packageName ?: continue
            if (pkg == selfPackage || discovered.containsKey(pkg)) continue
            val appInfo = resolveInfo.activityInfo.applicationInfo
            val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            val label = resolveInfo.loadLabel(pm)?.toString()?.trim().orEmpty().ifBlank { pkg }
            val icon = runCatching { resolveInfo.loadIcon(pm) }.getOrNull()
            discovered[pkg] = InstalledAppInfo(
                packageName = pkg,
                label = label,
                icon = icon,
                isSystemApp = isSystem
            )
        }

        val installedPackages = runCatching { pm.getInstalledApplications(0) }.getOrDefault(emptyList())
        for (appInfo in installedPackages) {
            val pkg = appInfo.packageName
            if (pkg == selfPackage || discovered.containsKey(pkg)) continue
            if (pm.getLaunchIntentForPackage(pkg) != null) {
                val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                val label = runCatching { pm.getApplicationLabel(appInfo).toString().trim() }
                    .getOrDefault(pkg)
                    .ifBlank { pkg }
                val icon = runCatching { pm.getApplicationIcon(appInfo) }.getOrNull()
                discovered[pkg] = InstalledAppInfo(
                    packageName = pkg,
                    label = label,
                    icon = icon,
                    isSystemApp = isSystem
                )
            }
        }

        discovered.values
            .sortedWith(compareBy<InstalledAppInfo> { it.isSystemApp }.thenBy { it.label.lowercase() })
    }
}
