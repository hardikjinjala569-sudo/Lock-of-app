package com.example.system

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.FloatingToolType
import com.example.data.InstalledAppInfo
import com.example.data.OmniPreferences
import com.example.data.OmniRepository
import com.example.data.SidebarSide
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class OmniOverlayService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var repository: OmniRepository
    private lateinit var windowManager: WindowManager

    private var currentPrefs = OmniPreferences()
    private var cachedInstalledApps: List<InstalledAppInfo> = emptyList()
    private var sidebarHandleView: View? = null
    private var sidebarPanelView: View? = null
    private val floatingViews = mutableMapOf<FloatingToolType, View>()

    private var appLockMonitorJob: Job? = null
    private var lastForegroundPkg: String? = null

    private val screenOffReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_SCREEN_OFF && currentPrefs.relockOnScreenOff) {
                unlockedSessionPackages.clear()
                lastForegroundPkg = null
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        repository = OmniRepository(applicationContext)
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        createNotificationChannel()
        startForegroundCompat()
        _isServiceRunning.value = true

        registerReceiver(screenOffReceiver, IntentFilter(Intent.ACTION_SCREEN_OFF))

        serviceScope.launch {
            cachedInstalledApps = repository.loadInstalledApps()
        }

        serviceScope.launch {
            repository.preferencesFlow.collect { prefs ->
                currentPrefs = prefs
                syncSidebarOverlay(prefs)
                syncAppLockMonitor(prefs)
                stopIfIdle(prefs)
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_OPEN_FLOATING_TOOL -> {
                val toolName = intent.getStringExtra(EXTRA_TOOL_TYPE)
                val tool = FloatingToolType.entries.firstOrNull { it.name == toolName }
                if (tool != null && PermissionHelper.canDrawOverlays(this)) {
                    openFloatingWindow(tool)
                }
            }
            ACTION_CLOSE_FLOATING_TOOL -> {
                val toolName = intent.getStringExtra(EXTRA_TOOL_TYPE)
                val tool = FloatingToolType.entries.firstOrNull { it.name == toolName }
                if (tool != null) {
                    closeFloatingWindow(tool)
                }
            }
            ACTION_STOP_ALL -> {
                closeAllOverlays()
                stopSelf()
            }
        }
        return START_STICKY
    }

    private fun startForegroundCompat() {
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun buildNotification(): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            100,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this,
            101,
            Intent(this, OmniOverlayService::class.java).apply { action = ACTION_STOP_ALL },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("OmniDock Active")
            .setContentText("Edge sidebar, floating windows & app lock guard ready")
            .setOngoing(true)
            .setContentIntent(openIntent)
            .addAction(0, "Stop Overlays", stopIntent)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "OmniDock Multitasking Service",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Keeps OmniDock sidebar, floating tools, and app lock active"
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm?.createNotificationChannel(channel)
        }
    }

    private fun syncSidebarOverlay(prefs: OmniPreferences) {
        removeSidebarHandle()
        if (!prefs.sidebarEnabled || !PermissionHelper.canDrawOverlays(this)) {
            removeSidebarPanel()
            return
        }

        val screenHeight = resources.displayMetrics.heightPixels
        val yPos = (screenHeight * prefs.sidebarVerticalBias).toInt()
        val gravity = if (prefs.sidebarSide == SidebarSide.RIGHT) {
            Gravity.TOP or Gravity.END
        } else {
            Gravity.TOP or Gravity.START
        }

        val handleParams = FloatingOverlayBuilder.createOverlayParams(
            width = WindowManager.LayoutParams.WRAP_CONTENT,
            height = WindowManager.LayoutParams.WRAP_CONTENT,
            gravity = gravity,
            x = 0,
            y = yPos,
            focusable = false
        )

        val handleView = FloatingOverlayBuilder.buildSidebarHandle(
            context = this,
            prefs = prefs,
            onTap = { toggleSidebarPanel(prefs) },
            onDragY = { newY ->
                handleParams.y = newY.coerceIn(80, screenHeight - 240)
                sidebarHandleView?.let { view ->
                    runCatching { windowManager.updateViewLayout(view, handleParams) }
                }
            }
        )
        runCatching {
            windowManager.addView(handleView, handleParams)
            sidebarHandleView = handleView
        }
    }

    private fun toggleSidebarPanel(prefs: OmniPreferences) {
        if (sidebarPanelView != null) {
            removeSidebarPanel()
            return
        }
        serviceScope.launch {
            val apps = cachedInstalledApps.ifEmpty {
                repository.loadInstalledApps().also { cachedInstalledApps = it }
            }
            if (sidebarPanelView != null) return@launch

            val density = resources.displayMetrics.density
            val gravity = if (prefs.sidebarSide == SidebarSide.RIGHT) {
                Gravity.CENTER_VERTICAL or Gravity.END
            } else {
                Gravity.CENTER_VERTICAL or Gravity.START
            }
            val panelParams = FloatingOverlayBuilder.createOverlayParams(
                width = (244 * density).toInt(),
                height = WindowManager.LayoutParams.WRAP_CONTENT,
                gravity = gravity,
                x = (20 * density).toInt(),
                y = 0,
                focusable = false
            )

            val panel = FloatingOverlayBuilder.buildSidebarPanel(
                context = this@OmniOverlayService,
                prefs = prefs,
                installedApps = apps,
                windowManager = windowManager,
                panelParams = panelParams,
                onClose = { removeSidebarPanel() },
                onLaunchAppNormal = { pkg -> AppLaunchHelper.launchAppNormal(this@OmniOverlayService, pkg) },
                onLaunchAppFloating = { pkg -> AppLaunchHelper.launchAppFloating(this@OmniOverlayService, pkg) },
                onOpenTool = { tool -> openFloatingWindow(tool) },
                onTriggerSplit = {
                    val triggered = OmniAccessibilityService.instance?.triggerSplitScreen() ?: false
                    if (!triggered) {
                        val intent = Intent(this@OmniOverlayService, MainActivity::class.java).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        startActivity(intent)
                    }
                },
                onOpenHub = {
                    startActivity(Intent(this@OmniOverlayService, MainActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    })
                }
            )

            runCatching {
                windowManager.addView(panel, panelParams)
                sidebarPanelView = panel
            }
        }
    }

    private fun openFloatingWindow(tool: FloatingToolType) {
        if (floatingViews.containsKey(tool)) {
            closeFloatingWindow(tool)
        }
        val density = resources.displayMetrics.density
        val offsetIndex = floatingViews.size
        val params = FloatingOverlayBuilder.createOverlayParams(
            width = (264 * density).toInt(),
            height = WindowManager.LayoutParams.WRAP_CONTENT,
            gravity = Gravity.TOP or Gravity.START,
            x = (36 * density).toInt() + offsetIndex * 32,
            y = (140 * density).toInt() + offsetIndex * 40,
            focusable = false
        )

        val view = FloatingOverlayBuilder.buildFloatingWindowContainer(
            context = this,
            toolType = tool,
            windowManager = windowManager,
            windowParams = params,
            scope = serviceScope,
            initialNote = currentPrefs.quickNoteText,
            onSaveNote = { text ->
                serviceScope.launch { repository.saveQuickNote(text) }
            },
            onClose = { closeFloatingWindow(tool) }
        )

        runCatching {
            windowManager.addView(view, params)
            floatingViews[tool] = view
            _activeFloatingTools.value = floatingViews.keys.toSet()
        }
    }

    private fun closeFloatingWindow(tool: FloatingToolType) {
        floatingViews.remove(tool)?.let { view ->
            runCatching { windowManager.removeView(view) }
        }
        _activeFloatingTools.value = floatingViews.keys.toSet()
        stopIfIdle(currentPrefs)
    }

    private fun removeSidebarHandle() {
        sidebarHandleView?.let { runCatching { windowManager.removeView(it) } }
        sidebarHandleView = null
    }

    private fun removeSidebarPanel() {
        sidebarPanelView?.let { runCatching { windowManager.removeView(it) } }
        sidebarPanelView = null
    }

    private fun closeAllOverlays() {
        removeSidebarHandle()
        removeSidebarPanel()
        floatingViews.values.forEach { runCatching { windowManager.removeView(it) } }
        floatingViews.clear()
        _activeFloatingTools.value = emptySet()
    }

    private fun syncAppLockMonitor(prefs: OmniPreferences) {
        appLockMonitorJob?.cancel()
        if (!prefs.appLockEnabled ||
            prefs.pinCode.length != 4 ||
            prefs.lockedPackages.isEmpty() ||
            !PermissionHelper.hasUsageStatsPermission(this)
        ) {
            return
        }

        appLockMonitorJob = serviceScope.launch(Dispatchers.Default) {
            val usageStatsManager = getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
                ?: return@launch
            while (true) {
                val now = System.currentTimeMillis()
                val events = runCatching {
                    usageStatsManager.queryEvents(now - 3000L, now)
                }.getOrNull()

                var detectedPkg: String? = null
                if (events != null) {
                    val event = UsageEvents.Event()
                    while (events.hasNextEvent()) {
                        events.getNextEvent(event)
                        val isForeground = event.eventType == UsageEvents.Event.ACTIVITY_RESUMED ||
                            @Suppress("DEPRECATION")
                            (event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND)
                        if (isForeground && !event.packageName.isNullOrBlank()) {
                            detectedPkg = event.packageName
                        }
                    }
                }

                if (detectedPkg != null && detectedPkg != packageName) {
                    if (detectedPkg != lastForegroundPkg) {
                        lastForegroundPkg = detectedPkg
                        if (currentPrefs.lockedPackages.contains(detectedPkg) &&
                            !unlockedSessionPackages.contains(detectedPkg)
                        ) {
                            launch(Dispatchers.Main) {
                                startActivity(LockScreenActivity.createIntent(this@OmniOverlayService, detectedPkg))
                            }
                        }
                    }
                }
                delay(450L)
            }
        }
    }

    private fun stopIfIdle(prefs: OmniPreferences) {
        if (!prefs.sidebarEnabled && !prefs.appLockEnabled && floatingViews.isEmpty()) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(screenOffReceiver) }
        appLockMonitorJob?.cancel()
        closeAllOverlays()
        serviceScope.cancel()
        _isServiceRunning.value = false
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val CHANNEL_ID = "omnidock_service_channel"
        private const val NOTIFICATION_ID = 7001

        const val ACTION_SYNC_CONFIG = "com.example.action.SYNC_CONFIG"
        const val ACTION_OPEN_FLOATING_TOOL = "com.example.action.OPEN_FLOATING_TOOL"
        const val ACTION_CLOSE_FLOATING_TOOL = "com.example.action.CLOSE_FLOATING_TOOL"
        const val ACTION_STOP_ALL = "com.example.action.STOP_ALL"
        const val EXTRA_TOOL_TYPE = "extra_tool_type"

        private val unlockedSessionPackages = mutableSetOf<String>()
        private val _activeFloatingTools = MutableStateFlow<Set<FloatingToolType>>(emptySet())
        val activeFloatingTools: StateFlow<Set<FloatingToolType>> = _activeFloatingTools.asStateFlow()

        private val _isServiceRunning = MutableStateFlow(false)
        val isServiceRunning: StateFlow<Boolean> = _isServiceRunning.asStateFlow()

        fun markPackageUnlocked(packageName: String) {
            unlockedSessionPackages.add(packageName)
        }

        fun clearUnlockedSession() {
            unlockedSessionPackages.clear()
        }

        fun startOrSync(context: Context) {
            val intent = Intent(context, OmniOverlayService::class.java).apply {
                action = ACTION_SYNC_CONFIG
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun openFloatingTool(context: Context, tool: FloatingToolType) {
            val intent = Intent(context, OmniOverlayService::class.java).apply {
                action = ACTION_OPEN_FLOATING_TOOL
                putExtra(EXTRA_TOOL_TYPE, tool.name)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun closeFloatingTool(context: Context, tool: FloatingToolType) {
            val intent = Intent(context, OmniOverlayService::class.java).apply {
                action = ACTION_CLOSE_FLOATING_TOOL
                putExtra(EXTRA_TOOL_TYPE, tool.name)
            }
            context.startService(intent)
        }
    }
}
