package com.shenlong.qwerty

/**
 * Romaji → hiragana/katakana + sugerencias de kanji de un diccionario básico incluido. Sin Android.
 */
class KanaEngine {
    private val kana = StringBuilder()
    private var pending = ""
    private val raw = StringBuilder()

    companion object {
        val TABLE: Map<String, String> = buildTable()
        private val PREFIXES: Set<String> = TABLE.keys.flatMap { k -> (1 until k.length).map { k.substring(0, it) } }.toSet()
        private val DICT: List<Pair<String, List<String>>> = parseDict(KanaDict.DATA)

        private fun parseDict(data: String): List<Pair<String, List<String>>> =
            data.lines().filter { it.isNotBlank() && it.contains(' ') }.map {
                val i = it.indexOf(' ')
                it.substring(0, i) to it.substring(i + 1).split(',').map { s -> s.trim() }.filter { s -> s.isNotEmpty() }
            }

        private fun buildTable(): Map<String, String> {
            val m = HashMap<String, String>()
            val vowels = "aiueo"
            fun row(c: String, kanas: String) {
                for (i in vowels.indices) m[c + vowels[i]] = kanas[i].toString()
            }
            for (v in vowels.indices) m[vowels[v].toString()] = "あいうえお"[v].toString()
            row("k", "かきくけこ"); row("s", "さしすせそ"); row("t", "たちつてと"); row("n", "なにぬねの")
            row("h", "はひふへほ"); row("m", "まみむめも"); row("r", "らりるれろ"); row("g", "がぎぐげご")
            row("z", "ざじずぜぞ"); row("d", "だぢづでど"); row("b", "ばびぶべぼ"); row("p", "ぱぴぷぺぽ")
            m["ya"] = "や"; m["yu"] = "ゆ"; m["yo"] = "よ"
            m["wa"] = "わ"; m["wo"] = "を"; m["wi"] = "うぃ"; m["we"] = "うぇ"
            m["shi"] = "し"; m["chi"] = "ち"; m["tsu"] = "つ"; m["fu"] = "ふ"; m["ji"] = "じ"
            m["si"] = "し"; m["ti"] = "ち"; m["tu"] = "つ"; m["hu"] = "ふ"; m["zi"] = "じ"; m["di"] = "ぢ"; m["du"] = "づ"
            m["cha"] = "ちゃ"; m["chu"] = "ちゅ"; m["cho"] = "ちょ"; m["che"] = "ちぇ"
            m["sha"] = "しゃ"; m["shu"] = "しゅ"; m["sho"] = "しょ"; m["she"] = "しぇ"
            m["ja"] = "じゃ"; m["ju"] = "じゅ"; m["jo"] = "じょ"; m["je"] = "じぇ"
            m["fa"] = "ふぁ"; m["fi"] = "ふぃ"; m["fe"] = "ふぇ"; m["fo"] = "ふぉ"
            m["thi"] = "てぃ"; m["dhi"] = "でぃ"; m["tsa"] = "つぁ"
            m["va"] = "ゔぁ"; m["vi"] = "ゔぃ"; m["vu"] = "ゔ"; m["ve"] = "ゔぇ"; m["vo"] = "ゔぉ"
            // yōon: kya, gya, nya, hya, mya, rya, bya, pya  (+ sy, zy, ty, dy)
            val ycons = mapOf(
                "k" to "き", "g" to "ぎ", "n" to "に", "h" to "ひ", "m" to "み", "r" to "り",
                "b" to "び", "p" to "ぴ", "s" to "し", "z" to "じ", "t" to "ち", "d" to "ぢ"
            )
            for ((c, base) in ycons) {
                m[c + "ya"] = base + "ゃ"; m[c + "yu"] = base + "ゅ"; m[c + "yo"] = base + "ょ"
            }
            // kana pequeños
            for (pre in listOf("x", "l")) {
                for (v in vowels.indices) m[pre + vowels[v]] = "ぁぃぅぇぉ"[v].toString()
                m[pre + "ya"] = "ゃ"; m[pre + "yu"] = "ゅ"; m[pre + "yo"] = "ょ"
                m[pre + "tsu"] = "っ"; m[pre + "tu"] = "っ"; m[pre + "wa"] = "ゎ"
            }
            m["-"] = "ー"; m[","] = "、"; m["."] = "。"; m["?"] = "？"; m["!"] = "！"
            return m
        }

        fun toKatakana(s: String): String {
            val sb = StringBuilder()
            for (ch in s) {
                if (ch in 'ぁ'..'ゖ') sb.append((ch.code + 0x60).toChar()) else sb.append(ch)
            }
            return sb.toString()
        }
    }

    fun isActive(): Boolean = kana.isNotEmpty() || pending.isNotEmpty()

    fun reset() {
        kana.setLength(0); pending = ""; raw.setLength(0)
    }

    /** Texto que se muestra subrayado (kana + romaji pendiente). */
    fun composing(): String = kana.toString() + pending

    /** Texto final en hiragana ("n" suelta se vuelve ん). */
    fun hiragana(): String = kana.toString() + (if (pending == "n" || pending == "nn") "ん" else pending)

    fun feed(c: Char) {
        raw.append(c)
        pending += c.lowercaseChar()
        convert()
    }

    private fun convert() {
        var progress = true
        while (pending.isNotEmpty() && progress) {
            progress = false
            if (pending.length >= 2 && pending[0] == pending[1] && pending[0] !in "aiueon-,.?!") {
                kana.append('っ'); pending = pending.substring(1); progress = true; continue
            }
            if (pending.startsWith("n'")) {
                kana.append('ん'); pending = pending.substring(2); progress = true; continue
            }
            if (pending.startsWith("nn")) {
                if (pending.length == 2) break // esperar la siguiente letra (konnichi → こんにち)
                kana.append('ん')
                pending = if (pending[2] in "aiueoy") pending.substring(1) else pending.substring(2)
                progress = true; continue
            }
            if (pending.length >= 2 && pending[0] == 'n' && pending[1] !in "aiueoyn'") {
                kana.append('ん'); pending = pending.substring(1); progress = true; continue
            }
            var len = minOf(4, pending.length)
            while (len >= 1) {
                val v = TABLE[pending.substring(0, len)]
                if (v != null) {
                    kana.append(v); pending = pending.substring(len); progress = true
                    break
                }
                len--
            }
            if (progress) continue
            if (PREFIXES.contains(pending)) break
            kana.append(pending[0]); pending = pending.substring(1); progress = true
        }
    }

    fun backspace(): Boolean {
        if (!isActive()) return false
        if (pending.isNotEmpty()) pending = pending.substring(0, pending.length - 1)
        else kana.setLength(kana.length - 1)
        if (raw.isNotEmpty()) raw.setLength(raw.length - 1)
        return true
    }

    /** Lista de sugerencias: hiragana, kanji del diccionario, katakana y el texto en romaji. */
    fun candidates(): List<String> {
        if (!isActive()) return emptyList()
        val hira = hiragana()
        val out = LinkedHashSet<String>()
        out.add(hira)
        for ((k, v) in DICT) if (k == hira) out.addAll(v)
        var extra = 0
        for ((k, v) in DICT) {
            if (k != hira && k.startsWith(hira) && extra < 6) { out.add(v[0]); extra++ }
        }
        out.add(toKatakana(hira))
        if (raw.isNotEmpty()) out.add(raw.toString())
        return out.toList()
    }
}
