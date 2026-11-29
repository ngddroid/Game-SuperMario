package com.ngstudio.lanternleap.game

import com.ngstudio.lanternleap.level.E
import com.ngstudio.lanternleap.level.Item
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** Base for everything that moves. (x, y) = bottom-centre. */
abstract class Ent(var x: Float, var y: Float) {
    /** Stable id for renderers that keep one node per entity (the 3D view). */
    val uid = NEXT_UID.incrementAndGet()
    var prevX = x; var prevY = y
    var w = 0.8f; var h = 0.8f
    var vx = 0f; var vy = 0f
    var dead = false
    var t = 0f
    var facing = -1
    fun savePrev() { prevX = x; prevY = y }
    fun left() = x - w / 2
    fun right() = x + w / 2
    fun top() = y + h
    fun cx() = x
    fun cy() = y + h / 2
    fun overlaps(ox: Float, oy: Float, ow: Float, oh: Float) = x - w / 2 < ox + ow / 2 && x + w / 2 > ox - ow / 2 && y < oy + oh && y + h > oy
    fun overlaps(o: Ent) = overlaps(o.x, o.y, o.w, o.h)
    open fun update(wd: GameWorld, dt: Float) { t += dt }
    companion object { private val NEXT_UID = java.util.concurrent.atomic.AtomicInteger(0) }
}

class Enemy(val type: Int, x: Float, y: Float, val speedMul: Float) : Ent(x, y) {
    val homeX = x; val homeY = y
    var hp = if (type == E.GOLEM) 2 else 1
    var state = 0          // generic state machine slot
    var timer = 0f
    var squashed = 0f      // >0 = flattened death animation
    var hurtFlash = 0f
    var grounded = false
    var flying = type == E.FLITBAT || type == E.WISP || type == E.GLOOMLING
    var interval = 2.4f
    /** Zapper states: trapped in a bubble (floats up, then pops) / frozen into an ice block you can bounce on. */
    var bubbled = 0f
    var frozen = 0f
    /** Blaster hits left (set from the stage by GameWorld.toughness); stomps ignore it. */
    var shotHp = 1f
    var maxShotHp = 1f
    val disabled get() = bubbled > 0f || frozen > 0f
    val stompable: Boolean get() = when (type) {
        E.SPIKESHELL, E.WISP -> false
        E.GLOOMLING -> solidPhase
        E.BOMBER -> state == 0
        else -> true
    }
    val solidPhase get() = type != E.GLOOMLING || (t % 3.2f) < 2.0f
    val spiky get() = type == E.SPIKESHELL

    init {
        when (type) {
            E.BUMBLEEN -> { w = 0.72f; h = 0.6f }
            E.SPIKESHELL -> { w = 0.75f; h = 0.7f }
            E.HOPPER -> { w = 0.7f; h = 0.66f }
            E.FLITBAT -> { w = 0.7f; h = 0.5f }
            E.TURRET -> { w = 0.62f; h = 0.75f; facing = -1 }
            E.GOLEM -> { w = 0.85f; h = 0.86f }
            E.WISP -> { w = 0.55f; h = 0.6f }
            E.PENGO -> { w = 0.62f; h = 0.72f }
            E.BOMBER -> { w = 0.64f; h = 0.66f }
            E.GLOOMLING -> { w = 0.62f; h = 0.55f }
        }
        timer = (abs(x * 13.7f) % 2f)
    }

