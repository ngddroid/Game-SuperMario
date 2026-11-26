package com.ngstudio.lanternleap

import com.ngstudio.lanternleap.game.DemoPilot
import com.ngstudio.lanternleap.game.GameListener
import com.ngstudio.lanternleap.game.GameWorld
import com.ngstudio.lanternleap.game.HudState
import com.ngstudio.lanternleap.game.RunConfig
import com.ngstudio.lanternleap.game.RunResult
import com.ngstudio.lanternleap.level.LevelGenerator
import org.junit.Test

/** Runs real levels in the real engine with the debug autopilot (headless). Reports, doesn't fail. */
class PilotSmokeTest {
    @Test
    fun pilotRuns() {
        val levels = (System.getProperty("levels.from")?.toIntOrNull() ?: 1)..(System.getProperty("levels.to")?.toIntOrNull() ?: 12)
        var done = 0
        for (n in levels) {
            val lvl = LevelGenerator.generate(n)
            var result: RunResult? = null
            var deaths = 0
            val w = GameWorld(lvl, RunConfig(n), object : GameListener {
                override fun onHud(h: HudState) {}
                override fun onComplete(r: RunResult) { result = r }
                override fun onDeath(d: Int, gameOver: Boolean) { deaths = d }
            })
            w.setView(21f, 9.4f)
            val pilot = DemoPilot()
            var steps = 0
            while (result == null && steps < 60 * 400) { w.step(pilot.input(w)); steps++ }
            val r = result
            if (r != null && r.completed) done++
            println("level $n len=${lvl.mainEndX} -> ${if (r?.completed == true) "CLEARED in ${"%.0f".format(r.timeUsed)}s stars=${r.stars} coins=${r.coins}/${r.totalCoins}" else "not cleared"} deaths=$deaths progress=${"%.0f".format((w.player.sim.x / lvl.goalX) * 100)}% x=${"%.1f".format(w.player.sim.x)} y=${"%.1f".format(w.player.sim.y)} goal=${lvl.goalX} mainEnd=${lvl.mainEndX} bonus=${lvl.bonusX0} inBonus=${w.inBonus} state=${w.state} time=${w.timeLeft.toInt()}")
        }
        println("pilot cleared $done/${levels.count()}")
    }
}
