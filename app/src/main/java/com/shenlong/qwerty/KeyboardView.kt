package com.shenlong.qwerty

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.SparseArray
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.PopupWindow
import java.util.Locale
import kotlin.math.abs

/**
 * Teclado dibujado a mano: 20 estilos de tecla, temas neón/multicolor, multitoque,
 * pulsación larga para acentos, repetición al borrar y deslizar la barra espaciadora para cambiar de idioma.
 */
class KeyboardView(ctx: Context, private val prefs: Prefs) : View(ctx) {

    interface Listener {
        fun onChar(text: String)
        fun onDelete()
        fun onEnter()
        fun onSpace()
        /** long = true cuando se mantiene pulsado el globo (abrir lista de idiomas). */
        fun onLang(long: Boolean)
    }

    var listener: Listener? = null
    /** Se llama al presionar cada tecla con el número de nota (0..27) para el sonido. */
    var feedback: ((Int) -> Unit)? = null
    /** true cuando hay un fondo de imagen/video detrás (no se pinta el color del panel). */
    var transparentPanel = false

    class Key(val type: Int, val label: String, val weight: Float, val note: Int = 0, val alts: String = "") {
        val cell = RectF()
        val rect = RectF()
    }

    companion object {
        const val T_CHAR = 0
        const val T_SHIFT = 1
        const val T_DEL = 2
        const val T_ENTER = 3
        const val T_SPACE = 4
        const val T_MODE = 5
        const val T_PAGE = 6
        const val T_LANG = 7
        const val T_NONE = 8

        private val DIGIT_ALTS = mapOf(
            "1" to "!¹", "2" to "@²", "3" to "#³", "4" to "$", "5" to "%", "6" to "^", "7" to "&", "8" to "*",
            "9" to "(", "0" to ")º"
        )
        // Alternos al mantener pulsado en las pantallas de símbolos
        private val SYM_ALTS = mapOf(
            "?" to "¿‽⁇", "!" to "¡‼⁉", "." to ",…·•", "," to ";:", "-" to "–—_·", "_" to "-–—",
            "\"" to "“”„«»'", "'" to "‘’‚‹›\"", ":" to ";…", ";" to ":", "/" to "\\÷", "\\" to "/",
            "(" to "[{<", ")" to "]}>", "[" to "({<", "]" to ")}>", "{" to "([<", "}" to ")]>",
            "<" to "«‹≤", ">" to "»›≥", "=" to "≠≈±", "+" to "±×", "*" to "★†‡", "#" to "№", "%" to "‰",
            "&" to "§", "@" to "©®™", "~" to "≈", "^" to "ˆ", "|" to "¦", "$" to "€£¥¢₱", "€" to "$£¥",
            "£" to "$€¥", "¥" to "$€£", "¢" to "$€", "°" to "′″", "×" to "·✕", "÷" to "/∕", "…" to "...",
            "•" to "·●○", "©" to "®™", "®" to "©™", "√" to "∛∜", "π" to "∞∑Ω"
        )
    }

    private var lang: Lang = Languages.ALL[0]
    private var theme: Theme = Themes.ALL[0]
    private var mode = 0          // 0 letras, 1 símbolos 1, 2 símbolos 2
    private var shift = 0         // 0 off, 1 una vez, 2 bloqueo
    private var rows: List<List<Key>> = emptyList()
    private var maxUnits = 10f
    private var rowH = 0f
    private var lastShiftTap = 0L
    private var hueOffset = 0f
    private val d = ctx.resources.displayMetrics.density
    private val padX = 3f * d
    private val padY = 4f * d
    private val gapX = 2.6f * d
    private val gapY = 3.2f * d

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val bgPaint = Paint()
    private val path = Path()
    private val uiHandler = Handler(Looper.getMainLooper())

    private class Ptr(var key: Key?, val startKey: Key?, val downX: Float) {
        var altShown = false
        var altIdx = 0
        var alts = ""
        var handled = false
        var swipeDx = 0f
        var lp: Runnable? = null
        var rep: Runnable? = null
    }

    private val ptrs = SparseArray<Ptr>()
    private val pressed = HashSet<Key>()

    // ventanas emergentes
    private var previewWin: PopupWindow? = null
    private var previewBubble: Bubble? = null

    init {
        KeyStyles.d = d
        reload()
    }

    // ------------------------------------------------------------------ API

