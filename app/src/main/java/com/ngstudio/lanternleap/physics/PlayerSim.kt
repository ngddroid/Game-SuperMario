package com.ngstudio.lanternleap.physics

import com.ngstudio.lanternleap.core.MathX
import com.ngstudio.lanternleap.level.Liquid
import com.ngstudio.lanternleap.level.T
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sign

/**
 * Deterministic platformer body + controller. Position (x, y) is the bottom-centre of the hitbox.
 * Used by the real game and by the level validator, so "reachable" means the same thing in both.
 */
class PlayerSim {
    var x = 0f; var y = 0f
    var vx = 0f; var vy = 0f
    var w = Phys.SMALL_W; var h = Phys.SMALL_H
    var facing = 1
    var grounded = false
    var groundTile = T.EMPTY
    var groundTx = 0; var groundTy = 0
    var coyote = 0f
    var buffer = 0f
    var jumping = false
    var jumpCut = false
    var noCut = false        // springs/bounces: full rise even without holding jump
    var twirlAvailable = true
    var twirlTimer = 0f
    var wallDir = 0
    var wallCoyote = 0f
    var lastWallDir = 0
    var wallLock = 0f
    var inWater = false
    var lastInWater = false
    var canWallJump = false
    var canGlide = false
    var canTwirl = true
    var gliding = false
    var pounding = false
    var external = 0f          // horizontal push (wind), tiles/s^2
    var airTime = 0f

    // results of the last step
    var events = 0
    var bumpTx = 0; var bumpTy = 0
    var touchedHazard = false
    var hitWallX = 0

    fun setSize(nw: Float, nh: Float) { w = nw; h = nh }

    fun reset(px: Float, py: Float) {
        x = px; y = py; vx = 0f; vy = 0f; grounded = false; coyote = 0f; buffer = 0f
        jumping = false; jumpCut = false; twirlAvailable = true; twirlTimer = 0f; wallDir = 0; wallCoyote = 0f; lastWallDir = 0; wallLock = 0f
        inWater = false; lastInWater = false; gliding = false; pounding = false; airTime = 0f
    }

    fun copyFrom(o: PlayerSim) {
        x = o.x; y = o.y; vx = o.vx; vy = o.vy; w = o.w; h = o.h; facing = o.facing; grounded = o.grounded
        groundTile = o.groundTile; coyote = o.coyote; buffer = o.buffer; jumping = o.jumping; jumpCut = o.jumpCut
        twirlAvailable = o.twirlAvailable; twirlTimer = o.twirlTimer; wallDir = o.wallDir; wallCoyote = o.wallCoyote; lastWallDir = o.lastWallDir; wallLock = o.wallLock
        inWater = o.inWater; canWallJump = o.canWallJump; canGlide = o.canGlide; canTwirl = o.canTwirl
    }

    /** Force a vertical launch (spring, stomp bounce, bounce pad). */
    fun launch(v: Float) {
        vy = v; grounded = false; coyote = 0f; jumping = true; jumpCut = false; noCut = true
        twirlAvailable = true; twirlTimer = 0f; pounding = false
    }

