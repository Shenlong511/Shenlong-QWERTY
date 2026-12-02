package com.shenlong.qwerty

import android.content.Context
import android.graphics.Typeface
import java.io.File

/** Fuentes del teclado: integradas + archivos .ttf/.otf de assets/fonts + las que importes. */
object Fonts {
    class FontDef(val id: String, val name: String)

    private val builtin = listOf(
        FontDef("normal", "Normal"),
        FontDef("bold", "Negrita"),
        FontDef("italic", "Cursiva"),
        FontDef("bolditalic", "Negrita cursiva"),
        FontDef("courier", "Courier (monoespaciada)"),
        FontDef("courierbold", "Courier negrita"),
        FontDef("serif", "Serif"),
        FontDef("serifbold", "Serif negrita"),
        FontDef("serifitalic", "Serif cursiva"),
        FontDef("condensed", "Condensada"),
        FontDef("light", "Ligera"),
        FontDef("thin", "Delgada"),
        FontDef("medium", "Media"),
        FontDef("black", "Extra negrita"),
        FontDef("casual", "Casual"),
        FontDef("cursive", "Manuscrita"),
        FontDef("smallcaps", "Versalitas"),
        FontDef("serifmono", "Serif monoespaciada")
    )

    private val cache = HashMap<String, Typeface>()

    fun importedDir(ctx: Context): File = File(ctx.filesDir, "fonts").apply { mkdirs() }

    fun list(ctx: Context): List<FontDef> {
        val out = ArrayList<FontDef>(builtin)
        try {
            ctx.assets.list("fonts")?.sorted()?.forEach { n ->
                if (n.endsWith(".ttf", true) || n.endsWith(".otf", true)) out.add(FontDef("asset:$n", n.substringBeforeLast('.')))
            }
        } catch (e: Exception) {
        }
        importedDir(ctx).listFiles()?.sortedBy { it.name }?.forEach { f ->
            if (f.name.endsWith(".ttf", true) || f.name.endsWith(".otf", true)) {
                out.add(FontDef("file:${f.name}", f.name.substringBeforeLast('.') + " (importada)"))
            }
        }
        return out
    }

    fun get(ctx: Context, id: String): Typeface {
        cache[id]?.let { return it }
        val tf: Typeface = try {
            when {
                id.startsWith("asset:") -> Typeface.createFromAsset(ctx.assets, "fonts/" + id.removePrefix("asset:"))
                id.startsWith("file:") -> Typeface.createFromFile(File(importedDir(ctx), id.removePrefix("file:")))
                else -> builtinTypeface(id)
            }
        } catch (e: Exception) {
            Typeface.DEFAULT
        }
        cache[id] = tf
        return tf
    }

    private fun builtinTypeface(id: String): Typeface = when (id) {
        "bold" -> Typeface.DEFAULT_BOLD
        "italic" -> Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
        "bolditalic" -> Typeface.create(Typeface.DEFAULT, Typeface.BOLD_ITALIC)
        "courier" -> Typeface.MONOSPACE
        "courierbold" -> Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        "serif" -> Typeface.SERIF
        "serifbold" -> Typeface.create(Typeface.SERIF, Typeface.BOLD)
        "serifitalic" -> Typeface.create(Typeface.SERIF, Typeface.ITALIC)
        "condensed" -> Typeface.create("sans-serif-condensed", Typeface.NORMAL)
        "light" -> Typeface.create("sans-serif-light", Typeface.NORMAL)
        "thin" -> Typeface.create("sans-serif-thin", Typeface.NORMAL)
        "medium" -> Typeface.create("sans-serif-medium", Typeface.NORMAL)
        "black" -> Typeface.create("sans-serif-black", Typeface.NORMAL)
        "casual" -> Typeface.create("casual", Typeface.NORMAL)
        "cursive" -> Typeface.create("cursive", Typeface.NORMAL)
        "smallcaps" -> Typeface.create("sans-serif-smallcaps", Typeface.NORMAL)
        "serifmono" -> Typeface.create("serif-monospace", Typeface.NORMAL)
        else -> Typeface.DEFAULT
    }

    fun clearCache() = cache.clear()
}