    fun reload() {
        lang = Languages.get(prefs.currentLang)
        theme = Themes.ALL[prefs.colorTheme]
        textPaint.typeface = Fonts.get(context, prefs.fontId)
        KeyStyles.d = d
        buildRows()
        requestLayout()
        layoutKeys()
        invalidate()
        updateAnim()
    }

    fun setMode(m: Int) {
        if (mode == m) return
        mode = m
        buildRows(); layoutKeys(); invalidate()
    }

    fun getMode(): Int = mode

    fun setShift(state: Int) {
        if (shift == state) return
        shift = state
        buildRows(); layoutKeys(); invalidate()
    }

    fun getShift(): Int = shift

    fun currentTheme(): Theme = theme

    /** Cierra ventanas emergentes y cancela pulsaciones activas. */
    fun dismissAll() {
        for (i in 0 until ptrs.size()) cancelCallbacks(ptrs.valueAt(i))
        ptrs.clear()
        pressed.clear()
        hidePreview()
        hideAlt()
        invalidate()
    }

    // ------------------------------------------------------------------ layout

    private fun up(s: String): String {
        val loc = if (lang.code == "tr") Locale("tr") else Locale.ROOT
        val u = s.uppercase(loc)
        return if (u.length == s.length) u else s
    }

    private fun altsFor(base: String): String {
        if (mode != 0) return ""
        var a = lang.alts[base] ?: ""
        if (a.isNotEmpty() && lang.cased && shift != 0) a = a.map { up(it.toString()) }.joinToString("")
        return a
    }

    private fun buildRows() {
        val out = ArrayList<List<Key>>()
        var note = 0
        fun nn(): Int = (note++) % Synth.NOTES

        if (prefs.showNumberRow) {
            out.add("1234567890".map { c -> Key(T_CHAR, c.toString(), 1f, nn(), DIGIT_ALTS[c.toString()] ?: "") })
        }

        if (mode == 0) {
            val useShiftRows = shift != 0 && lang.shiftRows != null
            val src = if (useShiftRows) lang.shiftRows!! else lang.rows
            fun letter(c: Char): Key {
                val base = c.toString()
                val label = if (lang.cased && shift != 0 && !useShiftRows) up(base) else base
                return Key(T_CHAR, label, 1f, nn(), altsFor(base))
            }
            out.add(src[0].map { letter(it) })
            out.add(src[1].map { letter(it) })
            val hasShift = lang.cased || lang.shiftRows != null
            val maxLetters = maxOf(src[0].length, src[1].length)
            val sw = if (src[2].length >= 9 || maxLetters >= 11) 1.1f else 1.5f
            val r3 = ArrayList<Key>()
            r3.add(if (hasShift) Key(T_SHIFT, "", sw, 0) else Key(T_NONE, "", sw))
            src[2].forEach { r3.add(letter(it)) }
            r3.add(Key(T_DEL, "", sw, 6))
            out.add(r3)
        } else {
            val p1 = if (prefs.showNumberRow)
                listOf("@#$%&-+()/", "*\"':;!?¿¡", "_=…%\\")
            else
                listOf("1234567890", "@#$%&-+()/", "*\"':;!?")
            val p2 = listOf("~`|•√π÷×©®", "£¢€¥^°{}[]", "_=…%\\<>")
            val page = if (mode == 1) p1 else p2
            fun sym(c: Char): Key {
                val k = c.toString()
                return Key(T_CHAR, k, 1f, nn(), DIGIT_ALTS[k] ?: SYM_ALTS[k] ?: "")
            }
            out.add(page[0].map { sym(it) })
            out.add(page[1].map { sym(it) })
            val r3 = ArrayList<Key>()
            r3.add(Key(T_PAGE, if (mode == 1) "=\\<" else "?123", 1.5f, 3))
            page[2].forEach { r3.add(sym(it)) }
            r3.add(Key(T_DEL, "", 1.5f, 6))
            out.add(r3)
        }

        out.add(
            listOf(
                Key(T_MODE, if (mode == 0) "?123" else "ABC", 1.4f, 3),
                Key(T_LANG, "", 1f, 8),
                Key(T_CHAR, ",", 1f, 9, if (mode == 0) (lang.alts[","] ?: "") else ""),
                Key(T_SPACE, lang.name, 4.2f, 13),
                Key(T_CHAR, ".", 1f, 10, if (mode == 0) (lang.alts["."] ?: "") else ""),
                Key(T_ENTER, "", 1.5f, 20)
            )
        )
        pressed.clear()
        val countChanged = rows.size != out.size
        rows = out
        var mu = 10f
        for (r in rows) mu = maxOf(mu, r.sumOf { it.weight.toDouble() }.toFloat())
        maxUnits = mu
        if (countChanged) requestLayout()
    }

