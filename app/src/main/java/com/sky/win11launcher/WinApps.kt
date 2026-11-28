package com.sky.win11launcher

import android.annotation.SuppressLint
import android.app.ActivityManager
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import java.io.File
import java.util.Locale

data class WinWindowEntry(
    val id: String,
    val shortTitle: String,
    val rootView: View,
    var isMinimized: Boolean = false,
    var isMaximized: Boolean = false,
    var savedX: Float = 0f,
    var savedY: Float = 0f,
    var savedW: Int = 0,
    var savedH: Int = 0
)

class WinWindowManager(
    private val context: Context,
    private val container: FrameLayout,
    private val onWindowsChanged: () -> Unit
) {
    val openWindows = mutableListOf<WinWindowEntry>()
    private val d = context.resources.displayMetrics.density

    private fun dp(v: Int): Int = (v * d).toInt()

    fun openOrFocus(id: String, title: String, shortTitle: String, contentBuilder: (WinWindowEntry) -> View) {
        val existing = openWindows.find { it.id == id }
        if (existing != null) {
            existing.isMinimized = false
            existing.rootView.visibility = View.VISIBLE
            existing.rootView.bringToFront()
            onWindowsChanged()
            return
        }

        val dm = context.resources.displayMetrics
        val winW = (dm.widthPixels * 0.92f).toInt()
        val winH = (dm.heightPixels * 0.66f).toInt()
        val offset = (openWindows.size % 4) * dp(16)
        val startX = ((dm.widthPixels - winW) / 2f) + offset * 0.25f
        val startY = dp(20).toFloat() + offset

        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            elevation = dp(18).toFloat()
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#F51B212C"))
                cornerRadius = dp(12).toFloat()
                setStroke(dp(1), Color.parseColor("#4460CDFF"))
            }
            clipToOutline = true
        }

        val entry = WinWindowEntry(
            id = id,
            shortTitle = shortTitle,
            rootView = card,
            savedX = startX,
            savedY = startY,
            savedW = winW,
            savedH = winH
        )

        val titleBar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.parseColor("#FF131822"))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(38))
            setPadding(dp(12), 0, dp(4), 0)
        }

        val tvTitle = TextView(context).apply {
            text = title
            setTextColor(Color.WHITE)
            textSize = 12.5f
            setTypeface(null, Typeface.BOLD)
            maxLines = 1
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        fun makeWinBtn(symbol: String, bgHex: String, onClick: () -> Unit): TextView {
            return TextView(context).apply {
                text = symbol
                setTextColor(Color.WHITE)
                textSize = 14f
                gravity = Gravity.CENTER
                setTypeface(null, Typeface.BOLD)
                setBackgroundColor(Color.parseColor(bgHex))
                layoutParams = LinearLayout.LayoutParams(dp(36), dp(30)).apply { marginStart = dp(2) }
                setOnClickListener { onClick() }
            }
        }

        titleBar.addView(tvTitle)
        titleBar.addView(makeWinBtn("—", "#22FFFFFF") {
            entry.isMinimized = true
            card.visibility = View.GONE
            onWindowsChanged()
        })
        titleBar.addView(makeWinBtn("□", "#22FFFFFF") { toggleMaximize(entry) })
        titleBar.addView(makeWinBtn("×", "#CCE81123") {
            container.removeView(card)
            openWindows.remove(entry)
            onWindowsChanged()
        })

        var dX = 0f
        var dY = 0f
        titleBar.setOnTouchListener { _, ev ->
            card.bringToFront()
            if (entry.isMaximized) return@setOnTouchListener false
            when (ev.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    dX = card.x - ev.rawX
                    dY = card.y - ev.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    card.x = (ev.rawX + dX).coerceIn(-winW * 0.5f, dm.widthPixels - dp(80).toFloat())
                    card.y = (ev.rawY + dY).coerceIn(0f, dm.heightPixels - dp(120).toFloat())
                    entry.savedX = card.x
                    entry.savedY = card.y
                    true
                }
                else -> false
            }
        }

        card.setOnClickListener { card.bringToFront() }
        card.addView(titleBar)

        val contentHolder = FrameLayout(context).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
        }
        contentHolder.addView(contentBuilder(entry))
        card.addView(contentHolder)

        card.layoutParams = FrameLayout.LayoutParams(winW, winH)
        card.x = startX
        card.y = startY

        container.addView(card)
        card.bringToFront()
        openWindows.add(entry)
        onWindowsChanged()
    }

    private fun toggleMaximize(entry: WinWindowEntry) {
        val card = entry.rootView
        if (!entry.isMaximized) {
            entry.savedX = card.x
            entry.savedY = card.y
            entry.savedW = card.layoutParams.width
            entry.savedH = card.layoutParams.height
            card.layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            card.x = 0f
            card.y = 0f
            entry.isMaximized = true
        } else {
            card.layoutParams = FrameLayout.LayoutParams(entry.savedW, entry.savedH)
            card.x = entry.savedX
            card.y = entry.savedY
            entry.isMaximized = false
        }
        card.bringToFront()
    }

    fun toggleFromTaskbar(entry: WinWindowEntry) {
        if (entry.isMinimized) {
            entry.isMinimized = false
            entry.rootView.visibility = View.VISIBLE
            entry.rootView.bringToFront()
        } else {
            entry.isMinimized = true
            entry.rootView.visibility = View.GONE
        }
        onWindowsChanged()
    }

    fun closeTop(): Boolean {
        if (openWindows.isEmpty()) return false
        val top = openWindows.last()
        container.removeView(top.rootView)
        openWindows.remove(top)
        onWindowsChanged()
        return true
    }

    private fun openSys(action: String) {
        try {
            val i = Intent(action).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            context.startActivity(i)
        } catch (_: Exception) {
            Toast.makeText(context, "Setting unavailable", Toast.LENGTH_SHORT).show()
        }
    }

    // ==================== 1. WINDOWS 11 FILE EXPLORER (THIS PC) ====================
    fun openFileExplorer(onOpenTextInNotepad: (File) -> Unit) {
        openOrFocus("file_explorer", "This PC — File Explorer", "This PC") {
            buildFileExplorerView(onOpenTextInNotepad)
        }
    }

    private fun buildFileExplorerView(onOpenTextInNotepad: (File) -> Unit): View {
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#FF191F2A"))
            layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        }

        val sdRoot = Environment.getExternalStorageDirectory()
        var currentDir: File? = null

        val topBar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.parseColor("#FF202736"))
            setPadding(dp(8), dp(6), dp(8), dp(6))
        }

        val tvPath = TextView(context).apply {
            text = "This PC"
            setTextColor(Color.parseColor("#DDE8F8"))
            textSize = 11.5f
            setPadding(dp(8), dp(4), dp(8), dp(4))
            setBackgroundColor(Color.parseColor("#FF141923"))
            maxLines = 1
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(6); marginEnd = dp(6)
            }
        }

        val listContainer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(8), dp(8), dp(8))
        }

        lateinit var renderDir: (File?) -> Unit

        val btnBack = TextView(context).apply {
            text = "←"
            setTextColor(Color.WHITE)
            textSize = 14f
            setPadding(dp(8), dp(4), dp(8), dp(4))
            setBackgroundColor(Color.parseColor("#33FFFFFF"))
            setOnClickListener {
                val cur = currentDir ?: return@setOnClickListener
                if (cur.absolutePath == sdRoot.absolutePath) renderDir(null)
                else renderDir(cur.parentFile ?: sdRoot)
            }
        }

        val btnNewFolder = TextView(context).apply {
            text = "+ Folder"
            setTextColor(Color.parseColor("#60CDFF"))
            textSize = 11f
            setPadding(dp(8), dp(4), dp(8), dp(4))
            setBackgroundColor(Color.parseColor("#2260CDFF"))
            setOnClickListener {
                val targetDir = currentDir ?: sdRoot
                val input = EditText(context).apply { hint = "New Folder Name" }
                AlertDialog.Builder(context)
                    .setTitle("Create New Folder")
                    .setView(input)
                    .setPositiveButton("Create") { _, _ ->
                        val name = input.text.toString().trim()
                        if (name.isNotEmpty()) {
                            val ok = File(targetDir, name).mkdirs()
                            Toast.makeText(context, if (ok) "Folder created" else "Storage permission needed", Toast.LENGTH_SHORT).show()
                            renderDir(targetDir)
                        }
                    }
                    .setNegativeButton("Cancel", null)
                    .show()
            }
        }

        topBar.addView(btnBack)
        topBar.addView(tvPath)
        topBar.addView(btnNewFolder)
        root.addView(topBar)

        val body = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
        }

        val sidebar = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#FF141923"))
            layoutParams = LinearLayout.LayoutParams(dp(96), LinearLayout.LayoutParams.MATCH_PARENT)
            setPadding(dp(6), dp(8), dp(6), dp(8))
        }

        val scroll = ScrollView(context).apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
        }
        scroll.addView(listContainer)

        body.addView(sidebar)
        body.addView(scroll)
        root.addView(body)

        fun addSideItem(label: String, dir: File?) {
            sidebar.addView(TextView(context).apply {
                text = label
                setTextColor(Color.parseColor("#CFD8DC"))
                textSize = 11.5f
                setPadding(dp(6), dp(8), dp(6), dp(8))
                setOnClickListener { renderDir(dir) }
            })
        }

        addSideItem("💻 This PC", null)
        addSideItem("📥 Downloads", File(sdRoot, "Download"))
        addSideItem("📄 Documents", File(sdRoot, "Documents"))
        addSideItem("🖼 Pictures", File(sdRoot, "Pictures"))
        addSideItem("🎵 Music", File(sdRoot, "Music"))
        addSideItem("💾 Local (C:)", sdRoot)

        renderDir = { dir ->
            currentDir = dir
            listContainer.removeAllViews()

            if (Build.VERSION.SDK_INT >= 30 && !Environment.isExternalStorageManager()) {
                listContainer.addView(TextView(context).apply {
                    text = "⚠ Tap here to allow Full Storage Access"
                    setTextColor(Color.WHITE)
                    textSize = 11.5f
                    setBackgroundColor(Color.parseColor("#FF0078D4"))
                    setPadding(dp(10), dp(8), dp(10), dp(8))
                    setOnClickListener {
                        try {
                            context.startActivity(Intent(
                                Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                                Uri.parse("package:${context.packageName}")
                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        } catch (_: Exception) {
                            openSys(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                        }
                    }
                })
            }

            if (dir == null) {
                tvPath.text = "This PC"
                val stat = StatFs(Environment.getDataDirectory().path)
                val totalGb = stat.totalBytes / (1024.0 * 1024.0 * 1024.0)
                val availGb = stat.availableBytes / (1024.0 * 1024.0 * 1024.0)
                val usedGb = totalGb - availGb
                val pct = ((usedGb / totalGb) * 100).toInt().coerceIn(1, 100)

                val driveCard = LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    setBackgroundColor(Color.parseColor("#FF222A3A"))
                    setPadding(dp(12), dp(12), dp(12), dp(12))
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { topMargin = dp(8) }
                    setOnClickListener { renderDir(sdRoot) }
                }

                driveCard.addView(TextView(context).apply {
                    text = "💾  Local Disk (C:) — Internal Storage"
                    setTextColor(Color.WHITE)
                    textSize = 13f
                    setTypeface(null, Typeface.BOLD)
                })
                driveCard.addView(ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal).apply {
                    max = 100
                    progress = pct
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(14)).apply {
                        topMargin = dp(8); bottomMargin = dp(4)
                    }
                })
                driveCard.addView(TextView(context).apply {
                    text = String.format(Locale.US, "%.1f GB free of %.1f GB  (Tap to open C:\\)", availGb, totalGb)
                    setTextColor(Color.parseColor("#90CAF9"))
                    textSize = 11f
                })
                listContainer.addView(driveCard)
            } else {
                val rel = dir.absolutePath.replace(sdRoot.absolutePath, "C:")
                tvPath.text = if (rel.isEmpty()) "C:\\" else rel.replace("/", "\\")
                val files = dir.listFiles()?.sortedWith(
                    compareBy<File> { !it.isDirectory }.thenBy { it.name.lowercase(Locale.ROOT) }
                ) ?: emptyList()

                if (files.isEmpty()) {
                    listContainer.addView(TextView(context).apply {
                        text = "This folder is empty."
                        setTextColor(Color.parseColor("#90A4AE"))
                        textSize = 12f
                        setPadding(dp(8), dp(16), dp(8), dp(8))
                    })
                } else {
                    for (f in files.take(150)) {
                        val row = LinearLayout(context).apply {
                            orientation = LinearLayout.HORIZONTAL
                            gravity = Gravity.CENTER_VERTICAL
                            setPadding(dp(8), dp(8), dp(8), dp(8))
                            setOnClickListener {
                                if (f.isDirectory) {
                                    renderDir(f)
                                } else {
                                    val ext = f.extension.lowercase(Locale.ROOT)
                                    if (ext in listOf("txt", "md", "json", "xml", "log", "kt", "java", "py", "sh", "prop", "cfg")) {
                                        onOpenTextInNotepad(f)
                                    } else {
                                        Toast.makeText(context, "${f.name} (${formatSize(f.length())})", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        }
                        row.addView(TextView(context).apply {
                            text = if (f.isDirectory) "📁  ${f.name}" else "📄  ${f.name}"
                            setTextColor(Color.WHITE)
                            textSize = 12f
                            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                        })
                        if (!f.isDirectory) {
                            row.addView(TextView(context).apply {
                                text = formatSize(f.length())
                                setTextColor(Color.parseColor("#90A4AE"))
                                textSize = 10.5f
                            })
                        }
                        listContainer.addView(row)
                    }
                }
            }
        }

        renderDir(null)
        return root
    }

    private fun formatSize(bytes: Long): String = when {
        bytes >= 1024 * 1024 -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
        bytes >= 1024 -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
        else -> "$bytes B"
    }

    // ==================== 2. CHROME PC & MICROSOFT EDGE PC BROWSERS ====================
    fun openChromeBrowser(initialUrl: String = "https://www.google.com") {
        openPcBrowser(
            id = "chrome_pc",
            title = "Chrome — Windows 11 Desktop",
            shortTitle = "Chrome",
            initialUrl = initialUrl,
            searchPrefix = "https://www.google.com/search?q=",
            userAgent = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Safari/537.36",
            barColor = "#FF292A2D"
        )
    }

    fun openEdgeBrowser(initialUrl: String = "https://www.bing.com") {
        openPcBrowser(
            id = "edge_pc",
            title = "Microsoft Edge — Windows 11",
            shortTitle = "Edge",
            initialUrl = initialUrl,
            searchPrefix = "https://www.bing.com/search?q=",
            userAgent = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Safari/537.36 Edg/130.0.0.0",
            barColor = "#FF1C2736"
        )
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun openPcBrowser(
        id: String,
        title: String,
        shortTitle: String,
        initialUrl: String,
        searchPrefix: String,
        userAgent: String,
        barColor: String
    ) {
        openOrFocus(id, title, shortTitle) {
            val root = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundColor(Color.parseColor("#FF202124"))
                layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            }

            val bar = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setBackgroundColor(Color.parseColor(barColor))
                setPadding(dp(6), dp(5), dp(6), dp(5))
            }

            val etUrl = EditText(context).apply {
                setText(initialUrl)
                setTextColor(Color.WHITE)
                setHintTextColor(Color.parseColor("#9AA0A6"))
                hint = "Search or enter web address"
                textSize = 12f
                isSingleLine = true
                imeOptions = EditorInfo.IME_ACTION_GO
                setBackgroundColor(Color.parseColor("#FF14171E"))
                setPadding(dp(10), dp(6), dp(10), dp(6))
                layoutParams = LinearLayout.LayoutParams(0, dp(34), 1f).apply {
                    marginStart = dp(4); marginEnd = dp(4)
                }
            }

            val webView = WebView(context).apply {
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.useWideViewPort = true
                settings.loadWithOverviewMode = true
                settings.builtInZoomControls = true
                settings.displayZoomControls = false
                settings.userAgentString = userAgent
                webChromeClient = WebChromeClient()
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        if (url != null) etUrl.setText(url)
                    }
                }
            }

            fun navigate(raw: String) {
                val q = raw.trim()
                val url = when {
                    q.startsWith("http://") || q.startsWith("https://") -> q
                    q.contains(".") && !q.contains(" ") -> "https://$q"
                    else -> "$searchPrefix${Uri.encode(q)}"
                }
                webView.loadUrl(url)
            }

            fun navBtn(txt: String, onClick: () -> Unit): TextView = TextView(context).apply {
                text = txt
                setTextColor(Color.WHITE)
                textSize = 14f
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(dp(30), dp(32))
                setOnClickListener { onClick() }
            }

            bar.addView(navBtn("←") { if (webView.canGoBack()) webView.goBack() })
            bar.addView(navBtn("→") { if (webView.canGoForward()) webView.goForward() })
            bar.addView(navBtn("↻") { webView.reload() })
            bar.addView(etUrl)
            bar.addView(navBtn("Go") { navigate(etUrl.text.toString()) })

            // Quick Bookmarks Strip (Microsoft Edge / Chrome PC style)
            val bookmarks = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                setBackgroundColor(Color.parseColor("#FF161B24"))
                setPadding(dp(8), dp(4), dp(8), dp(4))
            }
            listOf(
                "Google" to "https://www.google.com",
                "Bing" to "https://www.bing.com",
                "YouTube" to "https://www.youtube.com",
                "GitHub" to "https://github.com"
            ).forEach { (name, link) ->
                bookmarks.addView(TextView(context).apply {
                    text = name
                    setTextColor(Color.parseColor("#90CAF9"))
                    textSize = 10.5f
                    setPadding(dp(8), dp(3), dp(8), dp(3))
                    setOnClickListener { webView.loadUrl(link) }
                })
            }

            etUrl.setOnEditorActionListener { _, actionId, _ ->
                if (actionId == EditorInfo.IME_ACTION_GO || actionId == EditorInfo.IME_ACTION_DONE) {
                    navigate(etUrl.text.toString()); true
                } else false
            }

            root.addView(bar)
            root.addView(bookmarks)
            root.addView(webView)
            webView.loadUrl(initialUrl)
            root
        }
    }

    // ==================== 3. WINDOWS 11 NOTEPAD ====================
    fun openNotepad(fileToOpen: File? = null) {
        val winId = if (fileToOpen != null) "notepad_${fileToOpen.name}" else "notepad_main"
        val title = if (fileToOpen != null) "Notepad — ${fileToOpen.name}" else "Notepad — Untitled.txt"
        openOrFocus(winId, title, "Notepad") {
            val root = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundColor(Color.parseColor("#FF1C1F26"))
                layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            }

            var currentFile = fileToOpen
            var fontSize = 13.5f

            val menuBar = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setBackgroundColor(Color.parseColor("#FF242936"))
                setPadding(dp(8), dp(4), dp(8), dp(4))
            }

            val editor = EditText(context).apply {
                gravity = Gravity.TOP or Gravity.START
                setBackgroundColor(Color.parseColor("#FF181B22"))
                setTextColor(Color.parseColor("#ECEFF4"))
                setHintTextColor(Color.parseColor("#6690A4AE"))
                hint = "Start typing in Windows 11 Notepad..."
                textSize = fontSize
                typeface = Typeface.MONOSPACE
                setPadding(dp(12), dp(10), dp(12), dp(10))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
            }

            val statusBar = TextView(context).apply {
                text = "Ln 1  |  0 chars  |  UTF-8  |  Windows (CRLF)"
                setTextColor(Color.parseColor("#90A4AE"))
                textSize = 10.5f
                setBackgroundColor(Color.parseColor("#FF141821"))
                setPadding(dp(10), dp(5), dp(10), dp(5))
            }

            if (fileToOpen != null && fileToOpen.exists()) {
                try { editor.setText(fileToOpen.readText()) } catch (_: Exception) {}
            }

            editor.addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    val txt = s?.toString() ?: ""
                    val lines = txt.count { it == '\n' } + 1
                    statusBar.text = "Ln $lines  |  ${txt.length} chars  |  UTF-8  |  Windows (CRLF)"
                }
                override fun afterTextChanged(s: Editable?) {}
            })

            fun menuBtn(label: String, onClick: () -> Unit): TextView = TextView(context).apply {
                text = label
                setTextColor(Color.WHITE)
                textSize = 11.5f
                setPadding(dp(10), dp(5), dp(10), dp(5))
                setOnClickListener { onClick() }
            }

            menuBar.addView(menuBtn("New") { currentFile = null; editor.setText("") })
            menuBar.addView(menuBtn("Save") {
                val input = EditText(context).apply { setText(currentFile?.name ?: "Note.txt") }
                AlertDialog.Builder(context)
                    .setTitle("Save to Documents")
                    .setView(input)
                    .setPositiveButton("Save") { _, _ ->
                        val fname = input.text.toString().trim().ifEmpty { "Note.txt" }
                        try {
                            val docs = File(Environment.getExternalStorageDirectory(), "Documents")
                            docs.mkdirs()
                            val outFile = File(docs, fname)
                            outFile.writeText(editor.text.toString())
                            currentFile = outFile
                            Toast.makeText(context, "Saved: Documents/$fname", Toast.LENGTH_SHORT).show()
                        } catch (_: Exception) {
                            Toast.makeText(context, "Allow Storage Access in This PC first", Toast.LENGTH_LONG).show()
                        }
                    }
                    .setNegativeButton("Cancel", null)
                    .show()
            })
            menuBar.addView(menuBtn("A-") { fontSize = (fontSize - 1.5f).coerceAtLeast(9f); editor.textSize = fontSize })
            menuBar.addView(menuBtn("A+") { fontSize = (fontSize + 1.5f).coerceAtMost(26f); editor.textSize = fontSize })
            menuBar.addView(menuBtn("Clear") { editor.setText("") })

            root.addView(menuBar)
            root.addView(editor)
            root.addView(statusBar)
            root
        }
    }

    // ==================== 4. FULL WINDOWS 11 SETTINGS APP ====================
    fun openWindowsSettings(
        isFloatingModeOn: () -> Boolean,
        onToggleFloatingMode: (Boolean) -> Unit
    ) {
        openOrFocus("win11_settings", "Settings — Windows 11", "Settings") {
            val root = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                setBackgroundColor(Color.parseColor("#FF181D27"))
                layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            }

            val sidebar = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundColor(Color.parseColor("#FF121720"))
                layoutParams = LinearLayout.LayoutParams(dp(110), LinearLayout.LayoutParams.MATCH_PARENT)
                setPadding(dp(6), dp(10), dp(6), dp(10))
            }

            // Windows 11 Account Header in Sidebar
            sidebar.addView(TextView(context).apply {
                text = "Sky PC"
                setTextColor(Color.WHITE)
                textSize = 13f
                setTypeface(null, Typeface.BOLD)
                setPadding(dp(6), dp(2), dp(6), 0)
            })
            sidebar.addView(TextView(context).apply {
                text = "POCO M6 Pro 5G"
                setTextColor(Color.parseColor("#60CDFF"))
                textSize = 9.5f
                setPadding(dp(6), 0, dp(6), dp(12))
            })

            val rightScroll = ScrollView(context).apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
            }
            val rightContent = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(12), dp(12), dp(12), dp(16))
            }
            rightScroll.addView(rightContent)

            fun addHeader(title: String) {
                rightContent.addView(TextView(context).apply {
                    text = title
                    setTextColor(Color.WHITE)
                    textSize = 17f
                    setTypeface(null, Typeface.BOLD)
                    setPadding(0, 0, 0, dp(10))
                })
            }

            fun addCard(title: String, subtitle: String, onClick: () -> Unit) {
                val card = LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    background = GradientDrawable().apply {
                        setColor(Color.parseColor("#FF222938"))
                        cornerRadius = dp(8).toFloat()
                        setStroke(dp(1), Color.parseColor("#22FFFFFF"))
                    }
                    setPadding(dp(12), dp(10), dp(12), dp(10))
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { bottomMargin = dp(8) }
                    setOnClickListener { onClick() }
                }
                card.addView(TextView(context).apply {
                    text = title
                    setTextColor(Color.WHITE)
                    textSize = 12.5f
                    setTypeface(null, Typeface.BOLD)
                })
                card.addView(TextView(context).apply {
                    text = subtitle
                    setTextColor(Color.parseColor("#9FB0C4"))
                    textSize = 10.5f
                    setPadding(0, dp(2), 0, 0)
                })
                rightContent.addView(card)
            }

            fun renderSection(section: String) {
                rightContent.removeAllViews()
                when (section) {
                    "System" -> {
                        addHeader("System")
                        addCard("🖥  Display", "Brightness, dark mode, screen timeout, refresh rate") { openSys(Settings.ACTION_DISPLAY_SETTINGS) }
                        addCard("🔊  Sound", "Volume levels, ringtones, notifications") { openSys(Settings.ACTION_SOUND_SETTINGS) }
                        addCard("🔋  Power & Battery", "Battery usage, charging & power saver") { openSys(Intent.ACTION_POWER_USAGE_SUMMARY) }
                        addCard("💾  Storage", "Internal storage, files & cleanup") { openSys(Settings.ACTION_INTERNAL_STORAGE_SETTINGS) }
                        addCard("🪟  Multitasking (Freeform Windows)", "Enable PC floating windows in Developer Options") { openSys(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS) }

                        // Live Media Volume Slider inside Settings!
                        val volCard = LinearLayout(context).apply {
                            orientation = LinearLayout.VERTICAL
                            setBackgroundColor(Color.parseColor("#FF222938"))
                            setPadding(dp(12), dp(10), dp(12), dp(10))
                        }
                        volCard.addView(TextView(context).apply {
                            text = "Quick Media Volume"
                            setTextColor(Color.WHITE)
                            textSize = 12f
                            setTypeface(null, Typeface.BOLD)
                        })
                        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                        volCard.addView(SeekBar(context).apply {
                            max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                            progress = am.getStreamVolume(AudioManager.STREAM_MUSIC)
                            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                                override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) {
                                    if (fromUser) am.setStreamVolume(AudioManager.STREAM_MUSIC, p, 0)
                                }
                                override fun onStartTrackingTouch(s: SeekBar?) {}
                                override fun onStopTrackingTouch(s: SeekBar?) {}
                            })
                        })
                        rightContent.addView(volCard)
                    }
                    "Network" -> {
                        addHeader("Network & internet")
                        addCard("📶  Wi-Fi", "Connect, manage known networks") { openSys(Settings.ACTION_WIFI_SETTINGS) }
                        addCard("📡  Mobile Network & 5G", "SIM cards, mobile data, roaming") { openSys(Settings.ACTION_DATA_ROAMING_SETTINGS) }
                        addCard("✈  Airplane Mode & Hotspot", "Wireless & tethering settings") { openSys(Settings.ACTION_WIRELESS_SETTINGS) }
                        addCard("🔒  VPN & Private DNS", "Network security & VPN profiles") { openSys(Settings.ACTION_VPN_SETTINGS) }
                    }
                    "Bluetooth" -> {
                        addHeader("Bluetooth & devices")
                        addCard("🔵  Bluetooth", "Pair headphones, mouse, keyboard") { openSys(Settings.ACTION_BLUETOOTH_SETTINGS) }
                        addCard("🔌  USB & Connected Devices", "File transfer, OTG, cast screen") { openSys(Settings.ACTION_CAST_SETTINGS) }
                        addCard("⌨  Keyboard & Language", "On-screen & physical keyboard settings") { openSys(Settings.ACTION_INPUT_METHOD_SETTINGS) }
                    }
                    "Personalization" -> {
                        addHeader("Personalization")
                        addCard("🖼  Background & Wallpaper", "Pick Windows 11 Bloom or custom wallpaper") { openSys(Intent.ACTION_SET_WALLPAPER) }

                        // Live Floating Window Mode Toggle Switch
                        val swRow = LinearLayout(context).apply {
                            orientation = LinearLayout.HORIZONTAL
                            gravity = Gravity.CENTER_VERTICAL
                            setBackgroundColor(Color.parseColor("#FF222938"))
                            setPadding(dp(12), dp(10), dp(12), dp(10))
                            layoutParams = LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT,
                                LinearLayout.LayoutParams.WRAP_CONTENT
                            ).apply { bottomMargin = dp(8) }
                        }
                        swRow.addView(TextView(context).apply {
                            text = "Launch Android Apps in Floating Window"
                            setTextColor(Color.WHITE)
                            textSize = 12f
                            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                        })
                        swRow.addView(Switch(context).apply {
                            isChecked = isFloatingModeOn()
                            setOnCheckedChangeListener { _, checked -> onToggleFloatingMode(checked) }
                        })
                        rightContent.addView(swRow)

                        addCard("🏠  Default Home / Desktop", "Set Windows 11 Desktop as permanent default") { openSys(Settings.ACTION_HOME_SETTINGS) }
                        addCard("🔐  Lock Screen & Security", "PIN, fingerprint, screen lock") { openSys(Settings.ACTION_SECURITY_SETTINGS) }
                    }
                    "Apps" -> {
                        addHeader("Apps")
                        addCard("📦  Installed Apps", "Uninstall, clear cache, permissions") { openSys(Settings.ACTION_APPLICATION_SETTINGS) }
                        addCard("⚙  Default Apps", "Browser, Home app, Phone, SMS") { openSys(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS) }
                        addCard("🔔  Notifications", "Manage app notifications & badges") { openSys(Settings.ACTION_ALL_APPS_NOTIFICATION_SETTINGS) }
                        addCard("📂  All Files Access", "Grant File Explorer & Notepad storage access") { openSys(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION) }
                    }
                    "About" -> {
                        addHeader("About Windows 11 (Sky)")
                        val stat = StatFs(Environment.getDataDirectory().path)
                        val totalGb = stat.totalBytes / (1024.0 * 1024.0 * 1024.0)
                        val availGb = stat.availableBytes / (1024.0 * 1024.0 * 1024.0)
                        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
                        val mi = ActivityManager.MemoryInfo()
                        am.getMemoryInfo(mi)
                        val ramGb = mi.totalMem / (1024.0 * 1024.0 * 1024.0)

                        addCard(
                            "Device Specifications",
                            "Device name: POCO M6 Pro 5G (${Build.DEVICE})\n" +
                                "Model: ${Build.MODEL}\n" +
                                "Processor: Qualcomm Snapdragon 4 Gen 2\n" +
                                String.format(Locale.US, "Installed RAM: %.1f GB\n", ramGb) +
                                String.format(Locale.US, "Storage: %.1f GB free / %.1f GB", availGb, totalGb)
                        ) {}
                        addCard(
                            "Windows / ROM Specifications",
                            "Edition: Windows 11 Desktop UI (Sky)\n" +
                                "Base OS: Infinity-X Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})\n" +
                                "Security Patch: ${Build.VERSION.SECURITY_PATCH}\n" +
                                "Build: ${Build.DISPLAY}"
                        ) {}
                        addCard("🛠  Open Full Android Settings", "Jump to native system settings") { openSys(Settings.ACTION_SETTINGS) }
                    }
                }
            }

            val navItems = listOf(
                "System" to "🖥 System",
                "Network" to "📶 Network",
                "Bluetooth" to "🔵 Bluetooth",
                "Personalization" to "🎨 Personalize",
                "Apps" to "📦 Apps",
                "About" to "ℹ About"
            )
            for ((key, label) in navItems) {
                sidebar.addView(TextView(context).apply {
                    text = label
                    setTextColor(Color.parseColor("#DDE8F8"))
                    textSize = 11.5f
                    setPadding(dp(8), dp(10), dp(8), dp(10))
                    setOnClickListener { renderSection(key) }
                })
            }

            root.addView(sidebar)
            root.addView(rightScroll)
            renderSection("System")
            root
        }
    }
}
