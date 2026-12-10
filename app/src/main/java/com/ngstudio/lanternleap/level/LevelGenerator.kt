package com.ngstudio.lanternleap.level

import com.ngstudio.lanternleap.core.Pcg32
import com.ngstudio.lanternleap.level.LevelCatalog as LC
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Hint ids shown on wooden signs. */
object Hint {
    const val MOVE = 0; const val JUMP = 1; const val CRATE = 2; const val STOMP = 3; const val TWIRL = 4
    const val GEMS = 5; const val CHECKPOINT = 6; const val LANTERN = 7; const val WALLJUMP = 8; const val SPRING = 9
    const val ONEWAY = 10; const val SPARK = 11; const val LEAF = 12; const val POUND = 13; const val SPIKES = 14
    const val MOVERS = 15; const val CRUMBLE = 16; const val CONVEYOR = 17; const val SAWS = 18; const val ICE = 19
    const val WATER = 20; const val BOUNCE = 21; const val LAVA = 22; const val DARK = 23; const val GEYSER = 24
    const val ROCKS = 25
}

/** Decor prop kinds (renderer picks realm-specific art). */
object Decor {
    const val TREE = 0; const val BUSH = 1; const val FLOWER = 2; const val ROCK = 3; const val GRASS = 4; const val SPECIAL = 5
    const val FG_LEAVES = 6; const val MUSHROOM_LAMP = 7; const val FENCE = 8
}

object LevelGenerator {
    const val HEIGHT = 22
    const val BONUS_W = 30
    const val BONUS_DESIGNS = 10
    private const val MAX_ATTEMPTS = 60

    /** Deterministic: the same level number always yields the same validated level. */
    fun generate(number: Int): Level {
        val n = number.coerceIn(1, LC.TOTAL_LEVELS)
        for (attempt in 0 until MAX_ATTEMPTS) {
            val g = Gen(n, attempt)
            val lvl = g.build()
            val res = LevelValidator(lvl).validate()
            if (res.ok) {
                g.finalizeWith(res)
                lvl.generationAttempts = attempt + 1
                return lvl
            }
        }
        // Should never happen (covered by the 10,000-level test); a safe level keeps the game playable.
        val g = Gen(n, 999, safe = true)
        val lvl = g.build()
        g.finalizeWith(LevelValidator(lvl).validate())
        lvl.generationAttempts = MAX_ATTEMPTS + 1
        return lvl
    }

    /** Debug/test helper: the raw (unvalidated) build of one attempt. */
    fun buildAttempt(number: Int, attempt: Int): Level = Gen(number, attempt).build()

    /** Endless Dash: an infinitely varied run using a free seed and a chosen difficulty. */
    fun generateFree(seedLevel: Int, salt: Long): Level {
        for (attempt in 0 until MAX_ATTEMPTS) {
            val g = Gen(seedLevel, attempt, salt = salt)
            val lvl = g.build()
            val res = LevelValidator(lvl).validate()
            if (res.ok) { g.finalizeWith(res); return lvl }
        }
        return generate(seedLevel)
    }
}

private const val BONUS_DESIGNS = LevelGenerator.BONUS_DESIGNS

private class Gen(val n: Int, attempt: Int, val safe: Boolean = false, salt: Long = 0L) {
    val info = LevelInfo(n)
    val p = Difficulty.Params(n)
    val d = p.d
    val r = Pcg32.forLevel(n, attempt.toLong() + salt * 1000L)
    val realm = info.realm
    val boss = info.isBoss
    val hand = n <= 10 && salt == 0L

    val mainLen = if (boss) 52 else if (hand) HAND_LENGTH[n - 1] else (p.length * (if (info.isGate) 1.12f else 1f)).roundToInt()
    val totalW = mainLen + 26 + 30 + LevelGenerator.BONUS_W + 40
    val L = Level(n, totalW, LevelGenerator.HEIGHT)
    val surf = IntArray(totalW) { -1 }
    var x = 0
    var s = 3
    val minS = 2
    val maxS = 9
    val maxLedge = 13
    val crateCells = ArrayList<Int>()
    var lastPat = -1
    var prevPat = -1
    var enemiesPlaced = 0

    // ------------------------------------------------------------------ building blocks
    fun col(cx: Int, sh: Int) {
        if (cx < 0 || cx >= L.w) return
        surf[cx] = sh
        for (y in 0 until L.h) if (y < sh) L.set(cx, y, T.GROUND) else if (L.t(cx, y) == T.GROUND) L.set(cx, y, T.EMPTY)
    }
    fun flat(len: Int) { repeat(max(1, len)) { col(x, s); x++ } }
    fun gap(len: Int) { x += max(1, len) }
    fun clampS(v: Int) = v.coerceIn(minS, maxS)
    fun has(level: Int) = n >= level
    fun mods(m: Int) = L.modifiers and m != 0

    fun coinRow(x0: Int, x1: Int, y: Int) { for (cx in x0..x1) if (L.t(cx, y) == T.EMPTY) L.coin(cx, y) }
    fun coinArc(x0: Int, x1: Int, y0: Int, peak: Int) {
        val span = max(1, x1 - x0)
        for (cx in x0..x1) {
            val t = (cx - x0) / span.toFloat()
            val yy = y0 + (peak * 4f * t * (1 - t)).roundToInt()
            if (yy in 1 until L.h - 1) L.coin(cx, yy)
        }
    }
    fun sign(cx: Int, hint: Int) { if (surf.getOrElse(cx) { -1 } >= 0) L.signs.add(Spawn(E.SIGN, cx + 0.5f, surf[cx].toFloat(), hint.toFloat())) }

    // ------------------------------------------------------------------ enemies
    private val enemyPool: List<Pair<Int, Float>> by lazy {
        val list = ArrayList<Pair<Int, Float>>()
        list.add(E.BUMBLEEN to 3f)
        if (has(LC.UNLOCK_SPIKESHELL)) list.add(E.SPIKESHELL to 1.4f + d)
        if (has(LC.UNLOCK_HOPPER)) list.add(E.HOPPER to 1.2f)
        if (has(LC.UNLOCK_FLITBAT)) list.add(E.FLITBAT to 0.9f + (if (realm == Realm.CAVES || realm == Realm.GROVE) 1.5f else 0f))
        fun realmEnemy(type: Int, unlock: Int, vararg home: Realm) {
            if (!has(unlock)) return
            val atHome = realm in home
            if (n < 500 && !atHome) return
            list.add(type to if (atHome) 2.2f else 0.5f)
        }
        realmEnemy(E.GOLEM, LC.UNLOCK_GOLEM, Realm.CAVES, Realm.DESERT, Realm.VOLCANO)
        realmEnemy(E.PENGO, LC.UNLOCK_PENGO, Realm.FROST)
        realmEnemy(E.WISP, LC.UNLOCK_WISP, Realm.VOLCANO, Realm.DESERT)
        realmEnemy(E.GLOOMLING, LC.UNLOCK_GLOOMLING, Realm.GROVE)
        realmEnemy(E.BOMBER, LC.UNLOCK_BOMBER, Realm.CLOCKWORK, Realm.CAVES)
        list
    }

