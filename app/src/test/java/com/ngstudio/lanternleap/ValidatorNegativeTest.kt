package com.ngstudio.lanternleap

import com.ngstudio.lanternleap.level.Level
import com.ngstudio.lanternleap.level.LevelValidator
import com.ngstudio.lanternleap.level.T
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidatorNegativeTest {
    private fun corridor(gap: Int, wallH: Int = 0, spikes: Int = 0): Level {
        val l = Level(30, 80, 22)
        for (x in 0 until 80) for (y in 0 until 3) l.set(x, y, T.GROUND)
        for (x in 20 until 20 + gap) for (y in 0 until 3) l.set(x, y, T.EMPTY)
        if (wallH > 0) for (x in 40 until 80) for (y in 3 until 3 + wallH) l.set(x, y, T.GROUND)
        for (i in 0 until spikes) l.set(30 + i, 3, T.SPIKE)
        l.startX = 3.5f; l.startY = 3f
        l.goalX = 70.5f; l.goalY = 3f + wallH
        l.wallJump = false
        return l
    }

    @Test fun smallGapOk() = assertTrue(LevelValidator(corridor(4)).validate().ok)
    @Test fun hugeGapRejected() = assertFalse(LevelValidator(corridor(9)).validate().ok)
    @Test fun climbableStepOk() = assertTrue(LevelValidator(corridor(0, wallH = 4)).validate().ok)
    @Test fun tooHighWallRejected() = assertFalse(LevelValidator(corridor(0, wallH = 6)).validate().ok)
    @Test fun spikeStripJumpable() = assertTrue(LevelValidator(corridor(0, spikes = 4)).validate().ok)
    @Test fun spikeFieldRejected() = assertFalse(LevelValidator(corridor(0, spikes = 12)).validate().ok)
}
