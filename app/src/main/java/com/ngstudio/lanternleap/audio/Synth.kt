package com.ngstudio.lanternleap.audio

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.tan

internal const val OSC_NONE = 0
internal const val OSC_SINE = 1
internal const val OSC_TRI = 2
internal const val OSC_SAW = 3
internal const val OSC_PULSE = 4
internal const val OSC_FM = 5
internal const val OSC_NOISE = 6

/** Control-rate period in samples (pitch, filter, LFO updates). */
internal const val CTRL = 32

/**
 * A synth instrument. Two oscillators (osc1 may be a 2-op FM pair), noise, ADSR, a TPT state-variable
 * lowpass with its own decay envelope, drive, vibrato, glide and a decaying pitch envelope.
 * Times are in seconds, [cutoff] in Hz (0 = filter off), [envAmt] in octaves, [vibDepth]/[pitchEnv] in semitones.
 */
internal data class Patch(
    val osc1: Int = OSC_SAW,
    val osc2: Int = OSC_NONE,
    val osc2Semi: Float = 0f,
    val osc2Detune: Float = 0f,
    val osc2Mix: Float = 0.5f,
    val noise: Float = 0f,
    val pw: Float = 0.5f,
    val pwmDepth: Float = 0f,
    val pwmRate: Float = 0.5f,
    val fmRatio: Float = 1f,
    val fmIndex: Float = 0f,
    val fmSustain: Float = 0f,
    val fmDecay: Float = 0.3f,
    val attack: Float = 0.005f,
    val decay: Float = 0.3f,
    val sustain: Float = 0.7f,
    val release: Float = 0.15f,
    val cutoff: Float = 0f,
    val envAmt: Float = 0f,
    val fDecay: Float = 0.2f,
    val reso: Float = 0f,
    val keyTrack: Float = 0.5f,
    val drive: Float = 0f,
    val vibDepth: Float = 0f,
    val vibRate: Float = 5f,
    val vibDelay: Float = 0.25f,
    val glide: Float = 0f,
    val pitchEnv: Float = 0f,
    val pitchDecay: Float = 0.04f,
    val gain: Float = 0.2f,
    val pan: Float = 0f,
    val delay: Float = 0f,
    val reverb: Float = 0.15f,
    val velSens: Float = 0.6f,
) {
    // Derived values, computed once by prepare() for the engine sample rate.
    var preparedFor = 0f
    var atkInc = 1f
    var decCoef = 0f
    var relCoef = 0f
    var fCoefCtl = 0f
    var fmCoefCtl = 0f
    var pCoefCtl = 0f
    var glideCoefCtl = 1f
    var osc2Ratio = 1f
    var k = 2f
    var driveNorm = 1f

    fun prepare(rate: Float): Patch {
        if (preparedFor == rate) return this
        val ctlRate = rate / CTRL
        atkInc = 1f / maxOf(1f, attack * rate)
        decCoef = Dsp.decay60(maxOf(decay, 0.001f), rate)
        relCoef = Dsp.decay60(maxOf(release, 0.003f), rate)
        fCoefCtl = Dsp.decay60(maxOf(fDecay, 0.001f), ctlRate)
        fmCoefCtl = Dsp.decay60(maxOf(fmDecay, 0.001f), ctlRate)
        pCoefCtl = Dsp.decay60(maxOf(pitchDecay, 0.001f), ctlRate)
        glideCoefCtl = if (glide > 0f) Dsp.onePole(glide, ctlRate) else 1f
        osc2Ratio = Dsp.exp2((osc2Semi + osc2Detune / 100f) / 12f)
        k = 2f - 1.94f * reso.coerceIn(0f, 1f)
        driveNorm = if (drive > 0f) 1f / Dsp.tanhApprox(1f + drive) else 1f
        preparedFor = rate
        return this
    }
}

/** One monophonic synth voice. Renders additively into the player's buses. Allocation-free. */
internal class SynthVoice(private val sr: Float) {
    companion object {
        const val IDLE = 0
        const val ATTACK = 1
        const val DECAY = 2
        const val RELEASE = 3
    }

