package com.ngstudio.lanternleap.audio

import com.ngstudio.lanternleap.audio.AudioTestUtil.SR
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.abs

class AudioMusicTest {
    private val loopsSongs = Song.entries.filter { !it.isJingle }

    @Test
    fun allSongsCompileWithSaneLengths() {
        val songs = SongBook.compileAll()
        for (c in songs) {
            val sec = c.lengthSamples(SR) / SR
            val bars = c.lengthTicks / c.barTicks.toDouble()
            println("SONG %-10s %5.1f bpm  %4.1f bars  %5.1f s  events %s".format(
                c.song.name, c.bpm, bars, sec, c.tracks.joinToString("/") { it.count.toString() }))
            if (c.song.isJingle) {
                assertFalse(c.loop)
                when (c.song) {
                    Song.VICTORY -> assertTrue("VICTORY $sec s", sec in 3.5..4.8)
                    Song.FAIL -> assertTrue("FAIL $sec s", sec in 2.0..3.2)
                    else -> assertTrue("BOSS_INTRO $sec s", sec in 2.5..3.6)
                }
            } else {
                assertTrue(c.loop)
                assertTrue("${c.song} has $bars bars", bars in 16.0..32.0)
                assertEquals("${c.song} loop must be whole bars", 0, c.lengthTicks % c.barTicks)
                assertTrue("${c.song} has no lead", c.tracks[TR_LEAD].count > 20)
                assertTrue("${c.song} has no bass", c.tracks[TR_BASS].count > 0)
                assertTrue("${c.song} has no comet layer", c.tracks[TR_COMET_ARP].count > 0)
            }
            for (tr in c.tracks) for (i in 0 until tr.count) {
                assertTrue(tr.durs[i] >= 1)
                assertTrue(tr.ticks[i] in 0 until c.lengthTicks)
                if (i > 0) assertTrue(tr.ticks[i] >= tr.ticks[i - 1])
                if (tr.kind != TR_DRUM && tr.kind != TR_COMET_DRUM) assertTrue("${c.song} note ${tr.notes[i]}", tr.notes[i] in 24..108)
            }
        }
        assertEquals(Song.MEADOW, Song.forRealm(0))
        assertEquals(Song.CLOCKWORK, Song.forRealm(9))
        assertEquals(Song.MEADOW, Song.forRealm(10))
        assertEquals(Song.CLOCKWORK, Song.forRealm(-1))
    }

    @Test
    fun everyLoopRenders20SecondsHealthy() {
        val dir = AudioTestUtil.wavDir()
        for (song in loopsSongs) {
            val e = AudioTestUtil.newEngine()
            e.playMusic(song.ordinal, 0)
            val t0 = System.nanoTime()
            val out = AudioTestUtil.render(e, 20.0)
            val wall = (System.nanoTime() - t0) / 1e9
            val rms = AudioTestUtil.rms(out)
            val pk = AudioTestUtil.peak(out)
            val sil = AudioTestUtil.longestSilence(out)
            println("LOOP %-10s rms %.3f  peak %.3f  longest gap %.2f s  RTF %.0fx".format(song.name, rms, pk, sil, 20.0 / wall))
            assertFalse("$song NaN", AudioTestUtil.hasBad(out))
            assertTrue("$song peak $pk", pk <= 1f)
            assertTrue("$song too quiet: rms $rms", rms > 0.04)
            assertTrue("$song too loud: rms $rms", rms < 0.3)
            assertTrue("$song has a ${sil}s silence", sil < 0.5)
            assertEquals(song, e.currentSong)
            if (dir != null && song in setOf(Song.MENU, Song.MEADOW, Song.CAVES, Song.GROVE, Song.BOSS)) {
                AudioTestUtil.writeWav(File(dir, "song_${song.name.lowercase()}.wav"), out, 2)
            }
        }
    }

