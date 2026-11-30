package com.zero.browser

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.inputmethod.EditorInfo
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebSettings
import android.webkit.WebViewClient
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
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
        tabs.addView(BrowserLogoView(this), LinearLayout.LayoutParams(dp(112), dp(40)))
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
        val searchEngines = arrayOf("Google", "Bing", "DuckDuckGo", "Yahoo", "Ecosia")
        val enginePicker = android.widget.Spinner(this).apply {
            adapter = android.widget.ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, searchEngines)
            val saved = getSharedPreferences("browser_settings", MODE_PRIVATE).getString("search_engine", "Google")
            setSelection(searchEngines.indexOf(saved).coerceAtLeast(0))
            onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
                override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
                override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                    getSharedPreferences("browser_settings", MODE_PRIVATE).edit().putString("search_engine", searchEngines[position]).apply()
                }
            }
        }
        omnibox.addView(enginePicker, LinearLayout.LayoutParams(dp(118), dp(42)))
        address = EditText(this).apply {
            hint = "Pesquisar ou digitar endereço"; setHintTextColor(muted); setTextColor(white); textSize = 16f
            setSingleLine(true); setPadding(dp(12), 0, dp(8), 0); background = null
            imeOptions = EditorInfo.IME_ACTION_GO
            setOnEditorActionListener { _, _, _ -> navigate(address.text.toString()); true }
        }
        omnibox.addView(address, LinearLayout.LayoutParams(0, -1, 1f))
        omnibox.addView(toolbar("★") { Toast.makeText(this, "Página adicionada aos favoritos", Toast.LENGTH_SHORT).show() }, LinearLayout.LayoutParams(dp(40), -1))
        omnibox.addView(action("Ir", true) { navigate(address.text.toString()) }, LinearLayout.LayoutParams(dp(54), dp(42)))
        nav.addView(omnibox, LinearLayout.LayoutParams(0, -1, 1f).apply { leftMargin = dp(12); rightMargin = dp(12) })
        nav.addView(toolbar("◐") { Toast.makeText(this, "Tema do navegador", Toast.LENGTH_SHORT).show() }, LinearLayout.LayoutParams(dp(38), -1))
        nav.addView(toolbar("⋮") { showSettings() }, LinearLayout.LayoutParams(dp(38), -1))
        root.addView(nav)

        // Favorites row
        val favorites = strip(34, Color.rgb(22, 8, 39)).apply { setPadding(dp(12), 0, dp(12), 0) }
        favorites.addView(label("FAVORITOS", 12f, muted, true), LinearLayout.LayoutParams(dp(96), -1))
        listOf("★  Nova Aba", "★  TechPulse", "★  Notas", "★  Configurações").forEachIndexed { index, name ->
            favorites.addView(label(name, 13f, white).apply {
                setPadding(dp(8), 0, dp(12), 0); isFocusable = true
                setOnClickListener { when (index) { 0, 1 -> showHome(); 2 -> showNotes(); else -> showSettings() } }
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
            val prefs = getSharedPreferences("browser_settings", MODE_PRIVATE)
            settings.javaScriptEnabled = prefs.getBoolean("javascript", true)
            settings.domStorageEnabled = prefs.getBoolean("dom_storage", true)
            settings.loadsImagesAutomatically = prefs.getBoolean("images", true)
            settings.textZoom = prefs.getInt("text_zoom", 100)
            settings.userAgentString = if (prefs.getBoolean("desktop_mode", false)) "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 Chrome/120.0.0.0 Safari/537.36" else WebSettings.getDefaultUserAgent(this@MainActivity)
            CookieManager.getInstance().setAcceptCookie(prefs.getBoolean("cookies", true))
            isFocusable = true; isFocusableInTouchMode = true
        }
        root.addView(homePanel, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(webView, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun showHome() {
        showingHome = true; homePanel.visibility = View.VISIBLE; webView.visibility = View.GONE
        tabLabel.text = "TechPulse Notícias"; address.setText("")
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


    private fun showSettings() {
        showingHome = true
        webView.visibility = View.GONE
        homePanel.visibility = View.VISIBLE
        address.setText("00://settings")
        tabLabel.text = "Configurações"
        homePanel.removeAllViews()

        val prefs = getSharedPreferences("browser_settings", MODE_PRIVATE)
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(34), dp(26), dp(34), dp(32))
            setBackgroundColor(bg)
        }
        page.addView(label("Configurações", 28f, white, true))
        page.addView(label("Personalize sua experiência no 00 Browser", 15f, muted),
            LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(22) })

        fun section(title: String, description: String) {
            page.addView(label(title, 19f, white, true),
                LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(18) })
            page.addView(label(description, 13f, muted),
                LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })
        }
        fun settingSwitch(title: String, detail: String, key: String, default: Boolean, changed: (Boolean) -> Unit) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(14), dp(8), dp(14), dp(8))
                background = shape(panel, 14, border)
                isFocusable = true
            }
            val texts = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            texts.addView(label(title, 15f, white, true))
            texts.addView(label(detail, 12f, muted))
            row.addView(texts, LinearLayout.LayoutParams(0, -2, 1f))
            val toggle = Switch(this).apply {
                isChecked = prefs.getBoolean(key, default)
                setOnCheckedChangeListener { _, checked ->
                    prefs.edit().putBoolean(key, checked).apply()
                    changed(checked)
                }
            }
            row.addView(toggle)
            page.addView(row, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(7) })
        }
        fun settingButton(title: String, detail: String, click: () -> Unit) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(14), dp(12), dp(14), dp(12))
                background = shape(panel, 14, border)
                isFocusable = true
                isClickable = true
                setOnClickListener { click() }
            }
            row.addView(label(title, 15f, white, true))
            row.addView(label(detail, 12f, muted))
            page.addView(row, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(7) })
        }

        section("Geral", "Preferências principais do navegador")
        val engines = arrayOf("Google", "Bing", "DuckDuckGo", "Yahoo", "Ecosia")
        val engine = prefs.getString("search_engine", "Google") ?: "Google"
        settingButton("Mecanismo de pesquisa", engine) {
            AlertDialog.Builder(this).setTitle("Escolher pesquisa")
                .setSingleChoiceItems(engines, engines.indexOf(engine).coerceAtLeast(0)) { dialog, which ->
                    prefs.edit().putString("search_engine", engines[which]).apply()
                    dialog.dismiss()
                    showSettings()
                }.setNegativeButton("Cancelar", null).show()
        }
        settingButton("Página inicial", prefs.getString("home_page", "Página inicial do 00") ?: "Página inicial do 00") {
            val field = EditText(this).apply {
                setText(prefs.getString("home_url", ""))
                hint = "https://exemplo.com"
                setSingleLine(true)
            }
            AlertDialog.Builder(this).setTitle("Página inicial personalizada")
                .setMessage("Deixe vazio para usar a página inicial do 00 Browser.")
                .setView(field)
                .setPositiveButton("Salvar") { _, _ ->
                    prefs.edit().putString("home_url", field.text.toString().trim())
                        .putString("home_page", if (field.text.isNullOrBlank()) "Página inicial do 00" else field.text.toString().trim()).apply()
                    showSettings()
                }.setNegativeButton("Cancelar", null).show()
        }

        section("Sites e conteúdo", "Controle como as páginas são exibidas")
        settingSwitch("JavaScript", "Permite que sites tenham funções interativas", "javascript", true) {
            webView.settings.javaScriptEnabled = it
        }
        settingSwitch("Armazenamento de sites", "Permite que sites salvem preferências e sessões", "dom_storage", true) {
            webView.settings.domStorageEnabled = it
        }
        settingSwitch("Carregar imagens", "Exibe imagens das páginas visitadas", "images", true) {
            webView.settings.loadsImagesAutomatically = it
        }
        settingSwitch("Versão para computador", "Solicita aos sites a versão desktop", "desktop_mode", false) {
            webView.settings.userAgentString = if (it) {
                "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 Chrome/120.0.0.0 Safari/537.36"
            } else WebSettings.getDefaultUserAgent(this)
            Toast.makeText(this, "Preferência salva. Recarregue a página para aplicar.", Toast.LENGTH_SHORT).show()
        }

        section("Privacidade e segurança", "Ferramentas para cuidar dos seus dados")
        settingSwitch("Aceitar cookies", "Necessário para manter login e preferências em muitos sites", "cookies", true) {
            CookieManager.getInstance().setAcceptCookie(it)
        }
        settingButton("Limpar dados de navegação", "Apagar cache, histórico e cookies armazenados") {
            AlertDialog.Builder(this).setTitle("Limpar dados?")
                .setMessage("Isso pode desconectar você de sites. Esta ação não pode ser desfeita.")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Limpar") { _, _ ->
                    webView.clearCache(true)
                    webView.clearHistory()
                    CookieManager.getInstance().removeAllCookies(null)
                    CookieManager.getInstance().flush()
                    Toast.makeText(this, "Dados de navegação limpos", Toast.LENGTH_SHORT).show()
                }.show()
        }

        section("Acessibilidade", "Ajustes para facilitar a leitura na TV")
        settingButton("Tamanho do texto", "Atual: ${prefs.getInt("text_zoom", 100)}%") {
            val levels = arrayOf("75%", "90%", "100%", "110%", "125%", "150%")
            val values = intArrayOf(75, 90, 100, 110, 125, 150)
            val current = prefs.getInt("text_zoom", 100)
            AlertDialog.Builder(this).setTitle("Tamanho do texto")
                .setSingleChoiceItems(levels, values.indexOf(current).coerceAtLeast(0)) { dialog, which ->
                    prefs.edit().putInt("text_zoom", values[which]).apply()
                    webView.settings.textZoom = values[which]
                    dialog.dismiss()
                    showSettings()
                }.setNegativeButton("Cancelar", null).show()
        }
        settingButton("Sobre o 00 Browser", "Versão 1.0 • Navegador experimental para Android TV") {
            AlertDialog.Builder(this).setTitle("00 Browser")
                .setMessage("Navegador experimental para Android TV e Google TV. Usa o Android System WebView; a compatibilidade depende do sistema e dos sites.")
                .setPositiveButton("OK", null).show()
        }
        homePanel.addView(page)
    }

    private fun showNotes() {
        showingHome = true; webView.visibility = View.GONE; homePanel.visibility = View.VISIBLE
        homePanel.removeAllViews()
        val notes = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(35), dp(30), dp(35), dp(30)) }
        notes.addView(label("Notas", 26f, white, true))
        notes.addView(label("Seu espaço de anotações do 00 Browser.", 16f, muted))
        homePanel.addView(notes); address.setText("")
    }

    private fun navigate(input: String) {
        val value = input.trim()
        if (value.isEmpty()) { address.requestFocus(); return }
        if (value.startsWith("00://")) { showHome(); return }
        val url = when {
            value.startsWith("https://") || value.startsWith("http://") -> value
            value.contains(".") && !value.contains(" ") -> "https://$value"
            else -> {
                val query = java.net.URLEncoder.encode(value, "UTF-8")
                when (getSharedPreferences("browser_settings", MODE_PRIVATE).getString("search_engine", "Google")) {
                    "Bing" -> "https://www.bing.com/search?q=$query"
                    "DuckDuckGo" -> "https://duckduckgo.com/?q=$query"
                    "Yahoo" -> "https://search.yahoo.com/search?p=$query"
                    "Ecosia" -> "https://www.ecosia.org/search?q=$query"
                    else -> "https://www.google.com/search?q=$query"
                }
            }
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


private class BrowserLogoView(context: android.content.Context) : View(context) {
    private val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    override fun onDraw(canvas: android.graphics.Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat(); val h = height.toFloat()
        val shader = android.graphics.LinearGradient(0f, 0f, w, h,
            intArrayOf(Color.rgb(63, 231, 235), Color.rgb(91, 151, 255), Color.rgb(232, 70, 199)),
            null, android.graphics.Shader.TileMode.CLAMP)
        p.shader = shader; p.style = android.graphics.Paint.Style.STROKE; p.strokeWidth = 2.4f
        canvas.drawRoundRect(android.graphics.RectF(2f, 2f, w-2f, h-2f), 12f, 12f, p)
        canvas.drawOval(android.graphics.RectF(w*.13f, h*.12f, w*.34f, h*.68f), p)
        canvas.drawOval(android.graphics.RectF(w*.18f, h*.20f, w*.29f, h*.60f), p)
        p.style = android.graphics.Paint.Style.FILL; p.textAlign = android.graphics.Paint.Align.LEFT
        p.typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
        p.textSize = 10f
        canvas.drawText("BROWSER", w*.39f, h*.57f, p)
        p.shader = null
    }
}
