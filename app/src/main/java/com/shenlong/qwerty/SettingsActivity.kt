package com.shenlong.qwerty

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import java.io.File

/**
 * Pantalla principal: activación del teclado y todos los ajustes.
 * Los cambios se aplican en vivo en la vista previa y se guardan solo en este teléfono.
 */
class SettingsActivity : Activity() {

    private lateinit var prefs: Prefs
    private lateinit var sound: SoundEngine
    private lateinit var preview: KeyboardView
    private lateinit var content: LinearLayout
    private lateinit var scroll: ScrollView
    private lateinit var statusText: TextView
    private lateinit var bgStatus: TextView
    private var bgSection: View? = null

    private val cBg = 0xFF050B18.toInt()
    private val cCard = 0xFF0E1A33.toInt()
    private val cAccent = 0xFF00E5FF.toInt()
    private val cDim = 0xFFAAB4CC.toInt()

    private val REQ_IMG = 1
    private val REQ_VID = 2
    private val REQ_FONT = 3
    private val REQ_EXPORT = 4
    private val REQ_IMPORT = 5

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density + 0.5f).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        sound = SoundEngine(this, prefs)
        sound.prepare(prefs.soundId)

        scroll = ScrollView(this)
        scroll.setBackgroundColor(cBg)
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(14), dp(14), dp(28))
        }
        scroll.addView(content)
        setContentView(scroll)

        buildHeader()
        buildActivation()
        buildLanguages()
        buildAppearance()
        buildSound()
        buildBackground()
        buildTyping()
        buildBackup()
        buildDonation()
        buildAbout()

        if (intent?.getStringExtra("focus") == "bg") {
            scroll.post { bgSection?.let { scroll.smoothScrollTo(0, it.top) } }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
    }

    override fun onDestroy() {
        sound.release()
        super.onDestroy()
    }

    // ------------------------------------------------------------------ helpers de interfaz

    private fun label(text: String, size: Float = 14f, color: Int = Color.WHITE): TextView = TextView(this).apply {
        this.text = text
        textSize = size
        setTextColor(color)
        setPadding(0, dp(6), 0, dp(2))
    }

    private fun card(title: String): LinearLayout {
        val c = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(14))
            background = GradientDrawable().apply {
                cornerRadius = dp(16).toFloat()
                setColor(cCard)
                setStroke(dp(1), 0x5500E5FF)
            }
        }
        c.addView(TextView(this).apply {
            text = title
            textSize = 17f
            setTextColor(cAccent)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 0, 0, dp(6))
        })
        val lp = LinearLayout.LayoutParams(-1, -2)
        lp.setMargins(0, dp(7), 0, dp(7))
        content.addView(c, lp)
        return c
    }

    private fun button(parent: LinearLayout, text: String, onClick: () -> Unit): Button {
        val b = Button(this).apply {
            this.text = text
            isAllCaps = false
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                cornerRadius = dp(12).toFloat()
                setColor(0xFF12315A.toInt())
                setStroke(dp(1), cAccent)
            }
            setOnClickListener { onClick() }
        }
        val lp = LinearLayout.LayoutParams(-1, dp(46))
        lp.setMargins(0, dp(5), 0, dp(3))
        parent.addView(b, lp)
        return b
    }

    private fun switchRow(parent: LinearLayout, title: String, get: () -> Boolean, set: (Boolean) -> Unit) {
        val s = Switch(this).apply {
            text = title
            textSize = 15f
            setTextColor(Color.WHITE)
            isChecked = get()
            setPadding(0, dp(8), 0, dp(8))
            setOnCheckedChangeListener { _, v ->
                set(v)
                preview.reload()
            }
        }
        parent.addView(s, LinearLayout.LayoutParams(-1, -2))
    }

    private fun seekRow(
        parent: LinearLayout, title: String, min: Int, max: Int, get: () -> Int,
        suffix: String = "", onChange: (Int) -> Unit
    ) {
        val tv = label("$title: ${get()}$suffix")
        parent.addView(tv)
        val sb = SeekBar(this)
        sb.max = max - min
        sb.progress = get() - min
        sb.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) {
                val v = p + min
                tv.text = "$title: $v$suffix"
                if (fromUser) {
                    onChange(v)
                    preview.reload()
                }
            }

            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) {}
        })
        parent.addView(sb, LinearLayout.LayoutParams(-1, -2))
    }

    private fun spinnerRow(
        parent: LinearLayout, title: String, items: List<String>, get: () -> Int, onSelect: (Int) -> Unit
    ): Spinner {
        parent.addView(label(title))
        val sp = Spinner(this)
        val ad = ArrayAdapter(this, android.R.layout.simple_spinner_item, items)
        ad.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        sp.adapter = ad
        sp.setSelection(get().coerceAtLeast(0), false)
        sp.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                if (pos != get()) {
                    onSelect(pos)
                    preview.reload()
                }
            }

            override fun onNothingSelected(p: AdapterView<*>?) {}
        }
        parent.addView(sp, LinearLayout.LayoutParams(-1, dp(48)))
        return sp
    }

    // ------------------------------------------------------------------ secciones

    private fun buildHeader() {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val img = ImageView(this)
        img.setImageResource(R.drawable.logo)
        row.addView(img, LinearLayout.LayoutParams(dp(84), dp(84)))
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), 0, 0, 0)
        }
        col.addView(TextView(this).apply {
            text = "Shenlong QWERTY"
            textSize = 24f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(0xFFFFD36B.toInt())
        })
        col.addView(TextView(this).apply {
            text = "Teclado táctil sin conexión · v" + versionName()
            textSize = 13f
            setTextColor(cDim)
        })
        row.addView(col, LinearLayout.LayoutParams(0, -2, 1f))
        content.addView(row, LinearLayout.LayoutParams(-1, -2))
    }

    private fun versionName(): String = try {
        packageManager.getPackageInfo(packageName, 0).versionName ?: ""
    } catch (e: Exception) {
        ""
    }

    private fun buildActivation() {
        val c = card("Activar el teclado")
        statusText = label("", 14f, cDim)
        c.addView(statusText)
        button(c, "1. Activar \"Shenlong QWERTY\" en Ajustes") {
            try {
                startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
            } catch (e: Exception) {
                toast("No se pudo abrir los ajustes de teclado")
            }
        }
        button(c, "2. Elegir Shenlong QWERTY como teclado") {
            (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker()
        }
        val test = EditText(this).apply {
            hint = "Toca aquí para probar el teclado"
            setHintTextColor(cDim)
            setTextColor(Color.WHITE)
            minLines = 2
            gravity = Gravity.TOP
        }
        c.addView(test, LinearLayout.LayoutParams(-1, -2))
    }

    private fun refreshStatus() {
        try {
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            val enabled = imm.enabledInputMethodList.any { it.packageName == packageName }
            val cur = Settings.Secure.getString(contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD) ?: ""
            val selected = cur.startsWith("$packageName/")
            statusText.text = when {
                selected -> "✅ Activado y en uso."
                enabled -> "⚠️ Activado, pero no es el teclado en uso. Usa el paso 2."
                else -> "❌ Aún no está activado. Usa el paso 1 y luego el paso 2."
            }
        } catch (e: Exception) {
        }
    }

    private fun buildLanguages() {
        val c = card("Idiomas (20)")
        spinnerRow(
            c, "Idioma actual / predeterminado",
            Languages.ALL.map { it.flag + " " + it.name },
            { Languages.ALL.indexOfFirst { it.code == prefs.currentLang } }
        ) { prefs.currentLang = Languages.ALL[it].code }
        c.addView(label("Idiomas que alterna la tecla 🌐 (mantén pulsada 🌐 para ver todos):", 13f, cDim))
        for (l in Languages.ALL) {
            val cb = CheckBox(this).apply {
                text = l.flag + "  " + l.name
                setTextColor(Color.WHITE)
                isChecked = prefs.favLangs.contains(l.code)
                setOnCheckedChangeListener { _, v ->
                    val favs = prefs.favLangs.toMutableList()
                    if (v) {
                        if (!favs.contains(l.code)) favs.add(l.code)
                    } else if (favs.size > 1) {
                        favs.remove(l.code)
                    } else {
                        isChecked = true
                        toast("Debe quedar al menos un idioma")
                    }
                    prefs.favLangs = favs
                }
            }
            c.addView(cb, LinearLayout.LayoutParams(-1, -2))
        }
        c.addView(label("Chino, japonés y coreano incluyen su propio motor de escritura (pinyin, romaji y hangul) con diccionario básico sin conexión.", 12f, cDim))
    }

    private fun buildAppearance() {
        val c = card("Apariencia")
        preview = KeyboardView(this, prefs)
        preview.feedback = { sound.keyFeedback(it) }
        c.addView(preview, LinearLayout.LayoutParams(-1, -2))
        c.addView(label("↑ Vista previa: toca las teclas para probar sonido y vibración.", 12f, cDim))

        spinnerRow(c, "Colores / tema neón", Themes.ALL.map { it.name }, { prefs.colorTheme }) { prefs.colorTheme = it }
        spinnerRow(
            c, "Estilo de teclas (20)", KeyStyles.NAMES.mapIndexed { i, n -> "${i + 1}. $n" },
            { prefs.keyStyle }
        ) { prefs.keyStyle = it }

        val fonts = Fonts.list(this)
        spinnerRow(c, "Tipo de letra", fonts.map { it.name }, { fonts.indexOfFirst { f -> f.id == prefs.fontId } }) {
            prefs.fontId = fonts[it].id
        }
        button(c, "Importar fuente (.ttf / .otf) desde tus archivos") {
            pick(REQ_FONT, "*/*")
        }
        c.addView(label("La fuente de arriba cambia cómo se ven las teclas. Para que también cambie lo que escribes (en WhatsApp, redes, notas…) elige un estilo de texto:", 12f, cDim))
        spinnerRow(c, "Estilo del texto que escribes", TextStyles.labels(), { prefs.textStyle }) { prefs.textStyle = it }
        c.addView(label("Android no permite que un teclado cambie la fuente de otras apps, así que se envían letras Unicode con forma de negrita, cursiva, Courier, etc. Se ven bien en casi todas las apps de chat y redes, pero no son texto con formato real (no se pueden buscar igual y algunas apps o equipos viejos pueden mostrar cuadros).", 12f, cDim))
        seekRow(c, "Tamaño de letra", 60, 160, { prefs.fontScale }, " %") { prefs.fontScale = it }
        seekRow(c, "Altura del teclado", 70, 150, { prefs.heightScale }, " %") { prefs.heightScale = it }
        seekRow(c, "Opacidad de las teclas", 30, 100, { prefs.keyAlpha }, " %") { prefs.keyAlpha = it }
        switchRow(c, "Fila de números arriba", { prefs.showNumberRow }) { prefs.showNumberRow = it }
        switchRow(c, "Barra de menú con iconos (deslizable)", { prefs.showToolbar }) { prefs.showToolbar = it }
        switchRow(c, "Animar colores neón / multicolor", { prefs.animateNeon }) { prefs.animateNeon = it }
        switchRow(c, "Vista previa de la tecla al pulsar", { prefs.keyPreview }) { prefs.keyPreview = it }
    }

    private fun buildSound() {
        val c = card("Sonido y vibración")
        switchRow(c, "Sonido al teclear", { prefs.soundOn }) { prefs.soundOn = it }
        spinnerRow(c, "Sonido (20)", Synth.SOUNDS.mapIndexed { i, s -> "${i + 1}. ${s.name}" }, { prefs.soundId }) {
            prefs.soundId = it
            sound.prepare(it, 7)
        }
        seekRow(c, "Volumen", 0, 100, { prefs.volume }, " %") { prefs.volume = it }
        button(c, "▶ Probar sonido") {
            sound.prepare(prefs.soundId, 7)
            sound.playNote(7)
        }
        c.addView(label("Los sonidos con nota (piano, marimba, arpa, guitarra, órgano…) suenan distinto en cada tecla.", 12f, cDim))
        switchRow(c, "Vibración al teclear", { prefs.vibrate }) { prefs.vibrate = it }
        seekRow(c, "Intensidad de vibración", 5, 80, { prefs.vibrateMs }, " ms") {
            prefs.vibrateMs = it
            sound.vibrate(it)
        }
    }

    private fun buildBackground() {
        val c = card("Fondo del teclado")
        bgSection = c
        bgStatus = label("", 13f, cDim)
        c.addView(bgStatus)
        refreshBgStatus()
        button(c, "🖼️ Elegir imagen de tus archivos") { pick(REQ_IMG, "image/*") }
        button(c, "🎞️ Elegir video de tus archivos") { pick(REQ_VID, "video/*") }
        button(c, "Quitar fondo") {
            prefs.bgUri = ""; prefs.bgType = ""
            refreshBgStatus()
        }
        seekRow(c, "Oscurecer fondo", 0, 80, { prefs.bgDim }, " %") { prefs.bgDim = it }
        c.addView(label("El video se reproduce en bucle y sin sonido; se pausa cuando el teclado se oculta para ahorrar batería. No se necesita ningún permiso de almacenamiento.", 12f, cDim))
    }

    private fun refreshBgStatus() {
        bgStatus.text = when (prefs.bgType) {
            "image" -> "Fondo actual: imagen fija"
            "video" -> "Fondo actual: video"
            else -> "Sin fondo (se usa el color del tema)"
        }
    }

    private fun buildTyping() {
        val c = card("Escritura")
        switchRow(c, "Mayúscula automática al iniciar oración", { prefs.autoCap }) { prefs.autoCap = it }
        switchRow(c, "Doble espacio = punto y espacio", { prefs.doubleSpacePeriod }) { prefs.doubleSpacePeriod = it }
        seekRow(c, "Tiempo de pulsación larga (acentos)", 200, 700, { prefs.longPressMs }, " ms") { prefs.longPressMs = it }
        c.addView(label("Mantén pulsada una letra para ver acentos (á, é, ñ…). Desliza el dedo sobre la barra espaciadora para cambiar de idioma. El portapapeles 📋 guarda tus últimas 20 copias solo en este teléfono.", 12f, cDim))
    }

    private fun buildBackup() {
        val c = card("Respaldo de ajustes")
        button(c, "Exportar ajustes a un archivo") {
            val i = Intent(Intent.ACTION_CREATE_DOCUMENT)
            i.addCategory(Intent.CATEGORY_OPENABLE)
            i.type = "application/json"
            i.putExtra(Intent.EXTRA_TITLE, "shenlong-qwerty-ajustes.json")
            @Suppress("DEPRECATION")
            startActivityForResult(i, REQ_EXPORT)
        }
        button(c, "Importar ajustes desde un archivo") { pick(REQ_IMPORT, "*/*") }
    }

    private val donAccount = "5195377314527450"
    private val donClabe = "638180010171917003"

    private fun buildDonation() {
        val c = card("💜 Apoya el proyecto")
        c.addView(label("Si Shenlong QWERTY te gusta, puedes apoyar con una donación voluntaria. ¡Gracias!", 14f, Color.WHITE))
        val img = ImageView(this)
        img.setImageResource(R.drawable.donacion)
        img.adjustViewBounds = true
        img.scaleType = ImageView.ScaleType.FIT_CENTER
        val lp = LinearLayout.LayoutParams(-1, -2)
        lp.setMargins(0, dp(8), 0, dp(8))
        c.addView(img, lp)
        c.addView(label("Cuenta Nu de Débito: 5195 3773 1452 7450", 15f, Color.WHITE).apply { setTextIsSelectable(true) })
        button(c, "📋 Copiar número de cuenta") { copyText("Número de cuenta", donAccount) }
        c.addView(label("SPEI (CLABE): 638180010171917003", 15f, Color.WHITE).apply { setTextIsSelectable(true) })
        button(c, "📋 Copiar CLABE (SPEI)") { copyText("CLABE SPEI", donClabe) }
    }

    private fun copyText(title: String, value: String) {
        try {
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText(title, value))
            toast("$title copiado")
        } catch (e: Exception) {
            toast("No se pudo copiar")
        }
    }

    private fun buildAbout() {
        val c = card("Privacidad y permisos")
        c.addView(label("• Funciona 100 % sin conexión: la app NO tiene permiso de Internet.\n• Único permiso: vibración.\n• Nada de lo que escribes sale de tu teléfono.\n• El fondo se lee solo del archivo que tú elijas.", 13f, Color.WHITE))
    }

    // ------------------------------------------------------------------ archivos

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_LONG).show()

    private fun pick(req: Int, mime: String) {
        val i = Intent(Intent.ACTION_OPEN_DOCUMENT)
        i.addCategory(Intent.CATEGORY_OPENABLE)
        i.type = mime
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        try {
            @Suppress("DEPRECATION")
            startActivityForResult(i, req)
        } catch (e: Exception) {
            toast("No se encontró un selector de archivos")
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        when (requestCode) {
            REQ_IMG, REQ_VID -> {
                try {
                    contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                } catch (e: Exception) {
                }
                prefs.bgUri = uri.toString()
                prefs.bgType = if (requestCode == REQ_IMG) "image" else "video"
                refreshBgStatus()
                toast("Fondo aplicado. Se verá al abrir el teclado.")
            }
            REQ_FONT -> importFont(uri)
            REQ_EXPORT -> {
                try {
                    contentResolver.openOutputStream(uri)?.use { it.write(prefs.exportJson().toByteArray(Charsets.UTF_8)) }
                    toast("Ajustes exportados")
                } catch (e: Exception) {
                    toast("No se pudo exportar")
                }
            }
            REQ_IMPORT -> {
                try {
                    val text = contentResolver.openInputStream(uri)?.use { String(it.readBytes(), Charsets.UTF_8) } ?: ""
                    if (prefs.importJson(text)) {
                        toast("Ajustes importados")
                        recreate()
                    } else toast("El archivo no es válido")
                } catch (e: Exception) {
                    toast("No se pudo importar")
                }
            }
        }
    }

    private fun displayName(uri: Uri): String {
        try {
            contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) return c.getString(0) ?: "fuente.ttf"
            }
        } catch (e: Exception) {
        }
        return "fuente.ttf"
    }

    private fun importFont(uri: Uri) {
        var name = displayName(uri).replace(Regex("[^A-Za-z0-9._ -]"), "_")
        if (!name.endsWith(".ttf", true) && !name.endsWith(".otf", true)) name += ".ttf"
        val out = File(Fonts.importedDir(this), name)
        try {
            contentResolver.openInputStream(uri)?.use { input -> out.outputStream().use { input.copyTo(it) } }
            Typeface.createFromFile(out) // lanza excepción si el archivo no es una fuente válida
            Fonts.clearCache()
            prefs.fontId = "file:$name"
            toast("Fuente importada: $name")
            recreate()
        } catch (e: Exception) {
            out.delete()
            toast("Ese archivo no es una fuente válida")
        }
    }
}
