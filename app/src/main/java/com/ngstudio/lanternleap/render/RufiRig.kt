package com.ngstudio.lanternleap.render

import com.ngstudio.lanternleap.game.Player
import com.ngstudio.lanternleap.game.RunConfig
import com.ngstudio.lanternleap.physics.Phys
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Look of Rufi (fur + accessories). Built from the selected skin. */
class RufiLook(
    val fur: String = "amber",
    val hat: String? = "goggles",
    val body: String? = "satchel",
    val scarf: Int = 0x22B5A8,
    val patch: Boolean = false,
    val eyeGlow: Boolean = false,
) {
    companion object { fun from(cfg: RunConfig) = RufiLook(cfg.fur, cfg.hat, cfg.bodyAcc, cfg.scarfColor, cfg.patch, cfg.eyeGlow) }
}

class Pose {
    var legA = 0f; var legB = 0f; var armA = 0f; var armB = 0f; var lean = 0f; var headTilt = 0f; var bob = 0f; var tail = 0f
    var earA = 0f; var earB = 0f; var eye = "open"; var mouth = "smile"; var spinX = 1f; var glider = false; var rot = 0f
    fun reset() { legA = 0f; legB = 0f; armA = 0f; armB = 0f; lean = 0f; headTilt = 0f; bob = 0f; tail = 0f; earA = 0f; earB = 0f; eye = "open"; mouth = "smile"; spinX = 1f; glider = false; rot = 0f }
}

/** Rig layout in pixels (128 px / tile), origin = feet centre, y up. Mirrors tools/artforge/rig.js. */
object RufiRig {
    const val SCALE = 0.92f
    private val BACK_LEG = floatArrayOf(-7f, 27f); private val FRONT_LEG = floatArrayOf(6f, 27f)
    private val BODY = floatArrayOf(0f, 22f); private val TAIL = floatArrayOf(-13f, 30f)
    private val BACK_ARM = floatArrayOf(-8f, 60f); private val FRONT_ARM = floatArrayOf(11f, 59f)
    private val NECK = floatArrayOf(4f, 63f); private val SCARF = floatArrayOf(5f, 62f)
    private val EAR_B = floatArrayOf(-24f, 64f); private val EAR_F = floatArrayOf(20f, 67f)
    private val EYE_B = floatArrayOf(-7f, 34f); private val EYE_F = floatArrayOf(22f, 34f)
    private val MOUTH = floatArrayOf(15f, 15f)
    private const val TAIL_REST = -0.05f
    private val HAT_POS = mapOf(
        "goggles" to floatArrayOf(4f, 58f), "hat_ninja" to floatArrayOf(4f, 56f), "hat_astro" to floatArrayOf(4f, 6f), "hat_pirate" to floatArrayOf(4f, 70f),
        "hat_knight" to floatArrayOf(4f, 8f), "hat_robo" to floatArrayOf(6f, 40f), "hat_beanie" to floatArrayOf(4f, 62f), "hat_wizard" to floatArrayOf(2f, 66f),
        "hat_samurai" to floatArrayOf(4f, 64f), "hat_hero" to floatArrayOf(8f, 36f), "hat_crown" to floatArrayOf(4f, 70f), "eyepatch" to floatArrayOf(22f, 36f),
    )

    private val pose = Pose()
    private val dark = Col.gray(0.72f)

