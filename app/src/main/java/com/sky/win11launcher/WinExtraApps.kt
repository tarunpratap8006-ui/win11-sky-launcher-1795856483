package com.sky.win11launcher

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.view.Gravity
import android.view.MotionEvent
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

    // ==================== MICROSOFT STORE (WINDOWS 11 APPS EDITION) ====================
    fun openMicrosoftStore() {
        wm.openOrFocus("ms_store", "Microsoft Store — Windows 11", "Store") {
            val root = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundColor(Color.parseColor("#FF181D27"))
                layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            }

            val topBar = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setBackgroundColor(Color.parseColor("#FF121720"))
                setPadding(dp(10), dp(8), dp(10), dp(8))
            }

            val etSearch = EditText(context).apply {
                hint = "Search Windows & Microsoft apps..."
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
                    wm.openEdgeBrowser("https://apps.microsoft.com/search?query=${Uri.encode(query)}")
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
                text = "Microsoft Store — Windows 11 Apps"
                setTextColor(Color.WHITE)
                textSize = 15f
                setTypeface(null, Typeface.BOLD)
            })
            banner.addView(TextView(context).apply {
                text = "Built-in Windows apps & official Microsoft PC suite"
                setTextColor(Color.parseColor("#D6EEFF"))
                textSize = 11f
                setPadding(0, dp(3), 0, 0)
            })
            body.addView(banner)

            data class StoreItem(val name: String, val desc: String, val action: String, val btnText: String)

            val winApps = listOf(
                StoreItem("🎨 Microsoft Paint", "Draw & sketch in a Windows 11 floating window", "BUILTIN:PAINT", "Open"),
                StoreItem("🧮 Windows Calculator", "Standard dark PC calculator", "BUILTIN:CALC", "Open"),
                StoreItem("⬛ Windows Terminal (CMD)", "Windows Command Prompt & shell", "BUILTIN:CMD", "Open"),
                StoreItem("📝 Windows Notepad", "Plain text & code editor with Save", "BUILTIN:NOTEPAD", "Open"),
                StoreItem("🌐 Microsoft Edge", "Windows 11 Desktop PC browser", "BUILTIN:EDGE", "Open"),
                StoreItem("📘 Microsoft Word", "Create & edit Word documents (PC Web)", "URL:https://www.office.com/launch/word", "Open"),
                StoreItem("📗 Microsoft Excel", "Spreadsheets & formulas (PC Web)", "URL:https://www.office.com/launch/excel", "Open"),
                StoreItem("📙 Microsoft PowerPoint", "Presentations & slides (PC Web)", "URL:https://www.office.com/launch/powerpoint", "Open"),
                StoreItem("📧 Microsoft Outlook", "Mail & Calendar for Windows", "URL:https://outlook.live.com", "Open"),
                StoreItem("☁ Microsoft OneDrive", "Windows cloud storage & files", "URL:https://onedrive.live.com", "Open"),
                StoreItem("🤖 Microsoft Copilot", "Windows 11 AI assistant", "URL:https://copilot.microsoft.com", "Open"),
                StoreItem("💻 Visual Studio Code", "Full VS Code IDE in PC floating window", "URL:https://vscode.dev", "Open"),
                StoreItem("🎮 Xbox Cloud Gaming", "Play Xbox & PC games in Edge", "URL:https://www.xbox.com/play", "Open"),
                StoreItem("💬 Microsoft Teams", "Meetings, chat & calls (Microsoft)", "PKG:com.microsoft.teams", "Get"),
                StoreItem("📄 Microsoft 365 App", "Official Office app (Word, Excel, PPT)", "PKG:com.microsoft.office.officehubrow", "Get"),
                StoreItem("🖥 Windows App (RDP)", "Connect to a real Windows PC remotely", "PKG:com.microsoft.rdc.androidx", "Get"),
                StoreItem("🔗 Link to Windows", "Sync phone with Windows 11 PC", "PKG:com.microsoft.appmanager", "Get")
            )

            for (item in winApps) {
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
                    text = item.name
                    setTextColor(Color.WHITE)
                    textSize = 12.5f
                    setTypeface(null, Typeface.BOLD)
                })
                info.addView(TextView(context).apply {
                    text = item.desc
                    setTextColor(Color.parseColor("#9FB0C4"))
                    textSize = 10.5f
                })

                val btn = TextView(context).apply {
                    text = item.btnText
                    setTextColor(Color.WHITE)
                    textSize = 11.5f
                    setTypeface(null, Typeface.BOLD)
                    background = GradientDrawable().apply {
                        setColor(Color.parseColor(if (item.btnText == "Open") "#FF0078D4" else "#FF107C10"))
                        cornerRadius = dp(6).toFloat()
                    }
                    setPadding(dp(14), dp(6), dp(14), dp(6))
                    setOnClickListener {
                        when {
                            item.action == "BUILTIN:PAINT" -> openPaint()
                            item.action == "BUILTIN:CALC" -> openCalculator()
                            item.action == "BUILTIN:CMD" -> openTerminal()
                            item.action == "BUILTIN:NOTEPAD" -> wm.openNotepad()
                            item.action == "BUILTIN:EDGE" -> wm.openEdgeBrowser()
                            item.action.startsWith("URL:") -> wm.openEdgeBrowser(item.action.removePrefix("URL:"))
                            item.action.startsWith("PKG:") -> openPlayApp(item.action.removePrefix("PKG:"))
                        }
                    }
                }

                card.addView(info)
                card.addView(btn)
                body.addView(card)
            }

            root
        }
    }

    // ==================== BUILT-IN MICROSOFT PAINT ====================
    fun openPaint() {
        wm.openOrFocus("win11_paint", "Paint — Untitled.png", "Paint") {
            val root = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundColor(Color.parseColor("#FF202530"))
                layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            }

            val strokes = mutableListOf<Pair<Path, Paint>>()
            var curColor = Color.BLACK
            var curWidth = 8f
            var curPath: Path? = null

            val canvasView = object : View(context) {
                override fun onDraw(canvas: Canvas) {
                    canvas.drawColor(Color.WHITE)
                    for ((p, paint) in strokes) {
                        canvas.drawPath(p, paint)
                    }
                }

                override fun onTouchEvent(event: MotionEvent): Boolean {
                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN -> {
                            val p = Path().apply { moveTo(event.x, event.y) }
                            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                color = curColor
                                style = Paint.Style.STROKE
                                strokeWidth = curWidth
                                strokeCap = Paint.Cap.ROUND
                                strokeJoin = Paint.Join.ROUND
                            }
                            curPath = p
                            strokes.add(p to paint)
                            invalidate()
                            return true
                        }
                        MotionEvent.ACTION_MOVE -> {
                            curPath?.lineTo(event.x, event.y)
                            invalidate()
                            return true
                        }
                    }
                    return super.onTouchEvent(event)
                }
            }.apply {
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
            }

            val toolbar = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setBackgroundColor(Color.parseColor("#FF181D27"))
                setPadding(dp(8), dp(6), dp(8), dp(6))
            }

            val colors = listOf(Color.BLACK, Color.parseColor("#E81123"), Color.parseColor("#0078D4"), Color.parseColor("#107C10"), Color.parseColor("#FFB900"), Color.WHITE)
            for (c in colors) {
                toolbar.addView(View(context).apply {
                    background = GradientDrawable().apply {
                        setColor(c)
                        cornerRadius = dp(12).toFloat()
                        setStroke(dp(1), Color.LTGRAY)
                    }
                    layoutParams = LinearLayout.LayoutParams(dp(24), dp(24)).apply { marginEnd = dp(6) }
                    setOnClickListener { curColor = c; curWidth = if (c == Color.WHITE) 24f else 8f }
                })
            }

            toolbar.addView(TextView(context).apply {
                text = "Undo"
                setTextColor(Color.WHITE)
                textSize = 11f
                setPadding(dp(8), dp(4), dp(8), dp(4))
                setBackgroundColor(Color.parseColor("#33FFFFFF"))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginStart = dp(6) }
                setOnClickListener {
                    if (strokes.isNotEmpty()) {
                        strokes.removeAt(strokes.lastIndex)
                        canvasView.invalidate()
                    }
                }
            })

            toolbar.addView(TextView(context).apply {
                text = "Clear"
                setTextColor(Color.parseColor("#FF8A80"))
                textSize = 11f
                setPadding(dp(8), dp(4), dp(8), dp(4))
                setBackgroundColor(Color.parseColor("#33FFFFFF"))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginStart = dp(6) }
                setOnClickListener { strokes.clear(); canvasView.invalidate() }
            })

            root.addView(toolbar)
            root.addView(canvasView)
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
                    "C" -> { current = "0"; stored = 0.0; pendingOp = null; resetNext = false; tvExpr.text = ""; tvDisplay.text = "0" }
                    "⌫" -> { current = if (current.length > 1) current.dropLast(1) else "0"; tvDisplay.text = current }
                    "%" -> { current = fmt((current.toDoubleOrNull() ?: 0.0) / 100.0); tvDisplay.text = current }
                    "+", "-", "×", "÷" -> {
                        if (pendingOp != null && !resetNext) compute()
                        stored = current.toDoubleOrNull() ?: 0.0
                        pendingOp = k; resetNext = true; tvExpr.text = "${fmt(stored)} $k"
                    }
                    "=" -> {
                        if (pendingOp != null) {
                            tvExpr.text = "${fmt(stored)} $pendingOp $current ="
                            compute(); pendingOp = null; resetNext = true
                        }
                    }
                    "." -> {
                        if (resetNext) { current = "0."; resetNext = false }
                        else if (!current.contains(".")) current += "."
                        tvDisplay.text = current
                    }
                    else -> {
                        if (resetNext || current == "0" || current == "Error") { current = k; resetNext = false }
                        else current += k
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
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f).apply { topMargin = dp(5) }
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
                            val outText = BufferedReader(InputStreamReader(proc.inputStream)).readText()
                            val errText = BufferedReader(InputStreamReader(proc.errorStream)).readText()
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