    @Test
    fun loopSeamIsContinuous() {
        for (song in loopsSongs) {
            val e = AudioTestUtil.newEngine()
            e.playMusic(song.ordinal, 0)
            val c = e.compiled(song)!!
            val seam = c.lengthSamples(SR)
            // Render up to 1.5 s past the loop point; the engine renders block 0 at t=0.
            val out = AudioTestUtil.render(e, seam / SR + 1.5)
            val p = e.currentPlayer()!!
            assertEquals("$song should have wrapped exactly once", 1, p.loops)
            val s = seam.toInt()
            // Mono mix for analysis.
            val mono = FloatArray(out.size / 2) { (out[2 * it] + out[2 * it + 1]) * 0.5f }
            // 1) no dropout: energy right after the seam is comparable to the energy right before it.
            val w = SR / 4
            val before = AudioTestUtil.rms(mono, s - w, s)
            val after = AudioTestUtil.rms(mono, s, s + w)
            // 2) no click: largest sample step around the seam is not larger than the largest step elsewhere.
            var stepSeam = 0f
            for (i in s - 256 until s + 256) stepSeam = maxOf(stepSeam, abs(mono[i + 1] - mono[i]))
            var stepAll = 0f
            for (i in SR until s - 512) stepAll = maxOf(stepAll, abs(mono[i + 1] - mono[i]))
            println("SEAM %-10s at %.2f s  rms before %.3f after %.3f  step seam %.4f vs max %.4f".format(
                song.name, seam / SR, before, after, stepSeam, stepAll))
            assertTrue("$song dropout at seam", after > before * 0.35 && before > 0.01)
            assertTrue("$song click at seam", stepSeam <= stepAll * 1.05f + 1e-4f)
        }
    }

    @Test
    fun jingleDucksAndLoopResumes() {
        val e = AudioTestUtil.newEngine()
        e.playMusic(Song.MEADOW.ordinal, 0)
        AudioTestUtil.render(e, 2.0)
        val tickBefore = e.currentPlayer()!!.tick
        e.playJingle(Song.VICTORY.ordinal)
        AudioTestUtil.render(e, 0.05)
        assertTrue(e.isJinglePlaying)
        val during = AudioTestUtil.render(e, 2.0)
        val tickDuring = e.currentPlayer()!!.tick
        assertTrue("loop must pause during the jingle", abs(tickDuring - tickBefore) < 200)
        var guard = 0
        while (e.isJinglePlaying && guard++ < 100) AudioTestUtil.render(e, 0.1)
        assertFalse("jingle should end", e.isJinglePlaying)
        val after = AudioTestUtil.render(e, 2.0)
        assertEquals(Song.MEADOW, e.currentSong)
        assertTrue("loop resumed", e.currentPlayer()!!.tick != tickDuring)
        assertTrue(AudioTestUtil.rms(during) > 0.03)
        assertTrue(AudioTestUtil.rms(after, after.size / 2, after.size) > 0.04)
        AudioTestUtil.wavDir()?.let { AudioTestUtil.writeWav(File(it, "jingle_victory.wav"), during, 2) }

        // Each jingle on its own.
        for (j in listOf(Song.VICTORY, Song.FAIL, Song.BOSS_INTRO)) {
            val e2 = AudioTestUtil.newEngine()
            e2.playJingle(j.ordinal)
            val out = AudioTestUtil.render(e2, 7.0)
            var end = out.size - 1
            while (end > 0 && abs(out[end]) < 1e-3f) end--
            val len = end / 2.0 / SR
            println("JINGLE %-10s audible %.2f s  rms %.3f  peak %.3f".format(j.name, len, AudioTestUtil.rms(out, 0, end), AudioTestUtil.peak(out)))
            assertFalse(e2.isJinglePlaying)
            assertTrue(AudioTestUtil.peak(out) <= 1f)
            assertTrue("$j length $len", len in 2.0..6.5)
            AudioTestUtil.wavDir()?.let { if (j != Song.VICTORY) AudioTestUtil.writeWav(File(it, "jingle_${j.name.lowercase()}.wav"), out, 2) }
        }
    }

