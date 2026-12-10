package com.ngstudio.lanternleap.game

import com.ngstudio.lanternleap.core.MathX
import com.ngstudio.lanternleap.level.E
import com.ngstudio.lanternleap.level.Item
import com.ngstudio.lanternleap.level.Level
import com.ngstudio.lanternleap.level.Liquid
import com.ngstudio.lanternleap.level.Mod
import com.ngstudio.lanternleap.level.T
import com.ngstudio.lanternleap.physics.CollisionMap
import com.ngstudio.lanternleap.physics.In
import com.ngstudio.lanternleap.physics.Phys
import com.ngstudio.lanternleap.physics.PlayerSim
import com.ngstudio.lanternleap.data.Weapons
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

object Mode { const val CAMPAIGN = 0; const val DAILY = 1; const val ENDLESS = 2; const val HARDCORE = 3 }

class RunConfig(
    val level: Int,
    val mode: Int = Mode.CAMPAIGN,
    val fur: String = "amber",
    val hat: String? = "goggles",
    val bodyAcc: String? = "satchel",
    val scarfColor: Int = 0x22B5A8,
    val patch: Boolean = false,
    val eyeGlow: Boolean = false,
    val trail: Int = 0,
    val pet: Int = Pet.PET_NONE,
    val maxHearts: Int = 3,
    val magnetRange: Float = 0f,
    val cometDuration: Float = 8f,
    val coinValue: Int = 1,
    val startBig: Boolean = false,
    val boosterMagnet: Boolean = false,
    val boosterHeart: Boolean = false,
    val boosterDouble: Boolean = false,
    val assist: Boolean = false,
    val reduceMotion: Boolean = false,
    val endlessStage: Int = 0,
    val carryScore: Int = 0,
    val carryHearts: Int = -1,
    val weapon: Int = Weapons.POP,
    val weaponLevel: Int = 1,
)

class RunResult(
    val level: Int, val completed: Boolean, val coins: Int, val totalCoins: Int, val gemsMask: Int, val stars: Int,
    val score: Int, val timeUsed: Float, val deaths: Int, val enemies: Int, val heartsLeft: Int, val mode: Int,
    val zaps: Int = 0,
)

class HudState(
    val hearts: Int, val maxHearts: Int, val coins: Int, val gems: Int, val time: Int, val score: Int, val combo: Int,
    val power: Int, val comet: Float, val bossHp: Int, val bossMax: Int, val bossName: String?, val timeWarn: Boolean,
    val progress: Float = 0f,
    val glow: Float = Weapons.GLOW_MAX, val weapon: Int = 0, val noGlow: Boolean = false,
    /** Rufi only carries the blaster while powered up (Sprout or Spark); small Rufi has no FIRE. */
    val armed: Boolean = true,
)

interface GameListener {
    fun onHud(h: HudState)
    fun onComplete(r: RunResult)
    fun onDeath(deaths: Int, gameOver: Boolean)
    fun onEvent(e: Int) {}
}

class GameWorld(val level: Level, val cfg: RunConfig, val listener: GameListener) : CollisionMap {
    val w = level.w
    val h = level.h
    val tiles = level.tiles.copyOf()
    val coins = level.coins.copyOf()
    val totalCoins = coins.count { it }
    val particles = Particles()
    val player = Player(cfg.maxHearts + if (cfg.boosterHeart) 1 else 0)
    val enemies = ArrayList<Enemy>()
    val pickups = ArrayList<Pickup>()
    val projectiles = ArrayList<Projectile>()
    val movers = ArrayList<Mover>()
    val springs = ArrayList<Spring>()
    val geysers = ArrayList<Geyser>()
    val saws = ArrayList<Saw>()
    val rocks = ArrayList<FallingRock>()
    val checkpoints = ArrayList<Checkpoint>()
    val gems = ArrayList<Gem>()
    val portals = ArrayList<Portal>()
    val signs = ArrayList<Sign>()
    val flyCoins = ArrayList<FlyCoin>()
    var boss: Boss? = null
    var arenaX0 = 0f; var arenaX1 = w.toFloat()
    var bossHitWall = false
    var bossDefeated = false
    var pet: Pet? = if (cfg.pet != Pet.PET_NONE) Pet(cfg.pet) else null

    val bump = HashMap<Int, Float>()     // tile index -> bump animation time left
    val crumble = HashMap<Int, Float>()  // tile index -> timer (>0 shaking, <0 fallen & respawning)

    // camera (world units)
    var camX = 0f; var camY = 0f; var viewW = 22f; var viewH = 11f
    var prevCamX = 0f; var prevCamY = 0f
    /** Camera zoom (1 = normal view); eases in on the victory shrine. */
    var zoom = 1f; var prevZoom = 1f
    private var runDust = 0f; private var lastSkid = -1f
    private var camTargetY = 0f
    var shakeAmt = 0f
    var shakeX = 0f; var shakeY = 0f
    var inBonus = false

    // session
    var coinsGot = 0
    var gemsMask = 0
    var score = cfg.carryScore
    var combo = 0
    var timeLeft = level.timeLimit.toFloat()
    var timeUsed = 0f
    var deaths = 0
    var enemiesDefeated = 0
    var stomps = 0; var twirls = 0; var cratesOpened = 0; var checkpointsLit = 0
    var respawnX = level.startX; var respawnY = level.startY
    var hitStop = 0f
    var time = 0f
    var wind = 0f
    var coinStreak = 0; var coinStreakTimer = 0f
    var coinsToHeart = 0

    // zappers (FIRE button). Kept apart from PlayerSim so shooting can never change jump physics.
    var glow = Weapons.GLOW_MAX
    var fireCool = 0f; var fireIdle = 10f; var glowRegen = 0f; var fireAnim = 0f; var noGlowFlash = 0f
    var zaps = 0
    /** Last blaster aim angle (radians, + = up) for the arm / gun pose. */
    var aim = 0f
    private var bossChip = 0f

    var stepCount = 0

    var state = PLAYING
    var stateTimer = 0f
    var lanternRise = 0f
    var nearSign: Sign? = null
    private var timeWarned = false
    private val rnd = Random(level.number)
    private var hudDirty = true
    private var lastProgress = 0f
    private var hudTimer = 0f

    init {
        player.sim.reset(level.startX, level.startY)
        player.sim.canWallJump = level.wallJump
        player.sim.canTwirl = true
        if (cfg.carryHearts > 0) player.hearts = min(cfg.carryHearts, player.maxHearts)
        if (cfg.startBig) { player.power = Player.BIG; player.visualScale = 1.42f }
        player.applySize()
        for (s in level.spawns) {
            when {
                E.isEnemy(s.type) -> enemies.add(Enemy(s.type, s.x, s.y, if (s.type == E.TURRET) 1f else max(0.6f, s.a)).also { if (s.type == E.TURRET) it.interval = max(1.2f, s.a); it.shotHp = toughness(s.type); it.maxShotHp = it.shotHp })
                s.type == E.MOVER -> movers.add(Mover(s.x, s.y, s.a, s.b, s.c, s.d))
                s.type == E.SPRING -> springs.add(Spring(s.x, s.y))
                s.type == E.GEYSER -> geysers.add(Geyser(s.x, s.y))
                s.type == E.SAW -> saws.add(Saw(s.x, s.y, s.a, s.b, s.c))
                s.type == E.FALLING_ROCK -> rocks.add(FallingRock(s.x, s.y))
                s.type == E.CHECKPOINT -> checkpoints.add(Checkpoint(s.x, s.y))
                s.type == E.GEM -> gems.add(Gem(s.a.toInt(), s.x, s.y))
                s.type == E.PORTAL -> portals.add(Portal(s.x, s.y, s.a, s.b))
                s.type == E.BOSS -> { boss = Boss(s.a.toInt(), s.x, s.y, s.b.toInt(), s.c); arenaX0 = s.x - 16f; arenaX1 = s.x + 13f }
            }
        }
        for (s in level.signs) signs.add(Sign(s.x, s.y, s.a.toInt()))
        pet?.let { it.x = level.startX - 1f; it.y = level.startY + 1.5f }
        camX = level.startX + 6f; camY = level.startY + 3f; camTargetY = camY
        prevCamX = camX; prevCamY = camY
        Sound.play(Snd.LEVEL_START)
    }

    fun setView(vw: Float, vh: Float) { viewW = vw; viewH = vh; clampCamera(); prevCamX = camX; prevCamY = camY }

    // ------------------------------------------------------------------ collision map
    override fun tileAt(tx: Int, ty: Int): Int = if (tx < 0 || tx >= w) T.STONE else if (ty < 0 || ty >= h) T.EMPTY else tiles[tx + ty * w].toInt()
    override fun liquidAt(tx: Int, ty: Int): Int = level.liq(tx, ty)
    override val mapWidth get() = w
    override val mapHeight get() = h

    fun solidAt(x: Float, y: Float) = T.solid(tileAt(floor(x).toInt(), floor(y).toInt()))
    fun solidOrOneWay(tx: Int, ty: Int): Boolean { val t = tileAt(tx, ty); return T.solid(t) || t == T.ONEWAY }

