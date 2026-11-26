package com.ngstudio.lanternleap

import com.ngstudio.lanternleap.level.E
import com.ngstudio.lanternleap.level.Level
import com.ngstudio.lanternleap.level.LevelValidator
import com.ngstudio.lanternleap.level.Liquid
import com.ngstudio.lanternleap.level.T

object DebugDump {
    fun ascii(l: Level, res: LevelValidator.Result?, x0: Int = 0, x1: Int = l.mainEndX): String {
        val sb = StringBuilder()
        for (y in l.h - 1 downTo 0) {
            sb.append(String.format("%2d ", y))
            for (x in x0 until minOf(x1, l.w)) {
                val k = l.idx(x, y)
                val sp = l.spawns.firstOrNull { it.x.toInt() == x && it.y.toInt() == y }
                val c = when {
                    sp != null -> when (sp.type) { E.SPRING -> 'S'; E.MOVER -> 'M'; E.GEM -> '*'; E.CHECKPOINT -> 'K'; E.PORTAL -> 'O'; E.TURRET -> 'T'; E.SAW -> 'X'; E.GEYSER -> 'G'; else -> if (E.isEnemy(sp.type)) 'e' else '?' }
                    x == l.goalX.toInt() && y == l.goalY.toInt() -> 'F'
                    else -> when (l.tiles[k].toInt()) {
                        T.GROUND -> '#'; T.STONE -> 'B'; T.BRICK -> 'b'; T.CRATE -> 'C'; T.ONEWAY -> '='; T.SPIKE -> '^'; T.CRUMBLE -> '%'; T.ICE -> 'I'
                        T.CONV_L -> '<'; T.CONV_R -> '>'; T.BOUNCE -> 'U'; T.SPIKE_DOWN -> 'v'
                        else -> if (l.liquid[k].toInt() == Liquid.WATER) '~' else if (l.liquid[k].toInt() == Liquid.LAVA) 'L' else if (res != null && res.standable[k]) ':' else if (res != null && res.reachable[k]) '.' else if (l.coins[k]) 'c' else ' '
                    }
                }
                sb.append(c)
            }
            sb.append('\n')
        }
        return sb.toString()
    }
}
