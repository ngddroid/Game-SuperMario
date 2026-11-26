package com.ngstudio.lanternleap

import com.ngstudio.lanternleap.level.Level
import com.ngstudio.lanternleap.level.LevelValidator
import org.junit.Test

class DebugLevelTest {
    @Test
    fun dump() {
        val n = System.getProperty("dump.level")?.toIntOrNull() ?: return
        val attempt = System.getProperty("dump.attempt")?.toIntOrNull() ?: 0
        val lvl: Level = com.ngstudio.lanternleap.level.LevelGenerator.buildAttempt(n, attempt)
        val res = LevelValidator(lvl).validate()
        println("LEVEL $n attempt $attempt ok=${res.ok} reason=${res.reason} nodes=${res.nodesVisited}")
        val from = System.getProperty("dump.from")?.toIntOrNull() ?: 0
        println(DebugDump.ascii(lvl, res, from, minOf(lvl.w, from + 150)))
    }
}