    /** Simple AABB tile movement for enemies/projectiles. Returns true when blocked. */
    fun moveBodyX(e: Ent, dx: Float): Boolean {
        if (dx == 0f) return false
        val nx = e.x + dx
        val ty0 = floor(e.y + 0.02f).toInt(); val ty1 = floor(e.y + e.h - 0.02f).toInt()
        val tx = if (dx > 0) floor(nx + e.w / 2).toInt() else floor(nx - e.w / 2).toInt()
        for (ty in ty0..ty1) if (T.solid(tileAt(tx, ty))) {
            e.x = if (dx > 0) tx - e.w / 2 - 0.001f else tx + 1 + e.w / 2 + 0.001f
            return true
        }
        e.x = nx; return false
    }
    fun moveBodyY(e: Ent, dy: Float): Boolean {
        if (dy == 0f) return false
        val ny = e.y + dy
        val tx0 = floor(e.x - e.w / 2 + 0.02f).toInt(); val tx1 = floor(e.x + e.w / 2 - 0.02f).toInt()
        if (dy < 0) {
            val ty = floor(ny).toInt()
            for (tx in tx0..tx1) { val t = tileAt(tx, ty); if (T.solid(t) || (t == T.ONEWAY && e.y >= ty + 1 - 0.02f)) { e.y = ty + 1f; return true } }
        } else {
            val ty = floor(ny + e.h).toInt()
            for (tx in tx0..tx1) if (T.solid(tileAt(tx, ty))) { e.y = ty - e.h - 0.001f; e.vy = 0f; return false }
        }
        e.y = ny; return false
    }

    // ------------------------------------------------------------------ main step (fixed 60 Hz)
    fun step(input: Int) {
        time += Phys.DT
        // keep the interpolation anchor current in EVERY state (win/death animations included),
        // otherwise rendering would snap between a stale position and the live one each frame
        player.prevX = player.sim.x; player.prevY = player.sim.y
        if (hitStop > 0f) { hitStop -= Phys.DT; updateCamera(); return }
        when (state) {
            PLAYING -> stepPlaying(input)
            DYING -> stepDying()
            WON -> stepWon()
        }
        particles.update(Phys.DT)
        ambient()
        updateCamera()
        hudTimer -= Phys.DT
        if (hudDirty && hudTimer <= 0f) { pushHud(); hudTimer = 0.1f }
    }

    private fun stepPlaying(inputRaw: Int) {
        val p = player; val sim = p.sim
        lookDownHeld = inputRaw and com.ngstudio.lanternleap.physics.In.DOWN != 0 && inputRaw and (com.ngstudio.lanternleap.physics.In.LEFT or com.ngstudio.lanternleap.physics.In.RIGHT) == 0
        stepCount++
        var input = inputRaw
        timeUsed += Phys.DT
        timeLeft -= Phys.DT
        if (timeLeft < 30f && !timeWarned) { timeWarned = true; Sound.play(Snd.TIMER_WARN); listener.onEvent(EVT_TIME_WARN) }
        if (timeLeft <= 0f) { timeLeft = 0f; killPlayer(); return }
        if (timeLeft.toInt() != (timeLeft + Phys.DT).toInt() || stepCount % 15 == 0) hudDirty = true

        // wind gusts
        if (level.modifiers and Mod.WIND != 0) { wind = (sin(time * 0.37f) * sin(time * 1.13f + 1f)) * 2.6f; sim.external = wind } else sim.external = 0f

        // carry on movers
        var onMover: Mover? = null
        for (m in movers) if (sim.grounded && abs(sim.y - m.topY) < 0.06f && sim.x + sim.w / 2 > m.x - m.w / 2 && sim.x - sim.w / 2 < m.x + m.w / 2) onMover = m
        for (m in movers) { m.savePrev(); m.update(this, Phys.DT) }
        onMover?.let { sim.x += it.lastDx; sim.y += it.lastDy }

        // action button: always dedicated to ground pound
        if (p.throwCool > 0f) p.throwCool -= Phys.DT
        if (input and In.ACTION_PRESSED != 0 && !sim.grounded && !sim.inWater && !sim.pounding) {
            sim.pounding = true; sim.vy = -Phys.POUND_V; sim.vx = 0f; sim.twirlTimer = 0f
            p.twirlSpin = 0.25f; Sound.play(Snd.POUND, 1.3f, 0.6f)
        }
        updateFire(input)
        sim.canGlide = p.hasLeaf
        val wasGrounded = sim.grounded
        val prevVy = sim.vy
        val prevY = sim.y
        sim.step(input, this)
        val ev = sim.events

        // movers as one-way platforms
        if (sim.vy <= 0f) for (m in movers) {
            if (sim.x + sim.w / 2 > m.x - m.w / 2 + 0.05f && sim.x - sim.w / 2 < m.x - (-m.w / 2) - 0.05f && prevY >= m.prevY - 0.05f && sim.y <= m.topY + 0.02f && sim.y > m.topY - 0.6f) {
                sim.y = m.topY; sim.vy = 0f
                if (!sim.grounded) { sim.events = sim.events or PlayerSim.EV_LAND }
                sim.grounded = true; sim.groundTile = T.STONE; sim.coyote = Phys.COYOTE; sim.twirlAvailable = true
            }
        }

        // reactions to controller events
        if (ev and PlayerSim.EV_JUMP != 0) { Sound.play(Snd.JUMP, 1f + rnd.nextFloat() * 0.06f, 0.8f); p.squashX = 0.72f; p.squashY = 1.3f; particles.dust(sim.x, sim.y, -sim.facing.toFloat(), 4) }
        if (ev and PlayerSim.EV_TWIRL != 0) { twirls++; Sound.play(Snd.TWIRL); p.twirlSpin = Phys.TWIRL_TIME; particles.ring(sim.x, sim.y + sim.h * 0.5f, 0xFFFFE8A0.toInt(), 0.4f, 1.4f, 0.3f) }
        if (ev and PlayerSim.EV_WALLJUMP != 0) { Sound.play(Snd.WALLJUMP); Haptics.pulse(Haptics.LIGHT); particles.dust(sim.x - sim.facing * 0.3f, sim.y + 0.6f, sim.facing.toFloat(), 5) }
        if (ev and PlayerSim.EV_SWIM != 0) { Sound.play(Snd.SWIM, 1f, 0.6f); particles.spawn(Particles.K_BUBBLE, sim.x, sim.y + 0.5f, 0f, 1.5f, 0.8f, 0.2f, 0.3f, 0xFFFFFFFF.toInt(), -2f) }
        if (ev and PlayerSim.EV_SPLASH != 0) { Sound.play(Snd.SPLASH); repeat(10) { particles.spawn(Particles.K_BUBBLE, sim.x + particles.r(-0.5f, 0.5f), sim.y + 0.4f, particles.r(-2f, 2f), particles.r(1f, 5f), 0.7f, 0.15f, 0.25f, 0xFFFFFFFF.toInt(), 8f) } }
        if (ev and PlayerSim.EV_LAND != 0) {
            combo = 0
            val impact = -prevVy
            if (impact > 16f) Haptics.pulse(Haptics.LIGHT)
            if (impact > 6f) { val k = (impact / 20f).coerceIn(0.3f, 1f); p.squashX = 1f + 0.38f * k; p.squashY = 1f - 0.34f * k; particles.dust(sim.x, sim.y, 0f, if (impact > 14f) 8 else 5); Sound.play(Snd.LAND, 1f, (impact / 20f).coerceIn(0.2f, 0.7f)) }
            p.landTimer = 0.15f
        }
        if (ev and PlayerSim.EV_POUND_LAND != 0) poundImpact()
        if (ev and PlayerSim.EV_BOUNCE_PAD != 0) { sim.launch(if (input and In.JUMP != 0) Phys.BOUNCE_V_HELD else Phys.BOUNCE_V); Sound.play(Snd.BOUNCE); p.squashX = 1.3f; p.squashY = 0.75f; markBump(sim.groundTx, sim.groundTy) }
        if (ev and PlayerSim.EV_BUMP != 0) bumpTile(sim.bumpTx, sim.bumpTy)
        if (sim.grounded && !wasGrounded && abs(sim.vx) > 6f && (input and (In.LEFT or In.RIGHT)) == 0) Sound.play(Snd.SKID, 1f, 0.3f)

        // footstep dust while running, puffs when skidding into a turn
        if (sim.grounded && !sim.inWater) {
            val sp = abs(sim.vx)
            if (sp > 3.6f) {
                runDust -= Phys.DT
                if (runDust <= 0f) { runDust = if (sp > 5f) 0.11f else 0.17f; particles.dust(sim.x - sim.facing * 0.22f, sim.y, -sim.facing * 0.5f, 1) }
            } else runDust = 0f
            val dirIn = (if (input and In.RIGHT != 0) 1 else 0) - (if (input and In.LEFT != 0) 1 else 0)
            if (dirIn != 0 && sim.vx * dirIn < -2.6f && time - lastSkid > 0.22f) { lastSkid = time; particles.dust(sim.x + dirIn * 0.25f, sim.y, -dirIn.toFloat(), 3) }
        }

        // crumbling ground
        if (sim.grounded && sim.groundTile == T.CRUMBLE) {
            val k = sim.groundTx + sim.groundTy * w
            if (!crumble.containsKey(k)) crumble[k] = 0.45f
        }
        // hazards and pits
        if (sim.touchedHazard && state == PLAYING) { hurtPlayer(sim.x - sim.facing); if (state == PLAYING) sim.launch(10f) }
        val lav = liquidAt(floor(sim.x).toInt(), floor(sim.y + 0.3f).toInt())
        if (lav == Liquid.LAVA) { particles.poof(sim.x, sim.y, 0xFFFF8A2E.toInt(), 10); killPlayer(); return }
        if (sim.y < -1.5f) { killPlayer(); return }

        // timers
        if (p.invuln > 0f) p.invuln -= Phys.DT
        if (p.comet > 0f) { p.comet -= Phys.DT; if (time % 0.05f < Phys.DT) particles.sparkle(sim.x, sim.y + 0.5f, RAINBOW[(time * 10).toInt() % RAINBOW.size], 1, 1.5f); if (p.comet <= 0f) listener.onEvent(EVT_COMET_END) }
        if (coinStreakTimer > 0f) coinStreakTimer -= Phys.DT else coinStreak = 0

        updateCrumbles()
        bump.entries.removeIf { it.setValue(it.value - Phys.DT); it.value <= 0f }

        collectCoins()
        updateEntities(input)
        p.animate(Phys.DT, sim.vx)
        p.updateScarf(sim.x - sim.facing * 0.04f * p.visualScale, sim.y + 0.5f * p.visualScale, wind)
        pet?.update(this, Phys.DT)

        // goal
        val goalOpen = boss == null || bossDefeated
        if (goalOpen && sim.x >= level.goalX - 0.7f && abs(sim.y - level.goalY) < 3.5f && !inBonus) win()

        // trail
        if (cfg.trail > 0 && abs(sim.vx) > 3f && time % 0.05f < Phys.DT) spawnTrail()
    }

