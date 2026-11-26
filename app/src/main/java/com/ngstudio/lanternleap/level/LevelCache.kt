package com.ngstudio.lanternleap.level

import java.util.concurrent.Executors

/** Generates upcoming levels in the background so PLAY / Next start instantly. */
object LevelCache {
    private val exec = Executors.newSingleThreadExecutor { r -> Thread(r, "level-prefetch").apply { priority = Thread.MIN_PRIORITY + 1; isDaemon = true } }
    private val cache = object : LinkedHashMap<Int, Level>(8, 0.75f, true) { override fun removeEldestEntry(e: MutableMap.MutableEntry<Int, Level>?) = size > 4 }
    private val pending = HashSet<Int>()

    fun prefetch(n: Int) {
        if (n !in 1..LevelCatalog.TOTAL_LEVELS) return
        synchronized(this) { if (cache.containsKey(n) || !pending.add(n)) return }
        exec.execute {
            val l = try { LevelGenerator.generate(n) } catch (_: Throwable) { null }
            synchronized(this) { pending.remove(n); if (l != null) cache[n] = l }
        }
    }

    /** Returns the cached level, waiting for an in-flight prefetch, or generates it now. */
    fun get(n: Int): Level {
        synchronized(this) { cache[n]?.let { return it } }
        val waiting = synchronized(this) { n in pending }
        if (waiting) {
            repeat(400) { Thread.sleep(10); synchronized(this) { cache[n]?.let { return it } } }
        }
        val l = LevelGenerator.generate(n)
        synchronized(this) { cache[n] = l }
        return l
    }

    /** Warm up the validator's recorded trajectories off the main thread. */
    fun warmUp() = exec.execute { Trajectories.jumps.size; Trajectories.walkOff.size; Trajectories.wallJumps.size }
}
