package com.zero.browser

import android.app.Activity
import android.app.AlertDialog
import android.app.DownloadManager
import android.os.Environment
import android.os.Bundle
import android.content.Intent
import android.net.Uri
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.PixelFormat
import android.graphics.drawable.BitmapDrawable
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.Drawable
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
import org.json.JSONArray

private class AmbilightGlowDrawable(private val strength: Int) : Drawable() {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun draw(canvas: Canvas) {
        val b = bounds
        val w = b.width().toFloat()
        val h = b.height().toFloat()
        if (w <= 0f || h <= 0f || strength <= 0) return

        val radius = minOf(w, h) * 0.62f
        fun glow(x: Float, y: Float, rgb: Int, alpha: Int) {
            paint.shader = RadialGradient(
                x, y, radius,
                intArrayOf(Color.argb(alpha, Color.red(rgb), Color.green(rgb), Color.blue(rgb)),
                    Color.argb(alpha / 2, Color.red(rgb), Color.green(rgb), Color.blue(rgb)),
                    Color.TRANSPARENT),
                floatArrayOf(0f, 0.42f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawRect(b, paint)
        }

        // Brilho difuso projetado para dentro da tela, sem desenhar uma moldura.
        glow(w / 2f, 0f, Color.rgb(45, 145, 255), strength)
        glow(w, h / 2f, Color.rgb(115, 75, 235), strength * 3 / 4)
        glow(w / 2f, h, Color.rgb(35, 115, 225), strength * 2 / 3)
        glow(0f, h / 2f, Color.rgb(155, 65, 210), strength * 3 / 4)
        paint.shader = null
    }

    override fun setAlpha(alpha: Int) {}
    override fun setColorFilter(colorFilter: android.graphics.ColorFilter?) {}
    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

class MainActivity : Activity() {
    private lateinit var root: LinearLayout
    private lateinit var address: EditText
    private lateinit var webView: WebView
    private lateinit var browserArea: LinearLayout
    private lateinit var videoPanel: LinearLayout
    private var videoPanelOpen = false
    private lateinit var homePanel: ScrollView
    private lateinit var tabLabel: TextView
    private val prefsName = "browser_settings"
    private val PICK_BACKGROUND = 4102
    private var showingHome = true
    private var selectedCategory = "Todas"
    private val currentTheme: String get() = getSharedPreferences(prefsName, MODE_PRIVATE).getString("theme", "Cyberpunk") ?: "Cyberpunk"
    private val bg: Int get() = when (currentTheme) { "Claro" -> Color.rgb(240,244,250); "Azul" -> Color.rgb(5,17,35); "Escuro" -> Color.rgb(13,16,22); else -> Color.rgb(13,6,27) }
    private val top: Int get() = when (currentTheme) { "Claro" -> Color.rgb(224,231,241); "Azul" -> Color.rgb(9,31,58); "Escuro" -> Color.rgb(25,29,38); else -> Color.rgb(25,10,44) }
    private val panel: Int get() = when (currentTheme) { "Claro" -> Color.WHITE; "Azul" -> Color.rgb(13,43,75); "Escuro" -> Color.rgb(30,35,46); else -> Color.rgb(30,12,53) }
    private val card: Int get() = when (currentTheme) { "Claro" -> Color.rgb(232,238,247); "Azul" -> Color.rgb(17,55,91); "Escuro" -> Color.rgb(40,47,61); else -> Color.rgb(43,20,76) }
    private val border: Int get() = when (currentTheme) { "Claro" -> Color.rgb(170,185,207); "Azul" -> Color.rgb(36,103,160); "Escuro" -> Color.rgb(75,85,105); else -> Color.rgb(83,39,151) }
    private val pink: Int get() = when (currentTheme) { "Claro" -> Color.rgb(35,103,190); "Azul" -> Color.rgb(52,151,235); "Escuro" -> Color.rgb(115,145,220); else -> Color.rgb(235,66,164) }
    private val white: Int get() = if (currentTheme == "Claro") Color.rgb(25,35,50) else Color.rgb(246,239,255)
    private val muted: Int get() = if (currentTheme == "Claro") Color.rgb(85,100,120) else Color.rgb(184,160,211)
    private val accent: Int get() = pink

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
        applyTvEffects()
    }

    private fun buildInterface() {
        root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(bg) }

        // Top tab strip
        val tabs = strip(44, top).apply { setPadding(dp(10), 0, dp(12), 0) }
        tabs.addView(BrowserLogoView(this), LinearLayout.LayoutParams(dp(84), dp(36)))
        val active = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), 0, dp(12), 0); background = shape(panel, 13, border)
        }
        tabLabel = label("TechPulse Notícias", 13f, white, true)
        active.addView(tabLabel, LinearLayout.LayoutParams(0, -1, 1f))
        active.addView(label("×", 18f, muted), LinearLayout.LayoutParams(dp(20), -1))
        tabs.addView(active, LinearLayout.LayoutParams(dp(196), dp(42)))
        tabs.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
        tabs.addView(label("+", 22f, white, true).apply {
            gravity = Gravity.CENTER; isFocusable = true
            setOnClickListener { startActivity(Intent(this@MainActivity, IncognitoActivity::class.java)) }
        }, LinearLayout.LayoutParams(dp(34), -1))
        tabs.addView(toolbar("🧩") { showExtensionInfo() }, LinearLayout.LayoutParams(dp(42), -1))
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
        omnibox.addView(toolbar("★") { addCurrentFavorite() }, LinearLayout.LayoutParams(dp(40), -1))
        omnibox.addView(action("Ir", true) { navigate(address.text.toString()) }, LinearLayout.LayoutParams(dp(54), dp(42)))
        nav.addView(omnibox, LinearLayout.LayoutParams(0, -1, 1f).apply { leftMargin = dp(12); rightMargin = dp(12) })
        nav.addView(toolbar("◐") { Toast.makeText(this, "Tema do navegador", Toast.LENGTH_SHORT).show() }, LinearLayout.LayoutParams(dp(38), -1))
        nav.addView(toolbar("▤") { toggleVideoPanel() }, LinearLayout.LayoutParams(dp(38), -1))
        nav.addView(toolbar("⋮") { showSettings() }, LinearLayout.LayoutParams(dp(38), -1))
        root.addView(nav)

        homePanel = ScrollView(this).apply { setFillViewport(true); setBackgroundColor(bg) }
        webView = WebView(this).apply {
            setBackgroundColor(bg)
            settings.javaScriptEnabled = true; settings.domStorageEnabled = true
            settings.loadsImagesAutomatically = true; settings.useWideViewPort = true
            settings.loadWithOverviewMode = true
            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    val pageUrl = url ?: return
                    if (pageUrl.startsWith("http://") || pageUrl.startsWith("https://")) {
                        applyPageTheme()
                        scanPageVideos()
                        saveVisitedSite(pageUrl, view?.title ?: pageUrl)
                        if (!showingHome) {
                            tabLabel.text = (view?.title ?: pageUrl).take(24)
                            address.setText(pageUrl)
                        }
                    }
                }
            }
            webChromeClient = WebChromeClient()
            val prefs = getSharedPreferences("browser_settings", MODE_PRIVATE)
            settings.javaScriptEnabled = prefs.getBoolean("javascript", true)
            settings.domStorageEnabled = prefs.getBoolean("dom_storage", true)
            settings.loadsImagesAutomatically = prefs.getBoolean("images", true)
            settings.textZoom = prefs.getInt("text_zoom", 100)
            settings.userAgentString = if (prefs.getBoolean("desktop_mode", false)) "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 Chrome/120.0.0.0 Safari/537.36" else WebSettings.getDefaultUserAgent(this@MainActivity)
            CookieManager.getInstance().setAcceptCookie(prefs.getBoolean("cookies", true))
            isFocusable = true; isFocusableInTouchMode = true
        }
        browserArea = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        videoPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(12), dp(12), dp(12))
            setBackgroundColor(panel)
            visibility = View.GONE
        }
        browserArea.addView(homePanel, LinearLayout.LayoutParams(0, -1, 1f))
        browserArea.addView(webView, LinearLayout.LayoutParams(0, -1, 1f))
        browserArea.addView(videoPanel, LinearLayout.LayoutParams(dp(270), -1))
        root.addView(browserArea, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }


    private fun toggleVideoPanel() {
        if (!::videoPanel.isInitialized) return
        videoPanelOpen = !videoPanelOpen
        videoPanel.visibility = if (videoPanelOpen) View.VISIBLE else View.GONE
        if (videoPanelOpen) scanPageVideos()
    }

    private fun scanPageVideos() {
        if (!::webView.isInitialized || !::videoPanel.isInitialized || showingHome) return
        val script = """
            (function(){
              const found = new Map();
              const add = (url, title) => {
                try {
                  const u = new URL(url, location.href);
                  if (u.protocol !== "https:" && u.protocol !== "http:") return;
                  if (!/\\.(mp4|webm|ogv|mov|m4v)(?:$|[?#])/i.test(u.href)) return;
                  found.set(u.href, title || u.pathname.split("/").pop() || "Vídeo");
                } catch(e) {}
              };
              document.querySelectorAll("video").forEach((v, i) => {
                add(v.currentSrc || v.src, v.getAttribute("title") || ("Vídeo " + (i+1)));
                v.querySelectorAll("source").forEach(s => add(s.src, s.getAttribute("type") || "Vídeo"));
              });
              document.querySelectorAll('a[href]').forEach(a => add(a.href, a.textContent.trim()));
              return JSON.stringify(Array.from(found, ([url,title]) => ({url,title})).slice(0,40));
            })();
        """.trimIndent()
        webView.evaluateJavascript(script) { result ->
            runOnUiThread {
                val raw = try { org.json.JSONTokener(result ?: "\"[]\"").nextValue() as? String ?: "[]" } catch (_: Exception) { "[]" }
                renderVideoItems(JSONArray(raw))
            }
        }
    }

    private fun renderVideoItems(items: JSONArray) {
        if (!::videoPanel.isInitialized) return
        videoPanel.removeAllViews()
        videoPanel.addView(label("Vídeos desta página", 17f, white, true), LinearLayout.LayoutParams(-1, dp(42)))
        videoPanel.addView(label("Arquivos de mídia com endereço direto.", 11f, muted), LinearLayout.LayoutParams(-1, dp(42)))
        if (items.length() == 0) {
            videoPanel.addView(label("Nenhum vídeo direto detectado. Players protegidos ou externos podem não aparecer.", 13f, muted))
            return
        }
        val list = ScrollView(this)
        val rows = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        for (i in 0 until items.length()) {
            val item = items.optJSONObject(i) ?: continue
            val url = item.optString("url")
            val title = item.optString("title").ifBlank { "Vídeo " + (i + 1) }
            rows.addView(action("⬇  " + title.take(32), false) { downloadPageVideo(url, title) },
                LinearLayout.LayoutParams(-1, dp(48)).apply { bottomMargin = dp(7) })
        }
        list.addView(rows)
        videoPanel.addView(list, LinearLayout.LayoutParams(-1, 0, 1f))
    }

    private fun downloadPageVideo(url: String, title: String) {
        try {
            val uri = Uri.parse(url)
            if (uri.scheme != "https" && uri.scheme != "http") {
                Toast.makeText(this, "Endereço de vídeo inválido", Toast.LENGTH_SHORT).show()
                return
            }
            val safeName = title.substringAfterLast('/').substringBefore('?')
                .replace(Regex("[^A-Za-z0-9._-]"), "_").take(70).ifBlank { "video.mp4" }
            val request = DownloadManager.Request(uri)
                .setTitle(safeName)
                .setDescription("Download solicitado pelo 00 Browser")
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationInExternalFilesDir(this, Environment.DIRECTORY_DOWNLOADS, safeName)
            (getSystemService(DOWNLOAD_SERVICE) as DownloadManager).enqueue(request)
            Toast.makeText(this, "Download iniciado", Toast.LENGTH_SHORT).show()
        } catch (_: Exception) {
            Toast.makeText(this, "Não foi possível iniciar o download", Toast.LENGTH_LONG).show()
        }
    }

    private fun applyPageTheme() {
        if (!::webView.isInitialized) return
        val enabled = getSharedPreferences(prefsName, MODE_PRIVATE).getBoolean("adapt_page_theme", false)
        if (!enabled) {
            webView.evaluateJavascript("(function(){var e=document.getElementById('00-browser-theme');if(e)e.remove();})();", null)
            return
        }
        val pageBg = when (currentTheme) { "Claro" -> "#F0F4FA"; "Azul" -> "#07172B"; "Escuro" -> "#0D1016"; else -> "#10091C" }
        val pageText = if (currentTheme == "Claro") "#1A2433" else "#EEE8F7"
        val pageCard = when (currentTheme) { "Claro" -> "#E5EBF4"; "Azul" -> "#102B49"; "Escuro" -> "#202735"; else -> "#24133A" }
        val colorScheme = if (currentTheme == "Claro") "light" else "dark"
        val css = "html,body{background:$pageBg!important;color:$pageText!important;color-scheme:$colorScheme!important}" +
            "body,main,section,article,header,footer,nav,aside,form{background-color:transparent!important;color:$pageText!important}" +
            "input,textarea,select,button,[role=button]{background-color:$pageCard!important;color:$pageText!important;border-color:#7652A8!important}" +
            "a{color:#B99AFF!important}"
        val script = "(function(){var id='00-browser-theme';var old=document.getElementById(id);if(old)old.remove();var st=document.createElement('style');st.id=id;st.textContent=" + org.json.JSONObject.quote(css) + ";(document.head||document.documentElement).appendChild(st);})();"
        webView.evaluateJavascript(script, null)
    }

    private fun showExtensionInfo() {
        AlertDialog.Builder(this)
            .setTitle("Extensões")
            .setMessage("O 00 Browser está usando o Android System WebView. Esse mecanismo não oferece suporte direto às extensões da Chrome Web Store. Por isso, extensões do Chrome ainda não podem ser instaladas ou ativadas aqui. Para oferecer extensões reais, será necessário integrar um mecanismo de navegador compatível.")
            .setPositiveButton("Entendi", null)
            .show()
    }

    private fun readVisitedSites(): JSONArray {
        val raw = getSharedPreferences(prefsName, MODE_PRIVATE).getString("visited_sites_json", "[]") ?: "[]"
        return try { JSONArray(raw) } catch (_: Exception) { JSONArray() }
    }

    private fun saveVisitedSite(url: String, title: String) {
        val sites = readVisitedSites()
        val updated = JSONArray()
        updated.put(org.json.JSONObject().put("url", url).put("title", title))
        for (i in 0 until sites.length()) {
            val item = sites.optJSONObject(i) ?: continue
            if (item.optString("url") != url && updated.length() < 20) updated.put(item)
        }
        getSharedPreferences(prefsName, MODE_PRIVATE).edit()
            .putString("visited_sites_json", updated.toString()).apply()
    }

    private fun readFavorites(): JSONArray {
        val raw = getSharedPreferences(prefsName, MODE_PRIVATE).getString("favorites_json", "[]") ?: "[]"
        return try { JSONArray(raw) } catch (_: Exception) { JSONArray() }
    }

    private fun addCurrentFavorite() {
        val url = webView.url ?: address.text.toString().trim()
        if (url.isBlank() || url == "about:blank") {
            Toast.makeText(this, "Abra uma página antes de favoritar", Toast.LENGTH_SHORT).show()
            return
        }
        val favorites = readFavorites()
        for (i in 0 until favorites.length()) {
            if (favorites.optJSONObject(i)?.optString("url") == url) {
                Toast.makeText(this, "Essa página já está nos favoritos", Toast.LENGTH_SHORT).show()
                return
            }
        }
        favorites.put(org.json.JSONObject().put("url", url).put("title", webView.title ?: url))
        getSharedPreferences(prefsName, MODE_PRIVATE).edit().putString("favorites_json", favorites.toString()).apply()
        Toast.makeText(this, "Adicionado aos favoritos da tela inicial", Toast.LENGTH_SHORT).show()
        if (showingHome) showHome()
    }

    private fun showHome() {
        showingHome = true; homePanel.visibility = View.VISIBLE; webView.visibility = View.GONE; if (::videoPanel.isInitialized) videoPanel.visibility = View.GONE; videoPanelOpen = false
        tabLabel.text = "TechPulse Notícias"; address.setText("")
        val outer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(28), dp(22), dp(28), dp(22)); setBackgroundColor(if (getSharedPreferences(prefsName, MODE_PRIVATE).getString("home_background_uri", null).isNullOrBlank()) bg else Color.TRANSPARENT)
        }
        outer.addView(label("Sites visitados recentemente", 22f, white, true),
            LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) })
        val recentSites = readVisitedSites()
        if (recentSites.length() == 0) {
            outer.addView(label("Os sites que você abrir aparecerão aqui para acesso rápido.", 15f, muted))
        } else {
            val recentList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            for (i in 0 until minOf(8, recentSites.length())) {
                val item = recentSites.optJSONObject(i) ?: continue
                val url = item.optString("url")
                val name = item.optString("title").ifBlank { url }
                recentList.addView(action("↗  $name", false) { navigate(url) },
                    LinearLayout.LayoutParams(-1, dp(54)).apply { bottomMargin = dp(8) })
            }
            outer.addView(recentList)
        }
        val savedFavorites = readFavorites()
        if (savedFavorites.length() > 0) {
            outer.addView(label("Seus favoritos", 19f, white, true),
                LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(22); bottomMargin = dp(10) })
            val favoritesGrid = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            for (i in 0 until savedFavorites.length()) {
                val item = savedFavorites.optJSONObject(i) ?: continue
                val url = item.optString("url")
                val name = item.optString("title").ifBlank { url }
                favoritesGrid.addView(action("★  $name", false) { navigate(url) },
                    LinearLayout.LayoutParams(-1, dp(52)).apply { bottomMargin = dp(7) })
            }
            outer.addView(favoritesGrid)
        }
        applyHomeBackground()
        homePanel.removeAllViews()
        homePanel.addView(outer)
    }


    private fun showSettings() {
        showingHome = true
        webView.visibility = View.GONE
        if (::videoPanel.isInitialized) videoPanel.visibility = View.GONE
        videoPanelOpen = false
        homePanel.visibility = View.VISIBLE
        address.setText("")
        tabLabel.text = "Configurações"
        homePanel.removeAllViews()

        val prefs = getSharedPreferences(prefsName, MODE_PRIVATE)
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
                background = GradientDrawable(
                    GradientDrawable.Orientation.TL_BR,
                    intArrayOf(card, panel)
                ).apply { cornerRadius = dp(15).toFloat(); setStroke(dp(1), border) }
                elevation = dp(5).toFloat()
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
                background = GradientDrawable(
                    GradientDrawable.Orientation.TL_BR,
                    intArrayOf(card, panel)
                ).apply { cornerRadius = dp(15).toFloat(); setStroke(dp(1), border) }
                elevation = dp(5).toFloat()
                isFocusable = true
                isClickable = true
                setOnClickListener { click() }
            }
            row.addView(label(title, 15f, white, true))
            row.addView(label(detail, 12f, muted))
            page.addView(row, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(7) })
        }

        section("Aparência e Personalização", "Personalize a tela inicial e a identidade visual")
        settingButton("Tema visual", prefs.getString("theme", "Cyberpunk") ?: "Cyberpunk") {
            val themes = arrayOf("Cyberpunk", "Escuro", "Claro", "Azul")
            AlertDialog.Builder(this).setTitle("Tema visual").setSingleChoiceItems(themes, themes.indexOf(prefs.getString("theme", "Cyberpunk")).coerceAtLeast(0)) { d, i ->
                prefs.edit().putString("theme", themes[i]).apply(); d.dismiss(); recreate()
            }.setNegativeButton("Cancelar", null).show()
        }
        settingButton("Plano de fundo da tela inicial", prefs.getString("home_background_name", "Aurora") ?: "Aurora") {
            val choices = arrayOf("Aurora", "Gradiente escuro", "Escolher imagem do dispositivo")
            AlertDialog.Builder(this).setTitle("Plano de fundo").setItems(choices) { _, which ->
                when (which) {
                    0, 1 -> { prefs.edit().putString("home_background_name", choices[which]).remove("home_background_uri").apply(); showSettings() }
                    2 -> {
                        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply { addCategory(Intent.CATEGORY_OPENABLE); type = "image/*"; addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION) }
                        startActivityForResult(intent, PICK_BACKGROUND)
                    }
                }
            }.show()
        }
        settingButton("Tamanho da fonte", "Atual: ${prefs.getInt("text_zoom", 100)}%") {
            chooseValue("Tamanho da fonte", arrayOf("75%", "90%", "100%", "110%", "125%", "150%"), intArrayOf(75, 90, 100, 110, 125, 150).indexOf(prefs.getInt("text_zoom", 100))) { i ->
                val v = intArrayOf(75, 90, 100, 110, 125, 150)[i]; prefs.edit().putInt("text_zoom", v).apply(); webView.settings.textZoom = v; showSettings()
            }
        }

        // BUSCA E NAVEGAÇÃO — 3 opções
        section("Busca e Navegação", "Controle como as pesquisas e sugestões funcionam")
        val engines = arrayOf("Google", "Bing", "DuckDuckGo", "Yahoo", "Ecosia")
        settingButton("Motor de busca padrão", prefs.getString("search_engine", "Google") ?: "Google") {
            val current = prefs.getString("search_engine", "Google") ?: "Google"
            AlertDialog.Builder(this).setTitle("Motor de busca").setSingleChoiceItems(engines, engines.indexOf(current).coerceAtLeast(0)) { d, i ->
                prefs.edit().putString("search_engine", engines[i]).apply(); d.dismiss(); showSettings()
            }.setNegativeButton("Cancelar", null).show()
        }
        settingSwitch("Adaptar cores das páginas", "Aplica um tema escuro com detalhes roxos nos sites compatíveis", "adapt_page_theme", false) { enabled ->
            if (enabled && !showingHome) applyPageTheme()
            else if (!enabled && !showingHome) webView.reload()
        }
        settingSwitch("Abrir buscas em nova aba", "Preserva a página atual ao realizar uma busca", "search_new_tab", false) { }
        settingSwitch("Sugestões na barra de endereços", "Mostra atalhos rápidos enquanto você digita", "address_suggestions", true) { }

        // SMART TV 4K — 4 opções
        section("Smart TV 4K", "Ajustes de visualização para telas grandes")
        settingSwitch("Iluminação Ambilight", "Ativa um contorno luminoso dentro do navegador", "ambilight", false) { applyTvEffects() }
        settingButton("Intensidade do Ambilight", prefs.getString("ambilight_intensity", "Suave") ?: "Suave") {
            val levels = arrayOf("Suave", "Média", "Forte")
            val current = prefs.getString("ambilight_intensity", "Suave") ?: "Suave"
            AlertDialog.Builder(this).setTitle("Intensidade do Ambilight").setSingleChoiceItems(levels, levels.indexOf(current).coerceAtLeast(0)) { d, i ->
                prefs.edit().putString("ambilight_intensity", levels[i]).apply(); d.dismiss(); applyTvEffects(); showSettings()
            }.setNegativeButton("Cancelar", null).show()
        }
        settingButton("Escala da interface na TV", prefs.getString("tv_scale", "110%") ?: "110%") {
            val levels = arrayOf("90%", "100%", "110%", "125%", "140%")
            val current = prefs.getString("tv_scale", "110%") ?: "110%"
            AlertDialog.Builder(this).setTitle("Escala da interface").setSingleChoiceItems(levels, levels.indexOf(current).coerceAtLeast(0)) { d, i ->
                prefs.edit().putString("tv_scale", levels[i]).apply(); d.dismiss(); recreate()
            }.setNegativeButton("Cancelar", null).show()
        }
        settingSwitch("Modo Cinema", "Oculta as barras do sistema para ampliar a visualização", "cinema_mode", false) { applyTvEffects() }

        section("Gerenciamento", "Faça cópia ou restaure suas preferências")
        settingButton("Exportar Configurações", "Compartilhar uma cópia das suas preferências") {
            val data = prefs.all.entries.joinToString("\\n") { "${it.key}=${it.value}" }
            val send = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, data) }
            startActivity(Intent.createChooser(send, "Exportar configurações"))
        }
        settingButton("Restaurar Padrões", "Voltar às configurações originais do navegador") {
            AlertDialog.Builder(this).setTitle("Restaurar padrões?").setMessage("Todas as preferências personalizadas serão redefinidas.")
                .setNegativeButton("Cancelar", null).setPositiveButton("Restaurar") { _, _ ->
                    prefs.edit().clear().apply(); showSettings()
                }.show()
        }
        settingButton("Limpar dados de navegação", "Apagar cache, histórico e cookies armazenados") {
            AlertDialog.Builder(this).setTitle("Limpar dados?").setMessage("Isso pode desconectar você de sites. Esta ação não pode ser desfeita.")
                .setNegativeButton("Cancelar", null).setPositiveButton("Limpar") { _, _ ->
                    webView.clearCache(true); webView.clearHistory(); CookieManager.getInstance().removeAllCookies(null); CookieManager.getInstance().flush()
                    Toast.makeText(this, "Dados de navegação limpos", Toast.LENGTH_SHORT).show()
                }.show()
        }
        settingButton("Sobre o 00 Browser", "Versão 1.0 • Navegador experimental para Android TV") {
            AlertDialog.Builder(this).setTitle("00 Browser").setMessage("Navegador experimental para Android TV e Google TV. Usa o Android System WebView; a compatibilidade depende do sistema e dos sites.").setPositiveButton("OK", null).show()
        }

        homePanel.addView(page)
        applyTvEffects()
    }

    private fun applyTvEffects() {
        if (!::root.isInitialized) return
        val prefs = getSharedPreferences(prefsName, MODE_PRIVATE)
        val scale = (prefs.getString("tv_scale", "110%") ?: "110%").removeSuffix("%").toFloatOrNull()?.div(100f) ?: 1.1f
        root.scaleX = scale
        root.scaleY = scale
        val enabled = prefs.getBoolean("ambilight", false)
        val level = prefs.getString("ambilight_intensity", "Suave")
        val glowAlpha = when (level) { "Forte" -> 58; "Média" -> 34; else -> 20 }
        // O drawable é desenhado sobre a interface com gradientes radiais suaves.
        // Assim o efeito continua visível mesmo quando as barras e páginas têm fundo opaco.
        root.background = GradientDrawable().apply { setColor(bg) }
        root.foreground = if (enabled) AmbilightGlowDrawable(glowAlpha) else null
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = if (prefs.getBoolean("cinema_mode", false)) (View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY) else View.SYSTEM_UI_FLAG_VISIBLE
    }

    private fun chooseValue(title: String, labels: Array<String>, selected: Int, picked: (Int) -> Unit) {
        AlertDialog.Builder(this).setTitle(title).setSingleChoiceItems(labels, selected.coerceIn(0, labels.lastIndex)) { d, which -> d.dismiss(); picked(which) }
            .setNegativeButton("Cancelar", null).show()
    }

    private fun applyHomeBackground() {
        val prefs = getSharedPreferences(prefsName, MODE_PRIVATE)
        val uriText = prefs.getString("home_background_uri", null)
        if (!uriText.isNullOrBlank()) {
            try {
                val bitmap = contentResolver.openInputStream(Uri.parse(uriText))?.use { BitmapFactory.decodeStream(it) }
                if (bitmap != null) homePanel.background = BitmapDrawable(resources, bitmap)
            } catch (_: Exception) { homePanel.setBackgroundColor(bg) }
        } else {
            homePanel.setBackgroundColor(if (prefs.getString("home_background_name", "Aurora") == "Aurora") bg else Color.rgb(7, 9, 18))
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == PICK_BACKGROUND && resultCode == RESULT_OK) {
            val uri = data?.data ?: return
            try {
                contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: Exception) { }
            getSharedPreferences(prefsName, MODE_PRIVATE).edit()
                .putString("home_background_uri", uri.toString())
                .putString("home_background_name", "Imagem personalizada")
                .apply()
            showSettings()
            Toast.makeText(this, "Imagem de fundo selecionada", Toast.LENGTH_SHORT).show()
        }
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
            value.startsWith("https://") -> value
            value.startsWith("http://") -> if (getSharedPreferences(prefsName, MODE_PRIVATE).getBoolean("https_only", false)) value.replaceFirst("http://", "https://") else value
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
            if (videoPanelOpen) { videoPanelOpen = false; videoPanel.visibility = View.GONE; return true }
            if (!showingHome && webView.canGoBack()) { webView.goBack(); return true }
            if (!showingHome) { showHome(); return true }
        }
        if (keyCode == KeyEvent.KEYCODE_MENU) { Toast.makeText(this, "Menu do 00 Browser", Toast.LENGTH_SHORT).show(); return true }
        return super.onKeyDown(keyCode, event)
    }

    override fun onDestroy() {
        if (::webView.isInitialized) {
            if (getSharedPreferences(prefsName, MODE_PRIVATE).getBoolean("auto_clear_history", false)) webView.clearHistory()
            webView.stopLoading(); webView.destroy()
        }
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