    private fun spawnTrail() {
        val sim = player.sim
        val fest = if (cfg.trail == 6) com.ngstudio.lanternleap.data.Festivals.active()?.trailColors else null
        val c = when (cfg.trail) { 1 -> 0xFF8CE85A.toInt(); 2 -> 0xFFFFE45A.toInt(); 3 -> RAINBOW[(time * 12).toInt() % RAINBOW.size]; 4 -> 0xFFFF8A2E.toInt(); 6 -> fest?.get((time * 10).toInt() % fest.size) ?: 0xFFFFE45A.toInt(); else -> 0xFF8CE0FF.toInt() }
        val kind = when (cfg.trail) { 1 -> Particles.K_LEAF; 4 -> Particles.K_EMBER; 5 -> Particles.K_BUBBLE; else -> Particles.K_SPARKLE }
        particles.spawn(kind, sim.x - sim.facing * 0.3f, sim.y + particles.r(0.2f, 0.7f), -sim.facing * 1f, particles.r(-0.3f, 0.6f), 0.5f, 0.22f, 0.05f, c, 0f, 1f, kind != Particles.K_LEAF, particles.r(0f, 3f), particles.r(-4f, 4f), fg = false)
    }

    private fun updateEntities(input: Int) {
        val p = player; val sim = p.sim
        // enemies
        for (e in enemies) {
            if (e.dead) continue
            if (abs(e.x - camX) > viewW + 6f) { if (e.type != E.FLITBAT) { e.savePrev(); continue } }
            e.savePrev(); e.update(this, Phys.DT)
            if (e.dead || e.squashed > 0f || state != PLAYING) continue
            if (e.type == E.GLOOMLING && !e.solidPhase) continue
            if (!e.overlaps(sim.x, sim.y, sim.w * 0.9f, sim.h * 0.95f)) continue
            if (p.comet > 0f) { killEnemy(e, 2); continue }
            if (e.bubbled > 0f) { killEnemy(e, HOW_ZAP); continue }          // touching a bubble pops it
            if (e.frozen > 0f) {                                               // ice block: bounce on it to shatter, harmless otherwise
                if ((sim.vy < 0f || sim.pounding) && p.prevY >= e.y + e.h * 0.45f) {
                    e.hp = 1; killEnemy(e, 1); stomps++; combo++
                    sim.launch(if (input and In.JUMP != 0) Phys.STOMP_BOUNCE_HELD else Phys.STOMP_BOUNCE); sim.pounding = false
                    particles.sparkle(e.x, e.cy(), 0xFFBFEFFF.toInt(), 12, 5f); Sound.play(Snd.BRICK_BREAK, 1.3f)
                }
                continue
            }
            val falling = sim.vy < 0f || sim.pounding
            val above = p.prevY >= e.y + e.h * 0.45f
            if (falling && above) {
                if (e.stompable) { stomp(e, input); continue }
                if (sim.pounding && e.type == E.SPIKESHELL) { killEnemy(e, 1); continue }
                hurtPlayer(e.x); sim.launch(10f); continue
            }
            if (sim.twirlTimer > 0f && e.type != E.SPIKESHELL && e.type != E.WISP) { killEnemy(e, 1); sim.launch(max(sim.vy, 6f)); continue }
            hurtPlayer(e.x)
        }
        enemies.removeAll { it.dead && it.squashed <= 0f }

        // boss
        boss?.let { b ->
            b.savePrev()
            if (!b.dead) b.update(this, Phys.DT)
            if (b.state != 9 && !b.dead && state == PLAYING && b.overlaps(sim.x, sim.y, sim.w, sim.h)) {
                if (p.prevY >= b.y + b.h * 0.6f && sim.vy <= 0f) hitBoss(b, input)
                else if (p.comet > 0f) { if (b.invuln <= 0f) hitBoss(b, input) }
                else hurtPlayer(b.x)
            }
            if (b.dead && !bossDefeated) {
                bossDefeated = true
                particles.confetti(b.x, b.y + 1.5f, 60); repeat(3) { particles.firework(b.x + particles.r(-2f, 2f), b.y + particles.r(2f, 4f), RAINBOW[it]) }
                Sound.play(Snd.FIREWORK); listener.onEvent(EVT_BOSS_DEFEATED); hudDirty = true
                score += 5000
            }
        }

        // projectiles
        for (pr in projectiles) {
            if (pr.dead) continue
            pr.savePrev(); pr.update(this, Phys.DT)
            if (pr.dead) continue
            when (pr.type) {
                Projectile.ACORN, Projectile.DRAGON -> {
                    if (pr.type == Projectile.ACORN && time % 0.06f < Phys.DT) particles.spawn(Particles.K_SPARKLE, pr.x, pr.y + 0.15f, 0f, 0f, 0.25f, 0.2f, 0f, 0xFFFFD23A.toInt(), add = true)
                    for (e in enemies) if (!e.dead && e.squashed <= 0f && e.overlaps(pr)) { killEnemy(e, 1); pr.dead = true; Sound.play(Snd.SPARK_HIT); break }
                    boss?.let { b -> if (!pr.dead && b.state != 9 && b.overlaps(pr) && b.invuln <= 0f) { pr.dead = true; damageBoss(b) } }
                    // acorns break bricks they hit
                    if (pr.type == Projectile.ACORN) { val tx = floor(pr.x + pr.vx.coerceIn(-1f, 1f) * 0.3f).toInt(); val ty = floor(pr.y + 0.15f).toInt(); if (tileAt(tx, ty) == T.BRICK) { breakBrick(tx, ty); pr.dead = true } }
                }
                in Projectile.W_FIRST..Projectile.W_LAST -> shotHits(pr)
                else -> if (state == PLAYING && pr.overlaps(sim.x, sim.y, sim.w * 0.8f, sim.h * 0.9f)) {
                    if (p.comet > 0f) pr.dead = true else { hurtPlayer(pr.x); pr.dead = true }
                }
            }
        }
        projectiles.removeAll { it.dead }

        // pickups
        for (pk in pickups) {
            pk.savePrev(); pk.update(this, Phys.DT)
            if (pk.rise <= 0f && pk.overlaps(sim.x, sim.y, sim.w, sim.h)) { collectItem(pk.item, pk.x, pk.y + 0.4f); pk.dead = true }
        }
        pickups.removeAll { it.dead }

        // springs / geysers
        for (s in springs) {
            if (s.squish > 0f) s.squish -= Phys.DT
            if (sim.vy <= 0f && s.overlaps(sim.x, sim.y, sim.w * 0.9f, 0.3f) && p.prevY >= s.y + 0.1f) {
                sim.launch(Phys.SPRING_V); s.squish = 0.25f; Sound.play(Snd.SPRING); Haptics.pulse(Haptics.LIGHT); p.squashX = 0.75f; p.squashY = 1.3f
                particles.ring(s.x, s.y + 0.3f, 0xFFFF8AA8.toInt(), 0.3f, 1.2f, 0.25f)
            }
        }
        for (g in geysers) {
            g.t += Phys.DT; g.pulse += Phys.DT
            if (time % 0.04f < Phys.DT) particles.spawn(Particles.K_DUST, g.x + particles.r(-0.25f, 0.25f), g.y + 0.2f, particles.r(-0.4f, 0.4f), particles.r(5f, 9f), 0.45f, 0.25f, 0.5f, 0xFFF2D59A.toInt(), 4f, 1f)
            if (abs(sim.x - g.x) < 0.6f && sim.y >= g.y - 0.1f && sim.y < g.y + 1.2f && sim.vy <= 2f) { sim.launch(Phys.SPRING_V * 0.9f); Sound.play(Snd.BOUNCE, 0.8f) }
        }
        // saws & rocks
        for (s in saws) { s.savePrev(); s.update(this, Phys.DT); if (state == PLAYING && circleHit(s.x, s.y + s.h / 2, 0.38f)) hurtPlayer(s.x) }
        for (r in rocks) { r.savePrev(); r.update(this, Phys.DT); if (!r.dead && r.state == 2 && state == PLAYING && r.overlaps(sim.x, sim.y, sim.w, sim.h)) { hurtPlayer(r.x); r.dead = true } }
        rocks.removeAll { it.dead }
        // checkpoints
        for (c in checkpoints) {
            if (c.lit) { c.litT += Phys.DT; continue }
            if (cfg.mode != Mode.HARDCORE && abs(sim.x - c.x) < 0.8f && abs(sim.y - c.y) < 2f) {
                c.lit = true; respawnX = c.x; respawnY = c.y; checkpointsLit++
                Sound.play(Snd.CHECKPOINT); particles.sparkle(c.x + 0.3f, c.y + 1.1f, 0xFFFFD86A.toInt(), 14, 5f); particles.glowPuff(c.x + 0.3f, c.y + 1.1f, 0xFFFFC85A.toInt(), 2f, 0.5f)
                listener.onEvent(EVT_CHECKPOINT)
            }
        }
        // gems
        for (g in gems) if (!g.dead && abs(sim.x - g.x) < 0.65f && sim.y < g.y + 0.6f && sim.y + sim.h > g.y - 0.1f) {
            g.dead = true; gemsMask = gemsMask or (1 shl g.index); score += 1000
            Sound.play(Snd.GEM); particles.sparkle(g.x, g.y + 0.3f, 0xFF7CF5FF.toInt(), 18, 6f); particles.ring(g.x, g.y + 0.3f, 0xFF7CF5FF.toInt(), 0.3f, 2f, 0.4f)
            Haptics.pulse(Haptics.MEDIUM); hudDirty = true; listener.onEvent(EVT_GEM)
        }
        // portals: an arrival portal stays disarmed until the player steps off it (no teleport loops)
        for (pt in portals) {
            if (pt.cooldown > 0f) pt.cooldown -= Phys.DT
            val onIt = abs(sim.x - pt.x) < 0.55f && abs(sim.y - pt.y) < 1f
            if (pt.locked && !onIt) pt.locked = false
            if (!pt.locked && pt.cooldown <= 0f && onIt) {
                particles.ring(sim.x, sim.y + 0.6f, 0xFFB46AFF.toInt(), 0.3f, 2.2f, 0.4f)
                sim.x = pt.tx; sim.y = pt.ty; sim.vx = 0f; sim.vy = 0f
                portals.minByOrNull { abs(it.x - pt.tx) + abs(it.y - pt.ty) }?.locked = true
                portals.forEach { it.cooldown = 0.6f }
                inBonus = level.bonusX0 >= 0 && pt.tx >= level.bonusX0
                camX = sim.x; camY = sim.y + 2f; camTargetY = camY; clampCamera(); prevCamX = camX; prevCamY = camY
                player.prevX = sim.x; player.prevY = sim.y
                Sound.play(Snd.PORTAL); particles.ring(sim.x, sim.y + 0.6f, 0xFFB46AFF.toInt(), 2.2f, 0.2f, 0.4f)
                player.scarfInit = false
                break
            }
        }
        // flying coins (magnet)
        val mag = max(cfg.magnetRange, if (cfg.boosterMagnet) 3f else 0f) + if (pet?.kind == Pet.PET_BOT) 2.2f else 0f
        if (mag > 0f) magnetPull(mag)
        for (fc in flyCoins) {
            fc.t += Phys.DT; fc.speed += 30f * Phys.DT
            val dx = sim.x - fc.x; val dy = sim.y + sim.h * 0.5f - fc.y; val d = sqrt(dx * dx + dy * dy)
            if (d < 0.4f) { fc.dead = true; gainCoin(fc.x, fc.y) } else { fc.x += dx / d * fc.speed * Phys.DT; fc.y += dy / d * fc.speed * Phys.DT }
        }
        flyCoins.removeAll { it.dead }
        // signs
        nearSign = signs.firstOrNull { abs(it.x - sim.x) < 2f && abs(it.y - sim.y) < 2f }
    }