    fun pickEnemy(): Int {
        val w = FloatArray(enemyPool.size) { enemyPool[it].second }
        return enemyPool[r.weighted(w)].first
    }

    fun enemy(cx: Int, type: Int = pickEnemy()) {
        if (safe || cx < 9 || cx >= mainLen - 10) return
        val sy = surf.getOrElse(cx) { -1 }
        if (sy < 0) return
        if (L.spawns.any { E.isEnemy(it.type) && kotlin.math.abs(it.x - (cx + 0.5f)) < 2f }) return
        val y = when (type) {
            E.FLITBAT -> sy + 2.6f + r.nextFloat()
            E.WISP -> sy + 1.6f
            E.GLOOMLING -> sy + 1.2f
            else -> sy.toFloat()
        }
        L.spawns.add(Spawn(type, cx + 0.5f, y, a = p.enemySpeed))
        enemiesPlaced++
    }

    fun sprinkle(x0: Int, x1: Int) {
        if (x1 - x0 < 2) return
        val expected = (x1 - x0 + 1) * p.enemyPer10 / 10f
        var k = expected.toInt() + if (r.chance(expected - expected.toInt())) 1 else 0
        var guard = 0
        while (k > 0 && guard++ < 12) {
            val cx = r.range(x0, x1)
            if (surf[cx] >= 0 && surf.getOrElse(cx - 1) { -1 } == surf[cx] && surf.getOrElse(cx + 1) { -1 } == surf[cx]) { enemy(cx); k-- }
        }
    }

    // ------------------------------------------------------------------ patterns
    fun patFlat(len: Int = r.range(4, 8), enemies: Boolean = true, coins: Boolean = r.chance(0.45f)) {
        val x0 = x; flat(len)
        if (coins && len >= 4) coinRow(x0 + 1, x0 + len - 2, s + r.range(1, 2))
        if (enemies) sprinkle(x0, x - 1)
    }

    fun patStepUp(steps: Int = r.range(1, 2)) {
        repeat(steps) {
            val up = if (d > 0.5f && r.chance(0.3f)) 3 else r.range(1, 2)
            val ns = clampS(s + up)
            if (ns == s) { flat(2); return@repeat }
            s = ns; val x0 = x; flat(r.range(2, 4))
            if (r.chance(0.35f)) coinRow(x0, x - 1, s + 1)
        }
    }

    fun patStepDown() {
        s = clampS(s - r.range(1, 3)); val x0 = x; flat(r.range(3, 6)); sprinkle(x0 + 1, x - 1)
    }

    fun patGap(g: Int = r.range(1, p.maxGap), dh: Int = r.range(-1, 1)) {
        var gg = g; var h2 = dh
        if (h2 > 0 && gg > 3) gg = 3
        if (gg >= 5) h2 = min(h2, 0)
        coinArc(x - 1, x + gg, s + 1, 2 + gg / 2)
        gap(gg); s = clampS(s + h2)
        val x0 = x; flat(r.range(3, 5)); sprinkle(x0 + 1, x - 1)
    }

    fun patIslands() {
        val count = r.range(2, 3)
        repeat(count) {
            gap(r.range(1, max(1, p.maxGap - 1))); s = clampS(s + r.range(-1, 1))
            val w = r.range(min(p.minPlatform, 3), 4)
            val x0 = x; flat(w)
            if (w >= 3 && r.chance(0.3f + d)) enemy(x0 + w / 2)
            if (r.chance(0.5f)) coinRow(x0, x - 1, s + 2)
        }
        gap(r.range(1, max(1, p.maxGap - 1))); flat(3)
    }

    fun patPillars() {
        val count = r.range(2, 4)
        repeat(count) {
            gap(r.range(1, max(1, p.maxGap - 1)))
            s = clampS(s + r.range(-2, 2))
            val x0 = x; flat(r.range(p.minPlatform, p.minPlatform + 1))
            L.coin(x0, s + 2)
        }
        gap(r.range(1, max(1, p.maxGap - 1))); flat(3)
    }

    fun patFloating() {
        if (!has(LC.UNLOCK_ONEWAY)) { patGap(); return }
        val pitW = r.range(7, 10 + (4 * d).toInt())
        val x0 = x
        var c = x0 + r.range(1, min(3, p.maxGap))
        var lastH = s
        while (c < x0 + pitW - 2) {
            val pw = r.range(max(2, p.minPlatform - 1), 4)
            val ph = (lastH + r.range(-1, 2)).coerceIn(s, s + 3).coerceAtMost(maxLedge - 2)
            for (k in 0 until pw) L.set(c + k, ph - 1, T.ONEWAY)
            if (r.chance(0.6f)) coinRow(c, c + pw - 1, ph + 1)
            lastH = ph
            c += pw + r.range(1, max(1, p.maxGap - 1))
        }
        x = max(c, x0 + pitW)
        s = clampS(min(lastH, s + 1)); flat(r.range(3, 5))
    }

    fun patCrates() {
        val len = r.range(7, 10)
        val x0 = x; flat(len)
        val by = s + 3
        val start = x0 + r.range(1, 2)
        val shape = r.nextInt(4)
        val cells = when (shape) {
            0 -> intArrayOf(T.BRICK, T.CRATE, T.BRICK)
            1 -> intArrayOf(T.CRATE)
            2 -> intArrayOf(T.BRICK, T.CRATE, T.BRICK, T.CRATE, T.BRICK)
            else -> intArrayOf(T.CRATE, T.BRICK, T.BRICK)
        }
        for (i in cells.indices) {
            val cx = start + i
            if (cx >= x - 1) break
            L.set(cx, by, cells[i])
            if (cells[i] == T.CRATE) crateCells.add(L.idx(cx, by)) else L.coin(cx, by + 1)
        }
        if (shape == 2 && r.chance(0.5f)) { L.set(start + 2, by + 4, T.CRATE); crateCells.add(L.idx(start + 2, by + 4)) }
        if (r.chance(0.5f + d * 0.4f)) enemy(x0 + len - 2)
    }

    fun patPyramid() {
        val m = r.range(2, 4)
        val top = s + m
        if (top > maxLedge - 1) { patFlat(); return }
        val x0 = x
        flat(2 * m + 3)
        for (i in 0 until m) {
            for (yy in s until s + i + 1) { L.set(x0 + 1 + i, yy, T.STONE); L.set(x0 + 1 + 2 * m - i, yy, T.STONE) }
        }
        for (yy in s until top) L.set(x0 + 1 + m, yy, T.STONE)
        L.coin(x0 + 1 + m, top + 1); L.coin(x0 + 1 + m, top + 2)
    }

    fun patGauntlet() {
        val len = r.range(10, 15)
        val x0 = x; flat(len)
        val k = r.range(2, 2 + (3 * d).toInt())
        repeat(k) { enemy(r.range(x0 + 2, x - 2)) }
        if (r.chance(0.6f)) {
            val px = x0 + r.range(2, 4); val pw = r.range(3, 5)
            val t = if (has(LC.UNLOCK_ONEWAY)) T.ONEWAY else T.BRICK
            for (i in 0 until pw) L.set(px + i, s + 3, t)
            coinRow(px, px + pw - 1, s + 4)
        }
    }

