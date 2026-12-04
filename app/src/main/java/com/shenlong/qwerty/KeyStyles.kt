package com.shenlong.qwerty

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.SweepGradient

/** Los 20 estilos de botón. Todo se dibuja por código (sin imágenes). */
object KeyStyles {
    private const val BASE_COUNT = 20

    private val BASE_NAMES = listOf(
        "Plano redondeado", "Cristal", "Neón contorno", "Neón relleno", "3D",
        "Degradado", "Burbuja", "Cuadrado", "Píldora", "Teclado retro",
        "Minimal", "Hexágono", "Chip con barra", "Doble borde", "Sombra suave",
        "Pixel 8-bit", "Línea inferior", "Borde arcoíris", "Metal", "Círculo"
    )

    /**
     * Estilos 21-50 (versión 1.1.1), definidos por parámetros:
     * shape: 0 redondeado, 1/2/9 esquinas cortadas, 3 boleto, 4 hoja, 5 píldora, 6 cuadrado, 7 muy redondo, 8 enorme
     * fillMode: 0 plano, 1 degradado vertical, 2 diagonal, 3 horizontal, 4 radial, 5 arcoíris, 6 cristal, 7 dos tonos, 8 sin relleno
     * border: 0 ninguno, 1 fino, 2 grueso, 3 doble, 4 punteado, 5 neón, 6 arcoíris, 7 oscuro
     * effect: 0 ninguno, 1 sombra suave, 2 sombra dura, 3 profundidad 3D, 4 cinta superior, 5 barra inferior,
     *         6 puntos en esquinas, 7 brillo, 8 hundido, 9 líneas de escaneo, 10 esquinas de marco, 11 relieve, 12 resplandor
     */
    private class XS(val name: String, val shape: Int, val fillMode: Int, val border: Int, val effect: Int)

    private val EXTRA = listOf(
        XS("Octágono", 2, 0, 1, 0),
        XS("Esquinas cortadas", 1, 1, 1, 0),
        XS("Boleto", 3, 0, 1, 0),
        XS("Hoja", 4, 1, 1, 0),
        XS("Neón doble", 0, 0, 3, 0),
        XS("Neón punteado", 0, 0, 4, 0),
        XS("Cristal oscuro", 0, 6, 7, 7),
        XS("Degradado diagonal", 0, 2, 0, 1),
        XS("Degradado neón", 0, 3, 1, 0),
        XS("Relieve", 0, 1, 0, 11),
        XS("Hundido", 0, 0, 0, 8),
        XS("Borde cortado", 9, 0, 2, 0),
        XS("Borde grueso", 0, 0, 2, 0),
        XS("Sombra de color", 0, 0, 0, 12),
        XS("Cinta superior", 0, 0, 0, 4),
        XS("Puntos en esquinas", 6, 0, 1, 6),
        XS("Marco de esquinas", 6, 8, 0, 10),
        XS("Arcoíris relleno", 0, 5, 0, 0),
        XS("Aurora", 7, 2, 1, 7),
        XS("Píldora 3D", 5, 1, 0, 3),
        XS("Papel", 6, 0, 1, 2),
        XS("Caramelo", 7, 1, 0, 7),
        XS("Cuadrado punteado", 6, 0, 4, 0),
        XS("Dos tonos", 0, 7, 1, 0),
        XS("Holograma", 0, 6, 5, 9),
        XS("Sello", 5, 0, 3, 0),
        XS("Burbuja plana", 7, 0, 0, 1),
        XS("Liso grande", 8, 0, 0, 0),
        XS("Pixel con sombra", 9, 0, 1, 2),
        XS("Barra neón inferior", 0, 0, 0, 5)
    )

    val NAMES: List<String> = BASE_NAMES + EXTRA.map { it.name }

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
        if (style >= BASE_COUNT && EXTRA.isNotEmpty()) {
            return drawExtra(cv, EXTRA[(style - BASE_COUNT).coerceIn(0, EXTRA.size - 1)], r, pressed, fill, accent, alpha)
        }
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

