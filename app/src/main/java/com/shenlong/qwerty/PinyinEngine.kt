package com.shenlong.qwerty

/**
 * Motor de pinyin sin conexión con diccionario básico incluido. Sin Android.
 * Escribes pinyin (sin tonos); las sugerencias salen en la barra de candidatos.
 */
class PinyinEngine {
    data class Cand(val text: String, val consume: Int)

    private val buf = StringBuilder()

    companion object {
        private val DICT: Map<String, List<String>> = parse(PinyinDict.DATA)
        private val KEYS_BY_LEN: List<String> = DICT.keys.sortedByDescending { it.length }

        private fun parse(data: String): Map<String, List<String>> {
            val m = LinkedHashMap<String, List<String>>()
            for (line in data.lines()) {
                val l = line.trim()
                if (l.isEmpty()) continue
                val i = l.indexOf(' ')
                if (i < 0) continue
                val key = l.substring(0, i)
                val vals = l.substring(i + 1).split(',').map { it.trim() }.filter { it.isNotEmpty() }
                m[key] = (m[key] ?: emptyList()) + vals
            }
            return m
        }
    }

    fun isActive(): Boolean = buf.isNotEmpty()
    fun composing(): String = buf.toString()
    fun reset() = buf.setLength(0)

    fun feed(c: Char) {
        buf.append(c.lowercaseChar())
    }

    fun backspace(): Boolean {
        if (buf.isEmpty()) return false
        buf.setLength(buf.length - 1)
        return true
    }

    /** Quita de la cadena escrita las letras ya consumidas por un candidato. */
    fun consume(n: Int) {
        if (n >= buf.length) buf.setLength(0) else buf.delete(0, n)
    }

    fun candidates(): List<Cand> {
        if (buf.isEmpty()) return emptyList()
        val s = buf.toString()
        val out = ArrayList<Cand>()
        val seen = HashSet<String>()
        fun add(t: String, n: Int) {
            if (seen.add(t) && out.size < 40) out.add(Cand(t, n))
        }
        DICT[s]?.forEach { add(it, s.length) }
        // coincidencias por prefijo (palabras más largas)
        if (out.size < 12) {
            for ((k, v) in DICT) {
                if (k.length > s.length && k.startsWith(s)) {
                    for (t in v) add(t, s.length)
                    if (out.size >= 20) break
                }
            }
        }
        // primera sílaba más larga que coincida
        for (k in KEYS_BY_LEN) {
            if (k.length < s.length && s.startsWith(k)) {
                DICT[k]?.forEach { add(it, k.length) }
                break
            }
        }
        return out
    }
}
