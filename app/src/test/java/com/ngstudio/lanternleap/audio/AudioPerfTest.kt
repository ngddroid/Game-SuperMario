package com.ngstudio.lanternleap.audio

import com.ngstudio.lanternleap.audio.AudioTestUtil.SR
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.management.ManagementFactory

class AudioPerfTest {

    /** Busiest realistic mix: fast song + comet layer + tempo boost + a steady stream of SFX. */
    private fun stress(e: AudioEngine, seconds: Double, out: FloatArray, block: Int): Long {
        val frames = (seconds * SR).toInt()
        var done = 0
        var bi = 0
        val t0 = System.nanoTime()
        while (done < frames) {
            val n = minOf(block, frames - done)
            if (bi % 3 == 0) e.playSfx((bi / 3) % Sfx.entries.size, 1f + (bi % 7) * 0.05f, 0.8f, ((bi % 5) - 2) / 2f)
            e.render(out, n)
            done += n
            bi++
        }
        return System.nanoTime() - t0
    }

    @Test
    fun realTimeFactorAndZeroAllocation() {
        val e = AudioTestUtil.newEngine(loadSfx = true)
        e.playMusic(Song.BOSS.ordinal, 0)
        e.setCometLayer(true)
        e.setTempoBoost(true)
        val block = AudioConfig.BLOCK_FRAMES
        val out = FloatArray(block * 2)
        stress(e, 30.0, out, block) // JIT warm-up

        val seconds = 20.0
        val ns = stress(e, seconds, out, block)
        val rtf = seconds / (ns / 1e9)
        println("PERF stress mix (BOSS + comet + tempo + SFX every 17 ms): %.1f s rendered in %.1f ms -> real-time factor %.0fx (%.2f%% of one core)"
            .format(seconds, ns / 1e6, rtf, 100.0 / rtf))
        assertTrue("render too slow: ${rtf}x", rtf > 15)

        // Steady-state render loop must not allocate (HotSpot per-thread allocation counter).
        val mx = ManagementFactory.getThreadMXBean()
        if (mx is com.sun.management.ThreadMXBean && mx.isThreadAllocatedMemorySupported) {
            mx.isThreadAllocatedMemoryEnabled = true
            val tid = Thread.currentThread().id
            stress(e, 2.0, out, block)
            val before = mx.getThreadAllocatedBytes(tid)
            stress(e, 10.0, out, block)
            e.playMusic(Song.CANDY.ordinal, 600)
            stress(e, 3.0, out, block)
            e.playJingle(Song.VICTORY.ordinal)
            stress(e, 6.0, out, block)
            e.setGamePaused(true)
            stress(e, 1.0, out, block)
            val after = mx.getThreadAllocatedBytes(tid)
            println("PERF allocated during 20 s of steady-state rendering: ${after - before} bytes")
            assertEquals("render loop allocated", 0L, after - before)
        }
    }

    @Test
    fun perSongRealTimeFactor() {
        val e0 = AudioTestUtil.newEngine()
        e0.playMusic(Song.MENU.ordinal, 0)
        AudioTestUtil.render(e0, 20.0) // warm-up
        val sb = StringBuilder("PERF per song RTF:")
        for (song in Song.entries.filter { !it.isJingle }) {
            val e = AudioTestUtil.newEngine()
            e.playMusic(song.ordinal, 0)
            e.setCometLayer(true)
            val out = FloatArray(AudioConfig.BLOCK_FRAMES * 2)
            val t0 = System.nanoTime()
            val frames = 10 * SR
            var d = 0
            while (d < frames) { e.render(out, AudioConfig.BLOCK_FRAMES); d += AudioConfig.BLOCK_FRAMES }
            val rtf = 10.0 / ((System.nanoTime() - t0) / 1e9)
            sb.append(" %s=%.0fx".format(song.name, rtf))
        }
        println(sb)
    }

    @Test
    fun startupCost() {
        val t0 = System.nanoTime()
        SongBook.compileAll()
        val songsMs = (System.nanoTime() - t0) / 1e6
        val e = AudioEngine(SR)
        val t1 = System.nanoTime()
        e.loadAllBlocking()
        val allMs = (System.nanoTime() - t1) / 1e6
        println("PERF startup: compile songs %.1f ms (cold), songs+all SFX %.1f ms (single thread)".format(songsMs, allMs))
        assertEquals(Sfx.entries.size, e.sfxReadyCount)
    }
}
