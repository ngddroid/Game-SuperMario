package com.ngstudio.lanternleap

import com.ngstudio.lanternleap.data.Weapons
import com.ngstudio.lanternleap.game.GameListener
import com.ngstudio.lanternleap.game.GameWorld
import com.ngstudio.lanternleap.game.HudState
import com.ngstudio.lanternleap.game.RunConfig
import com.ngstudio.lanternleap.game.RunResult
import com.ngstudio.lanternleap.level.LevelGenerator
import com.ngstudio.lanternleap.physics.In
import org.junit.Assert.assertTrue
import org.junit.Test

/** Blasters must keep firing: after hundreds of shots, after losing a life, for every blaster and level. */
class BlasterTest {
    private fun world(n: Int, kind: Int, lvl: Int) = GameWorld(LevelGenerator.generate(n), RunConfig(n, weapon = kind, weaponLevel = lvl), object : GameListener {
        override fun onHud(h: HudState) {}
        override fun onComplete(r: RunResult) {}
        override fun onDeath(deaths: Int, gameOver: Boolean) {}
    }).also { it.setView(21f, 9.4f) }

    /** Holds FIRE for [steps] fixed steps; returns how many shots went out. Glow is topped up so pips never limit it. */
    private fun holdFire(w: GameWorld, steps: Int): Int {
        var shots = 0
        repeat(steps) {
            w.glow = Weapons.GLOW_MAX
            w.step(In.FIRE or In.FIRE_PRESSED)
            if (w.fireAnim > 1.19f) shots++
        }
        return shots
    }

    @Test
    fun everyBlasterKeepsFiringAfterManyShotsAndAfterLosingALife() {
        for (d in Weapons.all) for (lvl in intArrayOf(1, 5)) {
            val w = world(5, d.kind, lvl)
            val first = holdFire(w, 600)                  // 10 seconds of shooting
            assertTrue("${d.name} Lv$lvl fired only $first shots in 10 s", first >= (Weapons.rateAt(d, lvl) * 10f * 0.6f).toInt().coerceAtLeast(3))
            w.killPlayer()
            repeat(180) { w.step(0) }                     // dying animation + respawn
            assertTrue("${d.name}: still dying after respawn time", w.state == GameWorld.PLAYING)
            val again = holdFire(w, 300)
            assertTrue("${d.name} Lv$lvl stopped firing after losing a life ($again shots)", again >= (Weapons.rateAt(d, lvl) * 5f * 0.6f).toInt().coerceAtLeast(2))
        }
    }

    @Test
    fun foesNeverNeedMoreThanAHandfulOfHits() {
        // the weakest blaster at the hardest stage must still poof a basic foe in a few hits
        for (n in intArrayOf(1, 50, 161, 1000, 10000)) {
            val w = world(n, Weapons.POP, 1)
            val worst = w.enemies.maxOfOrNull { it.shotHp } ?: 0f
            assertTrue("level $n: a foe needs ${worst} Pop Pistol hits", worst <= 6.5f)
        }
    }
}
