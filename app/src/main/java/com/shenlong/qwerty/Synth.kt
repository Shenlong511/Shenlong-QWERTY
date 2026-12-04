package com.shenlong.qwerty

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/**
 * Sintetizador de los 20 sonidos del teclado. Todo se genera por código, sin archivos de audio.
 * Sin dependencias de Android.
 */
object Synth {
    const val SR = 22050

    class SoundDef(val name: String, val melodic: Boolean)

    val SOUNDS = listOf(
        SoundDef("Clic suave", false),
        SoundDef("Clic mecánico", false),
        SoundDef("Burbuja", false),
        SoundDef("Piano (nota por tecla)", true),
        SoundDef("Pollito (pío)", false),
        SoundDef("Gota de agua", false),
        SoundDef("Marimba", true),
        SoundDef("Campanita", true),
        SoundDef("Xilófono", true),
        SoundDef("Arpa", true),
        SoundDef("Láser", false),
        SoundDef("Moneda 8-bit", false),
        SoundDef("Pop", false),
        SoundDef("Madera", false),
        SoundDef("Máquina de escribir", false),
        SoundDef("Tambor", false),
        SoundDef("Rana", false),
        SoundDef("Guitarra", true),
        SoundDef("Órgano", true),
        SoundDef("Cristal", true),
        // ---- 10 sonidos nuevos (versión 1.1.1)
        SoundDef("Flauta", true),
        SoundDef("Kalimba", true),
        SoundDef("Piano eléctrico", true),
        SoundDef("Sintetizador", true),
        SoundDef("Bongó", false),
        SoundDef("Pájaro (trino)", false),
        SoundDef("Doble burbuja", false),
        SoundDef("Chasquido", false),
        SoundDef("Bip sci-fi", false),
        SoundDef("Arcade", false)
    )

    /** Número de notas distintas para sonidos melódicos (una por tecla). */
    const val NOTES = 28

    /** Frecuencia de la nota n (escala de Do mayor desde C4). */
    fun noteFreq(n: Int): Double {
        val steps = intArrayOf(0, 2, 4, 5, 7, 9, 11)
        val semis = (n / 7) * 12 + steps[n % 7]
        return 261.63 * 2.0.pow(semis / 12.0)
    }

    private fun n(sec: Double) = (sec * SR).toInt()

    private fun decay(t: Double, tau: Double) = exp(-t / tau)

    private fun finish(buf: DoubleArray, gain: Double = 0.8): ShortArray {
        var peak = 0.0
        for (v in buf) if (kotlin.math.abs(v) > peak) peak = kotlin.math.abs(v)
        val k = if (peak > 0) gain / peak else 1.0
        val out = ShortArray(buf.size)
        // fundido final de 5 ms para evitar "clics"
        val fade = n(0.005)
        for (i in buf.indices) {
            var v = buf[i] * k
            val rem = buf.size - 1 - i
            if (rem < fade) v *= rem.toDouble() / fade
            out[i] = (v.coerceIn(-1.0, 1.0) * 32767).toInt().toShort()
        }
        return out
    }

    /** Genera el sonido [id] (0..19). Para melódicos, [note] selecciona la nota 0..NOTES-1. */
    fun render(id: Int, note: Int = 0): ShortArray {
        val f = noteFreq(note.coerceIn(0, NOTES - 1))
        val rnd = Random(1234 + id)
        return when (id) {
            0 -> clickSoft(rnd)
            1 -> clack(rnd)
            2 -> bubble()
            3 -> piano(f)
            4 -> chick()
            5 -> drop()
            6 -> marimba(f)
            7 -> bell(f * 2)
            8 -> xylophone(f * 2)
            9 -> pluck(f, 0.996, 0.55)
            10 -> laser()
            11 -> coin()
            12 -> pop(rnd)
            13 -> wood()
            14 -> typewriter(rnd)
            15 -> tom()
            16 -> frog()
            17 -> pluck(f / 2, 0.998, 0.8)
            18 -> organ(f)
            19 -> glass(f * 2)
            20 -> flute(f)
            21 -> kalimba(f)
            22 -> ePiano(f)
            23 -> synthPluck(f)
            24 -> bongo()
            25 -> bird()
            26 -> doubleBubble()
            27 -> snap(rnd)
            28 -> sciFi()
            29 -> arcade()
            else -> clickSoft(rnd)
        }
    }

