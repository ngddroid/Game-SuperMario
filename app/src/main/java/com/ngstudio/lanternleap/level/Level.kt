package com.ngstudio.lanternleap.level

import com.ngstudio.lanternleap.physics.CollisionMap

class Level(val number: Int, val w: Int, val h: Int) : CollisionMap {
    val info = LevelInfo(number)
    val tiles = ByteArray(w * h)
    val liquid = ByteArray(w * h)
    val coins = BooleanArray(w * h)
    val crateItem = HashMap<Int, Int>()
    val spawns = ArrayList<Spawn>()
    val decor = ArrayList<Spawn>()     // purely visual props: type = prop id, a = scale, b = layer
    val signs = ArrayList<Spawn>()

    var startX = 2.5f
    var startY = 3f
    var goalX = 0f
    var goalY = 0f
    var mainEndX = w              // camera clamp for the main path
    var bonusX0 = -1              // bonus room bounds (inclusive start, exclusive end), -1 if none
    var bonusX1 = -1
    var bonusDesign = 0           // which secret-room layout (0..LevelGenerator.BONUS_DESIGNS-1); the 3D view themes it
    var timeLimit = 300
    var modifiers = info.modifiers
    var wallJump = LevelCatalog.hasWallJump(number)
    var generationAttempts = 0
    var boss = false

    fun inBounds(x: Int, y: Int) = x in 0 until w && y in 0 until h
    fun idx(x: Int, y: Int) = x + y * w
    fun t(x: Int, y: Int): Int = if (inBounds(x, y)) tiles[idx(x, y)].toInt() else if (x < 0 || x >= w) T.STONE else T.EMPTY
    fun set(x: Int, y: Int, t: Int) { if (inBounds(x, y)) tiles[idx(x, y)] = t.toByte() }
    fun liq(x: Int, y: Int): Int = if (inBounds(x, y)) liquid[idx(x, y)].toInt() else Liquid.NONE
    fun setLiq(x: Int, y: Int, l: Int) { if (inBounds(x, y)) liquid[idx(x, y)] = l.toByte() }
    fun coin(x: Int, y: Int, on: Boolean = true) { if (inBounds(x, y) && t(x, y) == T.EMPTY) coins[idx(x, y)] = on }
    fun fillRect(x0: Int, y0: Int, x1: Int, y1: Int, t: Int) {
        for (y in y0..y1) for (x in x0..x1) set(x, y, t)
    }

    /** Height of the top surface of the column (first empty above solid from the top-down scan), or -1 if pit. */
    fun surface(x: Int): Int {
        for (y in h - 1 downTo 0) if (T.solid(t(x, y)) || t(x, y) == T.ONEWAY) return y + 1
        return -1
    }

    override fun tileAt(tx: Int, ty: Int): Int = t(tx, ty)
    override fun liquidAt(tx: Int, ty: Int): Int = liq(tx, ty)
    override val mapWidth get() = w
    override val mapHeight get() = h

    val coinCount: Int get() = coins.count { it }
}
