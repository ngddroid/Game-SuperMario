package com.ngstudio.lanternleap

import com.ngstudio.lanternleap.game.DemoPilot
import com.ngstudio.lanternleap.game.GameListener
import com.ngstudio.lanternleap.game.GameWorld
import com.ngstudio.lanternleap.game.HudState
import com.ngstudio.lanternleap.game.RunConfig
import com.ngstudio.lanternleap.game.RunResult
import com.ngstudio.lanternleap.godot.GameSession
import com.ngstudio.lanternleap.godot.LevelBlob
import com.ngstudio.lanternleap.level.LevelGenerator
import org.junit.Test
import java.io.DataOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Exports real level blobs + simulated 3D snapshots for the Godot desktop preview (godot/tools/preview.tscn).
 * Run: ./gradlew :app:testDebugUnitTest --tests '*GodotPreviewExport*' -Dpreview.levels=1,251 -Dpreview.fur=amber
 */
class GodotPreviewExport {
    @Test
    fun export() {
        val levels = (System.getProperty("preview.levels") ?: "1").split(",").map { it.trim().toInt() }
        val fur = System.getProperty("preview.fur") ?: "amber"
        val hat = System.getProperty("preview.hat") ?: "goggles"
        val frames = System.getProperty("preview.frames")?.toInt() ?: 120
        val every = System.getProperty("preview.every")?.toInt() ?: 10
        val out = File(System.getProperty("user.dir")).let { if (File(it, "godot").exists()) it else it.parentFile }.resolve("godot/tools/testdata").apply { mkdirs() }
        for (n in levels) {
            val lvl = LevelGenerator.generate(n)
            val cfg = RunConfig(n, fur = fur, hat = hat.ifEmpty { null }, bodyAcc = if (hat == "goggles") "satchel" else null, pet = System.getProperty("preview.pet")?.toInt() ?: 0,
                weapon = System.getProperty("preview.weapon")?.toInt() ?: 0, weaponLevel = 3)
            val w = GameWorld(lvl, cfg, object : GameListener {
                override fun onHud(h: HudState) {}
                override fun onComplete(r: RunResult) {}
                override fun onDeath(deaths: Int, gameOver: Boolean) {}
            })
            w.setView(GameSession.VIEW_H * 2.222f, GameSession.VIEW_H)
            if (System.getProperty("preview.bonus") == "1") w.debugEnterBonus()
            val blob = LevelBlob.build(w)
            File(out, "L$n.blob").writeBytes(blob)
            GameSession.debugAttach(w, DemoPilot().apply { fireEvery = System.getProperty("preview.fire")?.toInt() ?: 0 })
            val shots = ArrayList<Triple<FloatArray, FloatArray, FloatArray>>()
            for (f in 0 until frames * every) {
                val s = GameSession.frame(1f / 60f)
                if (f % every == 0) shots += Triple(s.copyOf(), GameSession.particles(false).copyOf(), GameSession.particles(true).copyOf())
            }
            DataOutputStream(File(out, "L$n.frames").outputStream().buffered()).use { o ->
                fun le32(v: Int) { o.write(ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(v).array()) }
                le32(shots.size); le32(GameSession.SNAP_SIZE); le32(GameSession.PCAP * GameSession.PSTRIDE)
                val bb = ByteBuffer.allocate(4 * maxOf(GameSession.SNAP_SIZE, GameSession.PCAP * GameSession.PSTRIDE)).order(ByteOrder.LITTLE_ENDIAN)
                for ((s, a, b) in shots) for (arr in listOf(s, a, b)) { bb.clear(); bb.asFloatBuffer().put(arr); o.write(bb.array(), 0, arr.size * 4) }
            }
            println("preview L$n: blob ${blob.size / 1024} KB, ${shots.size} frames, x=${w.player.sim.x}")
        }
    }
}
