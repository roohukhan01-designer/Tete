package com.roohu.ludonight

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

/**
 * Original synthesized sound effects (no copyrighted audio) + haptics.
 * Sounds are layered: wooden taps, noise rattles, pitch sweeps and bell-like harmonics.
 */
class Fx(ctx: Context, private val prefs: Prefs) {
    private val rate = 44100
    private val pool = Executors.newCachedThreadPool()

    private val vibrator: Vibrator? = createVibrator(ctx)

    @Suppress("DEPRECATION")
    private fun createVibrator(ctx: Context): Vibrator? = try {
        if (Build.VERSION.SDK_INT >= 31) {
            (ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
        } else {
            ctx.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
    } catch (e: Exception) {
        null
    }

    /** One voice. noise 0..1 mixes filtered noise in; harm = number of overtones; decay = exp falloff rate. */
    private class Note(
        val freq: Float, val ms: Int, val vol: Float = 0.5f, val endFreq: Float = freq,
        val noise: Float = 0f, val harm: Int = 1, val decay: Float = 3f
    )

    private fun mix(vararg parts: Pair<Int, Note>): ShortArray {
        val total = parts.maxOf { (start, n) -> (start + n.ms) * rate / 1000 }
        val buf = FloatArray(total)
        val rnd = java.util.Random(11)
        for ((start, n) in parts) {
            val off = start * rate / 1000
            val len = n.ms * rate / 1000
            var phase = 0.0
            var lp = 0f
            for (i in 0 until len) {
                if (off + i >= total) break
                val t = i.toFloat() / len
                val f = n.freq + (n.endFreq - n.freq) * t
                phase += 2.0 * PI * f / rate
                var tone = 0f
                if (n.freq > 0f && n.noise < 1f) {
                    var norm = 0f
                    for (h in 1..n.harm) {
                        val a = 1f / h.toFloat().pow(1.3f)
                        tone += a * sin(h * phase).toFloat()
                        norm += a
                    }
                    tone /= norm
                }
                lp += 0.3f * ((rnd.nextFloat() * 2f - 1f) - lp)
                val raw = tone * (1f - n.noise) + lp * 2.2f * n.noise
                val tail = if (t > 0.9f) (1f - t) * 10f else 1f
                val env = minOf(1f, i / (rate * 0.002f)) * exp(-n.decay * t) * tail
                buf[off + i] += raw * env * n.vol
            }
        }
        return ShortArray(total) { (buf[it].coerceIn(-1f, 1f) * 30000f).toInt().toShort() }
    }

    private val sClick by lazy { mix(0 to Note(1400f, 40, 0.35f, 800f, 0.1f, 2, 7f)) }
    private val sRoll by lazy {
        val parts = ArrayList<Pair<Int, Note>>()
        var t = 0
        for (i in 0 until 14) {
            parts += t to Note(180f + (i * 37 % 90), 22, 0.5f - i * 0.02f, 120f, 0.85f, 1, 6f)
            parts += (t + 2) to Note(1800f, 8, 0.15f, 1200f, 0.7f, 1, 8f)
            t += 30 + i * 3
        }
        mix(*parts.toTypedArray())
    }
    private val sLand by lazy {
        mix(0 to Note(200f, 140, 0.9f, 70f, 0.25f, 2, 5f), 0 to Note(2500f, 30, 0.35f, 1500f, 0.7f, 1, 9f))
    }
    private val sStep by lazy {
        mix(0 to Note(520f, 55, 0.55f, 260f, 0.15f, 2, 8f), 0 to Note(2200f, 12, 0.2f, 1800f, 0.8f, 1, 10f))
    }
    private val sEnter by lazy {
        mix(
            0 to Note(520f, 55, 0.5f, 260f, 0.15f, 2, 8f),
            40 to Note(784f, 200, 0.35f, 784f, 0f, 3, 4f),
            110 to Note(1175f, 260, 0.3f, 1175f, 0f, 3, 4f)
        )
    }
    private val sCapture by lazy {
        mix(
            0 to Note(150f, 260, 0.95f, 45f, 0.2f, 2, 4f),
            0 to Note(0f, 220, 0.5f, 0f, 1f, 1, 6f),
            30 to Note(1000f, 280, 0.35f, 220f, 0f, 3, 3f)
        )
    }
    private val sHome by lazy {
        mix(
            0 to Note(784f, 320, 0.4f, 784f, 0f, 4, 4f),
            90 to Note(988f, 320, 0.4f, 988f, 0f, 4, 4f),
            180 to Note(1175f, 320, 0.4f, 1175f, 0f, 4, 4f),
            270 to Note(1568f, 520, 0.4f, 1568f, 0f, 4, 3.5f)
        )
    }
    private val sTurn by lazy { mix(0 to Note(520f, 70, 0.22f, 640f, 0f, 2, 5f)) }
    private val sWin by lazy {
        mix(
            0 to Note(523f, 700, 0.35f, 523f, 0f, 3, 3f),
            140 to Note(659f, 700, 0.35f, 659f, 0f, 3, 3f),
            280 to Note(784f, 700, 0.35f, 784f, 0f, 3, 3f),
            420 to Note(1047f, 700, 0.35f, 1047f, 0f, 3, 3f),
            600 to Note(523f, 1100, 0.3f, 523f, 0f, 3, 2.5f),
            600 to Note(659f, 1100, 0.3f, 659f, 0f, 3, 2.5f),
            600 to Note(784f, 1100, 0.3f, 784f, 0f, 3, 2.5f),
            600 to Note(1047f, 1100, 0.3f, 1047f, 0f, 3, 2.5f)
        )
    }

    private fun play(samples: ShortArray) {
        if (!prefs.sfx.value) return
        val vol = prefs.volume.value
        pool.execute {
            try {
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(rate).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build()
                    )
                    .setBufferSizeInBytes(samples.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC).build()
                track.write(samples, 0, samples.size)
                track.setVolume(vol)
                track.play()
                Thread.sleep(samples.size * 1000L / rate + 100)
                track.release()
            } catch (e: Exception) { /* audio is non-critical */ }
        }
    }

    private fun buzz(ms: Long, amp: Int = VibrationEffect.DEFAULT_AMPLITUDE) {
        if (!prefs.haptics.value) return
        try { vibrator?.vibrate(VibrationEffect.createOneShot(ms, amp)) } catch (e: Exception) { }
    }

    fun click() { play(sClick); buzz(8, 60) }
    fun diceRoll() { play(sRoll); buzz(35, 120) }
    fun diceLand() { play(sLand) }
    fun step() = play(sStep)
    fun enter() { play(sEnter); buzz(15, 100) }
    fun capture() { play(sCapture); buzz(70, 255) }
    fun home() { play(sHome); buzz(25, 140) }
    fun turn() = play(sTurn)
    fun win() { play(sWin); buzz(180, 255) }
    fun select() = buzz(10, 80)
}