    private fun clickSoft(rnd: Random): ShortArray {
        val b = DoubleArray(n(0.05))
        for (i in b.indices) {
            val t = i.toDouble() / SR
            b[i] = (sin(2 * PI * 1900 * t) * decay(t, 0.006) + (rnd.nextDouble() * 2 - 1) * 0.3 * decay(t, 0.002))
        }
        return finish(b, 0.7)
    }

    private fun clack(rnd: Random): ShortArray {
        val b = DoubleArray(n(0.11))
        for (i in b.indices) {
            val t = i.toDouble() / SR
            var v = sin(2 * PI * 140 * t) * decay(t, 0.015) * 1.2
            v += (rnd.nextDouble() * 2 - 1) * decay(t, 0.003) * 0.7
            if (t > 0.045) {
                val u = t - 0.045
                v += (rnd.nextDouble() * 2 - 1) * decay(u, 0.004) * 0.5 + sin(2 * PI * 2400 * u) * decay(u, 0.005) * 0.3
            }
            b[i] = v
        }
        return finish(b, 0.8)
    }

    private fun bubble(): ShortArray {
        val b = DoubleArray(n(0.2))
        var phase = 0.0
        for (i in b.indices) {
            val t = i.toDouble() / SR
            val freq = 350 + 1100 * (1 - exp(-t / 0.035))
            phase += 2 * PI * freq / SR
            b[i] = sin(phase) * decay(t, 0.06) * (1 - exp(-t / 0.002))
        }
        return finish(b, 0.75)
    }

    private fun piano(f: Double): ShortArray {
        val len = n(0.55)
        val b = DoubleArray(len)
        val amps = doubleArrayOf(1.0, 0.55, 0.32, 0.2, 0.12, 0.07)
        for (i in 0 until len) {
            val t = i.toDouble() / SR
            var v = 0.0
            for (h in amps.indices) {
                val fr = f * (h + 1) * (1 + 0.0004 * (h + 1) * (h + 1))
                if (fr < SR / 2.2) v += amps[h] * sin(2 * PI * fr * t) * decay(t, 0.35 / (1 + 0.6 * h))
            }
            b[i] = v * (1 - exp(-t / 0.002))
        }
        return finish(b, 0.8)
    }

    private fun chick(): ShortArray {
        val b = DoubleArray(n(0.3))
        var phase = 0.0
        for (i in b.indices) {
            val t = i.toDouble() / SR
            val freq: Double
            val env: Double
            if (t < 0.085) {
                // "pi": sube rápido
                val u = t / 0.085
                freq = 2500 + 1300 * u
                env = sin(PI * u).pow(0.6)
            } else if (t in 0.1..0.27) {
                // "o": baja con vibrato
                val u = (t - 0.1) / 0.17
                freq = 3700 - 1300 * u + 120 * sin(2 * PI * 38 * t)
                env = sin(PI * u).pow(0.7) * 0.85
            } else {
                freq = 3000.0; env = 0.0
            }
            phase += 2 * PI * freq / SR
            b[i] = (sin(phase) + 0.25 * sin(2 * phase)) * env
        }
        return finish(b, 0.65)
    }

    private fun drop(): ShortArray {
        val b = DoubleArray(n(0.22))
        var phase = 0.0
        for (i in b.indices) {
            val t = i.toDouble() / SR
            val freq = 300 + 900 * exp(-t / 0.04)
            phase += 2 * PI * freq / SR
            b[i] = (sin(phase) + 0.3 * sin(2 * phase)) * decay(t, 0.07) * (1 - exp(-t / 0.001))
        }
        return finish(b, 0.75)
    }

    private fun marimba(f: Double): ShortArray {
        val b = DoubleArray(n(0.4))
        for (i in b.indices) {
            val t = i.toDouble() / SR
            val v = sin(2 * PI * f * t) * decay(t, 0.18) + 0.45 * sin(2 * PI * f * 4 * t) * decay(t, 0.03)
            b[i] = v * (1 - exp(-t / 0.001))
        }
        return finish(b, 0.8)
    }

    private fun bell(f: Double): ShortArray {
        val b = DoubleArray(n(0.8))
        val ratios = doubleArrayOf(1.0, 2.76, 5.4, 8.93)
        val amps = doubleArrayOf(1.0, 0.6, 0.35, 0.2)
        for (i in b.indices) {
            val t = i.toDouble() / SR
            var v = 0.0
            for (k in ratios.indices) {
                val fr = f * ratios[k]
                if (fr < SR / 2.2) v += amps[k] * sin(2 * PI * fr * t) * decay(t, 0.4 / (1 + 0.5 * k))
            }
            b[i] = v * (1 - exp(-t / 0.001))
        }
        return finish(b, 0.7)
    }

