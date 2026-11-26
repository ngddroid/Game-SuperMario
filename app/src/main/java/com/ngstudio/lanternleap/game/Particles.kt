package com.ngstudio.lanternleap.game

import com.ngstudio.lanternleap.core.MathX
import kotlin.random.Random

/** Pooled particles. Kind selects the sprite in the renderer. Colour is ARGB hex; additive draws as glow. */
class Particles(cap: Int = 900) {
    val n = cap
    val x = FloatArray(cap); val y = FloatArray(cap); val vx = FloatArray(cap); val vy = FloatArray(cap)
    val life = FloatArray(cap); val maxLife = FloatArray(cap); val size = FloatArray(cap); val size1 = FloatArray(cap)
    val rot = FloatArray(cap); val vrot = FloatArray(cap); val grav = FloatArray(cap); val drag = FloatArray(cap)
    val color = IntArray(cap); val kind = IntArray(cap); val additive = BooleanArray(cap); val front = BooleanArray(cap)
    val alive = BooleanArray(cap)
    private var cursor = 0
    var count = 0; private set
    private val rnd = Random(7)

    fun spawn(k: Int, px: Float, py: Float, pvx: Float, pvy: Float, lifeS: Float, s0: Float, s1: Float, col: Int,
              g: Float = 0f, d: Float = 0f, add: Boolean = false, r: Float = 0f, vr: Float = 0f, fg: Boolean = true) {
        var i = cursor; var guard = 0
        while (alive[i] && guard < n) { i = (i + 1) % n; guard++ }
        if (alive[i]) i = cursor // overwrite oldest-ish
        cursor = (i + 1) % n
        if (!alive[i]) count++
        alive[i] = true; kind[i] = k; x[i] = px; y[i] = py; vx[i] = pvx; vy[i] = pvy; life[i] = lifeS; maxLife[i] = lifeS
        size[i] = s0; size1[i] = s1; color[i] = col; grav[i] = g; drag[i] = d; additive[i] = add; rot[i] = r; vrot[i] = vr; front[i] = fg
    }

    fun update(dt: Float) {
        for (i in 0 until n) {
            if (!alive[i]) continue
            life[i] -= dt
            if (life[i] <= 0f) { alive[i] = false; count--; continue }
            vy[i] -= grav[i] * dt
            if (drag[i] > 0f) { val k = 1f - drag[i] * dt; vx[i] *= k; vy[i] *= k }
            x[i] += vx[i] * dt; y[i] += vy[i] * dt; rot[i] += vrot[i] * dt
        }
    }

    fun clear() { java.util.Arrays.fill(alive, false); count = 0 }
    fun r(a: Float, b: Float) = a + (b - a) * rnd.nextFloat()

    // ---- presets ----
    fun dust(px: Float, py: Float, dir: Float = 0f, amount: Int = 5, col: Int = 0xFFFFFFFF.toInt()) {
        repeat(amount) { spawn(K_DUST, px + r(-0.2f, 0.2f), py + r(0f, 0.1f), dir * r(0.5f, 2f) + r(-1f, 1f), r(0.3f, 1.4f), r(0.3f, 0.55f), r(0.18f, 0.3f), r(0.4f, 0.6f), col, -0.5f, 2f) }
    }
    fun sparkle(px: Float, py: Float, col: Int, amount: Int = 8, speed: Float = 4f) {
        repeat(amount) {
            val a = r(0f, MathX.TAU); val s = r(speed * 0.4f, speed)
            spawn(K_SPARKLE, px, py, kotlin.math.cos(a) * s, kotlin.math.sin(a) * s, r(0.3f, 0.6f), r(0.25f, 0.4f), 0f, col, 2f, 3f, true, r(0f, 3f), r(-6f, 6f))
        }
    }
    fun ring(px: Float, py: Float, col: Int, s0: Float = 0.3f, s1: Float = 1.6f, lifeS: Float = 0.35f) = spawn(K_RING, px, py, 0f, 0f, lifeS, s0, s1, col, add = true)
    fun glowPuff(px: Float, py: Float, col: Int, s: Float = 1.2f, lifeS: Float = 0.3f) = spawn(K_GLOW, px, py, 0f, 0f, lifeS, s, s * 1.6f, col, add = true)
    fun poof(px: Float, py: Float, col: Int = 0xFFFFFFFF.toInt(), amount: Int = 8) {
        repeat(amount) { val a = r(0f, MathX.TAU); spawn(K_SMOKE, px, py, kotlin.math.cos(a) * r(1f, 3f), kotlin.math.sin(a) * r(1f, 3f), r(0.35f, 0.6f), r(0.3f, 0.5f), r(0.7f, 1.0f), col, -1f, 3f, r = r(0f, 3f)) }
    }
    fun debris(px: Float, py: Float, col: Int, amount: Int = 6) {
        repeat(amount) { spawn(K_CHUNK, px + r(-0.3f, 0.3f), py + r(-0.3f, 0.3f), r(-4f, 4f), r(4f, 10f), r(0.6f, 1.0f), r(0.18f, 0.32f), r(0.1f, 0.2f), col, 30f, 0f, false, r(0f, 3f), r(-10f, 10f)) }
    }
    fun confetti(px: Float, py: Float, amount: Int = 40) {
        val cols = intArrayOf(0xFFFF5A6E.toInt(), 0xFFFFD23A.toInt(), 0xFF5BD14A.toInt(), 0xFF3DB6F0.toInt(), 0xFF9A6AFF.toInt(), 0xFFFF8A3A.toInt())
        repeat(amount) { spawn(K_CONFETTI, px + r(-1f, 1f), py, r(-6f, 6f), r(6f, 15f), r(1.4f, 2.4f), r(0.16f, 0.24f), r(0.16f, 0.24f), cols[it % cols.size], 12f, 1.2f, false, r(0f, 3f), r(-12f, 12f)) }
    }
    fun firework(px: Float, py: Float, col: Int) {
        repeat(36) { val a = it / 36f * MathX.TAU; val s = r(5f, 7f); spawn(K_SPARKLE, px, py, kotlin.math.cos(a) * s, kotlin.math.sin(a) * s, r(0.7f, 1.1f), 0.32f, 0.05f, col, 4f, 1.5f, true) }
        glowPuff(px, py, col, 2.5f, 0.4f)
    }

    companion object {
        const val K_DUST = 0; const val K_SPARKLE = 1; const val K_RING = 2; const val K_GLOW = 3; const val K_SMOKE = 4
        const val K_CHUNK = 5; const val K_CONFETTI = 6; const val K_LEAF = 7; const val K_SNOW = 8; const val K_RAIN = 9
        const val K_BUBBLE = 10; const val K_EMBER = 11; const val K_STAR = 12; const val K_COIN = 13; const val K_STREAK = 14
    }
}
