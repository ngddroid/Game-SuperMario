package com.ngstudio.lanternleap.game

import com.ngstudio.lanternleap.level.T
import com.ngstudio.lanternleap.physics.In
import kotlin.math.abs
import kotlin.math.floor

/** Debug-only autopilot used for device smoke tests: runs right, jumps at ledge edges, walls and enemies, twirls over gaps. */
class DemoPilot {
    /** Press FIRE every N steps (0 = never). Used by the desktop preview to show zappers. */
    var fireEvery = 0
    private var step = 0
    private var hold = 0
    private var cool = 0
    private var stuck = 0
    private var lastX = 0f

    private fun ground(w: GameWorld, x: Float, y: Float): Boolean {
        val tx = floor(x).toInt(); val ty = floor(y - 0.1f).toInt()
        for (d in 0..1) { val t = w.tileAt(tx, ty - d); if ((T.solid(t) && !T.hazard(t)) || t == T.ONEWAY) return true }
        return false
    }

    fun input(w: GameWorld): Int {
        val s = w.player.sim
        var bits = In.RIGHT
        if (hold > 0) { hold--; bits = bits or In.JUMP }
        if (cool > 0) cool--
        if (s.grounded) {
            stuck = if (abs(s.x - lastX) < 0.01f) stuck + 1 else 0
            lastX = s.x
            val front = s.x + s.w / 2
            val ledge = !ground(w, front + 0.35f, s.y)                        // ground ends right here
            val fy = floor(s.y + 0.1f).toInt()
            val wall = T.solid(w.tileAt(floor(front + 0.5f).toInt(), fy)) || T.solid(w.tileAt(floor(front + 0.5f).toInt(), fy + 1))
            val spike = T.hazard(w.tileAt(floor(front + 0.9f).toInt(), fy)) || T.hazard(w.tileAt(floor(front + 0.5f).toInt(), fy))
            val enemy = w.enemies.any { !it.dead && it.squashed <= 0f && it.x > s.x && it.x - s.x < 1.9f && abs(it.y - s.y) < 1.6f }
            val portalAhead = w.portals.any { it.x > s.x && it.x - s.x < 2.5f && abs(it.y - s.y) < 1f }
            val skipPortal = !w.inBonus && w.portals.any { it.x > s.x && it.x - s.x < 1.4f && abs(it.y - s.y) < 1f }
            if (cool == 0 && (skipPortal || (!portalAhead || !w.inBonus) && (ledge || wall || spike || enemy || stuck > 20))) { bits = bits or In.JUMP or In.JUMP_PRESSED; hold = 24; cool = 8; stuck = 0 }
        } else if (s.vy < 0f) {
            // descending onto a platform that ends just ahead: stop pushing right so we land on it
            fun solidBelow(x: Float): Boolean { val tx = floor(x).toInt(); for (dy in 0..5) { val t = w.tileAt(tx, floor(s.y).toInt() - dy); if ((T.solid(t) && !T.hazard(t)) || t == T.ONEWAY) return true }; return false }
            if (solidBelow(s.x) && !solidBelow(s.x + 1.3f)) bits = bits and In.RIGHT.inv()
        }
        if (!s.grounded && s.vy < 0.5f && s.twirlAvailable && hold == 0) {
            // falling: twirl if there is no ground below the landing zone
            var land = false
            for (dx in 0..3) if (ground(w, s.x + dx, s.y) || ground(w, s.x + dx, s.y - 1f) || ground(w, s.x + dx, s.y - 2f) || ground(w, s.x + dx, s.y - 3f)) land = true
            if (!land) bits = bits or In.JUMP or In.JUMP_PRESSED
        }
        step++
        if (fireEvery > 0 && step % fireEvery == 0) bits = bits or In.FIRE_PRESSED
        return bits
    }
}
