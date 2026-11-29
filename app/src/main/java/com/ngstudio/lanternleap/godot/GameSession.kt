package com.ngstudio.lanternleap.godot

import android.util.Log
import com.ngstudio.lanternleap.BuildConfig
import com.ngstudio.lanternleap.core.MathX
import com.ngstudio.lanternleap.game.DemoPilot
import com.ngstudio.lanternleap.game.GameListener
import com.ngstudio.lanternleap.game.GameWorld
import com.ngstudio.lanternleap.game.Particles
import com.ngstudio.lanternleap.game.Pet
import com.ngstudio.lanternleap.game.Player
import com.ngstudio.lanternleap.game.RunConfig
import com.ngstudio.lanternleap.level.Level
import com.ngstudio.lanternleap.level.Mod
import com.ngstudio.lanternleap.physics.Phys
import com.ngstudio.lanternleap.render.RufiRig
import com.ngstudio.lanternleap.render.TouchControls
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sin

/**
 * The 3D-mode game loop. Godot calls [frame] once per rendered frame on its render thread; Kotlin runs the
 * fixed 60 Hz simulation and returns an interpolated snapshot. Layout constants are mirrored in godot/scripts/proto.gd.
 */
object GameSession {
    const val PROTOCOL = 1
    const val VIEW_H = 10.4f

    // commands (Kotlin -> Godot)
    const val CMD_START = 1; const val CMD_END = 2; const val CMD_PAUSE = 3; const val CMD_RESUME = 4; const val CMD_PHOTO = 5; const val CMD_PHOTO_END = 6
    const val CMD_SHOWROOM = 7; const val CMD_SHOWROOM_END = 8

    // snapshot layout
    const val H_PROTO = 0; const val H_STATE = 1; const val H_CAMX = 2; const val H_CAMY = 3; const val H_VIEWH = 4; const val H_SHAKEX = 5; const val H_SHAKEY = 6
    const val H_TIME = 7; const val H_HURT = 8; const val H_LANTERN = 9; const val H_GOALOPEN = 10; const val H_DARK = 11; const val H_LIGHTX = 12; const val H_LIGHTY = 13
    const val H_COMET = 14; const val H_BONUS = 15; const val H_BOSSDEF = 16; const val H_WIND = 17; const val H_NENT = 18; const val H_NEVT = 19; const val H_NBUMP = 20
    const val H_LANDY = 21; const val H_PAUSED = 22; const val H_ASPECT = 23; const val H_NPA = 24; const val H_NPB = 25; const val H_BOSSINTRO = 26; const val H_ZOOM = 27
    const val H_DT = 28; const val H_FLOOR = 29; const val H_REDUCE = 30
    /** Zappers: equipped weapon kind, seconds since the last shot drawn as the hold pose, Glow meter 0..10. */
    const val H_WEAPON = 31; const val H_FIREANIM = 32; const val H_GLOW = 33; const val H_AIM = 34
    const val HEADER = 40
    const val PLAYER = 40; const val PLAYER_SIZE = 56
    const val PET = 96; const val GHOST = 104
    const val ENT0 = 112; const val ENT_STRIDE = 10; const val EVT_STRIDE = 3; const val BUMP_STRIDE = 3
    const val MAX_ENT = 220; const val MAX_EVT = 256; const val MAX_BUMP = 64
    const val SNAP_SIZE = ENT0 + MAX_ENT * ENT_STRIDE + MAX_EVT * EVT_STRIDE + MAX_BUMP * BUMP_STRIDE

    // entity kinds (category * 100 + type)
    const val K_ENEMY = 100; const val K_BOSS = 200; const val K_PICKUP = 300; const val K_PROJ = 400
    const val K_MOVER = 500; const val K_SPRING = 510; const val K_GEYSER = 520; const val K_SAW = 530; const val K_ROCK = 540
    const val K_CHECKPOINT = 550; const val K_GEM = 560; const val K_PORTAL = 570; const val K_SIGN = 580; const val K_FLYCOIN = 590
    const val EV_TILE = 1; const val EV_COIN = 2

    const val PCAP = 640
    const val PSTRIDE = 20

    class Pending(val world: GameWorld, val blob: ByteArray, val onReady: () -> Unit)