    var patch: Patch = Patch().prepare(sr)
        private set
    var stage = IDLE
        private set
    var gate = false
        private set
    /** Sequencer tick at which the current note releases. */
    var offTick = Int.MAX_VALUE
    /** Extra smoothed gain (used for the comet layer fade). */
    var extTarget = 1f
    var extGain = 1f

    private var level = 0f
    private var velGain = 0f
    private var fVel = 1f
    private var gL = 0.7071f
    private var gR = 0.7071f
    private var panOffset = 0f
    private var p1 = 0f
    private var p2 = 0f
    private var pm = 0f
    private var pwmPh = 0f
    private var vibPh = 0f
    private var note = 60f
    private var target = 60f
    private var fenv = 0f
    private var fmEnv = 0f
    private var penv = 0f
    private var age = 0f
    private var ic1 = 0f
    private var ic2 = 0f
    private var inc1 = 0f
    private var inc2 = 0f
    private var incM = 0f
    private var curPw = 0.5f
    private var fmIdx = 0f
    private var a1 = 0f
    private var a2 = 0f
    private var a3 = 0f
    private var seed = 0x1F2E3D4C
    private val tmp = FloatArray(CTRL)

    val isActive: Boolean get() = stage != IDLE

    fun setPatch(p: Patch, panOff: Float) {
        patch = p.prepare(sr)
        panOffset = panOff
        val pan = (p.pan + panOff).coerceIn(-1f, 1f)
        gL = Dsp.panL(pan)
        gR = Dsp.panR(pan)
        kill()
    }

    fun kill() {
        stage = IDLE
        gate = false
        level = 0f
        ic1 = 0f
        ic2 = 0f
        offTick = Int.MAX_VALUE
    }

    fun noteOn(midi: Int, vel: Float, legato: Boolean) {
        val p = patch
        velGain = p.gain * (1f - p.velSens + p.velSens * vel)
        fVel = 0.55f + 0.45f * vel
        target = midi.toFloat()
        gate = true
        if (legato && stage != IDLE) {
            if (p.glide <= 0f) note = target
            if (stage == RELEASE) stage = DECAY
            return
        }
        if (stage == IDLE) {
            note = target
            p1 = 0f
            p2 = 0.25f
            pm = 0f
            vibPh = 0f
            ic1 = 0f
            ic2 = 0f
        } else if (p.glide <= 0f) {
            note = target
        }
        stage = ATTACK
        fenv = 1f
        fmEnv = 1f
        penv = 1f
        age = 0f
    }

    fun noteOff() {
        gate = false
        offTick = Int.MAX_VALUE
        if (stage != IDLE) stage = RELEASE
    }

    fun render(n: Int, L: FloatArray, R: FloatArray, D: FloatArray, V: FloatArray, off: Int) {
        if (stage == IDLE) return
        val p = patch
        var done = 0
        while (done < n) {
            val m = min(CTRL, n - done)
            control(p, m)
            osc(p, m)
            if (p.cutoff > 0f) filter(p, m)
            if (p.drive > 0f) drive(p, m)
            if (!envMix(p, m, L, R, D, V, off + done)) return
            done += m
        }
    }

    private fun control(p: Patch, m: Int) {
        if (note != target) {
            note += (target - note) * p.glideCoefCtl
            if (abs(target - note) < 0.003f) note = target
        }
        var semis = note
        if (p.pitchEnv != 0f) {
            semis += p.pitchEnv * penv
            penv *= p.pCoefCtl
        }
        val dt = m / sr
        if (p.vibDepth > 0f) {
            vibPh += p.vibRate * dt
            if (vibPh >= 1f) vibPh -= 1f
            val ramp = ((age - p.vibDelay) * 4f).coerceIn(0f, 1f)
            if (ramp > 0f) semis += p.vibDepth * ramp * Dsp.sine(vibPh)
        }
        age += dt
        val freq = Dsp.midiHz(semis)
        inc1 = (freq / sr).coerceAtMost(0.45f)
        inc2 = (inc1 * p.osc2Ratio).coerceAtMost(0.45f)
        if (p.osc1 == OSC_FM) {
            incM = inc1 * p.fmRatio
            fmIdx = p.fmSustain + (p.fmIndex - p.fmSustain) * fmEnv
            fmEnv *= p.fmCoefCtl
        }
        if (p.pwmDepth > 0f) {
            pwmPh += p.pwmRate * dt
            if (pwmPh >= 1f) pwmPh -= 1f
            curPw = (p.pw + p.pwmDepth * Dsp.sine(pwmPh)).coerceIn(0.05f, 0.95f)
        } else {
            curPw = p.pw
        }
        if (p.cutoff > 0f) {
            var fc = p.cutoff * Dsp.exp2(p.envAmt * fenv * fVel + p.keyTrack * (semis - 60f) / 12f)
            fenv *= p.fCoefCtl
            if (fc < 30f) fc = 30f
            val maxFc = sr * 0.45f
            if (fc > maxFc) fc = maxFc
            val g = tan(PI.toFloat() * fc / sr)
            a1 = 1f / (1f + g * (g + p.k))
            a2 = g * a1
            a3 = g * a2
        }
    }

