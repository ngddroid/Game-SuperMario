package com.ngstudio.lanternleap.audio

import kotlin.math.ceil
import kotlin.math.min

/**
 * Real-time sequencer + voice set for one song. Renders into its own buses so the engine can
 * crossfade / duck whole songs (sends included). Allocation-free after construction.
 */
internal class SongPlayer(private val sr: Float) {
    companion object {
        const val STOPPED = 0
        const val PLAYING = 1
        const val ENDING = 2

        private const val V_LEAD = 0
        private const val V_COUNTER = 1
        private const val V_BASS = 2
        private const val V_PAD = 3
        private const val V_ARP = 6
        private const val V_COMET = 7
        const val SYNTH_VOICES = 8
        private val PAD_SPREAD = floatArrayOf(-0.4f, 0f, 0.4f)
    }

    val voices = Array(SYNTH_VOICES) { SynthVoice(sr) }
    val drums = Array(DRUM_CHANNELS) { DrumVoice(sr) }
    private val idx = IntArray(TRACKS)

    var song: CompiledSong? = null
        private set
    var state = STOPPED
        private set
    /** Next tick to be processed. */
    var tick = 0
        private set
    /** Number of times the song wrapped around (for tests). */
    var loops = 0
        private set
    private var toTick = 0.0
    private var lastKickTick = -1
    private var endSamples = 0
    private var tailLimit = 0

    /** Tempo multiplier (1 = written tempo). Set by the engine every block. */
    var tempoMul = 1f
    /** Comet layer level target 0..1. Set by the engine every block. */
    var cometTarget = 0f

    // Fade gain (0..1) with linear ramp, managed by the engine.
    var fade = 0f
    var fadeTarget = 0f
    var fadeRate = 0f

    val bL = FloatArray(AudioConfig.MAX_BLOCK)
    val bR = FloatArray(AudioConfig.MAX_BLOCK)
    val bD = FloatArray(AudioConfig.MAX_BLOCK)
    val bV = FloatArray(AudioConfig.MAX_BLOCK)

    val isActive: Boolean get() = state != STOPPED

    fun load(s: CompiledSong) {
        val d = s.def
        voices[V_LEAD].setPatch(d.lead, 0f)
        voices[V_COUNTER].setPatch(d.counter, 0f)
        voices[V_BASS].setPatch(d.bass, 0f)
        for (i in 0 until 3) voices[V_PAD + i].setPatch(d.pad, PAD_SPREAD[i])
        voices[V_ARP].setPatch(d.arp, 0f)
        voices[V_COMET].setPatch(d.cometPatch, 0f)
        for (dv in drums) dv.kill()
        for (v in voices) { v.extTarget = 1f; v.extGain = 1f }
        voices[V_COMET].extGain = cometTarget
        drums[COMET_DRUM_CHANNEL].extGain = cometTarget
        song = s
        idx.fill(0)
        tick = 0
        loops = 0
        toTick = 0.0
        lastKickTick = -1
        endSamples = 0
        tailLimit = (d.tail * sr).toInt()
        state = PLAYING
    }

    fun stop() {
        for (v in voices) v.kill()
        for (dv in drums) dv.kill()
        state = STOPPED
        song = null
        fade = 0f
        fadeTarget = 0f
    }

    private fun samplesPerTick(s: CompiledSong): Double = sr * 60.0 / (s.def.bpm * tempoMul * PPQ)

    /** Renders [n] frames into the private buses (cleared first). */
    fun render(n: Int) {
        java.util.Arrays.fill(bL, 0, n, 0f)
        java.util.Arrays.fill(bR, 0, n, 0f)
        java.util.Arrays.fill(bD, 0, n, 0f)
        java.util.Arrays.fill(bV, 0, n, 0f)
        val s = song ?: return
        if (state == STOPPED) return
        voices[V_COMET].extTarget = cometTarget
        drums[COMET_DRUM_CHANNEL].extTarget = cometTarget
        var pos = 0
        while (pos < n) {
            if (state == PLAYING && toTick <= 0.0) {
                step(s)
                toTick += samplesPerTick(s)
            }
            val chunk = if (state == PLAYING) min(n - pos, maxOf(1, ceil(toTick).toInt())) else n - pos
            for (v in voices) v.render(chunk, bL, bR, bD, bV, pos)
            for (dv in drums) dv.render(chunk, bL, bR, bV, pos)
            if (state == PLAYING) toTick -= chunk
            pos += chunk
        }
        if (state == ENDING) {
            endSamples += n
            if (endSamples > tailLimit || allIdle()) stop()
        }
    }

    private fun allIdle(): Boolean {
        for (v in voices) if (v.isActive) return false
        for (dv in drums) if (dv.active) return false
        return true
    }

    private fun cometOn(): Boolean = cometTarget > 0f || voices[V_COMET].extGain > 0.002f

    private fun step(s: CompiledSong) {
        val t = tick
        for (v in voices) if (v.gate && v.offTick <= t) v.noteOff()
        val tracks = s.tracks
        for (k in 0 until TRACKS) {
            val tr = tracks[k]
            var i = idx[k]
            while (i < tr.count && tr.ticks[i] <= t) {
                if (tr.ticks[i] == t) fire(s, tr, i, t)
                i++
            }
            idx[k] = i
        }
        tick = t + 1
        if (tick >= s.lengthTicks) {
            if (s.loop) {
                for (v in voices) if (v.gate) v.offTick -= s.lengthTicks
                tick = 0
                idx.fill(0)
                loops++
            } else {
                for (v in voices) if (v.gate) v.noteOff()
                state = ENDING
                endSamples = 0
            }
        }
    }

    private fun fire(s: CompiledSong, tr: CompiledTrack, i: Int, t: Int) {
        val note = tr.notes[i]
        val vel = tr.vels[i]
        val dur = tr.durs[i]
        val flags = tr.flags[i]
        when (tr.kind) {
            TR_DRUM -> {
                drums[DRUM_CHANNEL[note]].trigger(note, vel, s.def.kit, 0f)
                if (note == DR_KICK) lastKickTick = t
            }
            TR_COMET_DRUM -> {
                if (!cometOn()) return
                if (note == DR_KICK) {
                    val lvl = voices[V_COMET].extGain
                    if (lastKickTick != t) drums[0].trigger(DR_KICK, vel * lvl, s.def.kit, 0f)
                } else {
                    drums[COMET_DRUM_CHANNEL].trigger(note, vel, s.def.kit, 0.3f)
                }
            }
            else -> {
                val vi = when (tr.kind) {
                    TR_LEAD -> V_LEAD
                    TR_COUNTER -> V_COUNTER
                    TR_BASS -> V_BASS
                    TR_PAD -> V_PAD + ((flags shr 8) % 3)
                    TR_ARP -> V_ARP
                    else -> {
                        if (!cometOn()) return
                        V_COMET
                    }
                }
                val v = voices[vi]
                v.noteOn(note, vel, (flags and 1) != 0)
                v.offTick = t + dur
            }
        }
    }

    /** Adds the private buses into the engine buses with a gain ramp g0 -> g1 across the block. */
    fun mixInto(n: Int, L: FloatArray, R: FloatArray, D: FloatArray, V: FloatArray, g0: Float, g1: Float) {
        if (g0 <= 0f && g1 <= 0f) return
        val dg = (g1 - g0) / n
        var g = g0
        for (i in 0 until n) {
            g += dg
            L[i] += bL[i] * g
            R[i] += bR[i] * g
            D[i] += bD[i] * g
            V[i] += bV[i] * g
        }
    }
}