    fun patSpikes() {
        if (!has(LC.UNLOCK_SPIKES)) { patGap(); return }
        val sw = r.range(1, if (d < 0.25f) 2 else min(p.maxGap, 4))
        val x0 = x; flat(sw + 5)
        for (i in 0 until sw) L.set(x0 + 2 + i, s, T.SPIKE)
        coinArc(x0 + 1, x0 + 2 + sw, s + 2, 2)
        if (sw >= 4 && has(LC.UNLOCK_ONEWAY)) for (i in 0 until 2) L.set(x0 + 2 + sw / 2 - 1 + i, s + 3, T.ONEWAY)
    }

    fun patSpring() {
        if (!has(LC.UNLOCK_SPRINGS)) { patStepUp(); return }
        val hi = s + r.range(5, 6)
        if (hi > maxLedge) { patFlat(); return }
        val x0 = x; flat(4)
        L.spawns.add(Spawn(E.SPRING, x0 + 2.5f, s.toFloat()))
        if (r.chance(0.5f)) {
            // spring over a pit to a high ledge
            gap(r.range(2, 4)); s = hi; flat(r.range(4, 6))
        } else { s = hi; flat(r.range(4, 6)) }
        coinRow(x - 4, x - 1, s + 1)
    }

    fun patStack() {
        if (!has(LC.UNLOCK_ONEWAY)) { patStepUp(); return }
        val target = s + r.range(5, 6)
        if (target > maxLedge) { patFlat(); return }
        val x0 = x; flat(7)
        L.set(x0 + 2, s + 2, T.ONEWAY); L.set(x0 + 3, s + 2, T.ONEWAY); L.set(x0 + 4, s + 2, T.ONEWAY)
        L.set(x0 + 4, s + 5, T.ONEWAY); L.set(x0 + 5, s + 5, T.ONEWAY); L.set(x0 + 6, s + 5, T.ONEWAY)
        coinRow(x0 + 2, x0 + 4, s + 3)
        s = target; flat(r.range(3, 5))
    }

    fun patMoverH() {
        if (!has(LC.UNLOCK_MOVERS)) { patFloating(); return }
        val pw = r.range(7, 10)
        val speed = p.moverSpeed * if (mods(Mod.FAST_PLATFORMS)) 1.3f else 1f
        val x0 = x
        L.spawns.add(Spawn(E.MOVER, x0 + 1.5f, s.toFloat(), a = (pw - 3).toFloat(), b = 0f, c = speed, d = 3f))
        coinRow(x0 + 2, x0 + pw - 3, s + 2)
        gap(pw); flat(r.range(3, 5))
    }

    fun patMoverV() {
        if (!has(LC.UNLOCK_MOVERS)) { patStepUp(); return }
        val rise = r.range(4, 6)
        if (s + rise > maxLedge) { patFlat(); return }
        val x0 = x; flat(2)
        val speed = p.moverSpeed * 0.8f
        L.spawns.add(Spawn(E.MOVER, x0 + 3.5f, s.toFloat(), a = 0f, b = rise.toFloat(), c = speed, d = 3f))
        gap(3)
        s += rise; flat(r.range(4, 6))
        L.coin(x0 + 3, s + 1)
    }

    fun patTurrets() {
        if (!has(LC.UNLOCK_TURRET)) { patGauntlet(); return }
        val len = r.range(10, 14)
        val x0 = x; flat(len)
        val k = if (d > 0.45f && r.chance(0.5f)) 2 else 1
        for (i in 0 until k) {
            val tx = x0 + len - 2 - i * 5
            val ped = r.range(1, 2)
            for (yy in s until s + ped) L.set(tx, yy, T.STONE)
            L.spawns.add(Spawn(E.TURRET, tx + 0.5f, (s + ped).toFloat(), a = p.turretInterval))
        }
        coinRow(x0 + 2, x0 + 5, s + 1)
    }

    fun patCrumble() {
        if (!has(LC.UNLOCK_CRUMBLE)) { patGap(); return }
        val pw = r.range(4, 7 + (3 * d).toInt())
        val x0 = x
        for (i in 0 until pw) L.set(x0 + i, s - 1, T.CRUMBLE)
        coinRow(x0, x0 + pw - 1, s + 1)
        gap(pw); flat(r.range(3, 5))
    }

    fun patBats() {
        if (!has(LC.UNLOCK_FLITBAT)) { patGauntlet(); return }
        val len = r.range(10, 14)
        val x0 = x; flat(len)
        val k = r.range(2, 3)
        repeat(k) { enemy(x0 + 2 + it * (len - 4) / k, E.FLITBAT) }
    }

    fun patWallShaft() {
        if (!L.wallJump) { patStepUp(); return }
        val rise = r.range(5, 7)
        if (s + rise > maxLedge) { patStepDown(); return }
        val x0 = x; flat(5)
        // floating wall piece creates a shaft with the cliff face
        for (yy in s + 2..s + rise) L.set(x0 + 2, yy, T.STONE)
        s += rise; flat(r.range(4, 6))
        for (yy in (s - rise + 2) until s) L.coin(x0 + 3, yy)
    }

    fun patConveyor() {
        if (!has(LC.UNLOCK_CONVEYOR)) { patFlat(); return }
        val len = r.range(7, 11)
        val x0 = x; flat(len)
        val dirT = if (r.chance(0.5f)) T.CONV_L else T.CONV_R
        for (i in 1 until len - 1) L.set(x0 + i, s - 1, dirT)
        if (has(LC.UNLOCK_SPIKES) && r.chance(0.5f)) L.set(x0 + len / 2, s, T.SPIKE)
        coinRow(x0 + 2, x0 + len - 3, s + 2)
    }

    fun patSaws() {
        if (!has(LC.UNLOCK_SAW)) { patSpikes(); return }
        val len = r.range(10, 13)
        val x0 = x; flat(len)
        val speed = 1.5f + 2f * d
        if (r.chance(0.5f)) {
            L.spawns.add(Spawn(E.SAW, x0 + len / 2 + 0.5f, s + 0.6f, a = 0f, b = 3.2f, c = speed))
        } else {
            L.spawns.add(Spawn(E.SAW, x0 + 2.5f, s + 2.6f, a = (len - 5).toFloat(), b = 0f, c = speed))
        }
        coinRow(x0 + 1, x0 + len - 2, s + 1)
    }

    fun patRocks() {
        if (!has(LC.UNLOCK_FALLING_ROCK)) { patFlat(); return }
        val len = r.range(9, 13)
        val ceil = s + 7
        if (ceil >= L.h - 1) { patFlat(); return }
        val x0 = x; flat(len)
        for (i in 0 until len) { L.set(x0 + i, ceil, T.STONE); L.set(x0 + i, ceil + 1, T.STONE) }
        var cx = x0 + 3
        while (cx < x0 + len - 2) { L.spawns.add(Spawn(E.FALLING_ROCK, cx + 0.5f, ceil.toFloat())); cx += r.range(3, 4) }
        coinRow(x0 + 1, x0 + len - 2, s + 1)
    }

