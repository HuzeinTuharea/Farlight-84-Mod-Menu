package com.farlight.rootesp.overlay

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.farlight.rootesp.model.BoxMode
import com.farlight.rootesp.model.EspSettings
import com.farlight.rootesp.model.LineMode
import com.farlight.rootesp.model.UE4OffsetsConfig

class FloatingMenuController(
    private val context: Context,
    private val windowManager: WindowManager,
    private val settings: EspSettings,
    private val offsets: UE4OffsetsConfig,
    private val onOffsetsApplied: (UE4OffsetsConfig) -> Unit,
    private val onSettingsChanged: () -> Unit,
    private val onStopRequested: () -> Unit
) {
    private var rootContainer: LinearLayout? = null
    private var bodyContainer: LinearLayout? = null
    private var contentArea: LinearLayout? = null
    private var collapseBtn: TextView? = null
    private var isExpanded = false
    private var activeTab = 0

    private val tabButtons = mutableListOf<TextView>()
    private lateinit var layoutParams: WindowManager.LayoutParams

    fun show() {
        if (rootContainer != null) return

        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        layoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 80
            y = 90
        }

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = roundedBg(Color.argb(232, 14, 16, 22), Color.parseColor("#B71C1C"), 16f, 2)
            setPadding(8, 8, 8, 8)
        }

        val header = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = roundedBg(Color.parseColor("#8E1418"), Color.TRANSPARENT, 10f, 0)
            setPadding(18, 10, 18, 10)
        }

        val toggleIcon = TextView(context).apply {
            text = "▶"
            setTextColor(Color.WHITE)
            textSize = 13f
            setTypeface(null, Typeface.BOLD)
            setPadding(0, 0, 12, 0)
        }
        collapseBtn = toggleIcon

        val title = TextView(context).apply {
            text = "FARLIGHT84 ESP • KSU ROOT"
            setTextColor(Color.WHITE)
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
        }

        header.addView(toggleIcon)
        header.addView(title)
        attachDragAndToggle(header)

        val body = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            visibility = View.GONE
            setPadding(4, 10, 4, 4)
        }

        val sidebar = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(dp(96), LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                marginEnd = dp(8)
            }
        }

        val tabs = listOf("PLAYERS", "VEHICLE", "COLORS", "OFFSETS")
        tabButtons.clear()
        tabs.forEachIndexed { index, label ->
            val btn = TextView(context).apply {
                text = label
                textSize = 11f
                setTypeface(null, Typeface.BOLD)
                gravity = Gravity.CENTER
                setPadding(8, 16, 8, 16)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(6) }
                setOnClickListener {
                    activeTab = index
                    refreshTabStyles()
                    renderActiveTab()
                }
            }
            tabButtons.add(btn)
            sidebar.addView(btn)
        }

        val stopBtn = TextView(context).apply {
            text = "STOP"
            textSize = 11f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#FF8A80"))
            gravity = Gravity.CENTER
            background = roundedBg(Color.parseColor("#2A1518"), Color.parseColor("#C62828"), 8f, 1)
            setPadding(8, 14, 8, 14)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(10) }
            setOnClickListener { onStopRequested() }
        }
        sidebar.addView(stopBtn)

        val scroll = ScrollView(context).apply {
            layoutParams = LinearLayout.LayoutParams(dp(235), dp(265))
        }
        val content = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(10, 4, 10, 8)
        }
        scroll.addView(content)

        body.addView(sidebar)
        body.addView(scroll)

        root.addView(header)
        root.addView(body)

        rootContainer = root
        bodyContainer = body
        contentArea = content

        refreshTabStyles()
        renderActiveTab()
        windowManager.addView(root, layoutParams)
    }

    fun hide() {
        rootContainer?.let {
            try {
                windowManager.removeView(it)
            } catch (_: Exception) {
            }
        }
        rootContainer = null
    }

    private fun toggleExpand() {
        isExpanded = !isExpanded
        bodyContainer?.visibility = if (isExpanded) View.VISIBLE else View.GONE
        collapseBtn?.text = if (isExpanded) "▼" else "▶"
        updateFocusable(isExpanded && activeTab == 3)
    }

    private fun updateFocusable(focusable: Boolean) {
        val root = rootContainer ?: return
        layoutParams.flags = if (focusable) {
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
        } else {
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
        }
        try {
            windowManager.updateViewLayout(root, layoutParams)
        } catch (_: Exception) {
        }
    }

    private fun refreshTabStyles() {
        tabButtons.forEachIndexed { idx, tv ->
            val selected = idx == activeTab
            tv.setTextColor(if (selected) Color.WHITE else Color.parseColor("#B0BEC5"))
            tv.background = roundedBg(
                if (selected) Color.parseColor("#B71C1C") else Color.parseColor("#1A1E29"),
                if (selected) Color.parseColor("#FF5252") else Color.parseColor("#2A3142"),
                8f,
                1
            )
        }
        updateFocusable(isExpanded && activeTab == 3)
    }

    private fun renderActiveTab() {
        val area = contentArea ?: return
        area.removeAllViews()
        when (activeTab) {
            0 -> renderPlayersTab(area)
            1 -> renderVehicleTab(area)
            2 -> renderColorsTab(area)
            3 -> renderOffsetsTab(area)
        }
    }

    private fun renderPlayersTab(area: LinearLayout) {
        area.addView(sectionTitle("Players ESP"))
        area.addView(makeCheckbox("ESP Distance", settings.espDistance) {
            settings.espDistance = it; onSettingsChanged()
        })
        area.addView(makeCheckbox("ESP Name", settings.espName) {
            settings.espName = it; onSettingsChanged()
        })
        area.addView(makeCheckbox("ESP Team ID", settings.espTeam) {
            settings.espTeam = it; onSettingsChanged()
        })
        area.addView(makeCheckbox("ESP 360 Alert", settings.esp360Alert) {
            settings.esp360Alert = it; onSettingsChanged()
        })
        area.addView(makeCheckbox("ESP Skeleton", settings.espSkeleton) {
            settings.espSkeleton = it
            offsets.enableSkeleton = it
            onOffsetsApplied(offsets)
            onSettingsChanged()
        })
        area.addView(makeCheckbox("ESP Health", settings.espHealth) {
            settings.espHealth = it; onSettingsChanged()
        })
        area.addView(makeCheckbox("ESP Count HUD", settings.espCount) {
            settings.espCount = it; onSettingsChanged()
        })

        area.addView(makeCycleRow("ESP Line", settings.lineMode.label) {
            val vals = LineMode.values()
            settings.lineMode = vals[(settings.lineMode.ordinal + 1) % vals.size]
            onSettingsChanged()
            renderActiveTab()
        })

        area.addView(makeCycleRow("ESP Box", settings.boxMode.label) {
            val vals = BoxMode.values()
            settings.boxMode = vals[(settings.boxMode.ordinal + 1) % vals.size]
            onSettingsChanged()
            renderActiveTab()
        })

        area.addView(makeCheckbox("Demo Preview Mode", settings.demoMode) {
            settings.demoMode = it
            offsets.demoMode = it
            onOffsetsApplied(offsets)
            onSettingsChanged()
        })
    }

    private fun renderVehicleTab(area: LinearLayout) {
        area.addView(sectionTitle("Vehicle ESP"))
        area.addView(makeCheckbox("Vehicle Distance", settings.vehicleDistance) {
            settings.vehicleDistance = it; onSettingsChanged()
        })
        area.addView(makeCheckbox("Vehicle Name", settings.vehicleName) {
            settings.vehicleName = it; onSettingsChanged()
        })
        area.addView(makeCheckbox("Enable Vehicle Scan", offsets.enableVehicles) {
            offsets.enableVehicles = it
            onOffsetsApplied(offsets)
        })
    }

    private fun renderColorsTab(area: LinearLayout) {
        area.addView(sectionTitle("ESP Colors"))
        val palette = listOf(
            "Red" to Color.parseColor("#FF2D2D"),
            "Lime" to Color.parseColor("#D4FF00"),
            "Green" to Color.parseColor("#00E676"),
            "Cyan" to Color.parseColor("#00E5FF"),
            "Blue" to Color.parseColor("#2979FF"),
            "White" to Color.WHITE
        )

        area.addView(makeColorCycler("Player Color", settings.playerColor, palette) {
            settings.playerColor = it; onSettingsChanged(); renderActiveTab()
        })
        area.addView(makeColorCycler("Bot Color", settings.botColor, palette) {
            settings.botColor = it; onSettingsChanged(); renderActiveTab()
        })
        area.addView(makeColorCycler("Vehicle Color", settings.vehicleColor, palette) {
            settings.vehicleColor = it; onSettingsChanged(); renderActiveTab()
        })
    }

    private fun renderOffsetsTab(area: LinearLayout) {
        area.addView(sectionTitle("UE4 Offsets (libUE4.so)"))
        val gwInput = makeHexField("GWorld", offsets.gWorld)
        val gnInput = makeHexField("GNames", offsets.gNames)
        val lvlInput = makeHexField("PersistentLevel", offsets.persistentLevel)
        val actInput = makeHexField("Actors", offsets.actorArray)
        val camInput = makeHexField("CameraCache", offsets.cameraCachePrivate)
        val hpInput = makeHexField("Health", offsets.health)
        val teamInput = makeHexField("TeamID", offsets.teamId)
        val botInput = makeHexField("bIsBot", offsets.bIsBot)

        area.addView(gwInput.first)
        area.addView(gnInput.first)
        area.addView(lvlInput.first)
        area.addView(actInput.first)
        area.addView(camInput.first)
        area.addView(hpInput.first)
        area.addView(teamInput.first)
        area.addView(botInput.first)

        val applyBtn = Button(context).apply {
            text = "APPLY OFFSETS"
            textSize = 11f
            setTextColor(Color.WHITE)
            background = roundedBg(Color.parseColor("#C62828"), Color.TRANSPARENT, 8f, 0)
            setOnClickListener {
                offsets.gWorld = gwInput.second.text.toString().trim().ifEmpty { "0x0" }
                offsets.gNames = gnInput.second.text.toString().trim().ifEmpty { "0x0" }
                offsets.persistentLevel = lvlInput.second.text.toString().trim().ifEmpty { "0x30" }
                offsets.actorArray = actInput.second.text.toString().trim().ifEmpty { "0x98" }
                offsets.cameraCachePrivate = camInput.second.text.toString().trim().ifEmpty { "0x1AF0" }
                offsets.health = hpInput.second.text.toString().trim().ifEmpty { "0x620" }
                offsets.teamId = teamInput.second.text.toString().trim().ifEmpty { "0x3A8" }
                offsets.bIsBot = botInput.second.text.toString().trim().ifEmpty { "0x222" }
                onOffsetsApplied(offsets)
                Toast.makeText(context, "Offsets dikirim ke Root Daemon", Toast.LENGTH_SHORT).show()
            }
        }
        area.addView(applyBtn)
    }

    private fun sectionTitle(label: String): TextView {
        return TextView(context).apply {
            text = label
            textSize = 12f
            setTextColor(Color.parseColor("#FF5252"))
            setTypeface(null, Typeface.BOLD)
            setPadding(0, 2, 0, 8)
        }
    }

    private fun makeCheckbox(label: String, checked: Boolean, onChange: (Boolean) -> Unit): CheckBox {
        return CheckBox(context).apply {
            text = label
            isChecked = checked
            textSize = 12f
            setTextColor(Color.WHITE)
            setOnCheckedChangeListener { _, isChecked -> onChange(isChecked) }
        }
    }

    private fun makeCycleRow(label: String, value: String, onClick: () -> Unit): LinearLayout {
        return LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = roundedBg(Color.parseColor("#1A1F2B"), Color.parseColor("#323A4D"), 8f, 1)
            setPadding(12, 10, 12, 10)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(6) }

            addView(TextView(context).apply {
                text = "$label:"
                textSize = 11f
                setTextColor(Color.parseColor("#CFD8DC"))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })
            addView(TextView(context).apply {
                text = value
                textSize = 11f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#FFEA00"))
            })
            setOnClickListener { onClick() }
        }
    }

    private fun makeColorCycler(
        label: String,
        currentColor: Int,
        palette: List<Pair<String, Int>>,
        onPicked: (Int) -> Unit
    ): LinearLayout {
        val curIdx = palette.indexOfFirst { it.second == currentColor }.coerceAtLeast(0)
        return LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = roundedBg(Color.parseColor("#1A1F2B"), Color.parseColor("#323A4D"), 8f, 1)
            setPadding(12, 10, 12, 10)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(6) }

            val swatch = View(context).apply {
                background = roundedBg(currentColor, Color.WHITE, 4f, 1)
                layoutParams = LinearLayout.LayoutParams(dp(18), dp(18)).apply { marginEnd = dp(10) }
            }
            addView(swatch)
            addView(TextView(context).apply {
                text = "$label (${palette[curIdx].first})"
                textSize = 11f
                setTextColor(Color.WHITE)
            })
            setOnClickListener {
                val next = palette[(curIdx + 1) % palette.size]
                onPicked(next.second)
            }
        }
    }

    private fun makeHexField(label: String, value: String): Pair<LinearLayout, EditText> {
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(4) }
        }
        val tv = TextView(context).apply {
            text = label
            textSize = 10f
            setTextColor(Color.parseColor("#B0BEC5"))
            layoutParams = LinearLayout.LayoutParams(dp(92), LinearLayout.LayoutParams.WRAP_CONTENT)
        }
        val et = EditText(context).apply {
            setText(value)
            textSize = 11f
            setTextColor(Color.WHITE)
            setSingleLine(true)
            background = roundedBg(Color.parseColor("#1A1F2B"), Color.parseColor("#3A4254"), 6f, 1)
            setPadding(10, 6, 10, 6)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        row.addView(tv)
        row.addView(et)
        return row to et
    }

    private fun attachDragAndToggle(view: View) {
        var initX = 0
        var initY = 0
        var touchX = 0f
        var touchY = 0f
        var moved = false

        view.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initX = layoutParams.x
                    initY = layoutParams.y
                    touchX = event.rawX
                    touchY = event.rawY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - touchX).toInt()
                    val dy = (event.rawY - touchY).toInt()
                    if (kotlin.math.abs(dx) > 6 || kotlin.math.abs(dy) > 6) {
                        moved = true
                        layoutParams.x = initX + dx
                        layoutParams.y = initY + dy
                        rootContainer?.let { windowManager.updateViewLayout(it, layoutParams) }
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) toggleExpand()
                    true
                }
                else -> false
            }
        }
    }

    private fun roundedBg(fillColor: Int, strokeColor: Int, radiusDp: Float, strokePx: Int): GradientDrawable {
        return GradientDrawable().apply {
            setColor(fillColor)
            cornerRadius = radiusDp * context.resources.displayMetrics.density
            if (strokePx > 0) setStroke(strokePx, strokeColor)
        }
    }

    private fun dp(v: Int): Int = (v * context.resources.displayMetrics.density).toInt()
}
