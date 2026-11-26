package com.ngstudio.lanternleap.level

import kotlin.math.ln
import kotlin.math.roundToInt

/**
 * Difficulty script: strictly harder every 5 levels.
 *   tier t = (level-1)/5, D(t) = ln(1 + t/4) / ln(1 + 2000/4)
 *   d(n)  = D(t) + 0.3 * (D(t+1) - D(t)) * pos/4   (gentle ramp inside a tier, a real step every 5 levels)
 * d(n) is strictly increasing from 0 (level 1) to ~1 (level 10000).
 */
object Difficulty {
    const val TIER_SIZE = 5
    private const val TIERS = LevelCatalog.TOTAL_LEVELS / TIER_SIZE
    private val DENOM = ln(1.0 + TIERS / 4.0)
    fun tierCurve(t: Int): Double = ln(1.0 + t / 4.0) / DENOM

    fun of(level: Int): Float {
        val n = level.coerceIn(1, LevelCatalog.TOTAL_LEVELS)
        val t = (n - 1) / TIER_SIZE
        val p = (n - 1) % TIER_SIZE
        val a = tierCurve(t)
        val b = tierCurve(t + 1)
        return (a + 0.3 * (b - a) * p / (TIER_SIZE - 1).toDouble()).toFloat().coerceIn(0f, 1f)
    }

    /** Parameters derived from d, used by the generator. */
    class Params(val level: Int) {
        val d = of(level)
        val length = (220 + 380 * d).roundToInt()                  // columns of main path (~1-3 minutes of play)
        val maxGap = (2 + (2.4f * d + 0.35f).toInt()).coerceAtMost(4) // never beyond physics reach
        val enemyPer10 = 0.6f + 3.4f * d
        val enemySpeed = 1f + 0.6f * d
        val hazardPer10 = if (level < LevelCatalog.UNLOCK_SPIKES) 0f else 0.25f + 2.25f * d
        val minPlatform = (5f - 3f * d).roundToInt().coerceIn(2, 5)
        val crates = (4f - 3f * d).roundToInt().coerceIn(1, 4)
        val checkpoints = if (length > 450) 3 else 2
        val moverSpeed = 1.5f + 2f * d
        val turretInterval = 3f - 1.6f * d
        val coinsTarget = (length * 0.45f).roundToInt()
        val precision = d  // used to tighten platform sizes / spacing
    }
}
