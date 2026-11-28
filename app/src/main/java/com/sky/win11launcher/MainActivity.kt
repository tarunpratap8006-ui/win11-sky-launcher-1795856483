package com.sky.win11launcher

import android.app.ActivityOptions
import android.app.AlertDialog
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.Rect
import android.graphics.Typeface
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.os.BatteryManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.GridView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var prefs: PrefsManager
    private lateinit var winManager: WinWindowManager
    private lateinit var extraApps: WinExtraApps
    private lateinit var desktopGrid: GridView
    private lateinit var startAppsGrid: GridView
    private lateinit var startMenuPanel: View
    private lateinit var quickSettingsPanel: View
    private lateinit var taskbarPinnedRow: LinearLayout
    private lateinit var etSearchApps: EditText
    private lateinit var tvClock: TextView
    private lateinit var tvDate: TextView
    private lateinit var tvTrayBattery: TextView
    private lateinit var tvBatteryDetail: TextView
    private lateinit var seekVolume: SeekBar

    private var allApps: List<AppInfo> = emptyList()
    private var filteredApps: List<AppInfo> = emptyList()
    private var desktopApps: List<AppInfo> = emptyList()
    private val activeAndroidApps = mutableListOf<AppInfo>()
    private var torchOn = false
    private var floatingWindowMode = true

    private val clockHandler = Handler(Looper.getMainLooper())
    private val clockRunnable = object : Runnable {
        override fun run() {
            updateClock()
            clockHandler.postDelayed(this, 15_000)
        }
    }

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            val pct = if (level >= 0 && scale > 0) (level * 100) / scale else 100
            val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
            tvTrayBattery.text = if (charging) "⚡$pct%" else "$pct%"
            tvBatteryDetail.text = if (charging) "Battery: $pct% (Charging)" else "Battery: $pct%"
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        prefs = PrefsManager(this)
        desktopGrid = findViewById(R.id.desktopGrid)
        startAppsGrid = findViewById(R.id.startAppsGrid)
        startMenuPanel = findViewById(R.id.startMenuPanel)
        quickSettingsPanel = findViewById(R.id.quickSettingsPanel)
        taskbarPinnedRow = findViewById(R.id.taskbarPinnedRow)
        etSearchApps = findViewById(R.id.etSearchApps)
        tvClock = findViewById(R.id.tvClock)
        tvDate = findViewById(R.id.tvDate)
        tvTrayBattery = findViewById(R.id.tvTrayBattery)
        tvBatteryDetail = findViewById(R.id.tvBatteryDetail)
        seekVolume = findViewById(R.id.seekVolume)

        val windowLayer = findViewById<FrameLayout>(R.id.windowLayer)
        winManager = WinWindowManager(this, windowLayer) { rebuildTaskbar() }
        extraApps = WinExtraApps(this, winManager)

        setupTaskbarControls()
        setupQuickSettings()
        setupSearch()
        loadAllApps()
        updateClock()

        registerReceiver(batteryReceiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    }

    override fun onResume() {
        super.onResume()
        clockHandler.post(clockRunnable)
        refreshVolumeBar()
    }

    override fun onPause() {
        super.onPause()
        clockHandler.removeCallbacks(clockRunnable)
    }

    override fun onDestroy() {
        super.onDestroy()
        try { unregisterReceiver(batteryReceiver) } catch (_: Exception) {}
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (startMenuPanel.visibility == View.VISIBLE || quickSettingsPanel.visibility == View.VISIBLE) {
            closeOverlays()
        } else {
            winManager.closeTop()
        }
    }

    private fun closeOverlays() {
        startMenuPanel.visibility = View.GONE
        quickSettingsPanel.visibility = View.GONE
    }

    private fun openBuiltInPcApp(type: String) {
        closeOverlays()
        when (type) {
            "THIS_PC" -> winManager.openFileExplorer { file -> winManager.openNotepad(file) }
            "EDGE_PC" -> winManager.openEdgeBrowser()
            "CHROME_PC" -> winManager.openChromeBrowser()
            "MS_STORE" -> extraApps.openMicrosoftStore()
            "NOTEPAD" -> winManager.openNotepad()
            "CALC" -> extraApps.openCalculator()
            "CMD" -> extraApps.openTerminal()
            "PAINT" -> extraApps.openPaint()
            "WIN_SETTINGS" -> winManager.openWindowsSettings(
                isFloatingModeOn = { floatingWindowMode },
                onToggleFloatingMode = { enabled ->
                    floatingWindowMode = enabled
                    findViewById<TextView>(R.id.tileDisplay).setBackgroundResource(
                        if (enabled) R.drawable.bg_tile_active else R.drawable.bg_tile
                    )
                }
            )
        }
    }

    private fun setupTaskbarControls() {
        findViewById<View>(R.id.desktopArea).setOnClickListener { closeOverlays() }

        findViewById<View>(R.id.btnStart).setOnClickListener {
            quickSettingsPanel.visibility = View.GONE
            if (startMenuPanel.visibility == View.VISIBLE) {
                startMenuPanel.visibility = View.GONE
            } else {
                etSearchApps.setText("")
                startMenuPanel.visibility = View.VISIBLE
            }
        }

        findViewById<View>(R.id.systemTray).setOnClickListener {
            startMenuPanel.visibility = View.GONE
            if (quickSettingsPanel.visibility == View.VISIBLE) {
                quickSettingsPanel.visibility = View.GONE
            } else {
                refreshVolumeBar()
                quickSettingsPanel.visibility = View.VISIBLE
            }
        }

        findViewById<View>(R.id.btnThisPcQuick).setOnClickListener { openBuiltInPcApp("THIS_PC") }
        findViewById<View>(R.id.btnEdgeQuick).setOnClickListener { openBuiltInPcApp("EDGE_PC") }
        findViewById<View>(R.id.btnBrowserQuick).setOnClickListener { openBuiltInPcApp("MS_STORE") }
        findViewById<TextView>(R.id.btnBrowserQuick).text = "MS Store"
        findViewById<View>(R.id.btnNotepadQuick).setOnClickListener { openBuiltInPcApp("NOTEPAD") }
        findViewById<View>(R.id.btnSettingsFooter).setOnClickListener { openBuiltInPcApp("WIN_SETTINGS") }

        findViewById<View>(R.id.btnPowerMenu).setOnClickListener {
            closeOverlays()
            showPowerDialog()
        }
    }

    private fun setupQuickSettings() {
        findViewById<View>(R.id.tileWifi).setOnClickListener {
            closeOverlays()
            safeStartActivity(Intent(Settings.ACTION_WIFI_SETTINGS))
        }
        findViewById<View>(R.id.tileBluetooth).setOnClickListener {
            closeOverlays()
            safeStartActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
        }

        val tileWindowMode = findViewById<TextView>(R.id.tileDisplay)
        tileWindowMode.text = "Win Mode"
        tileWindowMode.setBackgroundResource(R.drawable.bg_tile_active)
        tileWindowMode.setOnClickListener {
            floatingWindowMode = !floatingWindowMode
            tileWindowMode.setBackgroundResource(
                if (floatingWindowMode) R.drawable.bg_tile_active else R.drawable.bg_tile
            )
            Toast.makeText(
                this,
                if (floatingWindowMode) "Floating Window Mode: ON" else "Fullscreen Mode: ON",
                Toast.LENGTH_SHORT
            ).show()
        }

        findViewById<View>(R.id.tileSound).setOnClickListener {
            closeOverlays()
            safeStartActivity(Intent(Settings.ACTION_SOUND_SETTINGS))
        }
        findViewById<View>(R.id.tileAllSettings).setOnClickListener {
            openBuiltInPcApp("WIN_SETTINGS")
        }
        val tileTorch = findViewById<TextView>(R.id.tileFlashlight)
        tileTorch.setOnClickListener {
            try {
                val cm = getSystemService(Context.CAMERA_SERVICE) as CameraManager
                val camId = cm.cameraIdList.firstOrNull()
                if (camId != null) {
                    torchOn = !torchOn
                    cm.setTorchMode(camId, torchOn)
                    tileTorch.setBackgroundResource(
                        if (torchOn) R.drawable.bg_tile_active else R.drawable.bg_tile
                    )
                }
            } catch (_: Exception) {
                Toast.makeText(this, "Torch unavailable", Toast.LENGTH_SHORT).show()
            }
        }

        val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        seekVolume.max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        seekVolume.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) am.setStreamVolume(AudioManager.STREAM_MUSIC, progress, 0)
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })
    }

    private fun refreshVolumeBar() {
        val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        seekVolume.max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        seekVolume.progress = am.getStreamVolume(AudioManager.STREAM_MUSIC)
    }

    private fun setupSearch() {
        etSearchApps.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val q = s?.toString()?.trim()?.lowercase(Locale.ROOT) ?: ""
                filteredApps = if (q.isEmpty()) allApps else allApps.filter { it.label.lowercase(Locale.ROOT).contains(q) }
                bindStartGrid()
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun loadAllApps() {
        val pm = packageManager
        val intent = Intent(Intent.ACTION_MAIN, null).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
        val resolved = pm.queryIntentActivities(intent, 0)
        allApps = resolved
            .filter { it.activityInfo.packageName != packageName }
            .map { ri ->
                AppInfo(
                    label = ri.loadLabel(pm).toString(),
                    packageName = ri.activityInfo.packageName,
                    icon = ri.loadIcon(pm)
                )
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase(Locale.ROOT) }

        filteredApps = allApps
        bindStartGrid()
        rebuildDesktop()
        rebuildTaskbar()
    }

    private fun rebuildDesktop() {
        val list = mutableListOf<AppInfo>()
        list.add(AppInfo("This PC", "__THIS_PC__", ContextCompat.getDrawable(this, R.drawable.ic_this_pc)!!, "THIS_PC"))
        list.add(AppInfo("Microsoft Edge", "__EDGE_PC__", ContextCompat.getDrawable(this, R.drawable.ic_edge_pc)!!, "EDGE_PC"))
        list.add(AppInfo("Microsoft Store", "__MS_STORE__", ContextCompat.getDrawable(this, R.drawable.ic_ms_store)!!, "MS_STORE"))
        list.add(AppInfo("Settings", "__WIN_SETTINGS__", ContextCompat.getDrawable(this, R.drawable.ic_settings_win11)!!, "WIN_SETTINGS"))
        list.add(AppInfo("Chrome PC", "__CHROME_PC__", ContextCompat.getDrawable(this, R.drawable.ic_chrome_pc)!!, "CHROME_PC"))
        list.add(AppInfo("Notepad", "__NOTEPAD__", ContextCompat.getDrawable(this, R.drawable.ic_notepad_pc)!!, "NOTEPAD"))
        list.add(AppInfo("Calculator", "__CALC__", ContextCompat.getDrawable(this, R.drawable.ic_calc_win11)!!, "CALC"))
        list.add(AppInfo("Terminal", "__CMD__", ContextCompat.getDrawable(this, R.drawable.ic_terminal_win11)!!, "CMD"))

        val pinned = prefs.getDesktopPinned()
        if (pinned.isNotEmpty()) {
            list.addAll(allApps.filter { pinned.contains(it.packageName) })
        }
        desktopApps = list

        desktopGrid.adapter = AppGridAdapter(this, desktopApps)
        desktopGrid.setOnItemClickListener { _, _, pos, _ ->
            closeOverlays()
            val item = desktopApps[pos]
            if (item.virtualType != null) openBuiltInPcApp(item.virtualType) else launchApp(item.packageName)
        }
        desktopGrid.setOnItemLongClickListener { _, _, pos, _ ->
            val item = desktopApps[pos]
            if (item.virtualType == null) showPinDialog(item)
            true
        }
    }

    private fun bindStartGrid() {
        startAppsGrid.adapter = AppGridAdapter(this, filteredApps)
        startAppsGrid.setOnItemClickListener { _, _, pos, _ ->
            closeOverlays()
            launchApp(filteredApps[pos].packageName)
        }
        startAppsGrid.setOnItemLongClickListener { _, _, pos, _ ->
            showPinDialog(filteredApps[pos])
            true
        }
    }

    private fun rebuildTaskbar() {
        taskbarPinnedRow.removeAllViews()
        val d = resources.displayMetrics.density
        val sizePx = (36 * d).toInt()
        val marginPx = (5 * d).toInt()

        val builtIns = listOf(
            Triple(R.drawable.ic_this_pc, "THIS_PC", "file_explorer"),
            Triple(R.drawable.ic_edge_pc, "EDGE_PC", "edge_pc"),
            Triple(R.drawable.ic_ms_store, "MS_STORE", "ms_store"),
            Triple(R.drawable.ic_chrome_pc, "CHROME_PC", "chrome_pc"),
            Triple(R.drawable.ic_notepad_pc, "NOTEPAD", "notepad_main"),
            Triple(R.drawable.ic_settings_win11, "WIN_SETTINGS", "win11_settings")
        )
        for ((iconRes, type, winId) in builtIns) {
            val isOpen = winManager.openWindows.any { it.id == winId || (type == "NOTEPAD" && it.id.startsWith("notepad_")) }
            val iv = ImageView(this).apply {
                setImageResource(iconRes)
                layoutParams = LinearLayout.LayoutParams(sizePx, sizePx).apply { marginEnd = marginPx }
                setPadding(5, 5, 5, 5)
                if (isOpen) setBackgroundResource(R.drawable.bg_tile_active)
                setOnClickListener {
                    val existing = winManager.openWindows.find { it.id == winId || (type == "NOTEPAD" && it.id.startsWith("notepad_")) }
                    if (existing != null) winManager.toggleFromTaskbar(existing) else openBuiltInPcApp(type)
                }
            }
            taskbarPinnedRow.addView(iv)
        }

        val knownIds = setOf("file_explorer", "edge_pc", "ms_store", "chrome_pc", "notepad_main", "win11_settings")
        for (win in winManager.openWindows) {
            if (win.id in knownIds) continue
            val pill = TextView(this).apply {
                text = win.shortTitle
                setTextColor(Color.WHITE)
                textSize = 10.5f
                setTypeface(null, Typeface.BOLD)
                gravity = Gravity.CENTER
                setBackgroundResource(if (win.isMinimized) R.drawable.bg_tile else R.drawable.bg_tile_active)
                setPadding((8 * d).toInt(), (4 * d).toInt(), (8 * d).toInt(), (4 * d).toInt())
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, (32 * d).toInt()).apply {
                    marginEnd = marginPx
                }
                setOnClickListener { winManager.toggleFromTaskbar(win) }
            }
            taskbarPinnedRow.addView(pill)
        }

        // Show currently opened / active Android apps on Taskbar with glowing indicator!
        for (app in activeAndroidApps) {
            val iv = ImageView(this).apply {
                setImageDrawable(app.icon)
                layoutParams = LinearLayout.LayoutParams(sizePx, sizePx).apply { marginEnd = marginPx }
                setPadding(4, 4, 4, 4)
                setBackgroundResource(R.drawable.bg_tile_active)
                setOnClickListener { closeOverlays(); launchApp(app.packageName) }
                setOnLongClickListener {
                    activeAndroidApps.removeAll { it.packageName == app.packageName }
                    rebuildTaskbar()
                    Toast.makeText(this@MainActivity, "Removed ${app.label} from Taskbar", Toast.LENGTH_SHORT).show()
                    true
                }
            }
            taskbarPinnedRow.addView(iv)
        }

        // Pinned Android apps (skip duplicates already in activeAndroidApps)
        val pinned = prefs.getTaskbarPinned()
        val activePkgs = activeAndroidApps.map { it.packageName }.toSet()
        val items = if (pinned.isNotEmpty()) {
            allApps.filter { pinned.contains(it.packageName) && it.packageName !in activePkgs }
        } else emptyList()

        for (app in items) {
            val iv = ImageView(this).apply {
                setImageDrawable(app.icon)
                layoutParams = LinearLayout.LayoutParams(sizePx, sizePx).apply { marginEnd = marginPx }
                setPadding(4, 4, 4, 4)
                setOnClickListener { closeOverlays(); launchApp(app.packageName) }
                setOnLongClickListener { showPinDialog(app); true }
            }
            taskbarPinnedRow.addView(iv)
        }
    }

    private fun showPinDialog(app: AppInfo) {
        val options = arrayOf(
            "Open in Floating Window",
            "Open Fullscreen",
            "Pin / Unpin on Desktop",
            "Pin / Unpin on Taskbar"
        )
        AlertDialog.Builder(this)
            .setTitle(app.label)
            .setItems(options) { _, which ->
                when (which) {
                    0 -> launchApp(app.packageName, forceFloating = true)
                    1 -> launchApp(app.packageName, forceFloating = false)
                    2 -> {
                        val added = prefs.toggleDesktopPin(app.packageName)
                        rebuildDesktop()
                        Toast.makeText(this, if (added) "Pinned to Desktop" else "Unpinned from Desktop", Toast.LENGTH_SHORT).show()
                    }
                    3 -> {
                        val added = prefs.toggleTaskbarPin(app.packageName)
                        rebuildTaskbar()
                        Toast.makeText(this, if (added) "Pinned to Taskbar" else "Unpinned from Taskbar", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .show()
    }

    private fun showPowerDialog() {
        val options = arrayOf(
            "Windows 11 Settings",
            "Enable Freeform Windows (Developer Options)",
            "Change Wallpaper",
            "Switch Default Launcher",
            "Android System Settings"
        )
        AlertDialog.Builder(this)
            .setTitle("Power & System")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> openBuiltInPcApp("WIN_SETTINGS")
                    1 -> safeStartActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS))
                    2 -> safeStartActivity(Intent(Intent.ACTION_SET_WALLPAPER))
                    3 -> safeStartActivity(Intent(Settings.ACTION_HOME_SETTINGS))
                    4 -> safeStartActivity(Intent(Settings.ACTION_SETTINGS))
                }
            }
            .show()
    }

    private fun launchApp(pkg: String, forceFloating: Boolean = floatingWindowMode) {
        val intent = packageManager.getLaunchIntentForPackage(pkg)
        if (intent == null) {
            Toast.makeText(this, "Cannot open app", Toast.LENGTH_SHORT).show()
            return
        }

        // Track active Android app on the bottom Windows 11 Taskbar!
        val appObj = allApps.find { it.packageName == pkg }
        if (appObj != null) {
            activeAndroidApps.removeAll { it.packageName == pkg }
            activeAndroidApps.add(0, appObj)
            if (activeAndroidApps.size > 6) activeAndroidApps.removeAt(activeAndroidApps.lastIndex)
            rebuildTaskbar()
        }

        // IMPORTANT: NO FLAG_ACTIVITY_LAUNCH_ADJACENT (that caused split-screen!).
        // Use clean NEW_TASK + Freeform windowing mode + centered bounds ON TOP of Desktop!
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        if (forceFloating) {
            try {
                val options = ActivityOptions.makeBasic()
                try {
                    val m = ActivityOptions::class.java.getMethod(
                        "setLaunchWindowingMode",
                        Int::class.javaPrimitiveType
                    )
                    m.invoke(options, 5) // WINDOWING_MODE_FREEFORM
                } catch (_: Exception) {}

                val dm = resources.displayMetrics
                val left = (dm.widthPixels * 0.08f).toInt()
                val top = (dm.heightPixels * 0.07f).toInt()
                val right = (dm.widthPixels * 0.92f).toInt()
                val bottom = (dm.heightPixels * 0.78f).toInt()
                options.launchBounds = Rect(left, top, right, bottom)

                startActivity(intent, options.toBundle())
                return
            } catch (_: Exception) {}
        }
        safeStartActivity(intent)
    }

    private fun safeStartActivity(intent: Intent): Boolean = try {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(intent)
        true
    } catch (_: Exception) {
        false
    }

    private fun updateClock() {
        val now = Date()
        tvClock.text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(now)
        tvDate.text = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault()).format(now)
    }

    private class AppGridAdapter(
        private val ctx: Context,
        private val items: List<AppInfo>
    ) : BaseAdapter() {
        override fun getCount(): Int = items.size
        override fun getItem(position: Int): Any = items[position]
        override fun getItemId(position: Int): Long = position.toLong()
        override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
            val view = convertView ?: LayoutInflater.from(ctx)
                .inflate(R.layout.item_app_icon, parent, false)
            val app = items[position]
            view.findViewById<ImageView>(R.id.ivIcon).setImageDrawable(app.icon)
            view.findViewById<TextView>(R.id.tvLabel).text = app.label
            return view
        }
    }
}
