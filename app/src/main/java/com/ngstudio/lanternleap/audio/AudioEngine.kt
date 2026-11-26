package com.ngstudio.lanternleap.audio

import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReferenceArray
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.pow

/**
 * The whole mixer: SFX voices, music players (crossfading loops + jingle), send effects,
 * pause filter, volume smoothing and the master limiter. Pure Kotlin (no Android), so it can be
 * rendered offline in JVM unit tests. All public command methods are thread-safe, non-blocking and
 * allocation-free; [render] must be called from a single (audio) thread and never allocates.
 */
internal class AudioEngine(val sampleRate: Int = AudioConfig.SAMPLE_RATE) {
    companion object {
        private const val CMD_SFX = 1
        private const val CMD_MUSIC = 2
        private const val CMD_STOP = 3
        private const val CMD_JINGLE = 4
        private const val CMD_TEMPO = 5
        private const val CMD_COMET = 6
        private const val CMD_PAUSED = 7

        const val SFX_VOICES = 24
        private const val LOOP_SLOTS = 3
        const val TEMPO_BOOST = 1.12f
        private const val LIMIT = 0.8f
    }

    private val sr = sampleRate.toFloat()
    private val queue = CommandQueue(512)
    private val sfxValues = Sfx.entries.toTypedArray()
    private val songValues = Song.entries.toTypedArray()

    @Volatile var musicVolume = 0.8f
    @Volatile var sfxVolume = 1f

    private val bank = AtomicReferenceArray<FloatArray?>(sfxValues.size)
    private val infos = Array(sfxValues.size) { SfxSynth.info(sfxValues[it]) }
    @Volatile private var songs: Array<CompiledSong>? = null
    @Volatile private var discardSfx = false

    // ---- music state (audio thread only) ----
    private val loops = Array(LOOP_SLOTS) { SongPlayer(sr) }
    private val jingle = SongPlayer(sr)
    private var cur = -1
    private var pendingSong = -1
    private var pendingFade = 0
    private var pendingJingle = -1
    private var duck = 1f
    private var tempo = 1f
    private var tempoTarget = 1f
    private var cometTarget = 0f
    private var pausedLvl = 0f
    private var pausedTarget = 0f
    private var jingleWasActive = false

    private val delay = PingPongDelay(sr)
    private val reverb = FdnReverb(sr)

    private val mL = FloatArray(AudioConfig.MAX_BLOCK)
    private val mR = FloatArray(AudioConfig.MAX_BLOCK)
    private val sD = FloatArray(AudioConfig.MAX_BLOCK)
    private val sV = FloatArray(AudioConfig.MAX_BLOCK)
    private val xL = FloatArray(AudioConfig.MAX_BLOCK)
    private val xR = FloatArray(AudioConfig.MAX_BLOCK)

    // ---- SFX voices (struct of arrays) ----
    private val vBuf = arrayOfNulls<FloatArray>(SFX_VOICES)
    private val vId = IntArray(SFX_VOICES) { -1 }
    private val vPri = IntArray(SFX_VOICES)
    private val vAge = LongArray(SFX_VOICES)
    private val vPos = DoubleArray(SFX_VOICES)
    private val vInc = DoubleArray(SFX_VOICES)
    private val vGL = FloatArray(SFX_VOICES)
    private val vGR = FloatArray(SFX_VOICES)
    private val vLast = FloatArray(SFX_VOICES)
    private var ageCounter = 0L

    // ---- master ----
    private var musicGain = -1f
    private var sfxGain = -1f
    private var dcL = 0f
    private var dcR = 0f
    private var limEnv = 0f
    private val limAtt = Dsp.onePole(0.0004f, sr)
    private val limRel = exp(-1.0 / (0.15 * sr)).toFloat()
    private val hpCoef = Dsp.lpCoef(38f, sr)
    private var hpL = 0f
    private var hpR = 0f
    private var pl1 = 0f
    private var pl2 = 0f
    private var pr1 = 0f
    private var pr2 = 0f

