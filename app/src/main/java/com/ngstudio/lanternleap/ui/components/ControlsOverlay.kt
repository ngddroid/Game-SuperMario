package com.ngstudio.lanternleap.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import com.ngstudio.lanternleap.data.Weapons
import com.ngstudio.lanternleap.game.Player
import com.ngstudio.lanternleap.physics.In
import com.ngstudio.lanternleap.render.TouchControls

/**
 * On-screen buttons for the 3D renderer (the Classic renderer draws its own in GL). Vector-drawn, so they stay
 * crisp at any button size; positions come from [TouchControls.layout] (pixels, origin top-left).
 */
@Composable
fun ControlsOverlay(controls: TouchControls, held: Int, power: Int, weapon: Int = 0, glow: Float = 10f, cool: Float = 0f, noGlow: Boolean = false, armed: Boolean = true) {
    val p = controls.prefs
    if (p.oneThumb) return
    val wd = Weapons.byKind(weapon)
    val spark = power == Player.SPARK
    val lowGlow = !spark && ((wd.pips > 0 && glow < wd.pips) || noGlow)
    val lowPulse = if (lowGlow) {
        val inf = rememberInfiniteTransition(label = "lowGlow")
        val v by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(420, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "glowPulse")
        v
    } else 0f
    Canvas(Modifier.fillMaxSize()) {
        val a = p.opacity
        button(controls.rLeft, held and In.LEFT != 0, a) { c, r -> arrow(c, r, -1f) }
        button(controls.rRight, held and In.RIGHT != 0, a) { c, r -> arrow(c, r, 1f) }
        button(controls.rJump, held and In.JUMP != 0, a, Color(0xFF4FC3F7)) { c, r -> chevronUp(c, r) }
        button(controls.rAction, held and In.ACTION != 0, a, Color(0xFFB48AFF)) { c, r -> pound(c, r) }
        // FIRE: the zapper's colour (or golden Spark overcharge), plus a ring that shows the Glow meter (pulses red/amber when too low to fire)
        val wc = if (spark) Color(0xFFFFC23A) else Color(wd.color)
        val warnCol = lerp(Color(0xFFFFA826), Color(0xFFFF384C), if (noGlow) 1f else lowPulse)
        // no FIRE button until a Sprout hands Rufi the blaster
        if (!armed) return@Canvas
        val rf = controls.rFire
        if (lowGlow && rf[2] > 0f) {
            drawCircle(warnCol.copy(alpha = (0.18f + 0.24f * lowPulse) * a.coerceAtLeast(0.5f)), rf[2] * (1.16f + 0.10f * lowPulse), Offset(rf[0], rf[1]))
        }
        button(rf, held and In.FIRE != 0, a, if (lowGlow) warnCol else wc) { c, r -> zap(c, r, if (lowGlow) warnCol else wc) }
        if (rf[2] > 0f) {
            val frac = (glow / Weapons.GLOW_MAX).coerceIn(0f, 1f)
            val rr = rf[2] * 1.14f
            val ringSize = androidx.compose.ui.geometry.Size(rr * 2, rr * 2)
            val ringTopLeft = Offset(rf[0] - rr, rf[1] - rr)
            if (lowGlow) {
                val strokeW = rf[2] * (0.13f + 0.06f * lowPulse)
                drawArc(warnCol.copy(alpha = 0.28f + 0.62f * lowPulse), -90f, 360f, false, ringTopLeft, ringSize, style = Stroke(strokeW, cap = StrokeCap.Round))
                if (frac > 0f) drawArc(Color(0xFFFFD166).copy(alpha = 0.85f), -90f, 360f * frac, false, ringTopLeft, ringSize, style = Stroke(rf[2] * 0.12f, cap = StrokeCap.Round))
            } else {
                drawArc(Color.Black.copy(alpha = 0.3f * a), -90f, 360f, false, ringTopLeft, ringSize, style = Stroke(rf[2] * 0.12f, cap = StrokeCap.Round))
                drawArc(wc.copy(alpha = (a + 0.3f).coerceAtMost(1f)), -90f, 360f * frac, false, ringTopLeft, ringSize, style = Stroke(rf[2] * 0.12f, cap = StrokeCap.Round))
            }
        }
    }
}

