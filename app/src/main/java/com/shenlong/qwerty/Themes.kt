package com.shenlong.qwerty

import android.graphics.Color

/**
 * Temas de color.
 * mode: 0 = un solo color, 1 = multicolor (cada tecla su color), 2 = arcoíris animado.
 */
class Theme(
    val name: String,
    val accent: Int,       // color neón / de brillo
    val fill: Int,         // relleno base de tecla
    val text: Int,         // color de letra
    val special: Int,      // relleno de teclas especiales (shift, borrar, enter...)
    val panel: Int,        // fondo del teclado
    val mode: Int = 0
)

object Themes {
    private fun neon(name: String, accent: Int, mode: Int = 0): Theme = Theme(
        name, accent,
        KeyStyles.mix(accent, Color.BLACK, 0.90f), Color.WHITE,
        KeyStyles.mix(accent, Color.BLACK, 0.78f), KeyStyles.mix(accent, Color.BLACK, 0.96f), mode
    )

    private fun light(name: String, accent: Int, bg: Int): Theme = Theme(
        name, accent,
        KeyStyles.mix(bg, Color.WHITE, 0.65f), 0xFF1B2433.toInt(),
        KeyStyles.mix(bg, accent, 0.30f), bg
    )

    private val BASE = listOf(
        Theme("Neón cian", 0xFF00E5FF.toInt(), 0xFF0B1B33.toInt(), 0xFFFFFFFF.toInt(), 0xFF12315A.toInt(), 0xFF050B18.toInt()),
        Theme("Neón rosa", 0xFFFF2BD6.toInt(), 0xFF1E0A24.toInt(), 0xFFFFFFFF.toInt(), 0xFF3B1145.toInt(), 0xFF0E0412.toInt()),
        Theme("Neón verde", 0xFF39FF14.toInt(), 0xFF0A1F0C.toInt(), 0xFFFFFFFF.toInt(), 0xFF123A14.toInt(), 0xFF040D05.toInt()),
        Theme("Neón morado", 0xFFB44CFF.toInt(), 0xFF170B2B.toInt(), 0xFFFFFFFF.toInt(), 0xFF2D1552.toInt(), 0xFF090413.toInt()),
        Theme("Neón naranja", 0xFFFF8A00.toInt(), 0xFF241203.toInt(), 0xFFFFFFFF.toInt(), 0xFF45240A.toInt(), 0xFF0E0701.toInt()),
        Theme("Neón amarillo", 0xFFFFE600.toInt(), 0xFF211E04.toInt(), 0xFFFFFFFF.toInt(), 0xFF403A08.toInt(), 0xFF0D0C02.toInt()),
        Theme("Neón rojo", 0xFFFF2D55.toInt(), 0xFF240810.toInt(), 0xFFFFFFFF.toInt(), 0xFF45101F.toInt(), 0xFF0E0307.toInt()),
        Theme("Azul eléctrico", 0xFF2D7BFF.toInt(), 0xFF0A1530.toInt(), 0xFFFFFFFF.toInt(), 0xFF14285A.toInt(), 0xFF050A18.toInt()),
        Theme("Multicolor neón", 0xFFFFFFFF.toInt(), 0xFF101018.toInt(), 0xFFFFFFFF.toInt(), 0xFF22222E.toInt(), 0xFF07070C.toInt(), 1),
        Theme("Arcoíris animado", 0xFFFFFFFF.toInt(), 0xFF101018.toInt(), 0xFFFFFFFF.toInt(), 0xFF22222E.toInt(), 0xFF07070C.toInt(), 2),
        Theme("Shenlong (jade y oro)", 0xFFFFC83D.toInt(), 0xFF07262B.toInt(), 0xFFFFF3C4.toInt(), 0xFF0E4A4A.toInt(), 0xFF031418.toInt()),
        Theme("Hielo (claro)", 0xFF3B82F6.toInt(), 0xFFEAF2FF.toInt(), 0xFF10224A.toInt(), 0xFFB9D3FF.toInt(), 0xFFCFE0FA.toInt()),
        Theme("AMOLED oscuro", 0xFFBBBBBB.toInt(), 0xFF141414.toInt(), 0xFFEEEEEE.toInt(), 0xFF262626.toInt(), 0xFF000000.toInt()),
        Theme("Caramelo pastel", 0xFFFF9AC8.toInt(), 0xFF2A1F3D.toInt(), 0xFFFFFFFF.toInt(), 0xFF40305E.toInt(), 0xFF150F22.toInt(), 1)
    )

    /** 30 temas nuevos (versión 1.1.1). */
    private val EXTRA = listOf(
        neon("Neón turquesa", 0xFF1DE9B6.toInt()),
        neon("Neón lima", 0xFFC6FF00.toInt()),
        neon("Neón fucsia", 0xFFFF40FF.toInt()),
        neon("Neón cielo", 0xFF40C4FF.toInt()),
        neon("Neón coral", 0xFFFF6E6E.toInt()),
        neon("Neón menta", 0xFF69F0AE.toInt()),
        neon("Neón violeta", 0xFF7C4DFF.toInt()),
        neon("Neón dorado", 0xFFFFD740.toInt()),
        neon("Neón hielo", 0xFFB3E5FC.toInt()),
        neon("Cyberpunk", 0xFFFF2BD6.toInt(), 1),
        Theme("Matrix", 0xFF00FF41.toInt(), 0xFF021A06.toInt(), 0xFF00FF41.toInt(), 0xFF053A10.toInt(), 0xFF000A02.toInt()),
        neon("Retro 80s", 0xFFFF71CE.toInt(), 1),
        neon("Galaxia", 0xFF9D7CFF.toInt(), 1),
        neon("Aurora boreal", 0xFF2DE0C0.toInt(), 1),
        neon("Atardecer", 0xFFFF7043.toInt()),
        neon("Océano", 0xFF00ACC1.toInt()),
        neon("Bosque", 0xFF66BB6A.toInt()),
        neon("Lava", 0xFFFF3D00.toInt()),
        neon("Sakura", 0xFFF8BBD0.toInt()),
        neon("Desierto", 0xFFFFB74D.toInt()),
        neon("Medianoche", 0xFF5C6BFF.toInt()),
        neon("Esmeralda", 0xFF00E676.toInt()),
        neon("Rubí", 0xFFE91E63.toInt()),
        neon("Zafiro", 0xFF2979FF.toInt()),
        Theme("Chocolate", 0xFFD7A86E.toInt(), 0xFF2B1A12.toInt(), 0xFFFFE9D0.toInt(), 0xFF4A2E20.toInt(), 0xFF160C08.toInt()),
        Theme("Vino", 0xFFE0457B.toInt(), 0xFF2A0F1B.toInt(), 0xFFFFE3EC.toInt(), 0xFF4A1830.toInt(), 0xFF14060D.toInt()),
        neon("Algodón de azúcar", 0xFF9AD8FF.toInt(), 1),
        light("Menta clara", 0xFF10B981.toInt(), 0xFFCFF2E4.toInt()),
        light("Rosa claro", 0xFFEC4899.toInt(), 0xFFFAD4E6.toInt()),
        light("Cielo claro", 0xFF0EA5E9.toInt(), 0xFFCDEBFA.toInt())
    )

    val ALL: List<Theme> = BASE + EXTRA

    /** Color de tono [hue] 0..360 con brillo alto, para multicolor y arcoíris. */
    fun hue(h: Float): Int = Color.HSVToColor(floatArrayOf(((h % 360f) + 360f) % 360f, 0.85f, 1f))
}
