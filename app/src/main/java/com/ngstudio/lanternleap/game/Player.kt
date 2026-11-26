package com.ngstudio.lanternleap.game

import com.ngstudio.lanternleap.core.MathX
import com.ngstudio.lanternleap.physics.Phys
import com.ngstudio.lanternleap.physics.PlayerSim
import kotlin.math.abs
import kotlin.math.sqrt

class Player(maxHearts: Int) {
    val sim = PlayerSim()
    var power = SMALL
    var hasLeaf = false
    var comet = 0f
    var maxHearts = maxHearts
    var hearts = maxHearts
    var invuln = 0f
    var shieldHits = 0
    var throwCool = 0f

    // visual / animation state (read by the renderer)
    var visualScale = 1f
    var growFlash = 0f
    var runPhase = 0f
    var squashX = 1f; var squashY = 1f
    var blinkTimer = 2f
    var blink = 0f
    var expression = EXPR_NORMAL
    var exprTimer = 0f
    var twirlSpin = 0f
    var hurtTimer = 0f
    var landTimer = 0f
    var throwAnim = 0f
    var idleTime = 0f
    var deadAnim = 0f
    var winAnim = 0f
    var prevX = 0f; var prevY = 0f

    // scarf rope (verlet), points relative to world
    val scarfN = 7
    val sx = FloatArray(scarfN); val sy = FloatArray(scarfN); val spx = FloatArray(scarfN); val spy = FloatArray(scarfN)
    var scarfInit = false

    val big get() = power != SMALL

    fun applySize() {
        if (big) sim.setSize(Phys.BIG_W, Phys.BIG_H) else sim.setSize(Phys.SMALL_W, Phys.SMALL_H)
    }

    fun setExpression(e: Int, time: Float) { expression = e; exprTimer = time }

    fun animate(dt: Float, groundSpeed: Float) {
        val target = if (big) 1.42f else 1f
        visualScale = MathX.damp(visualScale, target, 14f, dt)
        if (growFlash > 0f) growFlash -= dt
        if (abs(groundSpeed) > 0.3f && sim.grounded) runPhase += abs(groundSpeed) * dt * 1.55f
        squashX = MathX.damp(squashX, 1f, 12f, dt); squashY = MathX.damp(squashY, 1f, 12f, dt)
        blinkTimer -= dt
        if (blinkTimer <= 0f) { blink = 0.12f; blinkTimer = 2f + (abs(sim.x * 7.3f) % 2.5f) }
        if (blink > 0f) blink -= dt
        if (exprTimer > 0f) { exprTimer -= dt; if (exprTimer <= 0f) expression = EXPR_NORMAL }
        if (twirlSpin > 0f) twirlSpin -= dt
        if (hurtTimer > 0f) hurtTimer -= dt
        if (landTimer > 0f) landTimer -= dt
        if (throwAnim > 0f) throwAnim -= dt
        idleTime = if (sim.grounded && abs(sim.vx) < 0.2f) idleTime + dt else 0f
    }

    /** Verlet scarf anchored at the neck; called once per fixed step. */
    fun updateScarf(anchorX: Float, anchorY: Float, wind: Float) {
        if (!scarfInit) { for (i in 0 until scarfN) { sx[i] = anchorX - i * 0.09f * sim.facing; sy[i] = anchorY; spx[i] = sx[i]; spy[i] = sy[i] }; scarfInit = true }
        sx[0] = anchorX; sy[0] = anchorY; spx[0] = anchorX; spy[0] = anchorY
        val seg = 0.085f * visualScale
        for (i in 1 until scarfN) {
            val vx = (sx[i] - spx[i]) * 0.9f; val vy = (sy[i] - spy[i]) * 0.9f
            spx[i] = sx[i]; spy[i] = sy[i]
            sx[i] += vx - sim.facing * 0.0035f + wind * 0.002f; sy[i] += vy - 0.0045f
        }
        repeat(3) {
            for (i in 1 until scarfN) {
                val dx = sx[i] - sx[i - 1]; val dy = sy[i] - sy[i - 1]
                val d = sqrt(dx * dx + dy * dy).coerceAtLeast(1e-5f)
                val diff = (d - seg) / d
                if (i == 1) { sx[i] -= dx * diff; sy[i] -= dy * diff }
                else { sx[i] -= dx * diff * 0.5f; sy[i] -= dy * diff * 0.5f; sx[i - 1] += dx * diff * 0.5f; sy[i - 1] += dy * diff * 0.5f }
            }
        }
    }

    companion object {
        const val SMALL = 0; const val BIG = 1; const val SPARK = 2
        const val EXPR_NORMAL = 0; const val EXPR_HAPPY = 1; const val EXPR_HURT = 2; const val EXPR_FOCUS = 3; const val EXPR_WIDE = 4
    }
}
