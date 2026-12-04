package com.shenlong.qwerty

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.os.SystemClock
import android.text.InputType
import android.text.TextUtils
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import kotlin.math.abs

/**
 * Servicio del teclado (InputMethodService). Funciona 100 % sin conexión.
 */
class ShenlongIME : InputMethodService(), KeyboardView.Listener {

    private lateinit var prefs: Prefs
    private lateinit var sound: SoundEngine
    private var clipManager: ClipboardManager? = null

    private lateinit var root: FrameLayout
    private lateinit var bg: BackgroundView
    private lateinit var slot: FrameLayout
    private lateinit var toolbarScroll: HorizontalScrollView
    private lateinit var toolbar: LinearLayout
    private lateinit var stripScroll: HorizontalScrollView
    private lateinit var strip: LinearLayout
    private lateinit var candScroll: HorizontalScrollView
    private lateinit var candBar: LinearLayout
    private lateinit var kbArea: FrameLayout
    private lateinit var kv: KeyboardView
    private lateinit var panelHost: FrameLayout
    private lateinit var sideBtn: TextView
    private var viewReady = false

    private var numBtn: TextView? = null
    private var soundBtn: TextView? = null
    private var vibBtn: TextView? = null
    private var oneBtn: TextView? = null

    private var theme: Theme = Themes.ALL[0]

    private val hangul = HangulComposer()
    private val kana = KanaEngine()
    private val pinyin = PinyinEngine()

    private var noComposition = false
    private var lastSpaceTime = 0L
    private var stripOpen = false
    private var candVisible = false
    private var panelOpen = false

    private class StripSpec(
        val labels: () -> List<String>,
        val selected: () -> Int,
        val extras: List<Pair<String, () -> Unit>>,
        val onPick: (Int) -> Unit,
        val onLong: ((Int) -> Unit)? = null
    )

    private var stripSpec: StripSpec? = null

    private val clipListener = ClipboardManager.OnPrimaryClipChangedListener {
        try {
            val cm = clipManager ?: return@OnPrimaryClipChangedListener
            val clip = cm.primaryClip ?: return@OnPrimaryClipChangedListener
            if (clip.itemCount == 0) return@OnPrimaryClipChangedListener
            val sensitive = try {
                clip.description.extras?.getBoolean("android.content.extra.IS_SENSITIVE", false) ?: false
            } catch (e: Exception) {
                false
            }
            if (sensitive || noComposition) return@OnPrimaryClipChangedListener
            val t = clip.getItemAt(0).coerceToText(this).toString()
            if (t.isNotEmpty() && t.length < 3000) {
                val list = prefs.clipboard.toMutableList()
                list.remove(t)
                list.add(0, t)
                prefs.clipboard = list.take(20)
            }
        } catch (e: Exception) {
        }
    }

    // ================================================================== ciclo de vida

    override fun onCreate() {
        super.onCreate()
        prefs = Prefs(this)
        sound = SoundEngine(this, prefs)
        try {
            clipManager = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipManager?.addPrimaryClipChangedListener(clipListener)
        } catch (e: Exception) {
        }
    }

    override fun onDestroy() {
        try {
            clipManager?.removePrimaryClipChangedListener(clipListener)
        } catch (e: Exception) {
        }
        sound.release()
        if (viewReady) bg.release()
        super.onDestroy()
    }

    override fun onEvaluateFullscreenMode(): Boolean = false

    override fun onCreateCandidatesView(): View? = null

