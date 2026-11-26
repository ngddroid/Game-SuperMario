package com.ngstudio.lanternleap

import com.ngstudio.lanternleap.level.Liquid
import com.ngstudio.lanternleap.level.T
import com.ngstudio.lanternleap.physics.CollisionMap
import com.ngstudio.lanternleap.physics.In
import com.ngstudio.lanternleap.physics.Phys
import com.ngstudio.lanternleap.physics.PlayerSim
import org.junit.Assert.assertTrue
import org.junit.Test

class PhysicsTest {
    private val floor = object : CollisionMap {
        override fun tileAt(tx: Int, ty: Int) = if (ty < 0) T.GROUND else T.EMPTY
        override fun liquidAt(tx: Int, ty: Int) = Liquid.NONE
        override val mapWidth = 1000
        override val mapHeight = 40
    }

    private fun jump(holdFrames: Int, runUp: Boolean): Pair<Float, Float> {
        val p = PlayerSim(); p.reset(0f, 0f)
        if (runUp) repeat(30) { p.step(In.RIGHT, floor) }
        val x0 = p.x
        var maxY = 0f
        for (i in 0 until 200) {
            var b = In.RIGHT
            if (i == 0) b = b or In.JUMP or In.JUMP_PRESSED else if (i < holdFrames) b = b or In.JUMP
            p.step(b, floor)
            maxY = maxOf(maxY, p.y)
            if (i > 2 && p.grounded) break
        }
        return maxY to (p.x - x0)
    }

    @Test
    fun fullJumpHeightAndReach() {
        val (hgt, reach) = jump(999, true)
        println("full jump height=$hgt reach=$reach")
        assertTrue(hgt in 4.0f..4.6f)
        assertTrue(reach in 4.3f..5.8f)
    }

    @Test
    fun tapJumpIsShort() {
        val (hgt, _) = jump(3, true)
        println("tap jump height=$hgt")
        assertTrue(hgt in 0.9f..2.0f)
    }

    @Test
    fun runReachesTopSpeedQuickly() {
        val p = PlayerSim(); p.reset(0f, 0f)
        var frames = 0
        while (p.vx < Phys.RUN_MAX - 0.01f && frames < 60) { p.step(In.RIGHT, floor); frames++ }
        println("frames to top speed=$frames")
        assertTrue(frames in 8..16)
    }
}