    override fun update(wd: GameWorld, dt: Float) {
        super.update(wd, dt)
        if (hurtFlash > 0f) hurtFlash -= dt
        if (squashed > 0f) { squashed -= dt; if (squashed <= 0f) dead = true; return }
        if (bubbled > 0f) {
            bubbled -= dt; y += 1.25f * dt; x += sin(t * 3f) * 0.35f * dt
            if (bubbled <= 0f || wd.solidAt(x, y + h + 0.1f)) { bubbled = 0f; wd.killEnemy(this, GameWorld.HOW_ZAP) }
            return
        }
        if (frozen > 0f) {
            frozen -= dt; vx = 0f
            if (!flying) gravityMove(wd, dt)
            return
        }
        val p = wd.player
        val dx = p.sim.x - x
        when (type) {
            E.BUMBLEEN, E.SPIKESHELL, E.GOLEM, E.BOMBER -> {
                if (type == E.BOMBER && state == 1) { // armed bomb
                    timer -= dt; vx = 0f
                    if (timer <= 0f) { wd.explode(x, y + 0.3f, 1.8f); dead = true }
                    gravityMove(wd, dt); return
                }
                val spd = when (type) { E.SPIKESHELL -> 1.1f; E.GOLEM -> 0.9f; E.BOMBER -> 1.5f; else -> 1.6f } * speedMul
                walk(wd, dt, spd, turnAtLedge = true)
            }
            E.PENGO -> {
                if (state == 0) {
                    walk(wd, dt, 1.8f * speedMul, turnAtLedge = true)
                    if (abs(dx) < 7f && abs(p.sim.y - y) < 1f && grounded) { state = 1; timer = 1.3f; facing = if (dx > 0) 1 else -1 }
                } else {
                    timer -= dt
                    walk(wd, dt, 6.5f, turnAtLedge = true)
                    if (timer <= 0f) state = 0
                }
            }
            E.HOPPER -> {
                timer -= dt
                if (grounded) { vx = 0f; if (timer <= 0f && abs(dx) < 12f) { facing = if (dx > 0) 1 else -1; vy = 9.5f; vx = facing * 2.6f * speedMul; timer = 1.6f / speedMul; grounded = false } }
                gravityMove(wd, dt)
            }
            E.FLITBAT -> {
                val nx = homeX + sin(t * 0.8f * speedMul) * 2.5f
                facing = if (nx < x) -1 else 1
                x = nx; y = homeY + sin(t * 2.3f) * 0.6f
            }
            E.WISP -> {
                if (abs(dx) < 9f && abs(p.sim.y - y) < 6f) {
                    val dy = p.sim.y + 0.4f - y; val d = sqrt(dx * dx + dy * dy).coerceAtLeast(0.1f)
                    x += dx / d * 1.5f * speedMul * dt; y += dy / d * 1.5f * speedMul * dt; facing = if (dx > 0) 1 else -1
                } else { y = homeY + sin(t * 2f) * 0.3f }
            }
            E.GLOOMLING -> {
                x = homeX + sin(t * 0.6f) * 1.8f; y = homeY + sin(t * 1.7f) * 0.35f
                facing = if (dx > 0) 1 else -1
            }
            E.TURRET -> {
                facing = if (dx > 0) 1 else -1
                timer -= dt
                if (timer <= 0f && abs(dx) < 13f && abs(p.sim.y - y) < 6f) {
                    timer = interval
                    state = 1
                    wd.spawnProjectile(Projectile(Projectile.SEED, x + facing * 0.45f, y + 0.4f, facing * 6.5f, 0f))
                    Sound.play(Snd.ENEMY_SHOOT, 1f, 0.6f, pan(wd))
                }
                if (timer < 1.8f) state = 0
            }
        }
    }

    private fun pan(wd: GameWorld) = ((x - wd.camX) / (wd.viewW * 0.5f)).coerceIn(-1f, 1f)

    private fun walk(wd: GameWorld, dt: Float, spd: Float, turnAtLedge: Boolean) {
        vx = facing * spd
        if (grounded && turnAtLedge) {
            val aheadX = x + facing * (w / 2 + 0.1f)
            val below = wd.solidOrOneWay(kotlin.math.floor(aheadX).toInt(), kotlin.math.floor(y - 0.1f).toInt())
            if (!below) { facing = -facing; vx = facing * spd }
        }
        gravityMove(wd, dt)
    }

    fun gravityMove(wd: GameWorld, dt: Float) {
        vy -= 40f * dt; if (vy < -18f) vy = -18f
        if (wd.moveBodyX(this, vx * dt)) { facing = -facing }
        grounded = wd.moveBodyY(this, vy * dt)
        if (grounded) vy = 0f
        if (y < -2f) dead = true
    }
}

class Boss(val kind: Int, x: Float, y: Float, val maxHp: Int, val d: Float) : Ent(x, y) {
    var hp = maxHp
    var state = 0          // 0 idle, 1 walk, 2 windup, 3 leap, 4 shoot, 5 charge, 9 dying
    var timer = 1.5f
    var invuln = 0f
    var attackAnim = 0f
    var grounded = false
    var started = false
    var dying = 0f
    init { w = 2.0f; h = 1.9f; facing = -1 }