    // ---------------------------------------------------------------- estilos 21-50

    private val xPath = Path()
    private val xTmp = Path()
    private val xRect = RectF()
    private val xIn = RectF()

    private fun shaderP(sh: Shader) {
        p.style = Paint.Style.FILL; p.shader = sh; p.color = Color.WHITE
    }

    private fun chamfer(pt: Path, r: RectF, c: Float) {
        pt.moveTo(r.left + c, r.top); pt.lineTo(r.right - c, r.top); pt.lineTo(r.right, r.top + c)
        pt.lineTo(r.right, r.bottom - c); pt.lineTo(r.right - c, r.bottom); pt.lineTo(r.left + c, r.bottom)
        pt.lineTo(r.left, r.bottom - c); pt.lineTo(r.left, r.top + c); pt.close()
    }

    /** Construye la silueta de la tecla (reutiliza un único Path). */
    private fun shapePath(shape: Int, r: RectF): Path {
        val m = minOf(r.width(), r.height())
        val pt = xPath
        pt.reset()
        when (shape) {
            1 -> chamfer(pt, r, m * 0.28f)
            2 -> chamfer(pt, r, m * 0.32f)
            9 -> chamfer(pt, r, m * 0.12f)
            3 -> {
                pt.addRoundRect(r, m * 0.2f, m * 0.2f, Path.Direction.CW)
                xTmp.reset(); xTmp.addCircle(r.left, r.centerY(), m * 0.16f, Path.Direction.CW)
                pt.op(xTmp, Path.Op.DIFFERENCE)
                xTmp.reset(); xTmp.addCircle(r.right, r.centerY(), m * 0.16f, Path.Direction.CW)
                pt.op(xTmp, Path.Op.DIFFERENCE)
            }
            4 -> {
                val b = m * 0.5f
                val s = m * 0.1f
                pt.addRoundRect(r, floatArrayOf(b, b, s, s, b, b, s, s), Path.Direction.CW)
            }
            5 -> pt.addRoundRect(r, r.height() / 2f, r.height() / 2f, Path.Direction.CW)
            6 -> pt.addRoundRect(r, 2f * d, 2f * d, Path.Direction.CW)
            7 -> pt.addRoundRect(r, m * 0.38f, m * 0.38f, Path.Direction.CW)
            8 -> pt.addRoundRect(r, m * 0.5f, m * 0.5f, Path.Direction.CW)
            else -> pt.addRoundRect(r, m * 0.24f, m * 0.24f, Path.Direction.CW)
        }
        return pt
    }

