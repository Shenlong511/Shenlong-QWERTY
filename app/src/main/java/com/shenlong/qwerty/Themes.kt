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
    val ALL = listOf(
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

    /** Color de tono [hue] 0..360 con brillo alto, para multicolor y arcoíris. */
    fun hue(h: Float): Int = Color.HSVToColor(floatArrayOf(((h % 360f) + 360f) % 360f, 0.85f, 1f))
}