    @Volatile private var pending: Pending? = null
    @Volatile var world: GameWorld? = null; private set
    @Volatile var paused = false; private set
    @Volatile var pilot: DemoPilot? = null
    @Volatile var controls: TouchControls? = null
    @Volatile var fpsListener: ((Int) -> Unit)? = null
    @Volatile var aspect = 2.222f
    /** Victory pose chosen in the showroom (F4). */
    @Volatile var victoryPose = "cheer"

    private val snap = FloatArray(SNAP_SIZE)
    private val idle = FloatArray(HEADER).also { it[H_PROTO] = PROTOCOL.toFloat(); it[H_STATE] = -1f }
    private val partA = FloatArray(PCAP * PSTRIDE)
    private val partB = FloatArray(PCAP * PSTRIDE)
    private var tileShadow = ByteArray(0)
    private var coinShadow = BooleanArray(0)
    private var acc = 0f
    private var time = 0f
    private var fpsCount = 0; private var fpsTime = 0f
    private var bossStartT = -1f
    // F2 auto-detect: measure real fps between 3 s and 13 s of the first 3D level on High
    private var probeFrames = 0; private var probeTime = 0f; private var probeT = 0f
    /** Called (render thread) when High graphics runs below 48 fps on this phone. */
    @Volatile var onSlowDevice: (() -> Unit)? = null
    private var probeEnabled = true

    // ------------------------------------------------------------------ lifecycle (any thread)
    private val session = java.util.concurrent.atomic.AtomicInteger(0)

    /**
     * Each game screen claims a token when it is composed. Screens overlap during navigation transitions (the next
     * level's screen composes before the previous one is disposed), so start/stop only act for the newest token.
     */
    fun claim(): Int = session.incrementAndGet()

    /** Prepares a level (call off the main thread: builds the world and the 3D level blob). */
    fun start(token: Int, level: Level, cfg: RunConfig, controls: TouchControls, listener: GameListener, onReady: () -> Unit) {
        if (token != session.get()) return
        val t0 = System.nanoTime()
        val w = GameWorld(level, cfg, listener)
        w.setView(VIEW_H * aspect, VIEW_H)
        val blob = LevelBlob.build(w)
        if (BuildConfig.DEBUG_TOOLS) Log.i("LanternPerf", "3D blob ${blob.size / 1024} KB in ${(System.nanoTime() - t0) / 1_000_000} ms")
        if (token != session.get()) return
        this.controls = controls
        world = null
        paused = false
        pending = Pending(w, blob, onReady)
        Godot3D.bridge?.command(CMD_START)
    }

    fun stop(token: Int) {
        if (!session.compareAndSet(token, token + 1)) return   // a newer screen already owns the session
        pending = null; world = null; pilot = null; paused = false
        Godot3D.bridge?.command(CMD_END)
    }

    fun pause(p: Boolean) { paused = p; controls?.reset(); Godot3D.bridge?.command(if (p) CMD_PAUSE else CMD_RESUME) }

    // ------------------------------------------------------------------ Godot render thread
    fun levelBlob(): ByteArray = pending?.blob ?: ByteArray(0)

    fun levelReady() {
        val p = pending ?: return
        pending = null
        val w = p.world
        tileShadow = w.tiles.copyOf(); coinShadow = w.coins.copyOf()
        acc = 0f; bossStartT = -1f
        world = w
        w.forceHud()
        p.onReady()
    }

    /** Tests / desktop preview: run a world without the engine (no blob hand-off). */
    fun debugAttach(w: GameWorld, autopilot: DemoPilot?) {
        tileShadow = w.tiles.copyOf(); coinShadow = w.coins.copyOf()
        acc = 0f; time = 0f; bossStartT = -1f; paused = false
        pilot = autopilot; world = w
        probeEnabled = false   // desktop preview / tests: no Android runtime, no device to measure
    }

    fun viewport(width: Int, height: Int) {
        if (height <= 0) return
        aspect = width / height.toFloat()
        world?.setView(VIEW_H * aspect, VIEW_H)
    }

