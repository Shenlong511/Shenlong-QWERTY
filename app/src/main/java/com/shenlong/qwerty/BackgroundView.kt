package com.shenlong.qwerty

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.net.Uri
import android.view.Surface
import android.view.TextureView
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView

/**
 * Fondo del teclado: imagen fija o video en bucle (sin sonido) tomados de tus archivos locales,
 * con una capa de oscurecimiento ajustable.
 */
class BackgroundView(ctx: Context) : FrameLayout(ctx) {
    private val image = ImageView(ctx).apply { scaleType = ImageView.ScaleType.CENTER_CROP }
    private val texture = TextureView(ctx)
    private val dim = View(ctx)
    private var player: MediaPlayer? = null
    private var surface: Surface? = null
    private var videoW = 0
    private var videoH = 0
    private var currentKey = ""
    private var wantVideo: Uri? = null
    private var paused = false

    init {
        addView(image, LayoutParams(-1, -1))
        addView(texture, LayoutParams(-1, -1))
        addView(dim, LayoutParams(-1, -1))
        image.visibility = GONE
        texture.visibility = GONE
        texture.surfaceTextureListener = object : TextureView.SurfaceTextureListener {
            override fun onSurfaceTextureAvailable(st: SurfaceTexture, w: Int, h: Int) {
                surface = Surface(st)
                if (wantVideo != null && !paused) startVideo()
            }

            override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, w: Int, h: Int) = fitVideo()
            override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                stopVideo()
                surface?.release(); surface = null
                return true
            }

            override fun onSurfaceTextureUpdated(st: SurfaceTexture) {}
        }
    }

    /** Aplica el fondo guardado en los ajustes. */
    fun apply(prefs: Prefs) {
        dim.setBackgroundColor(Color.argb((prefs.bgDim.coerceIn(0, 90) * 255 / 100), 0, 0, 0))
        val key = prefs.bgType + "|" + prefs.bgUri
        if (prefs.bgUri.isEmpty() || prefs.bgType.isEmpty()) {
            clear(); currentKey = ""; return
        }
        if (key == currentKey) return
        clear()
        currentKey = key
        val uri = Uri.parse(prefs.bgUri)
        if (prefs.bgType == "image") {
            val bmp = decode(uri)
            if (bmp != null) {
                image.setImageBitmap(bmp)
                image.visibility = VISIBLE
            } else currentKey = ""
        } else {
            wantVideo = uri
            texture.visibility = VISIBLE
            if (surface != null && !paused) startVideo()
        }
    }

    val hasBackground: Boolean get() = image.visibility == VISIBLE || texture.visibility == VISIBLE

    private fun clear() {
        stopVideo()
        wantVideo = null
        image.setImageDrawable(null)
        image.visibility = GONE
        texture.visibility = GONE
    }

    private fun decode(uri: Uri): Bitmap? {
        return try {
            val dm = resources.displayMetrics
            val target = maxOf(dm.widthPixels, dm.heightPixels)
            val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, o) }
            var sample = 1
            while (o.outWidth / (sample * 2) >= target && o.outHeight / (sample * 2) >= target) sample *= 2
            val o2 = BitmapFactory.Options().apply { inSampleSize = sample }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, o2) }
        } catch (e: Throwable) {
            null
        }
    }

    private fun startVideo() {
        val uri = wantVideo ?: return
        val s = surface ?: return
        stopVideo()
        try {
            val mp = MediaPlayer()
            mp.setSurface(s)
            mp.setDataSource(context, uri)
            mp.isLooping = true
            mp.setVolume(0f, 0f)
            mp.setOnVideoSizeChangedListener { _, w, h -> videoW = w; videoH = h; fitVideo() }
            mp.setOnPreparedListener { if (!paused) it.start() }
            mp.setOnErrorListener { _, _, _ -> true }
            mp.prepareAsync()
            player = mp
        } catch (e: Throwable) {
            player = null
        }
    }

    private fun stopVideo() {
        try {
            player?.release()
        } catch (e: Throwable) {
        }
        player = null
    }

    /** Escala el video para llenar la vista (recorte centrado). */
    private fun fitVideo() {
        val vw = width.toFloat(); val vh = height.toFloat()
        if (videoW == 0 || videoH == 0 || vw == 0f || vh == 0f) return
        val sx = vw / videoW; val sy = vh / videoH
        val k = maxOf(sx, sy)
        val m = Matrix()
        m.setScale(videoW * k / vw, videoH * k / vh, vw / 2f, vh / 2f)
        texture.setTransform(m)
    }

    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) {
        super.onSizeChanged(w, h, ow, oh)
        fitVideo()
    }

    /** Pausa el video cuando el teclado se oculta (ahorra batería). */
    fun pause() {
        paused = true
        try {
            player?.pause()
        } catch (e: Throwable) {
        }
    }

    fun resume() {
        paused = false
        try {
            val p = player
            if (p != null) p.start() else if (wantVideo != null && surface != null) startVideo()
        } catch (e: Throwable) {
        }
    }

    fun release() {
        stopVideo()
        wantVideo = null
    }
}
