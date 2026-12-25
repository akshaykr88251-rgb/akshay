package com.akshay.codevault

import android.app.Activity
import android.os.Bundle
import android.webkit.JavascriptInterface
import android.webkit.WebView
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform
import java.io.File
import kotlin.concurrent.thread

class MainActivity : Activity() {
    private lateinit var web: WebView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!Python.isStarted()) Python.start(AndroidPlatform(this))

        web = WebView(this)
        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.addJavascriptInterface(Bridge(), "Android")
        setContentView(web)
        web.loadUrl("file:///android_asset/index.html")
    }

    inner class Bridge {
        // Normal Python code chalao, output wapas bhejo
        @JavascriptInterface
        fun runPython(code: String): String {
            return try {
                val py = Python.getInstance()
                val sys = py.getModule("sys")
                val io = py.getModule("io")
                val buf = io.callAttr("StringIO")
                sys.put("stdout", buf)
                sys.put("stderr", buf)
                py.getModule("builtins").callAttr("exec", code)
                buf.callAttr("getvalue").toString()
            } catch (e: Exception) {
                "Error:\n" + e.message
            }
        }

        // Flask wala code asli server par chalao
        @JavascriptInterface
        fun runFlask(code: String): String {
            val file = File(filesDir, "main.py")
            file.writeText(code)
            thread {
                try {
                    val py = Python.getInstance()
                    val sys = py.getModule("sys")
                    sys.get("path")?.callAttr("insert", 0, filesDir.absolutePath)
                    py.getModule("builtins").callAttr("exec", code)
                } catch (e: Exception) {
                    runOnUiThread {
                        web.evaluateJavascript(
                            "showOutput('Error: " + e.message?.replace("'", "") + "')", null
                        )
                    }
                }
            }
            return "Running on http://127.0.0.1:5000"
        }
    }
}
