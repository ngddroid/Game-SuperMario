package com.ngstudio.lanternleap

import com.ngstudio.lanternleap.level.E
import com.ngstudio.lanternleap.level.LevelCatalog
import com.ngstudio.lanternleap.level.LevelGenerator
import com.ngstudio.lanternleap.level.LevelValidator
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.Executors
import java.util.concurrent.Future
import java.util.concurrent.atomic.AtomicInteger

class LevelGenerationTest {

    @Test
    fun deterministic() {
        for (n in intArrayOf(1, 7, 11, 55, 123, 999, 4321, 10_000)) {
            val a = LevelGenerator.generate(n); val b = LevelGenerator.generate(n)
            assertArrayEquals("level $n tiles", a.tiles, b.tiles)
            assertEquals(a.spawns.size, b.spawns.size)
        }
    }

    @Test
    fun sampleLevelsAreValid() {
        val sample = (1..60) + listOf(61, 71, 81, 91, 100, 101, 151, 201, 251, 301, 351, 401, 451, 500, 777, 1000, 2500, 5000, 7500, 9999, 10_000)
        for (n in sample) checkLevel(n)
    }

    /** The big one: every one of the 10,000 levels must generate and be proven finishable. */
    @Test
    fun allTenThousandLevelsAreValid() {
        val from = System.getProperty("levels.from")?.toIntOrNull() ?: 1
        val to = System.getProperty("levels.to")?.toIntOrNull() ?: LevelCatalog.TOTAL_LEVELS
        val pool = Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors())
        val fallbacks = AtomicInteger(); val attempts = AtomicInteger()
        val t0 = System.currentTimeMillis()
        val futures = ArrayList<Future<*>>()
        for (n in from..to) futures.add(pool.submit {
            val lvl = LevelGenerator.generate(n)
            attempts.addAndGet(lvl.generationAttempts)
            if (lvl.generationAttempts > 60) fallbacks.incrementAndGet()
            val res = LevelValidator(lvl).validate()
            assertTrue("level $n not finishable: ${res.reason}", res.ok)
            val gems = lvl.spawns.count { it.type == E.GEM }
            if (!lvl.boss) assertTrue("level $n has $gems gems", gems >= 2)
        })
        futures.forEach { it.get() }
        pool.shutdown()
        val count = to - from + 1
        println("levels $from..$to ok in ${System.currentTimeMillis() - t0} ms, avg attempts ${attempts.get() / count.toFloat()}, fallbacks ${fallbacks.get()}")
        assertEquals("levels needing the safe fallback", 0, fallbacks.get())
    }

    private fun checkLevel(n: Int) {
        val t0 = System.nanoTime()
        val lvl = LevelGenerator.generate(n)
        val ms = (System.nanoTime() - t0) / 1e6
        val res = LevelValidator(lvl).validate()
        println("level $n w=${lvl.w} attempts=${lvl.generationAttempts} nodes=${res.nodesVisited} coins=${lvl.coinCount} enemies=${lvl.spawns.count { E.isEnemy(it.type) }} gems=${lvl.spawns.count { it.type == E.GEM }} time=${"%.1f".format(ms)}ms")
        assertTrue("level $n: ${res.reason}", res.ok)
        assertTrue("level $n used fallback", lvl.generationAttempts <= 60)
    }
}