    fun patGeyser() {
        if (!has(LC.UNLOCK_GEYSER)) { patSpring(); return }
        val hi = s + r.range(5, 6)
        if (hi > maxLedge) { patFlat(); return }
        val x0 = x; flat(4)
        L.spawns.add(Spawn(E.GEYSER, x0 + 2.5f, s.toFloat(), a = 6f))
        gap(r.range(1, 3)); s = hi; flat(r.range(4, 6))
        for (yy in (s - 3)..(s + 1)) L.coin(x0 + 2, yy)
    }

    fun patIce() {
        val len = r.range(8, 12)
        val x0 = x; flat(len)
        for (i in 0 until len) L.set(x0 + i, s - 1, T.ICE)
        if (r.chance(0.6f)) { gap(r.range(2, max(2, p.maxGap - 1))); val x1 = x; flat(r.range(4, 6)); for (i in 0 until 3) L.set(x1 + i, s - 1, T.ICE) }
        sprinkle(x0 + 2, x0 + len - 2)
    }

    fun patWater() {
        val poolW = r.range(7, 12)
        val depth = r.range(3, 4)
        if (s - depth < 1) { s += depth - s + 1 }
        val bottom = s - depth
        val x0 = x
        for (i in 0 until poolW) {
            col(x0 + i, bottom)
            for (yy in bottom until s) L.setLiq(x0 + i, yy, Liquid.WATER)
        }
        // underwater coins and an optional mid-pool rock
        coinRow(x0 + 1, x0 + poolW - 2, bottom + 1)
        if (poolW >= 10) { L.set(x0 + poolW / 2, bottom, T.STONE); L.set(x0 + poolW / 2, bottom + 1, T.STONE) }
        x = x0 + poolW
        flat(r.range(3, 5))
    }

    fun patBounce() {
        val x0 = x; flat(2)
        val pads = r.range(2, 3)
        repeat(pads) {
            gap(r.range(2, 4)); val px = x; flat(1); L.set(px, s - 1, T.BOUNCE)
            coinArc(px - 2, px + 3, s + 3, 3)
        }
        gap(r.range(2, 3))
        s = clampS(s + r.range(0, 2)); flat(r.range(3, 5))
        if (x0 > 0) coinRow(x0, x0 + 1, s + 1)
    }

    fun patLava() {
        val pitW = r.range(6, 9 + (3 * d).toInt())
        val x0 = x
        for (i in 0 until pitW) { surf[x0 + i] = -1; for (yy in 0 until max(1, s - 2)) L.setLiq(x0 + i, yy, Liquid.LAVA) }
        var c = x0 + r.range(1, 2)
        while (c < x0 + pitW - 2) {
            val ph = s + r.range(-1, 1)
            if (r.chance(0.5f)) { L.set(c, ph - 1, T.STONE); L.set(c + 1, ph - 1, T.STONE) } else { L.set(c, ph - 1, T.ONEWAY); L.set(c + 1, ph - 1, T.ONEWAY); L.set(c + 2, ph - 1, T.ONEWAY) }
            L.coin(c, ph + 1)
            c += r.range(3, 3 + max(1, p.maxGap - 2))
        }
        x = max(c, x0 + pitW); flat(r.range(3, 5))
    }

    fun patHighRoad() {
        val len = r.range(12, 16)
        val x0 = x; flat(len)
        val hy = s + 3
        val t = if (has(LC.UNLOCK_ONEWAY)) T.ONEWAY else T.BRICK
        for (i in 3 until len - 2) L.set(x0 + i, hy, t)
        coinRow(x0 + 3, x0 + len - 3, hy + 1)
        sprinkle(x0 + 3, x0 + len - 2)
    }

    fun patValley() {
        val depth = r.range(2, 3)
        val ns = clampS(s - depth)
        if (ns == s) { patFlat(); return }
        s = ns
        val x0 = x; flat(r.range(6, 10)); sprinkle(x0 + 1, x - 2)
        s = clampS(s + r.range(1, 2)); flat(2); s = clampS(s + 1); flat(3)
    }

    // ------------------------------------------------------------------ pattern table
    class Pat(val id: Int, val minLevel: Int, val weight: () -> Float, val run: () -> Unit)

    private val pats: List<Pat> by lazy {
        val home = { rm: Realm, k: Float -> if (realm == rm) k else 1f }
        val fresh = { unlock: Int -> if (n in unlock until unlock + 10) 3.5f else 1f }
        listOf(
            Pat(0, 1, { 1.2f - 0.8f * d }) { patFlat() },
            Pat(1, 1, { 0.9f }) { patStepUp() },
            Pat(2, 1, { 0.8f }) { patStepDown() },
            Pat(3, 1, { 1.1f + 0.5f * d }) { patGap() },
            Pat(4, 1, { 0.3f + 1.0f * d }) { patIslands() },
            Pat(5, 1, { 0.25f + 0.9f * d }) { patPillars() },
            Pat(6, LC.UNLOCK_ONEWAY, { 0.8f * fresh(LC.UNLOCK_ONEWAY) * home(Realm.CANDY, 1.5f) }) { patFloating() },
            Pat(7, 1, { 0.9f - 0.4f * d + if (mods(Mod.BRICKS)) 1.2f else 0f }) { patCrates() },
            Pat(8, 1, { 0.45f * home(Realm.DESERT, 2f) }) { patPyramid() },
            Pat(9, 1, { 0.3f + 0.8f * d }) { patGauntlet() },
            Pat(10, LC.UNLOCK_SPIKES, { (0.4f + p.hazardPer10 * 0.35f) * fresh(LC.UNLOCK_SPIKES) }) { patSpikes() },
            Pat(11, LC.UNLOCK_SPRINGS, { 0.55f * fresh(LC.UNLOCK_SPRINGS) }) { patSpring() },
            Pat(12, LC.UNLOCK_ONEWAY, { 0.45f }) { patStack() },
            Pat(13, LC.UNLOCK_MOVERS, { 0.6f * fresh(LC.UNLOCK_MOVERS) * home(Realm.CLOCKWORK, 2f) }) { patMoverH() },
            Pat(14, LC.UNLOCK_MOVERS, { 0.35f * home(Realm.CLOCKWORK, 2f) }) { patMoverV() },
            Pat(15, LC.UNLOCK_TURRET, { (0.3f + 0.6f * d) * fresh(LC.UNLOCK_TURRET) * (if (mods(Mod.EXTRA_TURRETS)) 2.5f else 1f) }) { patTurrets() },
            Pat(16, LC.UNLOCK_CRUMBLE, { (0.3f + 0.6f * d) * fresh(LC.UNLOCK_CRUMBLE) }) { patCrumble() },
            Pat(17, LC.UNLOCK_FLITBAT, { (0.35f + 0.5f * d) * home(Realm.CAVES, 2f) * home(Realm.GROVE, 1.6f) }) { patBats() },
            Pat(18, LC.UNLOCK_WALLJUMP, { 0.45f * fresh(LC.UNLOCK_WALLJUMP) * home(Realm.FOREST, 2.5f) }) { patWallShaft() },
            Pat(19, LC.UNLOCK_CONVEYOR, { 0.35f * fresh(LC.UNLOCK_CONVEYOR) * home(Realm.CLOCKWORK, 4f) }) { patConveyor() },
            Pat(20, LC.UNLOCK_SAW, { (0.3f + 0.8f * d) * fresh(LC.UNLOCK_SAW) }) { patSaws() },
            Pat(21, LC.UNLOCK_FALLING_ROCK, { 0.35f * home(Realm.CAVES, 3f) * home(Realm.VOLCANO, 1.5f) }) { patRocks() },
            Pat(22, LC.UNLOCK_GEYSER, { if (realm == Realm.DESERT) 1.6f else if (n > 500) 0.2f else 0f }) { patGeyser() },
            Pat(23, 1, { if (realm == Realm.FROST || mods(Mod.ICE_FLOORS)) (if (has(LC.UNLOCK_ICE) || mods(Mod.ICE_FLOORS)) 1.6f else 0f) else 0f }) { patIce() },
            Pat(24, LC.UNLOCK_WATER, { if (realm == Realm.LAGOON) 2.2f else if (n > 500) 0.15f else 0f }) { patWater() },
            Pat(25, LC.UNLOCK_BOUNCE, { if (realm == Realm.CANDY) 1.8f else if (n > 500) 0.2f else 0f }) { patBounce() },
            Pat(26, LC.UNLOCK_LAVA, { if (realm == Realm.VOLCANO) 1.8f else if (n > 500) 0.1f else 0f }) { patLava() },
            Pat(27, 1, { 0.55f }) { patHighRoad() },
            Pat(28, 1, { 0.5f }) { patValley() },
        )
    }