    private fun drawExtra(cv: Canvas, s: XS, r0: RectF, pressed: Boolean, fill: Int, accent: Int, alpha: Float): Float {
        val base = if (pressed) mix(fill, accent, 0.45f) else fill
        val depth = 3.5f * d
        var dy = 0f
        xRect.set(r0)
        if (s.effect == 3) xRect.bottom -= depth
        val r = xRect
        val w = r.width()
        val h = r.height()
        val m = minOf(w, h)
        val cx = r.centerX()
        val cy = r.centerY()
        val path0 = shapePath(s.shape, r)

        // ---- efectos que van detrás
        when (s.effect) {
            1 -> for (i in 3 downTo 1) {
                cv.save(); cv.translate(0f, i * 1.1f * d); fillP(Color.argb(30, 0, 0, 0)); cv.drawPath(path0, p); cv.restore()
            }
            2 -> {
                cv.save(); cv.translate(2.5f * d, 2.5f * d)
                fillP(withAlpha(mix(accent, Color.BLACK, 0.55f), 0.95f)); cv.drawPath(path0, p); cv.restore()
            }
            12 -> for (i in 3 downTo 1) {
                cv.save(); cv.translate(0f, i * 1.6f * d); fillP(withAlpha(accent, 0.13f)); cv.drawPath(path0, p); cv.restore()
            }
            3 -> {
                cv.save(); cv.translate(0f, depth)
                fillP(withAlpha(mix(base, Color.BLACK, 0.5f), alpha)); cv.drawPath(path0, p); cv.restore()
                dy = -depth / 2f
            }
        }

        // ---- relleno
        when (s.fillMode) {
            0, 7, 6 -> fillP(withAlpha(if (s.fillMode == 6) mix(base, Color.WHITE, 0.15f) else base,
                if (s.fillMode == 6) alpha * 0.5f else alpha))
            1 -> shaderP(LinearGradient(0f, r.top, 0f, r.bottom,
                withAlpha(mix(base, Color.WHITE, 0.25f), alpha), withAlpha(mix(base, Color.BLACK, 0.28f), alpha), Shader.TileMode.CLAMP))
            2 -> shaderP(LinearGradient(r.left, r.top, r.right, r.bottom,
                withAlpha(mix(base, accent, 0.5f), alpha), withAlpha(mix(base, Color.BLACK, 0.25f), alpha), Shader.TileMode.CLAMP))
            3 -> shaderP(LinearGradient(r.left, 0f, r.right, 0f,
                withAlpha(mix(base, accent, 0.55f), alpha), withAlpha(base, alpha), Shader.TileMode.CLAMP))
            4 -> shaderP(RadialGradient(cx, cy, maxOf(w, h) * 0.7f,
                withAlpha(mix(base, accent, 0.55f), alpha), withAlpha(base, alpha), Shader.TileMode.CLAMP))
            5 -> shaderP(SweepGradient(cx, cy, IntArray(RAINBOW.size) { withAlpha(mix(RAINBOW[it], base, 0.5f), alpha) }, null))
        }
        if (s.fillMode != 8) {
            cv.drawPath(path0, p)
        } else if (pressed) {
            fillP(withAlpha(accent, 0.25f)); cv.drawPath(path0, p)
        }
        p.shader = null

        // ---- detalles recortados a la silueta (antes del borde, porque el borde doble reconstruye el Path)
        when {
            s.fillMode == 7 -> {
                cv.save(); cv.clipPath(path0)
                fillP(withAlpha(mix(base, accent, 0.35f), alpha)); cv.drawRect(r.left, r.top, r.right, cy, p)
                cv.restore()
            }
            s.fillMode == 6 -> {
                cv.save(); cv.clipPath(path0)
                fillP(Color.argb(if (pressed) 22 else 42, 255, 255, 255)); cv.drawRect(r.left, r.top, r.right, r.top + h * 0.48f, p)
                cv.restore()
            }
        }
        when (s.effect) {
            4 -> {
                cv.save(); cv.clipPath(path0)
                fillP(accent); cv.drawRect(r.left, r.top, r.right, r.top + 4f * d, p)
                cv.restore(); dy = 1.5f * d
            }
            8 -> {
                cv.save(); cv.clipPath(path0)
                fillP(Color.argb(70, 0, 0, 0))
                cv.drawRect(r.left, r.top, r.right, r.top + 3f * d, p)
                cv.drawRect(r.left, r.top, r.left + 2.5f * d, r.bottom, p)
                cv.restore()
            }
            9 -> {
                cv.save(); cv.clipPath(path0)
                strokeP(Color.argb(30, 255, 255, 255), 1f * d)
                var y = r.top + 2f * d
                while (y < r.bottom) {
                    cv.drawLine(r.left, y, r.right, y, p); y += 3f * d
                }
                cv.restore()
            }
        }

        // ---- borde
        when (s.border) {
            1 -> { strokeP(withAlpha(accent, 0.9f), 1.4f * d); cv.drawPath(path0, p) }
            2 -> { strokeP(accent, 2.6f * d); cv.drawPath(path0, p) }
            3 -> {
                strokeP(accent, 1.6f * d); cv.drawPath(path0, p)
                xIn.set(r.left + 3.6f * d, r.top + 3.6f * d, r.right - 3.6f * d, r.bottom - 3.6f * d)
                strokeP(Color.argb(110, 255, 255, 255), 1f * d); cv.drawPath(shapePath(s.shape, xIn), p)
            }
            4 -> {
                p.pathEffect = DashPathEffect(floatArrayOf(5f * d, 4f * d), 0f)
                strokeP(accent, 1.7f * d); cv.drawPath(path0, p)
                p.pathEffect = null
            }
            5 -> {
                for (i in 3 downTo 1) {
                    strokeP(withAlpha(accent, 0.12f + 0.05f * (3 - i)), 1.4f * d + i * 1.8f * d); cv.drawPath(path0, p)
                }
                strokeP(if (pressed) Color.WHITE else accent, 1.6f * d); cv.drawPath(path0, p)
            }
            6 -> {
                p.style = Paint.Style.STROKE; p.strokeWidth = 2f * d
                p.shader = SweepGradient(cx, cy, RAINBOW, null); p.color = Color.WHITE
                cv.drawPath(path0, p); p.shader = null
            }
            7 -> { strokeP(withAlpha(mix(base, Color.BLACK, 0.6f), 0.9f), 1f * d); cv.drawPath(path0, p) }
        }

        // ---- efectos que van encima (no usan el Path)
        when (s.effect) {
            5 -> {
                xIn.set(r.left + 6f * d, r.bottom - 5f * d, r.right - 6f * d, r.bottom - 2.6f * d)
                fillP(accent); cv.drawRoundRect(xIn, 2f * d, 2f * d, p); dy = -1.5f * d
            }
            6 -> {
                fillP(accent)
                val o = 4.5f * d
                val rr = 1.5f * d
                cv.drawCircle(r.left + o, r.top + o, rr, p); cv.drawCircle(r.right - o, r.top + o, rr, p)
                cv.drawCircle(r.left + o, r.bottom - o, rr, p); cv.drawCircle(r.right - o, r.bottom - o, rr, p)
            }
            7 -> {
                xIn.set(r.left + 3f * d, r.top + 2f * d, r.right - 3f * d, r.top + h * 0.42f)
                fillP(Color.argb(if (pressed) 25 else 55, 255, 255, 255)); cv.drawRoundRect(xIn, m * 0.2f, m * 0.2f, p)
            }
            10 -> {
                strokeP(accent, 1.8f * d)
                val len = m * 0.3f
                cv.drawLine(r.left, r.top, r.left + len, r.top, p); cv.drawLine(r.left, r.top, r.left, r.top + len, p)
                cv.drawLine(r.right, r.top, r.right - len, r.top, p); cv.drawLine(r.right, r.top, r.right, r.top + len, p)
                cv.drawLine(r.left, r.bottom, r.left + len, r.bottom, p); cv.drawLine(r.left, r.bottom, r.left, r.bottom - len, p)
                cv.drawLine(r.right, r.bottom, r.right - len, r.bottom, p); cv.drawLine(r.right, r.bottom, r.right, r.bottom - len, p)
            }
            11 -> {
                val o = 1f * d
                val k = m * 0.2f
                strokeP(Color.argb(130, 255, 255, 255), 1.5f * d)
                cv.drawLine(r.left + k, r.top + o, r.right - k, r.top + o, p)
                cv.drawLine(r.left + o, r.top + k, r.left + o, r.bottom - k, p)
                strokeP(Color.argb(120, 0, 0, 0), 1.5f * d)
                cv.drawLine(r.left + k, r.bottom - o, r.right - k, r.bottom - o, p)
                cv.drawLine(r.right - o, r.top + k, r.right - o, r.bottom - k, p)
            }
        }
        p.shader = null
        p.pathEffect = null
        return dy
    }
}
