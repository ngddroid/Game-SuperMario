package com.ngstudio.lanternleap.level

import com.ngstudio.lanternleap.physics.CollisionMap
import com.ngstudio.lanternleap.physics.In
import com.ngstudio.lanternleap.physics.Phys
import com.ngstudio.lanternleap.physics.PlayerSim
import kotlin.math.abs
import kotlin.math.floor

/**
 * Proves a level is finishable with the real movement physics.
 *
 * Jump/fall/launch/wall-jump trajectories are recorded once in empty space with [PlayerSim] using the
 * Mighty-size hitbox (most conservative clearance), then swept from every standable cell. A trajectory is
 * accepted only if it never touches a wall, ceiling, hazard, lava or the bottom of the world before it lands.
 * Walking connects neighbouring cells. Moving platforms are modelled as one-way "ghost bridges" along their
 * track, springs/bounce pads/geysers as launchers, water as freely swimmable with short exits.
 */
class LevelValidator(private val level: Level) {

    class Result(
        val ok: Boolean,
        val reason: String,
        val reachable: BooleanArray,  // cells the body passed through on valid paths
        val standable: BooleanArray,  // cells the player stood in
        val nodesVisited: Int,
    )

    private val w = level.w
    private val h = level.h
    private val bw = Phys.BIG_W
    private val bh = Phys.BIG_H
    private val mapTiles = IntArray(w * h)
    private val launcher = FloatArray(w * h)

    init {
        for (i in 0 until w * h) mapTiles[i] = level.tiles[i].toInt()
        for (s in level.spawns) {
            when (s.type) {
                E.MOVER -> {
                    val steps = (maxOf(abs(s.a), abs(s.b)) * 2).toInt().coerceAtLeast(1)
                    for (k in 0..steps) {
                        val f = k / steps.toFloat()
                        val px = s.x + s.a * f
                        val py = s.y + s.b * f
                        val row = floor(py - 0.01f).toInt()
                        val x0 = floor(px - s.d / 2 + 0.05f).toInt()
                        val x1 = floor(px + s.d / 2 - 0.05f).toInt()
                        for (tx in x0..x1) if (inb(tx, row) && mapTiles[tx + row * w] == T.EMPTY) mapTiles[tx + row * w] = T.ONEWAY
                    }
                }
                E.SPRING -> {
                    val tx = floor(s.x).toInt(); val ty = floor(s.y + 0.01f).toInt()
                    if (inb(tx, ty)) launcher[tx + ty * w] = Phys.SPRING_V
                }
                E.GEYSER -> {
                    val tx = floor(s.x).toInt(); val ty = floor(s.y + 0.01f).toInt()
                    if (inb(tx, ty)) launcher[tx + ty * w] = Phys.SPRING_V * 0.9f
                }
            }
        }
        for (y in 0 until h - 1) for (x in 0 until w) {
            if (mapTiles[x + y * w] == T.BOUNCE) launcher[x + (y + 1) * w] = Phys.BOUNCE_V_HELD
        }
    }

    private fun inb(x: Int, y: Int) = x in 0 until w && y in 0 until h
    private fun tile(x: Int, y: Int): Int = if (x < 0 || x >= w) T.STONE else if (y < 0 || y >= h) T.EMPTY else mapTiles[x + y * w]
    private fun liq(x: Int, y: Int): Int = if (inb(x, y)) level.liquid[x + y * w].toInt() else Liquid.NONE
    private fun solid(x: Int, y: Int) = T.solid(tile(x, y))
    private fun supports(x: Int, y: Int): Boolean { val t = tile(x, y); return (T.solid(t) && !T.hazard(t)) || t == T.ONEWAY }

    /** Can the (big) body stand with its centre in column tx and feet on row ty? */
    fun canStand(tx: Int, ty: Int): Boolean {
        if (tx < 0 || tx >= w || ty < 1 || ty >= h - 1) return false
        if (!supports(tx, ty - 1)) return false
        if (solid(tx, ty) || solid(tx, ty + 1)) return false
        if (liq(tx, ty) == Liquid.LAVA) return false
        return true
    }

    /** 0 free, 1 solid, 2 deadly (hazard, lava, below world). */
    private fun bodyBlocked(cx: Float, fy: Float): Int {
        if (fy < -0.5f) return 2
        val x0 = floor(cx - bw / 2 + 0.02f).toInt(); val x1 = floor(cx + bw / 2 - 0.02f).toInt()
        val y0 = floor(fy + 0.02f).toInt(); val y1 = floor(fy + bh - 0.02f).toInt()
        var res = 0
        for (yy in y0..y1) for (xx in x0..x1) {
            val t = tile(xx, yy)
            if (T.solid(t)) { if (T.hazard(t)) return 2; res = 1 }
            if (liq(xx, yy) == Liquid.LAVA) return 2
        }
        return res
    }

