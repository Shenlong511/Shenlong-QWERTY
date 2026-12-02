package com.shenlong.qwerty

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.SweepGradient

/** Los 20 estilos de botón. Todo se dibuja por código (sin imágenes). */
object KeyStyles {
    val NAMES = listOf(
        "Plano redondeado", "Cristal", "Neón contorno", "Neón relleno", "3D",
        "Degradado", "Burbuja", "Cuadrado", "Píldora", "Teclado retro",
        "Minimal", "Hexágono", "Chip con barra", "Doble borde", "Sombra suave",
        "Pixel 8-bit", "Línea inferior", "Borde arcoíris", "Metal", "Círculo"
    )

    /** Densidad de pantalla; la asigna la vista antes de dibujar. */
    var d = 1f

    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private val t = RectF()
    private val RAINBOW = intArrayOf(
        0xFFFF3B3B.toInt(), 0xFFFFC53B.toInt(), 0xFF3BFF6B.toInt(), 0xFF3BD0FF.toInt(),
        0xFFB43BFF.toInt(), 0xFFFF3B9A.toInt(), 0xFFFF3B3B.toInt()
    )

    fun mix(a: Int, b: Int, k: Float): Int {
        val ik = 1f - k
        return Color.argb(
            (Color.alpha(a) * ik + Color.alpha(b) * k).toInt(),
            (Color.red(a) * ik + Color.red(b) * k).toInt(),
            (Color.green(a) * ik + Color.green(b) * k).toInt(),
            (Color.blue(a) * ik + Color.blue(b) * k).toInt()
        )
    }

    fun withAlpha(c: Int, a: Float): Int =
        Color.argb((Color.alpha(c) * a.coerceIn(0f, 1f)).toInt(), Color.red(c), Color.green(c), Color.blue(c))

    private fun fillP(c: Int) {
        p.shader = null; p.style = Paint.Style.FILL; p.color = c
    }

    private fun strokeP(c: Int, w: Float) {
        p.shader = null; p.style = Paint.Style.STROKE; p.color = c; p.strokeWidth = w
    }

    private fun glow(cv: Canvas, r: RectF, rad: Float, color: Int, w: Float) {
        for (i in 4 downTo 1) {
            strokeP(withAlpha(color, 0.10f + 0.03f * (4 - i)), w + i * 1.6f * d)
            cv.drawRoundRect(r, rad + i * 0.6f * d, rad + i * 0.6f * d, p)
        }
    }