    private fun osc(p: Patch, m: Int) {
        val t = tmp
        val has2 = p.osc2 != OSC_NONE
        val g1 = if (has2) 1f - p.osc2Mix else 1f
        p1 = oscFill(p.osc1, p1, inc1, t, m, g1, false)
        if (has2) p2 = oscFill(p.osc2, p2, inc2, t, m, p.osc2Mix, true)
        if (p.noise > 0f) {
            val nm = p.noise
            var s = seed
            for (i in 0 until m) {
                s = s xor (s shl 13); s = s xor (s ushr 17); s = s xor (s shl 5)
                t[i] += s * 4.656613e-10f * nm
            }
            seed = s
        }
    }

    private fun oscFill(type: Int, phase: Float, inc: Float, t: FloatArray, m: Int, g: Float, add: Boolean): Float {
        var ph = phase
        when (type) {
            OSC_SAW -> for (i in 0 until m) {
                ph += inc
                if (ph >= 1f) ph -= 1f
                val v = (2f * ph - 1f - Dsp.blep(ph, inc)) * g
                t[i] = if (add) t[i] + v else v
            }
            OSC_PULSE -> {
                val pw = curPw
                val dc = 2f * pw - 1f
                for (i in 0 until m) {
                    ph += inc
                    if (ph >= 1f) ph -= 1f
                    var v = if (ph < pw) 1f else -1f
                    v += Dsp.blep(ph, inc)
                    var q = ph - pw
                    if (q < 0f) q += 1f
                    v -= Dsp.blep(q, inc)
                    v = (v - dc) * g
                    t[i] = if (add) t[i] + v else v
                }
            }
            OSC_TRI -> for (i in 0 until m) {
                ph += inc
                if (ph >= 1f) ph -= 1f
                val v = (1f - 4f * abs(ph - 0.5f)) * g
                t[i] = if (add) t[i] + v else v
            }
            OSC_FM -> {
                var mp = pm
                val im = incM
                val idx = fmIdx
                for (i in 0 until m) {
                    ph += inc
                    if (ph >= 1f) ph -= 1f
                    mp += im
                    if (mp >= 1f) mp -= mp.toInt().toFloat()
                    val v = Dsp.sine(ph + idx * Dsp.sine(mp)) * g
                    t[i] = if (add) t[i] + v else v
                }
                pm = mp
            }
            OSC_NOISE -> {
                var s = seed
                for (i in 0 until m) {
                    s = s xor (s shl 13); s = s xor (s ushr 17); s = s xor (s shl 5)
                    val v = s * 4.656613e-10f * g
                    t[i] = if (add) t[i] + v else v
                }
                seed = s
            }
            else -> for (i in 0 until m) { // OSC_SINE
                ph += inc
                if (ph >= 1f) ph -= 1f
                val v = Dsp.sine(ph) * g
                t[i] = if (add) t[i] + v else v
            }
        }
        return ph
    }