    private fun xylophone(f: Double): ShortArray {
        val b = DoubleArray(n(0.3))
        for (i in b.indices) {
            val t = i.toDouble() / SR
            val v = sin(2 * PI * f * t) * decay(t, 0.1) + 0.5 * sin(2 * PI * f * 3.9 * t) * decay(t, 0.025)
            b[i] = v * (1 - exp(-t / 0.0008))
        }
        return finish(b, 0.8)
    }

    /** Cuerda pulsada (Karplus-Strong). */
    private fun pluck(f: Double, damp: Double, len: Double): ShortArray {
        val total = n(len)
        val period = (SR / f).toInt().coerceAtLeast(2)
        val delay = DoubleArray(period)
        val rnd = Random(99)
        for (i in 0 until period) delay[i] = rnd.nextDouble() * 2 - 1
        val b = DoubleArray(total)
        var idx = 0
        for (i in 0 until total) {
            val cur = delay[idx]
            val nxt = delay[(idx + 1) % period]
            b[i] = cur
            delay[idx] = (cur + nxt) * 0.5 * damp
            idx = (idx + 1) % period
        }
        return finish(b, 0.8)
    }

    private fun laser(): ShortArray {
        val b = DoubleArray(n(0.22))
        var phase = 0.0
        for (i in b.indices) {
            val t = i.toDouble() / SR
            val freq = 2200 * exp(-t / 0.07) + 250
            phase += 2 * PI * freq / SR
            val sq = if (sin(phase) >= 0) 1.0 else -1.0
            b[i] = (0.6 * sin(phase) + 0.25 * sq) * decay(t, 0.09)
        }
        return finish(b, 0.6)
    }

    private fun coin(): ShortArray {
        val b = DoubleArray(n(0.3))
        for (i in b.indices) {
            val t = i.toDouble() / SR
            val f = if (t < 0.07) 988.0 else 1319.0
            val sq = if (sin(2 * PI * f * t) >= 0) 1.0 else -1.0
            val env = if (t < 0.07) 1.0 else decay(t - 0.07, 0.09)
            b[i] = sq * env * 0.6
        }
        return finish(b, 0.5)
    }

    private fun pop(rnd: Random): ShortArray {
        val b = DoubleArray(n(0.1))
        var phase = 0.0
        var lp = 0.0
        for (i in b.indices) {
            val t = i.toDouble() / SR
            val freq = 100 + 350 * exp(-t / 0.012)
            phase += 2 * PI * freq / SR
            lp += 0.2 * ((rnd.nextDouble() * 2 - 1) - lp)
            b[i] = (sin(phase) * decay(t, 0.025) + lp * 0.6 * decay(t, 0.006))
        }
        return finish(b, 0.85)
    }

    private fun wood(): ShortArray {
        val b = DoubleArray(n(0.12))
        for (i in b.indices) {
            val t = i.toDouble() / SR
            b[i] = (sin(2 * PI * 820 * t) * decay(t, 0.02) + 0.5 * sin(2 * PI * 1640 * t) * decay(t, 0.012)) *
                (1 - exp(-t / 0.0005))
        }
        return finish(b, 0.8)
    }

    private fun typewriter(rnd: Random): ShortArray {
        val b = DoubleArray(n(0.1))
        for (i in b.indices) {
            val t = i.toDouble() / SR
            var v = (rnd.nextDouble() * 2 - 1) * decay(t, 0.004)
            v += sin(2 * PI * 3300 * t) * decay(t, 0.006) * 0.6
            v += sin(2 * PI * 180 * t) * decay(t, 0.02) * 0.8
            b[i] = v
        }
        return finish(b, 0.8)
    }

    private fun tom(): ShortArray {
        val b = DoubleArray(n(0.35))
        var phase = 0.0
        for (i in b.indices) {
            val t = i.toDouble() / SR
            val freq = 85 + 130 * exp(-t / 0.05)
            phase += 2 * PI * freq / SR
            b[i] = sin(phase) * decay(t, 0.12) * (1 - exp(-t / 0.001))
        }
        return finish(b, 0.9)
    }