    private fun circleHit(cx: Float, cy: Float, r: Float): Boolean {
        val sim = player.sim
        val nx = cx.coerceIn(sim.x - sim.w / 2, sim.x + sim.w / 2); val ny = cy.coerceIn(sim.y, sim.y + sim.h)
        val dx = cx - nx; val dy = cy - ny
        return dx * dx + dy * dy < r * r
    }

    private fun magnetPull(r: Float) {
        val sim = player.sim
        val x0 = floor(sim.x - r).toInt(); val x1 = floor(sim.x + r).toInt(); val y0 = floor(sim.y - r).toInt(); val y1 = floor(sim.y + r).toInt()
        for (y in max(0, y0)..min(h - 1, y1)) for (x in max(0, x0)..min(w - 1, x1)) {
            val k = x + y * w
            if (!coins[k]) continue
            val dx = x + 0.5f - sim.x; val dy = y + 0.5f - (sim.y + 0.5f)
            if (dx * dx + dy * dy < r * r) { coins[k] = false; flyCoins.add(FlyCoin(x + 0.5f, y + 0.5f)) }
        }
    }

    private fun collectCoins() {
        val sim = player.sim
        val x0 = floor(sim.x - sim.w / 2).toInt(); val x1 = floor(sim.x + sim.w / 2).toInt()
        val y0 = floor(sim.y).toInt(); val y1 = floor(sim.y + sim.h).toInt()
        for (y in max(0, y0)..min(h - 1, y1)) for (x in max(0, x0)..min(w - 1, x1)) {
            val k = x + y * w
            if (coins[k]) { coins[k] = false; gainCoin(x + 0.5f, y + 0.5f) }
        }
    }

    private fun gainCoin(cx: Float, cy: Float) {
        val v = cfg.coinValue * if (cfg.boosterDouble) 2 else 1
        coinsGot += v; score += 10 * v
        coinStreak++; coinStreakTimer = 0.6f
        if (coinStreak % 10 == 0) Haptics.pulse(Haptics.LIGHT)
        Sound.play(Snd.COIN, 1f + min(coinStreak, 12) * 0.04f, 0.7f)
        particles.sparkle(cx, cy, 0xFFFFE45A.toInt(), 5, 3f)
        particles.spawn(Particles.K_COIN, cx, cy, 0f, 6f, 0.35f, 0.5f, 0.2f, 0xFFFFFFFF.toInt(), 18f)
        coinsToHeart += v
        if (coinsToHeart >= 100) { coinsToHeart -= 100; if (player.hearts < player.maxHearts) { player.hearts++; Sound.play(Snd.HEART) } }
        hudDirty = true
    }

    internal fun collectItem(item: Int, x: Float, y: Float) {
        val p = player
        when (item) {
            Item.SPROUT -> { if (p.power == Player.SMALL) { p.power = Player.BIG; p.applySize(); p.growFlash = 0.6f; gainBlaster() }; score += 500 }
            Item.SPARK -> { val was = p.big; p.power = Player.SPARK; p.applySize(); p.growFlash = 0.6f; if (!was) gainBlaster(); score += 500 }
            Item.LEAF -> { p.hasLeaf = true; p.sim.canGlide = true; score += 500 }
            Item.COMET -> { p.comet = cfg.cometDuration; score += 1000; listener.onEvent(EVT_COMET_START) }
            Item.HEART -> { p.hearts = min(p.maxHearts, p.hearts + 1); Sound.play(Snd.HEART) }
        }
        if (item != Item.HEART) Sound.play(Snd.POWERUP)
        p.setExpression(Player.EXPR_HAPPY, 0.8f)
        particles.sparkle(x, y, 0xFFFFFFFF.toInt(), 14, 5f); particles.ring(x, y, 0xFFFFF2A0.toInt(), 0.3f, 2f, 0.35f)
        Haptics.pulse(Haptics.LIGHT); hudDirty = true
    }

    private fun stomp(e: Enemy, input: Int) {
        val sim = player.sim
        combo++; stomps++
        if (e.type == E.GOLEM && e.hp > 1) { e.hp--; e.hurtFlash = 0.3f; Sound.play(Snd.STOMP, 0.8f) }
        else if (e.type == E.BOMBER) { e.state = 1; e.timer = 1.6f; e.vx = 0f; Sound.play(Snd.STOMP, 1.1f) }
        else {
            e.squashed = 0.45f; e.vx = 0f; enemiesDefeated++
            Sound.play(Snd.STOMP, 1f + min(combo, 8) * 0.07f)
        }
        score += 100 * combo
        sim.launch(if (input and In.JUMP != 0) Phys.STOMP_BOUNCE_HELD else Phys.STOMP_BOUNCE)
        sim.pounding = false
        player.squashX = 1.3f; player.squashY = 0.75f
        particles.ring(e.x, e.y + e.h * 0.6f, 0xFFFFFFFF.toInt(), 0.3f, 1.3f, 0.25f)
        repeat(4) { particles.spawn(Particles.K_STAR, e.x, e.y + e.h, particles.r(-3f, 3f), particles.r(2f, 5f), 0.45f, 0.25f, 0.1f, 0xFFFFE45A.toInt(), 10f) }
        hitStop = 0.045f; shake(0.08f); Haptics.pulse(Haptics.LIGHT); hudDirty = true
        if (combo >= 3) listener.onEvent(EVT_COMBO)
    }

    fun killEnemy(e: Enemy, how: Int) {
        if (e.dead) return
        if (e.type == E.GOLEM && e.hp > 1 && how == 1) { e.hp--; e.hurtFlash = 0.3f; return }
        e.dead = true; enemiesDefeated++; score += 200
        e.bubbled = 0f; e.frozen = 0f
        if (how == HOW_ZAP) zaps++
        // every foe that poofs leaves a firefly of glow for the zapper meter
        if (glow < Weapons.GLOW_MAX) { glow = min(Weapons.GLOW_MAX, glow + 1f); particles.spawn(Particles.K_SPARKLE, e.x, e.y + e.h * 0.6f, (player.sim.x - e.x) * 1.6f, (player.sim.y + 0.6f - e.y) * 1.6f, 0.5f, 0.18f, 0.08f, 0xFFD8FF7A.toInt(), add = true) }
        particles.poof(e.x, e.y + e.h * 0.5f, 0xFFFFFFFF.toInt(), 9)
        particles.sparkle(e.x, e.y + e.h * 0.5f, 0xFFFFE45A.toInt(), 6)
        Sound.play(Snd.STOMP, 1.25f, 0.8f)
        hudDirty = true
    }

