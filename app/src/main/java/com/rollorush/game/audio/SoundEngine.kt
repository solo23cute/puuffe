package com.rollorush.game.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.rollorush.game.R
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

class SoundEngine(context: Context) {

    private val soundPool: SoundPool
    private val coinId: Int
    private val jumpId: Int
    private val sfxMap = ConcurrentHashMap<String, Int>()

    @Volatile
    private var released = false

    init {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        soundPool = SoundPool.Builder()
            .setMaxStreams(12)
            .setAudioAttributes(attrs)
            .build()

        coinId = soundPool.load(context, R.raw.coin_chime, 1)
        jumpId = soundPool.load(context, R.raw.jump_boing, 1)
        sfxMap["coin"] = coinId
        sfxMap["jump"] = jumpId

        val sfxDir = File(context.cacheDir, "runner_sfx_v2")
        Thread {
            try {
                buildProceduralSfx(sfxDir)
            } catch (_: Exception) {
                // Keep raw fallback clips if cache synthesis fails
            }
        }.apply {
            isDaemon = true
            start()
        }
    }

    fun play(name: String, rate: Float = 1f, gain: Float = 1f) {
        if (released) return
        val id = sfxMap[name] ?: when (name) {
            "coin", "gem", "powerup", "portal", "boost" -> coinId
            else -> jumpId
        }
        val baseVol = when (name) {
            "step" -> 0.34f
            "land" -> 0.48f
            "lane" -> 0.52f
            else -> 0.62f
        }
        val vol = (gain * baseVol).coerceIn(0.05f, 1f)
        val clampedRate = rate.coerceIn(0.5f, 2.0f)
        soundPool.play(id, vol, vol, 1, 0, clampedRate)
    }

    fun release() {
        released = true
        soundPool.release()
    }

    private fun buildProceduralSfx(dir: File) {
        if (!dir.exists()) dir.mkdirs()

        loadSynth(dir, "step", 0.065f) { t, dur, rng ->
            val env = exp(-t * 48f) * (1f - t / dur)
            val thump = sin(2f * PI.toFloat() * (145f - t * 900f) * t)
            val brush = (rng.nextFloat() * 2f - 1f) * 0.25f * exp(-t * 60f)
            (thump * 0.75f + brush) * env * 0.72f
        }

        loadSynth(dir, "land", 0.11f) { t, dur, rng ->
            val env = exp(-t * 32f) * (1f - t / dur)
            val freq = 170f * exp(-t * 14f) + 55f
            val thump = sin(2f * PI.toFloat() * freq * t)
            val dust = (rng.nextFloat() * 2f - 1f) * 0.22f * exp(-t * 40f)
            (thump * 0.85f + dust) * env * 0.82f
        }

        loadSynth(dir, "slide", 0.22f) { t, dur, rng ->
            val progress = t / dur
            val env = sin(progress * PI.toFloat()) * exp(-progress * 1.4f)
            val sweep = sin(2f * PI.toFloat() * (460f - progress * 290f) * t) * 0.25f
            val air = (rng.nextFloat() * 2f - 1f) * 0.75f
            (air + sweep) * env * 0.62f
        }

        loadSynth(dir, "lane", 0.11f) { t, dur, rng ->
            val progress = t / dur
            val env = sin(progress * PI.toFloat())
            val tone = sin(2f * PI.toFloat() * (340f + progress * 380f) * t) * 0.35f
            val whoosh = (rng.nextFloat() * 2f - 1f) * 0.55f
            (tone + whoosh) * env * 0.52f
        }

        loadSynth(dir, "spin_jump", 0.21f) { t, dur, _ ->
            val p = t / dur
            val env = sin(min(1f, p * 4f) * PI.toFloat() * 0.5f) * exp(-p * 3.1f)
            val f = 360f + 620f * p + sin(p * 18f) * 55f
            val s1 = sin(2f * PI.toFloat() * f * t)
            val s2 = sin(2f * PI.toFloat() * f * 1.5f * t) * 0.35f
            (s1 + s2) * env * 0.68f
        }

        loadSynth(dir, "vault", 0.16f) { t, dur, _ ->
            val p = t / dur
            val env = exp(-p * 3.5f) * (1f - p)
            val f = 440f + 520f * p
            val s = sin(2f * PI.toFloat() * f * t) + 0.4f * sin(2f * PI.toFloat() * f * 2f * t)
            s * env * 0.58f
        }

        loadSynth(dir, "bounce", 0.28f) { t, dur, _ ->
            val p = t / dur
            val env = exp(-p * 2.8f) * (1f - p)
            val f = 250f + 680f * p + sin(t * 68f) * 95f
            val s = sin(2f * PI.toFloat() * f * t) + 0.3f * sin(2f * PI.toFloat() * f * 2f * t)
            s * env * 0.72f
        }

        loadSynth(dir, "boost", 0.30f) { t, dur, rng ->
            val p = t / dur
            val env = sin(min(1f, p * 5f) * PI.toFloat() * 0.5f) * exp(-p * 2.1f)
            val f = 220f + 980f * p * p
            val synth = sin(2f * PI.toFloat() * f * t) + 0.35f * sin(2f * PI.toFloat() * f * 1.5f * t)
            val jet = (rng.nextFloat() * 2f - 1f) * 0.28f * (1f - p)
            (synth * 0.72f + jet) * env * 0.72f
        }

        loadSynth(dir, "gem", 0.24f) { t, dur, _ ->
            val p = t / dur
            val env = exp(-p * 3.8f) * (1f - p)
            val f1 = if (p < 0.28f) 880f else 1318.5f
            val s = sin(2f * PI.toFloat() * f1 * t) + 0.45f * sin(2f * PI.toFloat() * f1 * 1.5f * t)
            s * env * 0.55f
        }

        loadSynth(dir, "powerup", 0.36f) { t, dur, _ ->
            val p = t / dur
            val env = exp(-p * 2.2f) * (1f - p)
            val notes = floatArrayOf(523.25f, 659.25f, 783.99f, 1046.5f)
            val idx = min(3, (p * 4f).toInt())
            val f = notes[idx]
            val s = sin(2f * PI.toFloat() * f * t) + 0.32f * sin(2f * PI.toFloat() * f * 2f * t)
            s * env * 0.65f
        }

        loadSynth(dir, "portal", 0.44f) { t, dur, _ ->
            val p = t / dur
            val env = sin(min(1f, p * 6f) * PI.toFloat() * 0.5f) * exp(-p * 2.0f)
            val f = when {
                p < 0.25f -> 523.25f
                p < 0.52f -> 783.99f
                else -> 1046.50f
            }
            val chord = sin(2f * PI.toFloat() * f * t) +
                0.4f * sin(2f * PI.toFloat() * f * 1.25f * t) +
                0.35f * sin(2f * PI.toFloat() * f * 1.5f * t)
            chord * env * 0.52f
        }

        loadSynth(dir, "smash", 0.18f) { t, dur, rng ->
            val p = t / dur
            val env = exp(-p * 4.5f) * (1f - p)
            val thud = sin(2f * PI.toFloat() * (190f * exp(-p * 6f) + 45f) * t)
            val crunch = (rng.nextFloat() * 2f - 1f) * 0.65f * exp(-p * 5f)
            (thud * 0.65f + crunch) * env * 0.85f
        }

        loadSynth(dir, "hit", 0.26f) { t, dur, rng ->
            val p = t / dur
            val env = exp(-p * 3.4f) * (1f - p)
            val f = 220f * exp(-p * 2.8f) + 55f
            val buzz = sin(2f * PI.toFloat() * f * t) + 0.5f * sin(2f * PI.toFloat() * f * 2f * t)
            val noise = (rng.nextFloat() * 2f - 1f) * 0.35f * exp(-p * 6f)
            (buzz * 0.72f + noise) * env * 0.78f
        }

        loadSynth(dir, "gameover", 0.62f) { t, dur, _ ->
            val p = t / dur
            val notes = floatArrayOf(392.0f, 349.23f, 311.13f, 261.63f)
            val step = p * 4f
            val idx = min(3, step.toInt())
            val localP = step - idx
            val noteEnv = exp(-localP * 2.2f) * (1f - p * 0.6f)
            val f = notes[idx]
            val s = sin(2f * PI.toFloat() * f * t) + 0.3f * sin(2f * PI.toFloat() * f * 2f * t)
            s * noteEnv * 0.65f
        }
    }

