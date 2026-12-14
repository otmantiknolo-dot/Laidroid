package com.lailang.ide

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.View
import android.webkit.ConsoleMessage
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import java.io.File
import java.net.URL
import kotlin.concurrent.thread

class MainActivity : AppCompatActivity() {

    private lateinit var projectDir: File
    private lateinit var libsDir: File
    private var currentFile = "main.lai"

    private lateinit var viewEditor: View
    private lateinit var viewTerminal: View
    private lateinit var viewBrowser: View
    private lateinit var codeEditor: EditText
    private lateinit var termOutput: TextView
    private lateinit var termScroll: ScrollView
    private lateinit var termInput: EditText
    private lateinit var webView: WebView
    private lateinit var urlBar: EditText
    private lateinit var jsConsole: TextView

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        projectDir = File(filesDir, "project").apply { mkdirs() }
        libsDir = File(filesDir, "libs").apply { mkdirs() }
        LailangEngine.setLibsDir(libsDir.absolutePath)
        seedStarterFiles()

        viewEditor = findViewById(R.id.viewEditor)
        viewTerminal = findViewById(R.id.viewTerminal)
        viewBrowser = findViewById(R.id.viewBrowser)
        codeEditor = findViewById(R.id.codeEditor)
        termOutput = findViewById(R.id.termOutput)
        termScroll = findViewById(R.id.termScroll)
        termInput = findViewById(R.id.termInput)
        webView = findViewById(R.id.webView)
        urlBar = findViewById(R.id.urlBar)
        jsConsole = findViewById(R.id.jsConsole)

        setupTabs()
        setupFileTabs()
        setupSymbolBar()
        setupBrowser()
        loadFile("main.lai")

