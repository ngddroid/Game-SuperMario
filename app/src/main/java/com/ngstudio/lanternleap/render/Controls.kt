package com.ngstudio.lanternleap.render

import android.view.KeyEvent
import android.view.MotionEvent
import com.ngstudio.lanternleap.physics.In
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.hypot

/** User control settings. */
data class ControlPrefs(
    val scale: Float = 1f,       // 0.7 .. 1.4
    val opacity: Float = 0.65f,  // 0.2 .. 1
    val leftHanded: Boolean = false,
    val oneThumb: Boolean = false,
    val haptics: Boolean = true,
    val positions: FloatArray? = null, // custom centres as screen fractions: lx, ly, rx, ry, jx, jy, ax, ay[, fx, fy]
)

/**
 * Multi-touch on-screen controls. Touches arrive on the UI thread; the game thread reads [held] and
 * consumes press counters, so even a tap shorter than one frame registers as a jump.
 */
class TouchControls {
    @Volatile var prefs = ControlPrefs()
    @Volatile var screenW = 1f; @Volatile var screenH = 1f
    @Volatile var enabled = true
    @Volatile var showAction = false   // throw (spark) vs pound icon
    @Volatile var showFire = true      // FIRE only while Rufi is powered up and carries the blaster
    private val pointerBtn = HashMap<Int, Int>()
    private val heldBits = AtomicInteger(0)
    private val keyBits = AtomicInteger(0)
    private val jumpPresses = AtomicInteger(0)
    private val actionPresses = AtomicInteger(0)
    private val firePresses = AtomicInteger(0)
    private var lastJumpHeld = false

    // layout (pixels, origin top-left as in MotionEvent)
    var rLeft = FloatArray(3); var rRight = FloatArray(3); var rJump = FloatArray(3); var rAction = FloatArray(3); var rFire = FloatArray(3)

    fun layout(w: Int, h: Int) {
        screenW = w.toFloat(); screenH = h.toFloat()
        val p = prefs
        val d = h * 0.22f * p.scale                 // button diameter (~80 dp on phones)
        val m = h * 0.05f
        val by = h - m - d / 2
        var lx1 = m + d / 2 + w * 0.01f; var lx2 = lx1 + d * 1.12f
        var jx = w - m - d / 2 - w * 0.01f; var ax = jx - d * 1.05f; val ay = by - d * 0.55f
        var fx = jx - d * 0.12f; val fy = by - d * 1.28f
        if (p.leftHanded) { lx1 = w - lx1; lx2 = w - lx2; jx = w - jx; ax = w - ax; fx = w - fx; val t = lx1; lx1 = lx2; lx2 = t }
        rLeft = floatArrayOf(lx1, by, d / 2); rRight = floatArrayOf(lx2, by, d / 2)
        rJump = floatArrayOf(jx, by, d / 2 * 1.08f); rAction = floatArrayOf(ax, ay, d / 2 * 0.85f); rFire = floatArrayOf(fx, fy, d / 2 * 0.85f)
        p.positions?.let { q ->
            rLeft = floatArrayOf(q[0] * w, q[1] * h, d / 2); rRight = floatArrayOf(q[2] * w, q[3] * h, d / 2)
            rJump = floatArrayOf(q[4] * w, q[5] * h, d / 2 * 1.08f); rAction = floatArrayOf(q[6] * w, q[7] * h, d / 2 * 0.85f)
            if (q.size >= 10) rFire = floatArrayOf(q[8] * w, q[9] * h, d / 2 * 0.85f)   // older 4-button layouts keep the default FIRE spot
        }
    }

