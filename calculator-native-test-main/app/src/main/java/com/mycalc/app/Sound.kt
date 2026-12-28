package com.mycalc.app

import android.content.Context
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import kotlin.math.*
import kotlin.random.Random

/** সুর: পুরোনো অ্যাপের WebAudio মানগুলো থেকে তৈরি */
private class Tone(val wave: Char, val f: Double, val g: Double, val f2: Double = 0.0, val d: Double = 0.0)
private class Noise(val high: Boolean, val f: Double, val d: Double, val g: Double, val q: Double = 1.0, val t0: Double = 0.0)
class Snd(
    val id: String, val label: String, val note: String, val d: Double,
    val hold: Double = 0.0, val att: Double = .002, val sat: Double = 0.0, val trim: Double = 1.0, val rnd: Double = 0.0,
    tones: List<Any> = emptyList()
) {
    val parts = tones
}

val SOUNDS = listOf(
    Snd("click", "ক্লিক", "নিচু, চৌকো সুর", .04, att = 0.0, tones = listOf(Tone('q', 700.0, .5))),
    Snd("wood", "কাঠ", "কাঠের ঠোকার মতো, ছোট ও স্পষ্ট", .06, hold = .1,
        tones = listOf(Tone('s', 1000.0, 1.0, 700.0), Tone('s', 2400.0, .25), Noise(true, 2500.0, .012, .35))),
    Snd("kb", "কিবোর্ড", "যান্ত্রিক কিবোর্ডের ক্লিকি খট", .06, sat = 1.5, trim = 2.5, rnd = .05,
        tones = listOf(Noise(false, 3200.0, .007, 1.2), Noise(false, 700.0, .035, 1.0, 1.2),
            Noise(false, 2600.0, .006, .7, 1.0, .022), Noise(false, 520.0, .03, .6, 1.2, .022))),
    Snd("tick", "টিক", "ছোট ও উঁচু সুর", .02, att = 0.0, tones = listOf(Tone('s', 1800.0, 1.0))),
    Snd("soft", "নরম", "মোলায়েম কিবোর্ডের মতো", .06, hold = .5, att = .006, tones = listOf(Tone('t', 1100.0, 1.0))),
    Snd("beep", "বিপ", "পুরনো ক্যালকুলেটরের মতো", .05, hold = .7, tones = listOf(Tone('q', 1000.0, .6))),
    Snd("bubble", "বুদবুদ", "নিচ থেকে উঠে যাওয়া নরম সুর", .09, hold = .2, tones = listOf(Tone('s', 420.0, 1.0, 900.0))),
    Snd("drop", "ফোঁটা", "পানির ফোঁটার মতো নেমে যায়", .09, hold = .15, tones = listOf(Tone('s', 1300.0, 1.0, 520.0))),
    Snd("marimba", "ম্যারিম্বা", "হালকা বাদ্যযন্ত্রের মতো, মিষ্টি", .14,
        tones = listOf(Tone('s', 880.0, 1.0), Tone('s', 3520.0, .18, d = .05))),
    Snd("bell", "ঘণ্টা", "ছোট ঘণ্টির টুং", .22,
        tones = listOf(Tone('s', 1320.0, .8), Tone('s', 1980.0, .5), Tone('s', 3300.0, .2)))
)

object Feedback {
    private const val RATE = 44100
    private var tracks: List<AudioTrack> = emptyList()
    private var key = ""
    private var last = -1

    fun tap(context: Context) {
        if (Cfg.vib) vibrate(context)
        if (Cfg.snd) beep()
    }

