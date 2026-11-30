package com.zero.browser

import android.app.Activity
import android.os.Build
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

/**
 * Private browsing runs in its own Android process and WebView data directory
 * on Android 9+. Nothing from this session is added to the normal browser history.
 */
class IncognitoActivity : Activity() {
    private lateinit var browser: WebView
    private lateinit var address: EditText
    private var cleaning = false

    override fun onCreate(savedInstanceState: Bundle?) {
        // Must be called before the first WebView is created in this process.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            WebView.setDataDirectorySuffix("00-browser-incognito")
        }
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(20, 20, 28)
        window.navigationBarColor = Color.rgb(20, 20, 28)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(20, 20, 28))
            setPadding(16, 12, 16, 8)
        }
        val heading = TextView(this).apply {
            text = "◉  ABA ANÔNIMA  •  Seus dados não serão salvos"
            textSize = 16f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER_VERTICAL
            setPadding(8, 8, 8, 12)
        }
        root.addView(heading, LinearLayout.LayoutParams(-1, -2))

        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        fun control(text: String, click: () -> Unit): TextView = TextView(this).apply {
            this.text = text
            textSize = 18f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            isFocusable = true
            setPadding(12, 10, 12, 10)
            setOnClickListener { click() }
        }
        controls.addView(control("‹") { if (browser.canGoBack()) browser.goBack() })
        controls.addView(control("↻") { browser.reload() })
        controls.addView(control("×") { finish() })
        address = EditText(this).apply {
            hint = "Pesquisar ou digitar endereço"
            setHintTextColor(Color.LTGRAY)
            setTextColor(Color.WHITE)
            textSize = 15f
            setSingleLine(true)
            imeOptions = EditorInfo.IME_ACTION_GO
            setOnEditorActionListener { _, _, _ ->
                openAddress(text.toString())
                true
            }
        }
        controls.addView(address, LinearLayout.LayoutParams(0, -2, 1f))
        root.addView(controls)

        browser = WebView(this).apply {
            setBackgroundColor(Color.WHITE)
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = false
            settings.databaseEnabled = false
            settings.saveFormData = false
            settings.cacheMode = WebSettings.LOAD_NO_CACHE
            settings.setSupportMultipleWindows(false)
            settings.loadsImagesAutomatically = true
            settings.useWideViewPort = true
            settings.loadWithOverviewMode = true
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean = false
                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    if (!url.isNullOrBlank()) address.setText(url)
                }
            }
            webChromeClient = WebChromeClient()
            isFocusable = true
            isFocusableInTouchMode = true
        }
        root.addView(browser, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)

        // Cookies are isolated by the dedicated WebView data directory on API 28+.
        // Also reject cookies for this private process and clear all private storage on exit.
        CookieManager.getInstance().setAcceptCookie(false)
        openAddress(intent.getStringExtra("url") ?: "")
    }

    private fun openAddress(raw: String) {
        val value = raw.trim()
        if (value.isEmpty()) return
        val url = when {
            value.startsWith("https://") || value.startsWith("http://") -> value
            value.contains(".") && !value.contains(" ") -> "https://$value"
            else -> "https://www.google.com/search?q=" + java.net.URLEncoder.encode(value, "UTF-8")
        }
        browser.loadUrl(url)
        browser.requestFocus()
    }

    override fun onBackPressed() {
        if (::browser.isInitialized && browser.canGoBack()) browser.goBack() else finish()
    }

    override fun onDestroy() {
        if (::browser.isInitialized && !cleaning) {
            cleaning = true
            browser.stopLoading()
            browser.clearHistory()
            browser.clearCache(true)
            browser.clearFormData()
            browser.loadUrl("about:blank")
            browser.removeAllViews()
            browser.destroy()
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
            WebStorage.getInstance().deleteAllData()
        }
        super.onDestroy()
    }
}