    // ------------------------------------------------------------------ zappers
    /** The blaster comes with the power-up: small Rufi has none, a Sprout (or Spark) hands it over, a hit takes it away. */
    val armed get() = player.big

    private fun gainBlaster() {
        fireCool = 0.25f; glow = Weapons.GLOW_MAX; noGlowFlash = 0f
        particles.glowPuff(player.sim.x, player.sim.y + player.sim.h * 0.5f, Weapons.byKind(cfg.weapon).color.toInt(), 1.1f, 0.12f)
        listener.onEvent(EVT_BLASTER)
    }

    private fun updateFire(input: Int) {
        if (fireCool > 0f) fireCool -= Phys.DT
        if (fireAnim > 0f) fireAnim -= Phys.DT
        if (noGlowFlash > 0f) noGlowFlash -= Phys.DT
        fireIdle += Phys.DT
        if (fireIdle > 1.5f && glow < Weapons.GLOW_MAX) { glowRegen += Phys.DT; if (glowRegen >= 4f) { glowRegen = 0f; glow = min(Weapons.GLOW_MAX, glow + 1f); hudDirty = true } }
        if (state != PLAYING || !armed) return
        if ((input and In.FIRE_PRESSED != 0 || input and In.FIRE != 0) && fireCool <= 0f) fire()
    }

    private fun fire() {
        val d = Weapons.byKind(cfg.weapon); val lvl = cfg.weaponLevel
        val sim = player.sim
        val spark = player.power == Player.SPARK
        if (!spark && glow < d.pips) { fireCool = 0.3f; noGlowFlash = 0.5f; hudDirty = true; Sound.play(Snd.CRATE_BUMP, 1.6f, 0.4f); return }
        if (projectiles.count { it.isWeapon } >= 14) return
        if (d.kind == Weapons.DISC && projectiles.count { it.type == Projectile.W_DISC } >= (if (lvl >= 3) 2 else 1)) return
        if (!spark) glow -= d.pips
        fireIdle = 0f; glowRegen = 0f
        fireCool = (1f / Weapons.rateAt(d, lvl)) * (if (spark) 0.78f else 1f)
        val life = Weapons.lifeAt(d, lvl); val dmg = Weapons.dmgAt(d, lvl) * (if (spark) 1.35f else 1f)
        val f = sim.facing.toFloat()
        // the muzzle: in front of Rufi at paw height (the 3D gun is held out there while firing)
        val ox = sim.x + f * 0.62f; val oy = sim.y + sim.h * 0.36f
        // gentle auto-aim: tilt up to ~28 degrees toward the nearest foe ahead, so shots meet foes on slopes and in the air
        aim = aimAt(ox, oy + 0.15f, f, d.speed * life)
        val ca = cos(aim); val sa = kotlin.math.sin(aim)
        fun shot(type: Int, spread: Float = 0f, dy: Float = 0f, dx: Float = 0f, speed: Float = d.speed): Projectile {
            val c2 = cos(aim + spread); val s2 = kotlin.math.sin(aim + spread)
            return Projectile(type, ox + dx * f, oy + dy, f * speed * c2, speed * s2).also { it.life = life; it.life0 = life; it.dmg = dmg; projectiles.add(it) }
        }
        when (d.kind) {
            Weapons.POP -> { shot(Projectile.W_POP); if (lvl >= 3) shot(Projectile.W_POP, dx = -0.55f) }
            Weapons.TWIN -> { shot(Projectile.W_TWIN, dy = 0.17f); shot(Projectile.W_TWIN, dy = -0.17f); if (lvl >= 3) shot(Projectile.W_TWIN, dx = -0.3f) }
            Weapons.SCATTER -> { val n = if (lvl >= 3) 7 else 5; for (i in 0 until n) shot(Projectile.W_PELLET, (i - (n - 1) / 2f) * 0.13f, speed = d.speed * (0.9f + 0.1f * (i % 2))) }
            Weapons.RAPID -> shot(Projectile.W_RAPID, (rnd.nextFloat() - 0.5f) * 0.08f)
            Weapons.BUBBLE -> shot(Projectile.W_BUBBLE).also { if (lvl >= 3) { it.kind = 1; it.w = 0.9f; it.h = 0.9f } }
            Weapons.FROST -> shot(Projectile.W_FROST).also { it.kind = if (lvl >= 3) 1 else 0 }
            Weapons.DISC -> shot(Projectile.W_DISC)
            Weapons.SEEKER -> { val n = if (lvl >= 3) 4 else 3; for (i in 0 until n) shot(Projectile.W_ROCKET, (i - (n - 1) / 2f) * 0.35f, dy = i * 0.05f).kind = i }
            Weapons.THUNDER -> shot(Projectile.W_THUNDER).also { it.kind = if (lvl >= 3) 4 else 2 }
            Weapons.NOVA -> shot(Projectile.W_NOVA).also { it.hits = HashSet(); if (lvl >= 3) { it.kind = 1; it.w = 1.1f; it.h = 1.1f } }
        }
        if (spark && player.throwCool <= 0f && projectiles.count { it.type == Projectile.ACORN } < 2) {
            projectiles.add(Projectile(Projectile.ACORN, ox, oy + 0.15f, f * 11f + sim.vx * 0.3f, 3f).also { it.gravity = 30f })
            player.throwCool = 0.35f
        }
        player.throwAnim = 0f; fireAnim = 1.2f
        particles.glowPuff(ox + f * 0.15f * ca, oy + 0.15f + 0.15f * sa, d.color.toInt(), if (d.kind == Weapons.NOVA) 0.8f else 0.38f, 0.08f)
        Sound.play(Snd.ENEMY_SHOOT, if (d.kind == Weapons.NOVA) 0.8f else 1.55f - d.kind * 0.05f, if (d.kind == Weapons.RAPID) 0.45f else 0.75f)
        hudDirty = true
    }

    /** Aim angle (radians, + = up) toward the nearest foe ahead within range and a 28 degree cone; 0 if none. */
    private fun aimAt(ox: Float, oy: Float, f: Float, range: Float): Float {
        var best = 0f; var bd = Float.MAX_VALUE
        fun consider(tx: Float, ty: Float) {
            val dx = (tx - ox) * f; val dy = ty - oy
            if (dx < 0.4f || dx > range + 1f) return
            val ang = kotlin.math.atan2(dy, dx)
            if (abs(ang) > 0.49f) return
            val dd = dx * dx + dy * dy
            if (dd < bd) { bd = dd; best = ang }
        }
        for (e in enemies) if (!e.dead && e.squashed <= 0f && !e.disabled && (e.type != E.GLOOMLING || e.solidPhase)) consider(e.x, e.cy())
        boss?.let { b -> if (b.started && b.state != 9) consider(b.x, b.cy()) }
        // small dead zone: level shots stay level unless a foe is clearly above or below
        return if (abs(best) < 0.06f) 0f else best
    }

    /** Blaster hits a foe needs on this stage. Early stages: one bolt; foes get sturdier as stages climb. */
    fun toughness(type: Int): Float {
        val base = when (type) { E.SPIKESHELL, E.TURRET -> 2f; E.GOLEM -> 2.5f; E.WISP, E.PENGO, E.GLOOMLING -> 1.5f; else -> 1f }
        // gentle ramp: x1 up to stage 30, about x1.65 at stage 160, capped at x2.2 (upgrades and bigger blasters keep up)
        val stage = 1f + ((level.number - 30).coerceAtLeast(0) / 200f).coerceAtMost(1.2f)
        return base * stage
    }

    private fun blast(e: Enemy, dmg: Float, pr: Projectile) {
        e.shotHp -= dmg
        if (e.shotHp <= 0.001f) { killEnemy(e, HOW_ZAP); Sound.play(Snd.SPARK_HIT, 1f + rnd.nextFloat() * 0.2f) }
        else {
            e.hurtFlash = 0.22f
            if (!e.flying && e.type != E.TURRET) e.x += (if (pr.vx >= 0f) 1f else -1f) * 0.12f
            particles.sparkle(pr.x, pr.y + pr.h / 2, 0xFFFFF0B0.toInt(), 4, 3f)
            Sound.play(Snd.CRATE_BUMP, 1.9f, 0.5f)
        }
    }

    /** Centre of the nearest active foe (or the boss) within range, for homing fireflies. */
    fun nearestFoe(x: Float, y: Float, range: Float): Pair<Float, Float>? {
        var best: Pair<Float, Float>? = null; var bd = range * range
        for (e in enemies) {
            if (e.dead || e.squashed > 0f || e.disabled) continue
            val dx = e.x - x; val dy = e.cy() - y; val d = dx * dx + dy * dy
            if (d < bd) { bd = d; best = e.x to e.cy() }
        }
        boss?.let { b -> if (b.started && b.state != 9) { val dx = b.x - x; val dy = b.cy() - y; if (dx * dx + dy * dy < bd) best = b.x to b.cy() } }
        return best
    }