private fun DrawScope.button(r: FloatArray, on: Boolean, opacity: Float, tint: Color = Color.White, icon: DrawScope.(Offset, Float) -> Unit) {
    if (r[2] <= 0f) return
    val c = Offset(r[0], r[1])
    val rad = r[2] * (if (on) 0.92f else 1f)
    val alpha = (if (on) opacity + 0.25f else opacity).coerceIn(0.15f, 1f)
    // soft shadow, glassy body, rim
    drawCircle(Color.Black.copy(alpha = 0.22f * alpha), rad * 1.04f, c + Offset(0f, rad * 0.06f))
    drawCircle(Brush.radialGradient(listOf(tint.copy(alpha = 0.42f * alpha), Color(0xFF141030).copy(alpha = 0.55f * alpha)), c + Offset(-rad * 0.3f, -rad * 0.35f), rad * 1.4f), rad, c)
    drawCircle(Color.White.copy(alpha = 0.75f * alpha), rad, c, style = Stroke(rad * 0.07f))
    if (on) drawCircle(tint.copy(alpha = 0.35f), rad * 0.96f, c)
    icon(c, rad * 0.5f)
}

private fun DrawScope.arrow(c: Offset, r: Float, dir: Float) {
    val path = Path().apply {
        moveTo(c.x + dir * r * 0.75f, c.y)
        lineTo(c.x - dir * r * 0.45f, c.y - r * 0.8f)
        lineTo(c.x - dir * r * 0.45f, c.y + r * 0.8f)
        close()
    }
    drawPath(path, Color.White.copy(alpha = 0.95f))
}

private fun DrawScope.chevronUp(c: Offset, r: Float) {
    val s = Stroke(r * 0.32f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val p1 = Path().apply { moveTo(c.x - r * 0.75f, c.y + r * 0.15f); lineTo(c.x, c.y - r * 0.6f); lineTo(c.x + r * 0.75f, c.y + r * 0.15f) }
    val p2 = Path().apply { moveTo(c.x - r * 0.75f, c.y + r * 0.75f); lineTo(c.x, c.y); lineTo(c.x + r * 0.75f, c.y + r * 0.75f) }
    drawPath(p1, Color.White, style = s)
    drawPath(p2, Color.White.copy(alpha = 0.6f), style = s)
}

private fun DrawScope.pound(c: Offset, r: Float) {
    val s = Stroke(r * 0.3f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val p = Path().apply { moveTo(c.x - r * 0.55f, c.y - r * 0.25f); lineTo(c.x, c.y + r * 0.35f); lineTo(c.x + r * 0.55f, c.y - r * 0.25f) }
    drawPath(p, Color.White, style = s)
    drawLine(Color.White, Offset(c.x, c.y - r * 0.85f), Offset(c.x, c.y + r * 0.2f), r * 0.3f, StrokeCap.Round)
    drawLine(Color.White.copy(alpha = 0.7f), Offset(c.x - r * 0.8f, c.y + r * 0.8f), Offset(c.x + r * 0.8f, c.y + r * 0.8f), r * 0.22f, StrokeCap.Round)
}

/** Crosshair: the FIRE icon (tinted with the equipped blaster). */
private fun DrawScope.zap(c: Offset, r: Float, tint: Color) {
    drawCircle(tint.copy(alpha = 0.35f), r * 0.78f, c)
    drawCircle(Color.White, r * 0.62f, c, style = Stroke(r * 0.16f))
    for (k in 0 until 4) {
        val dx = if (k < 2) (if (k == 0) 1f else -1f) else 0f; val dy = if (k >= 2) (if (k == 2) 1f else -1f) else 0f
        drawLine(Color.White, Offset(c.x + dx * r * 0.35f, c.y + dy * r * 0.35f), Offset(c.x + dx * r * 1.0f, c.y + dy * r * 1.0f), r * 0.16f, StrokeCap.Round)
    }
    drawCircle(Color.White, r * 0.13f, c)
}