    private fun runRandomPatterns(endX: Int) {
        while (x < endX) {
            val avail = pats.filter { has(it.minLevel) }
            val w = FloatArray(avail.size) { i ->
                val pt = avail[i]
                var wt = pt.weight()
                if (pt.id == lastPat) wt *= 0.15f
                if (pt.id == prevPat) wt *= 0.5f
                if (safe && pt.id != 0) wt = if (pt.id == 1 || pt.id == 2) 0.3f else 0f
                wt
            }
            val pick = avail[r.weighted(w)]
            pick.run()
            prevPat = lastPat; lastPat = pick.id
            // breathing room between patterns
            if (r.chance(0.55f)) { val x0 = x; flat(r.range(1, 3)); if (r.chance(0.3f)) coinRow(x0, x - 1, s + 1) }
            if (x >= mainLen - 18) break
        }
    }

    // ------------------------------------------------------------------ level assembly
    fun build(): Level {
        L.boss = boss
        s = if (hand) 3 else r.range(3, 4)
        // start area
        flat(9)
        L.startX = 3.5f; L.startY = s.toFloat()
        when {
            boss -> buildBoss()
            hand -> buildHand()
            else -> {
                introduceUnlock()
                runRandomPatterns(mainLen - 18)
            }
        }
        // goal area
        if (!boss) {
            while (x < mainLen - 16) flat(1)
            val x0 = x; flat(16)
            L.goalX = x0 + 9.5f; L.goalY = s.toFloat()
            coinRow(x0 + 2, x0 + 6, s + 1)
        }
        L.mainEndX = x
        // the blaster comes with the Sprout: a stage without any crate (boss arenas, crate-less rolls) gets one over the start area
        if (crateCells.isEmpty()) {
            val by = L.startY.toInt() + 3
            L.set(6, by, T.CRATE); crateCells.add(L.idx(6, by))
        }
        // solid wall separating the bonus room
        for (cx in x until x + 26) { col(cx, L.h); }
        x += 26
        buildBonusRoom()
        // fill remaining columns solid
        while (x < L.w) { col(x, L.h); x++ }
        applyMaterials()
        val expected = mainLen / 3.1f
        L.timeLimit = ((expected * (2.6f - 0.9f * d)).coerceIn(180f, 600f) / 10f).roundToInt() * 10
        if (L.modifiers and Mod.TIME_ATTACK != 0) L.timeLimit = max(90, (L.timeLimit * 0.75f).roundToInt() / 10 * 10)
        if (boss) L.timeLimit = 300
        return L
    }

    private fun introduceUnlock() {
        val hint = when (n) {
            LC.UNLOCK_SPIKES -> Hint.SPIKES
            LC.UNLOCK_SPRINGS -> Hint.SPRING
            LC.UNLOCK_MOVERS -> Hint.MOVERS
            LC.UNLOCK_SPARK -> Hint.SPARK
            LC.UNLOCK_CRUMBLE -> Hint.CRUMBLE
            LC.UNLOCK_WALLJUMP -> Hint.WALLJUMP
            LC.UNLOCK_CONVEYOR -> Hint.CONVEYOR
            LC.UNLOCK_LEAF -> Hint.LEAF
            LC.UNLOCK_SAW -> Hint.SAWS
            LC.UNLOCK_FALLING_ROCK -> Hint.ROCKS
            LC.UNLOCK_GEYSER -> Hint.GEYSER
            LC.UNLOCK_ICE -> Hint.ICE
            LC.UNLOCK_WATER -> Hint.WATER
            LC.UNLOCK_BOUNCE -> Hint.BOUNCE
            LC.UNLOCK_LAVA -> Hint.LAVA
            401 -> Hint.DARK
            else -> -1
        }
        if (hint >= 0) sign(6, hint)
        // first levels of a new mechanic open with that mechanic right away
        when (n) {
            LC.UNLOCK_SPIKES -> patSpikes()
            LC.UNLOCK_SPRINGS -> patSpring()
            LC.UNLOCK_MOVERS -> patMoverH()
            LC.UNLOCK_SPARK -> patCrates()
            LC.UNLOCK_CRUMBLE -> patCrumble()
            LC.UNLOCK_WALLJUMP -> { patFlat(4, enemies = false); patWallShaft() }
            LC.UNLOCK_CONVEYOR -> patConveyor()
            LC.UNLOCK_SAW -> patSaws()
            LC.UNLOCK_FALLING_ROCK -> patRocks()
            LC.UNLOCK_GEYSER -> patGeyser()
            LC.UNLOCK_WATER -> patWater()
            LC.UNLOCK_BOUNCE -> patBounce()
            LC.UNLOCK_LAVA -> patLava()
        }
    }

    private fun buildBoss() {
        // arena: flat floor, two floating ledges, boss in the middle; the lantern appears when it is defeated
        val x0 = x
        flat(36)
        val t = T.ONEWAY
        for (i in 0 until 4) { L.set(x0 + 8 + i, s + 3, t); L.set(x0 + 24 + i, s + 3, t) }
        val hp = 3 + (d * 5).roundToInt() + info.cycle / 4
        L.spawns.add(Spawn(E.BOSS, x0 + 22f, s.toFloat(), a = realm.ordinal.toFloat(), b = hp.toFloat(), c = d))
        L.goalX = x0 + 32.5f; L.goalY = s.toFloat()
        flat(6)
    }

