package com.shenlong.qwerty

import java.text.Normalizer

/**
 * Estilos para el TEXTO QUE SE ESCRIBE en otras apps.
 *
 * Android no deja que un teclado cambie la fuente de otra app, así que se envían letras Unicode
 * con forma de negrita, cursiva, Courier, etc. (por ejemplo 𝐇𝐨𝐥𝐚, 𝘏𝘰𝘭𝘢, 𝙷𝚘𝚕𝚊). Se ven así en casi todas
 * las apps de chat y redes sociales. Solo afecta letras A-Z y números (los acentos se conservan).
 * Sin dependencias de Android.
 */
object TextStyles {
    class S(val name: String, val fn: (Char) -> String?)

    private fun cp(i: Int): String = String(Character.toChars(i))

    /** Bloque "Mathematical Alphanumeric Symbols" con posibles huecos en Letterlike Symbols. */
    private fun math(upper: Int, lower: Int, digit: Int = 0, holes: Map<Char, Int> = emptyMap()): (Char) -> String? =
        { c ->
            when (c) {
                in 'A'..'Z' -> cp(holes[c] ?: (upper + (c - 'A')))
                in 'a'..'z' -> cp(holes[c] ?: (lower + (c - 'a')))
                in '0'..'9' -> if (digit > 0) cp(digit + (c - '0')) else null
                else -> null
            }
        }

    private val ITALIC_HOLES = mapOf('h' to 0x210E)
    private val SCRIPT_HOLES = mapOf(
        'B' to 0x212C, 'E' to 0x2130, 'F' to 0x2131, 'H' to 0x210B, 'I' to 0x2110, 'L' to 0x2112,
        'M' to 0x2133, 'R' to 0x211B, 'e' to 0x212F, 'g' to 0x210A, 'o' to 0x2134
    )
    private val FRAKTUR_HOLES = mapOf('C' to 0x212D, 'H' to 0x210C, 'I' to 0x2111, 'R' to 0x211C, 'Z' to 0x2128)
    private val DOUBLE_HOLES = mapOf(
        'C' to 0x2102, 'H' to 0x210D, 'N' to 0x2115, 'P' to 0x2119, 'Q' to 0x211A, 'R' to 0x211D, 'Z' to 0x2124
    )

    private const val SMALL_CAPS = "ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘǫʀꜱᴛᴜᴠᴡxʏᴢ"

    val ALL: List<S> = listOf(
        S("Normal") { null },
        S("Negrita", math(0x1D400, 0x1D41A, 0x1D7CE)),
        S("Cursiva", math(0x1D434, 0x1D44E, 0, ITALIC_HOLES)),
        S("Negrita cursiva", math(0x1D468, 0x1D482)),
        S("Courier (monoespaciada)", math(0x1D670, 0x1D68A, 0x1D7F6)),
        S("Sans", math(0x1D5A0, 0x1D5BA, 0x1D7E2)),
        S("Sans negrita", math(0x1D5D4, 0x1D5EE, 0x1D7EC)),
        S("Sans cursiva", math(0x1D608, 0x1D622)),
        S("Sans negrita cursiva", math(0x1D63C, 0x1D656)),
        S("Manuscrita", math(0x1D49C, 0x1D4B6, 0, SCRIPT_HOLES)),
        S("Manuscrita negrita", math(0x1D4D0, 0x1D4EA)),
        S("Gótica", math(0x1D504, 0x1D51E, 0, FRAKTUR_HOLES)),
        S("Gótica negrita", math(0x1D56C, 0x1D586)),
        S("Doble trazo", math(0x1D538, 0x1D552, 0x1D7D8, DOUBLE_HOLES)),
        S("Círculos") { c ->
            when (c) {
                in 'A'..'Z' -> cp(0x24B6 + (c - 'A'))
                in 'a'..'z' -> cp(0x24D0 + (c - 'a'))
                in '1'..'9' -> cp(0x2460 + (c - '1'))
                '0' -> cp(0x24EA)
                else -> null
            }
        },
        S("Círculos negros") { c ->
            when (c) {
                in 'A'..'Z' -> cp(0x1F150 + (c - 'A'))
                in 'a'..'z' -> cp(0x1F150 + (c - 'a'))
                in '1'..'9' -> cp(0x2776 + (c - '1'))
                '0' -> cp(0x24FF)
                else -> null
            }
        },
        S("Cuadrados") { c ->
            when (c) {
                in 'A'..'Z' -> cp(0x1F130 + (c - 'A'))
                in 'a'..'z' -> cp(0x1F130 + (c - 'a'))
                else -> null
            }
        },
        S("Cuadrados negros") { c ->
            when (c) {
                in 'A'..'Z' -> cp(0x1F170 + (c - 'A'))
                in 'a'..'z' -> cp(0x1F170 + (c - 'a'))
                else -> null
            }
        },
        S("Ancho completo") { c ->
            when (c) {
                in 'A'..'Z' -> cp(0xFF21 + (c - 'A'))
                in 'a'..'z' -> cp(0xFF41 + (c - 'a'))
                in '0'..'9' -> cp(0xFF10 + (c - '0'))
                else -> null
            }
        },
        S("Versalitas") { c -> if (c in 'a'..'z') SMALL_CAPS[c - 'a'].toString() else null }
    )

    private fun isCombining(c: Char) = c.code in 0x0300..0x036F

    /** Convierte [text] al estilo [style] (0 = sin cambios). Los acentos se conservan como marcas combinantes. */
    fun apply(style: Int, text: String): String {
        if (style <= 0 || style >= ALL.size || text.isEmpty()) return text
        val fn = ALL[style].fn
        val sb = StringBuilder()
        for (c in text) {
            if (c.code < 128) {
                sb.append(fn(c) ?: c.toString())
            } else {
                // letra acentuada: á -> a + marca combinante, y se aplica el estilo a la base
                val d = Normalizer.normalize(c.toString(), Normalizer.Form.NFD)
                if (d.length > 1 && d[0].code < 128 && d[0].isLetter() && d.substring(1).all { isCombining(it) }) {
                    sb.append(fn(d[0]) ?: d[0].toString()).append(d, 1, d.length)
                } else sb.append(c)
            }
        }
        return sb.toString()
    }

    fun labels(): List<String> = ALL.mapIndexed { i, s -> if (i == 0) s.name else apply(i, "Abc") + "  " + s.name }
}