    override fun update(wd: GameWorld, dt: Float) {
        super.update(wd, dt)
        if (invuln > 0f) invuln -= dt
        if (attackAnim > 0f) attackAnim -= dt
        if (state == 9) { dying += dt; vx = 0f; if (dying > 1.6f) dead = true; return }
        val p = wd.player
        if (!started) { if (p.sim.x > x - 13f) { started = true; wd.onBossStart(this) }; gravity(wd, dt); return }
        val dx = p.sim.x - x
        val rage = 1f + (1f - hp / maxHp.toFloat()) * 0.6f + d * 0.4f
        timer -= dt * rage
        when (state) {
            0, 1 -> {
                facing = if (dx > 0) 1 else -1
                vx = facing * 1.6f * rage
                if (timer <= 0f) {
                    state = when ((t * 7).toInt() % 3) { 0 -> 2; 1 -> 4; else -> 5 }
                    timer = 0.7f; vx = 0f
                }
            }
            2 -> { vx = 0f; if (timer <= 0f) { state = 3; vy = 15f; vx = (dx / 1.2f).coerceIn(-7f, 7f); grounded = false; attackAnim = 1f } }
            3 -> { if (grounded) { wd.bossSlam(this); state = 1; timer = 2.2f } }
            4 -> {
                vx = 0f
                if (timer <= 0f) {
                    attackAnim = 0.6f
                    val n = 3 + (d * 2).toInt()
                    for (i in 0 until n) {
                        val a = 0.5f + i * 0.35f
                        wd.spawnProjectile(Projectile(Projectile.BOSS_SHOT, x + facing * 0.8f, y + 1.4f, facing * cos(a) * 7.5f, sin(a) * 9f).also { it.gravity = 18f; it.kind = kind })
                    }
                    Sound.play(Snd.ENEMY_SHOOT, 0.8f)
                    state = 1; timer = 2.4f
                }
            }
            5 -> { // charge
                if (timer > 0f) vx = 0f else { attackAnim = 0.3f; vx = facing * 8f * rage.coerceAtMost(1.4f); if (abs(vx) > 0f && wd.bossHitWall) { wd.shake(0.35f); state = 1; timer = 2f } }
                if (timer < -1.4f) { state = 1; timer = 2f }
            }
        }
        gravity(wd, dt)
    }

    private fun gravity(wd: GameWorld, dt: Float) {
        vy -= 35f * dt; if (vy < -20f) vy = -20f
        wd.bossHitWall = wd.moveBodyX(this, vx * dt)
        grounded = wd.moveBodyY(this, vy * dt)
        if (grounded) vy = 0f
        x = x.coerceIn(wd.arenaX0 + w / 2, wd.arenaX1 - w / 2)
    }
}

class Pickup(val item: Int, x: Float, y: Float, val fromCrate: Boolean) : Ent(x, y) {
    var rise = if (fromCrate) 0.5f else 0f
    val baseY = y
    init { w = 0.7f; h = 0.7f }
    override fun update(wd: GameWorld, dt: Float) {
        super.update(wd, dt)
        if (rise > 0f) { rise -= dt; y = baseY + (0.5f - rise.coerceAtLeast(0f)) * 2f } else y = baseY + 1f + sin(t * 3f) * 0.08f
        if (t > 30f && item == Item.HEART) dead = true
    }
}