    private fun shotHits(pr: Projectile) {
        val trail = when (pr.type) { Projectile.W_ROCKET -> 0xCCFFE0B0.toInt(); Projectile.W_THUNDER -> 0xFFC8B0FF.toInt(); Projectile.W_NOVA -> 0xFFFF9AE8.toInt(); else -> 0 }
        if (trail != 0 && time % 0.04f < Phys.DT) particles.spawn(Particles.K_SPARKLE, pr.x, pr.y + pr.h / 2, -pr.vx * 0.05f, -pr.vy * 0.05f, 0.25f, if (pr.type == Projectile.W_NOVA) 0.4f else 0.2f, 0f, trail, add = true)
        if (pr.type == Projectile.W_DISC) {
            // the disc scoops up coins it flies through
            val tx = floor(pr.x).toInt(); val ty = floor(pr.y + pr.h / 2).toInt()
            if (tx in 0 until w && ty in 0 until h && coins[tx + ty * w]) { coins[tx + ty * w] = false; gainCoin(tx + 0.5f, ty + 0.5f) }
        }
        for (e in enemies) {
            if (e.dead || e.squashed > 0f || !e.overlaps(pr)) continue
            if (e.type == E.GLOOMLING && !e.solidPhase) continue
            if (e.bubbled > 0f) continue
            when (pr.type) {
                Projectile.W_BUBBLE -> { e.bubbled = if (pr.kind == 1) 3.6f else 3f; e.frozen = 0f; pr.dead = true; particles.ring(e.x, e.cy(), 0xFF8CE0FF.toInt(), 0.3f, 1.4f, 0.3f); Sound.play(Snd.SPLASH, 1.6f, 0.6f) }
                Projectile.W_FROST -> {
                    if (e.frozen > 0f) killEnemy(e, HOW_ZAP)
                    else { e.frozen = if (pr.kind == 1) 6f else 4f; particles.sparkle(e.x, e.cy(), 0xFFBFEFFF.toInt(), 10, 3f); Sound.play(Snd.SPARK_HIT, 0.7f, 0.7f) }
                    pr.dead = true
                }
                Projectile.W_DISC -> { if (pr.hitUid == e.uid) continue; pr.hitUid = e.uid; blast(e, pr.dmg, pr) }
                Projectile.W_NOVA -> { val hs = pr.hits ?: HashSet<Int>().also { pr.hits = it }; if (!hs.add(e.uid)) continue; blast(e, pr.dmg, pr) }
                Projectile.W_THUNDER -> { pr.dead = true; chainZap(e, pr.kind, pr.dmg, pr) }
                else -> { pr.dead = true; blast(e, pr.dmg, pr) }
            }
            if (pr.dead) break
        }
        boss?.let { b ->
            if (pr.dead || b.state == 9 || !b.started || !b.overlaps(pr)) return
            if (pr.type == Projectile.W_NOVA) { val hs = pr.hits ?: HashSet<Int>().also { pr.hits = it }; if (!hs.add(b.uid)) return } else pr.dead = true
            if (b.invuln > 0f) { particles.sparkle(pr.x, pr.y, 0xFFFFFFFF.toInt(), 3, 2f); Sound.play(Snd.CRATE_BUMP, 1.8f, 0.4f); return }
            // bosses shrug off most of a blast: about a third of the damage chips at their hearts (stomps still do a full heart)
            bossChip += pr.dmg * 0.35f
            particles.glowPuff(pr.x, pr.y + 0.2f, 0xFFFFF2A0.toInt(), 0.8f, 0.2f)
            if (bossChip >= 1f) { bossChip -= 1f; damageBoss(b) } else Sound.play(Snd.SPARK_HIT, 0.8f)
        }
    }

    /** Thunder Rifle: blast the first foe, then arc to up to [links] more within 4.5 tiles. */
    private fun chainZap(first: Enemy, links: Int, dmg: Float, pr: Projectile) {
        var cur = first
        val hit = HashSet<Int>()
        repeat(links + 1) { i ->
            hit.add(cur.uid)
            val cx = cur.x; val cy = cur.cy()
            blast(cur, if (i == 0) dmg else dmg * 0.7f, pr)
            if (i == 0) Sound.play(Snd.SPARK_HIT, 0.6f)
            var next: Enemy? = null; var bd = 4.5f * 4.5f
            for (e in enemies) { if (e.dead || e.uid in hit || e.disabled) continue; val dx = e.x - cx; val dy = e.cy() - cy; val d = dx * dx + dy * dy; if (d < bd) { bd = d; next = e } }
            val n = next ?: return
            for (k in 1..7) { val t = k / 8f; particles.spawn(Particles.K_SPARKLE, cx + (n.x - cx) * t, cy + (n.cy() - cy) * t + kotlin.math.sin(t * 11f) * 0.22f, 0f, 0f, 0.3f, 0.24f, 0f, 0xFFC8B0FF.toInt(), add = true) }
            cur = n
        }
    }

    private fun hitBoss(b: Boss, input: Int) {
        player.sim.launch(if (input and In.JUMP != 0) Phys.STOMP_BOUNCE_HELD + 2f else Phys.STOMP_BOUNCE + 3f)
        if (b.invuln <= 0f) damageBoss(b)
    }

    private fun damageBoss(b: Boss) {
        b.hp--; b.invuln = 1.1f; score += 500
        Sound.play(Snd.BOSS_HIT); shake(0.3f); hitStop = 0.08f; Haptics.pulse(Haptics.HEAVY)
        particles.ring(b.x, b.y + b.h * 0.7f, 0xFFFFFFFF.toInt(), 0.5f, 3f, 0.35f); particles.sparkle(b.x, b.y + b.h, 0xFFFFE45A.toInt(), 16, 7f)
        if (b.hp <= 0) { b.state = 9; Sound.play(Snd.BOSS_ROAR, 0.8f) } else if (b.hp % 2 == 0) Sound.play(Snd.BOSS_ROAR)
        hudDirty = true
    }

    fun onBossStart(b: Boss) { Sound.play(Snd.BOSS_ROAR); shake(0.4f); listener.onEvent(EVT_BOSS_START); hudDirty = true }

    fun bossSlam(b: Boss) {
        shake(0.45f); Sound.play(Snd.POUND, 0.7f); Haptics.pulse(Haptics.MEDIUM)
        particles.dust(b.x, b.y, 0f, 14); particles.ring(b.x, b.y + 0.2f, 0xFFFFFFFF.toInt(), 0.5f, 5f, 0.4f)
        val sim = player.sim
        if (sim.grounded && abs(sim.x - b.x) < 5.5f && player.comet <= 0f) hurtPlayer(b.x)
    }

    fun spawnProjectile(p: Projectile) { projectiles.add(p) }

    fun explode(x: Float, y: Float, r: Float) {
        particles.firework(x, y, 0xFFFF8A2E.toInt()); particles.poof(x, y, 0xFF5A5A6A.toInt(), 14); shake(0.35f)
        Sound.play(Snd.BRICK_BREAK, 0.7f)
        for (e in enemies) if (!e.dead && abs(e.x - x) < r && abs(e.cy() - y) < r) killEnemy(e, 2)
        for (ty in floor(y - r).toInt()..floor(y + r).toInt()) for (tx in floor(x - r).toInt()..floor(x + r).toInt()) if (tileAt(tx, ty) == T.BRICK) breakBrick(tx, ty)
        if (circleHit(x, y, r * 0.8f)) hurtPlayer(x)
    }

    private fun bumpTile(tx: Int, ty: Int) {
        val t = tileAt(tx, ty)
        val k = tx + ty * w
        when (t) {
            T.CRATE -> {
                tiles[k] = T.CRATE_USED.toByte(); markBump(tx, ty); cratesOpened++
                val item = level.crateItem[k] ?: Item.COINS
                if (item == Item.COINS) {
                    repeat(5) { i -> flyCoins.add(FlyCoin(tx + 0.5f + (i - 2) * 0.15f, ty + 1.3f).also { it.speed = 4f + i }) }
                    Sound.play(Snd.CRATE_OPEN)
                } else { pickups.add(Pickup(item, tx + 0.5f, ty + 1f, true)); Sound.play(Snd.CRATE_OPEN, 1.1f) }
                particles.sparkle(tx + 0.5f, ty + 1f, 0xFF5AF2FF.toInt(), 10, 4f)
                Haptics.pulse(Haptics.LIGHT)
            }
            T.BRICK -> if (player.big) breakBrick(tx, ty) else { markBump(tx, ty); Sound.play(Snd.CRATE_BUMP) }
            else -> { Sound.play(Snd.CRATE_BUMP, 0.8f, 0.4f) }
        }
        // enemies standing on the bumped tile get knocked out
        for (e in enemies) if (!e.dead && floor(e.x).toInt() == tx && abs(e.y - (ty + 1)) < 0.2f) killEnemy(e, 1)
        if (coins.getOrNull(tx + (ty + 1) * w) == true) { coins[tx + (ty + 1) * w] = false; flyCoins.add(FlyCoin(tx + 0.5f, ty + 1.5f)) }
    }

    fun breakBrick(tx: Int, ty: Int) {
        val k = tx + ty * w
        tiles[k] = T.EMPTY.toByte()
        particles.debris(tx + 0.5f, ty + 0.5f, BRICK_COL, 8)
        particles.sparkle(tx + 0.5f, ty + 0.5f, 0xFFFFFFFF.toInt(), 6)
        Sound.play(Snd.BRICK_BREAK); score += 50; shake(0.06f)
    }

    private fun markBump(tx: Int, ty: Int) { bump[tx + ty * w] = 0.18f }

