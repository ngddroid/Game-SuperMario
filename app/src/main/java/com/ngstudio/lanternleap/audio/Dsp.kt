package com.ngstudio.lanternleap.audio

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

/** Shared DSP helpers. Pure Kotlin, allocation-free after class init. */
internal object Dsp {
    const val SINE_SIZE = 4096
    const val SINE_SIZE_F = 4096f
    const val TWO_PI_F = (2.0 * PI).toFloat()

    @JvmField
    val SINE = FloatArray(SINE_SIZE + 1).also { t ->
        for (i in 0..SINE_SIZE) t[i] = sin(2.0 * PI * i / SINE_SIZE).toFloat()
    }

    /** sin(2*pi*phase) by table lookup with linear interpolation. Valid for phase > -16. */
    @JvmStatic
    fun sine(phase: Float): Float {
        val t = phase + 16f
        val f = (t - t.toInt()) * SINE_SIZE_F
        val i = f.toInt()
        val a = SINE[i]
        return a + (SINE[i + 1] - a) * (f - i)
    }

    /** PolyBLEP residual for a unit downward step at phase 0. */
    @JvmStatic
    fun blep(t: Float, dt: Float): Float {
        if (t < dt) {
            val x = t / dt
            return x + x - x * x - 1f
        }
        if (t > 1f - dt) {
            val x = (t - 1f) / dt
            return x * x + x + x + 1f
        }
        return 0f
    }

    @JvmStatic
    fun midiHz(note: Float): Float = (440.0 * 2.0.pow((note - 69.0) / 12.0)).toFloat()

    @JvmStatic
    fun exp2(x: Float): Float = 2.0.pow(x.toDouble()).toFloat()

    /** Per-sample multiplier that decays by 60 dB over [seconds]. */
    @JvmStatic
    fun decay60(seconds: Float, rate: Float): Float =
        if (seconds <= 0f) 0f else exp(-6.9077554 / (seconds.toDouble() * rate)).toFloat()

    /** One-pole smoothing coefficient for time constant [seconds]. */
    @JvmStatic
    fun onePole(seconds: Float, rate: Float): Float =
        if (seconds <= 0f) 1f else (1.0 - exp(-1.0 / (seconds.toDouble() * rate))).toFloat()

    /** One-pole lowpass coefficient for cutoff [hz]. */
    @JvmStatic
    fun lpCoef(hz: Float, rate: Float): Float = (1.0 - exp(-2.0 * PI * hz / rate)).toFloat()

    /** Rational tanh approximation, exact-ish within |x|<3 and clamped outside. */
    @JvmStatic
    fun tanhApprox(x: Float): Float {
        val c = if (x > 3f) 3f else if (x < -3f) -3f else x
        val c2 = c * c
        return c * (27f + c2) / (27f + 9f * c2)
    }

    /** Transparent below 0.75, smoothly saturating towards (but never reaching) 1.0 above it. */
    @JvmStatic
    fun softClip(x: Float): Float {
        val a = abs(x)
        if (a <= 0.75f) return x
        val o = (a - 0.75f) * 4f
        val y = 0.75f + 0.25f * (o / (1f + o))
        return if (x < 0f) -y else y
    }

    /** Equal-power pan gains for pan in -1..1. */
    @JvmStatic
    fun panL(pan: Float): Float = kotlin.math.cos((pan.coerceIn(-1f, 1f) + 1f) * 0.25f * PI.toFloat())

    @JvmStatic
    fun panR(pan: Float): Float = kotlin.math.sin((pan.coerceIn(-1f, 1f) + 1f) * 0.25f * PI.toFloat())
}
