package com.shenlong.qwerty

/**
 * Compositor de sílabas Hangul (teclado 두벌식). Sin dependencias de Android.
 * input() devuelve el texto que ya quedó terminado (para hacer commit);
 * composing() devuelve la sílaba que aún se está formando.
 */
class HangulComposer {
    private var cho = -1
    private var jung = -1
    private var jong = 0

    companion object {
        const val CHO = "ㄱㄲㄴㄷㄸㄹㅁㅂㅃㅅㅆㅇㅈㅉㅊㅋㅌㅍㅎ"
        const val JUNG = "ㅏㅐㅑㅒㅓㅔㅕㅖㅗㅘㅙㅚㅛㅜㅝㅞㅟㅠㅡㅢㅣ"
        val JONG = listOf(
            "", "ㄱ", "ㄲ", "ㄳ", "ㄴ", "ㄵ", "ㄶ", "ㄷ", "ㄹ", "ㄺ", "ㄻ", "ㄼ", "ㄽ", "ㄾ", "ㄿ",
            "ㅀ", "ㅁ", "ㅂ", "ㅄ", "ㅅ", "ㅆ", "ㅇ", "ㅈ", "ㅊ", "ㅋ", "ㅌ", "ㅍ", "ㅎ"
        )
        private val VOWEL_COMBO = mapOf(
            "ㅗㅏ" to "ㅘ", "ㅗㅐ" to "ㅙ", "ㅗㅣ" to "ㅚ",
            "ㅜㅓ" to "ㅝ", "ㅜㅔ" to "ㅞ", "ㅜㅣ" to "ㅟ", "ㅡㅣ" to "ㅢ"
        )
        private val VOWEL_SPLIT = mapOf(
            "ㅘ" to "ㅗ", "ㅙ" to "ㅗ", "ㅚ" to "ㅗ",
            "ㅝ" to "ㅜ", "ㅞ" to "ㅜ", "ㅟ" to "ㅜ", "ㅢ" to "ㅡ"
        )
        private val JONG_COMBO = mapOf(
            "ㄱㅅ" to "ㄳ", "ㄴㅈ" to "ㄵ", "ㄴㅎ" to "ㄶ", "ㄹㄱ" to "ㄺ", "ㄹㅁ" to "ㄻ",
            "ㄹㅂ" to "ㄼ", "ㄹㅅ" to "ㄽ", "ㄹㅌ" to "ㄾ", "ㄹㅍ" to "ㄿ", "ㄹㅎ" to "ㅀ", "ㅂㅅ" to "ㅄ"
        )
        private val JONG_SPLIT: Map<String, Pair<String, String>> =
            JONG_COMBO.entries.associate { (k, v) -> v to Pair(k.substring(0, 1), k.substring(1, 2)) }
    }

    fun isActive(): Boolean = cho >= 0 || jung >= 0

    fun reset() {
        cho = -1; jung = -1; jong = 0
    }

    fun composing(): String = when {
        cho >= 0 && jung >= 0 -> (0xAC00 + (cho * 21 + jung) * 28 + jong).toChar().toString()
        cho >= 0 -> CHO[cho].toString()
        jung >= 0 -> JUNG[jung].toString()
        else -> ""
    }

    /** Devuelve lo que hay en composición y reinicia. */
    fun flush(): String {
        val s = composing()
        reset()
        return s
    }

    fun backspace(): Boolean {
        if (!isActive()) return false
        if (jong != 0) {
            val sp = JONG_SPLIT[JONG[jong]]
            jong = if (sp != null) JONG.indexOf(sp.first) else 0
        } else if (jung >= 0) {
            val sp = VOWEL_SPLIT[JUNG[jung].toString()]
            jung = if (sp != null) JUNG.indexOf(sp) else -1
        } else {
            cho = -1
        }
        return true
    }

    /** Agrega una jamo. Devuelve el texto terminado que hay que escribir ya (puede ser ""). */
    fun input(j: Char): String {
        val s = j.toString()
        val vi = JUNG.indexOf(j)
        if (vi < 0) {
            val ci = CHO.indexOf(j)
            if (ci < 0) return flush() + s  // no es jamo
            var out = ""
            when {
                cho < 0 && jung < 0 -> cho = ci
                cho >= 0 && jung < 0 -> { out = composing(); reset(); cho = ci }
                cho < 0 && jung >= 0 -> { out = composing(); reset(); cho = ci }
                jong == 0 -> {
                    val ji = JONG.indexOf(s)
                    if (ji > 0) jong = ji else { out = composing(); reset(); cho = ci }
                }
                else -> {
                    val comb = JONG_COMBO[JONG[jong] + s]
                    if (comb != null) jong = JONG.indexOf(comb)
                    else { out = composing(); reset(); cho = ci }
                }
            }
            return out
        }
        // vocal
        var out = ""
        when {
            jung < 0 -> jung = vi
            jong == 0 -> {
                val comb = VOWEL_COMBO[JUNG[jung].toString() + s]
                if (comb != null && cho >= 0) jung = JUNG.indexOf(comb)
                else if (comb != null) jung = JUNG.indexOf(comb)
                else { out = composing(); reset(); jung = vi }
            }
            else -> {
                val jc = JONG[jong]
                val sp = JONG_SPLIT[jc]
                val keep: Int
                val moved: String
                if (sp != null) { keep = JONG.indexOf(sp.first); moved = sp.second } else { keep = 0; moved = jc }
                jong = keep
                out = composing()
                cho = CHO.indexOf(moved)
                jung = vi
                jong = 0
            }
        }
        return out
    }
}