    private fun poundImpact() {
        val sim = player.sim
        shake(0.22f); Sound.play(Snd.POUND); Haptics.pulse(Haptics.MEDIUM)
        particles.dust(sim.x, sim.y, 0f, 10); particles.ring(sim.x, sim.y + 0.1f, 0xFFFFFFFF.toInt(), 0.3f, 2.4f, 0.3f)
        val ty = floor(sim.y - 0.5f).toInt()
        for (tx in floor(sim.x - sim.w / 2).toInt()..floor(sim.x + sim.w / 2).toInt()) {
            val t = tileAt(tx, ty)
            if (t == T.BRICK) breakBrick(tx, ty) else if (t == T.CRATE) bumpTile(tx, ty)
        }
        for (e in enemies) if (!e.dead && e.squashed <= 0f && abs(e.x - sim.x) < 1.8f && abs(e.y - sim.y) < 0.8f) killEnemy(e, 1)
    }

    private fun updateCrumbles() {
        if (crumble.isEmpty()) return
        val it = crumble.entries.iterator()
        while (it.hasNext()) {
            val e = it.next(); val k = e.key
            var v = e.value
            if (v > 0f) {
                v -= Phys.DT
                if (v <= 0f) {
                    tiles[k] = T.EMPTY.toByte(); v = -3.5f
                    particles.debris(k % w + 0.5f, k / w + 0.5f, 0xFFC8A878.toInt(), 5)
                    Sound.play(Snd.BRICK_BREAK, 1.3f, 0.4f)
                }
                e.setValue(v)
            } else {
                v += Phys.DT
                if (v >= 0f) {
                    val tx = k % w; val ty = k / w; val sim = player.sim
                    val overlap = sim.x + sim.w / 2 > tx && sim.x - sim.w / 2 < tx + 1 && sim.y < ty + 1 && sim.y + sim.h > ty
                    if (overlap) e.setValue(-0.2f) else { tiles[k] = T.CRUMBLE.toByte(); it.remove() }
                } else e.setValue(v)
            }
        }
    }

    // ------------------------------------------------------------------ damage, death, win
    fun hurtPlayer(fromX: Float) {
        val p = player
        if (state != PLAYING || p.invuln > 0f || p.comet > 0f) return
        if (p.power != Player.SMALL) {
            p.power = Player.SMALL; p.applySize(); p.invuln = 1.6f
            Sound.play(Snd.POWERDOWN)
            // shrinking drops the blaster until the next Sprout
            fireAnim = 0f; particles.poof(p.sim.x, p.sim.y + p.sim.h * 0.5f, Weapons.byKind(cfg.weapon).color.toInt(), 8)
        } else {
            p.hearts--
            Sound.play(Snd.HURT)
            if (p.hearts <= 0) { killPlayer(); return }
            p.invuln = 1.4f
        }
        p.hasLeaf = false
        p.hurtTimer = 0.4f; p.setExpression(Player.EXPR_HURT, 0.6f)
        val dir = if (p.sim.x < fromX) -1f else 1f
        p.sim.vx = dir * 3f; p.sim.launch(7.5f)
        shake(0.2f); Haptics.pulse(Haptics.MEDIUM); hudDirty = true
        combo = 0
    }

    fun killPlayer() {
        if (state != PLAYING) return
        state = DYING; stateTimer = 0f
        deaths++
        player.deadAnim = 0f; player.sim.vx = 0f; player.sim.vy = 13f
        player.setExpression(Player.EXPR_HURT, 3f)
        Sound.play(Snd.DIE); shake(0.25f); Haptics.pulse(Haptics.HEAVY)
        val gameOver = cfg.mode == Mode.ENDLESS || cfg.mode == Mode.HARDCORE
        listener.onDeath(deaths, gameOver)
        hudDirty = true
    }

    private fun stepDying() {
        stateTimer += Phys.DT
        val sim = player.sim
        player.deadAnim += Phys.DT
        if (stateTimer > 0.35f) { sim.vy -= 40f * Phys.DT; sim.y += sim.vy * Phys.DT }
        if (stateTimer > 1.5f) {
            if (cfg.mode == Mode.ENDLESS || cfg.mode == Mode.HARDCORE) {
                state = OVER
                listener.onComplete(result(false))
                return
            }
            respawn()
        }
    }

    private fun respawn() {
        val p = player
        p.hearts = p.maxHearts; p.power = if (cfg.startBig && deaths >= 5) Player.BIG else Player.SMALL; p.applySize()
        p.comet = 0f; p.invuln = 1.5f; p.hasLeaf = false; p.deadAnim = 0f
        p.sim.reset(respawnX, respawnY); p.scarfInit = false
        // a fresh life starts small (no blaster until a Sprout); when it is armed again it has no leftover cooldown, shots or empty Glow meter
        fireCool = 0f; fireAnim = 0f; glow = max(glow, Weapons.GLOW_MAX * 0.5f)
        projectiles.removeAll { it.isWeapon }
        timeLeft = max(timeLeft, 60f)
        camX = respawnX + 4f; camY = respawnY + 2f; camTargetY = camY; clampCamera(); prevCamX = camX; prevCamY = camY
        inBonus = false
        state = PLAYING
        boss?.let { b -> if (!b.dead && b.started) { b.x = b.prevX.coerceAtLeast(arenaX0 + 6f); b.invuln = 1.5f } }
        hudDirty = true
    }

    private fun win() {
        state = WON; stateTimer = 0f
        val sim = player.sim
        sim.vx = 0f
        Sound.play(Snd.LANTERN)
        listener.onEvent(EVT_WIN)
        player.setExpression(Player.EXPR_HAPPY, 10f)
        score += (timeLeft * 10).toInt() + player.hearts * 300
    }

    private fun stepWon() {
        stateTimer += Phys.DT
        val sim = player.sim
        // walk to the shrine centre then celebrate
        val target = level.goalX
        val inp = if (sim.x < target - 0.2f && stateTimer < 1.2f) In.RIGHT else 0
        sim.step(inp, this)
        if (inp == 0 && sim.grounded) { sim.vx = 0f; sim.facing = 1 }
        player.animate(Phys.DT, sim.vx)
        player.winAnim += Phys.DT
        player.updateScarf(sim.x - sim.facing * 0.04f, sim.y + 0.5f * player.visualScale, 0f)
        lanternRise = ((stateTimer - 0.6f) / 2.2f).coerceIn(0f, 1f)
        if (stateTimer in 0.9f..0.92f || stateTimer in 1.5f..1.52f || stateTimer in 2.1f..2.12f) {
            particles.firework(level.goalX + particles.r(-3f, 3f), level.goalY + particles.r(5f, 7f), RAINBOW[(stateTimer * 7).toInt() % RAINBOW.size]); Sound.play(Snd.FIREWORK)
        }
        if (stateTimer in 0.6f..0.62f) particles.confetti(level.goalX, level.goalY + 6f, 50)
        pet?.update(this, Phys.DT)
        if (stateTimer > 3.0f) { state = OVER; listener.onComplete(result(true)) }
    }

    fun result(done: Boolean): RunResult {
        val stars = if (!done) 0 else if (boss != null) {
            1 + (if (deaths == 0) 1 else 0) + (if (timeUsed < 90f) 1 else 0)
        } else {
            1 + (if (totalCoins == 0 || coinsGot >= totalCoins * 0.8f) 1 else 0) + (if (Integer.bitCount(gemsMask) >= 3) 1 else 0)
        }
        return RunResult(level.number, done, coinsGot, totalCoins, gemsMask, stars, score, timeUsed, deaths, enemiesDefeated, player.hearts, cfg.mode, zaps)
    }

    // ------------------------------------------------------------------ camera & ambience
    fun shake(a: Float) { if (!cfg.reduceMotion) shakeAmt = max(shakeAmt, a) else shakeAmt = max(shakeAmt, a * 0.25f) }

    // ground-aware framing: the floor beneath the block Rufi stands on stays in view (zooms out when it must)
    /** Smoothed height of the floor that must stay visible (world y). */
    var floorRef = 0f; private set
    /** Surface below the player (for the landing shadow / marker), NaN when over a bottomless pit. */
    var landingY = Float.NaN; private set
    /** Extra zoom-out (>= 1) chosen by the framing; part of [zoom]. */
    var autoZoom = 1f; private set
    private var floorInit = false
    /** Base view height before any zoom (set by the renderer). */
    private val baseVh get() = viewH

    private fun solidish(tx: Int, ty: Int) = solidOrOneWay(tx, ty)

    /** First walkable surface at or below world height [fromY] in column [tx], or -1 if none (pit). */
    private fun surfaceBelow(tx: Int, fromY: Float): Int {
        var y = min(h - 1, floor(fromY).toInt())
        while (y >= 0 && !solidish(tx, y)) y--
        return if (y < 0) -1 else y + 1
    }

    /** The floor to keep on screen: the next surface below the one Rufi is on (within 9 tiles), else his own. */
    private fun floorBelow(): Float {
        val sim = player.sim
        val cx = floor(sim.x).toInt()
        var lowest = Float.MAX_VALUE
        for (dx in -3..3) {
            val tx = cx + dx
            val s1 = surfaceBelow(tx, sim.y + 0.25f)
            if (s1 < 0) continue
            var floorY = s1.toFloat()
            var y = s1 - 1
            while (y >= 0 && solidish(tx, y)) y--
            if (y >= 0) { // air under this block: look for the ground under it
                val s2 = surfaceBelow(tx, y.toFloat())
                if (s2 >= 0 && s1 - s2 <= 9) floorY = s2.toFloat()
            }
            if (floorY < lowest) lowest = floorY
        }
        return if (lowest == Float.MAX_VALUE) sim.y else max(lowest, sim.y - 9f)
    }

