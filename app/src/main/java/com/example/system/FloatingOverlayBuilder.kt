package com.example.system

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.text.TextUtils
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.example.data.FloatingToolType
import com.example.data.InstalledAppInfo
import com.example.data.OmniPreferences
import com.example.data.SidebarSide
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs

object FloatingOverlayBuilder {

    private fun dp(context: Context, value: Int): Int =
        (value * context.resources.displayMetrics.density).toInt()

    private fun cardBackground(
        fillColor: Int = Color.parseColor("#F00E1422"),
        strokeColor: Int = Color.parseColor("#6622D3EE"),
        cornerDp: Int = 20,
        context: Context
    ): GradientDrawable = GradientDrawable().apply {
        setColor(fillColor)
        cornerRadius = dp(context, cornerDp).toFloat()
        setStroke(dp(context, 1), strokeColor)
    }

    fun createOverlayParams(
        width: Int,
        height: Int,
        gravity: Int = Gravity.TOP or Gravity.START,
        x: Int = 40,
        y: Int = 180,
        focusable: Boolean = false
    ): WindowManager.LayoutParams {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }
        val flags = if (focusable) {
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
        } else {
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
        }
        return WindowManager.LayoutParams(
            width,
            height,
            type,
            flags,
            android.graphics.PixelFormat.TRANSLUCENT
        ).apply {
            this.gravity = gravity
            this.x = x
            this.y = y
        }
    }

    fun buildSidebarHandle(
        context: Context,
        prefs: OmniPreferences,
        onTap: () -> Unit,
        onDragY: (Int) -> Unit
    ): View {
        val pill = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            alpha = prefs.sidebarOpacity.coerceIn(0.35f, 1f)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#CC111B2E"))
                val r = dp(context, 12).toFloat()
                cornerRadii = if (prefs.sidebarSide == SidebarSide.RIGHT) {
                    floatArrayOf(r, r, 0f, 0f, 0f, 0f, r, r)
                } else {
                    floatArrayOf(0f, 0f, r, r, r, r, 0f, 0f)
                }
                setStroke(dp(context, 1), Color.parseColor("#AA22D3EE"))
            }
            setPadding(dp(context, 5), dp(context, 14), dp(context, 5), dp(context, 14))
        }

        val bar = View(context).apply {
            layoutParams = LinearLayout.LayoutParams(dp(context, 4), dp(context, 48))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#22D3EE"))
                cornerRadius = dp(context, 4).toFloat()
            }
        }
        pill.addView(bar)

        var downY = 0f
        var startY = 0
        var moved = false
        pill.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    downY = event.rawY
                    startY = (pill.layoutParams as? WindowManager.LayoutParams)?.y ?: 0
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val delta = (event.rawY - downY).toInt()
                    if (abs(delta) > dp(context, 6)) moved = true
                    if (moved) onDragY(startY + delta)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) onTap()
                    true
                }
                else -> false
            }
        }
        return pill
    }

    fun buildSidebarPanel(
        context: Context,
        prefs: OmniPreferences,
        installedApps: List<InstalledAppInfo>,
        windowManager: WindowManager,
        panelParams: WindowManager.LayoutParams,
        onClose: () -> Unit,
        onLaunchAppNormal: (String) -> Unit,
        onLaunchAppFloating: (String) -> Unit,
        onOpenTool: (FloatingToolType) -> Unit,
        onTriggerSplit: () -> Unit,
        onOpenHub: () -> Unit
    ): View {
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = cardBackground(
                fillColor = Color.parseColor("#F50A0F1C"),
                strokeColor = Color.parseColor("#8822D3EE"),
                cornerDp = 22,
                context = context
            )
            setPadding(dp(context, 12), dp(context, 12), dp(context, 12), dp(context, 12))
        }

        // Header
        val header = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, dp(context, 8))
        }
        val title = TextView(context).apply {
            text = "OmniDock"
            setTextColor(Color.parseColor("#22D3EE"))
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val closeBtn = TextView(context).apply {
            text = "✕"
            setTextColor(Color.parseColor("#94A3B8"))
            textSize = 15f
            setPadding(dp(context, 8), dp(context, 4), dp(context, 4), dp(context, 4))
            setOnClickListener { onClose() }
        }
        header.addView(title)
        header.addView(closeBtn)
        root.addView(header)

        // Compact Floating Tools Row
        val toolsLabel = TextView(context).apply {
            text = "FLOATING TOOLS"
            setTextColor(Color.parseColor("#94A3B8"))
            textSize = 10f
            setPadding(0, dp(context, 2), 0, dp(context, 5))
        }
        root.addView(toolsLabel)

        val toolsRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(context, 8) }
        }
        val toolButtons = listOf(
            "Calc" to { onOpenTool(FloatingToolType.CALCULATOR); onClose() },
            "Notes" to { onOpenTool(FloatingToolType.NOTES); onClose() },
            "Timer" to { onOpenTool(FloatingToolType.TIMER); onClose() },
            "Split" to { onTriggerSplit(); onClose() }
        )
        toolButtons.forEachIndexed { idx, (label, action) ->
            val btn = TextView(context).apply {
                text = label
                setTextColor(Color.WHITE)
                textSize = 11f
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                background = cardBackground(
                    fillColor = Color.parseColor("#182235"),
                    strokeColor = Color.parseColor("#44818CF8"),
                    cornerDp = 10,
                    context = context
                )
                setPadding(dp(context, 4), dp(context, 7), dp(context, 4), dp(context, 7))
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f
                ).apply {
                    if (idx < toolButtons.lastIndex) marginEnd = dp(context, 4)
                }
                setOnClickListener { action() }
            }
            toolsRow.addView(btn)
        }
        root.addView(toolsRow)

        val pinnedSet = prefs.sidebarPinnedPackages.toSet()
        val orderedApps = buildList {
            val byPkg = installedApps.associateBy { it.packageName }
            prefs.sidebarPinnedPackages.mapNotNullTo(this) { byPkg[it] }
            installedApps.filterTo(this) { !pinnedSet.contains(it.packageName) }
        }

        val appsLabel = TextView(context).apply {
            text = "ALL APPS (${orderedApps.size})"
            setTextColor(Color.parseColor("#94A3B8"))
            textSize = 10f
            setPadding(0, dp(context, 2), 0, dp(context, 6))
        }
        root.addView(appsLabel)

        val searchBox = EditText(context).apply {
            hint = "Search apps..."
            setHintTextColor(Color.parseColor("#64748B"))
            setTextColor(Color.WHITE)
            textSize = 12f
            isSingleLine = true
            background = cardBackground(
                fillColor = Color.parseColor("#111827"),
                strokeColor = Color.parseColor("#334155"),
                cornerDp = 10,
                context = context
            )
            setPadding(dp(context, 10), dp(context, 6), dp(context, 10), dp(context, 6))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(context, 6) }
        }
        searchBox.setOnTouchListener { _, _ ->
            if ((panelParams.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE) != 0) {
                panelParams.flags = panelParams.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE.inv()
                runCatching { windowManager.updateViewLayout(root, panelParams) }
            }
            false
        }
        root.addView(searchBox)

        val scroll = ScrollView(context).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(context, 260)
            )
        }
        val appsList = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }

        fun renderApps(query: String) {
            appsList.removeAllViews()
            val filtered = if (query.isBlank()) orderedApps
            else orderedApps.filter {
                it.label.contains(query, ignoreCase = true) ||
                    it.packageName.contains(query, ignoreCase = true)
            }
            if (filtered.isEmpty()) {
                val emptyHint = TextView(context).apply {
                    text = "No apps found"
                    setTextColor(Color.parseColor("#64748B"))
                    textSize = 11f
                    setPadding(0, dp(context, 8), 0, dp(context, 8))
                }
                appsList.addView(emptyHint)
                return
            }
            filtered.forEach { app ->
                val isPinned = pinnedSet.contains(app.packageName)
                val row = LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    background = cardBackground(
                        fillColor = Color.parseColor(if (isPinned) "#162033" else "#111827"),
                        strokeColor = Color.parseColor(if (isPinned) "#5522D3EE" else "#334155"),
                        cornerDp = 12,
                        context = context
                    )
                    setPadding(dp(context, 8), dp(context, 6), dp(context, 8), dp(context, 6))
                    val lp = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    )
                    lp.bottomMargin = dp(context, 6)
                    layoutParams = lp
                }

                if (app.icon != null) {
                    val iv = ImageView(context).apply {
                        setImageDrawable(app.icon)
                        layoutParams = LinearLayout.LayoutParams(dp(context, 24), dp(context, 24)).apply {
                            marginEnd = dp(context, 8)
                        }
                    }
                    row.addView(iv)
                }

                val tv = TextView(context).apply {
                    text = if (isPinned) "★ ${app.label}" else app.label
                    setTextColor(Color.WHITE)
                    textSize = 12f
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                    setOnClickListener {
                        onLaunchAppNormal(app.packageName)
                        onClose()
                    }
                }
                row.addView(tv)

                val floatBtn = TextView(context).apply {
                    text = "⧉"
                    setTextColor(Color.parseColor("#22D3EE"))
                    textSize = 14f
                    setPadding(dp(context, 6), dp(context, 2), dp(context, 2), dp(context, 2))
                    setOnClickListener {
                        onLaunchAppFloating(app.packageName)
                        onClose()
                    }
                }
                row.addView(floatBtn)
                appsList.addView(row)
            }
        }

        renderApps("")
        searchBox.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                renderApps(s?.toString().orEmpty())
            }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })

        scroll.addView(appsList)
        root.addView(scroll)

        val hubBtn = TextView(context).apply {
            text = "Open OmniDock Hub"
            setTextColor(Color.parseColor("#00363E"))
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            background = cardBackground(
                fillColor = Color.parseColor("#22D3EE"),
                strokeColor = Color.parseColor("#22D3EE"),
                cornerDp = 12,
                context = context
            )
            setPadding(dp(context, 10), dp(context, 8), dp(context, 10), dp(context, 8))
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            lp.topMargin = dp(context, 6)
            layoutParams = lp
            setOnClickListener {
                onOpenHub()
                onClose()
            }
        }
        root.addView(hubBtn)

        return root
    }

    fun buildFloatingWindowContainer(
        context: Context,
        toolType: FloatingToolType,
        windowManager: WindowManager,
        windowParams: WindowManager.LayoutParams,
        scope: CoroutineScope,
        initialNote: String,
        onSaveNote: (String) -> Unit,
        onClose: () -> Unit
    ): View {
        val wrapper = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = cardBackground(
                fillColor = Color.parseColor("#F50E1422"),
                strokeColor = Color.parseColor("#AA22D3EE"),
                cornerDp = 20,
                context = context
            )
            setPadding(dp(context, 12), dp(context, 10), dp(context, 12), dp(context, 12))
        }

        val bodyContainer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }

        var isMinimized = false
        val header = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(context, 2), dp(context, 2), dp(context, 2), dp(context, 8))
        }

        val titleView = TextView(context).apply {
            text = toolType.title
            setTextColor(Color.parseColor("#22D3EE"))
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val minimizeBtn = TextView(context).apply {
            text = "—"
            setTextColor(Color.parseColor("#94A3B8"))
            textSize = 14f
            setPadding(dp(context, 10), dp(context, 2), dp(context, 10), dp(context, 2))
            setOnClickListener {
                isMinimized = !isMinimized
                bodyContainer.visibility = if (isMinimized) View.GONE else View.VISIBLE
                text = if (isMinimized) "▢" else "—"
                windowParams.width = if (isMinimized) dp(context, 150) else dp(context, 260)
                runCatching { windowManager.updateViewLayout(wrapper, windowParams) }
            }
        }

        val closeBtn = TextView(context).apply {
            text = "✕"
            setTextColor(Color.parseColor("#FB7185"))
            textSize = 14f
            setPadding(dp(context, 8), dp(context, 2), dp(context, 4), dp(context, 2))
            setOnClickListener { onClose() }
        }

        header.addView(titleView)
        header.addView(minimizeBtn)
        header.addView(closeBtn)
        attachDragTouchListener(header, wrapper, windowManager, windowParams)
        wrapper.addView(header)

        when (toolType) {
            FloatingToolType.CALCULATOR -> buildCalculatorBody(context, bodyContainer)
            FloatingToolType.NOTES -> buildNotesBody(
                context = context,
                container = bodyContainer,
                initialNote = initialNote,
                windowManager = windowManager,
                rootView = wrapper,
                windowParams = windowParams,
                onSaveNote = onSaveNote
            )
            FloatingToolType.TIMER -> buildTimerBody(context, bodyContainer, scope)
        }

        wrapper.addView(bodyContainer)
        return wrapper
    }

    private fun attachDragTouchListener(
        dragHandle: View,
        rootView: View,
        windowManager: WindowManager,
        params: WindowManager.LayoutParams
    ) {
        var initialX = 0
        var initialY = 0
        var downX = 0f
        var downY = 0f
        dragHandle.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    downX = event.rawX
                    downY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = initialX + (event.rawX - downX).toInt()
                    params.y = initialY + (event.rawY - downY).toInt()
                    runCatching { windowManager.updateViewLayout(rootView, params) }
                    true
                }
                else -> false
            }
        }
    }

    private fun buildCalculatorBody(context: Context, container: LinearLayout) {
        var expression = "0"
        val display = TextView(context).apply {
            text = expression
            setTextColor(Color.WHITE)
            textSize = 22f
            typeface = Typeface.MONOSPACE
            gravity = Gravity.END
            background = cardBackground(
                fillColor = Color.parseColor("#111827"),
                strokeColor = Color.parseColor("#334155"),
                cornerDp = 12,
                context = context
            )
            setPadding(dp(context, 10), dp(context, 10), dp(context, 10), dp(context, 10))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(context, 8) }
        }
        container.addView(display)

        val rows = listOf(
            listOf("C", "⌫", "÷", "×"),
            listOf("7", "8", "9", "-"),
            listOf("4", "5", "6", "+"),
            listOf("1", "2", "3", "="),
            listOf("0", ".")
        )

        rows.forEach { rowItems ->
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(context, 6) }
            }
            rowItems.forEach { label ->
                val isAccent = label in listOf("=", "÷", "×", "-", "+")
                val isClear = label in listOf("C", "⌫")
                val btn = TextView(context).apply {
                    text = label
                    gravity = Gravity.CENTER
                    textSize = 15f
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(
                        when {
                            label == "=" -> Color.parseColor("#00363E")
                            isAccent -> Color.parseColor("#22D3EE")
                            isClear -> Color.parseColor("#FB7185")
                            else -> Color.WHITE
                        }
                    )
                    background = cardBackground(
                        fillColor = when {
                            label == "=" -> Color.parseColor("#22D3EE")
                            else -> Color.parseColor("#182235")
                        },
                        strokeColor = Color.parseColor("#334155"),
                        cornerDp = 10,
                        context = context
                    )
                    setPadding(0, dp(context, 10), 0, dp(context, 10))
                    layoutParams = LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        if (label == "0") 2f else 1f
                    ).apply { marginEnd = dp(context, 4) }

                    setOnClickListener {
                        when (label) {
                            "C" -> expression = "0"
                            "⌫" -> expression = if (expression.length <= 1) "0" else expression.dropLast(1)
                            "=" -> expression = evaluateSimpleExpression(expression)
                            else -> {
                                expression = if (expression == "0" && label !in listOf(".", "+", "-", "×", "÷")) {
                                    label
                                } else {
                                    expression + label
                                }
                            }
                        }
                        display.text = expression
                    }
                }
                row.addView(btn)
            }
            container.addView(row)
        }
    }

    private fun buildNotesBody(
        context: Context,
        container: LinearLayout,
        initialNote: String,
        windowManager: WindowManager,
        rootView: View,
        windowParams: WindowManager.LayoutParams,
        onSaveNote: (String) -> Unit
    ) {
        val editText = EditText(context).apply {
            setText(initialNote)
            hint = "Write quick floating note..."
            setHintTextColor(Color.parseColor("#64748B"))
            setTextColor(Color.WHITE)
            textSize = 13f
            minLines = 4
            maxLines = 6
            gravity = Gravity.TOP or Gravity.START
            background = cardBackground(
                fillColor = Color.parseColor("#111827"),
                strokeColor = Color.parseColor("#334155"),
                cornerDp = 12,
                context = context
            )
            setPadding(dp(context, 10), dp(context, 10), dp(context, 10), dp(context, 10))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(context, 8) }
        }

        editText.setOnTouchListener { _, _ ->
            if ((windowParams.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE) != 0) {
                windowParams.flags = windowParams.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE.inv()
                runCatching { windowManager.updateViewLayout(rootView, windowParams) }
            }
            false
        }

        val actionRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END
        }
        val statusText = TextView(context).apply {
            text = "Saved locally"
            setTextColor(Color.parseColor("#34D399"))
            textSize = 11f
            visibility = View.INVISIBLE
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val saveBtn = TextView(context).apply {
            text = "Save & Done"
            setTextColor(Color.parseColor("#00363E"))
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            background = cardBackground(
                fillColor = Color.parseColor("#22D3EE"),
                strokeColor = Color.parseColor("#22D3EE"),
                cornerDp = 10,
                context = context
            )
            setPadding(dp(context, 12), dp(context, 7), dp(context, 12), dp(context, 7))
            setOnClickListener {
                onSaveNote(editText.text.toString())
                statusText.visibility = View.VISIBLE
                windowParams.flags = windowParams.flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                runCatching { windowManager.updateViewLayout(rootView, windowParams) }
            }
        }
        actionRow.addView(statusText)
        actionRow.addView(saveBtn)
        container.addView(editText)
        container.addView(actionRow)
    }

    private fun buildTimerBody(
        context: Context,
        container: LinearLayout,
        scope: CoroutineScope
    ) {
        var remainingSeconds = 25 * 60
        var isRunning = false
        var tickJob: Job? = null

        val timeText = TextView(context).apply {
            text = formatSeconds(remainingSeconds)
            setTextColor(Color.WHITE)
            textSize = 28f
            typeface = Typeface.MONOSPACE
            gravity = Gravity.CENTER
            background = cardBackground(
                fillColor = Color.parseColor("#111827"),
                strokeColor = Color.parseColor("#334155"),
                cornerDp = 14,
                context = context
            )
            setPadding(dp(context, 12), dp(context, 14), dp(context, 12), dp(context, 14))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(context, 8) }
        }
        container.addView(timeText)

        val presets = HorizontalScrollView(context).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(context, 8) }
        }
        val presetRow = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
        listOf(1, 5, 15, 25).forEach { mins ->
            val chip = TextView(context).apply {
                text = "${mins}m"
                setTextColor(Color.parseColor("#E0E7FF"))
                textSize = 11f
                background = cardBackground(
                    fillColor = Color.parseColor("#1E293B"),
                    strokeColor = Color.parseColor("#44818CF8"),
                    cornerDp = 10,
                    context = context
                )
                setPadding(dp(context, 10), dp(context, 5), dp(context, 10), dp(context, 5))
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { marginEnd = dp(context, 6) }
                setOnClickListener {
                    isRunning = false
                    tickJob?.cancel()
                    remainingSeconds = mins * 60
                    timeText.text = formatSeconds(remainingSeconds)
                }
            }
            presetRow.addView(chip)
        }
        presets.addView(presetRow)
        container.addView(presets)

        val controls = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
        val startPauseBtn = TextView(context).apply {
            text = "Start"
            setTextColor(Color.parseColor("#00363E"))
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            background = cardBackground(
                fillColor = Color.parseColor("#22D3EE"),
                strokeColor = Color.parseColor("#22D3EE"),
                cornerDp = 10,
                context = context
            )
            setPadding(0, dp(context, 9), 0, dp(context, 9))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = dp(context, 6)
            }
        }
        val resetBtn = TextView(context).apply {
            text = "Reset"
            setTextColor(Color.WHITE)
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            background = cardBackground(
                fillColor = Color.parseColor("#182235"),
                strokeColor = Color.parseColor("#334155"),
                cornerDp = 10,
                context = context
            )
            setPadding(0, dp(context, 9), 0, dp(context, 9))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        startPauseBtn.setOnClickListener {
            isRunning = !isRunning
            startPauseBtn.text = if (isRunning) "Pause" else "Start"
            if (isRunning) {
                tickJob?.cancel()
                tickJob = scope.launch {
                    while (isRunning && remainingSeconds > 0) {
                        delay(1000)
                        remainingSeconds -= 1
                        timeText.text = formatSeconds(remainingSeconds)
                    }
                    if (remainingSeconds <= 0) {
                        isRunning = false
                        startPauseBtn.text = "Start"
                    }
                }
            } else {
                tickJob?.cancel()
            }
        }
        resetBtn.setOnClickListener {
            isRunning = false
            tickJob?.cancel()
            startPauseBtn.text = "Start"
            remainingSeconds = 25 * 60
            timeText.text = formatSeconds(remainingSeconds)
        }

        controls.addView(startPauseBtn)
        controls.addView(resetBtn)
        container.addView(controls)
    }

    private fun formatSeconds(totalSeconds: Int): String {
        val m = totalSeconds / 60
        val s = totalSeconds % 60
        return String.format(Locale.US, "%02d:%02d", m, s)
    }

    fun evaluateSimpleExpression(raw: String): String {
        return runCatching {
            val sanitized = raw.replace("×", "*").replace("÷", "/")
            val tokens = Regex("([0-9.]+|[+\\-*/])").findAll(sanitized).map { it.value }.toList()
            if (tokens.isEmpty()) return "0"
            val values = mutableListOf<Double>()
            val ops = mutableListOf<String>()
            var i = 0
            while (i < tokens.size) {
                val t = tokens[i]
                if (t in listOf("+", "-", "*", "/")) {
                    ops.add(t)
                    i++
                } else {
                    values.add(t.toDouble())
                    i++
                }
            }
            if (values.isEmpty()) return "0"
            // Pass 1: * and /
            val collapsedVals = mutableListOf(values[0])
            val collapsedOps = mutableListOf<String>()
            for (idx in ops.indices) {
                if (idx + 1 >= values.size) break
                val op = ops[idx]
                val rhs = values[idx + 1]
                if (op == "*" || op == "/") {
                    val lhs = collapsedVals.removeAt(collapsedVals.lastIndex)
                    collapsedVals.add(if (op == "*") lhs * rhs else if (rhs == 0.0) Double.NaN else lhs / rhs)
                } else {
                    collapsedOps.add(op)
                    collapsedVals.add(rhs)
                }
            }
            var result = collapsedVals[0]
            for (idx in collapsedOps.indices) {
                if (idx + 1 >= collapsedVals.size) break
                val rhs = collapsedVals[idx + 1]
                result = if (collapsedOps[idx] == "+") result + rhs else result - rhs
            }
            if (result.isNaN() || result.isInfinite()) "Error"
            else if (result % 1.0 == 0.0) result.toLong().toString()
            else String.format(Locale.US, "%.4f", result).trimEnd('0').trimEnd('.')
        }.getOrDefault("Error")
    }
}
