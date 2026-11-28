package com.sky.win11launcher

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.io.BufferedReader
import java.io.InputStreamReader
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class WinExtraApps(
    private val context: Context,
    private val wm: WinWindowManager
) {
    private val d = context.resources.displayMetrics.density
    private fun dp(v: Int): Int = (v * d).toInt()

    // ==================== MICROSOFT STORE ====================
    fun openMicrosoftStore() {
        wm.openOrFocus("ms_store", "Microsoft Store — Windows 11", "Store") {
            val root = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundColor(Color.parseColor("#FF181D27"))
                layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            }

            // Store Search Header
            val topBar = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setBackgroundColor(Color.parseColor("#FF121720"))
                setPadding(dp(10), dp(8), dp(10), dp(8))
            }

            val etSearch = EditText(context).apply {
                hint = "Search apps, games, movies..."
                setTextColor(Color.WHITE)
                setHintTextColor(Color.parseColor("#8FA3B8"))
                textSize = 12f
                isSingleLine = true
                imeOptions = EditorInfo.IME_ACTION_SEARCH
                setBackgroundColor(Color.parseColor("#FF222938"))
                setPadding(dp(10), dp(6), dp(10), dp(6))
                layoutParams = LinearLayout.LayoutParams(0, dp(34), 1f).apply { marginEnd = dp(6) }
            }

            fun openPlaySearch(query: String) {
                try {
                    val i = Intent(Intent.ACTION_VIEW, Uri.parse("market://search?q=${Uri.encode(query)}"))
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(i)
                } catch (_: Exception) {
                    wm.openEdgeBrowser("https://play.google.com/store/search?q=${Uri.encode(query)}")
                }
            }

            fun openPlayApp(pkg: String) {
                try {
                    val i = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg"))
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(i)
                } catch (_: Exception) {
                    wm.openEdgeBrowser("https://play.google.com/store/apps/details?id=$pkg")
                }
            }

            val btnGo = TextView(context).apply {
                text = "Search"
                setTextColor(Color.WHITE)
                textSize = 11.5f
                setTypeface(null, Typeface.BOLD)
                setBackgroundColor(Color.parseColor("#FF0078D4"))
                setPadding(dp(12), dp(7), dp(12), dp(7))
                setOnClickListener {
                    val q = etSearch.text.toString().trim()
                    if (q.isNotEmpty()) openPlaySearch(q)
                }
            }

            etSearch.setOnEditorActionListener { _, actionId, _ ->
                if (actionId == EditorInfo.IME_ACTION_SEARCH || actionId == EditorInfo.IME_ACTION_DONE) {
                    val q = etSearch.text.toString().trim()
                    if (q.isNotEmpty()) openPlaySearch(q)
                    true
                } else false
            }

            topBar.addView(etSearch)
            topBar.addView(btnGo)
            root.addView(topBar)

            val scroll = ScrollView(context).apply {
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
            }
            val body = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(12), dp(10), dp(12), dp(16))
            }
            scroll.addView(body)
            root.addView(scroll)

            // Hero Banner
            val banner = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#FF005A9E"))
                    cornerRadius = dp(10).toFloat()
                }
                setPadding(dp(14), dp(14), dp(14), dp(14))
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(12) }
            }
            banner.addView(TextView(context).apply {
                text = "Microsoft Store for Windows 11"
                setTextColor(Color.WHITE)
                textSize = 15f
                setTypeface(null, Typeface.BOLD)
            })
            banner.addView(TextView(context).apply {
                text = "Essential PC & Android Apps • Tap Get to install"
                setTextColor(Color.parseColor("#D6EEFF"))
                textSize = 11f
                setPadding(0, dp(3), 0, 0)
            })
            body.addView(banner)

            val catalog = listOf(
                Triple("Microsoft Edge", "Fast & secure AI browser", "com.microsoft.emmx"),
                Triple("Microsoft 365 (Office)", "Word, Excel & PowerPoint", "com.microsoft.office.officehubrow"),
                Triple("Visual Studio Code (Web)", "Code editor in Edge PC", "URL:https://vscode.dev"),
                Triple("WhatsApp", "Messaging & video calls", "com.whatsapp"),
                Triple("Telegram", "Fast cloud messenger", "org.telegram.messenger"),
                Triple("YouTube", "Videos, music & live streams", "com.google.android.youtube"),
                Triple("Spotify", "Music & podcasts", "com.spotify.music"),
                Triple("VLC Media Player", "Play any video or audio format", "org.videolan.vlc"),
                Triple("Termux", "Linux terminal environment", "com.termux"),
                Triple("ZArchiver", "Archive & file manager", "ru.zdevs.zarchiver")
            )

            for ((name, desc, target) in catalog) {
                val card = LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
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
                }

                val info = LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                }
                info.addView(TextView(context).apply {
                    text = name
                    setTextColor(Color.WHITE)
                    textSize = 12.5f
                    setTypeface(null, Typeface.BOLD)
                })
                info.addView(TextView(context).apply {
                    text = desc
                    setTextColor(Color.parseColor("#9FB0C4"))
                    textSize = 10.5f
                })

                val btnGet = TextView(context).apply {
                    text = if (target.startsWith("URL:")) "Open" else "Get"
                    setTextColor(Color.WHITE)
                    textSize = 11.5f
                    setTypeface(null, Typeface.BOLD)
                    background = GradientDrawable().apply {
                        setColor(Color.parseColor("#FF0078D4"))
                        cornerRadius = dp(6).toFloat()
                    }
                    setPadding(dp(14), dp(6), dp(14), dp(6))
                    setOnClickListener {
                        if (target.startsWith("URL:")) {
                            wm.openEdgeBrowser(target.removePrefix("URL:"))
                        } else {
                            openPlayApp(target)
                        }
                    }
                }

                card.addView(info)
                card.addView(btnGet)
                body.addView(card)
            }

            root
        }
    }

    // ==================== WINDOWS 11 CALCULATOR ====================
    fun openCalculator() {
        wm.openOrFocus("win11_calc", "Calculator — Standard", "Calc") {
            val root = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundColor(Color.parseColor("#FF1C212B"))
                setPadding(dp(10), dp(10), dp(10), dp(10))
                layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            }

            var current = "0"
            var stored = 0.0
            var pendingOp: String? = null
            var resetNext = false

            val tvExpr = TextView(context).apply {
                text = ""
                gravity = Gravity.END
                setTextColor(Color.parseColor("#90A4AE"))
                textSize = 13f
                setPadding(dp(8), dp(4), dp(8), 0)
            }

            val tvDisplay = TextView(context).apply {
                text = "0"
                gravity = Gravity.END
                setTextColor(Color.WHITE)
                textSize = 34f
                setTypeface(null, Typeface.BOLD)
                setPadding(dp(8), dp(4), dp(8), dp(12))
            }

            root.addView(tvExpr)
            root.addView(tvDisplay)

            fun fmt(v: Double): String {
                return if (v == v.toLong().toDouble()) v.toLong().toString()
                else String.format(Locale.US, "%.6f", v).trimEnd('0').trimEnd('.')
            }

            fun compute() {
                val rhs = current.toDoubleOrNull() ?: 0.0
                val res = when (pendingOp) {
                    "+" -> stored + rhs
                    "-" -> stored - rhs
                    "×" -> stored * rhs
                    "÷" -> if (rhs != 0.0) stored / rhs else Double.NaN
                    else -> rhs
                }
                current = if (res.isNaN()) "Error" else fmt(res)
                stored = if (res.isNaN()) 0.0 else res
                tvDisplay.text = current
            }

            fun onKey(k: String) {
                when (k) {
                    "C" -> {
                        current = "0"; stored = 0.0; pendingOp = null; resetNext = false
                        tvExpr.text = ""; tvDisplay.text = "0"
                    }
                    "⌫" -> {
                        current = if (current.length > 1) current.dropLast(1) else "0"
                        tvDisplay.text = current
                    }
                    "%" -> {
                        val v = (current.toDoubleOrNull() ?: 0.0) / 100.0
                        current = fmt(v); tvDisplay.text = current
                    }
                    "+", "-", "×", "÷" -> {
                        if (pendingOp != null && !resetNext) compute()
                        stored = current.toDoubleOrNull() ?: 0.0
                        pendingOp = k
                        resetNext = true
                        tvExpr.text = "${fmt(stored)} $k"
                    }
                    "=" -> {
                        if (pendingOp != null) {
                            tvExpr.text = "${fmt(stored)} $pendingOp $current ="
                            compute()
                            pendingOp = null
                            resetNext = true
                        }
                    }
                    "." -> {
                        if (resetNext) { current = "0."; resetNext = false }
                        else if (!current.contains(".")) current += "."
                        tvDisplay.text = current
                    }
                    else -> {
                        if (resetNext || current == "0" || current == "Error") {
                            current = k; resetNext = false
                        } else {
                            current += k
                        }
                        tvDisplay.text = current
                    }
                }
            }

            val rows = listOf(
                listOf("C", "⌫", "%", "÷"),
                listOf("7", "8", "9", "×"),
                listOf("4", "5", "6", "-"),
                listOf("1", "2", "3", "+"),
                listOf("0", ".", "=")
            )

            for (r in rows) {
                val rowView = LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f).apply {
                        topMargin = dp(5)
                    }
                }
                for (k in r) {
                    val weight = if (k == "0") 2f else 1f
                    val bg = when (k) {
                        "=" -> "#FF0078D4"
                        "C", "⌫", "%", "÷", "×", "-", "+" -> "#FF262E3E"
                        else -> "#FF2F384A"
                    }
                    rowView.addView(TextView(context).apply {
                        text = k
                        gravity = Gravity.CENTER
                        setTextColor(Color.WHITE)
                        textSize = 18f
                        setTypeface(null, Typeface.BOLD)
                        background = GradientDrawable().apply {
                            setColor(Color.parseColor(bg))
                            cornerRadius = dp(8).toFloat()
                        }
                        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, weight).apply {
                            marginStart = dp(3); marginEnd = dp(3)
                        }
                        setOnClickListener { onKey(k) }
                    })
                }
                root.addView(rowView)
            }

            root
        }
    }

    // ==================== WINDOWS TERMINAL (CMD) ====================
    fun openTerminal() {
        wm.openOrFocus("win11_cmd", "Windows Terminal — Command Prompt", "CMD") {
            val root = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundColor(Color.parseColor("#FF0C0F14"))
                layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            }

            val scroll = ScrollView(context).apply {
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
                setPadding(dp(10), dp(8), dp(10), dp(8))
            }

            val tvOut = TextView(context).apply {
                text = "Microsoft Windows [Version 11.0.26100.Sky]\n(c) Sky PC (POCO M6 Pro 5G • Android ${Build.VERSION.RELEASE}).\nType 'help' for commands.\n"
                setTextColor(Color.parseColor("#D6E4F0"))
                textSize = 11.5f
                typeface = Typeface.MONOSPACE
            }
            scroll.addView(tvOut)

            val inputBar = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setBackgroundColor(Color.parseColor("#FF141922"))
                setPadding(dp(8), dp(6), dp(8), dp(6))
            }

            val tvPrompt = TextView(context).apply {
                text = "C:\\Users\\Sky> "
                setTextColor(Color.parseColor("#60CDFF"))
                textSize = 11.5f
                typeface = Typeface.MONOSPACE
            }

            val etCmd = EditText(context).apply {
                hint = "Enter command..."
                setTextColor(Color.WHITE)
                setHintTextColor(Color.parseColor("#5590A4AE"))
                textSize = 11.5f
                typeface = Typeface.MONOSPACE
                isSingleLine = true
                imeOptions = EditorInfo.IME_ACTION_GO
                setBackgroundColor(Color.TRANSPARENT)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }

            fun runCmd(raw: String) {
                val cmd = raw.trim()
                if (cmd.isEmpty()) return
                tvOut.append("\nC:\\Users\\Sky> $cmd\n")
                when (cmd.lowercase(Locale.ROOT)) {
                    "cls", "clear" -> tvOut.text = ""
                    "help" -> tvOut.append("Commands: ver, systeminfo, date, whoami, ls, uname -a, clear\n")
                    "ver" -> tvOut.append("Windows 11 Desktop UI (Sky Edition) on Android ${Build.VERSION.RELEASE}\n")
                    "whoami" -> tvOut.append("sky-pc\\user\n")
                    "date" -> tvOut.append("${SimpleDateFormat("EEE dd-MM-yyyy HH:mm:ss", Locale.getDefault()).format(Date())}\n")
                    "systeminfo" -> tvOut.append(
                        "Host Name:     SKY-PC\n" +
                            "Device:        POCO M6 Pro 5G (${Build.DEVICE})\n" +
                            "Processor:     Qualcomm Snapdragon 4 Gen 2\n" +
                            "OS Base:       Infinity-X Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})\n"
                    )
                    else -> {
                        try {
                            val proc = Runtime.getRuntime().exec(arrayOf("sh", "-c", cmd))
                            val reader = BufferedReader(InputStreamReader(proc.inputStream))
                            val errReader = BufferedReader(InputStreamReader(proc.errorStream))
                            val outText = reader.readText()
                            val errText = errReader.readText()
                            if (outText.isNotEmpty()) tvOut.append(outText)
                            if (errText.isNotEmpty()) tvOut.append(errText)
                            if (outText.isEmpty() && errText.isEmpty()) tvOut.append("(Done)\n")
                        } catch (e: Exception) {
                            tvOut.append("Error: ${e.message}\n")
                        }
                    }
                }
                etCmd.setText("")
                scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
            }

            val btnRun = TextView(context).apply {
                text = "Run"
                setTextColor(Color.WHITE)
                textSize = 11f
                setBackgroundColor(Color.parseColor("#FF0078D4"))
                setPadding(dp(10), dp(5), dp(10), dp(5))
                setOnClickListener { runCmd(etCmd.text.toString()) }
            }

            etCmd.setOnEditorActionListener { _, actionId, _ ->
                if (actionId == EditorInfo.IME_ACTION_GO || actionId == EditorInfo.IME_ACTION_DONE) {
                    runCmd(etCmd.text.toString()); true
                } else false
            }

            inputBar.addView(tvPrompt)
            inputBar.addView(etCmd)
            inputBar.addView(btnRun)

            root.addView(scroll)
            root.addView(inputBar)
            root
        }
    }
}