    fun frame(delta: Float): FloatArray {
        val w = world ?: return idle
        val realDt = delta.coerceIn(0f, 0.25f)
        var dt = realDt.coerceAtMost(0.1f)
        if (paused) dt = 0f
        if (w.cfg.assist) dt *= 0.8f
        time += dt
        acc += dt
        var steps = 0
        val c = controls
        while (acc >= Phys.DT && steps < 6) { w.step(pilot?.input(w) ?: c?.poll() ?: 0); acc -= Phys.DT; steps++ }
        if (steps == 6) acc = 0f
        c?.showAction = w.player.power == Player.SPARK
        fpsCount++; fpsTime += realDt
        if (probeEnabled && !com.ngstudio.lanternleap.data.Save.gfxChecked && com.ngstudio.lanternleap.data.Save.graphics == 0 && !paused) {
            probeT += realDt
            if (probeT > 3f) { probeFrames++; probeTime += realDt }
            if (probeT > 13f && probeTime > 0f) {
                val fps = probeFrames / probeTime
                com.ngstudio.lanternleap.data.Save.gfxChecked = true
                if (BuildConfig.DEBUG_TOOLS) Log.i("LanternPerf", "auto-detect: %.1f fps on High".format(fps))
                if (fps < 48f) onSlowDevice?.invoke()
                else android.os.Handler(android.os.Looper.getMainLooper()).post { com.ngstudio.lanternleap.data.Save.saveSettings() }
                probeT = 0f
            }
        }
        if (fpsTime >= 1f) { fpsListener?.invoke(fpsCount); fpsCount = 0; fpsTime = 0f }
        write(w, (acc / Phys.DT).coerceIn(0f, 1f))
        return snap
    }

    fun particles(additive: Boolean): FloatArray = if (additive) partB else partA