    fun step(inp: Int, map: CollisionMap) {
        events = 0; touchedHazard = false; hitWallX = 0
        val dt = Phys.DT
        val left = inp and In.LEFT != 0
        val right = inp and In.RIGHT != 0
        val jumpHeld = inp and In.JUMP != 0
        val jumpPressed = inp and In.JUMP_PRESSED != 0
        val dir = (if (right) 1 else 0) - (if (left) 1 else 0)

        buffer = if (jumpPressed) Phys.BUFFER else max(0f, buffer - dt)

        lastInWater = inWater
        inWater = map.liquidAt(floor(x).toInt(), floor(y + h * 0.5f).toInt()) == Liquid.WATER
        if (inWater && !lastInWater) { vy *= 0.35f; events = events or EV_SPLASH; pounding = false }

        // ---- horizontal ----
        if (wallLock > 0f) {
            wallLock -= dt
        } else {
            val maxSpd = if (inWater) Phys.SWIM_MAX else Phys.RUN_MAX
            val target = dir * maxSpd
            val ice = grounded && groundTile == T.ICE
            val accel = when {
                ice -> Phys.ICE_ACCEL
                grounded -> if (dir != 0 && vx != 0f && sign(vx).toInt() != dir) Phys.RUN_TURN else Phys.RUN_ACCEL
                else -> Phys.AIR_ACCEL
            }
            val fric = when { ice -> Phys.ICE_FRICTION; grounded -> Phys.RUN_FRICTION; else -> Phys.AIR_FRICTION }
            vx = if (dir != 0) MathX.approach(vx, target, accel * dt) else MathX.approach(vx, 0f, fric * dt)
        }
        if (dir != 0 && wallLock <= 0f) facing = dir
        if (external != 0f && !grounded) vx += external * dt
        else if (external != 0f) vx += external * 0.4f * dt

        var carry = 0f
        if (grounded) {
            if (groundTile == T.CONV_L) carry = -Phys.CONVEYOR_V
            else if (groundTile == T.CONV_R) carry = Phys.CONVEYOR_V
        }

        // ---- vertical ----
        gliding = false
        if (inWater) {
            vy -= Phys.SWIM_GRAVITY * dt
            vy = max(vy, -Phys.SWIM_TERMINAL)
            if (jumpPressed) {
                // leaving the surface gives a strong hop, otherwise a swim stroke
                val nearSurface = map.liquidAt(floor(x).toInt(), floor(y + h + 0.35f).toInt()) != Liquid.WATER
                vy = if (nearSurface) Phys.WATER_EXIT_V else Phys.SWIM_STROKE
                if (nearSurface) { jumping = true; jumpCut = false }
                events = events or EV_SWIM
            }
            twirlAvailable = true
        } else {
            val canGroundJump = grounded || coyote > 0f
            val wallJumpDir = if (wallDir != 0) wallDir else if (wallCoyote > 0f) lastWallDir else 0
            if (buffer > 0f && canGroundJump) {
                vy = Phys.JUMP_V; jumping = true; jumpCut = false; noCut = false
                buffer = 0f; coyote = 0f; grounded = false; pounding = false
                events = events or EV_JUMP
            } else if (buffer > 0f && canWallJump && wallJumpDir != 0 && !grounded) {
                vy = Phys.WALL_JUMP_VY; vx = -wallJumpDir * Phys.WALL_JUMP_VX
                wallLock = Phys.WALL_JUMP_LOCK; facing = -wallJumpDir
                buffer = 0f; jumping = true; jumpCut = false; twirlAvailable = true; pounding = false
                events = events or EV_WALLJUMP
                wallDir = 0; wallCoyote = 0f; lastWallDir = 0
            } else if (jumpPressed && !grounded && coyote <= 0f && pounding) {
                // Cancel a ground pound mid-air: transition into a twirl if available, or arrest the dive
                pounding = false; buffer = 0f
                if (twirlAvailable && canTwirl) {
                    vy = max(vy, Phys.TWIRL_V); twirlTimer = Phys.TWIRL_TIME; twirlAvailable = false
                    jumping = false; jumpCut = true; noCut = false
                    events = events or EV_TWIRL
                } else {
                    vy = max(vy, -4f)
                }
            } else if (jumpPressed && !grounded && coyote <= 0f && twirlAvailable && canTwirl) {
                vy = max(vy, Phys.TWIRL_V); twirlTimer = Phys.TWIRL_TIME; twirlAvailable = false
                jumping = false; jumpCut = true; noCut = false; buffer = 0f
                events = events or EV_TWIRL
            }

            var g = if (vy > 0f && jumping && (jumpHeld || noCut) && !jumpCut) Phys.G_UP else Phys.G_DOWN
            if (vy > 0f && jumping && !jumpHeld && !jumpCut && !noCut) { vy *= Phys.JUMP_CUT; jumpCut = true }
            if (abs(vy) < Phys.APEX_THRESHOLD && jumpHeld && jumping) g *= Phys.APEX_GRAVITY_MUL
            if (twirlTimer > 0f) { g *= Phys.TWIRL_GRAVITY_MUL; twirlTimer -= dt }
            vy -= g * dt
            var term = Phys.TERMINAL
            if (pounding) term = Phys.POUND_V
            if (canGlide && jumpHeld && vy < 0f && twirlTimer <= 0f && !pounding) { term = Phys.GLIDE_FALL; gliding = true }
            if (wallDir != 0 && vy < 0f && canWallJump) term = min(term, Phys.WALL_SLIDE_MAX)
            vy = max(vy, -term)
            if (vy <= 0f) { jumping = false; noCut = false }
        }

        val wasGrounded = grounded
        moveX((vx + carry) * dt, map)
        moveY(vy * dt, map)

        if (grounded) {
            coyote = Phys.COYOTE; twirlAvailable = true; twirlTimer = 0f; airTime = 0f
            if (!wasGrounded) { events = events or EV_LAND; if (pounding) { events = events or EV_POUND_LAND; pounding = false } }
        } else {
            if (wasGrounded && !jumping) coyote = Phys.COYOTE
            coyote = max(0f, coyote - dt)
            airTime += dt
        }

        // wall contact (for slide + wall jump + wall coyote grace window)
        wallDir = 0
        if (!grounded && canWallJump && dir != 0 && !inWater) {
            val probeX = if (dir > 0) x + w / 2 + 0.04f else x - w / 2 - 0.04f
            val tx = floor(probeX).toInt()
            val ty0 = floor(y + 0.2f).toInt(); val ty1 = floor(y + h - 0.2f).toInt()
            var touching = true
            for (ty in ty0..ty1) if (!solidAt(map, tx, ty)) { touching = false; break }
            if (touching) wallDir = dir
        }
        if (wallDir != 0) {
            lastWallDir = wallDir
            wallCoyote = Phys.WALL_COYOTE
        } else if (grounded || inWater) {
            wallCoyote = 0f
            lastWallDir = 0
        } else {
            wallCoyote = max(0f, wallCoyote - dt)
        }
    }