    override fun onCreateInputView(): View {
        val dm = resources.displayMetrics
        val rootFrame = StackFrame(this)
        root = rootFrame
        bg = BackgroundView(this)
        root.addView(bg, FrameLayout.LayoutParams(-1, -1))

        val column = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(column, FrameLayout.LayoutParams(-1, -2))
        rootFrame.main = column

        // ---- ranura superior: barra de iconos / tira de opciones / candidatos
        slot = FrameLayout(this)
        column.addView(slot, LinearLayout.LayoutParams(-1, dp(46)))

        toolbarScroll = hscroll()
        toolbar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(4), dp(3), dp(4), dp(3))
        }
        toolbarScroll.addView(toolbar, ViewGroup.LayoutParams(-2, -1))
        slot.addView(toolbarScroll, FrameLayout.LayoutParams(-1, -1))

        stripScroll = hscroll()
        strip = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(4), dp(3), dp(4), dp(3))
        }
        stripScroll.addView(strip, ViewGroup.LayoutParams(-2, -1))
        slot.addView(stripScroll, FrameLayout.LayoutParams(-1, -1))
        stripScroll.visibility = View.GONE

        candScroll = hscroll()
        candBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(4), dp(3), dp(4), dp(3))
        }
        candScroll.addView(candBar, ViewGroup.LayoutParams(-2, -1))
        slot.addView(candScroll, FrameLayout.LayoutParams(-1, -1))
        candScroll.visibility = View.GONE

        // ---- zona del teclado + paneles
        val content = StackFrame(this)
        column.addView(content, LinearLayout.LayoutParams(-1, -2))

        val kbFrame = StackFrame(this)
        kbArea = kbFrame
        content.addView(kbArea, FrameLayout.LayoutParams(-1, -2))
        content.main = kbFrame
        kv = KeyboardView(this, prefs)
        kv.listener = this
        kv.feedback = { note -> sound.keyFeedback(note) }
        kbArea.addView(kv, FrameLayout.LayoutParams(-1, -2, Gravity.LEFT))
        kbFrame.main = kv
        sideBtn = TextView(this).apply {
            text = "⇄"
            textSize = 20f
            gravity = Gravity.CENTER
            visibility = View.GONE
            setOnClickListener {
                prefs.oneHand = 0
                applyOneHand(); refreshToolbarIcons()
            }
        }
        kbArea.addView(sideBtn, FrameLayout.LayoutParams(dp(44), -1, Gravity.RIGHT))

        panelHost = FrameLayout(this)
        panelHost.visibility = View.GONE
        content.addView(panelHost, FrameLayout.LayoutParams(-1, -1))

        buildToolbar()
        viewReady = true
        reloadAll()
        return root
    }

    private fun hscroll(): HorizontalScrollView = HorizontalScrollView(this).apply {
        isHorizontalScrollBarEnabled = false
        overScrollMode = View.OVER_SCROLL_NEVER
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density + 0.5f).toInt()

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        if (!viewReady) return
        resetEngines()
        val type = info?.inputType ?: 0
        val cls = type and InputType.TYPE_MASK_CLASS
        val variation = type and InputType.TYPE_MASK_VARIATION
        noComposition = cls == InputType.TYPE_CLASS_TEXT && (
            variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS ||
                variation == InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS ||
                variation == InputType.TYPE_TEXT_VARIATION_URI
            )
        val numeric = cls == InputType.TYPE_CLASS_NUMBER || cls == InputType.TYPE_CLASS_PHONE ||
            cls == InputType.TYPE_CLASS_DATETIME
        reloadAll()
        kv.setMode(if (numeric) 1 else 0)
        kv.setShift(0)
        closePanel()
        closeStrip()
        updateCandidates()
        updateAutoCap()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        flushComposing()
        if (viewReady) kv.dismissAll()
        super.onFinishInputView(finishingInput)
    }

    override fun onWindowShown() {
        super.onWindowShown()
        if (viewReady) bg.resume()
    }

    override fun onWindowHidden() {
        super.onWindowHidden()
        if (viewReady) {
            bg.pause(); kv.dismissAll()
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        if (viewReady) {
            applyOneHand(); kv.requestLayout()
        }
    }

    override fun onUpdateSelection(
        oldSelStart: Int, oldSelEnd: Int, newSelStart: Int, newSelEnd: Int,
        candidatesStart: Int, candidatesEnd: Int
    ) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
        if (!viewReady) return
        if (composingActive()) {
            if (candidatesEnd != -1 && (newSelStart != candidatesEnd || newSelEnd != candidatesEnd)) {
                resetEngines()
                currentInputConnection?.finishComposingText()
                updateCandidates()
            }
        } else updateAutoCap()
    }

    /** Relee todos los ajustes y los aplica a la interfaz. */
    private fun reloadAll() {
        if (!viewReady) return
        theme = Themes.ALL[prefs.colorTheme]
        bg.apply(prefs)
        kv.transparentPanel = bg.hasBackground
        kv.reload()
        sound.prepare(prefs.soundId)
        applyTheme()
        applyOneHand()
        refreshToolbarIcons()
        updateSlot()
    }

    // ================================================================== tema / barra

    private fun accentAt(i: Int): Int = if (theme.mode == 0) theme.accent else Themes.hue(i * 42f)

    private fun applyTheme() {
        root.setBackgroundColor(if (bg.hasBackground) Color.TRANSPARENT else theme.panel)
        for (i in 0 until toolbar.childCount) styleButton(toolbar.getChildAt(i) as TextView, i)
        sideBtn.setTextColor(theme.accent)
        stripSpec?.let { renderStrip() }
    }

    private fun roundedBg(fill: Int, stroke: Int, strokeW: Float = 1.5f): GradientDrawable =
        GradientDrawable().apply {
            cornerRadius = dp(10).toFloat()
            setColor(fill)
            setStroke((strokeW * resources.displayMetrics.density).toInt(), stroke)
        }

    private fun styleButton(tv: TextView, i: Int) {
        tv.background = roundedBg(KeyStyles.withAlpha(theme.fill, 0.85f), accentAt(i))
        tv.setTextColor(theme.text)
    }

    private fun toolButton(icon: String, desc: String, onClick: () -> Unit): TextView {
        val tv = TextView(this).apply {
            text = icon
            textSize = 19f
            gravity = Gravity.CENTER
            contentDescription = desc
            setOnClickListener {
                sound.keyFeedback(7)
                onClick()
            }
        }
        val lp = LinearLayout.LayoutParams(dp(44), dp(38))
        lp.setMargins(dp(3), 0, dp(3), 0)
        toolbar.addView(tv, lp)
        styleButton(tv, toolbar.childCount - 1)
        return tv
    }

    private fun buildToolbar() {
        toolbar.removeAllViews()
        toolButton("⚙️", "Ajustes") { openSettings(null) }
        numBtn = toolButton("🔢", "Fila de números") {
            prefs.showNumberRow = !prefs.showNumberRow
            kv.reload(); refreshToolbarIcons()
        }
        toolButton("🌐", "Idioma") { openLangStrip() }
        toolButton("🎨", "Colores") { openThemeStrip() }
        toolButton("⌨️", "Estilo de teclas") { openStyleStrip() }
        toolButton("🔤", "Fuente y tamaño de letra") { openFontStrip() }
        toolButton("🅰️", "Estilo del texto que escribes") { openTextStyleStrip() }
        soundBtn = toolButton("🔊", "Sonido de teclas") {
            prefs.soundOn = !prefs.soundOn
            refreshToolbarIcons()
        }
        toolButton("🎵", "Elegir sonido") { openSoundStrip() }
        vibBtn = toolButton("📳", "Vibración") {
            prefs.vibrate = !prefs.vibrate
            refreshToolbarIcons()
        }
        toolButton("🖼️", "Fondo del teclado") { openSettings("bg") }
        toolButton("😀", "Emojis") { showEmojiPanel() }
        toolButton("📋", "Portapapeles") { showClipPanel() }
        oneBtn = toolButton("✋", "Modo una mano") {
            prefs.oneHand = (prefs.oneHand + 1) % 3
            applyOneHand(); refreshToolbarIcons()
        }
        toolButton("↕️", "Altura del teclado") { openHeightStrip() }
        toolButton("⌄", "Ocultar teclado") { requestHideSelf(0) }
    }

    private fun refreshToolbarIcons() {
        numBtn?.alpha = if (prefs.showNumberRow) 1f else 0.45f
        soundBtn?.text = if (prefs.soundOn) "🔊" else "🔇"
        vibBtn?.text = if (prefs.vibrate) "📳" else "📴"
        oneBtn?.text = when (prefs.oneHand) {
            1 -> "👈"; 2 -> "👉"; else -> "✋"
        }
    }

    private fun applyOneHand() {
        val sw = resources.displayMetrics.widthPixels
        val lp = kv.layoutParams as FrameLayout.LayoutParams
        val slp = sideBtn.layoutParams as FrameLayout.LayoutParams
        val land = sw > resources.displayMetrics.heightPixels
        val mode = if (land) 0 else prefs.oneHand
        when (mode) {
            1 -> {
                lp.width = (sw * 0.8f).toInt(); lp.gravity = Gravity.LEFT
                slp.gravity = Gravity.RIGHT; slp.width = sw - lp.width
                sideBtn.visibility = View.VISIBLE
            }
            2 -> {
                lp.width = (sw * 0.8f).toInt(); lp.gravity = Gravity.RIGHT
                slp.gravity = Gravity.LEFT; slp.width = sw - lp.width
                sideBtn.visibility = View.VISIBLE
            }
            else -> {
                lp.width = ViewGroup.LayoutParams.MATCH_PARENT; lp.gravity = Gravity.LEFT
                sideBtn.visibility = View.GONE
            }
        }
        kv.layoutParams = lp
        sideBtn.layoutParams = slp
    }

    private fun openSettings(focus: String?) {
        val i = Intent(this, SettingsActivity::class.java)
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (focus != null) i.putExtra("focus", focus)
        try {
            startActivity(i)
        } catch (e: Exception) {
        }
        requestHideSelf(0)
    }

    // ================================================================== ranura: barra / tira / candidatos

    private fun updateSlot() {
        val showCand = candVisible
        val showStrip = stripOpen && !showCand
        val showTools = !showCand && !showStrip && prefs.showToolbar
        toolbarScroll.visibility = if (showTools) View.VISIBLE else View.GONE
        stripScroll.visibility = if (showStrip) View.VISIBLE else View.GONE
        candScroll.visibility = if (showCand) View.VISIBLE else View.GONE
        slot.visibility = if (showCand || showStrip || showTools) View.VISIBLE else View.GONE
    }

    private fun makeChip(text: String, selected: Boolean, onClick: () -> Unit): TextView {
        val idx = strip.childCount
        val tv = TextView(this).apply {
            this.text = text
            textSize = 15f
            gravity = Gravity.CENTER
            setPadding(dp(12), 0, dp(12), 0)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            if (selected) {
                background = roundedBg(accentAt(idx), accentAt(idx))
                setTextColor(Color.BLACK)
            } else {
                background = roundedBg(KeyStyles.withAlpha(theme.fill, 0.9f), accentAt(idx))
                setTextColor(theme.text)
            }
            setOnClickListener { onClick() }
        }
        val lp = LinearLayout.LayoutParams(-2, dp(38))
        lp.setMargins(dp(3), 0, dp(3), 0)
        strip.addView(tv, lp)
        return tv
    }

    private fun openStrip(spec: StripSpec) {
        closePanel()
        stripSpec = spec
        stripOpen = true
        renderStrip()
        updateSlot()
        val sel = spec.selected()
        stripScroll.post {
            val v = strip.getChildAt(spec.extras.size + 1 + sel.coerceAtLeast(0))
            if (v != null) stripScroll.scrollTo(maxOf(0, v.left - dp(60)), 0)
        }
    }

    private fun renderStrip() {
        val spec = stripSpec ?: return
        val sx = stripScroll.scrollX
        strip.removeAllViews()
        makeChip("◀", false) { closeStrip() }
        for ((t, a) in spec.extras) makeChip(t, false) { a(); renderStrip() }
        val sel = spec.selected()
        val ol = spec.onLong
        spec.labels().forEachIndexed { i, s ->
            val c = makeChip(s, i == sel) { spec.onPick(i); renderStrip() }
            if (ol != null) c.setOnLongClickListener { ol(i); renderStrip(); true }
        }
        stripScroll.post { stripScroll.scrollTo(sx, 0) }
    }

    private fun closeStrip() {
        stripOpen = false
        stripSpec = null
        if (viewReady) updateSlot()
    }

    private fun openLangStrip() {
        openStrip(
            StripSpec(
                labels = {
                    val favs = prefs.favLangs
                    Languages.ALL.map { (if (favs.contains(it.code)) "★ " else "") + it.flag + " " + it.name }
                },
                selected = { Languages.ALL.indexOfFirst { it.code == prefs.currentLang } },
                extras = emptyList(),
                onPick = { i -> setLanguage(Languages.ALL[i].code) },
                onLong = { i ->
                    // mantener pulsado = agregar/quitar de favoritos (los que cicla el globo)
                    val code = Languages.ALL[i].code
                    val favs = prefs.favLangs.toMutableList()
                    if (favs.contains(code)) {
                        if (favs.size > 1) favs.remove(code)
                    } else favs.add(code)
                    prefs.favLangs = favs
                }
            )
        )
    }

    private fun openThemeStrip() {
        openStrip(
            StripSpec(
                labels = { Themes.ALL.map { it.name } },
                selected = { prefs.colorTheme },
                extras = emptyList(),
                onPick = { i ->
                    prefs.colorTheme = i
                    reloadAll()
                }
            )
        )
    }

    private fun openStyleStrip() {
        openStrip(
            StripSpec(
                labels = { KeyStyles.NAMES.mapIndexed { i, n -> "${i + 1}. $n" } },
                selected = { prefs.keyStyle },
                extras = emptyList(),
                onPick = { i ->
                    prefs.keyStyle = i
                    kv.reload()
                }
            )
        )
    }

    private fun openFontStrip() {
        val fonts = Fonts.list(this)
        openStrip(
            StripSpec(
                labels = { fonts.map { it.name } },
                selected = { fonts.indexOfFirst { it.id == prefs.fontId } },
                extras = listOf(
                    "A−" to { prefs.fontScale = (prefs.fontScale - 10).coerceAtLeast(60); kv.reload() },
                    "A+" to { prefs.fontScale = (prefs.fontScale + 10).coerceAtMost(160); kv.reload() }
                ),
                onPick = { i ->
                    prefs.fontId = fonts[i].id
                    kv.reload()
                }
            )
        )
    }

    /** Estilo del texto que se envía a las apps (negrita, cursiva, Courier…). */
    private fun openTextStyleStrip() {
        openStrip(
            StripSpec(
                labels = { TextStyles.labels() },
                selected = { prefs.textStyle },
                extras = emptyList(),
                onPick = { i -> prefs.textStyle = i }
            )
        )
    }

    private fun openSoundStrip() {
        openStrip(
            StripSpec(
                labels = { Synth.SOUNDS.mapIndexed { i, s -> "${i + 1}. ${s.name}" } },
                selected = { prefs.soundId },
                extras = listOf(
                    "🔉 −" to { prefs.volume = (prefs.volume - 10).coerceAtLeast(0); sound.playNote(7) },
                    "🔊 +" to { prefs.volume = (prefs.volume + 10).coerceAtMost(100); sound.playNote(7) }
                ),
                onPick = { i ->
                    prefs.soundId = i
                    prefs.soundOn = true
                    refreshToolbarIcons()
                    sound.prepare(i, 7)
                }
            )
        )
    }

    private fun openHeightStrip() {
        val values = listOf(70, 80, 90, 100, 110, 120, 130, 140, 150)
        openStrip(
            StripSpec(
                labels = { values.map { "↕ $it %" } },
                selected = { values.indexOfFirst { it >= prefs.heightScale }.let { if (it < 0) values.size - 1 else it } },
                extras = emptyList(),
                onPick = { i ->
                    prefs.heightScale = values[i]
                    kv.reload()
                }
            )
        )
    }

    // ================================================================== paneles (emojis, portapapeles)

    private fun showPanel(build: (FrameLayout) -> Unit) {
        closeStrip()
        panelHost.removeAllViews()
        panelHost.setBackgroundColor(if (bg.hasBackground) Color.argb(200, 0, 0, 0) else theme.panel)
        build(panelHost)
        kbArea.visibility = View.INVISIBLE
        panelHost.visibility = View.VISIBLE
        panelOpen = true
    }

    private fun closePanel() {
        if (!viewReady) return
        panelHost.visibility = View.GONE
        panelHost.removeAllViews()
        kbArea.visibility = View.VISIBLE
        panelOpen = false
    }

    private fun panelButton(text: String, onClick: () -> Unit): TextView {
        val tv = TextView(this).apply {
            this.text = text
            textSize = 16f
            gravity = Gravity.CENTER
            setTextColor(theme.text)
            setPadding(dp(12), 0, dp(12), 0)
            background = roundedBg(KeyStyles.withAlpha(theme.special, 0.95f), theme.accent)
            setOnClickListener { sound.keyFeedback(7); onClick() }
        }
        return tv
    }

    private fun showEmojiPanel() {
        showPanel { host ->
            val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            host.addView(col, FrameLayout.LayoutParams(-1, -1))

            val head = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(4), dp(3), dp(4), dp(3))
            }
            col.addView(head, LinearLayout.LayoutParams(-1, dp(44)))
            head.addView(panelButton("ABC") { closePanel() }, LinearLayout.LayoutParams(-2, dp(38)))

            val tabsScroll = hscroll()
            val tabs = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            tabsScroll.addView(tabs, ViewGroup.LayoutParams(-2, -1))
            val tlp = LinearLayout.LayoutParams(0, -1, 1f)
            tlp.setMargins(dp(6), 0, dp(6), 0)
            head.addView(tabsScroll, tlp)
            head.addView(panelButton("⌫") { onDelete() }, LinearLayout.LayoutParams(-2, dp(38)))

            val scroll = ScrollView(this)
            col.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

            val grid = GridLayout(this)
            val cell = dp(46)
            val cols = (resources.displayMetrics.widthPixels / cell).coerceIn(5, 16)
            grid.columnCount = cols
            scroll.addView(grid, ViewGroup.LayoutParams(-1, -2))

            fun fill(cat: Int) {
                grid.removeAllViews()
                for (e in EmojiData.items(cat)) {
                    val tv = TextView(this).apply {
                        text = e
                        textSize = 26f
                        gravity = Gravity.CENTER
                        setOnClickListener {
                            sound.keyFeedback(4)
                            commitEmoji(e)
                        }
                    }
                    grid.addView(tv, GridLayout.LayoutParams().apply {
                        width = resources.displayMetrics.widthPixels / cols
                        height = cell
                    })
                }
                scroll.scrollTo(0, 0)
            }
            EmojiData.CATEGORIES.forEachIndexed { i, (icon, _) ->
                val tv = TextView(this).apply {
                    text = icon
                    textSize = 22f
                    gravity = Gravity.CENTER
                    setPadding(dp(10), 0, dp(10), 0)
                    setOnClickListener { fill(i) }
                }
                tabs.addView(tv, LinearLayout.LayoutParams(-2, -1))
            }
            fill(0)
        }
    }

    private fun commitEmoji(e: String) {
        flushComposing()
        currentInputConnection?.commitText(e, 1)
    }

    private fun showClipPanel() {
        showPanel { host ->
            val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            host.addView(col, FrameLayout.LayoutParams(-1, -1))
            val head = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(4), dp(3), dp(4), dp(3))
            }
            col.addView(head, LinearLayout.LayoutParams(-1, dp(44)))
            head.addView(panelButton("ABC") { closePanel() }, LinearLayout.LayoutParams(-2, dp(38)))
            val title = TextView(this).apply {
                text = "📋 Portapapeles"
                textSize = 16f
                gravity = Gravity.CENTER
                setTextColor(theme.text)
            }
            head.addView(title, LinearLayout.LayoutParams(0, -1, 1f))
            val scroll = ScrollView(this)
            col.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
            val list = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(8), dp(4), dp(8), dp(8))
            }
            scroll.addView(list, ViewGroup.LayoutParams(-1, -2))

            fun fill() {
                list.removeAllViews()
                val items = prefs.clipboard
                if (items.isEmpty()) {
                    list.addView(TextView(this).apply {
                        text = "Aún no hay nada copiado.\nCopia un texto y aparecerá aquí."
                        setTextColor(theme.text)
                        gravity = Gravity.CENTER
                        setPadding(0, dp(24), 0, 0)
                    })
                }
                for (t in items) {
                    val tv = TextView(this).apply {
                        text = t
                        textSize = 15f
                        maxLines = 3
                        ellipsize = TextUtils.TruncateAt.END
                        setTextColor(theme.text)
                        setPadding(dp(12), dp(8), dp(12), dp(8))
                        background = roundedBg(KeyStyles.withAlpha(theme.fill, 0.9f), theme.accent)
                        setOnClickListener {
                            sound.keyFeedback(4)
                            flushComposing()
                            currentInputConnection?.commitText(t, 1)
                        }
                        setOnLongClickListener {
                            val l = prefs.clipboard.toMutableList(); l.remove(t); prefs.clipboard = l
                            fill(); true
                        }
                    }
                    val lp = LinearLayout.LayoutParams(-1, -2)
                    lp.setMargins(0, dp(3), 0, dp(3))
                    list.addView(tv, lp)
                }
            }
            head.addView(panelButton("🗑") { prefs.clipboard = emptyList(); fill() }, LinearLayout.LayoutParams(-2, dp(38)))
            fill()
        }
    }

    // ================================================================== idiomas

    private fun setLanguage(code: String) {
        flushComposing()
        prefs.currentLang = code
        kv.setMode(0)
        kv.setShift(0)
        kv.reload()
        updateCandidates()
        updateAutoCap()
    }

    private fun nextLanguage() {
        val favs = prefs.favLangs.ifEmpty { listOf(Languages.DEFAULT) }
        val i = favs.indexOf(prefs.currentLang)
        setLanguage(favs[(i + 1) % favs.size])
    }

    override fun onLang(long: Boolean) {
        if (long) openLangStrip() else nextLanguage()
    }

    // ================================================================== escritura

    private fun engine(): Engine =
        if (noComposition) Engine.NONE else Languages.get(prefs.currentLang).engine

    private fun composingActive() = hangul.isActive() || kana.isActive() || pinyin.isActive()

    private fun resetEngines() {
        hangul.reset(); kana.reset(); pinyin.reset()
    }

    /** Confirma como texto normal lo que se esté componiendo. */
    private fun flushComposing() {
        val ic = currentInputConnection
        if (ic != null) {
            when {
                kana.isActive() -> ic.commitText(kana.hiragana(), 1)
                pinyin.isActive() -> ic.commitText(pinyin.composing(), 1)
                hangul.isActive() -> ic.finishComposingText()
            }
        }
        resetEngines()
        if (viewReady) updateCandidates()
    }

    private fun mapPunct(t: String): String {
        if (noComposition) return t
        return when (prefs.currentLang) {
            "zh" -> when (t) {
                "," -> "，"; "." -> "。"; "?" -> "？"; "!" -> "！"; ":" -> "："; ";" -> "；"; else -> t
            }
            "ja" -> when (t) {
                "," -> "、"; "." -> "。"; "?" -> "？"; "!" -> "！"; else -> t
            }
            else -> t
        }
    }

    private fun commitPlain(text: String) {
        // estilo del texto escrito (negrita, cursiva, Courier…): solo en idiomas sin motor CJK
        val out = if (engine() == Engine.NONE) TextStyles.apply(prefs.textStyle, text) else text
        currentInputConnection?.commitText(out, 1)
        lastSpaceTime = 0
        updateAutoCap()
    }

    override fun onChar(text: String) {
        val ic = currentInputConnection ?: return
        val ch: Char? = if (text.length == 1) text[0] else null
        when (engine()) {
            Engine.HANGUL -> {
                if (ch != null && (HangulComposer.CHO.indexOf(ch) >= 0 || HangulComposer.JUNG.indexOf(ch) >= 0)) {
                    ic.beginBatchEdit()
                    val out = hangul.input(ch)
                    if (out.isNotEmpty()) ic.commitText(out, 1)
                    ic.setComposingText(hangul.composing(), 1)
                    ic.endBatchEdit()
                } else {
                    flushComposing(); commitPlain(text)
                }
            }
            Engine.KANA -> {
                if (ch != null && ch in 'a'..'z') {
                    ic.beginBatchEdit()
                    kana.feed(ch)
                    ic.setComposingText(kana.composing(), 1)
                    ic.endBatchEdit()
                    updateCandidates()
                } else {
                    flushComposing(); commitPlain(mapPunct(text))
                }
            }
            Engine.PINYIN -> {
                if (ch != null && ch in 'a'..'z') {
                    ic.beginBatchEdit()
                    pinyin.feed(ch)
                    ic.setComposingText(pinyin.composing(), 1)
                    ic.endBatchEdit()
                    updateCandidates()
                } else if (ch != null && ch in '1'..'9' && pinyin.isActive()) {
                    val cs = pinyin.candidates()
                    val i = ch - '1'
                    if (i < cs.size) pickPinyin(cs[i])
                } else {
                    if (pinyin.isActive()) {
                        val cs = pinyin.candidates()
                        if (cs.isNotEmpty()) pickPinyin(cs[0]) else flushComposing()
                        flushComposing()
                    }
                    commitPlain(mapPunct(text))
                }
            }
            Engine.NONE -> commitPlain(text)
        }
    }

    private fun pickKana(text: String) {
        val ic = currentInputConnection ?: return
        ic.commitText(text, 1)
        kana.reset()
        updateCandidates()
        updateAutoCap()
    }

    private fun pickPinyin(c: PinyinEngine.Cand) {
        val ic = currentInputConnection ?: return
        ic.commitText(c.text, 1)
        pinyin.consume(c.consume)
        if (pinyin.isActive()) ic.setComposingText(pinyin.composing(), 1)
        updateCandidates()
    }

    override fun onDelete() {
        val ic = currentInputConnection ?: return
        lastSpaceTime = 0
        when {
            hangul.isActive() -> {
                hangul.backspace()
                val c = hangul.composing()
                if (c.isEmpty()) ic.commitText("", 1) else ic.setComposingText(c, 1)
            }
            kana.isActive() -> {
                kana.backspace()
                val c = kana.composing()
                if (c.isEmpty()) ic.commitText("", 1) else ic.setComposingText(c, 1)
                updateCandidates()
            }
            pinyin.isActive() -> {
                pinyin.backspace()
                val c = pinyin.composing()
                if (c.isEmpty()) ic.commitText("", 1) else ic.setComposingText(c, 1)
                updateCandidates()
            }
            else -> {
                val sel = ic.getSelectedText(0)
                if (!sel.isNullOrEmpty()) {
                    ic.commitText("", 1)
                } else {
                    val before = ic.getTextBeforeCursor(4, 0)
                    if (before.isNullOrEmpty()) {
                        sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
                    } else {
                        // borra la letra completa: par sustituto (letras con estilo) y su acento combinante
                        val last = before.length - 1
                        val hasMark = last >= 1 && before[last].code in 0x0300..0x036F
                        val bi = if (hasMark) last - 1 else last
                        val pair = bi >= 1 && Character.isLowSurrogate(before[bi]) &&
                            Character.isHighSurrogate(before[bi - 1])
                        val n = (if (hasMark) 1 else 0) + (if (pair) 2 else 1)
                        ic.deleteSurroundingText(n, 0)
                    }
                }
                updateAutoCap()
            }
        }
    }

    override fun onSpace() {
        val ic = currentInputConnection ?: return
        when {
            kana.isActive() -> {
                val c = kana.candidates()
                pickKana(if (c.size > 3) c[1] else c[0])
                lastSpaceTime = 0
                return
            }
            pinyin.isActive() -> {
                val cs = pinyin.candidates()
                if (cs.isNotEmpty()) pickPinyin(cs[0]) else {
                    ic.commitText(pinyin.composing(), 1); pinyin.reset(); updateCandidates()
                }
                lastSpaceTime = 0
                return
            }
            hangul.isActive() -> {
                ic.finishComposingText(); hangul.reset()
            }
        }
        val now = SystemClock.uptimeMillis()
        if (prefs.doubleSpacePeriod && engine() == Engine.NONE && now - lastSpaceTime < 500) {
            val before = ic.getTextBeforeCursor(2, 0)
            if (before != null && before.length == 2 && before[1] == ' ' &&
                !before[0].isWhitespace() && before[0] !in ".!?¿¡,;:"
            ) {
                ic.deleteSurroundingText(1, 0)
                ic.commitText(". ", 1)
                lastSpaceTime = 0
                updateAutoCap()
                return
            }
        }
        ic.commitText(" ", 1)
        lastSpaceTime = now
        updateAutoCap()
    }

    override fun onEnter() {
        val ic = currentInputConnection ?: return
        if (kana.isActive()) {
            pickKana(kana.hiragana()); return
        }
        if (pinyin.isActive()) {
            ic.commitText(pinyin.composing(), 1); pinyin.reset(); updateCandidates(); return
        }
        if (hangul.isActive()) {
            ic.finishComposingText(); hangul.reset()
        }
        lastSpaceTime = 0
        if (!sendDefaultEditorAction(true)) sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER)
        updateAutoCap()
    }

    // ================================================================== candidatos

    private fun updateCandidates() {
        if (!viewReady) return
        candBar.removeAllViews()
        val items = ArrayList<Pair<String, () -> Unit>>()
        when {
            kana.isActive() -> for (c in kana.candidates()) items.add(c to { pickKana(c) })
            pinyin.isActive() -> pinyin.candidates().forEachIndexed { i, c ->
                items.add((if (i < 9) "${i + 1} " else "") + c.text to { pickPinyin(c) })
            }
        }
        candVisible = items.isNotEmpty()
        if (candVisible) {
            stripOpen = false
            items.forEachIndexed { i, (label, action) ->
                val tv = TextView(this).apply {
                    text = label
                    textSize = 20f
                    gravity = Gravity.CENTER
                    setPadding(dp(14), 0, dp(14), 0)
                    setTextColor(if (i == 0) Color.BLACK else theme.text)
                    background = roundedBg(
                        if (i == 0) theme.accent else KeyStyles.withAlpha(theme.fill, 0.9f),
                        accentAt(i)
                    )
                    setOnClickListener { sound.keyFeedback(5); action() }
                }
                val lp = LinearLayout.LayoutParams(-2, dp(38))
                lp.setMargins(dp(3), 0, dp(3), 0)
                candBar.addView(tv, lp)
            }
            candScroll.scrollTo(0, 0)
        }
        updateSlot()
    }

    // ================================================================== mayúsculas automáticas

    private fun updateAutoCap() {
        if (!viewReady) return
        val ei = currentInputEditorInfo ?: return
        val lang = Languages.get(prefs.currentLang)
        if (!prefs.autoCap || ei.inputType == 0 || noComposition || !lang.cased || lang.engine != Engine.NONE) return
        if (kv.getMode() != 0 || kv.getShift() == 2) return
        val caps = currentInputConnection?.getCursorCapsMode(ei.inputType) ?: 0
        kv.setShift(if (caps != 0) 1 else 0)
    }
}