    private fun buildHand() {
        val seq: List<() -> Unit> = when (n) {
            1 -> listOf(
                { sign(5, Hint.MOVE); patFlat(6, false, true) },
                { sign(x + 1, Hint.JUMP); patStepUp(1) }, { patFlat(4, false) }, { patStepUp(1) },
                { patFlat(5, false, true) }, { patGap(1, 0) }, { patFlat(6, false, true) }, { patStepDown() },
                { sign(x + 1, Hint.CRATE); patCratesFixed(sprout = true) },
                { sign(x + 1, Hint.STOMP); patFlat(4, false) }, { patFlatEnemy(9, 1) },
                { patGap(2, 0) }, { patFlat(5, false, true) }, { patPyramidFixed(2) },
                { sign(x + 2, Hint.LANTERN); patFlat(6, false, true) },
            )
            2 -> listOf(
                { patFlat(6, false, true) }, { patGap(2, 0) }, { patFlatEnemy(8, 1) }, { patStepUp(2) },
                { patGap(2, -1) }, { patCratesFixed(sprout = false) }, { patFlatEnemy(10, 2) }, { patGap(3, 0) },
                { patStepUp(1) }, { patFlat(4, false, true) }, { patStepDown() }, { patFlatEnemy(8, 1) }, { patPyramidFixed(3) },
            )
            3 -> listOf(
                { sign(x + 2, Hint.TWIRL); patFlat(5, false) }, { patGap(3, 0) }, { patFlat(4, false, true) },
                { patTwirlGap(5) }, { patFlatEnemy(9, 1) }, { patStepUp(2) }, { patTwirlGap(5) }, { patFlat(6, false, true) },
                { patCratesFixed(sprout = true) }, { patFlatEnemy(9, 2) }, { patGap(3, -1) }, { patFlat(5, false, true) },
            )
            4 -> listOf(
                { patFlat(5, false, true) }, { patPillarsFixed(3, 2) }, { patFlatEnemy(9, 2) }, { patStepUp(2) },
                { patPillarsFixed(3, 3) }, { patCratesFixed(sprout = false) }, { patFlatEnemy(10, 2) }, { patGap(3, 0) },
                { patPyramidFixed(3) }, { patFlatEnemy(8, 1) },
            )
            5 -> listOf(
                { sign(x + 2, Hint.GEMS); patFlat(6, false, true) }, { patCratesFixed(sprout = true) }, { patFlatEnemy(8, 1) },
                { patHighRoad() }, { patGap(3, 0) }, { patCratesFixed(sprout = false) }, { patStepUp(2) }, { patGap(3, -1) },
                { patFlatEnemy(10, 2) }, { patTwirlGap(5) }, { patFlat(5, false, true) },
            )
            6 -> listOf(
                { sign(x + 2, Hint.CHECKPOINT); patFlat(6, false, true) }, { patIslands() }, { patFlatEnemy(9, 2) }, { patStepUp(2) },
                { patIslands() }, { patCratesFixed(sprout = false) }, { patValley() }, { patGap(3, 0) }, { patFlatEnemy(10, 2) }, { patPillarsFixed(3, 3) },
            )
            7 -> listOf(
                { patFlat(5, false, true) }, { patGauntletFixed(3) }, { patHighRoad() }, { patGap(3, 1) }, { patStepUp(2) },
                { patTwirlGap(5) }, { patFlatEnemy(10, 2) }, { patCratesFixed(sprout = true) }, { patPillarsFixed(3, 3) }, { patGauntletFixed(3) },
            )
            8 -> listOf(
                { patFlat(5, false, true) }, { patValley() }, { patPyramidFixed(3) }, { patIslands() }, { patFlatEnemy(10, 2) },
                { patStepUp(2) }, { patTwirlGap(5) }, { patCratesFixed(sprout = false) }, { patGauntletFixed(3) }, { patGap(4, 0) },
                { patHighRoad() }, { patPillarsFixed(4, 3) },
            )
            9 -> listOf(
                { patFlat(5, false, true) }, { patPillarsFixed(4, 3) }, { patGauntletFixed(4) }, { patStepUp(2) }, { patGap(4, -1) },
                { patCratesFixed(sprout = true) }, { patIslands() }, { patTwirlGap(5) }, { patValley() }, { patHighRoad() },
                { patPyramidFixed(4) }, { patFlatEnemy(10, 3) },
            )
            else -> listOf(
                { patFlat(5, false, true) }, { patIslands() }, { patGauntletFixed(4) }, { patTwirlGap(5) }, { patPillarsFixed(4, 4) },
                { patCratesFixed(sprout = true) }, { patStepUp(2) }, { patGap(4, 0) }, { patHighRoad() }, { patValley() },
                { patTwirlGap(5) }, { patPyramidFixed(4) }, { patGauntletFixed(4) }, { patIslands() },
            )
        }
        for (step in seq) { step(); if (x < mainLen - 20) { flat(1) } }
        // fill the rest of the (longer) level with early-game patterns
        if (x < mainLen - 40) runRandomPatterns(mainLen - 18)
    }

    // fixed-parameter variants used by the hand-designed levels
    private fun patCratesFixed(sprout: Boolean) {
        val x0 = x; flat(8)
        val by = s + 3
        L.set(x0 + 2, by, T.BRICK); L.set(x0 + 3, by, T.CRATE); L.set(x0 + 4, by, T.BRICK); L.set(x0 + 5, by, T.CRATE)
        crateCells.add(L.idx(x0 + 3, by)); crateCells.add(L.idx(x0 + 5, by))
        if (sprout) L.crateItem[L.idx(x0 + 3, by)] = Item.SPROUT
        L.coin(x0 + 2, by + 1); L.coin(x0 + 4, by + 1)
    }
    private fun patFlatEnemy(len: Int, k: Int) {
        val x0 = x; flat(len)
        for (i in 0 until k) { val cx = x0 + 3 + i * (len - 4) / max(1, k); L.spawns.add(Spawn(E.BUMBLEEN, cx + 0.5f, s.toFloat(), a = 1f)) }
        coinRow(x0 + 1, x0 + 3, s + 2)
    }
    private fun patPyramidFixed(m: Int) {
        val x0 = x; flat(2 * m + 3)
        for (i in 0 until m) for (yy in s until s + i + 1) { L.set(x0 + 1 + i, yy, T.STONE); L.set(x0 + 1 + 2 * m - i, yy, T.STONE) }
        for (yy in s until s + m) L.set(x0 + 1 + m, yy, T.STONE)
        L.coin(x0 + 1 + m, s + m + 1)
    }
    private fun patPillarsFixed(count: Int, maxG: Int) {
        repeat(count) { i -> gap(1 + (i % maxG).coerceAtMost(maxG - 1)); s = clampS(s + intArrayOf(1, -1, 2, -1)[i % 4]); val x0 = x; flat(3); L.coin(x0 + 1, s + 2) }
        gap(2); flat(3)
    }
    private fun patTwirlGap(g: Int) {
        coinArc(x - 1, x + g, s + 2, 3)
        gap(g); s = clampS(s - 1); flat(5)
    }
    private fun patGauntletFixed(k: Int) {
        val x0 = x; flat(12)
        for (i in 0 until k) L.spawns.add(Spawn(E.BUMBLEEN, x0 + 3.5f + i * 3, s.toFloat(), a = 1f))
        for (i in 0 until 4) L.set(x0 + 4 + i, s + 3, T.BRICK)
        coinRow(x0 + 4, x0 + 7, s + 4)
    }