    private inline fun loadSynth(
        dir: File,
        key: String,
        durationSec: Float,
        crossinline sampleFn: (t: Float, dur: Float, rng: Random) -> Float,
    ) {
        if (released) return
        val file = File(dir, "$key.wav")
        val sampleRate = 22050
        val count = max(1, (durationSec * sampleRate).toInt())
        val pcm = ByteArray(count * 2)
        val rng = Random(key.hashCode())
        for (i in 0 until count) {
            val t = i.toFloat() / sampleRate
            val v = sampleFn(t, durationSec, rng).coerceIn(-0.98f, 0.98f)
            val s = (v * 32767f).toInt()
            pcm[i * 2] = (s and 0xFF).toByte()
            pcm[i * 2 + 1] = ((s shr 8) and 0xFF).toByte()
        }
        FileOutputStream(file).use { out ->
            out.write(wavHeader(pcm.size, sampleRate))
            out.write(pcm)
        }
        if (!released) {
            val id = soundPool.load(file.absolutePath, 1)
            if (id > 0) sfxMap[key] = id
        }
    }

    private fun wavHeader(dataBytes: Int, sampleRate: Int): ByteArray {
        val totalSize = dataBytes + 36
        val byteRate = sampleRate * 2
        return byteArrayOf(
            'R'.code.toByte(), 'I'.code.toByte(), 'F'.code.toByte(), 'F'.code.toByte(),
            (totalSize and 0xFF).toByte(),
            ((totalSize shr 8) and 0xFF).toByte(),
            ((totalSize shr 16) and 0xFF).toByte(),
            ((totalSize shr 24) and 0xFF).toByte(),
            'W'.code.toByte(), 'A'.code.toByte(), 'V'.code.toByte(), 'E'.code.toByte(),
            'f'.code.toByte(), 'm'.code.toByte(), 't'.code.toByte(), ' '.code.toByte(),
            16, 0, 0, 0, // PCM chunk size
            1, 0,       // PCM format
            1, 0,       // Mono
            (sampleRate and 0xFF).toByte(),
            ((sampleRate shr 8) and 0xFF).toByte(),
            ((sampleRate shr 16) and 0xFF).toByte(),
            ((sampleRate shr 24) and 0xFF).toByte(),
            (byteRate and 0xFF).toByte(),
            ((byteRate shr 8) and 0xFF).toByte(),
            ((byteRate shr 16) and 0xFF).toByte(),
            ((byteRate shr 24) and 0xFF).toByte(),
            2, 0,       // Block align
            16, 0,      // Bits per sample
            'd'.code.toByte(), 'a'.code.toByte(), 't'.code.toByte(), 'a'.code.toByte(),
            (dataBytes and 0xFF).toByte(),
            ((dataBytes shr 8) and 0xFF).toByte(),
            ((dataBytes shr 16) and 0xFF).toByte(),
            ((dataBytes shr 24) and 0xFF).toByte(),
        )
    }
}
