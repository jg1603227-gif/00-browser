package com.zero.browser

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.inputmethod.EditorInfo
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private lateinit var root: LinearLayout
    private lateinit var address: EditText
    private lateinit var webView: WebView
    private lateinit var homePanel: ScrollView
    private lateinit var tabLabel: TextView
    private var showingHome = true
    private var selectedCategory = "Todas"
    private val bg = Color.rgb(13, 6, 27)
    private val top = Color.rgb(25, 10, 44)
    private val panel = Color.rgb(30, 12, 53)
    private val card = Color.rgb(43, 20, 76)
    private val border = Color.rgb(83, 39, 151)
    private val pink = Color.rgb(235, 66, 164)
    private val white = Color.rgb(246, 239, 255)
    private val muted = Color.rgb(184, 160, 211)
    private val accent = Color.rgb(202, 87, 179)

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun shape(color: Int, radius: Int, stroke: Int = Color.TRANSPARENT) =
        GradientDrawable().apply { setColor(color); cornerRadius = dp(radius).toFloat(); if (stroke != Color.TRANSPARENT) setStroke(dp(1), stroke) }

    private fun label(value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(this).apply {
            text = value; textSize = size; setTextColor(color); gravity = Gravity.CENTER_VERTICAL
            if (bold) typeface = Typeface.create("sans-serif", Typeface.BOLD)
        }

    private fun action(value: String, selected: Boolean = false, onClick: () -> Unit) =
        TextView(this).apply {
            text = value; textSize = 14f; gravity = Gravity.CENTER
            setTextColor(if (selected) white else muted)
            setPadding(dp(14), 0, dp(14), 0)
            background = shape(if (selected) pink else panel, 13, if (selected) pink else border)
            isFocusable = true; isClickable = true; setOnClickListener { onClick() }
        }

    private fun toolbar(value: String, onClick: () -> Unit) =
        TextView(this).apply {
            text = value; textSize = 21f; gravity = Gravity.CENTER; setTextColor(muted)
            isFocusable = true; setOnClickListener { onClick() }
        }

    private fun strip(height: Int, color: Int = top) =
        LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(color)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(height))
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        buildInterface()
        showHome()
    }

    private fun buildInterface() {
        root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(bg) }

        // Top tab strip
        val tabs = strip(44, top).apply { setPadding(dp(10), 0, dp(12), 0) }
        tabs.addView(label("●  ●  ●", 15f, pink, true), LinearLayout.LayoutParams(dp(78), -1))
        val active = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), 0, dp(12), 0); background = shape(panel, 13, border)
        }
        tabLabel = label("TechPulse Notícias", 13f, white, true)
        active.addView(tabLabel, LinearLayout.LayoutParams(0, -1, 1f))
        active.addView(label("×", 18f, muted), LinearLayout.LayoutParams(dp(20), -1))
        tabs.addView(active, LinearLayout.LayoutParams(dp(196), dp(42)))
        tabs.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
        tabs.addView(label("+", 22f, white, true).apply { gravity = Gravity.CENTER }, LinearLayout.LayoutParams(dp(34), -1))
        root.addView(tabs)

        // Navigation and address bar
        val nav = strip(76, Color.rgb(27, 11, 47)).apply { setPadding(dp(12), dp(7), dp(12), dp(7)) }
        nav.addView(toolbar("‹") { if (webView.canGoBack()) webView.goBack() }, LinearLayout.LayoutParams(dp(42), -1))
        nav.addView(toolbar("›") { if (webView.canGoForward()) webView.goForward() }, LinearLayout.LayoutParams(dp(42), -1))
        nav.addView(toolbar("↻") { if (showingHome) showHome() else webView.reload() }, LinearLayout.LayoutParams(dp(42), -1))
        nav.addView(toolbar("⌂") { showHome() }, LinearLayout.LayoutParams(dp(42), -1))

        val omnibox = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(4), dp(8), dp(4))
            background = shape(Color.rgb(12, 4, 23), 17, Color.rgb(57, 28, 91))
        }
        omnibox.addView(label("AURA", 11f, Color.rgb(53, 181, 143), true).apply {
            gravity = Gravity.CENTER; background = shape(Color.rgb(20, 34, 42), 8)
        }, LinearLayout.LayoutParams(dp(52), dp(28)))
        address = EditText(this).apply {
            hint = "aura://news"; setHintTextColor(muted); setTextColor(white); textSize = 16f
            setSingleLine(true); setPadding(dp(12), 0, dp(8), 0); background = null
            imeOptions = EditorInfo.IME_ACTION_GO
            setOnEditorActionListener { _, _, _ -> navigate(address.text.toString()); true }
        }
        omnibox.addView(address, LinearLayout.LayoutParams(0, -1, 1f))
        omnibox.addView(toolbar("★") { Toast.makeText(this, "Página adicionada aos favoritos", Toast.LENGTH_SHORT).show() }, LinearLayout.LayoutParams(dp(40), -1))
        omnibox.addView(action("Ir", true) { navigate(address.text.toString()) }, LinearLayout.LayoutParams(dp(54), dp(42)))
        nav.addView(omnibox, LinearLayout.LayoutParams(0, -1, 1f).apply { leftMargin = dp(12); rightMargin = dp(12) })
        nav.addView(toolbar("◐") { Toast.makeText(this, "Tema do navegador", Toast.LENGTH_SHORT).show() }, LinearLayout.LayoutParams(dp(38), -1))
        nav.addView(toolbar("⋮") { Toast.makeText(this, "Menu do 00 Browser", Toast.LENGTH_SHORT).show() }, LinearLayout.LayoutParams(dp(38), -1))
        root.addView(nav)

        // Favorites row
        val favorites = strip(34, Color.rgb(22, 8, 39)).apply { setPadding(dp(12), 0, dp(12), 0) }
        favorites.addView(label("FAVORITOS", 12f, muted, true), LinearLayout.LayoutParams(dp(96), -1))
        listOf("★  Nova Aba", "★  TechPulse", "★  Notas", "★  Configurações").forEachIndexed { index, name ->
            favorites.addView(label(name, 13f, white).apply {
                setPadding(dp(8), 0, dp(12), 0); isFocusable = true
                setOnClickListener { when (index) { 0, 1 -> showHome(); 2 -> showNotes(); else -> Toast.makeText(this@MainActivity, "Configurações", Toast.LENGTH_SHORT).show() } }
            })
        }
        root.addView(favorites)

        homePanel = ScrollView(this).apply { setFillViewport(true); setBackgroundColor(bg) }
        webView = WebView(this).apply {
            setBackgroundColor(Color.WHITE)
            settings.javaScriptEnabled = true; settings.domStorageEnabled = true
            settings.loadsImagesAutomatically = true; settings.useWideViewPort = true
            settings.loadWithOverviewMode = true
            webViewClient = WebViewClient(); webChromeClient = WebChromeClient()
            isFocusable = true; isFocusableInTouchMode = true
        }
        root.addView(homePanel, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(webView, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun showHome() {
        showingHome = true; homePanel.visibility = View.VISIBLE; webView.visibility = View.GONE
        tabLabel.text = "TechPulse Notícias"; address.setText("aura://news")
        val outer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(28), dp(22), dp(28), dp(22)); setBackgroundColor(bg)
        }
        val portal = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(22), dp(18), dp(22), dp(22))
            background = shape(panel, 22, border)
        }
        val heading = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val titleBlock = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        titleBlock.addView(label("TechPulse Notícias", 24f, white, true))
        titleBlock.addView(label("Portal interno do Aura Browser", 14f, muted))
        heading.addView(titleBlock, LinearLayout.LayoutParams(0, -2, 1f))
        val filters = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        listOf("Todas", "Tecnologia", "Design", "TV & Sala").forEach { category ->
            filters.addView(action(category, selectedCategory == category) {
                selectedCategory = category; showHome()
            }, LinearLayout.LayoutParams(-2, dp(42)).apply { leftMargin = dp(5) })
        }
        heading.addView(filters)
        portal.addView(heading)

        val cards = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val articles = listOf(
            Triple("TECNOLOGIA", "Simplicidade e previsibilidade em interfaces web", "Estado centralizado e delegação de eventos evitam comportamentos inesperados."),
            Triple("DESIGN", "Variáveis CSS para temas consistentes", "Tokens semânticos em :root facilitam alternar entre Claro, Escuro e Cyberpunk sem duplicar regras."),
            Triple("TV & SALA", "Navegador na Smart TV com o mesmo layout do PC", "Manter abas, omnibox e favoritos visíveis dentro da sala.")
        )
        articles.filter {
            selectedCategory == "Todas" ||
            (selectedCategory == "Tecnologia" && it.first == "TECNOLOGIA") ||
            (selectedCategory == "Design" && it.first == "DESIGN") ||
            (selectedCategory == "TV & Sala" && it.first == "TV & SALA")
        }.forEach { article ->
            val articleCard = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; setPadding(dp(22), dp(20), dp(20), dp(18))
                background = shape(card, 22, border); isFocusable = true; isClickable = true
                setOnClickListener { Toast.makeText(this@MainActivity, article.second, Toast.LENGTH_SHORT).show() }
            }
            articleCard.addView(label(article.first, 12f, accent, true))
            articleCard.addView(label(article.second, 18f, white, true), LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
            articleCard.addView(label(article.third, 15f, muted), LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
            cards.addView(articleCard, LinearLayout.LayoutParams(0, dp(190), 1f).apply {
                leftMargin = dp(8); rightMargin = dp(8); topMargin = dp(18)
            })
        }
        portal.addView(cards)
        outer.addView(portal)
        homePanel.removeAllViews()
        homePanel.addView(outer)
    }

    private fun showNotes() {
        showingHome = true; webView.visibility = View.GONE; homePanel.visibility = View.VISIBLE
        homePanel.removeAllViews()
        val notes = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(35), dp(30), dp(35), dp(30)) }
        notes.addView(label("Notas", 26f, white, true))
        notes.addView(label("Seu espaço de anotações do 00 Browser.", 16f, muted))
        homePanel.addView(notes); address.setText("aura://notes")
    }

    private fun navigate(input: String) {
        val value = input.trim()
        if (value.isEmpty()) { address.requestFocus(); return }
        if (value.startsWith("aura://")) { showHome(); return }
        val url = when {
            value.startsWith("https://") || value.startsWith("http://") -> value
            value.contains(".") && !value.contains(" ") -> "https://$value"
            else -> "https://www.google.com/search?q=" + java.net.URLEncoder.encode(value, "UTF-8")
        }
        showingHome = false; homePanel.visibility = View.GONE; webView.visibility = View.VISIBLE
        tabLabel.text = url.substringAfter("://").take(24); address.setText(url)
        webView.loadUrl(url); webView.requestFocus()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            if (!showingHome && webView.canGoBack()) { webView.goBack(); return true }
            if (!showingHome) { showHome(); return true }
        }
        if (keyCode == KeyEvent.KEYCODE_MENU) { Toast.makeText(this, "Menu do 00 Browser", Toast.LENGTH_SHORT).show(); return true }
        return super.onKeyDown(keyCode, event)
    }

    override fun onDestroy() {
        if (::webView.isInitialized) { webView.stopLoading(); webView.destroy() }
        super.onDestroy()
    }
}
