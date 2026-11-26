package com.ngstudio.lanternleap.audio

import java.io.DataOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** Helpers shared by the audio unit tests (offline rendering, stats, WAV export). */
internal object AudioTestUtil {
    const val SR = AudioConfig.SAMPLE_RATE

    /**
     * Folder for reference WAVs: env LANTERN_AUDIO_WAV_DIR or -Dlantern.audio.wavDir.
     * When neither is set nothing is written (keeps the project tree clean).
     */
    fun wavDir(): File? {
        val p = System.getenv("LANTERN_AUDIO_WAV_DIR") ?: System.getProperty("lantern.audio.wavDir") ?: return null
        return File(p).also { it.mkdirs() }
    }

    fun newEngine(loadSfx: Boolean = false): AudioEngine {
        val e = AudioEngine(SR)
        e.musicVolume = 1f
        e.sfxVolume = 1f
        if (loadSfx) e.loadAllBlocking() else e.loadSongs()
        return e
    }

    /** Renders [seconds] of interleaved stereo in 256-frame blocks, like the device thread does. */
    fun render(e: AudioEngine, seconds: Double, block: Int = AudioConfig.BLOCK_FRAMES, perBlock: ((Int) -> Unit)? = null): FloatArray {
        val frames = (seconds * SR).toInt()
        val out = FloatArray(frames * 2)
        val tmp = FloatArray(block * 2)
        var done = 0
        var bi = 0
        while (done < frames) {
            val n = minOf(block, frames - done)
            perBlock?.invoke(bi++)
            e.render(tmp, n)
            System.arraycopy(tmp, 0, out, done * 2, n * 2)
            done += n
        }
        return out
    }

    fun peak(x: FloatArray): Float { var m = 0f; for (v in x) { val a = abs(v); if (a > m) m = a }; return m }

    fun rms(x: FloatArray, from: Int = 0, to: Int = x.size): Double {
        var s = 0.0
        for (i in from until to) s += x[i].toDouble() * x[i]
        return sqrt(s / maxOf(1, to - from))
    }

    fun hasBad(x: FloatArray): Boolean { for (v in x) if (v.isNaN() || v.isInfinite()) return true; return false }

    /** Longest run (seconds) of 50 ms windows whose RMS is below [thr]. Interleaved stereo input. */
    fun longestSilence(x: FloatArray, thr: Double = 0.003): Double {
        val win = SR / 20 * 2
        var run = 0
        var best = 0
        var i = 0
        while (i + win <= x.size) {
            if (rms(x, i, i + win) < thr) { run++; if (run > best) best = run } else run = 0
            i += win
        }
        return best * 0.05
    }

    /** Goertzel power of [hz] in mono [x] over [from, to). */
    fun tonePower(x: FloatArray, hz: Double, from: Int = 0, to: Int = x.size): Double {
        val w = 2.0 * Math.PI * hz / SR
        val c = 2.0 * cos(w)
        var s1 = 0.0
        var s2 = 0.0
        for (i in from until to) {
            val s0 = x[i] + c * s1 - s2
            s2 = s1
            s1 = s0
        }
        return s1 * s1 + s2 * s2 - c * s1 * s2 + 0.0 * sin(w)
    }

    fun writeWav(file: File, data: FloatArray, channels: Int) {
        DataOutputStream(FileOutputStream(file).buffered()).use { o ->
            val bytes = data.size * 2
            fun i32(v: Int) { o.write(v and 255); o.write((v shr 8) and 255); o.write((v shr 16) and 255); o.write((v shr 24) and 255) }
            fun i16(v: Int) { o.write(v and 255); o.write((v shr 8) and 255) }
            o.writeBytes("RIFF"); i32(36 + bytes); o.writeBytes("WAVE")
            o.writeBytes("fmt "); i32(16); i16(1); i16(channels); i32(SR); i32(SR * channels * 2); i16(channels * 2); i16(16)
            o.writeBytes("data"); i32(bytes)
            for (v in data) i16((v.coerceIn(-1f, 1f) * 32767f).toInt())
        }
    }
}