class Projectile(val type: Int, x: Float, y: Float, vx0: Float, vy0: Float) : Ent(x, y) {
    var gravity = 0f
    var bounces = 0
    var kind = 0
    var life = 4f
    var life0 = 4f
    /** Blaster damage per hit. */
    var dmg = 1f
    /** Disc: last foe it passed through (it pierces, but hits each foe once per pass). */
    var hitUid = -1
    /** Nova: every foe it already hit. */
    var hits: HashSet<Int>? = null
    var returning = false
    init {
        vx = vx0; vy = vy0; w = 0.36f; h = 0.36f
        when (type) {
            BOSS_SHOT -> { w = 0.5f; h = 0.5f }
            W_BUBBLE -> { w = 0.62f; h = 0.62f }
            W_DISC -> { w = 0.6f; h = 0.36f }
            W_NOVA -> { w = 0.8f; h = 0.8f }
            W_PELLET, W_RAPID -> { w = 0.3f; h = 0.3f }
            W_POP, W_TWIN, W_FROST, W_THUNDER -> { w = 0.5f; h = 0.3f }
        }
    }
    val isWeapon get() = type in W_FIRST..W_LAST
    override fun update(wd: GameWorld, dt: Float) {
        super.update(wd, dt)
        life -= dt; if (life <= 0f) dead = true
        vy -= gravity * dt
        if (isWeapon) { weaponMove(wd, dt); return }
        if (type == ACORN) {
            if (wd.moveBodyX(this, vx * dt)) { dead = true; wd.particles.sparkle(x, y + 0.2f, 0xFFFFD23A.toInt(), 6) }
            if (wd.moveBodyY(this, vy * dt)) { if (vy < 0f) { vy = 7.5f; bounces++; if (bounces > 3) dead = true } else vy = 0f }
        } else {
            x += vx * dt; y += vy * dt
            if (wd.solidAt(x, y + h / 2)) { dead = true; wd.particles.poof(x, y, 0xFFFFFFFF.toInt(), 4) }
        }
        if (y < -2f || x < wd.camX - wd.viewW || x > wd.camX + wd.viewW) dead = true
    }
    private fun weaponMove(wd: GameWorld, dt: Float) {
        when (type) {
            W_DISC -> {
                // boomerang disc: slows, turns, then homes back to Rufi; passes through walls
                val p = wd.player.sim
                val age = life0 - life
                if (!returning && age > life0 * 0.42f) returning = true
                if (returning) {
                    val dx = p.x - x; val dy = p.y + 0.6f - y; val d = sqrt(dx * dx + dy * dy).coerceAtLeast(0.05f)
                    vx += (dx / d * 13f - vx) * dt * 6f; vy += (dy / d * 13f - vy) * dt * 6f
                    if (d < 0.6f) dead = true
                } else { vx *= 1f - dt * 1.6f; vy *= 1f - dt * 2f }
                x += vx * dt; y += vy * dt
                return
            }
            W_ROCKET -> {
                // seeker rocket: a short straight launch, then it steers to the nearest foe
                val tgt = wd.nearestFoe(x, y, 9f)
                if (tgt != null && life0 - life > 0.12f) {
                    val dx = tgt.first - x; val dy = tgt.second - y; val d = sqrt(dx * dx + dy * dy).coerceAtLeast(0.05f)
                    vx += (dx / d * 10f - vx) * dt * 5.5f; vy += (dy / d * 10f - vy) * dt * 5.5f
                }
                x += vx * dt; y += vy * dt
                if (wd.solidAt(x, y + h / 2)) { dead = true; wd.particles.poof(x, y + h / 2, 0xFFFFE0B0.toInt(), 5) }
                return
            }
            W_BUBBLE -> { vy = sin(t * 4f) * 0.6f; vx *= 1f - dt * 0.5f }
        }
        x += vx * dt; y += vy * dt
        if (wd.solidAt(x, y + h / 2)) {
            dead = true
            wd.particles.sparkle(x, y + h / 2, if (type == W_FROST) 0xFFBFEFFF.toInt() else 0xFFFFE89A.toInt(), 5, 3f)
            wd.particles.glowPuff(x, y + h / 2, 0xFFFFF0C0.toInt(), 0.45f, 0.12f)
        }
        if (y < -2f) dead = true
    }

    companion object {
        const val ACORN = 0; const val SEED = 1; const val BOSS_SHOT = 2; const val DRAGON = 3
        // player blasters (data/Weapons.kt): type = 10 + weapon kind
        const val W_POP = 10; const val W_TWIN = 11; const val W_PELLET = 12; const val W_RAPID = 13; const val W_BUBBLE = 14
        const val W_FROST = 15; const val W_DISC = 16; const val W_ROCKET = 17; const val W_THUNDER = 18; const val W_NOVA = 19
        const val W_FIRST = W_POP; const val W_LAST = W_NOVA
    }
}

class Mover(val x0: Float, val y0: Float, val dx: Float, val dy: Float, val speed: Float, val width: Float) : Ent(x0, y0) {
    private val dist = sqrt(dx * dx + dy * dy).coerceAtLeast(0.01f)
    var lastDx = 0f; var lastDy = 0f
    init { w = width; h = 0.4f }
    override fun update(wd: GameWorld, dt: Float) {
        super.update(wd, dt)
        val period = 2f * dist / speed
        val ph = (t % period) / period
        val f = 0.5f - 0.5f * cos(ph * Math.PI.toFloat() * 2f)
        val nx = x0 + dx * f; val ny = y0 + dy * f
        lastDx = nx - x; lastDy = ny - y
        x = nx; y = ny
    }
    /** Top surface y (feet stand at y). */
    val topY get() = y
}