    /**
     * Dibuja una tecla. Devuelve el desplazamiento vertical (px) que debe aplicarse a la letra
     * para que quede centrada sobre la cara de la tecla.
     */
    fun draw(cv: Canvas, style: Int, r: RectF, pressed: Boolean, fill: Int, accent: Int, alpha: Float): Float {
        val w = r.width()
        val h = r.height()
        val base = if (pressed) mix(fill, accent, 0.45f) else fill
        val f = withAlpha(base, alpha)
        val rad = minOf(w, h) * 0.24f
        var dy = 0f
        when (style) {
            0 -> {
                fillP(f); cv.drawRoundRect(r, rad, rad, p)
            }
            1 -> { // cristal
                fillP(withAlpha(mix(base, Color.WHITE, 0.18f), alpha * 0.55f)); cv.drawRoundRect(r, rad, rad, p)
                t.set(r.left + 2 * d, r.top + 2 * d, r.right - 2 * d, r.top + h * 0.45f)
                fillP(Color.argb(if (pressed) 20 else 45, 255, 255, 255)); cv.drawRoundRect(t, rad * 0.8f, rad * 0.8f, p)
                strokeP(Color.argb(150, 255, 255, 255), 1.2f * d); cv.drawRoundRect(r, rad, rad, p)
            }
            2 -> { // neón contorno
                fillP(withAlpha(base, alpha)); cv.drawRoundRect(r, rad, rad, p)
                glow(cv, r, rad, accent, 1.4f * d)
                strokeP(if (pressed) Color.WHITE else accent, 1.8f * d); cv.drawRoundRect(r, rad, rad, p)
            }
            3 -> { // neón relleno
                fillP(withAlpha(mix(base, accent, 0.30f), alpha)); cv.drawRoundRect(r, rad, rad, p)
                glow(cv, r, rad, accent, 2f * d)
                strokeP(accent, 2f * d); cv.drawRoundRect(r, rad, rad, p)
            }
            4 -> { // 3D
                val depth = 3.5f * d
                t.set(r.left, r.top + depth, r.right, r.bottom)
                fillP(withAlpha(mix(base, Color.BLACK, 0.5f), alpha)); cv.drawRoundRect(t, rad, rad, p)
                val off = if (pressed) depth * 0.7f else 0f
                t.set(r.left, r.top + off, r.right, r.bottom - depth + off)
                fillP(f); cv.drawRoundRect(t, rad, rad, p)
                strokeP(withAlpha(mix(base, Color.WHITE, 0.35f), alpha), 1f * d); cv.drawRoundRect(t, rad, rad, p)
                dy = (-depth / 2f) + off
            }
            5 -> { // degradado
                p.style = Paint.Style.FILL
                p.shader = LinearGradient(
                    0f, r.top, 0f, r.bottom,
                    withAlpha(mix(base, Color.WHITE, 0.28f), alpha), withAlpha(mix(base, Color.BLACK, 0.3f), alpha),
                    Shader.TileMode.CLAMP
                )
                cv.drawRoundRect(r, rad, rad, p)
                strokeP(withAlpha(accent, 0.5f), 1f * d); cv.drawRoundRect(r, rad, rad, p)
            }
            6 -> { // burbuja
                p.style = Paint.Style.FILL
                p.shader = RadialGradient(
                    r.left + w * 0.35f, r.top + h * 0.3f, maxOf(w, h) * 0.75f,
                    withAlpha(mix(base, Color.WHITE, 0.45f), alpha), withAlpha(mix(base, accent, 0.25f), alpha),
                    Shader.TileMode.CLAMP
                )
                cv.drawOval(r, p)
                p.shader = null
                t.set(r.left + w * 0.2f, r.top + h * 0.12f, r.left + w * 0.55f, r.top + h * 0.38f)
                fillP(Color.argb(110, 255, 255, 255)); cv.drawOval(t, p)
                strokeP(withAlpha(accent, 0.8f), 1.2f * d); cv.drawOval(r, p)
            }
            7 -> { // cuadrado
                fillP(f); cv.drawRoundRect(r, 2f * d, 2f * d, p)
                strokeP(withAlpha(accent, 0.55f), 1f * d); cv.drawRoundRect(r, 2f * d, 2f * d, p)
            }
            8 -> { // píldora
                val rr = h / 2f
                fillP(f); cv.drawRoundRect(r, rr, rr, p)
                strokeP(withAlpha(accent, 0.6f), 1f * d); cv.drawRoundRect(r, rr, rr, p)
            }
            9 -> { // retro
                fillP(withAlpha(mix(base, Color.BLACK, 0.45f), alpha)); cv.drawRoundRect(r, 4 * d, 4 * d, p)
                t.set(r.left + 3 * d, r.top + 2.5f * d, r.right - 3 * d, r.bottom - 4.5f * d)
                fillP(f); cv.drawRoundRect(t, 3 * d, 3 * d, p)
                strokeP(withAlpha(mix(base, Color.WHITE, 0.4f), alpha), 1f * d); cv.drawRoundRect(t, 3 * d, 3 * d, p)
                dy = -1f * d
            }
            10 -> { // minimal
                if (pressed) {
                    fillP(withAlpha(mix(base, accent, 0.5f), 0.5f)); cv.drawRoundRect(r, rad, rad, p)
                }
            }
            11 -> { // hexágono
                val cy = r.centerY()
                val k = w * 0.2f
                path.reset()
                path.moveTo(r.left + k, r.top); path.lineTo(r.right - k, r.top)
                path.lineTo(r.right, cy); path.lineTo(r.right - k, r.bottom)
                path.lineTo(r.left + k, r.bottom); path.lineTo(r.left, cy); path.close()
                fillP(f); cv.drawPath(path, p)
                strokeP(accent, 1.6f * d); cv.drawPath(path, p)
            }
            12 -> { // chip con barra
                fillP(f); cv.drawRoundRect(r, rad, rad, p)
                t.set(r.left + 3 * d, r.top + 5 * d, r.left + 6 * d, r.bottom - 5 * d)
                fillP(accent); cv.drawRoundRect(t, 2 * d, 2 * d, p)
            }
            13 -> { // doble borde
                fillP(f); cv.drawRoundRect(r, rad, rad, p)
                strokeP(accent, 1.6f * d); cv.drawRoundRect(r, rad, rad, p)
                t.set(r.left + 3.5f * d, r.top + 3.5f * d, r.right - 3.5f * d, r.bottom - 3.5f * d)
                strokeP(Color.argb(90, 255, 255, 255), 1f * d); cv.drawRoundRect(t, rad * 0.7f, rad * 0.7f, p)
            }
            14 -> { // sombra suave
                for (i in 3 downTo 1) {
                    t.set(r.left + i * 0.4f * d, r.top + i * 1.1f * d, r.right - i * 0.4f * d, r.bottom + i * 0.9f * d)
                    fillP(Color.argb(28, 0, 0, 0)); cv.drawRoundRect(t, rad, rad, p)
                }
                fillP(f); cv.drawRoundRect(r, rad, rad, p)
            }
            15 -> { // pixel 8-bit
                val n = 3f * d
                path.reset()
                path.moveTo(r.left + n, r.top); path.lineTo(r.right - n, r.top)
                path.lineTo(r.right - n, r.top + n); path.lineTo(r.right, r.top + n)
                path.lineTo(r.right, r.bottom - n); path.lineTo(r.right - n, r.bottom - n)
                path.lineTo(r.right - n, r.bottom); path.lineTo(r.left + n, r.bottom)
                path.lineTo(r.left + n, r.bottom - n); path.lineTo(r.left, r.bottom - n)
                path.lineTo(r.left, r.top + n); path.lineTo(r.left + n, r.top + n); path.close()
                fillP(f); cv.drawPath(path, p)
                strokeP(accent, 1.5f * d); cv.drawPath(path, p)
            }
            16 -> { // línea inferior
                fillP(withAlpha(base, alpha * 0.8f)); cv.drawRoundRect(r, rad, rad, p)
                t.set(r.left + 5 * d, r.bottom - 4.5f * d, r.right - 5 * d, r.bottom - 2 * d)
                fillP(accent); cv.drawRoundRect(t, 2 * d, 2 * d, p)
                dy = -1.5f * d
            }
            17 -> { // borde arcoíris
                fillP(f); cv.drawRoundRect(r, rad, rad, p)
                p.shader = SweepGradient(r.centerX(), r.centerY(), RAINBOW, null)
                p.style = Paint.Style.STROKE; p.strokeWidth = 2f * d
                cv.drawRoundRect(r, rad, rad, p)
                p.shader = null
            }
            18 -> { // metal
                p.style = Paint.Style.FILL
                p.shader = LinearGradient(
                    0f, r.top, 0f, r.bottom,
                    intArrayOf(
                        withAlpha(mix(base, Color.WHITE, 0.55f), alpha), withAlpha(mix(base, Color.WHITE, 0.15f), alpha),
                        withAlpha(mix(base, Color.BLACK, 0.2f), alpha), withAlpha(mix(base, Color.WHITE, 0.3f), alpha)
                    ),
                    floatArrayOf(0f, 0.48f, 0.52f, 1f), Shader.TileMode.CLAMP
                )
                cv.drawRoundRect(r, rad, rad, p)
                strokeP(withAlpha(mix(base, Color.BLACK, 0.6f), alpha), 1.2f * d); cv.drawRoundRect(r, rad, rad, p)
            }
            else -> { // 19: círculo
                if (w > h * 1.3f) {
                    // teclas anchas (espacio, shift, borrar, enter): píldora en vez de óvalo
                    val rr = h / 2f
                    fillP(f); cv.drawRoundRect(r, rr, rr, p)
                    strokeP(withAlpha(accent, 0.8f), 1.4f * d); cv.drawRoundRect(r, rr, rr, p)
                } else {
                    val s = minOf(w, h)
                    t.set(r.centerX() - s / 2, r.centerY() - s / 2, r.centerX() + s / 2, r.centerY() + s / 2)
                    fillP(f); cv.drawOval(t, p)
                    strokeP(withAlpha(accent, 0.8f), 1.4f * d); cv.drawOval(t, p)
                }
            }
        }
        p.shader = null
        return dy
    }
}