    // ---- search state ----
    private lateinit var reach: BooleanArray
    private lateinit var visited: BooleanArray
    private lateinit var wallSeen: BooleanArray
    private lateinit var waterSeen: BooleanArray
    private lateinit var queue: IntArray
    private var qh = 0
    private var qt = 0
    private val wallQueue = ArrayList<FloatArray>()
    private var goalReached = false
    private var goalTy = 0
    private val pathX = FloatArray(260)
    private val pathY = FloatArray(260)

    private fun push(tx: Int, ty: Int) {
        if (!inb(tx, ty)) return
        val k = tx + ty * w
        if (visited[k]) return
        visited[k] = true
        queue[qt++] = k
    }

    private fun markBody(cx: Float, fy: Float) {
        val x0 = floor(cx - bw / 2 + 0.02f).toInt(); val x1 = floor(cx + bw / 2 - 0.02f).toInt()
        val y0 = floor(fy + 0.02f).toInt(); val y1 = floor(fy + bh - 0.02f).toInt()
        for (yy in y0..y1) for (xx in x0..x1) if (inb(xx, yy)) reach[xx + yy * w] = true
    }

    private fun checkGoal(cx: Float, fy: Float) {
        if (abs(cx - level.goalX) < 1.3f && fy < goalTy + 2.5f && fy + bh > goalTy - 0.2f) goalReached = true
    }

    private fun enterWater(tx: Int, ty: Int) {
        if (!inb(tx, ty) || waterSeen[tx + ty * w]) return
        val stack = ArrayList<Int>()
        stack.add(tx + ty * w); waterSeen[tx + ty * w] = true
        while (stack.isNotEmpty()) {
            val k = stack.removeAt(stack.size - 1)
            val x = k % w; val y = k / w
            reach[k] = true
            if (canStand(x, y)) push(x, y)
            if (liq(x, y + 1) != Liquid.WATER && !solid(x, y + 1)) {
                for (dy in 0..2) for (dx in -3..3) if (canStand(x + dx, y + 1 + dy)) push(x + dx, y + 1 + dy)
            }
            val nx = intArrayOf(x + 1, x - 1, x, x)
            val ny = intArrayOf(y, y, y + 1, y - 1)
            for (i in 0 until 4) {
                val ax = nx[i]; val ay = ny[i]
                if (inb(ax, ay) && !waterSeen[ax + ay * w] && liq(ax, ay) == Liquid.WATER && !solid(ax, ay)) {
                    waterSeen[ax + ay * w] = true; stack.add(ax + ay * w)
                }
            }
        }
    }

    /** Sweep a recorded trajectory from (sx, sy), mirrored by dir. */
    private fun sweep(tr: Traj, sx: Float, sy: Float, dir: Int) {
        var prevY = sy
        var prevCx = sx
        var n = 0
        for (i in 0 until tr.n) {
            val cx = sx + tr.dx[i] * dir
            val fy = sy + tr.dy[i]
            if (cx - bw / 2 < 0f || cx + bw / 2 > w) return
            if (fy < -1f) return
            if (tr.vy[i] <= 0f) {
                val row = floor(fy).toInt()
                if (prevY >= row + 1 - 0.001f) {
                    val x0 = floor(cx - bw / 2 + 0.02f).toInt(); val x1 = floor(cx + bw / 2 - 0.02f).toInt()
                    var landed = false; var spike = false
                    for (xx in x0..x1) {
                        val t = tile(xx, row)
                        if (T.solid(t) || t == T.ONEWAY) { landed = true; if (t == T.SPIKE) spike = true }
                    }
                    if (landed) {
                        if (spike) return
                        val ly = row + 1f
                        if (bodyBlocked(cx, ly) != 0) return
                        for (k in 0 until n) markBody(pathX[k], pathY[k])
                        markBody(cx, ly)
                        checkGoal(cx, ly)
                        var best = -1; var bd = 9f
                        for (xx in x0..x1) if (canStand(xx, row + 1)) { val d = abs(xx + 0.5f - cx); if (d < bd) { bd = d; best = xx } }
                        if (best >= 0) push(best, row + 1)
                        return
                    }
                }
            }
            val b = bodyBlocked(cx, fy)
            if (b == 2) return
            if (b == 1) {
                if (level.wallJump && bodyBlocked(prevCx, prevY) == 0) {
                    val side = if (tr.vxSign[i] * dir >= 0) 1 else -1
                    val wx = if (side > 0) floor(prevCx + bw / 2 + 0.06f).toInt() else floor(prevCx - bw / 2 - 0.06f).toInt()
                    val wy = floor(prevY + 0.25f).toInt()
                    if (solid(wx, wy) && solid(wx, wy + 1) && prevY > 0.5f) {
                        val key = (wx.coerceIn(0, w - 1) + wy.coerceIn(0, h - 1) * w) * 2 + if (side > 0) 1 else 0
                        if (!wallSeen[key]) {
                            wallSeen[key] = true
                            for (k in 0 until n) markBody(pathX[k], pathY[k])
                            wallQueue.add(floatArrayOf(prevCx, prevY, side.toFloat()))
                        }
                    }
                }
                return
            }
            val cTx = floor(cx).toInt(); val cTy = floor(fy + bh * 0.5f).toInt()
            if (liq(cTx, cTy) == Liquid.WATER) {
                for (k in 0 until n) markBody(pathX[k], pathY[k])
                enterWater(cTx, cTy)
                return
            }
            if (n < pathX.size) { pathX[n] = cx; pathY[n] = fy; n++ }
            checkGoal(cx, fy)
            prevY = fy; prevCx = cx
        }
    }