    private fun frog(): ShortArray {
        val b = DoubleArray(n(0.3))
        var phase = 0.0
        for (i in b.indices) {
            val t = i.toDouble() / SR
            val freq = 170 - 60 * t / 0.3 + 12 * sin(2 * PI * 45 * t)
            phase += 2 * PI * freq / SR
            val am = 0.55 + 0.45 * sin(2 * PI * 38 * t)
            val v = sin(phase) + 0.6 * sin(2 * phase) + 0.4 * sin(3 * phase)
            b[i] = v * am * sin(PI * (t / 0.3)).pow(0.5)
        }
        return finish(b, 0.8)
    }

    private fun organ(f: Double): ShortArray {
        val len = n(0.28)
        val b = DoubleArray(len)
        for (i in 0 until len) {
            val t = i.toDouble() / SR
            val env = (1 - exp(-t / 0.012)) * (if (t > 0.2) exp(-(t - 0.2) / 0.03) else 1.0)
            val v = sin(2 * PI * f * t) + 0.5 * sin(2 * PI * f * 2 * t) + 0.25 * sin(2 * PI * f * 3 * t) +
                0.12 * sin(2 * PI * f * 4 * t)
            b[i] = v * env
        }
        return finish(b, 0.7)
    }

    private fun glass(f: Double): ShortArray {
        val b = DoubleArray(n(0.7))
        val ratios = doubleArrayOf(1.0, 2.32, 4.25, 6.63)
        val amps = doubleArrayOf(1.0, 0.5, 0.3, 0.15)
        for (i in b.indices) {
            val t = i.toDouble() / SR
            var v = 0.0
            for (k in ratios.indices) {
                val fr = f * ratios[k]
                if (fr < SR / 2.2) v += amps[k] * sin(2 * PI * fr * t) * decay(t, 0.3 / (1 + 0.7 * k))
            }
            b[i] = v * (1 - exp(-t / 0.002))
        }
        return finish(b, 0.65)
    }

    private fun flute(f: Double): ShortArray {
        val b = DoubleArray(n(0.5))
        val rnd = Random(5)
        var lp = 0.0
        for (i in b.indices) {
            val t = i.toDouble() / SR
            val env = (1 - exp(-t / 0.035)) * decay(t, 0.28)
            val vib = 1 + 0.004 * sin(2 * PI * 5.5 * t)
            lp += 0.15 * ((rnd.nextDouble() * 2 - 1) - lp)
            b[i] = (sin(2 * PI * f * vib * t) + 0.18 * sin(2 * PI * f * 2 * t) + 0.5 * lp * decay(t, 0.05)) * env
        }
        return finish(b, 0.7)
    }

    private fun kalimba(f: Double): ShortArray {
        val b = DoubleArray(n(0.6))
        val hi = f * 5.4
        for (i in b.indices) {
            val t = i.toDouble() / SR
            var v = sin(2 * PI * f * t) * decay(t, 0.3)
            if (hi < SR / 2.2) v += 0.3 * sin(2 * PI * hi * t) * decay(t, 0.04)
            b[i] = v * (1 - exp(-t / 0.0008))
        }
        return finish(b, 0.8)
    }

    /** Piano eléctrico (síntesis FM). */
    private fun ePiano(f: Double): ShortArray {
        val b = DoubleArray(n(0.7))
        for (i in b.indices) {
            val t = i.toDouble() / SR
            val idx = 2.2 * decay(t, 0.18)
            val v = sin(2 * PI * f * t + idx * sin(2 * PI * f * t)) * decay(t, 0.45) +
                0.25 * sin(2 * PI * f * 2 * t) * decay(t, 0.12)
            b[i] = v * (1 - exp(-t / 0.002))
        }
        return finish(b, 0.75)
    }

    /** Sintetizador pulsado: diente de sierra con filtro que se cierra. */
    private fun synthPluck(f: Double): ShortArray {
        val b = DoubleArray(n(0.4))
        var lp = 0.0
        for (i in b.indices) {
            val t = i.toDouble() / SR
            val saw = 2 * ((f * t) % 1.0) - 1
            val a = 0.06 + 0.6 * decay(t, 0.07)
            lp += a * (saw - lp)
            b[i] = lp * decay(t, 0.25) * (1 - exp(-t / 0.002))
        }
        return finish(b, 0.75)
    }

    private fun bongo(): ShortArray {
        val b = DoubleArray(n(0.25))
        val rnd = Random(21)
        var phase = 0.0
        for (i in b.indices) {
            val t = i.toDouble() / SR
            phase += 2 * PI * (175 + 120 * exp(-t / 0.018)) / SR
            b[i] = sin(phase) * decay(t, 0.09) + (rnd.nextDouble() * 2 - 1) * decay(t, 0.003) * 0.4
        }
        return finish(b, 0.9)
    }

