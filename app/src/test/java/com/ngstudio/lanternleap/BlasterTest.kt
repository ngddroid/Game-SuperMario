package com.ngstudio.lanternleap

import com.ngstudio.lanternleap.data.Weapons
import com.ngstudio.lanternleap.game.GameListener
import com.ngstudio.lanternleap.game.GameWorld
import com.ngstudio.lanternleap.game.HudState
import com.ngstudio.lanternleap.game.RunConfig
import com.ngstudio.lanternleap.game.RunResult
import com.ngstudio.lanternleap.game.Player
import com.ngstudio.lanternleap.level.Item
import com.ngstudio.lanternleap.level.LevelGenerator
import com.ngstudio.lanternleap.physics.In
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Blasters must keep firing (while powered up): after hundreds of shots, after losing a life, for every blaster and level. */
class BlasterTest {
    private fun world(n: Int, kind: Int, lvl: Int, big: Boolean = true) = GameWorld(LevelGenerator.generate(n), RunConfig(n, weapon = kind, weaponLevel = lvl, startBig = big), object : GameListener {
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
            w.collectItem(Item.SPROUT, w.player.sim.x, w.player.sim.y)   // a fresh life starts small: power up again
            val again = holdFire(w, 300)
            assertTrue("${d.name} Lv$lvl stopped firing after losing a life ($again shots)", again >= (Weapons.rateAt(d, lvl) * 5f * 0.6f).toInt().coerceAtLeast(2))
        }
    }

    @Test
    fun blasterComesWithTheSproutAndGoesWithAHit() {
        val w = world(5, Weapons.POP, 1, big = false)
        assertFalse("small Rufi must start without a blaster", w.armed)
        assertEquals("small Rufi fired", 0, holdFire(w, 120))
        w.collectItem(Item.SPROUT, w.player.sim.x, w.player.sim.y)
        assertTrue("the Sprout must hand over the blaster", w.armed)
        assertTrue("powered-up Rufi could not fire", holdFire(w, 120) > 0)
        repeat(120) { w.step(0) }                         // let the shots and the fire pose settle
        w.player.invuln = 0f
        w.hurtPlayer(w.player.sim.x + 1f)
        assertEquals(Player.SMALL, w.player.power)
        assertFalse("a hit must take the blaster away", w.armed)
        assertEquals("Rufi fired after shrinking", 0, holdFire(w, 120))
    }

    @Test
    fun everyStageOffersASprout() {
        for (n in (1..60) + listOf(100, 151, 351, 1000, 2500, 5000, 9999, 10_000)) {
            val l = LevelGenerator.generate(n)
            assertTrue("level $n has no Sprout crate, so no way to get the blaster", l.crateItem.values.any { it == Item.SPROUT })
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