    // =============================================================================================
    // Commands (any thread)
    // =============================================================================================

    fun playSfx(id: Int, pitch: Float, volume: Float, pan: Float) {
        queue.offer(CMD_SFX, id, pitch, volume, pan)
    }

    fun playMusic(song: Int, fadeMs: Int) {
        queue.offer(CMD_MUSIC, song, fadeMs.toFloat(), 0f, 0f)
    }

    fun stopMusic(fadeMs: Int) {
        queue.offer(CMD_STOP, 0, fadeMs.toFloat(), 0f, 0f)
    }

    fun playJingle(song: Int) {
        queue.offer(CMD_JINGLE, song, 0f, 0f, 0f)
    }

    fun setTempoBoost(on: Boolean) {
        queue.offer(CMD_TEMPO, if (on) 1 else 0, 0f, 0f, 0f)
    }

    fun setCometLayer(on: Boolean) {
        queue.offer(CMD_COMET, if (on) 1 else 0, 0f, 0f, 0f)
    }

    fun setGamePaused(paused: Boolean) {
        queue.offer(CMD_PAUSED, if (paused) 1 else 0, 0f, 0f, 0f)
    }

    /** Drops SFX requests queued while the output was paused (so they don't all fire on resume). */
    fun discardQueuedSfx() {
        discardSfx = true
    }

    // =============================================================================================
    // Asset loading (background threads)
    // =============================================================================================

    val songsReady: Boolean get() = songs != null
    fun isSfxReady(s: Sfx): Boolean = bank.get(s.ordinal) != null
    val sfxReadyCount: Int get() { var c = 0; for (i in 0 until bank.length()) if (bank.get(i) != null) c++; return c }

    fun loadSongs() {
        if (songs == null) songs = SongBook.compileAll()
    }

    fun loadSfx(s: Sfx) {
        if (bank.get(s.ordinal) == null) bank.set(s.ordinal, SfxSynth.render(s, sampleRate))
    }

    /** Synchronous load of everything (tests / tools). */
    fun loadAllBlocking() {
        loadSongs()
        for (s in SfxSynth.ORDER) loadSfx(s)
    }

    /**
     * Loads songs + SFX on [threads] daemon threads (SFX in priority order, each published as soon
     * as it is ready). [onError] is called for failures; [onDone] once everything finished.
     */
    fun loadAsync(threads: Int, onError: (Throwable) -> Unit, onDone: (Long) -> Unit = {}) {
        val next = AtomicInteger(0)
        val remaining = AtomicInteger(threads)
        val t0 = System.nanoTime()
        for (w in 0 until threads) {
            val t = Thread({
                try {
                    if (w == 0) {
                        try { loadSongs() } catch (e: Throwable) { onError(e) }
                    }
                    while (true) {
                        val i = next.getAndIncrement()
                        if (i >= SfxSynth.ORDER.size) break
                        try { loadSfx(SfxSynth.ORDER[i]) } catch (e: Throwable) { onError(e) }
                    }
                } finally {
                    if (remaining.decrementAndGet() == 0) onDone((System.nanoTime() - t0) / 1_000_000)
                }
            }, "LanternAudioLoad-$w")
            t.isDaemon = true
            t.priority = Thread.NORM_PRIORITY - 1
            t.start()
        }
    }

    // =============================================================================================
    // Introspection (tests / debug UI)
    // =============================================================================================

    val currentSong: Song? get() = if (cur >= 0 && loops[cur].isActive) loops[cur].song?.song else null
    val isJinglePlaying: Boolean get() = jingle.isActive
    internal fun currentPlayer(): SongPlayer? = if (cur >= 0) loops[cur] else null
    fun activeSfxVoices(): Int { var c = 0; for (i in vId) if (i >= 0) c++; return c }
    internal fun compiled(song: Song): CompiledSong? = songs?.get(song.ordinal)

    // =============================================================================================
    // Rendering (audio thread)
    // =============================================================================================