        findViewById<Button>(R.id.btnRun).setOnClickListener { runCurrentFile() }
        findViewById<Button>(R.id.btnStop).setOnClickListener {
            LailangEngine.stop()
            appendTerm("\n[Stopped]\n")
        }
        findViewById<Button>(R.id.btnTermSend).setOnClickListener {
            val cmd = termInput.text.toString().trim()
            if (cmd.isNotEmpty()) {
                termInput.setText("")
                handleTerminalCommand(cmd)
            }
        }
        findViewById<Button>(R.id.btnGoUrl).setOnClickListener {
            webView.loadUrl(urlBar.text.toString())
        }
    }

    private fun seedStarterFiles() {
        val mainLai = File(projectDir, "main.lai")
        if (!mainLai.exists()) {
            mainLai.writeText("tba3(\"Salam mn Laidroid 8.0!\")\nkol i f hata(5):\n    tba3(\"Raqm:\", i + 1)\n")
        }
        val indexHtml = File(projectDir, "index.html")
        if (!indexHtml.exists()) {
            indexHtml.writeText("<!DOCTYPE html><html><head><link rel=\"stylesheet\" href=\"style.css\"></head><body><h1>Salam mn Laidroid Web!</h1><button onclick=\"hello()\">Click</button><script src=\"app.js\"></script></body></html>")
        }
        val styleCss = File(projectDir, "style.css")
        if (!styleCss.exists()) {
            styleCss.writeText("body { background:#0f172a; color:#34d399; font-family:sans-serif; text-align:center; padding:40px; }")
        }
        val appJs = File(projectDir, "app.js")
        if (!appJs.exists()) {
            appJs.writeText("function hello() { console.log('Marhaba mn JS!'); alert('Salam!'); }")
        }
    }

    private fun setupTabs() {
        findViewById<Button>(R.id.tabEditor).setOnClickListener { showTab(0) }
        findViewById<Button>(R.id.tabTerminal).setOnClickListener { showTab(1) }
        findViewById<Button>(R.id.tabBrowser).setOnClickListener { showTab(2) }
    }

    private fun showTab(idx: Int) {
        viewEditor.visibility = if (idx == 0) View.VISIBLE else View.GONE
        viewTerminal.visibility = if (idx == 1) View.VISIBLE else View.GONE
        viewBrowser.visibility = if (idx == 2) View.VISIBLE else View.GONE
    }

    private fun setupFileTabs() {
        val bar = findViewById<LinearLayout>(R.id.fileTabs)
        bar.removeAllViews()
        listOf("main.lai", "index.html", "style.css", "app.js").forEach { fname ->
            val btn = Button(this).apply {
                text = fname
                textSize = 11f
                setOnClickListener {
                    saveCurrentFile()
                    loadFile(fname)
                }
            }
            bar.addView(btn)
        }
    }

    private fun setupSymbolBar() {
        val bar = findViewById<LinearLayout>(R.id.symbolBar)
        listOf("    ", "<", ">", "/", "{", "}", "(", ")", ":", "\"", "=", ";").forEach { sym ->
            val btn = Button(this).apply {
                text = if (sym == "    ") "TAB" else sym
                textSize = 12f
                minWidth = 0
                minimumWidth = 0
                setOnClickListener {
                    val start = codeEditor.selectionStart.coerceAtLeast(0)
                    codeEditor.text.insert(start, sym)
                }
            }
            bar.addView(btn)
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun setupBrowser() {
        webView.settings.javaScriptEnabled = true
        webView.settings.allowFileAccess = true
        webView.settings.domStorageEnabled = true
        webView.webViewClient = WebViewClient()
        webView.webChromeClient = object : WebChromeClient() {
            override fun onConsoleMessage(msg: ConsoleMessage): Boolean {
                jsConsole.append("[JS] ${msg.message()}\n")
                return true
            }
        }
        val localUrl = "file://${File(projectDir, "index.html").absolutePath}"
        urlBar.setText(localUrl)
        webView.loadUrl(localUrl)
    }

    private fun saveCurrentFile() {
        File(projectDir, currentFile).writeText(codeEditor.text.toString())
    }

    private fun loadFile(name: String) {
        currentFile = name
        codeEditor.setText(File(projectDir, name).readText())
    }

    private fun runCurrentFile() {
        saveCurrentFile()
        if (currentFile.endsWith(".html") || currentFile.endsWith(".css") || currentFile.endsWith(".js")) {
            val url = "file://${File(projectDir, "index.html").absolutePath}"
            urlBar.setText(url)
            webView.loadUrl(url)
            showTab(2)
            return
        }
        val code = codeEditor.text.toString()
        showTab(1)
        appendTerm("\n$ lailang $currentFile\n")
        thread {
            val out = try {
                val r = LailangEngine.runCode(code, projectDir.absolutePath)
                if (r.isEmpty()) "[Done - no output]\n" else r
            } catch (t: Throwable) {
                "[JNI Error] ${t.javaClass.simpleName}: ${t.message}\n"
            }
            runOnUiThread { appendTerm(out) }
        }
    }

    private fun handleTerminalCommand(cmd: String) {
        appendTerm("\nlai> $cmd\n")
        when {
            cmd == "clear" -> termOutput.text = ""
            cmd == "ls" -> appendTerm(projectDir.listFiles()?.joinToString("  ") { it.name } + "\n")
            cmd == "help" -> appendTerm("Commands: clear, ls, run <file>, laipm install <pkg>, or any Lailang code!\n")
            cmd.startsWith("laipm install ") -> {
                val pkg = cmd.removePrefix("laipm install ").trim()
                thread {
                    try {
                        val url = "https://raw.githubusercontent.com/otmantiknolo-dot/lailang-hub/main/modules/$pkg/$pkg.laic"
                        val bytes = URL(url).readBytes()
                        File(libsDir, "$pkg.laic").writeBytes(bytes)
                        runOnUiThread { appendTerm("[OK] Tsabbat '$pkg.laic' (${bytes.size} bytes)!\n") }
                    } catch (e: Exception) {
                        runOnUiThread { appendTerm("[Khata] Ma l9inach '$pkg': ${e.message}\n") }
                    }
                }
            }
            cmd.startsWith("run ") -> {
                val fname = cmd.removePrefix("run ").trim()
                val f = File(projectDir, fname)
                if (!f.exists()) {
                    appendTerm("[Khata] Ma kaynch $fname\n")
                } else {
                    thread {
                        val out = LailangEngine.runCode(f.readText(), projectDir.absolutePath)
                        runOnUiThread { appendTerm(out) }
                    }
                }
            }
            else -> thread {
                val out = try {
                    val r = LailangEngine.runCode(cmd + "\n", projectDir.absolutePath)
                    if (r.isEmpty()) "[Done]\n" else r
                } catch (t: Throwable) {
                    "[JNI Error] ${t.javaClass.simpleName}: ${t.message}\n"
                }
                runOnUiThread { appendTerm(out) }
            }
        }
    }

    private fun appendTerm(txt: String) {
        termOutput.append(txt)
        termScroll.post { termScroll.fullScroll(View.FOCUS_DOWN) }
    }
}