    private fun hit(x: Float, y: Float): Int {
        val p = prefs
        if (p.oneThumb) return if ((x > screenW / 2) xor p.leftHanded) (if (y < screenH * 0.4f) BTN_FIRE else BTN_JUMP) else if (y < screenH * 0.5f) BTN_ACTION else BTN_BRAKE
        if (p.positions != null) {
            // custom layout: nearest button within a generous radius
            var best = 0; var bd = Float.MAX_VALUE
            for ((id, r) in listOf(BTN_LEFT to rLeft, BTN_RIGHT to rRight, BTN_JUMP to rJump, BTN_ACTION to rAction, BTN_FIRE to rFire)) {
                val dd = hypot(x - r[0], y - r[1]) / r[2]
                if (dd < bd) { bd = dd; best = id }
            }
            return if (bd < 1.9f) best else 0
        }
        // generous zones: the whole lower-left / lower-right quadrants
        val leftSide = (x < screenW * 0.5f) xor p.leftHanded
        if (leftSide) {
            val split = (rLeft[0] + rRight[0]) / 2
            return if ((x < split) xor p.leftHanded) BTN_LEFT else BTN_RIGHT
        }
        if (hypot(x - rAction[0], y - rAction[1]) < rAction[2] * 1.25f) return BTN_ACTION
        if (hypot(x - rFire[0], y - rFire[1]) < rFire[2] * 1.3f) return BTN_FIRE
        return BTN_JUMP
    }

    fun onTouch(e: MotionEvent): Boolean {
        if (!enabled) { pointerBtn.clear(); heldBits.set(0); return true }
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                val i = e.actionIndex; val btn = hit(e.getX(i), e.getY(i))
                pointerBtn[e.getPointerId(i)] = btn
                if (btn == BTN_JUMP) jumpPresses.incrementAndGet()
                if (btn == BTN_ACTION) actionPresses.incrementAndGet()
                if (btn == BTN_FIRE) firePresses.incrementAndGet()
            }
            MotionEvent.ACTION_MOVE -> {
                val p = prefs
                for (i in 0 until e.pointerCount) {
                    val id = e.getPointerId(i); val old = pointerBtn[id] ?: continue
                    val x = e.getX(i); val y = e.getY(i)
                    if (old == BTN_LEFT || old == BTN_RIGHT) {
                        val nb = hit(x, y)
                        if (nb == BTN_LEFT || nb == BTN_RIGHT) pointerBtn[id] = nb
                    } else if (!p.oneThumb && (old == BTN_JUMP || old == BTN_ACTION || old == BTN_FIRE)) {
                        var nb = hit(x, y)
                        // In the default layout, only slide back onto Jump when inside Jump's own generous zone
                        // so small thumb drift near Fire/Action doesn't trigger an accidental jump.
                        if (nb == BTN_JUMP && p.positions == null && hypot(x - rJump[0], y - rJump[1]) > rJump[2] * 1.45f) {
                            nb = old
                        }
                        if (nb != old && (nb == BTN_JUMP || nb == BTN_ACTION || nb == BTN_FIRE)) {
                            pointerBtn[id] = nb
                            if (nb == BTN_JUMP) jumpPresses.incrementAndGet()
                            else if (nb == BTN_ACTION) actionPresses.incrementAndGet()
                            else if (nb == BTN_FIRE) firePresses.incrementAndGet()
                            if (p.haptics) com.ngstudio.lanternleap.game.Haptics.pulse(8)
                        }
                    }
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> pointerBtn.remove(e.getPointerId(e.actionIndex))
            MotionEvent.ACTION_CANCEL -> pointerBtn.clear()
        }
        var bits = 0
        for (b in pointerBtn.values) bits = bits or when (b) { BTN_LEFT -> In.LEFT; BTN_RIGHT -> In.RIGHT; BTN_JUMP -> In.JUMP; BTN_ACTION -> In.ACTION; BTN_FIRE -> In.FIRE; BTN_BRAKE -> In.DOWN; else -> 0 }
        heldBits.set(bits)
        return true
    }