    /** Renders [frames] interleaved stereo frames (L,R) into [out], values in -1..1. */
    fun render(out: FloatArray, frames: Int) {
        var done = 0
        while (done < frames) {
            val n = min(AudioConfig.MAX_BLOCK, frames - done)
            renderBlock(out, done * 2, n)
            done += n
        }
    }

    private fun drain() {
        val discard = discardSfx
        if (discard) discardSfx = false
        val q = queue
        while (q.poll()) {
            when (q.type) {
                CMD_SFX -> if (!discard) startSfx(q.arg, q.a, q.b, q.c)
                CMD_MUSIC -> startLoop(q.arg, q.a.toInt())
                CMD_STOP -> stopLoop(q.a.toInt())
                CMD_JINGLE -> startJingle(q.arg)
                CMD_TEMPO -> tempoTarget = if (q.arg != 0) TEMPO_BOOST else 1f
                CMD_COMET -> cometTarget = if (q.arg != 0) 1f else 0f
                CMD_PAUSED -> pausedTarget = if (q.arg != 0) 1f else 0f
            }
        }
    }

    private fun applyFx(d: SongDef) {
        delay.setTime(d.delayBeats * 60f / d.bpm)
        delay.setFeedback(d.delayFb)
        delay.wet = d.delayWet
        reverb.setTime(d.reverbTime, d.reverbDamp)
        reverb.wet = d.reverbWet
    }

    private fun startLoop(songIdx: Int, fadeMs: Int) {
        val all = songs
        if (all == null) {
            pendingSong = songIdx
            pendingFade = fadeMs
            return
        }
        if (songIdx < 0 || songIdx >= all.size) return
        val s = all[songIdx]
        if (!s.loop) { startJingle(songIdx); return }
        val curP = if (cur >= 0) loops[cur] else null
        if (curP != null && curP.isActive && curP.song === s && curP.fadeTarget > 0f) return
        val fadeSec = maxOf(fadeMs, 30) / 1000f
        val suspended = jingle.isActive && duck <= 0f
        var audible = false
        if (curP != null && curP.isActive) {
            if (suspended) {
                curP.stop()
            } else {
                audible = curP.fade > 0.05f
                curP.fadeTarget = 0f
                curP.fadeRate = 1f / (fadeSec * sr)
            }
        }
        var slot = -1
        for (i in loops.indices) if (!loops[i].isActive) { slot = i; break }
        if (slot < 0) {
            var best = Float.MAX_VALUE
            for (i in loops.indices) if (i != cur && loops[i].fade < best) { best = loops[i].fade; slot = i }
            loops[slot].stop()
        }
        val p = loops[slot]
        p.tempoMul = tempo
        p.cometTarget = cometTarget
        p.load(s)
        p.fade = 0f
        p.fadeTarget = 1f
        p.fadeRate = 1f / ((if (audible) fadeSec else minOf(fadeSec, 0.05f)) * sr)
        cur = slot
        if (!jingle.isActive) applyFx(s.def)
    }

    private fun stopLoop(fadeMs: Int) {
        pendingSong = -1
        if (cur < 0) return
        val p = loops[cur]
        p.fadeTarget = 0f
        p.fadeRate = 1f / (maxOf(fadeMs, 30) / 1000f * sr)
        cur = -1
    }

    private fun startJingle(songIdx: Int) {
        val all = songs
        if (all == null) { pendingJingle = songIdx; return }
        if (songIdx < 0 || songIdx >= all.size) return
        val s = all[songIdx]
        if (s.loop) { startLoop(songIdx, 600); return }
        jingle.tempoMul = 1f
        jingle.cometTarget = 0f
        jingle.load(s)
        jingle.fade = 1f
        jingle.fadeTarget = 1f
        applyFx(s.def)
    }

