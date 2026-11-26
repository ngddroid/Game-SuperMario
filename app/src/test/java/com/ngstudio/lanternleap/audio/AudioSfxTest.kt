package com.ngstudio.lanternleap.audio

import com.ngstudio.lanternleap.audio.AudioTestUtil.SR
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioSfxTest {

    @Test
    fun everySfxRendersCleanly() {
        val t0 = System.nanoTime()
        val bufs = SfxSynth.ORDER.associateWith { SfxSynth.render(it, SR) }
        val coldMs = (System.nanoTime() - t0) / 1e6
        assertEquals("ORDER must list every Sfx exactly once", Sfx.entries.toSet(), SfxSynth.ORDER.toSet())
        assertEquals(Sfx.entries.size, SfxSynth.ORDER.size)
        var total = 0
        for ((s, b) in bufs) {
            val dur = b.size / SR.toDouble()
            val pk = AudioTestUtil.peak(b)
            val rms = AudioTestUtil.rms(b)
            println("SFX %-12s %5.0f ms  peak %.2f  rms %.3f".format(s.name, dur * 1000, pk, rms))
            assertFalse("$s has NaN/Inf", AudioTestUtil.hasBad(b))
            assertTrue("$s too short ($dur s)", dur >= 0.02)
            assertTrue("$s too long ($dur s)", dur <= 2.5)
            assertTrue("$s is silent", pk > 0.2f && rms > 0.01)
            assertTrue("$s peak $pk > 0.95", pk <= 0.95f)
            assertTrue("$s does not start near zero", kotlin.math.abs(b[0]) < 0.2f)
            assertTrue("$s does not end at zero", kotlin.math.abs(b[b.size - 1]) < 0.01f)
            total += b.size
        }
        // Warm timing (JIT compiled), closer to steady-state device behaviour.
        val t1 = System.nanoTime()
        for (s in SfxSynth.ORDER) SfxSynth.render(s, SR)
        val warmMs = (System.nanoTime() - t1) / 1e6
        println("SFX bank: %d sounds, %.1f s of audio; render cold %.1f ms, warm %.1f ms".format(bufs.size, total / SR.toDouble(), coldMs, warmMs))
        AudioTestUtil.wavDir()?.let { dir ->
            val gap = FloatArray(SR / 4)
            val all = ArrayList<Float>()
            for (s in SfxSynth.ORDER) { all += bufs.getValue(s).toList(); all += gap.toList() }
            AudioTestUtil.writeWav(java.io.File(dir, "sfx_all.wav"), all.toFloatArray(), 1)
        }
    }

    @Test
    fun coinIsNotTheClassicTwoNoteChime() {
        val b = SfxSynth.render(Sfx.COIN, SR)
        val n = minOf(b.size, (0.25 * SR).toInt())
        val ours = listOf(1480.0, 1864.7, 2217.5).maxOf { AudioTestUtil.tonePower(b, it, 0, n) }
        val b5 = AudioTestUtil.tonePower(b, 987.8, 0, n)
        val e6 = AudioTestUtil.tonePower(b, 1318.5, 0, n)
        println("COIN energy: ours %.1f  B5 %.3f  E6 %.3f".format(ours, b5, e6))
        assertTrue("COIN has strong B5", b5 < ours * 0.02)
        assertTrue("COIN has strong E6", e6 < ours * 0.02)
    }

    @Test
    fun sfxThroughEngineNeverClips() {
        val e = AudioTestUtil.newEngine(loadSfx = true)
        e.musicVolume = 1f
        e.playMusic(Song.BOSS.ordinal, 0)
        var maxPk = 0f
        var any = 0f
        // Fire every sound at max volume, several at once, on top of the loudest song.
        val out = AudioTestUtil.render(e, 12.0) { bi ->
            if (bi % 12 == 0) {
                val k = (bi / 12) % Sfx.entries.size
                for (j in 0 until 4) e.playSfx((k + j * 11) % Sfx.entries.size, 1f + 0.1f * j, 2f, (j - 1.5f) / 1.5f)
            }
        }
        maxPk = maxOf(maxPk, AudioTestUtil.peak(out))
        any = AudioTestUtil.rms(out).toFloat()
        assertFalse(AudioTestUtil.hasBad(out))
        assertTrue("output peak $maxPk > 1", maxPk <= 1f)
        assertTrue(any > 0.05f)
        println("SFX stress over BOSS: peak %.3f rms %.3f".format(maxPk, any))
    }

    @Test
    fun voiceStealingAndInstanceLimits() {
        val e = AudioTestUtil.newEngine(loadSfx = true)
        // 60 coins in one block: limited to 4 instances, no crash.
        repeat(60) { e.playSfx(Sfx.COIN.ordinal, 1f, 1f, 0f) }
        AudioTestUtil.render(e, 0.01)
        assertTrue("coin instances ${e.activeSfxVoices()}", e.activeSfxVoices() <= SfxSynth.info(Sfx.COIN).maxInstances)
        // Flood with everything: never more voices than the pool.
        repeat(3) { for (s in Sfx.entries) e.playSfx(s.ordinal, 1f, 1f, 0f) }
        val out = AudioTestUtil.render(e, 0.2)
        assertTrue(e.activeSfxVoices() <= AudioEngine.SFX_VOICES)
        assertTrue(AudioTestUtil.peak(out) <= 1f)
        // Unknown ids / weird args are ignored safely.
        e.playSfx(-1, 1f, 1f, 0f); e.playSfx(999, 1f, 1f, 0f); e.playSfx(0, Float.NaN, 1f, Float.NaN)
        assertFalse(AudioTestUtil.hasBad(AudioTestUtil.render(e, 0.1)))
    }
}