    // ------------------------------------------------------------------ snapshot
    private fun write(w: GameWorld, a: Float) {
        val s = snap
        val p = w.player; val sim = p.sim
        val camX = MathX.lerp(w.prevCamX, w.camX, a); val camY = MathX.lerp(w.prevCamY, w.camY, a)
        val zoom = MathX.lerp(w.prevZoom, w.zoom, a)
        val px = MathX.lerp(p.prevX, sim.x, a); val py = MathX.lerp(p.prevY, sim.y, a)
        s[H_PROTO] = PROTOCOL.toFloat(); s[H_STATE] = w.state.toFloat()
        s[H_CAMX] = camX; s[H_CAMY] = camY; s[H_VIEWH] = w.viewH * zoom; s[H_ZOOM] = zoom
        s[H_SHAKEX] = w.shakeX; s[H_SHAKEY] = w.shakeY; s[H_TIME] = time
        s[H_HURT] = if (p.hurtTimer > 0.25f) ((p.hurtTimer - 0.25f) * 1.2f) else 0f
        s[H_LANTERN] = w.lanternRise; s[H_GOALOPEN] = if (w.boss == null || w.bossDefeated) 1f else 0f
        var rad = 0f
        if (w.level.modifiers and Mod.DARK != 0) {
            rad = if (w.level.modifiers and Mod.ECLIPSE_DARK != 0) 4.2f else 5.6f
            if (w.pet?.kind == Pet.PET_FIREFLY) rad += 1.6f
            if (p.comet > 0f) rad += 1.5f
        }
        s[H_DARK] = rad; s[H_LIGHTX] = px; s[H_LIGHTY] = py + 0.6f
        s[H_COMET] = p.comet; s[H_BONUS] = if (w.inBonus) 1f else 0f; s[H_BOSSDEF] = if (w.bossDefeated) 1f else 0f; s[H_WIND] = w.wind
        s[H_LANDY] = if (w.landingY.isNaN()) -999f else w.landingY
        s[H_WEAPON] = w.cfg.weapon.toFloat(); s[H_FIREANIM] = w.fireAnim; s[H_GLOW] = w.glow; s[H_AIM] = w.aim
        s[H_PAUSED] = if (paused) 1f else 0f; s[H_ASPECT] = aspect; s[H_FLOOR] = w.floorRef; s[H_REDUCE] = if (w.cfg.reduceMotion) 1f else 0f
        val b = w.boss
        if (b != null && b.started && bossStartT < 0f) bossStartT = time
        s[H_BOSSINTRO] = if (bossStartT >= 0f) time - bossStartT else -1f

        // player
        val pstate = when (w.state) { GameWorld.DYING -> 1; GameWorld.WON, GameWorld.OVER -> if (w.state == GameWorld.OVER && w.deaths > 0 && w.lanternRise == 0f) 1 else 2; else -> 0 }
        val pose = RufiRig.poseFor(p, time, pstate, a)
        var o = PLAYER
        s[o] = px; s[o + 1] = py; s[o + 2] = sim.facing.toFloat(); s[o + 3] = p.visualScale; s[o + 4] = p.squashX; s[o + 5] = p.squashY
        // blaster: hold the gun arm out in front (tilted with the aim) for a moment after each shot.
        // In the 3D rig a positive arm angle swings the paw forward (negative swings it back, as in the throw wind-up).
        val aiming = w.fireAnim > 0.55f && pstate == 0 && !sim.pounding && p.twirlSpin <= 0f
        s[o + 6] = pose.legA; s[o + 7] = pose.legB; s[o + 8] = if (aiming) 1.45f + w.aim * 0.9f else pose.armA; s[o + 9] = pose.armB; s[o + 10] = pose.lean; s[o + 11] = pose.headTilt
        s[o + 12] = pose.bob; s[o + 13] = pose.tail; s[o + 14] = pose.earA; s[o + 15] = pose.earB
        s[o + 16] = eyeId(pose.eye).toFloat(); s[o + 17] = mouthId(pose.mouth).toFloat(); s[o + 18] = pose.spinX; s[o + 19] = if (pose.glider) 1f else 0f; s[o + 20] = pose.rot
        s[o + 21] = if (p.invuln > 0f && w.state == GameWorld.PLAYING && ((time * 18f).toInt() and 1) == 0) 0f else 1f
        s[o + 22] = p.comet; s[o + 23] = p.power.toFloat(); s[o + 24] = p.growFlash; s[o + 25] = if (sim.inWater) 1f else 0f; s[o + 26] = if (sim.grounded) 1f else 0f
        s[o + 27] = sim.vx; s[o + 28] = sim.vy; s[o + 29] = pstate.toFloat(); s[o + 30] = p.twirlSpin; s[o + 31] = if (sim.pounding) 1f else 0f; s[o + 32] = sim.wallDir.toFloat()
        s[o + 33] = p.throwAnim; s[o + 34] = p.hurtTimer; s[o + 35] = if (p.hasLeaf) 1f else 0f; s[o + 36] = p.invuln; s[o + 37] = p.winAnim
        for (i in 0 until 7) { s[o + 38 + i * 2] = if (p.scarfInit) p.sx[i] else px; s[o + 39 + i * 2] = if (p.scarfInit) p.sy[i] else py + 0.5f }
        s[o + 52] = if (w.landingY.isNaN()) -999f else w.landingY; s[o + 53] = p.idleTime; s[o + 54] = p.expression.toFloat(); s[o + 55] = if (sim.gliding) 1f else 0f

        // pet
        o = PET
        val pet = w.pet
        if (pet != null) { s[o] = pet.kind.toFloat(); s[o + 1] = pet.x; s[o + 2] = pet.y; s[o + 3] = pet.facing.toFloat(); s[o + 4] = pet.t } else { s[o] = 0f }
        // ghost of the best run
        o = GHOST; s[o] = 0f
        w.cfg.ghost?.let { g ->
            val n = g.size / 3
            if (n > 2 && w.state == GameWorld.PLAYING) {
                val f = (w.stepCount / 2f).coerceAtMost(n - 1f)
                val i0 = f.toInt().coerceIn(0, n - 2); val k = f - i0
                s[o] = 1f; s[o + 1] = g[i0 * 3] + (g[i0 * 3 + 3] - g[i0 * 3]) * k; s[o + 2] = g[i0 * 3 + 1] + (g[i0 * 3 + 4] - g[i0 * 3 + 1]) * k
                s[o + 3] = if (g[i0 * 3 + 2] < 0f) -1f else 1f; s[o + 4] = if (abs(g[i0 * 3 + 3] - g[i0 * 3]) > 0.01f) 1f else 0f; s[o + 5] = if (g[i0 * 3 + 4] > g[i0 * 3 + 1] + 0.02f) 1f else 0f
            }
        }

        // entities near the view
        val rangeX = w.viewW * zoom * 0.5f + 5f; val rangeY = w.viewH * zoom * 0.5f + 5f
        var n = 0
        fun near(x: Float, y: Float) = abs(x - camX) < rangeX && abs(y - camY) < rangeY
        fun ent(kind: Int, uid: Int, x: Float, y: Float, facing: Int, a0: Float = 0f, a1: Float = 0f, a2: Float = 0f, a3: Float = 0f, a4: Float = 0f) {
            if (n >= MAX_ENT) return
            val q = ENT0 + n * ENT_STRIDE
            s[q] = kind.toFloat(); s[q + 1] = uid.toFloat(); s[q + 2] = x; s[q + 3] = y; s[q + 4] = facing.toFloat()
            s[q + 5] = a0; s[q + 6] = a1; s[q + 7] = a2; s[q + 8] = a3; s[q + 9] = a4
            n++
        }
        for (e in w.enemies) { if (e.dead && e.squashed <= 0f) continue; val x = MathX.lerp(e.prevX, e.x, a); val y = MathX.lerp(e.prevY, e.y, a); if (!near(x, y)) continue
            ent(K_ENEMY + e.type, e.uid, x, y, e.facing, e.state.toFloat(), e.squashed, e.hurtFlash, if (e.grounded) 1f else 0f,
                (if (e.solidPhase) 1f else 0f) + (if (e.frozen > 0f) 2f else 0f) + (if (e.bubbled > 0f) 4f else 0f) +
                // fractional part: health left after a blaster hit (0 = untouched, no bar)
                (if (e.shotHp < e.maxShotHp - 0.001f) (e.shotHp / e.maxShotHp).coerceIn(0.02f, 0.98f) else 0f)) }
        b?.let { if (!it.dead) ent(K_BOSS + it.kind, it.uid, MathX.lerp(it.prevX, it.x, a), MathX.lerp(it.prevY, it.y, a), it.facing, it.state.toFloat(), it.invuln, it.dying, it.attackAnim, it.hp / it.maxHp.coerceAtLeast(1).toFloat()) }
        for (pk in w.pickups) { val x = MathX.lerp(pk.prevX, pk.x, a); val y = MathX.lerp(pk.prevY, pk.y, a); if (near(x, y)) ent(K_PICKUP + pk.item, pk.uid, x, y, 1, pk.rise) }
        for (pr in w.projectiles) { val x = MathX.lerp(pr.prevX, pr.x, a); val y = MathX.lerp(pr.prevY, pr.y, a); if (near(x, y)) ent(K_PROJ + pr.type, pr.uid, x, y, if (pr.vx < 0) -1 else 1, pr.vx, pr.vy, pr.kind.toFloat()) }
        for (m in w.movers) { val x = MathX.lerp(m.prevX, m.x, a); val y = MathX.lerp(m.prevY, m.y, a); if (near(x, y)) ent(K_MOVER, m.uid, x, y, 1, m.width) }
        for (sp in w.springs) if (near(sp.x, sp.y)) ent(K_SPRING, sp.uid, sp.x, sp.y, 1, sp.squish)
        for (g in w.geysers) if (near(g.x, g.y)) ent(K_GEYSER, g.uid, g.x, g.y, 1, g.pulse)
        for (sw in w.saws) { val x = MathX.lerp(sw.prevX, sw.x, a); val y = MathX.lerp(sw.prevY, sw.y, a); if (near(x, y)) ent(K_SAW, sw.uid, x, y + sw.h / 2, 1) }
        for (r in w.rocks) { val x = MathX.lerp(r.prevX, r.x, a); val y = MathX.lerp(r.prevY, r.y, a); if (near(x, y)) ent(K_ROCK, r.uid, x, y, 1, r.state.toFloat()) }
        for (cp in w.checkpoints) if (near(cp.x, cp.y)) ent(K_CHECKPOINT, cp.uid, cp.x, cp.y, 1, if (cp.lit) 1f else 0f, cp.litT)
        for (g in w.gems) if (!g.dead && near(g.x, g.y)) ent(K_GEM, g.uid, g.x, g.y, 1, g.index.toFloat())
        for (pt in w.portals) if (near(pt.x, pt.y)) ent(K_PORTAL, pt.uid, pt.x, pt.y, 1)
        for (sg in w.signs) if (near(sg.x, sg.y)) ent(K_SIGN, sg.uid, sg.x, sg.y, 1, sg.hint.toFloat(), if (w.nearSign === sg) 1f else 0f)
        for (fc in w.flyCoins) ent(K_FLYCOIN, fc.uid, fc.x, fc.y, 1)
        s[H_NENT] = n.toFloat()

        // tile + coin changes since the last frame
        var q = ENT0 + MAX_ENT * ENT_STRIDE
        var ne = 0
        val tl = w.tiles
        if (tileShadow.size == tl.size) for (k in tl.indices) if (tl[k] != tileShadow[k]) {
            tileShadow[k] = tl[k]
            if (ne < MAX_EVT) { s[q] = EV_TILE.toFloat(); s[q + 1] = k.toFloat(); s[q + 2] = tl[k].toFloat(); q += EVT_STRIDE; ne++ }
        }
        val cn = w.coins
        if (coinShadow.size == cn.size) for (k in cn.indices) if (cn[k] != coinShadow[k]) {
            coinShadow[k] = cn[k]
            if (ne < MAX_EVT) { s[q] = EV_COIN.toFloat(); s[q + 1] = k.toFloat(); s[q + 2] = if (cn[k]) 1f else 0f; q += EVT_STRIDE; ne++ }
        }
        s[H_NEVT] = ne.toFloat()
        // bumping crates / shaking crumble blocks
        q = ENT0 + MAX_ENT * ENT_STRIDE + MAX_EVT * EVT_STRIDE
        var nb = 0
        for ((k, t) in w.bump) { if (nb >= MAX_BUMP) break; s[q] = k.toFloat(); s[q + 1] = sin((0.18f - t) / 0.18f * Math.PI.toFloat()) * 0.22f; s[q + 2] = 0f; q += BUMP_STRIDE; nb++ }
        for ((k, t) in w.crumble) { if (nb >= MAX_BUMP) break; s[q] = k.toFloat(); s[q + 1] = 0f; s[q + 2] = if (t > 0f) sin(t * 80f) * 0.05f else -1f; q += BUMP_STRIDE; nb++ }
        s[H_NBUMP] = nb.toFloat()

        writeParticles(w)
    }

