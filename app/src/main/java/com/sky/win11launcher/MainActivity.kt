package com.sky.win11launcher

import android.app.AlertDialog
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.os.BatteryManager
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.os.StatFs
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.EditText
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
    private var torchOn = false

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
        try {
            unregisterReceiver(batteryReceiver)
        } catch (_: Exception) {}
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (startMenuPanel.visibility == View.VISIBLE || quickSettingsPanel.visibility == View.VISIBLE) {
            closeOverlays()
        }
    }

    private fun closeOverlays() {
        startMenuPanel.visibility = View.GONE
        quickSettingsPanel.visibility = View.GONE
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

        findViewById<View>(R.id.btnThisPcQuick).setOnClickListener {
            closeOverlays()
            showThisPcDialog()
        }

        findViewById<View>(R.id.btnSettingsFooter).setOnClickListener {
            closeOverlays()
            safeStartActivity(Intent(Settings.ACTION_SETTINGS))
        }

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
        findViewById<View>(R.id.tileDisplay).setOnClickListener {
            closeOverlays()
            safeStartActivity(Intent(Settings.ACTION_DISPLAY_SETTINGS))
        }
        findViewById<View>(R.id.tileSound).setOnClickListener {
            closeOverlays()
            safeStartActivity(Intent(Settings.ACTION_SOUND_SETTINGS))
        }
        findViewById<View>(R.id.tileAllSettings).setOnClickListener {
            closeOverlays()
            safeStartActivity(Intent(Settings.ACTION_SETTINGS))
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
                if (fromUser) {
                    am.setStreamVolume(AudioManager.STREAM_MUSIC, progress, 0)
                }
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
                filteredApps = if (q.isEmpty()) {
                    allApps
                } else {
                    allApps.filter { it.label.lowercase(Locale.ROOT).contains(q) }
                }
                bindStartGrid()
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun loadAllApps() {
        val pm = packageManager
        val intent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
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
        val winIcon = ContextCompat.getDrawable(this, R.drawable.ic_win11_logo)!!
        val list = mutableListOf<AppInfo>()
        list.add(AppInfo("This PC", "__THIS_PC__", winIcon, isVirtualThisPc = true))

        val pinned = prefs.getDesktopPinned()
        if (pinned.isEmpty()) {
            // Auto-populate first 7 common apps on Desktop for instant PC feel
            list.addAll(allApps.take(7))
        } else {
            list.addAll(allApps.filter { pinned.contains(it.packageName) })
        }
        desktopApps = list

        desktopGrid.adapter = AppGridAdapter(this, desktopApps)
        desktopGrid.setOnItemClickListener { _, _, pos, _ ->
            closeOverlays()
            val item = desktopApps[pos]
            if (item.isVirtualThisPc) showThisPcDialog() else launchApp(item.packageName)
        }
        desktopGrid.setOnItemLongClickListener { _, _, pos, _ ->
            val item = desktopApps[pos]
            if (!item.isVirtualThisPc) showPinDialog(item)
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
        val pinned = prefs.getTaskbarPinned()
        val items = if (pinned.isNotEmpty()) {
            allApps.filter { pinned.contains(it.packageName) }
        } else {
            allApps.take(5)
        }

        val sizePx = (36 * resources.displayMetrics.density).toInt()
        val marginPx = (6 * resources.displayMetrics.density).toInt()
        for (app in items) {
            val iv = ImageView(this).apply {
                setImageDrawable(app.icon)
                layoutParams = LinearLayout.LayoutParams(sizePx, sizePx).apply {
                    marginEnd = marginPx
                }
                setPadding(4, 4, 4, 4)
                setOnClickListener {
                    closeOverlays()
                    launchApp(app.packageName)
                }
                setOnLongClickListener {
                    showPinDialog(app)
                    true
                }
            }
            taskbarPinnedRow.addView(iv)
        }
    }

    private fun showPinDialog(app: AppInfo) {
        val options = arrayOf(
            "Pin / Unpin on Desktop",
            "Pin / Unpin on Taskbar",
            "Open App"
        )
        AlertDialog.Builder(this)
            .setTitle(app.label)
            .setItems(options) { _, which ->
                when (which) {
                    0 -> {
                        val added = prefs.toggleDesktopPin(app.packageName)
                        rebuildDesktop()
                        Toast.makeText(
                            this,
                            if (added) "Pinned to Desktop" else "Unpinned from Desktop",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    1 -> {
                        val added = prefs.toggleTaskbarPin(app.packageName)
                        rebuildTaskbar()
                        Toast.makeText(
                            this,
                            if (added) "Pinned to Taskbar" else "Unpinned from Taskbar",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    2 -> launchApp(app.packageName)
                }
            }
            .show()
    }

    private fun showThisPcDialog() {
        val stat = StatFs(Environment.getDataDirectory().path)
        val totalGb = stat.totalBytes / (1024.0 * 1024.0 * 1024.0)
        val availGb = stat.availableBytes / (1024.0 * 1024.0 * 1024.0)
        val usedGb = totalGb - availGb

        val msg = String.format(
            Locale.US,
            "Device: POCO M6 Pro 5G (sky)\nOS: Infinity-X Android 17 (Win11 UI)\n\nLocal Disk (C:)\nUsed: %.1f GB / %.1f GB\nFree: %.1f GB",
            usedGb, totalGb, availGb
        )
        AlertDialog.Builder(this)
            .setTitle("This PC")
            .setMessage(msg)
            .setPositiveButton("Open Files") { _, _ ->
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setType("resource/folder")
                }
                if (!safeStartActivity(intent)) {
                    safeStartActivity(Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS))
                }
            }
            .setNegativeButton("Close", null)
            .show()
    }

    private fun showPowerDialog() {
        val options = arrayOf(
            "Change Wallpaper",
            "Switch Default Launcher",
            "Developer Options (Desktop/Freeform Mode)",
            "System Settings"
        )
        AlertDialog.Builder(this)
            .setTitle("Power & System")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> safeStartActivity(Intent(Intent.ACTION_SET_WALLPAPER))
                    1 -> safeStartActivity(Intent(Settings.ACTION_HOME_SETTINGS))
                    2 -> safeStartActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS))
                    3 -> safeStartActivity(Intent(Settings.ACTION_SETTINGS))
                }
            }
            .show()
    }

    private fun launchApp(pkg: String) {
        val intent = packageManager.getLaunchIntentForPackage(pkg)
        if (intent != null) {
            safeStartActivity(intent)
        } else {
            Toast.makeText(this, "Cannot open app", Toast.LENGTH_SHORT).show()
        }
    }

    private fun safeStartActivity(intent: Intent): Boolean {
        return try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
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