    /** Compute a pose from gameplay state. */
    fun poseFor(p: Player, time: Float, state: Int, alpha: Float = 1f): Pose {
        val s = p.sim
        val o = pose; o.reset()
        val speed = abs(s.vx)
        when {
            state == 1 -> { // dying
                o.eye = "hurt"; o.mouth = "grit"; o.armA = -2.6f; o.armB = -2.4f; o.legA = 0.4f; o.legB = -0.4f; o.rot = p.deadAnim * 3f
            }
            state == 2 -> { // winning
                val b = abs(sin(p.winAnim * 6f))
                o.eye = "happy"; o.mouth = "open"; o.armA = -2.6f + sin(p.winAnim * 12f) * 0.5f; o.armB = -2.3f; o.bob = b * 6f; o.tail = sin(p.winAnim * 8f) * 0.3f
                o.earA = 0.2f; o.earB = 0.2f
            }
            s.inWater -> {
                val ph = time * 7f
                o.armA = -1.2f + sin(ph) * 1.1f; o.armB = -1.2f - sin(ph) * 1.1f; o.legA = sin(ph + 1f) * 0.6f; o.legB = -o.legA
                o.lean = -0.25f; o.tail = sin(ph * 0.5f) * 0.3f; o.eye = "focus"; o.mouth = "o"
            }
            s.wallDir != 0 && !s.grounded -> {
                o.armA = -2.6f; o.armB = -2.2f; o.legA = 0.5f; o.legB = 0.2f; o.lean = 0.12f; o.eye = "focus"; o.mouth = "grit"; o.tail = -0.3f
            }
            !s.grounded -> {
                if (s.gliding) { o.glider = true; o.armA = -2.9f; o.armB = -2.9f; o.legA = 0.25f; o.legB = -0.25f; o.tail = -0.35f; o.eye = "happy"; o.mouth = "open"; o.earA = -0.3f; o.earB = -0.3f }
                else if (s.pounding) { o.armA = 0.6f; o.armB = 0.6f; o.legA = 0.9f; o.legB = 0.9f; o.eye = "focus"; o.mouth = "grit"; o.tail = 0.6f }
                else if (s.vy > 2f) { o.legA = 0.55f; o.legB = -0.25f; o.armA = -2.4f; o.armB = -2.0f; o.lean = 0.05f; o.tail = 0.5f; o.eye = "focus"; o.mouth = "open"; o.earA = 0.3f; o.earB = 0.3f }
                else { val f = (-s.vy / 15f).coerceIn(0f, 1f); o.legA = -0.3f; o.legB = 0.3f; o.armA = 1.2f + f * 0.5f; o.armB = 1.4f + f * 0.5f; o.tail = -0.2f - f * 0.3f; o.eye = if (f > 0.6f) "wide" else "open"; o.mouth = if (f > 0.6f) "o" else "smile"; o.earA = -0.4f * f; o.earB = -0.4f * f }
                if (p.twirlSpin > 0f) { val k = 1f - p.twirlSpin / Phys.TWIRL_TIME; o.spinX = cos(k * 6.2832f); o.tail = 0.8f; o.armA = -1.6f; o.armB = -1.6f; o.eye = "happy" }
            }
            speed > 0.4f -> {
                val ph = p.runPhase
                val k = (speed / Phys.RUN_MAX).coerceIn(0.3f, 1f)
                o.legA = sin(ph) * 0.85f * k; o.legB = -o.legA
                o.armA = -sin(ph) * 0.9f * k; o.armB = -o.armA
                o.bob = abs(cos(ph)) * 3.5f * k; o.lean = -0.1f * k; o.tail = sin(ph * 0.5f) * 0.12f + 0.1f * k
                o.earA = -0.15f * k; o.earB = -0.15f * k
            }
            else -> {
                val br = sin(time * 2.2f)
                o.bob = br * 1.1f; o.armA = 0.1f + br * 0.05f; o.armB = -0.05f; o.tail = sin(time * 1.4f) * 0.12f; o.earA = sin(time * 1.1f) * 0.06f
                if (p.idleTime > 4f) { val lookPh = ((p.idleTime - 4f) % 6f); if (lookPh < 1.2f) o.headTilt = 0.12f; if (lookPh in 3f..3.6f) { o.eye = "closed"; o.mouth = "o"; o.armA = -2.6f } }
            }
        }
        if (p.throwAnim > 0f) o.armA = -1.5f
        if (p.hurtTimer > 0f || p.expression == Player.EXPR_HURT) { o.eye = "hurt"; o.mouth = "grit" }
        else if (p.expression == Player.EXPR_HAPPY && state == 0) { o.eye = "happy"; o.mouth = "open" }
        if (p.blink > 0f && o.eye == "open") o.eye = "closed"
        return o
    }

    private val gp = Pose()
    fun ghostPose(time: Float, moving: Boolean, rising: Boolean): Pose {
        gp.reset()
        if (rising) { gp.legA = 0.5f; gp.legB = -0.2f; gp.armA = -2.4f; gp.armB = -2f }
        else if (moving) { val ph = time * 11f; gp.legA = sin(ph) * 0.8f; gp.legB = -gp.legA; gp.armA = -sin(ph) * 0.9f; gp.armB = -gp.armA; gp.bob = abs(cos(ph)) * 3f }
        return gp
    }