    fun onKey(code: Int, down: Boolean): Boolean {
        // controller Start / keyboard Esc or P pause the game
        if (code == KeyEvent.KEYCODE_BUTTON_START || code == KeyEvent.KEYCODE_ESCAPE || code == KeyEvent.KEYCODE_P) { if (down) InputRouter.onPause?.invoke(); return true }
        val bit = when (code) {
            KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_A -> In.LEFT
            KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_D -> In.RIGHT
            KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_SPACE, KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_W -> In.JUMP
            KeyEvent.KEYCODE_BUTTON_B, KeyEvent.KEYCODE_BUTTON_X, KeyEvent.KEYCODE_SHIFT_LEFT, KeyEvent.KEYCODE_J -> In.ACTION
            KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_S -> In.DOWN   // look down
            KeyEvent.KEYCODE_BUTTON_Y, KeyEvent.KEYCODE_BUTTON_R1, KeyEvent.KEYCODE_BUTTON_R2, KeyEvent.KEYCODE_K, KeyEvent.KEYCODE_L -> In.FIRE
            else -> return false
        }
        if (down) {
            val was = keyBits.get() and bit != 0
            keyBits.updateAndGet { it or bit }
            if (!was && bit == In.JUMP) jumpPresses.incrementAndGet()
            if (!was && bit == In.ACTION) actionPresses.incrementAndGet()
            if (!was && bit == In.FIRE) firePresses.incrementAndGet()
        } else keyBits.updateAndGet { it and bit.inv() }
        return true
    }

    /** Called once per fixed step on the game thread. */
    fun poll(): Int {
        var bits = heldBits.get() or keyBits.get()
        if (prefs.oneThumb) {
            val braking = bits and In.DOWN != 0
            bits = bits and In.DOWN.inv()
            if (!braking) bits = bits or In.RIGHT
        }
        if (jumpPresses.get() > 0) { jumpPresses.decrementAndGet(); bits = bits or In.JUMP_PRESSED or In.JUMP }
        if (actionPresses.get() > 0) { actionPresses.decrementAndGet(); bits = bits or In.ACTION_PRESSED }
        if (firePresses.get() > 0) { firePresses.decrementAndGet(); bits = bits or In.FIRE_PRESSED }
        lastJumpHeld = bits and In.JUMP != 0
        return bits
    }

    /** Buttons currently held (In.* bits), for drawing pressed states. */
    fun heldMask(): Int = heldBits.get() or keyBits.get()

    fun reset() { pointerBtn.clear(); heldBits.set(0); keyBits.set(0); jumpPresses.set(0); actionPresses.set(0); firePresses.set(0) }

    /** Draw buttons in screen pixel space (ortho 0..W, 0..H with y up). */
    fun draw(b: Batch, main: Atlas) {
        if (!enabled) return
        val p = prefs
        val held = heldBits.get() or keyBits.get()
        fun btn(name: String, r: FloatArray, on: Boolean) {
            val reg = main[name] ?: return
            val s = (r[2] * 2f) / reg.w * if (on) 0.92f else 1f
            b.draw(reg, r[0], screenH - r[1], s, s, 0f, Col.white(if (on) (p.opacity + 0.25f).coerceAtMost(1f) else p.opacity), pxScale = 1f)
        }
        if (p.oneThumb) return
        btn("btn_left", rLeft, held and In.LEFT != 0)
        btn("btn_right", rRight, held and In.RIGHT != 0)
        btn("btn_jump", rJump, held and In.JUMP != 0)
        btn(if (showAction) "btn_throw" else "btn_pound", rAction, held and In.ACTION != 0)
        if (showFire) btn("btn_throw", rFire, held and In.FIRE != 0)
    }

    companion object { const val BTN_LEFT = 1; const val BTN_RIGHT = 2; const val BTN_JUMP = 3; const val BTN_ACTION = 4; const val BTN_BRAKE = 5; const val BTN_FIRE = 6 }
}

/** Routes hardware keys / gamepad to the active game screen. */
object InputRouter { @Volatile var controls: TouchControls? = null; @Volatile var onPause: (() -> Unit)? = null }