    private fun filter(p: Patch, m: Int) {
        val t = tmp
        var s1 = ic1
        var s2 = ic2
        val c1 = a1
        val c2 = a2
        val c3 = a3
        for (i in 0 until m) {
            val v3 = t[i] - s2
            val v1 = c1 * s1 + c2 * v3
            val v2 = s2 + c2 * s1 + c3 * v3
            s1 = 2f * v1 - s1
            s2 = 2f * v2 - s2
            t[i] = v2
        }
        // Flush denormals / guard against blow-ups.
        if (abs(s1) < 1e-20f) s1 = 0f
        if (abs(s2) < 1e-20f) s2 = 0f
        if (s1.isNaN() || s2.isNaN()) { s1 = 0f; s2 = 0f }
        ic1 = s1
        ic2 = s2
    }

    private fun drive(p: Patch, m: Int) {
        val t = tmp
        val d = 1f + p.drive
        val norm = p.driveNorm
        for (i in 0 until m) t[i] = Dsp.tanhApprox(t[i] * d) * norm
    }

    private fun envMix(p: Patch, m: Int, L: FloatArray, R: FloatArray, D: FloatArray, V: FloatArray, off: Int): Boolean {
        val t = tmp
        var lv = level
        var st = stage
        val atk = p.atkInc
        val dc = p.decCoef
        val sus = p.sustain
        val rc = p.relCoef
        var eg = extGain
        val et = extTarget
        val g = velGain
        val l = gL
        val r = gR
        val ds = p.delay
        val rs = p.reverb
        for (i in 0 until m) {
            when (st) {
                ATTACK -> {
                    lv += atk
                    if (lv >= 1f) { lv = 1f; st = DECAY }
                }
                DECAY -> lv = sus + (lv - sus) * dc
                else -> lv *= rc
            }
            eg += (et - eg) * 0.0015f
            val o = t[i] * lv * g * eg
            val j = off + i
            L[j] += o * l
            R[j] += o * r
            D[j] += o * ds
            V[j] += o * rs
        }
        level = lv
        extGain = eg
        stage = st
        if ((st == RELEASE || (st == DECAY && sus <= 0f)) && lv < 1e-4f) {
            stage = IDLE
            level = 0f
            gate = false
            return false
        }
        return true
    }
}

/** Drum kit tuning for a song. */
internal class Kit(
    val kickTune: Float = 1f,
    val snareTune: Float = 1f,
    val hatTone: Float = 1f,
    val decay: Float = 1f,
    val gain: Float = 1f,
    val reverb: Float = 0.06f,
)

internal const val DR_KICK = 0
internal const val DR_SNARE = 1
internal const val DR_CLAP = 2
internal const val DR_HAT = 3
internal const val DR_OPEN = 4
internal const val DR_SHAKER = 5
internal const val DR_TOM_HI = 6
internal const val DR_TOM_LO = 7
internal const val DR_WOOD = 8
internal const val DR_TOCK = 9
internal const val DR_CRASH = 10
internal const val DR_TIMP = 11

/** Drum channel (voice index) for each drum type; one-voice channels give natural hat choke. */
internal val DRUM_CHANNEL = intArrayOf(0, 1, 1, 2, 2, 3, 4, 4, 5, 5, 6, 4)
internal const val DRUM_CHANNELS = 8
internal const val COMET_DRUM_CHANNEL = 7

/** Synthesized drum voice: pitched sine body(ies), filtered noise, click and clap bursts. */
internal class DrumVoice(private val sr: Float) {
    var active = false
        private set
    var extTarget = 1f
    var extGain = 1f

    private var tPh = 0f
    private var tF0 = 0f
    private var tF1 = 0f
    private var tP = 0f
    private var tPc = 0f
    private var tA = 0f
    private var tAc = 0f
    private var t2Ph = 0f
    private var t2F = 0f
    private var t2A = 0f
    private var t2Ac = 0f
    private var nA = 0f
    private var nAc = 0f
    private var nMode = 0
    private var a1 = 0f
    private var a2 = 0f
    private var a3 = 0f
    private var k = 1f
    private var ic1 = 0f
    private var ic2 = 0f
    private var atkEnv = 0f
    private var atkC = 0f
    private var bursts = 0
    private var burstTimer = 0
    private var burstLen = 0
    private var burstPeak = 0f
    private var tailCoef = 0f
    private var clickA = 0f
    private var clickC = 0f
    private var gain = 1f
    private var gL = 0.7071f
    private var gR = 0.7071f
    private var rev = 0f
    private var drv = 0f
    private var seed = 0x13579BDF