    private fun updateCamera() {
        prevCamX = camX; prevCamY = camY; prevZoom = zoom
        val sim = player.sim
        // floor reference + landing spot
        val fl = floorBelow()
        if (!floorInit) { floorRef = fl; floorInit = true } else floorRef = MathX.damp(floorRef, fl, if (fl < floorRef) 7f else 3f, Phys.DT)
        val ls = surfaceBelow(floor(sim.x).toInt(), sim.y + 0.1f)
        landingY = if (ls >= 0 && sim.y - ls < 14f) ls.toFloat() else Float.NaN

        // horizontal: look-ahead in the facing / moving direction
        val look = sim.facing * 1.8f + sim.vx * 0.12f
        val tx = if (state == WON) level.goalX else sim.x + look
        camX = MathX.damp(camX, tx, 4.5f, Phys.DT)

        // vertical framing
        val vh = baseVh * autoZoom
        val headTop = sim.y + sim.h + 1.6f
        val floorBot = floorRef - 0.9f
        var target = camTargetY
        if (state == WON) target = sim.y + vh * 0.2f
        else if (sim.grounded || sim.inWater || state != PLAYING) target = sim.y + vh * 0.20f
        // falling: show the landing area early
        if (state == PLAYING && !sim.grounded && !sim.inWater && sim.vy < -7f) target = min(target, sim.y + vh * 0.10f)
        // look down (gamepad Down / S while standing still)
        if (lookDownHeld && sim.grounded && abs(sim.vx) < 0.5f) { lookDown = min(1f, lookDown + Phys.DT * 2f) } else lookDown = max(0f, lookDown - Phys.DT * 3f)
        target -= lookDown * 3.2f
        // keep Rufi's head and the floor below both inside the view
        if (target + vh / 2 < headTop) target = headTop - vh / 2
        if (state == PLAYING && target - vh / 2 > floorBot) target = floorBot + vh / 2
        var zoomNeed = 1f
        if (state == PLAYING && headTop - floorBot > baseVh) {
            zoomNeed = ((headTop - floorBot) / baseVh).coerceIn(1f, MAX_AUTO_ZOOM)
            target = (headTop + floorBot) / 2f
        }
        autoZoom = MathX.damp(autoZoom, zoomNeed, if (zoomNeed > autoZoom) 3.2f else 1.2f, Phys.DT)
        camTargetY = target
        camY = MathX.damp(camY, camTargetY, 5f, Phys.DT)
        zoom = MathX.damp(zoom, (if (state == WON && !cfg.reduceMotion) 0.84f else 1f) * autoZoom, 2.4f, Phys.DT)
        boss?.let { b -> if (b.started && !bossDefeated) camX = MathX.damp(camX, (arenaX0 + arenaX1) / 2f, 3f, Phys.DT) }
        clampCamera()
        if (shakeAmt > 0f) { shakeAmt = max(0f, shakeAmt - Phys.DT * 1.6f); val s = shakeAmt * shakeAmt * 1.2f; shakeX = (rnd.nextFloat() - 0.5f) * s; shakeY = (rnd.nextFloat() - 0.5f) * s } else { shakeX = 0f; shakeY = 0f }
    }
    /** Set each step from the input (gamepad Down / keyboard S). */
    var lookDownHeld = false
    private var lookDown = 0f

    private fun clampCamera() {
        val minX: Float; val maxX: Float
        if (inBonus) { minX = level.bonusX0 + viewW / 2; maxX = max(minX, level.bonusX1 - viewW / 2f) } else { minX = viewW / 2f; maxX = max(minX, level.mainEndX - viewW / 2f + 2f) }
        camX = camX.coerceIn(minX, maxX)
        val vh = viewH * zoom
        camY = camY.coerceIn(vh / 2f - 0.4f, max(vh / 2f, h - vh / 2f))
    }

    private fun ambient() {
        val m = level.modifiers
        val x0 = camX - viewW / 2; val y1 = camY + viewH / 2
        if (m and Mod.SNOW != 0 && rnd.nextFloat() < 0.5f) particles.spawn(Particles.K_SNOW, x0 + rnd.nextFloat() * viewW * 1.2f, y1 + 0.5f, -0.6f + wind * 0.4f, -1.4f, 9f, 0.12f + rnd.nextFloat() * 0.1f, 0.12f, 0xFFFFFFFF.toInt(), 0f, 0f, false, 0f, 0f, rnd.nextBoolean())
        if (m and Mod.RAIN != 0) repeat(2) { particles.spawn(Particles.K_RAIN, x0 + rnd.nextFloat() * viewW * 1.3f, y1 + 0.5f, -3f + wind, -22f, 0.8f, 0.5f, 0.5f, 0xAAFFFFFF.toInt(), 0f, 0f, false, 0.12f, 0f, true) }
        if (m and Mod.LEAVES != 0 && rnd.nextFloat() < 0.08f) particles.spawn(Particles.K_LEAF, x0 + rnd.nextFloat() * viewW * 1.2f, y1 + 0.3f, -1.2f, -1.2f, 9f, 0.25f, 0.25f, LEAF_COLS[rnd.nextInt(LEAF_COLS.size)], 0f, 0f, false, rnd.nextFloat() * 3f, 2f, rnd.nextBoolean())
        val realm = level.info.realm.ordinal
        when (realm) {
            0 -> if (rnd.nextFloat() < 0.03f) particles.spawn(Particles.K_SPARKLE, x0 + rnd.nextFloat() * viewW, camY - viewH / 2 + rnd.nextFloat() * viewH, 0.4f, 0.2f, 3f, 0.08f, 0.1f, 0xFFFFFFC0.toInt(), 0f, 0f, true, fg = false)
            2, 8 -> if (rnd.nextFloat() < 0.08f) particles.spawn(Particles.K_EMBER, x0 + rnd.nextFloat() * viewW, camY - viewH / 2 + rnd.nextFloat() * viewH, particles.r(-0.3f, 0.3f), particles.r(0.1f, 0.5f), 4f, 0.18f, 0.05f, if (realm == 2) 0xFF7CF5FF.toInt() else 0xFFD8FF6A.toInt(), 0f, 0f, true, fg = false)
            5 -> if (rnd.nextFloat() < 0.04f) particles.spawn(Particles.K_BUBBLE, x0 + rnd.nextFloat() * viewW, camY - viewH / 2, 0f, 1.2f, 7f, 0.15f, 0.2f, 0x88FFFFFF.toInt(), 0f, 0f, false, fg = false)
            7 -> if (rnd.nextFloat() < 0.15f) particles.spawn(Particles.K_EMBER, x0 + rnd.nextFloat() * viewW, camY - viewH / 2, particles.r(-0.5f, 0.5f), particles.r(1f, 2.5f), 4f, 0.14f, 0.02f, 0xFFFF8A2E.toInt(), -0.2f, 0f, true, fg = false)
            3 -> if (rnd.nextFloat() < 0.05f) particles.spawn(Particles.K_DUST, x0 - 0.5f, camY - viewH / 2 + rnd.nextFloat() * viewH * 0.6f, particles.r(3f, 5f), 0.2f, 5f, 0.2f, 0.5f, 0x66F2D59A.toInt(), 0f, 0f, false, fg = false)
        }
    }

    private fun pushHud() {
        hudDirty = false
        val b = boss
        val prog = if (inBonus) lastProgress else ((player.sim.x - level.startX) / (level.goalX - level.startX).coerceAtLeast(1f)).coerceIn(0f, 1f)
        lastProgress = prog
        listener.onHud(HudState(player.hearts, player.maxHearts, coinsGot, gemsMask, timeLeft.toInt(), score, combo, player.power, player.comet,
            b?.hp ?: 0, b?.maxHp ?: 0, if (b != null && b.started && !bossDefeated) level.info.realm.bossName else null, timeLeft < 30f, prog,
            glow, cfg.weapon, noGlowFlash > 0f, armed))
    }

    fun forceHud() { hudDirty = true; hudTimer = 0f }

    /** Debug / desktop preview: stand in the secret coin room. */
    fun debugEnterBonus() {
        if (level.bonusX0 < 0) return
        val sim = player.sim
        sim.x = level.bonusX0 + 5.5f; sim.y = 3f; sim.vx = 0f; sim.vy = 0f; inBonus = true
        camX = sim.x; camY = sim.y + 2f; camTargetY = camY; clampCamera(); prevCamX = camX; prevCamY = camY
        player.prevX = sim.x; player.prevY = sim.y
    }

    companion object {
        const val MAX_AUTO_ZOOM = 1.5f
        const val PLAYING = 0; const val DYING = 1; const val WON = 2; const val OVER = 3
        const val EVT_WIN = 1; const val EVT_GEM = 2; const val EVT_CHECKPOINT = 3; const val EVT_BOSS_START = 4; const val EVT_BOSS_DEFEATED = 5
        const val EVT_COMET_START = 6; const val EVT_COMET_END = 7; const val EVT_TIME_WARN = 8; const val EVT_COMBO = 9
        /** Rufi powered up from small and picked up the blaster. */
        const val EVT_BLASTER = 10
        /** killEnemy(how): 1 = stomp-type hit, 2 = comet, HOW_ZAP = a zapper shot / bubble pop. */
        const val HOW_ZAP = 3
        val RAINBOW = intArrayOf(0xFFFF5A6E.toInt(), 0xFFFFB42E.toInt(), 0xFFFFE45A.toInt(), 0xFF5BD14A.toInt(), 0xFF3DB6F0.toInt(), 0xFF9A6AFF.toInt())
        val LEAF_COLS = intArrayOf(0xFFE8743B.toInt(), 0xFFF2B23A.toInt(), 0xFFC8502E.toInt(), 0xFF9AB83A.toInt())
        const val BRICK_COL = 0xFF8CE8FF.toInt()
    }
}