    private fun startSfx(id: Int, pitch: Float, volume: Float, pan: Float) {
        if (id < 0 || id >= sfxValues.size) return
        val buf = bank.get(id) ?: return
        val info = infos[id]
        var slot = -1
        var count = 0
        var oldestSame = -1
        for (i in 0 until SFX_VOICES) {
            if (vId[i] == id) {
                count++
                if (oldestSame < 0 || vAge[i] < vAge[oldestSame]) oldestSame = i
            }
        }
        if (count >= info.maxInstances) slot = oldestSame
        if (slot < 0) for (i in 0 until SFX_VOICES) if (vId[i] < 0) { slot = i; break }
        if (slot < 0) {
            var best = 0
            for (i in 1 until SFX_VOICES) {
                if (vPri[i] < vPri[best] || (vPri[i] == vPri[best] && vAge[i] < vAge[best])) best = i
            }
            if (vPri[best] > info.priority) return
            slot = best
        }
        if (vId[slot] >= 0) {
            dcL += vLast[slot] * vGL[slot]
            dcR += vLast[slot] * vGR[slot]
        }
        val v = volume.coerceIn(0f, 2f)
        val pn = if (pan.isNaN()) 0f else pan
        vBuf[slot] = buf
        vId[slot] = id
        vPri[slot] = info.priority
        vAge[slot] = ageCounter++
        vPos[slot] = 0.0
        vInc[slot] = (if (pitch.isNaN()) 1f else pitch.coerceIn(0.25f, 4f)).toDouble()
        vGL[slot] = v * Dsp.panL(pn)
        vGR[slot] = v * Dsp.panR(pn)
        vLast[slot] = 0f
    }

    private fun renderSfx(n: Int) {
        java.util.Arrays.fill(xL, 0, n, 0f)
        java.util.Arrays.fill(xR, 0, n, 0f)
        for (v in 0 until SFX_VOICES) {
            if (vId[v] < 0) continue
            val buf = vBuf[v]
            if (buf == null) { vId[v] = -1; continue }
            var pos = vPos[v]
            val inc = vInc[v]
            val gl = vGL[v]
            val gr = vGR[v]
            val last = buf.size - 1
            var s = 0f
            var i = 0
            while (i < n) {
                val ip = pos.toInt()
                if (ip >= last) {
                    vId[v] = -1
                    vBuf[v] = null
                    s = 0f
                    break
                }
                val a = buf[ip]
                s = a + (buf[ip + 1] - a) * (pos - ip).toFloat()
                xL[i] += s * gl
                xR[i] += s * gr
                pos += inc
                i++
            }
            vPos[v] = pos
            vLast[v] = s
        }
    }

    private fun approach(x: Float, target: Float, step: Float): Float =
        if (x < target) minOf(target, x + step) else maxOf(target, x - step)