    /** Trino de pajarito: tres gorjeos rápidos. */
    private fun bird(): ShortArray {
        val b = DoubleArray(n(0.32))
        var phase = 0.0
        for (i in b.indices) {
            val t = i.toDouble() / SR
            var env = 0.0
            var freq = 3300.0
            if (t < 0.27) {
                val u = (t % 0.09) / 0.09
                freq = 3300 + 1700 * u
                env = sin(PI * u).pow(0.7)
            }
            phase += 2 * PI * freq / SR
            b[i] = (sin(phase) + 0.2 * sin(2 * phase)) * env
        }
        return finish(b, 0.6)
    }

    private fun doubleBubble(): ShortArray {
        val b = DoubleArray(n(0.28))
        fun bub(t: Double, base: Double, span: Double): Double {
            if (t < 0) return 0.0
            val tau = 0.035
            val phase = 2 * PI * (base * t + span * (t - tau * (1 - exp(-t / tau))))
            return sin(phase) * decay(t, 0.05) * (1 - exp(-t / 0.002))
        }
        for (i in b.indices) {
            val t = i.toDouble() / SR
            b[i] = bub(t, 380.0, 1000.0) + 0.8 * bub(t - 0.085, 520.0, 1300.0)
        }
        return finish(b, 0.75)
    }

    private fun snap(rnd: Random): ShortArray {
        val b = DoubleArray(n(0.07))
        var prev = 0.0
        for (i in b.indices) {
            val t = i.toDouble() / SR
            val nz = rnd.nextDouble() * 2 - 1
            b[i] = (nz - prev) * decay(t, 0.006) * 0.6 + sin(2 * PI * 1400 * t) * decay(t, 0.004) * 0.5
            prev = nz
        }
        return finish(b, 0.8)
    }

    private fun sciFi(): ShortArray {
        val b = DoubleArray(n(0.25))
        for (i in b.indices) {
            val t = i.toDouble() / SR
            val f: Double
            val env: Double
            when {
                t < 0.08 -> { f = 1500.0; env = decay(t, 0.05) }
                t in 0.09..0.2 -> { f = 2100.0; env = decay(t - 0.09, 0.05) }
                else -> { f = 1000.0; env = 0.0 }
            }
            b[i] = sin(2 * PI * f * t + 3 * sin(2 * PI * 70 * t)) * env
        }
        return finish(b, 0.6)
    }

    /** Arpegio rápido de 3 notas en onda cuadrada. */
    private fun arcade(): ShortArray {
        val b = DoubleArray(n(0.28))
        val notes = doubleArrayOf(523.25, 659.25, 783.99)
        for (i in b.indices) {
            val t = i.toDouble() / SR
            var v = 0.0
            for (k in notes.indices) {
                val local = t - k * 0.06
                val len = if (k == 2) 0.2 else 0.06
                if (local >= 0 && local < len) {
                    val sq = if (sin(2 * PI * notes[k] * t) >= 0) 1.0 else -1.0
                    v += sq * decay(local, if (k == 2) 0.12 else 0.05) * 0.5
                }
            }
            b[i] = v
        }
        return finish(b, 0.5)
    }

    /** Empaqueta PCM 16-bit mono como archivo WAV. */
    fun toWav(pcm: ShortArray): ByteArray {
        val dataLen = pcm.size * 2
        val out = ByteArray(44 + dataLen)
        fun w32(o: Int, v: Int) {
            out[o] = v.toByte(); out[o + 1] = (v shr 8).toByte(); out[o + 2] = (v shr 16).toByte(); out[o + 3] = (v shr 24).toByte()
        }
        fun w16(o: Int, v: Int) {
            out[o] = v.toByte(); out[o + 1] = (v shr 8).toByte()
        }
        "RIFF".forEachIndexed { i, c -> out[i] = c.code.toByte() }
        w32(4, 36 + dataLen)
        "WAVEfmt ".forEachIndexed { i, c -> out[8 + i] = c.code.toByte() }
        w32(16, 16); w16(20, 1); w16(22, 1); w32(24, SR); w32(28, SR * 2); w16(32, 2); w16(34, 16)
        "data".forEachIndexed { i, c -> out[36 + i] = c.code.toByte() }
        w32(40, dataLen)
        for (i in pcm.indices) w16(44 + i * 2, pcm[i].toInt())
        return out
    }
}
