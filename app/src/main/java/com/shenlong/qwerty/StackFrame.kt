package com.shenlong.qwerty

import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout

/**
 * FrameLayout cuya altura la define SOLO el hijo "principal" (main).
 * Los demás hijos (fondo, paneles, botón lateral) se ajustan a ese tamaño.
 *
 * Un FrameLayout normal con wrap_content crece hasta ocupar toda la pantalla en cuanto uno de sus
 * hijos es match_parent (por ejemplo el fondo), y eso hacía que el teclado tapara toda la pantalla.
 */
class StackFrame(ctx: Context) : FrameLayout(ctx) {
    var main: View? = null

    override fun onMeasure(widthSpec: Int, heightSpec: Int) {
        val m = main
        if (m == null || m.parent !== this) {
            super.onMeasure(widthSpec, heightSpec)
            return
        }
        measureChild(m, widthSpec, heightSpec)
        var w = MeasureSpec.getSize(widthSpec)
        if (w <= 0) w = m.measuredWidth
        val h = m.measuredHeight
        for (i in 0 until childCount) {
            val c = getChildAt(i)
            if (c === m || c.visibility == GONE) continue
            val lp = c.layoutParams
            c.measure(spec(lp.width, w), spec(lp.height, h))
        }
        setMeasuredDimension(w, h)
    }

    private fun spec(dim: Int, size: Int): Int = when {
        dim >= 0 -> MeasureSpec.makeMeasureSpec(dim, MeasureSpec.EXACTLY)
        dim == ViewGroup.LayoutParams.MATCH_PARENT -> MeasureSpec.makeMeasureSpec(size, MeasureSpec.EXACTLY)
        else -> MeasureSpec.makeMeasureSpec(size, MeasureSpec.AT_MOST)
    }
}