    private fun renderBlock(out: FloatArray, off: Int, n: Int) {
        drain()
        if (songs != null) {
            if (pendingSong >= 0) { val s = pendingSong; pendingSong = -1; startLoop(s, pendingFade) }
            if (pendingJingle >= 0) { val s = pendingJingle; pendingJingle = -1; startJingle(s) }
        }

        java.util.Arrays.fill(mL, 0, n, 0f)
        java.util.Arrays.fill(mR, 0, n, 0f)
        java.util.Arrays.fill(sD, 0, n, 0f)
        java.util.Arrays.fill(sV, 0, n, 0f)

        // ---- music ----
        val blockSec = n / sr
        tempo += (tempoTarget - tempo) * (1f - exp(-blockSec / 0.9f))
        if (abs(tempo - tempoTarget) < 0.0005f) tempo = tempoTarget
        val jingleActive = jingle.isActive
        val d0 = duck
        duck = if (jingleActive) approach(duck, 0f, blockSec / 0.12f) else approach(duck, 1f, blockSec / 0.6f)
        val d1 = duck
        val suspended = jingleActive && d0 <= 0f && d1 <= 0f
        for (p in loops) {
            if (!p.isActive) continue
            val f0 = p.fade
            p.fade = approach(p.fade, p.fadeTarget, p.fadeRate * n)
            val f1 = p.fade
            if (p.fadeTarget <= 0f && f1 <= 0f) { p.stop(); continue }
            if (suspended) continue
            p.tempoMul = tempo
            p.cometTarget = cometTarget
            p.render(n)
            val g = p.song?.def?.gain ?: 1f
            p.mixInto(n, mL, mR, sD, sV, f0 * d0 * g, f1 * d1 * g)
        }
        if (jingleActive) {
            jingle.render(n)
            val g = jingle.song?.def?.gain ?: 1f
            jingle.mixInto(n, mL, mR, sD, sV, g, g)
        }
        if (jingleWasActive && !jingle.isActive && cur >= 0) loops[cur].song?.let { applyFx(it.def) }
        jingleWasActive = jingle.isActive

        delay.process(sD, mL, mR, sV, n, 0.12f)
        reverb.process(sV, mL, mR, n)

        // ---- sub-bass / DC high-pass (phone speakers can't play it; it only eats limiter headroom) ----
        run {
            val c = hpCoef
            var a = hpL
            var b = hpR
            for (i in 0 until n) {
                a += (mL[i] - a) * c; mL[i] -= a
                b += (mR[i] - b) * c; mR[i] -= b
            }
            hpL = if (abs(a) < 1e-20f) 0f else a
            hpR = if (abs(b) < 1e-20f) 0f else b
        }

        // ---- game-paused filter on the music bus ----
        pausedLvl += (pausedTarget - pausedLvl) * (1f - exp(-blockSec / 0.12f))
        if (pausedLvl > 0.001f) {
            val fc = 18000f * (700f / 18000f).pow(pausedLvl)
            val c = Dsp.lpCoef(fc, sr)
            val g = 1f - 0.5f * pausedLvl
            for (i in 0 until n) {
                pl1 += (mL[i] - pl1) * c; pl2 += (pl1 - pl2) * c; mL[i] = pl2 * g
                pr1 += (mR[i] - pr1) * c; pr2 += (pr1 - pr2) * c; mR[i] = pr2 * g
            }
        } else if (n > 0) {
            pl1 = mL[n - 1]; pl2 = pl1; pr1 = mR[n - 1]; pr2 = pr1
        }

        // ---- SFX ----
        renderSfx(n)

        // ---- master: smoothed volumes, declick, limiter, soft clip ----
        val mvT = musicVolume.coerceIn(0f, 1f).let { it * it }
        val svT = sfxVolume.coerceIn(0f, 1f).let { it * it }
        if (musicGain < 0f) musicGain = mvT
        if (sfxGain < 0f) sfxGain = svT
        val k = 1f - exp(-blockSec / 0.05f)
        val mg0 = musicGain
        val sg0 = sfxGain
        musicGain += (mvT - musicGain) * k
        sfxGain += (svT - sfxGain) * k
        val dmg = (musicGain - mg0) / n
        val dsg = (sfxGain - sg0) / n
        var mg = mg0
        var sg = sg0
        var env = limEnv
        var l1 = dcL
        var r1 = dcR
        for (i in 0 until n) {
            mg += dmg
            sg += dsg
            val l = mL[i] * mg + (xL[i] + l1) * sg
            val r = mR[i] * mg + (xR[i] + r1) * sg
            l1 *= 0.995f
            r1 *= 0.995f
            val pk = maxOf(abs(l), abs(r))
            env = if (pk > env) env + (pk - env) * limAtt else env * limRel + pk * (1f - limRel)
            val g = if (env > LIMIT) LIMIT / env else 1f
            out[off + 2 * i] = Dsp.softClip(l * g)
            out[off + 2 * i + 1] = Dsp.softClip(r * g)
        }
        limEnv = if (env.isNaN()) 0f else env
        dcL = if (abs(l1) < 1e-9f) 0f else l1
        dcR = if (abs(r1) < 1e-9f) 0f else r1
    }
}
