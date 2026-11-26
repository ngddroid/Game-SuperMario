package com.ngstudio.lanternleap.audio

import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sqrt

/** Stereo ping-pong delay with lowpassed feedback and smoothed delay time. Mono send in, stereo out. */
internal class PingPongDelay(private val sr: Float, maxSeconds: Float = 1.6f) {
    private val size: Int
    private val mask: Int
    private val bl: FloatArray
    private val br: FloatArray
    private var w = 0
    private var d = 0.3f * sr
    private var target = 0.3f * sr
    private var fbRoot = 0.55f
    var wet = 0.55f
    private var lpL = 0f
    private var lpR = 0f
    private val lpC = Dsp.lpCoef(3800f, sr)

    init {
        var s = 1
        while (s < (maxSeconds * sr).toInt() + 4) s = s shl 1
        size = s
        mask = s - 1
        bl = FloatArray(s)
        br = FloatArray(s)
    }

    fun setTime(seconds: Float, immediate: Boolean = false) {
        target = (seconds * sr).coerceIn(64f, (size - 8).toFloat())
        if (immediate) d = target
    }

    fun setFeedback(fb: Float) {
        fbRoot = sqrt(fb.coerceIn(0f, 0.85f))
    }

    fun clear() {
        bl.fill(0f); br.fill(0f); lpL = 0f; lpR = 0f
    }

    fun process(input: FloatArray, L: FloatArray, R: FloatArray, toReverb: FloatArray, n: Int, revAmt: Float) {
        val fb = fbRoot
        val wt = wet
        val sz = size.toFloat()
        var dd = d
        val tg = target
        var wp = w
        var ll = lpL
        var lr = lpR
        val c = lpC
        for (i in 0 until n) {
            dd += (tg - dd) * 0.00025f
            val pos = wp - dd + sz
            val i0 = pos.toInt()
            val fr = pos - i0
            val a = i0 and mask
            val b = (i0 + 1) and mask
            val yl = bl[a] + (bl[b] - bl[a]) * fr
            val yr = br[a] + (br[b] - br[a]) * fr
            ll += (yl - ll) * c
            lr += (yr - lr) * c
            bl[wp] = input[i] + lr * fb
            br[wp] = ll * fb
            wp = (wp + 1) and mask
            L[i] += yl * wt
            R[i] += yr * wt
            toReverb[i] += (yl + yr) * revAmt
        }
        if (abs(ll) < 1e-20f) ll = 0f
        if (abs(lr) < 1e-20f) lr = 0f
        d = dd; w = wp; lpL = ll; lpR = lr
    }
}

/**
 * Small 4-line feedback-delay-network reverb with two input diffusers, per-line damping and a
 * Hadamard mixing matrix. Mono in, stereo out. ~40 flops per sample.
 */
internal class FdnReverb(private val sr: Float) {
    private val scale = sr / 44100f
    private val lens = intArrayOf(1423, 1601, 1777, 1949).map { (it * scale).toInt() }.toIntArray()
    private val l0 = FloatArray(lens[0])
    private val l1 = FloatArray(lens[1])
    private val l2 = FloatArray(lens[2])
    private val l3 = FloatArray(lens[3])
    private var p0 = 0
    private var p1 = 0
    private var p2 = 0
    private var p3 = 0
    private var lp0 = 0f
    private var lp1 = 0f
    private var lp2 = 0f
    private var lp3 = 0f
    private var g0 = 0f
    private var g1 = 0f
    private var g2 = 0f
    private var g3 = 0f
    private var dampC = 0.6f
    private val ap1 = FloatArray((223 * scale).toInt().coerceAtLeast(8))
    private val ap2 = FloatArray((337 * scale).toInt().coerceAtLeast(8))
    private var a1p = 0
    private var a2p = 0
    var wet = 0.6f

    init {
        setTime(1.4f, 0.35f)
    }

    /** [rt60] seconds; [damping] 0 (bright) .. 1 (dark). */
    fun setTime(rt60: Float, damping: Float) {
        val t = rt60.coerceIn(0.2f, 6f)
        fun g(len: Int) = 10.0.pow(-3.0 * len / (t * sr)).toFloat()
        g0 = g(lens[0]); g1 = g(lens[1]); g2 = g(lens[2]); g3 = g(lens[3])
        dampC = 1f - 0.85f * damping.coerceIn(0f, 1f)
    }

    fun clear() {
        l0.fill(0f); l1.fill(0f); l2.fill(0f); l3.fill(0f); ap1.fill(0f); ap2.fill(0f)
        lp0 = 0f; lp1 = 0f; lp2 = 0f; lp3 = 0f
    }

    fun process(input: FloatArray, L: FloatArray, R: FloatArray, n: Int) {
        val dc = dampC
        val wt = wet * 0.5f
        for (i in 0 until n) {
            // Input diffusion (Schroeder allpasses, g = 0.6).
            var x = input[i]
            var b = ap1[a1p]
            var y = b - 0.6f * x
            ap1[a1p] = x + 0.6f * y
            if (++a1p >= ap1.size) a1p = 0
            x = y
            b = ap2[a2p]
            y = b - 0.6f * x
            ap2[a2p] = x + 0.6f * y
            if (++a2p >= ap2.size) a2p = 0
            x = y

            val d0 = l0[p0]
            val d1 = l1[p1]
            val d2 = l2[p2]
            val d3 = l3[p3]
            lp0 += (d0 - lp0) * dc
            lp1 += (d1 - lp1) * dc
            lp2 += (d2 - lp2) * dc
            lp3 += (d3 - lp3) * dc
            val s01 = lp0 + lp1
            val m01 = lp0 - lp1
            val s23 = lp2 + lp3
            val m23 = lp2 - lp3
            l0[p0] = x + (s01 + s23) * 0.5f * g0
            l1[p1] = x + (m01 + m23) * 0.5f * g1
            l2[p2] = x + (s01 - s23) * 0.5f * g2
            l3[p3] = x + (m01 - m23) * 0.5f * g3
            if (++p0 >= l0.size) p0 = 0
            if (++p1 >= l1.size) p1 = 0
            if (++p2 >= l2.size) p2 = 0
            if (++p3 >= l3.size) p3 = 0
            L[i] += (d0 + d2) * wt
            R[i] += (d1 + d3) * wt
        }
        if (abs(lp0) < 1e-20f) lp0 = 0f
        if (abs(lp1) < 1e-20f) lp1 = 0f
        if (abs(lp2) < 1e-20f) lp2 = 0f
        if (abs(lp3) < 1e-20f) lp3 = 0f
    }
}
