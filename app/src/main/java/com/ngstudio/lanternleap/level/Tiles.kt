package com.ngstudio.lanternleap.level

/** Tile ids stored in Level.tiles (one byte per cell). y = 0 is the bottom row. */
object T {
    const val EMPTY = 0
    const val GROUND = 1      // realm terrain (autotiled)
    const val STONE = 2       // solid decorative block
    const val BRICK = 3       // crystal block, breakable by Mighty Rufi or ground pound
    const val CRATE = 4       // rune crate, releases an item when bumped
    const val CRATE_USED = 5
    const val ONEWAY = 6      // cloud/plank platform, jump up through it
    const val SPIKE = 7       // spikes pointing up (solid + hurts from above/side)
    const val CRUMBLE = 8     // falls shortly after being stood on, respawns
    const val ICE = 9         // slippery solid
    const val CONV_L = 10     // conveyor moving left
    const val CONV_R = 11     // conveyor moving right
    const val BOUNCE = 12     // bouncy cloud/mushroom-free jelly pad
    const val SPIKE_DOWN = 13 // ceiling spikes
    const val COUNT = 14

    private val SOLID = BooleanArray(COUNT).also {
        for (t in intArrayOf(GROUND, STONE, BRICK, CRATE, CRATE_USED, SPIKE, CRUMBLE, ICE, CONV_L, CONV_R, BOUNCE, SPIKE_DOWN)) it[t] = true
    }
    fun solid(t: Int) = t in 0 until COUNT && SOLID[t]
    fun hazard(t: Int) = t == SPIKE || t == SPIKE_DOWN
}

object Liquid { const val NONE = 0; const val WATER = 1; const val LAVA = 2 }

/** Items that can live inside crates or be placed in the level. */
object Item {
    const val NONE = 0
    const val COINS = 1        // a burst of coins
    const val SPROUT = 2       // grow: Mighty Rufi
    const val SPARK = 3        // throw energy acorns
    const val LEAF = 4         // glide
    const val COMET = 5        // invincibility
    const val HEART = 6        // +1 heart
}

/** Entity spawn type ids. */
object E {
    const val BUMBLEEN = 1
    const val SPIKESHELL = 2
    const val HOPPER = 3
    const val FLITBAT = 4
    const val TURRET = 5
    const val GOLEM = 6
    const val WISP = 7
    const val PENGO = 8
    const val BOMBER = 9
    const val GLOOMLING = 10
    const val SAW = 20          // a = path dx, b = path dy, c = speed
    const val SPRING = 21
    const val GEYSER = 22       // updraft column; a = height
    const val MOVER = 23        // moving platform; a = dx range, b = dy range, c = speed, d = width
    const val CHECKPOINT = 30
    const val GEM = 31          // a = gem index 0..2
    const val PORTAL = 32       // a = target x, b = target y
    const val SIGN = 33         // a = hint id
    const val BOSS = 40         // a = boss kind (realm), b = hp
    const val FALLING_ROCK = 41 // stalactite
    const val ITEM = 50         // free-standing item, a = item id

    fun isEnemy(t: Int) = t in 1..19
}

class Spawn(
    val type: Int,
    val x: Float,
    val y: Float,
    val a: Float = 0f,
    val b: Float = 0f,
    val c: Float = 0f,
    val d: Float = 0f,
)