    /**
     * Draw Rufi at feet position (x, y) world units. dir = facing (+1 right, -1 left).
     */
    fun draw(b: Batch, atlas: Atlas, look: RufiLook, pose: Pose, x: Float, y: Float, dir: Int, scale: Float, squashX: Float, squashY: Float,
             tint: Float = Col.WHITE, scarf: Player? = null, time: Float = 0f) {
        val pre = if (look.fur.startsWith("an_")) "${look.fur}_" else "rufi_${look.fur}_"
        val flip = dir < 0
        val k = SCALE * scale * PX
        val sx = k * squashX * pose.spinX
        val sy = k * squashY
        val rotAll = pose.rot
        val cr = cos(rotAll); val srt = sin(rotAll)
        fun wx(lx: Float, ly: Float): Float { val ax = lx * (if (flip) -1f else 1f); return x + (ax * cr - ly * srt) * sx }
        fun wy(lx: Float, ly: Float): Float { val ax = lx * (if (flip) -1f else 1f); return y + (ax * srt + ly * cr) * sy }
        val mirror = flip xor (pose.spinX < 0f)
        fun part(name: String, lx: Float, ly: Float, rot: Float, color: Float = tint, partScale: Float = 1f) {
            val r = atlas[name] ?: return
            val rr = (if (flip) -rot else rot) + rotAll
            b.draw(r, wx(lx, ly), wy(lx, ly), partScale * squashX * abs(pose.spinX) * SCALE * scale, partScale * squashY * SCALE * scale, rr, color, mirror)
        }
        val bob = pose.bob

        // scarf ribbon (behind everything) in world space
        if (scarf != null && scarf.scarfInit) {
            val c = Col.rgb(look.scarf); val c2 = Col.rgb(Col.lerpHex(look.scarf, 0x000000, 0.25f))
            b.ribbon(scarf.sx, scarf.sy, scarf.scarfN, 0.16f * scale, 0.06f * scale, c, c2)
        }
        part(pre + "tail", TAIL[0], TAIL[1] + bob, TAIL_REST + pose.tail)
        part(pre + "leg", BACK_LEG[0], BACK_LEG[1] + bob * 0.3f, pose.legB, mulTint(tint, dark))
        part(pre + "arm", BACK_ARM[0], BACK_ARM[1] + bob, pose.armB, mulTint(tint, dark))
        part(pre + "leg", FRONT_LEG[0], FRONT_LEG[1] + bob * 0.3f, pose.legA)
        part(pre + "body", BODY[0], BODY[1] + bob, pose.lean)
        look.body?.let { part("rufi_$it", BODY[0], BODY[1] + bob, pose.lean) }
        part("rufi_scarf_knot", SCARF[0], SCARF[1] + bob, pose.lean, Col.rgb(look.scarf))

        // head group: children placed in head-local space rotated by headTilt
        val ht = pose.headTilt
        val hc = cos(ht); val hs = sin(ht)
        val nx = NECK[0]; val ny = NECK[1] + bob
        fun hp(name: String, lx: Float, ly: Float, rot: Float, color: Float = tint, ps: Float = 1f) {
            part(name, nx + lx * hc - ly * hs, ny + lx * hs + ly * hc, ht + rot, color, ps)
        }
        hp(pre + "ear", EAR_B[0], EAR_B[1], 0.28f + pose.earB, mulTint(tint, Col.gray(0.82f)))
        hp(pre + "head", 0f, 0f, 0f)
        hp(pre + "ear", EAR_F[0], EAR_F[1], -0.22f + pose.earA)
        val eyeName = if (look.eyeGlow && pose.eye == "open") "rufi_eye_glow" else "rufi_eye_${pose.eye}"
        hp(eyeName, EYE_B[0], EYE_B[1], 0f, tint, 0.92f)
        hp(eyeName, EYE_F[0], EYE_F[1], 0f)
        hp("rufi_mouth_${pose.mouth}", MOUTH[0], MOUTH[1], 0f)
        look.hat?.let { h -> HAT_POS[h]?.let { pos -> hp("rufi_$h", pos[0], pos[1], 0f) } }
        if (look.patch) HAT_POS["eyepatch"]?.let { hp("rufi_eyepatch", it[0], it[1], 0f) }
        if (scarf != null && scarf.big) hp("rufi_sprout", 6f, 78f, sin(time * 3f) * 0.15f)
        part(pre + "arm", FRONT_ARM[0], FRONT_ARM[1] + bob, pose.armA)
        if (pose.glider) part("rufi_glider_leaf", 2f, 120f, 0f)
    }

    private fun mulTint(a: Float, b: Float): Float {
        val ai = a.toRawBits(); val bi = b.toRawBits()
        fun ch(s: Int) = (((ai ushr s) and 255) * ((bi ushr s) and 255) / 255)
        return Float.fromBits(((ch(24) shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)) and 0xFEFFFFFF.toInt())
    }
}
