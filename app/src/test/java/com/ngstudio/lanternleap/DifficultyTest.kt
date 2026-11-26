package com.ngstudio.lanternleap

import com.ngstudio.lanternleap.level.Difficulty
import com.ngstudio.lanternleap.level.LevelCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DifficultyTest {
    @Test
    fun strictlyIncreasingAcrossAllLevels() {
        var prev = -1f
        for (n in 1..LevelCatalog.TOTAL_LEVELS) {
            val d = Difficulty.of(n)
            assertTrue("level $n difficulty $d not > $prev", d > prev || (n == 1 && d == 0f))
            prev = d
        }
        assertEquals(0f, Difficulty.of(1), 1e-6f)
        assertEquals(1f, Difficulty.of(10_000), 0.001f)
    }

    @Test
    fun everyFiveLevelsIsARealStep() {
        for (t in 1 until 2000) {
            val first = Difficulty.of(t * 5 + 1)       // first level of tier t
            val lastPrev = Difficulty.of(t * 5)        // last level of tier t-1
            val insideRamp = Difficulty.of(t * 5) - Difficulty.of(t * 5 - 4)
            assertTrue("tier $t boundary step must exceed in-tier ramp", first - lastPrev > insideRamp)
        }
    }

    @Test
    fun parametersNeverExceedPhysics() {
        for (n in 1..LevelCatalog.TOTAL_LEVELS) {
            val p = Difficulty.Params(n)
            assertTrue(p.maxGap in 2..4)
            assertTrue(p.minPlatform in 2..5)
            assertTrue(p.length in 220..600)
        }
    }
}