    private fun c60(sec: Float) = Dsp.decay60(sec, sr)
    private fun tau(sec: Float) = kotlin.math.exp(-1.0 / (sec * sr)).toFloat()

    private fun setFilter(mode: Int, fc: Float, kk: Float) {
        nMode = mode
        k = kk
        val g = tan(PI.toFloat() * fc.coerceIn(30f, sr * 0.45f) / sr)
        a1 = 1f / (1f + g * (g + kk))
        a2 = g * a1
        a3 = g * a2
    }

    fun kill() {
        active = false
        tA = 0f; t2A = 0f; nA = 0f; clickA = 0f; bursts = 0
    }

    fun trigger(type: Int, vel: Float, kit: Kit, pan: Float) {
        tA = 0f; t2A = 0f; nA = 0f; clickA = 0f; bursts = 0; atkEnv = 0f; drv = 0f
        val dk = kit.decay
        var g = 1f
        var p = pan
        when (type) {
            DR_KICK -> {
                tF0 = 165f * kit.kickTune; tF1 = 52f * kit.kickTune; tP = 1f; tPc = tau(0.03f)
                tA = 1f; tAc = c60(0.42f * dk); clickA = 0.45f; clickC = c60(0.005f); drv = 0.6f
                g = 0.55f; p = 0f; rev = 0.02f
            }
            DR_SNARE -> {
                tF0 = 215f * kit.snareTune; tF1 = 182f * kit.snareTune; tP = 1f; tPc = tau(0.012f)
                tA = 0.55f; tAc = c60(0.12f * dk)
                t2F = 335f * kit.snareTune; t2A = 0.28f; t2Ac = c60(0.07f * dk)
                setFilter(3, 1700f, 1.3f); nA = 0.75f; nAc = c60(0.21f * dk)
                g = 0.42f; rev = kit.reverb * 2.2f
            }
            DR_CLAP -> {
                setFilter(2, 1350f, 0.9f); burstPeak = 1f; nA = 1f; burstLen = (0.0095f * sr).toInt()
                burstTimer = burstLen; bursts = 2; nAc = c60(0.012f); tailCoef = c60(0.24f * dk)
                g = 0.5f; rev = kit.reverb * 2.6f
            }
            DR_HAT -> {
                setFilter(3, 7600f * kit.hatTone, 1.1f); nA = 0.7f; nAc = c60(0.05f * dk)
                g = 0.2f; p = pan + 0.25f; rev = kit.reverb
            }
            DR_OPEN -> {
                setFilter(3, 6600f * kit.hatTone, 1.1f); nA = 0.6f; nAc = c60(0.34f * dk)
                g = 0.17f; p = pan + 0.25f; rev = kit.reverb
            }
            DR_SHAKER -> {
                setFilter(2, 6800f * kit.hatTone, 1.0f); nA = 0.9f; nAc = c60(0.085f * dk)
                atkEnv = 1f; atkC = tau(0.006f)
                g = 0.2f; p = pan - 0.3f; rev = kit.reverb
            }
            DR_TOM_HI, DR_TOM_LO -> {
                val hi = type == DR_TOM_HI
                tF0 = if (hi) 235f else 150f; tF1 = if (hi) 168f else 102f; tP = 1f; tPc = tau(0.06f)
                tA = 1f; tAc = c60(0.38f * dk)
                setFilter(1, 1800f, 1.4f); nA = 0.18f; nAc = c60(0.05f)
                g = 0.42f; p = pan + if (hi) 0.2f else -0.2f; rev = kit.reverb * 2f
            }
            DR_WOOD, DR_TOCK -> {
                val tick = type == DR_WOOD
                tF0 = if (tick) 1950f else 1180f; tF1 = tF0 * 0.97f; tP = 1f; tPc = tau(0.004f)
                tA = 1f; tAc = c60(if (tick) 0.045f else 0.06f)
                t2F = tF0 * 2.76f; t2A = 0.25f; t2Ac = c60(0.018f)
                setFilter(2, if (tick) 3200f else 2100f, 1.2f); nA = 0.35f; nAc = c60(0.008f)
                g = 0.2f; p = pan + if (tick) 0.3f else -0.3f; rev = kit.reverb * 1.5f
            }
            DR_CRASH -> {
                setFilter(3, 4300f * kit.hatTone, 1.2f); nA = 0.7f; nAc = c60(1.5f * dk)
                atkEnv = 1f; atkC = tau(0.002f)
                g = 0.16f; p = pan - 0.15f; rev = kit.reverb * 2f
            }
            DR_TIMP -> {
                tF0 = 112f; tF1 = 92f; tP = 1f; tPc = tau(0.09f)
                tA = 1f; tAc = c60(1.7f * dk)
                t2F = 141f; t2A = 0.4f; t2Ac = c60(1.0f * dk)
                setFilter(1, 700f, 1.2f); nA = 0.35f; nAc = c60(0.12f)
                g = 0.55f; rev = 0.25f
            }
        }
        gain = g * kit.gain * (0.35f + 0.65f * vel)
        gL = Dsp.panL(p)
        gR = Dsp.panR(p)
        if (!active) { ic1 = 0f; ic2 = 0f; tPh = 0f; t2Ph = 0f }
        tPh = 0f
        active = true
    }