class Spring(x: Float, y: Float) : Ent(x, y) { var squish = 0f; init { w = 0.8f; h = 0.45f } }
class Geyser(x: Float, y: Float) : Ent(x, y) { var pulse = 0f; init { w = 0.8f; h = 1.4f } }
class Saw(val x0: Float, val y0: Float, val dx: Float, val dy: Float, val speed: Float) : Ent(x0, y0) {
    private val dist = sqrt(dx * dx + dy * dy).coerceAtLeast(0.01f)
    init { w = 0.75f; h = 0.75f }
    override fun update(wd: GameWorld, dt: Float) {
        super.update(wd, dt)
        val period = 2f * dist / speed
        val f = 0.5f - 0.5f * cos(((t % period) / period) * Math.PI.toFloat() * 2f)
        x = x0 + dx * f; y = y0 + dy * f - h / 2
    }
}
class FallingRock(x: Float, val ceilY: Float) : Ent(x, ceilY - 0.85f) {
    var state = 0 // 0 hanging, 1 shaking, 2 falling
    var timer = 0f
    init { w = 0.42f; h = 0.8f }
    override fun update(wd: GameWorld, dt: Float) {
        super.update(wd, dt)
        when (state) {
            0 -> if (abs(wd.player.sim.x - x) < 1.4f && wd.player.sim.y < y) { state = 1; timer = 0.45f; Sound.play(Snd.ROCK_FALL, 1.2f, 0.4f) }
            1 -> { timer -= dt; if (timer <= 0f) state = 2 }
            2 -> { vy -= 30f * dt; y += vy * dt; if (wd.solidAt(x, y)) { dead = true; wd.particles.debris(x, y + 0.2f, 0xFF8C7A9E.toInt(), 6); wd.shake(0.12f) } ; if (y < -2) dead = true }
        }
    }
}
class Checkpoint(x: Float, y: Float) : Ent(x, y) { var lit = false; var litT = 0f; init { w = 0.8f; h = 1.6f } }
class Gem(val index: Int, x: Float, y: Float) : Ent(x, y) { init { w = 0.6f; h = 0.6f } }
class Portal(x: Float, y: Float, val tx: Float, val ty: Float) : Ent(x, y) { var cooldown = 0f; var locked = false; init { w = 0.8f; h = 1.2f } }
class Sign(x: Float, y: Float, val hint: Int) : Ent(x, y)
class FlyCoin(x: Float, y: Float) : Ent(x, y) { var speed = 2f }

/** Companion pet that follows Rufi. */
class Pet(val kind: Int) : Ent(0f, 0f) {
    var cool = 4f
    override fun update(wd: GameWorld, dt: Float) {
        super.update(wd, dt)
        val p = wd.player.sim
        val tx = p.x - p.facing * 1.1f; val ty = p.y + 1.4f + sin(t * 3f) * 0.2f
        x += (tx - x) * (1f - kotlin.math.exp(-5f * dt)); y += (ty - y) * (1f - kotlin.math.exp(-5f * dt))
        facing = if (p.x > x) 1 else -1
        if (kind == PET_DRAGON) {
            cool -= dt
            if (cool <= 0f) {
                val target = wd.enemies.filter { !it.dead && it.squashed <= 0f && abs(it.x - x) < 7f && abs(it.y - y) < 4f }.minByOrNull { abs(it.x - x) }
                if (target != null) {
                    val dx = target.x - x; val dy = target.cy() - y; val d = sqrt(dx * dx + dy * dy).coerceAtLeast(0.1f)
                    wd.spawnProjectile(Projectile(Projectile.DRAGON, x, y, dx / d * 9f, dy / d * 9f))
                    cool = 10f
                } else cool = 1f
            }
        }
    }
    companion object { const val PET_NONE = 0; const val PET_FIREFLY = 1; const val PET_BOT = 2; const val PET_OWL = 3; const val PET_DRAGON = 4 }
}

