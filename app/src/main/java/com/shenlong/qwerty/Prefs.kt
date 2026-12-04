package com.shenlong.qwerty

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

/** Todos los ajustes del teclado (se guardan localmente, nada sale del teléfono). */
class Prefs(context: Context) {
    val sp: SharedPreferences =
        context.applicationContext.getSharedPreferences("shenlong_prefs", Context.MODE_PRIVATE)

    private fun str(k: String, d: String) = sp.getString(k, d) ?: d
    private fun int(k: String, d: Int) = sp.getInt(k, d)
    private fun bool(k: String, d: Boolean) = sp.getBoolean(k, d)
    private fun put(k: String, v: Any) {
        val e = sp.edit()
        when (v) {
            is String -> e.putString(k, v)
            is Int -> e.putInt(k, v)
            is Boolean -> e.putBoolean(k, v)
        }
        e.apply()
    }

    // ---- idiomas ----
    var currentLang: String
        get() = str("currentLang", Languages.DEFAULT)
        set(v) = put("currentLang", v)

    /** Idiomas "favoritos" por los que cicla la tecla del globo. */
    var favLangs: List<String>
        get() = str("favLangs", "es_MX,en,ru,ja,zh,ko").split(',').filter { c -> Languages.byCode(c) != null }
        set(v) = put("favLangs", v.joinToString(","))

    // ---- apariencia ----
    var keyStyle: Int
        get() = int("keyStyle", 0).coerceIn(0, KeyStyles.NAMES.size - 1)
        set(v) = put("keyStyle", v)
    var colorTheme: Int
        get() = int("colorTheme", 0).coerceIn(0, Themes.ALL.size - 1)
        set(v) = put("colorTheme", v)
    var animateNeon: Boolean
        get() = bool("animateNeon", true)
        set(v) = put("animateNeon", v)
    var fontId: String
        get() = str("fontId", "normal")
        set(v) = put("fontId", v)
    /** Estilo del texto que se escribe en otras apps (índice de TextStyles.ALL). */
    var textStyle: Int
        get() = int("textStyle", 0).coerceIn(0, TextStyles.ALL.size - 1)
        set(v) = put("textStyle", v)
    var fontScale: Int
        get() = int("fontScale", 100)
        set(v) = put("fontScale", v)
    var heightScale: Int
        get() = int("heightScale", 100)
        set(v) = put("heightScale", v)
    var keyAlpha: Int
        get() = int("keyAlpha", 90)
        set(v) = put("keyAlpha", v)
    var showNumberRow: Boolean
        get() = bool("showNumberRow", true)
        set(v) = put("showNumberRow", v)
    var showToolbar: Boolean
        get() = bool("showToolbar", true)
        set(v) = put("showToolbar", v)
    /** 0 = normal, 1 = izquierda, 2 = derecha */
    var oneHand: Int
        get() = int("oneHand", 0)
        set(v) = put("oneHand", v)

    // ---- sonido y vibración ----
    var soundOn: Boolean
        get() = bool("soundOn", true)
        set(v) = put("soundOn", v)
    var soundId: Int
        get() = int("soundId", 0).coerceIn(0, Synth.SOUNDS.size - 1)
        set(v) = put("soundId", v)
    var volume: Int
        get() = int("volume", 70)
        set(v) = put("volume", v)
    var vibrate: Boolean
        get() = bool("vibrate", true)
        set(v) = put("vibrate", v)
    var vibrateMs: Int
        get() = int("vibrateMs", 20)
        set(v) = put("vibrateMs", v)

    // ---- fondo ----
    var bgUri: String
        get() = str("bgUri", "")
        set(v) = put("bgUri", v)
    /** "image" | "video" | "" */
    var bgType: String
        get() = str("bgType", "")
        set(v) = put("bgType", v)
    var bgDim: Int
        get() = int("bgDim", 35)
        set(v) = put("bgDim", v)

    // ---- escritura ----
    var autoCap: Boolean
        get() = bool("autoCap", true)
        set(v) = put("autoCap", v)
    var doubleSpacePeriod: Boolean
        get() = bool("doubleSpacePeriod", true)
        set(v) = put("doubleSpacePeriod", v)
    var keyPreview: Boolean
        get() = bool("keyPreview", true)
        set(v) = put("keyPreview", v)
    var longPressMs: Int
        get() = int("longPressMs", 350)
        set(v) = put("longPressMs", v)

    // ---- portapapeles (historial local) ----
    var clipboard: List<String>
        get() {
            val raw = str("clipboard", "[]")
            return try {
                val a = JSONArray(raw)
                (0 until a.length()).map { a.getString(it) }
            } catch (e: Exception) {
                emptyList()
            }
        }
        set(v) = put("clipboard", JSONArray(v.take(20)).toString())

    // ---- respaldo ----
    fun exportJson(): String {
        val o = JSONObject()
        for ((k, v) in sp.all) {
            if (k == "clipboard" || k == "bgUri") continue
            o.put(k, v)
        }
        return o.toString(2)
    }

    fun importJson(json: String): Boolean {
        return try {
            val o = JSONObject(json)
            val e = sp.edit()
            val it = o.keys()
            while (it.hasNext()) {
                val k = it.next()
                when (val v = o.get(k)) {
                    is Boolean -> e.putBoolean(k, v)
                    is Int -> e.putInt(k, v)
                    is String -> e.putString(k, v)
                }
            }
            e.apply()
            true
        } catch (ex: Exception) {
            false
        }
    }
}