    /**
     * The secret coin room behind the purple portal. Ten hand-made layouts, rotated so neighbouring levels never
     * repeat, each with its own coin picture, landmark and gem spot. It uses its own random stream, so the main
     * level (and its validation) is exactly what it was before.
     * Room frame: 30 wide, floor at y = 3, stone ceiling at y = 13, portals stand on the floor at lx 3 and lx 27.
     */
    private fun buildBonusRoom() {
        val x0 = x
        L.bonusX0 = x0; L.bonusX1 = x0 + LevelGenerator.BONUS_W
        val br = com.ngstudio.lanternleap.core.Pcg32.forLevel(n, 777_777L)
        val f = 3
        val heights = IntArray(LevelGenerator.BONUS_W) { f }
        val design = (n * 7 + n / 10) % BONUS_DESIGNS
        L.bonusDesign = design
        fun at(lx: Int) = x0 + lx
        fun coin(lx: Int, y: Int) { val cx = at(lx); if (lx in 1..28 && y in 1 until 13 && L.t(cx, y) == T.EMPTY) L.coin(cx, y) }
        fun tile(lx: Int, y: Int, t: Int) { if (lx in 1..28 && y in 1 until 13) L.set(at(lx), y, t) }
        fun gem(lx: Float, y: Float) = L.spawns.add(Spawn(E.GEM, x0 + lx, y, a = 1f))
        fun bitmap(rows: List<String>, lx0: Int, yTop: Int) { for ((i, row) in rows.withIndex()) for ((j, c) in row.withIndex()) if (c == '#') coin(lx0 + j, yTop - i) }
        // terrain heights first (portal zones lx 1..5 and 24..28 stay on the floor)
        when (design) {
            1 -> for (lx in 7..22) heights[lx] = when (lx) { 7, 8, 21, 22 -> 4; 9, 10, 19, 20 -> 5; 11, 12, 17, 18 -> 6; else -> 7 }   // pyramid
            7 -> for (lx in 6..23) heights[lx] = (f + Math.round(2.2 * kotlin.math.sin((lx - 6) / 17.0 * Math.PI * 3.0)).toInt()).coerceIn(1, 6)   // rolling hills
            9 -> for (lx in intArrayOf(9, 10, 19, 20)) heights[lx] = 6                                                                          // twin pillars
        }
        for (lx in 0 until LevelGenerator.BONUS_W) {
            col(at(lx), heights[lx])
            for (yy in 13 until L.h) L.set(at(lx), yy, T.STONE)
        }
        for (yy in f until 13) { L.set(x0, yy, T.STONE); L.set(x0 + LevelGenerator.BONUS_W - 1, yy, T.STONE) }
        val heart = listOf(".##.##.", "#######", "#######", ".#####.", "..###..", "...#...")
        val star = listOf("...#...", "..###..", "#######", ".#####.", ".##.##.", ".#...#.")
        val diamond = listOf("...#...", "..###..", ".#####.", "#######", ".#####.", "..###..", "...#...")
        when (design) {
            0 -> { // Lantern Vault: the classic checker block, a coin beam and the gem on a pedestal
                for (lx in 4 until 24) for (yy in f + 1..f + 3) if ((lx + yy) % 2 == 0) coin(lx, yy)
                for (lx in 8 until 20) coin(lx, f + 6)
                tile(22, f, T.STONE); tile(22, f + 1, T.STONE); tile(23, f, T.STONE); tile(23, f + 1, T.STONE)
                gem(23f, f + 3.2f)
            }
            1 -> { // Coin Pyramid: steps you climb, a coin on every step and a rainbow arch over the top
                for (lx in 6..23) coin(lx, heights[lx])
                coinArc(at(6), at(23), 9, 3)
                gem(15f, 9.2f)
            }
            2 -> { // Cloud Ladder: one-way clouds zig-zag up, a coin row on each
                for ((l0, l1, yy) in listOf(Triple(6, 9, 5), Triple(11, 14, 8), Triple(16, 19, 5), Triple(20, 23, 8))) {
                    for (lx in l0..l1) { tile(lx, yy, T.ONEWAY); coin(lx, yy + 1) }
                    if (yy == 8) for (lx in l0 + 1 until l1) coin(lx, yy + 3)
                }
                for (lx in 6..23 step 2) coin(lx, f)
                gem(12.5f, 10.4f)
            }
            3 -> { // Spring Fountain: two springs shoot you up coin columns to a high stone shelf
                for (sx in intArrayOf(8, 21)) { L.spawns.add(Spawn(E.SPRING, at(sx) + 0.5f, f.toFloat())); for (yy in 6..12) coin(sx, yy) }
                for (lx in 12..17) { tile(lx, 8, T.ONEWAY); coin(lx, 9) }
                // cloud steps too, so the shelf never depends on landing a spring arc
                for (lx in intArrayOf(10, 11, 18, 19)) tile(lx, 5, T.ONEWAY)
                for (lx in 12..17) coin(lx, f)
                gem(15f, 9.4f)
            }
            4, 5, 6 -> { // Coin Art: a cloud balcony with a big coin picture above it (heart / star / diamond)
                for (lx in 7..22) tile(lx, 5, T.ONEWAY)
                val pic = when (design) { 4 -> heart; 5 -> star; else -> diamond }
                bitmap(pic, 11, 11)   // top row at y 11: the highest a jump from the balcony reaches
                for (lx in 6..23 step 2) coin(lx, f)
                for (lx in intArrayOf(8, 9, 20, 21)) coin(lx, 6)
                if (design == 4) gem(14.5f, 9.3f) else gem(21.5f, 7.4f)
            }
            7 -> { // Rolling Hills: the floor waves, coins ride the waves and the gem sits on the highest hill
                var top = 6
                for (lx in 6..23) { coin(lx, heights[lx] + 1); if (heights[lx] >= heights[top]) top = lx; if (heights[lx] <= f - 1) coin(lx, heights[lx]) }
                coinArc(at(5), at(24), 7, 3)
                gem(top + 0.5f, heights[top] + 2.4f)
            }
            8 -> { // Lantern Lift: a platform rises to a treasure shelf piled with coins
                L.spawns.add(Spawn(E.MOVER, at(10) + 0.5f, f.toFloat(), a = 0f, b = 6f, c = 1.6f, d = 3f))
                for (yy in 5..10) coin(10, yy)
                for (lx in 14..23) tile(lx, 8, T.ONEWAY)
                for (lx in 15..22) { coin(lx, 9); if (lx % 2 == 1) coin(lx, 10) }
                for (lx in 14..23 step 2) coin(lx, f)
                gem(22.5f, 10.4f)
            }
            else -> { // Twin Pillars: two stone towers with coin bridges arcing between them
                coinArc(at(10), at(19), 7, 4)
                coinArc(at(3), at(9), 7, 3); coinArc(at(20), at(26), 7, 3)
                for (lx in intArrayOf(9, 10, 19, 20)) coin(lx, 7)
                for (lx in 11..18) coin(lx, f)
                gem(14.5f, 9.6f)
            }
        }
        // a sprinkle of extra coins so even the same design differs a little between realms
        repeat(br.range(2, 4)) { val lx = br.range(6, 23); val yy = heights[lx] + br.range(1, 2); coin(lx, yy) }
        x = x0 + LevelGenerator.BONUS_W
    }