    fun render(n: Int, L: FloatArray, R: FloatArray, V: FloatArray, off: Int) {
        if (!active) return
        val inv = 1f / sr
        var eg = extGain
        val et = extTarget
        val l = gL
        val r = gR
        val rv = rev
        val g = gain
        var s1 = ic1
        var s2 = ic2
        var sd = seed
        for (i in 0 until n) {
            var s = 0f
            if (tA > 1e-4f) {
                val f = tF1 + (tF0 - tF1) * tP
                tP *= tPc
                tPh += f * inv
                if (tPh >= 1f) tPh -= 1f
                s += Dsp.sine(tPh) * tA
                tA *= tAc
            }
            if (t2A > 1e-4f) {
                t2Ph += t2F * inv
                if (t2Ph >= 1f) t2Ph -= 1f
                s += Dsp.sine(t2Ph) * t2A
                t2A *= t2Ac
            }
            if (nA > 1e-4f || bursts > 0) {
                sd = sd xor (sd shl 13); sd = sd xor (sd ushr 17); sd = sd xor (sd shl 5)
                val nz = sd * 4.656613e-10f
                val v3 = nz - s2
                val v1 = a1 * s1 + a2 * v3
                val v2 = s2 + a2 * s1 + a3 * v3
                s1 = 2f * v1 - s1
                s2 = 2f * v2 - s2
                val y = when (nMode) {
                    1 -> v2
                    2 -> v1 * k
                    else -> nz - k * v1 - v2
                }
                var amp = nA
                if (atkEnv > 1e-4f) {
                    amp *= 1f - atkEnv
                    atkEnv *= atkC
                }
                s += y * amp
                nA *= nAc
                if (bursts > 0) {
                    burstTimer--
                    if (burstTimer <= 0) {
                        bursts--
                        nA = burstPeak * 0.85f
                        burstTimer = burstLen
                        if (bursts == 0) nAc = tailCoef
                    }
                }
            }
            if (clickA > 1e-4f) {
                sd = sd xor (sd shl 13); sd = sd xor (sd ushr 17); sd = sd xor (sd shl 5)
                s += sd * 4.656613e-10f * clickA
                clickA *= clickC
            }
            if (drv > 0f) s = Dsp.tanhApprox(s * (1f + drv))
            eg += (et - eg) * 0.0015f
            val o = s * g * eg
            val j = off + i
            L[j] += o * l
            R[j] += o * r
            V[j] += o * rv
        }
        seed = sd
        ic1 = if (abs(s1) < 1e-20f || s1.isNaN()) 0f else s1
        ic2 = if (abs(s2) < 1e-20f || s2.isNaN()) 0f else s2
        extGain = eg
        if (tA <= 1e-4f && t2A <= 1e-4f && nA <= 1e-4f && clickA <= 1e-4f && bursts == 0) active = false
    }
}
