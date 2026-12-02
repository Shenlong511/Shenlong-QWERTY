package com.shenlong.qwerty

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import java.io.File
import kotlin.random.Random

/** Reproduce los 20 sonidos sintetizados (SoundPool) y controla la vibración. */
class SoundEngine(private val ctx: Context, private val prefs: Prefs) {
    private var pool: SoundPool? = null
    private var loadedFor = -1
    private var generation = 0
    private val ids = IntArray(Synth.NOTES)
    private val ready = BooleanArray(Synth.NOTES)
    private var playAfterLoad = -1
    private val main = Handler(Looper.getMainLooper())
    private val rnd = Random(7)

    private val vibrator: Vibrator? = try {
        if (Build.VERSION.SDK_INT >= 31) {
            (ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            ctx.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
    } catch (e: Exception) {
        null
    }

    /** Carga (y genera si hace falta) el sonido elegido. Se llama en segundo plano. */
    fun prepare(soundId: Int, thenPlayNote: Int = -1) {
        if (soundId == loadedFor && pool != null) {
            if (thenPlayNote >= 0) playNote(thenPlayNote)
            return
        }
        loadedFor = soundId
        playAfterLoad = thenPlayNote
        val gen = ++generation
        release()
        val sp = try {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            SoundPool.Builder().setMaxStreams(8).setAudioAttributes(attrs).build()
        } catch (e: Exception) {
            return
        }
        pool = sp
        java.util.Arrays.fill(ready, false)
        java.util.Arrays.fill(ids, 0)
        loadedSamples.clear()
        sp.setOnLoadCompleteListener { _, sampleId, status ->
            if (status != 0 || gen != generation) return@setOnLoadCompleteListener
            loadedSamples.add(sampleId)
            for (i in ids.indices) if (ids[i] == sampleId) markReady(i)
        }
        val melodic = Synth.SOUNDS[soundId].melodic
        Thread {
            try {
                val dir = File(ctx.cacheDir, "snd_v1").apply { mkdirs() }
                val count = if (melodic) Synth.NOTES else 1
                for (n in 0 until count) {
                    if (gen != generation) return@Thread
                    val f = File(dir, "s${soundId}_$n.wav")
                    if (!f.exists() || f.length() < 100) {
                        val tmp = File(dir, "s${soundId}_$n.tmp")
                        tmp.writeBytes(Synth.toWav(Synth.render(soundId, n)))
                        tmp.renameTo(f)
                    }
                    if (gen != generation) return@Thread
                    ids[n] = sp.load(f.absolutePath, 1)
                    // la carga puede terminar antes de que se guarde el id: se revisa aquí también
                    if (loadedSamples.contains(ids[n])) markReady(n)
                }
            } catch (e: Exception) {
                // sin sonido si falla la generación
            }
        }.start()
    }

    private val loadedSamples: MutableSet<Int> = java.util.Collections.synchronizedSet(HashSet<Int>())

    private fun markReady(n: Int) {
        ready[n] = true
        val want = playAfterLoad
        if (want >= 0 && slot(want) == n) {
            playAfterLoad = -1
            main.post { playNote(want) }
        }
    }

    private fun slot(note: Int): Int =
        if (loadedFor >= 0 && Synth.SOUNDS[loadedFor].melodic) Math.floorMod(note, Synth.NOTES) else 0

    /** Reproduce la nota (0..27) del sonido actual; en sonidos no melódicos solo varía un poco el tono. */
    fun playNote(note: Int) {
        val sp = pool ?: return
        val s = slot(note)
        if (!ready[s]) return
        val v = (prefs.volume / 100f).coerceIn(0f, 1f)
        val rate = if (Synth.SOUNDS[loadedFor].melodic) 1f else 0.94f + rnd.nextFloat() * 0.14f
        sp.play(ids[s], v, v, 1, 0, rate)
    }

    /** Efecto de tecla: sonido + vibración según los ajustes. */
    fun keyFeedback(note: Int) {
        if (prefs.soundOn) {
            val id = prefs.soundId
            if (id != loadedFor || pool == null) prepare(id) else playNote(note)
        }
        if (prefs.vibrate) vibrate(prefs.vibrateMs)
    }

    fun vibrate(ms: Int) {
        val v = vibrator ?: return
        if (ms <= 0) return
        try {
            if (Build.VERSION.SDK_INT >= 26) {
                v.vibrate(VibrationEffect.createOneShot(ms.toLong(), VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(ms.toLong())
            }
        } catch (e: Exception) {
        }
    }

    fun release() {
        try {
            pool?.release()
        } catch (e: Exception) {
        }
        pool = null
    }
}