    @Test
    fun crossfadeStopTempoCometAndPause() {
        val e = AudioTestUtil.newEngine()
        e.playMusic(Song.FOREST.ordinal, 0)
        AudioTestUtil.render(e, 1.0)
        // Same song again is a no-op (no restart).
        val t = e.currentPlayer()!!.tick
        e.playMusic(Song.FOREST.ordinal, 600)
        AudioTestUtil.render(e, 0.1)
        assertTrue(e.currentPlayer()!!.tick > t)
        // Crossfade.
        e.playMusic(Song.DESERT.ordinal, 600)
        val xf = AudioTestUtil.render(e, 1.5)
        assertEquals(Song.DESERT, e.currentSong)
        assertTrue(AudioTestUtil.longestSilence(xf) < 0.2)
        // Tempo boost: ticks advance ~12% faster once ramped.
        val p = e.currentPlayer()!!
        val ticks = { sec: Double -> val a = p.tick + p.loops * e.compiled(Song.DESERT)!!.lengthTicks; AudioTestUtil.render(e, sec); p.tick + p.loops * e.compiled(Song.DESERT)!!.lengthTicks - a }
        val normal = ticks(4.0)
        e.setTempoBoost(true)
        AudioTestUtil.render(e, 4.0)
        val fast = ticks(4.0)
        val ratio = fast.toDouble() / normal
        println("TEMPO ratio %.3f".format(ratio))
        assertTrue("tempo ratio $ratio", ratio in 1.09..1.15)
        e.setTempoBoost(false)
        // Comet layer adds energy.
        val base = AudioTestUtil.rms(AudioTestUtil.render(e, 3.0))
        e.setCometLayer(true)
        AudioTestUtil.render(e, 0.5)
        val comet = AudioTestUtil.rms(AudioTestUtil.render(e, 3.0))
        println("COMET rms %.3f -> %.3f".format(base, comet))
        assertTrue(comet > base * 1.02)
        e.setCometLayer(false)
        // Game paused: quieter.
        e.setGamePaused(true)
        AudioTestUtil.render(e, 0.8)
        val paused = AudioTestUtil.rms(AudioTestUtil.render(e, 2.0))
        println("PAUSED rms %.3f (was %.3f)".format(paused, base))
        assertTrue(paused < base * 0.6)
        e.setGamePaused(false)
        // Volume to zero.
        e.musicVolume = 0f
        AudioTestUtil.render(e, 0.5)
        assertTrue(AudioTestUtil.peak(AudioTestUtil.render(e, 0.5)) < 1e-3f)
        e.musicVolume = 1f
        // Stop.
        e.stopMusic(300)
        AudioTestUtil.render(e, 0.6)
        assertNull(e.currentSong)
        val tail = AudioTestUtil.render(e, 4.0)
        assertTrue(AudioTestUtil.rms(tail, tail.size / 2, tail.size) < 1e-3)
    }

    @Test
    fun notationErrorsAreReported() {
        val base = SongBook.def(Song.MEADOW)
        fun bad(lead: String, chords: String = "C G"): String = try {
            SongCompiler.compile(Song.MEADOW, SongDef(bpm = 120f, form = "A", sections = mapOf('A' to Section(chords, lead)),
                lead = base.lead, counter = base.counter, bass = base.bass, pad = base.pad, arp = base.arp))
            "no error"
        } catch (e: IllegalStateException) { e.message ?: "" }
        assertTrue(bad("4C5 D5 E5 | 1G5 |").contains("bar check"))
        assertTrue(bad("4C5 D5 E5 F5 | 2G5 |").contains("ticks"))
        assertTrue(bad("4C5 D5 E5 F5 | 1H5 |").contains("bad note"))
        assertTrue(bad("1C5 | 1G5 |", "C Gzz").contains("unknown chord"))
        assertEquals("no error", bad("4C5 D5 E5 F5 | 1G5 |"))
    }

    @Test
    fun musicRequestedBeforeSongsAreCompiledStartsLater() {
        val e = AudioEngine(SR)
        e.playMusic(Song.MENU.ordinal, 600)
        AudioTestUtil.render(e, 0.1)
        assertNull(e.currentSong)
        e.loadSongs()
        AudioTestUtil.render(e, 0.1)
        assertNotNull(e.currentSong)
    }

    @Test
    fun commandQueueIsLosslessUnderConcurrency() {
        val q = CommandQueue(64)
        val producers = 4
        val per = 20000
        val threads = (0 until producers).map { p ->
            Thread {
                var i = 0
                while (i < per) if (q.offer(1, p * per + i, 0f, 0f, 0f)) i++ else Thread.yield()
            }
        }
        threads.forEach { it.start() }
        val seen = BooleanArray(producers * per)
        var got = 0
        val deadline = System.currentTimeMillis() + 20000
        while (got < producers * per && System.currentTimeMillis() < deadline) {
            if (q.poll()) { assertFalse(seen[q.arg]); seen[q.arg] = true; got++ }
        }
        threads.forEach { it.join() }
        assertEquals(producers * per, got)
    }
}