    private fun applyMaterials() {
        val ice = L.modifiers and Mod.ICE_FLOORS != 0 && n >= 30
        if (ice) {
            var cx = 12
            while (cx < L.mainEndX - 12) {
                val sy = surf[cx]
                if (sy > 0 && r.chance(0.08f)) {
                    val len = r.range(4, 8)
                    for (i in 0 until len) { val c = cx + i; if (surf.getOrElse(c) { -1 } == sy && L.t(c, sy - 1) == T.GROUND) L.set(c, sy - 1, T.ICE) }
                    cx += len + 6
                } else cx++
            }
        }
    }

    // ------------------------------------------------------------------ after validation
    fun finalizeWith(res: LevelValidator.Result) {
        val reach = res.reachable
        val stand = res.standable
        val mainEnd = L.mainEndX
        // remove unreachable coins (outside the bonus room which is reached by portal)
        for (y in 0 until L.h) for (cx in 0 until mainEnd) {
            val k = L.idx(cx, y)
            if (L.coins[k] && !reach[k]) L.coins[k] = false
        }
        // coin target: add rows above reachable flat ground
        var have = 0; for (cx in 0 until mainEnd) for (y in 0 until L.h) if (L.coins[L.idx(cx, y)]) have++
        var guard = 0
        while (have < p.coinsTarget && guard++ < 200) {
            val cx = r.range(10, mainEnd - 20)
            val sy = surf[cx]
            if (sy <= 0 || !stand[L.idx(cx, sy)]) continue
            val len = r.range(3, 5)
            var ok = true
            for (i in 0 until len) { val c = cx + i; if (surf.getOrElse(c) { -1 } != sy || L.t(c, sy + 1) != T.EMPTY || L.coins[L.idx(c, sy + 1)]) ok = false }
            if (!ok) continue
            for (i in 0 until len) { L.coin(cx + i, sy + 1); have++ }
        }
        // crate contents
        var items = 0
        for ((i, cell) in crateCells.withIndex()) {
            if (L.crateItem.containsKey(cell)) { items++; continue }
            val item = when {
                items >= p.crates -> Item.COINS
                // the first crate always holds a Sprout: the blaster comes with that power-up, so every stage must offer one
                i == 0 -> Item.SPROUT
                has(LC.UNLOCK_SPARK) && r.chance(0.28f) -> Item.SPARK
                has(LC.UNLOCK_LEAF) && r.chance(0.18f) -> Item.LEAF
                r.chance(0.08f) -> Item.COMET
                d > 0.3f && r.chance(0.12f) -> Item.HEART
                r.chance(0.35f) -> Item.SPROUT
                else -> Item.COINS
            }
            if (item != Item.COINS) items++
            L.crateItem[cell] = item
        }
        // checkpoints on reachable flat ground
        val cps = if (boss) 0 else p.checkpoints
        for (i in 1..cps) {
            val target = (mainEnd * i / (cps + 1f)).toInt()
            var best = -1
            for (off in 0 until 30) for (sg in intArrayOf(1, -1)) {
                val cx = target + off * sg
                if (best >= 0 || cx < 12 || cx > mainEnd - 20) continue
                val sy = surf[cx]
                if (sy > 0 && stand[L.idx(cx, sy)] && surf.getOrElse(cx - 1) { -1 } == sy && surf.getOrElse(cx + 1) { -1 } == sy && L.t(cx, sy) == T.EMPTY) best = cx
            }
            if (best >= 0) L.spawns.add(Spawn(E.CHECKPOINT, best + 0.5f, surf[best].toFloat()))
        }
        if (boss) return
        // star gems: two in the main level at the highest reachable air spots of each half, one in the bonus room
        fun gemIn(a: Int, b: Int, idx: Int) {
            val cands = ArrayList<Int>()
            var bestH = 0
            for (cx in max(10, a) until min(b, mainEnd - 12)) {
                val ground = max(0, surf[cx])
                for (y in L.h - 2 downTo 1) {
                    val k = L.idx(cx, y)
                    if (!reach[k] || L.t(cx, y) != T.EMPTY || L.coins[k]) continue
                    val hgt = y - ground
                    if (hgt >= 2) { if (hgt > bestH) { bestH = hgt; cands.clear() }; if (hgt >= bestH - 1) cands.add(k) }
                    break
                }
            }
            if (cands.isEmpty()) return
            val k = cands[r.nextInt(cands.size)]
            L.spawns.add(Spawn(E.GEM, k % L.w + 0.5f, k / L.w + 0.35f, a = idx.toFloat()))
        }
        gemIn((mainEnd * 0.12f).toInt(), (mainEnd * 0.5f).toInt(), 0)
        gemIn((mainEnd * 0.55f).toInt(), (mainEnd * 0.92f).toInt(), 2)
        // portal to the bonus room, on a reachable standable cell away from the start
        val portalCands = ArrayList<Int>()
        for (cx in (mainEnd * 0.3f).toInt() until (mainEnd * 0.75f).toInt()) {
            for (y in 1 until L.h - 2) {
                val k = L.idx(cx, y)
                if (stand[k] && L.t(cx, y) == T.EMPTY && L.t(cx, y + 1) == T.EMPTY && !L.coins[k]) portalCands.add(k)
            }
        }
        if (portalCands.isNotEmpty()) {
            // prefer elevated spots
            portalCands.sortByDescending { (it / L.w) - max(0, surf[it % L.w]) }
            val k = portalCands[r.nextInt(min(6, portalCands.size))]
            val px = k % L.w + 0.5f; val py = (k / L.w).toFloat()
            L.spawns.add(Spawn(E.PORTAL, px, py, a = L.bonusX0 + 3.5f, b = 3f))
            L.spawns.add(Spawn(E.PORTAL, L.bonusX0 + LevelGenerator.BONUS_W - 2.5f, 3f, a = px + 1.2f, b = py))
        }
        // decor
        for (cx in 1 until mainEnd - 1) {
            val sy = surf[cx]
            if (sy <= 0 || L.t(cx, sy) != T.EMPTY || L.t(cx, sy - 1) != T.GROUND) continue
            val roll = r.nextFloat()
            val kind = when {
                roll < 0.05f -> Decor.TREE
                roll < 0.13f -> Decor.BUSH
                roll < 0.28f -> Decor.GRASS
                roll < 0.36f -> Decor.FLOWER
                roll < 0.40f -> Decor.ROCK
                roll < 0.44f -> Decor.SPECIAL
                else -> -1
            }
            if (kind >= 0) L.decor.add(Spawn(kind, cx + 0.5f + r.range(-0.3f, 0.3f), sy.toFloat(), a = r.range(0.8f, 1.2f), b = r.nextInt(4).toFloat()))
            if (r.chance(0.035f)) L.decor.add(Spawn(Decor.FG_LEAVES, cx + 0.5f, sy.toFloat(), a = r.range(0.9f, 1.3f), b = r.nextInt(3).toFloat()))
        }
    }

    companion object {
        val HAND_LENGTH = intArrayOf(200, 210, 220, 230, 240, 250, 260, 270, 285, 300)
    }
}