    fun validate(): Result {
        reach = BooleanArray(w * h)
        visited = BooleanArray(w * h)
        wallSeen = BooleanArray(w * h * 2)
        waterSeen = BooleanArray(w * h)
        queue = IntArray(w * h + 8)
        qh = 0; qt = 0
        wallQueue.clear()
        goalReached = false
        goalTy = Math.round(level.goalY)
        val stand = BooleanArray(w * h)
        var nodes = 0

        val startTx = floor(level.startX).toInt()
        val startTy = Math.round(level.startY)
        if (!canStand(startTx, startTy)) return Result(false, "start not standable", reach, stand, 0)
        push(startTx, startTy)
        val goalTx = floor(level.goalX).toInt()

        while (qh < qt || wallQueue.isNotEmpty()) {
            if (qh < qt) {
                val k = queue[qh++]
                nodes++
                val tx = k % w; val ty = k / w
                stand[k] = true
                markBody(tx + 0.5f, ty.toFloat())
                if (abs(tx - goalTx) <= 1 && abs(ty - goalTy) <= 1) goalReached = true
                if (liq(tx, ty) == Liquid.WATER) enterWater(tx, ty)

                val lv = launcher[k]
                if (lv > 0f) {
                    for (tr in Trajectories.launch(lv)) { sweep(tr, tx + 0.5f, ty.toFloat(), 1); sweep(tr, tx + 0.5f, ty.toFloat(), -1) }
                }
                val boring = isBoring(tx, ty)
                for (dir in DIRS) {
                    val nx = tx + dir
                    if (canStand(nx, ty)) push(nx, ty)
                    else if (inb(nx, ty) && !solid(nx, ty) && !solid(nx, ty + 1) && !supports(nx, ty - 1)) {
                        val sx = if (dir > 0) tx + 1 + bw / 2 + 0.01f else tx - bw / 2 - 0.01f
                        for (tr in Trajectories.walkOff) sweep(tr, sx, ty.toFloat(), dir)
                    }
                    if (!boring) for (tr in Trajectories.jumps) sweep(tr, tx + 0.5f, ty.toFloat(), dir)
                    if (!supports(nx, ty - 1) || solid(nx, ty)) {
                        val sxE = if (dir > 0) tx + 1 + bw / 2 - 0.12f else tx - bw / 2 + 0.12f
                        if (bodyBlocked(sxE, ty.toFloat()) == 0) for (tr in Trajectories.jumps) sweep(tr, sxE, ty.toFloat(), dir)
                    }
                }
            } else {
                val wn = wallQueue.removeAt(wallQueue.size - 1)
                val side = wn[2].toInt()
                for (tr in Trajectories.wallJumps) sweep(tr, wn[0], wn[1], -side)
            }
        }
        val ok = goalReached
        return Result(ok, if (ok) "ok" else "goal unreachable", reach, stand, nodes)
    }

    /**
     * A node in the middle of open flat ground with nothing within jump range (no blocks, platforms, pits,
     * height changes, liquids or launchers) can only reach the same flat ground, which walking already covers.
     */
    private fun isBoring(tx: Int, ty: Int): Boolean {
        for (x in tx - 10..tx + 10) {
            if (x < 0 || x >= w) return false
            if (!supports(x, ty - 1) || tile(x, ty - 1) != tile(tx, ty - 1)) return false
            for (y in ty..minOf(h - 1, ty + 7)) {
                val k = x + y * w
                if (mapTiles[k] != T.EMPTY || level.liquid[k].toInt() != Liquid.NONE || launcher[k] > 0f) return false
            }
            if (ty - 2 >= 0 && level.liquid[x + (ty - 1) * w].toInt() != Liquid.NONE) return false
        }
        return true
    }

    companion object {
        private val DIRS = intArrayOf(1, -1)
    }
}

/** A trajectory recorded in empty space, relative to its start, moving toward +x. */
class Traj(val n: Int, val dx: FloatArray, val dy: FloatArray, val vy: FloatArray, val vxSign: IntArray)