    private fun solidAt(map: CollisionMap, tx: Int, ty: Int): Boolean {
        val t = map.tileAt(tx, ty)
        return T.solid(t)
    }

    private fun moveX(dx: Float, map: CollisionMap) {
        if (dx == 0f) return
        var nx = x + dx
        val ty0 = floor(y + 0.02f).toInt()
        val ty1 = floor(y + h - 0.02f).toInt()
        if (dx > 0f) {
            val tx = floor(nx + w / 2).toInt()
            for (ty in ty0..ty1) {
                val t = map.tileAt(tx, ty)
                if (T.solid(t)) {
                    if (T.hazard(t)) touchedHazard = true
                    nx = tx - w / 2 - Phys.EPS; vx = min(vx, 0f); hitWallX = 1; break
                }
            }
        } else {
            val tx = floor(nx - w / 2).toInt()
            for (ty in ty0..ty1) {
                val t = map.tileAt(tx, ty)
                if (T.solid(t)) {
                    if (T.hazard(t)) touchedHazard = true
                    nx = tx + 1 + w / 2 + Phys.EPS; vx = max(vx, 0f); hitWallX = -1; break
                }
            }
        }
        x = nx
    }

    private fun moveY(dy: Float, map: CollisionMap) {
        grounded = false
        if (dy == 0f) return
        var ny = y + dy
        val tx0 = floor(x - w / 2 + 0.02f).toInt()
        val tx1 = floor(x + w / 2 - 0.02f).toInt()
        if (dy < 0f) {
            val ty = floor(ny).toInt()
            var landed = false
            var bestT = T.EMPTY; var bestTx = 0; var bestDist = 99f
            for (tx in tx0..tx1) {
                val t = map.tileAt(tx, ty)
                val oneWay = t == T.ONEWAY && y >= ty + 1 - 0.02f
                if (T.solid(t) || oneWay) {
                    landed = true
                    val d = abs(tx + 0.5f - x)
                    if (d < bestDist) { bestDist = d; bestT = t; bestTx = tx }
                }
            }
            if (landed) {
                ny = ty + 1f; vy = 0f; grounded = true; groundTile = bestT; groundTx = bestTx; groundTy = ty
                if (bestT == T.SPIKE) touchedHazard = true
                else for (tx in tx0..tx1) if (map.tileAt(tx, ty) == T.SPIKE && abs(tx + 0.5f - x) < 0.5f + w / 2 - 0.15f) touchedHazard = true
                if (bestT == T.BOUNCE) events = events or EV_BOUNCE_PAD
            }
        } else {
            val ty = floor(ny + h).toInt()
            var leftBlocked = false; var rightBlocked = false; var anyBlocked = false
            var hitTx = tx0; var hitDist = 99f
            for (tx in tx0..tx1) {
                val t = map.tileAt(tx, ty)
                if (T.solid(t)) {
                    anyBlocked = true
                    if (tx == tx0) leftBlocked = true
                    if (tx == tx1) rightBlocked = true
                    val d = abs(tx + 0.5f - x)
                    if (d < hitDist) { hitDist = d; hitTx = tx }
                    if (t == T.SPIKE_DOWN) touchedHazard = true
                }
            }
            if (anyBlocked) {
                var corrected = false
                if (tx0 != tx1 && leftBlocked != rightBlocked) {
                    if (rightBlocked) {
                        val overlap = (x + w / 2) - tx1
                        if (overlap <= Phys.CORNER && !blockedRow(map, x - overlap - Phys.EPS * 4, ty)) { x -= overlap + Phys.EPS * 4; corrected = true }
                    } else {
                        val overlap = (tx0 + 1) - (x - w / 2)
                        if (overlap <= Phys.CORNER && !blockedRow(map, x + overlap + Phys.EPS * 4, ty)) { x += overlap + Phys.EPS * 4; corrected = true }
                    }
                }
                if (!corrected) {
                    ny = ty - h - Phys.EPS; vy = 0f; jumping = false; jumpCut = true
                    bumpTx = hitTx; bumpTy = ty
                    events = events or EV_BUMP
                }
            }
        }
        y = ny
    }

    private fun blockedRow(map: CollisionMap, cx: Float, ty: Int): Boolean {
        val a = floor(cx - w / 2 + 0.02f).toInt(); val b = floor(cx + w / 2 - 0.02f).toInt()
        for (tx in a..b) if (T.solid(map.tileAt(tx, ty))) return true
        return false
    }

    companion object {
        const val EV_JUMP = 1
        const val EV_LAND = 2
        const val EV_TWIRL = 4
        const val EV_WALLJUMP = 8
        const val EV_BUMP = 16
        const val EV_SWIM = 32
        const val EV_SPLASH = 64
        const val EV_BOUNCE_PAD = 128
        const val EV_POUND_LAND = 256
    }
}