    @Suppress("DEPRECATION")
    private fun vibrate(context: Context) {
        runCatching {
            val v = context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            if (Build.VERSION.SDK_INT >= 26) v.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 50), intArrayOf(0, 110), -1))
            else v.vibrate(50)
        }
    }

    @Suppress("DEPRECATION")
    fun beep() {
        runCatching {
            val now = "${Cfg.st}:${Cfg.vol}"
            if (key != now) {
                tracks.forEach { it.release() }
                val sound = SOUNDS.firstOrNull { it.id == Cfg.st } ?: SOUNDS[3]
                // যে শব্দে ওঠানামা আছে তার কয়েকটা রূপ আগেই বানিয়ে রাখা
                tracks = List(if (sound.rnd > 0) 6 else 1) {
                    val data = render(sound, max(.001, Cfg.vol / 100.0 * .8))
                    AudioTrack(
                        AudioManager.STREAM_MUSIC, RATE, AudioFormat.CHANNEL_OUT_MONO,
                        AudioFormat.ENCODING_PCM_16BIT, data.size * 2, AudioTrack.MODE_STATIC
                    ).also { t -> t.write(data, 0, data.size) }
                }
                key = now
                last = -1
            }
            if (last >= 0) tracks[last].stop()
            // একই রূপ পরপর দুবার বাজে না
            last = if (tracks.size == 1) 0 else (maxOf(last, 0) + 1 + Random.nextInt(tracks.size - 1)) % tracks.size
            val t = tracks[last]
            t.stop()
            t.reloadStaticData()
            t.play()
        }
    }

    private fun render(s: Snd, volume: Double): ShortArray {
        fun rf() = 1 + (Random.nextDouble() - .5) * 2 * s.rnd
        // খুব ছোট বাফার কিছু ফোনে বাজে না, তাই অন্তত ০.১ সেকেন্ড
        val out = DoubleArray((RATE * max(.1, s.d + .03)).toInt())
        val sum = s.parts.filterIsInstance<Tone>().sumOf { it.g }
        val m = volume * s.trim / max(1.0, sum)
        for (x in s.parts) {
            if (x is Tone) {
                val d = if (x.d > 0) x.d else s.d
                val hold = max(s.att, if (x.d > 0) 0.0 else d * s.hold)
                val a = x.g * m * rf()
                var phase = 0.0
                for (i in 0 until min(out.size, (d * RATE).toInt())) {
                    val t = i.toDouble() / RATE
                    val f = if (x.f2 > 0) x.f * (x.f2 / x.f).pow(t / d) else x.f
                    phase = (phase + f / RATE) % 1.0
                    val wave = when (x.wave) {
                        'q' -> if (phase < .5) 1.0 else -1.0
                        't' -> 1 - 4 * abs(((phase + .25) % 1.0) - .5)
                        else -> sin(2 * PI * phase)
                    }
                    val env = when {
                        t < s.att -> a * t / s.att
                        t < hold -> a
                        else -> a * (.0001 / a).pow((t - hold) / (d - hold))
                    }
                    out[i] += wave * env
                }
            } else if (x is Noise) {
                val w = 2 * PI * x.f * rf() / RATE
                val alpha = sin(w) / (2 * if (x.high) 1.12 else x.q)
                val b0 = if (x.high) (1 + cos(w)) / 2 else alpha
                val b1 = if (x.high) -(1 + cos(w)) else 0.0
                val b2 = if (x.high) (1 + cos(w)) / 2 else -alpha
                val a0 = 1 + alpha
                val a1 = -2 * cos(w)
                val a2 = 1 - alpha
                var x1 = 0.0
                var x2 = 0.0
                var y1 = 0.0
                var y2 = 0.0
                val start = (x.t0 * RATE).toInt()
                val a = x.g * volume * s.trim * rf()
                for (i in 0 until (x.d * RATE).toInt()) {
                    if (start + i >= out.size) break
                    val input = Random.nextDouble(-1.0, 1.0)
                    val y = (b0 * input + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2) / a0
                    x2 = x1; x1 = input; y2 = y1; y1 = y
                    out[start + i] += y * a * (.0001 / a).pow(i / (x.d * RATE))
                }
            }
        }
        return ShortArray(out.size) { i ->
            var v = out[i]
            if (s.sat > 0) v = tanh(s.sat * v * .85) / tanh(s.sat)
            (v.coerceIn(-1.0, 1.0) * 32767).toInt().toShort()
        }
    }
}