    private fun layoutKeys() {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f || rows.isEmpty()) return
        val unit = (w - 2 * padX) / maxUnits
        rowH = (h - 2 * padY) / rows.size
        for ((ri, row) in rows.withIndex()) {
            val units = row.sumOf { it.weight.toDouble() }.toFloat()
            var x = padX + (maxUnits - units) * unit / 2f
            val y = padY + ri * rowH
            for (k in row) {
                val kw = k.weight * unit
                k.cell.set(x, y, x + kw, y + rowH)
                k.rect.set(x + gapX, y + gapY, x + kw - gapX, y + rowH - gapY)
                x += kw
            }
        }
    }

    override fun onMeasure(widthSpec: Int, heightSpec: Int) {
        val w = MeasureSpec.getSize(widthSpec)
        val dm = resources.displayMetrics
        val land = dm.widthPixels > dm.heightPixels
        var keyH = (if (land) 40f else 54f) * d * prefs.heightScale / 100f
        val maxH = dm.heightPixels * (if (land) 0.62f else 0.5f)
        val n = rows.size.coerceAtLeast(1)
        if (keyH * n + 2 * padY > maxH) keyH = (maxH - 2 * padY) / n
        setMeasuredDimension(w, (keyH * n + 2 * padY).toInt())
    }

    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) {
        super.onSizeChanged(w, h, ow, oh)
        layoutKeys()
    }

    // ------------------------------------------------------------------ animación

    private val animRunner = object : Runnable {
        override fun run() {
            hueOffset = (hueOffset + 4f) % 360f
            invalidate()
            uiHandler.postDelayed(this, 60)
        }
    }

    private fun needsAnim() = theme.mode == 2 || (theme.mode == 1 && prefs.animateNeon)

    private fun updateAnim() {
        uiHandler.removeCallbacks(animRunner)
        if (isAttachedToWindow && windowVisibility == VISIBLE && needsAnim()) uiHandler.postDelayed(animRunner, 60)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow(); updateAnim()
    }

    override fun onDetachedFromWindow() {
        uiHandler.removeCallbacks(animRunner)
        dismissAll()
        super.onDetachedFromWindow()
    }

    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        if (visibility == VISIBLE) updateAnim() else {
            uiHandler.removeCallbacks(animRunner); dismissAll()
        }
    }

    // ------------------------------------------------------------------ dibujo

    private fun accentFor(ri: Int, ci: Int): Int = when (theme.mode) {
        0 -> theme.accent
        1 -> Themes.hue(ci * 36f + ri * 50f + (if (prefs.animateNeon) hueOffset else 0f))
        else -> Themes.hue(ci * 28f + ri * 40f + hueOffset)
    }

    override fun onDraw(cv: Canvas) {
        if (!transparentPanel) {
            bgPaint.color = theme.panel
            cv.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)
        }
        val alpha = prefs.keyAlpha / 100f
        val fs = prefs.fontScale / 100f
        for ((ri, row) in rows.withIndex()) {
            for ((ci, k) in row.withIndex()) {
                if (k.type == T_NONE) continue
                val isPressed = pressed.contains(k)
                val special = k.type != T_CHAR && k.type != T_SPACE
                val fill = if (special) theme.special else theme.fill
                val accent = accentFor(ri, ci)
                val dy = KeyStyles.draw(cv, prefs.keyStyle, k.rect, isPressed, fill, accent, alpha)
                drawContent(cv, k, dy, fs, accent)
            }
        }
        drawAltOverlay(cv)
    }

    private fun drawContent(cv: Canvas, k: Key, dy: Float, fs: Float, accent: Int) {
        val cx = k.rect.centerX()
        val cy = k.rect.centerY() + dy
        val s = minOf(k.rect.height(), rowH) * 0.2f
        iconPaint.color = theme.text
        iconPaint.strokeWidth = 1.9f * d
        when (k.type) {
            T_SHIFT -> drawShift(cv, cx, cy, s)
            T_DEL -> drawDelete(cv, cx, cy, s)
            T_ENTER -> drawEnter(cv, cx, cy, s)
            T_LANG -> drawGlobe(cv, cx, cy, s)
            else -> {
                if (k.label.isEmpty()) return
                var size = rowH * 0.38f * fs
                if (k.type == T_SPACE) size = rowH * 0.27f
                else if (k.label.length > 1) size = rowH * 0.27f * fs
                textPaint.textSize = size
                var tw = textPaint.measureText(k.label)
                val maxW = k.rect.width() * 0.9f
                if (tw > maxW) {
                    textPaint.textSize = size * maxW / tw
                }
                textPaint.color = if (k.type == T_SPACE) KeyStyles.withAlpha(theme.text, 0.75f) else theme.text
                val fm = textPaint.fontMetrics
                cv.drawText(k.label, cx, cy - (fm.ascent + fm.descent) / 2f, textPaint)
            }
        }
    }

    private fun drawShift(cv: Canvas, cx: Float, cy0: Float, s: Float) {
        val cy = cy0 - s * 0.1f
        path.reset()
        path.moveTo(cx, cy - s)
        path.lineTo(cx + s, cy)
        path.lineTo(cx + s * 0.45f, cy)
        path.lineTo(cx + s * 0.45f, cy + s * 0.8f)
        path.lineTo(cx - s * 0.45f, cy + s * 0.8f)
        path.lineTo(cx - s * 0.45f, cy)
        path.lineTo(cx - s, cy)
        path.close()
        iconPaint.style = if (shift > 0) Paint.Style.FILL_AND_STROKE else Paint.Style.STROKE
        cv.drawPath(path, iconPaint)
        if (shift == 2) {
            iconPaint.style = Paint.Style.FILL
            cv.drawRect(cx - s * 0.45f, cy + s * 1.05f, cx + s * 0.45f, cy + s * 1.05f + 2f * d, iconPaint)
        }
        iconPaint.style = Paint.Style.STROKE
    }

    private fun drawDelete(cv: Canvas, cx: Float, cy: Float, s: Float) {
        iconPaint.style = Paint.Style.STROKE
        path.reset()
        path.moveTo(cx - s * 1.1f, cy)
        path.lineTo(cx - s * 0.5f, cy - s * 0.8f)
        path.lineTo(cx + s * 1.1f, cy - s * 0.8f)
        path.lineTo(cx + s * 1.1f, cy + s * 0.8f)
        path.lineTo(cx - s * 0.5f, cy + s * 0.8f)
        path.close()
        cv.drawPath(path, iconPaint)
        val x0 = cx + s * 0.3f
        val a = s * 0.3f
        cv.drawLine(x0 - a, cy - a, x0 + a, cy + a, iconPaint)
        cv.drawLine(x0 - a, cy + a, x0 + a, cy - a, iconPaint)
    }

    private fun drawEnter(cv: Canvas, cx: Float, cy: Float, s: Float) {
        iconPaint.style = Paint.Style.STROKE
        path.reset()
        path.moveTo(cx + s * 0.9f, cy - s * 0.75f)
        path.lineTo(cx + s * 0.9f, cy + s * 0.25f)
        path.lineTo(cx - s * 0.8f, cy + s * 0.25f)
        path.moveTo(cx - s * 0.3f, cy - s * 0.25f)
        path.lineTo(cx - s * 0.8f, cy + s * 0.25f)
        path.lineTo(cx - s * 0.3f, cy + s * 0.75f)
        cv.drawPath(path, iconPaint)
    }

    private fun drawGlobe(cv: Canvas, cx: Float, cy: Float, s: Float) {
        iconPaint.style = Paint.Style.STROKE
        iconPaint.strokeWidth = 1.6f * d
        cv.drawCircle(cx, cy, s, iconPaint)
        val r = RectF(cx - s * 0.45f, cy - s, cx + s * 0.45f, cy + s)
        cv.drawOval(r, iconPaint)
        cv.drawLine(cx - s, cy, cx + s, cy, iconPaint)
        cv.drawLine(cx, cy - s, cx, cy + s, iconPaint)
    }

    // ------------------------------------------------------------------ táctil

    private fun keyAt(x: Float, y: Float): Key? {
        if (rows.isEmpty() || rowH <= 0f) return null
        val ri = ((y - padY) / rowH).toInt().coerceIn(0, rows.size - 1)
        var best: Key? = null
        var bd = Float.MAX_VALUE
        for (k in rows[ri]) {
            if (k.type == T_NONE) continue
            val dx = when {
                x < k.cell.left -> k.cell.left - x
                x > k.cell.right -> x - k.cell.right
                else -> 0f
            }
            if (dx < bd) {
                bd = dx; best = k
            }
        }
        return best
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                val i = e.actionIndex
                onDown(e.getPointerId(i), e.getX(i), e.getY(i))
            }
            MotionEvent.ACTION_MOVE -> {
                for (i in 0 until e.pointerCount) onMove(e.getPointerId(i), e.getX(i), e.getY(i))
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> {
                val i = e.actionIndex
                onUp(e.getPointerId(i), e.getX(i), e.getY(i), false)
            }
            MotionEvent.ACTION_CANCEL -> dismissAll()
        }
        return true
    }

    private fun cancelCallbacks(p: Ptr) {
        p.lp?.let { uiHandler.removeCallbacks(it) }
        p.rep?.let { uiHandler.removeCallbacks(it) }
        p.lp = null; p.rep = null
    }

    private fun scheduleLongPress(id: Int, p: Ptr, k: Key) {
        if (k.type == T_LANG || (k.type == T_CHAR && k.alts.isNotEmpty())) {
            val r = Runnable { onLongPress(id) }
            p.lp = r
            uiHandler.postDelayed(r, prefs.longPressMs.toLong())
        }
    }

    private fun onDown(id: Int, x: Float, y: Float) {
        val k = keyAt(x, y) ?: return
        val p = Ptr(k, k, x)
        ptrs.put(id, p)
        pressed.add(k)
        feedback?.invoke(k.note)
        showPreview(k)
        if (k.type == T_DEL) {
            listener?.onDelete()
            val rep = object : Runnable {
                override fun run() {
                    listener?.onDelete()
                    uiHandler.postDelayed(this, 45)
                }
            }
            p.rep = rep
            uiHandler.postDelayed(rep, 420)
        } else {
            scheduleLongPress(id, p, k)
        }
        invalidate()
    }

    private fun onLongPress(id: Int) {
        val p = ptrs.get(id) ?: return
        val k = p.key ?: return
        if (k.type == T_LANG) {
            p.handled = true
            listener?.onLang(true)
            return
        }
        if (k.type == T_CHAR && k.alts.isNotEmpty()) {
            p.altShown = true
            p.alts = k.alts
            hidePreview()
            showAlt(k, p)
        }
    }

    private fun onMove(id: Int, x: Float, y: Float) {
        val p = ptrs.get(id) ?: return
        if (p.altShown) {
            val idx = altIndexAt(x, y, p.alts.length)
            if (idx != p.altIdx) {
                p.altIdx = idx
                altSelIdx = idx; invalidate()
            }
            return
        }
        if (p.startKey?.type == T_SPACE) {
            p.swipeDx = x - p.downX
            return
        }
        val nk = keyAt(x, y)
        if (nk !== p.key) {
            cancelCallbacks(p)
            p.key?.let { pressed.remove(it) }
            p.key = nk
            if (nk != null) {
                pressed.add(nk)
                showPreview(nk)
                if (nk.type != T_DEL) scheduleLongPress(id, p, nk)
            } else hidePreview()
            invalidate()
        }
    }

    private fun onUp(id: Int, x: Float, y: Float, cancel: Boolean) {
        val p = ptrs.get(id) ?: return
        ptrs.remove(id)
        cancelCallbacks(p)
        hidePreview()
        val k = p.key
        if (p.altShown) {
            val idx = if (cancel) -1 else altIndexAt(x, y, p.alts.length)
            hideAlt()
            if (!cancel && idx in p.alts.indices) {
                listener?.onChar(p.alts[idx].toString())
                afterChar()
            }
        } else if (!cancel && !p.handled && k != null) {
            val unit = (width - 2 * padX) / maxUnits
            if (p.startKey?.type == T_SPACE && abs(p.swipeDx) > unit * 2.5f) {
                listener?.onLang(false)
            } else {
                fire(k)
            }
        }
        k?.let { pressed.remove(it) }
        p.startKey?.let { pressed.remove(it) }
        invalidate()
    }

    private fun afterChar() {
        if (shift == 1 && mode == 0) {
            shift = 0
            buildRows(); layoutKeys()
        }
    }

    private fun fire(k: Key) {
        when (k.type) {
            T_CHAR -> {
                listener?.onChar(k.label)
                afterChar()
            }
            T_SHIFT -> {
                val now = SystemClock.uptimeMillis()
                shift = when (shift) {
                    0 -> 1
                    1 -> if (now - lastShiftTap < 350) 2 else 0
                    else -> 0
                }
                lastShiftTap = now
                buildRows(); layoutKeys()
            }
            T_ENTER -> listener?.onEnter()
            T_SPACE -> listener?.onSpace()
            T_MODE -> {
                mode = if (mode == 0) 1 else 0
                buildRows(); layoutKeys()
            }
            T_PAGE -> {
                mode = if (mode == 1) 2 else 1
                buildRows(); layoutKeys()
            }
            T_LANG -> listener?.onLang(false)
            else -> {}
        }
    }

    // ------------------------------------------------------------------ ventanas emergentes

    /** Burbuja de vista previa / selector de caracteres alternos (cuadrícula). */
    private inner class Bubble(c: Context) : View(c) {
        var items: List<String> = emptyList()
        var sel = -1
        var cols = 1
        var cellW = 0f
        var cellH = 0f
        private val bp = Paint(Paint.ANTI_ALIAS_FLAG)
        private val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
        private val rr = RectF()

        override fun onDraw(c: Canvas) {
            val w = width.toFloat()
            val h = height.toFloat()
            rr.set(1.5f * d, 1.5f * d, w - 1.5f * d, h - 1.5f * d)
            bp.style = Paint.Style.FILL
            bp.color = KeyStyles.mix(theme.panel, theme.fill, 0.5f) or (0xFF shl 24)
            c.drawRoundRect(rr, 10f * d, 10f * d, bp)
            bp.style = Paint.Style.STROKE
            bp.strokeWidth = 1.8f * d
            bp.color = theme.accent
            c.drawRoundRect(rr, 10f * d, 10f * d, bp)
            tp.typeface = textPaint.typeface
            tp.textSize = cellH * (if (items.size == 1) 0.55f else 0.5f)
            val fm = tp.fontMetrics
            for ((i, s) in items.withIndex()) {
                val col = i % cols
                val row = i / cols
                val cx = (col + 0.5f) * cellW
                val cy = (row + 0.5f) * cellH
                if (i == sel) {
                    bp.style = Paint.Style.FILL
                    bp.color = theme.accent
                    rr.set(col * cellW + 3f * d, row * cellH + 3f * d, (col + 1) * cellW - 3f * d, (row + 1) * cellH - 3f * d)
                    c.drawRoundRect(rr, 8f * d, 8f * d, bp)
                    tp.color = Color.BLACK
                } else tp.color = theme.text
                c.drawText(s, cx, cy - (fm.ascent + fm.descent) / 2f, tp)
            }
        }
    }

    private fun screenW(): Int = rootView.width.takeIf { it > 0 } ?: resources.displayMetrics.widthPixels

    private fun place(win: PopupWindow?, bubble: Bubble, x: Int, y: Int, w: Int, h: Int): PopupWindow? {
        return try {
            var pw = win
            if (pw == null) {
                pw = PopupWindow(bubble, w, h)
                pw.isTouchable = false
                pw.isFocusable = false
                pw.isClippingEnabled = false
                pw.inputMethodMode = PopupWindow.INPUT_METHOD_NOT_NEEDED
            }
            bubble.invalidate()
            if (pw.isShowing) pw.update(x, y, w, h) else pw.showAtLocation(this, Gravity.NO_GRAVITY, x, y)
            pw
        } catch (e: Exception) {
            win
        }
    }

    private fun showPreview(k: Key) {
        if (!prefs.keyPreview || listener == null || k.type != T_CHAR || k.label.isEmpty()) {
            hidePreview(); return
        }
        val b = previewBubble ?: Bubble(context).also { previewBubble = it }
        val w = maxOf(k.rect.width() * 1.35f, 50f * d)
        val h = k.rect.height() * 1.45f
        b.items = listOf(k.label); b.sel = -1; b.cols = 1; b.cellW = w; b.cellH = h
        val loc = IntArray(2)
        getLocationInWindow(loc)
        val x = (loc[0] + k.rect.centerX() - w / 2f).toInt().coerceIn(0, maxOf(0, screenW() - w.toInt()))
        val y = (loc[1] + k.rect.top - h - 2f * d).toInt()
        previewWin = place(previewWin, b, x, y, w.toInt(), h.toInt())
    }

    private fun hidePreview() {
        try {
            previewWin?.dismiss()
        } catch (e: Exception) {
        }
        previewWin = null
    }

    // Selector de alternos dibujado DENTRO del teclado (no depende de ventanas flotantes)
    private var altItems: List<String> = emptyList()
    private var altCols = 1
    private var altCellW = 0f
    private var altCellH = 0f
    private var altSelIdx = -1
    private var altX = 0f
    private var altY = 0f
    private val altRect = RectF()
    private val altPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val altText = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }

    private fun showAlt(k: Key, p: Ptr) {
        val items = p.alts.map { it.toString() }
        val n = items.size
        val cw = maxOf(k.rect.width() * 1.05f, 42f * d)
        val maxCols = maxOf(1, ((width - 8f * d) / cw).toInt()).coerceAtMost(9)
        val cols = minOf(n, maxCols)
        val rowsN = (n + cols - 1) / cols
        val ch = maxOf(k.rect.height() * 1.15f, 44f * d)
        altItems = items; altCols = cols; altCellW = cw; altCellH = ch
        val totalW = cols * cw
        val totalH = rowsN * ch
        val left0 = if (k.rect.centerX() > width / 2f) k.rect.centerX() + cw / 2f - totalW else k.rect.centerX() - cw / 2f
        altX = left0.coerceIn(0f, maxOf(0f, width - totalW))
        // encima de la tecla; si no cabe (fila superior) se dibuja sobre la propia fila
        altY = (k.rect.top - totalH - 2f * d).coerceAtLeast(0f)
        p.altIdx = altIndexAt(p.downX, k.rect.centerY(), n)
        altSelIdx = p.altIdx
        invalidate()
    }

    private fun altIndexAt(x: Float, y: Float, n: Int): Int {
        if (n <= 0 || altCellW <= 0f) return 0
        val col = ((x - altX) / altCellW).toInt().coerceIn(0, altCols - 1)
        val rowsN = (n + altCols - 1) / altCols
        val row = ((y - altY) / altCellH).toInt().coerceIn(0, rowsN - 1)
        return (row * altCols + col).coerceIn(0, n - 1)
    }

    private fun drawAltOverlay(cv: Canvas) {
        if (altItems.isEmpty()) return
        val totalW = altCols * altCellW
        val rowsN = (altItems.size + altCols - 1) / altCols
        val totalH = rowsN * altCellH
        altRect.set(altX, altY, altX + totalW, altY + totalH)
        altPaint.style = Paint.Style.FILL
        altPaint.color = KeyStyles.mix(theme.panel, theme.fill, 0.5f) or (0xFF shl 24)
        cv.drawRoundRect(altRect, 10f * d, 10f * d, altPaint)
        altPaint.style = Paint.Style.STROKE
        altPaint.strokeWidth = 2f * d
        altPaint.color = theme.accent
        cv.drawRoundRect(altRect, 10f * d, 10f * d, altPaint)
        altText.typeface = textPaint.typeface
        altText.textSize = altCellH * 0.5f
        val fm = altText.fontMetrics
        for ((i, t) in altItems.withIndex()) {
            val col = i % altCols
            val row = i / altCols
            val l = altX + col * altCellW
            val tp = altY + row * altCellH
            if (i == altSelIdx) {
                altPaint.style = Paint.Style.FILL
                altPaint.color = theme.accent
                altRect.set(l + 3f * d, tp + 3f * d, l + altCellW - 3f * d, tp + altCellH - 3f * d)
                cv.drawRoundRect(altRect, 8f * d, 8f * d, altPaint)
                altText.color = Color.BLACK
            } else altText.color = theme.text
            cv.drawText(t, l + altCellW / 2f, tp + altCellH / 2f - (fm.ascent + fm.descent) / 2f, altText)
        }
    }

    private fun hideAlt() {
        if (altItems.isNotEmpty()) {
            altItems = emptyList()
            altSelIdx = -1
            invalidate()
        }
    }
}