    private fun writeParticles(w: GameWorld) {
        val ps = w.particles
        var na = 0; var nb = 0
        for (i in 0 until ps.n) {
            if (!ps.alive[i]) continue
            val add = ps.additive[i]
            if (add && nb >= PCAP) continue
            if (!add && na >= PCAP) continue
            val buf = if (add) partB else partA
            val o = (if (add) nb++ else na++) * PSTRIDE
            val t = 1f - ps.life[i] / ps.maxLife[i]
            val size = ps.size[i] + (ps.size1[i] - ps.size[i]) * t
            val k = ps.kind[i]
            val z = when (k) { Particles.K_SNOW, Particles.K_RAIN -> (((i * 2654435761L) ushr 8) and 1023) / 1023f * 7f - 4f; else -> if (ps.front[i]) 0.55f else -0.6f }
            buf[o] = size; buf[o + 1] = 0f; buf[o + 2] = 0f; buf[o + 3] = ps.x[i]
            buf[o + 4] = 0f; buf[o + 5] = size; buf[o + 6] = 0f; buf[o + 7] = ps.y[i]
            buf[o + 8] = 0f; buf[o + 9] = 0f; buf[o + 10] = size; buf[o + 11] = z
            val c = ps.color[i]
            val fade = if (t > 0.6f) (1f - t) / 0.4f else 1f
            buf[o + 12] = ((c shr 16) and 255) / 255f; buf[o + 13] = ((c shr 8) and 255) / 255f; buf[o + 14] = (c and 255) / 255f; buf[o + 15] = ((c ushr 24) and 255) / 255f * fade
            buf[o + 16] = k.toFloat(); buf[o + 17] = ps.rot[i]; buf[o + 18] = t; buf[o + 19] = 0f
        }
        snap[H_NPA] = na.toFloat(); snap[H_NPB] = nb.toFloat()
    }

    private fun eyeId(e: String) = when (e) { "open" -> 0; "closed" -> 1; "happy" -> 2; "hurt" -> 3; "focus" -> 4; "wide" -> 5; else -> 0 }
    private fun mouthId(m: String) = when (m) { "smile" -> 0; "open" -> 1; "grit" -> 2; "o" -> 3; else -> 0 }
    @Suppress("unused") private fun unused() = max(0, 0)
}
