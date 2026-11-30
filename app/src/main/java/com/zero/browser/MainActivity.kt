package com.zero.browser

import android.app.Activity
import android.os.Bundle
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.Gravity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private lateinit var root: LinearLayout
    private lateinit var address: EditText
    private lateinit var webView: WebView
    private lateinit var homePanel: LinearLayout
    private var showingHome = true

    private val bg = Color.rgb(10, 13, 20)
    private val panel = Color.rgb(20, 26, 38)
    private val blue = Color.rgb(36, 132, 255)
    private val white = Color.WHITE
    private val muted = Color.rgb(165, 178, 198)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        buildInterface()
        showHome()
    }

    private fun rounded(color: Int, radius: Float = 18f): GradientDrawable =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = radius
        }

    private fun buildInterface() {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
            setPadding(28, 22, 28, 18)
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val logo = TextView(this).apply {
            text = "00"
            textSize = 34f
            setTextColor(blue)
            typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
        }
        header.addView(logo, LinearLayout.LayoutParams(90, ViewGroup.LayoutParams.WRAP_CONTENT))
        val brand = TextView(this).apply {
            text = "BROWSER"
            textSize = 18f
            setTextColor(white)
            letterSpacing = 0.16f
            typeface = Typeface.DEFAULT_BOLD
        }
        header.addView(brand)
        root.addView(header)

        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(10, 8, 10, 8)
            background = rounded(panel, 16f)
        }
        address = EditText(this).apply {
            hint = "Pesquisar ou digitar endereço"
            setHintTextColor(muted)
            setTextColor(white)
            textSize = 17f
            setSingleLine(true)
            setPadding(14, 8, 14, 8)
            background = rounded(Color.rgb(30, 38, 54), 12f)
            imeOptions = android.view.inputmethod.EditorInfo.IME_ACTION_GO
            setOnEditorActionListener { _, _, _ ->
                navigate(address.text.toString())
                true
            }
        }
        bar.addView(address, LinearLayout.LayoutParams(0, 54, 1f))
        val go = makeButton("IR", blue) { navigate(address.text.toString()) }
        bar.addView(go, LinearLayout.LayoutParams(76, 52).apply { leftMargin = 10 })
        root.addView(bar, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = 20
        })

        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        controls.addView(makeButton("‹", panel) { if (webView.canGoBack()) webView.goBack() }, weightParams())
        controls.addView(makeButton("›", panel) { if (webView.canGoForward()) webView.goForward() }, weightParams())
        controls.addView(makeButton("⌂ Início", panel) { showHome() }, weightParams())
        controls.addView(makeButton("↻", panel) { webView.reload() }, weightParams())
        root.addView(controls, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 54).apply { topMargin = 10 })

        homePanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(24, 24, 24, 24)
        }
        webView = WebView(this).apply {
            setBackgroundColor(Color.WHITE)
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.loadsImagesAutomatically = true
            settings.useWideViewPort = true
            settings.loadWithOverviewMode = true
            webViewClient = WebViewClient()
            webChromeClient = WebChromeClient()
            isFocusable = true
            isFocusableInTouchMode = true
        }

        root.addView(homePanel, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        root.addView(webView, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(root)
    }

    private fun weightParams() = LinearLayout.LayoutParams(0, 48, 1f).apply {
        leftMargin = 4
        rightMargin = 4
    }

    private fun makeButton(label: String, color: Int, action: () -> Unit): Button =
        Button(this).apply {
            text = label
            textSize = 15f
            isAllCaps = false
            setTextColor(white)
            background = rounded(color, 12f)
            isFocusable = true
            isFocusableInTouchMode = true
            setOnClickListener { action() }
        }

    private fun showHome() {
        showingHome = true
        homePanel.visibility = View.VISIBLE
        webView.visibility = View.GONE
        homePanel.removeAllViews()
        val title = TextView(this).apply {
            text = "Navegue do seu jeito."
            textSize = 30f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(white)
            gravity = Gravity.CENTER
        }
        val subtitle = TextView(this).apply {
            text = "Pesquise na internet usando sua TV"
            textSize = 16f
            setTextColor(muted)
            gravity = Gravity.CENTER
        }
        homePanel.addView(title)
        homePanel.addView(subtitle, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = 10 })
        val sites = listOf("Google" to "https://www.google.com", "YouTube" to "https://www.youtube.com", "Wikipedia" to "https://www.wikipedia.org")
        val shortcuts = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        sites.forEach { (name, url) ->
            shortcuts.addView(makeButton(name, panel) { navigate(url) }, LinearLayout.LayoutParams(0, 64, 1f).apply {
                leftMargin = 7; rightMargin = 7; topMargin = 28
            })
        }
        homePanel.addView(shortcuts, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        address.setText("")
        address.hint = "Pesquisar ou digitar endereço"
        address.requestFocus()
    }

    private fun navigate(input: String) {
        val value = input.trim()
        if (value.isEmpty()) {
            address.requestFocus()
            return
        }
        val url = when {
            value.startsWith("https://") || value.startsWith("http://") -> value
            value.contains(".") && !value.contains(" ") -> "https://$value"
            else -> "https://www.google.com/search?q=" + java.net.URLEncoder.encode(value, "UTF-8")
        }
        showingHome = false
        homePanel.visibility = View.GONE
        webView.visibility = View.VISIBLE
        address.setText(url)
        webView.loadUrl(url)
        webView.requestFocus()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            if (!showingHome && webView.canGoBack()) {
                webView.goBack()
                return true
            }
            if (!showingHome) {
                showHome()
                return true
            }
        }
        if (keyCode == KeyEvent.KEYCODE_MENU) {
            showHome()
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onDestroy() {
        if (::webView.isInitialized) {
            webView.stopLoading()
            webView.destroy()
        }
        super.onDestroy()
    }
}