object Trajectories {
    private object Empty : CollisionMap {
        override fun tileAt(tx: Int, ty: Int) = T.EMPTY
        override fun liquidAt(tx: Int, ty: Int) = Liquid.NONE
        override val mapWidth = 1
        override val mapHeight = 1
    }

    private fun record(maxSteps: Int, setup: (PlayerSim) -> Unit, input: (Int, PlayerSim) -> Int): Traj {
        val p = PlayerSim()
        p.setSize(Phys.BIG_W, Phys.BIG_H)
        p.reset(0f, 0f)
        setup(p)
        val sx = p.x; val sy = p.y
        val dx = FloatArray(maxSteps); val dy = FloatArray(maxSteps); val vy = FloatArray(maxSteps); val vs = IntArray(maxSteps)
        var n = 0
        for (i in 0 until maxSteps) {
            p.step(input(i, p), Empty)
            // sample every 2nd step: bodies move < 0.7 tile per sample, so no tile can be skipped
            if (i % 2 == 1 || i == maxSteps - 1) { dx[n] = p.x - sx; dy[n] = p.y - sy; vy[n] = p.vy; vs[n] = if (p.vx >= 0f) 1 else -1; n++ }
            if (p.y - sy < -16f) break
        }
        return Traj(n, dx.copyOf(n), dy.copyOf(n), vy.copyOf(n), vs.copyOf(n))
    }

    /** Jump profiles: run-up speed x hold time x steering x tail-twirl. */
    val jumps: List<Traj> by lazy {
        val list = ArrayList<Traj>()
        for (v0 in floatArrayOf(0f, 4f, Phys.RUN_MAX)) for (hold in intArrayOf(5, 11, 999)) for (steer in 0..2) for (twirl in booleanArrayOf(false, true)) {
            if (v0 == 4f && (steer == 2 || hold == 5)) continue
            var twirled = false
            list.add(record(170, { p -> p.grounded = true; p.coyote = Phys.COYOTE; p.vx = v0 }) { i, p ->
                var b = 0
                val steerOn = when (steer) { 0 -> true; 1 -> i < 12; else -> i >= 16 }
                if (steerOn) b = b or In.RIGHT
                if (i == 0) b = b or In.JUMP or In.JUMP_PRESSED
                else if (i < hold) b = b or In.JUMP
                if (twirl && !twirled && i > 3 && p.vy < 0.8f) { b = b or In.JUMP_PRESSED or In.JUMP; twirled = true }
                b
            })
        }
        list
    }

    val walkOff: List<Traj> by lazy {
        val list = ArrayList<Traj>()
        for (v0 in floatArrayOf(2.5f, Phys.RUN_MAX)) for (steer in booleanArrayOf(true, false)) for (twirl in booleanArrayOf(false, true)) {
            var twirled = false
            list.add(record(170, { p -> p.vx = v0 }) { i, _ ->
                var b = if (steer || i < 4) In.RIGHT else 0
                if (twirl && !twirled && i == 8) { b = b or In.JUMP_PRESSED or In.JUMP; twirled = true }
                b
            })
        }
        list
    }

    private val launchCache = HashMap<Float, List<Traj>>()
    fun launch(v: Float): List<Traj> = synchronized(launchCache) {
        launchCache.getOrPut(v) {
            val list = ArrayList<Traj>()
            for (v0 in floatArrayOf(0f, 4f, Phys.RUN_MAX)) for (steer in 0..2) for (twirl in booleanArrayOf(false, true)) {
                var twirled = false
                list.add(record(220, { p -> p.vx = v0; p.launch(v) }) { i, p ->
                    var b = if (when (steer) { 0 -> true; 1 -> i < 14; else -> i >= 22 }) In.RIGHT else 0
                    if (twirl && !twirled && i > 3 && p.vy < 0.8f) { b = b or In.JUMP_PRESSED or In.JUMP; twirled = true }
                    b
                })
            }
            list
        }
    }

    val wallJumps: List<Traj> by lazy {
        val list = ArrayList<Traj>()
        for (back in intArrayOf(0, 11, 16)) for (twirl in booleanArrayOf(false, true)) {
            var twirled = false
            list.add(record(140, { p ->
                p.canWallJump = true; p.vy = Phys.WALL_JUMP_VY; p.vx = Phys.WALL_JUMP_VX
                p.wallLock = Phys.WALL_JUMP_LOCK; p.jumping = true; p.jumpCut = false
            }) { i, p ->
                var b = In.JUMP
                b = b or if (back == 0 || i < back) In.RIGHT else In.LEFT
                if (twirl && !twirled && i > 3 && p.vy < 0.8f) { b = b or In.JUMP_PRESSED; twirled = true }
                b
            })
        }
        list
    }
}
