package com.ngstudio.lanternleap.core

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

object MathX {
    const val TAU = (PI * 2).toFloat()
    fun clamp(v: Float, a: Float, b: Float) = if (v < a) a else if (v > b) b else v
    fun clamp(v: Int, a: Int, b: Int) = if (v < a) a else if (v > b) b else v
    fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t
    fun approach(v: Float, target: Float, step: Float): Float =
        if (v < target) minOf(v + step, target) else maxOf(v - step, target)
    /** Frame-rate independent exponential smoothing. */
    fun damp(a: Float, b: Float, lambda: Float, dt: Float) = lerp(a, b, 1f - exp(-lambda * dt))
    fun smoothstep(t: Float): Float { val x = clamp(t, 0f, 1f); return x * x * (3 - 2 * x) }
    fun easeOutBack(t: Float): Float { val c1 = 1.70158f; val c3 = c1 + 1; val x = t - 1; return 1 + c3 * x * x * x + c1 * x * x }
    fun easeOutCubic(t: Float): Float { val x = 1 - clamp(t, 0f, 1f); return 1 - x * x * x }
    fun easeInOutSine(t: Float): Float = -(cos(PI.toFloat() * t) - 1) / 2
    fun easeOutElastic(t: Float): Float {
        if (t <= 0f) return 0f; if (t >= 1f) return 1f
        val c4 = TAU / 3f
        return (2.0.pow(-10.0 * t).toFloat() * sin((t * 10 - 0.75f) * c4) + 1)
    }
    fun sinf(x: Float) = sin(x)
    fun cosf(x: Float) = cos(x)
    fun absf(x: Float) = abs(x)
    fun hash01(x: Int, y: Int = 0, s: Int = 0): Float {
        var h = x * 374761393 + y * 668265263 + s * 982451653
        h = (h xor (h ushr 13)) * 1274126177
        h = h xor (h ushr 16)
        return (h and 0xFFFFFF) / 16777216f
    }
    /** Smooth 1D value noise in [0,1]. */
    fun noise1(x: Float, seed: Int = 0): Float {
        val i = kotlin.math.floor(x).toInt(); val f = x - i
        val a = hash01(i, 0, seed); val b = hash01(i + 1, 0, seed)
        val t = f * f * (3 - 2 * f)
        return a + (b - a) * t
    }
}
