package com.ngstudio.lanternleap.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text
import com.ngstudio.lanternleap.R
import com.ngstudio.lanternleap.ui.theme.AudioBus
import com.ngstudio.lanternleap.ui.theme.Fonts
import com.ngstudio.lanternleap.ui.theme.ui
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Soft top highlight that fades out downwards; much gentler on dark themes (no flat grey band). */
fun DrawScope.softGloss(dark: Boolean, insetX: Float, top: Float, height: Float, radius: Float) {
    val a = if (dark) 0.10f else 0.34f
    drawRoundRect(
        Brush.verticalGradient(listOf(Color.White.copy(alpha = a), Color.White.copy(alpha = a * 0.35f), Color.Transparent), startY = top, endY = top + height),
        Offset(insetX, top), Size(size.width - insetX * 2, height), CornerRadius(radius),
    )
}

/** Springy scale "pop" whenever [key] changes (skips the first composition). */
@Composable
fun Modifier.bumpOn(key: Any?, amount: Float = 0.22f): Modifier {
    val s = remember { androidx.compose.animation.core.Animatable(1f) }
    val first = remember { booleanArrayOf(true) }
    androidx.compose.runtime.LaunchedEffect(key) {
        if (first[0]) { first[0] = false; return@LaunchedEffect }
        s.snapTo(1f + amount); s.animateTo(1f, spring(dampingRatio = 0.38f, stiffness = 520f))
    }
    return this.graphicsLayer { scaleX = s.value; scaleY = s.value }
}

fun Color.lighter(k: Float = 0.25f) = lerp(this, Color.White, k)
fun Color.darker(k: Float = 0.25f) = lerp(this, Color.Black, k)

/** Bubbly outlined text with a soft drop shadow. */
@Composable
fun GameText(
    text: String, size: TextUnit = 20.sp, color: Color = Color.White, modifier: Modifier = Modifier,
    stroke: Color = Color(0xCC2A1A3A), strokeWidth: Float = 5f, font: FontFamily = Fonts.display, align: TextAlign = TextAlign.Center, maxLines: Int = 2,
) {
    val d = LocalDensity.current.density
    Box(modifier) {
        if (strokeWidth > 0f) Text(text, style = TextStyle(fontFamily = font, fontSize = size, color = stroke, textAlign = align, drawStyle = Stroke(width = strokeWidth * d, join = StrokeJoin.Round)), maxLines = maxLines)
        Text(text, style = TextStyle(fontFamily = font, fontSize = size, color = color, textAlign = align, shadow = Shadow(Color(0x55000000), Offset(0f, 2f * d), 2f * d)), maxLines = maxLines)
    }
}

@Composable
fun BodyText(text: String, size: TextUnit = 14.sp, color: Color = ui.text, modifier: Modifier = Modifier, align: TextAlign = TextAlign.Start, bold: Boolean = false) {
    Text(text, modifier = modifier, style = TextStyle(fontFamily = Fonts.body, fontSize = size, color = color, textAlign = align, fontWeight = if (bold) androidx.compose.ui.text.font.FontWeight.Bold else androidx.compose.ui.text.font.FontWeight.SemiBold))
}

@Composable
fun Icon(res: Int, size: Dp, modifier: Modifier = Modifier) = Image(painterResource(res), null, modifier.size(size))

/** Spoken labels for icon-only controls (TalkBack). */
fun iconLabel(icon: Int?): String? = when (icon) {
    R.drawable.ic_back -> "Back"; R.drawable.ic_gear -> "Settings"; R.drawable.ic_pause -> "Pause"; R.drawable.ic_plus -> "Get more"
    R.drawable.ic_home -> "Home"; R.drawable.ic_replay -> "Play again"; R.drawable.ic_map -> "Find level"
    else -> null
}

/** Light haptic tick for UI presses (respects the Vibration setting via the Haptics sink). */
fun uiTick() = com.ngstudio.lanternleap.game.Haptics.pulse(8)

/** Chunky 3D game button with a pressed animation, gloss and click sound. */
@Composable
fun GameButton(
    text: String?, onClick: () -> Unit, modifier: Modifier = Modifier, color: Color = ui.primary, dark: Color = ui.primaryDark,
    icon: Int? = null, height: Dp = 52.dp, textSize: TextUnit = 20.sp, enabled: Boolean = true, sound: String = "UI_TAP", iconSize: Dp = 28.dp,
) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val p by animateFloatAsState(if (pressed) 1f else 0f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessHigh), label = "press")
    val c = if (enabled) color else Color(0xFFA0A0A8); val dk = if (enabled) dark else Color(0xFF6A6A74)
    Box(
        modifier.height(height).widthIn(min = height).graphicsLayer { scaleX = 1f - 0.03f * p; scaleY = 1f - 0.03f * p }
            .clickable(src, null, enabled = enabled, onClickLabel = text ?: iconLabel(icon), role = androidx.compose.ui.semantics.Role.Button) { AudioBus.play(sound); uiTick(); onClick() }
            .then(if (text == null && iconLabel(icon) != null) Modifier.semantics { contentDescription = iconLabel(icon)!! } else Modifier)
            .drawBehind {
                val depth = 5.dp.toPx(); val r = CornerRadius(size.height * 0.34f)
                val faceH = size.height - depth
                drawRoundRect(Color(0x40000000), Offset(0f, depth * 1.4f), Size(size.width, faceH), r)
                drawRoundRect(dk, Offset(0f, depth), Size(size.width, faceH), r)
                val top = depth * p
                drawRoundRect(Brush.verticalGradient(listOf(c.lighter(0.28f), c, c.darker(0.08f)), startY = top, endY = top + faceH), Offset(0f, top), Size(size.width, faceH), r)
                drawRoundRect(Brush.verticalGradient(listOf(Color(0x66FFFFFF), Color(0x14FFFFFF)), startY = top + faceH * 0.1f, endY = top + faceH * 0.46f), Offset(size.width * 0.07f, top + faceH * 0.1f), Size(size.width * 0.86f, faceH * 0.36f), CornerRadius(faceH * 0.2f))
                drawRoundRect(dk.darker(0.3f), Offset(0f, top), Size(size.width, faceH), r, style = Stroke(2.5.dp.toPx()))
            },
        contentAlignment = Alignment.Center,
    ) {
        Row(Modifier.offset(y = (-2.5).dp + 5.dp * p).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            if (icon != null) Icon(icon, iconSize)
            if (icon != null && text != null) Spacer(Modifier.width(6.dp))
            if (text != null) GameText(text, textSize, Color.White, stroke = dk.darker(0.45f), strokeWidth = 4f, maxLines = 1)
        }
    }
}

/** Round icon button (used in top bars). */
@Composable
fun RoundIconButton(icon: Int, onClick: () -> Unit, modifier: Modifier = Modifier, size: Dp = 44.dp, badge: Boolean = false, color: Color = ui.panel, sound: String = "UI_TAP", label: String? = iconLabel(icon)) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed) 0.88f else 1f, spring(0.45f, Spring.StiffnessHigh), label = "rib")
    val border = ui.panelBorder
    Box(modifier.size(size).scale(s).clickable(src, null, role = androidx.compose.ui.semantics.Role.Button) { AudioBus.play(sound); uiTick(); onClick() }
        .then(if (label != null) Modifier.semantics { contentDescription = label } else Modifier).drawBehind {
        drawCircle(Color(0x40000000), radius = this.size.minDimension / 2, center = center + Offset(0f, 3.dp.toPx()))
        drawCircle(Brush.verticalGradient(listOf(color.lighter(0.2f), color.darker(0.06f))))
        drawCircle(border, style = Stroke(2.5.dp.toPx()))
    }, contentAlignment = Alignment.Center) {
        Icon(icon, size * 0.62f)
        if (badge) Box(Modifier.align(Alignment.TopEnd).size(12.dp).background(Color(0xFFF2384E), RoundedCornerShape(50)))
    }
}

/** Rounded wooden/candy panel with border and optional ribbon title. */
@Composable
fun Panel(modifier: Modifier = Modifier, title: String? = null, color: Color = ui.panel, content: @Composable ColumnScope.() -> Unit) {
    val dark = ui.panelDark; val border = ui.panelBorder; val accent = ui.accent; val accentDark = ui.accentDark; val isDark = ui.dark
    Box(modifier) {
        Column(
            Modifier.padding(top = if (title != null) 14.dp else 0.dp).drawBehind {
                val r = CornerRadius(22.dp.toPx())
                drawRoundRect(Color(0x45000000), Offset(0f, 5.dp.toPx()), size, r)
                drawRoundRect(Brush.verticalGradient(listOf(color, lerp(color, dark, 0.7f))), cornerRadius = r)
                softGloss(isDark, 6.dp.toPx(), 3.dp.toPx(), (size.height * 0.22f).coerceAtMost(70.dp.toPx()), 16.dp.toPx())
                drawRoundRect(border, cornerRadius = r, style = Stroke(3.dp.toPx()))
            }.padding(start = 12.dp, end = 12.dp, top = if (title != null) 22.dp else 12.dp, bottom = 12.dp),
            content = content,
        )
        if (title != null) Box(Modifier.align(Alignment.TopCenter).drawBehind {
            val w = size.width; val h = size.height
            val path = Path().apply { moveTo(-14.dp.toPx(), h * 0.2f); lineTo(0f, h * 0.2f); lineTo(0f, h); lineTo(-14.dp.toPx(), h); lineTo(-6.dp.toPx(), h * 0.6f); close() }
            drawPath(path, accentDark)
            val path2 = Path().apply { moveTo(w + 14.dp.toPx(), h * 0.2f); lineTo(w, h * 0.2f); lineTo(w, h); lineTo(w + 14.dp.toPx(), h); lineTo(w + 6.dp.toPx(), h * 0.6f); close() }
            drawPath(path2, accentDark)
            drawRoundRect(Brush.verticalGradient(listOf(accent.lighter(0.2f), accent)), cornerRadius = CornerRadius(10.dp.toPx()))
            drawRoundRect(accentDark.darker(0.3f), cornerRadius = CornerRadius(10.dp.toPx()), style = Stroke(2.5.dp.toPx()))
        }.padding(horizontal = 22.dp, vertical = 4.dp)) { GameText(title, 20.sp, Color.White, stroke = accentDark.darker(0.4f), strokeWidth = 4f, maxLines = 1) }
    }
}

/** Coin / gem counter pill with an optional plus button. */
@Composable
fun CurrencyPill(icon: Int, value: Int, modifier: Modifier = Modifier, onPlus: (() -> Unit)? = null, fxTarget: Int = 0) {
    val dark = ui.ink
    if (fxTarget != 0) androidx.compose.runtime.DisposableEffect(Unit) { onDispose { if (fxTarget == 1) RewardFx.coinTarget = null else RewardFx.gemTarget = null } }
    val hits = if (fxTarget == 1) RewardFx.coinHits.intValue else if (fxTarget == 2) RewardFx.gemHits.intValue else 0
    val anim by animateFloatAsState(value.toFloat(), tween(600, easing = FastOutSlowInEasing), label = "cur")
    Row(modifier.height(38.dp).drawBehind {
        val r = CornerRadius(size.height / 2)
        drawRoundRect(Color(0x33000000), Offset(0f, 3.dp.toPx()), size, r)
        drawRoundRect(dark.copy(alpha = 0.72f), cornerRadius = r)
        drawRoundRect(Color(0x55FFFFFF), cornerRadius = r, style = Stroke(2.dp.toPx()))
    }.padding(end = if (onPlus != null) 3.dp else 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, 34.dp, Modifier.offset(x = (-4).dp).bumpOn(hits, 0.3f).then(if (fxTarget == 0) Modifier else Modifier.onGloballyPositioned { c ->
            val p = c.positionInRoot() + Offset(c.size.width / 2f, c.size.height / 2f)
            if (fxTarget == 1) RewardFx.coinTarget = p else RewardFx.gemTarget = p
        }))
        GameText(formatNum(anim.toInt()), 18.sp, Color.White, strokeWidth = 0f, maxLines = 1)
        if (onPlus != null) { Spacer(Modifier.width(6.dp)); RoundIconButton(R.drawable.ic_plus, onPlus, size = 30.dp, color = Color(0xFF5BD14A)) }
    }
}

fun formatNum(v: Int): String = when { v >= 1_000_000 -> String.format("%.1fM", v / 1e6); v >= 100_000 -> "${v / 1000}K"; else -> "%,d".format(v) }

@Composable
fun StarRow(count: Int, size: Dp = 18.dp, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy((-2).dp)) { for (i in 0 until 3) Icon(if (i < count) R.drawable.ic_star else R.drawable.ic_star_empty, size) }
}

/** Animated sky with sun rays, drifting clouds, sparkles and rolling hills, coloured by the theme. */
@Composable
fun SkyBackground(modifier: Modifier = Modifier, hills: Boolean = true, content: @Composable BoxScope.() -> Unit = {}) {
    val th = ui
    val inf = rememberInfiniteTransition(label = "sky")
    val t by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(60000, easing = LinearEasing)), label = "t")
    Box(modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(Brush.verticalGradient(listOf(th.bgTop, th.bgBottom)))
            val sun = Offset(size.width * 0.5f, -size.height * 0.15f)
            rotate(t * 360f, sun) {
                for (i in 0 until 14) {
                    val a = i / 14f * 2 * PI.toFloat()
                    val p = Path().apply { moveTo(sun.x, sun.y); lineTo(sun.x + cos(a) * size.width * 1.3f, sun.y + sin(a) * size.width * 1.3f); lineTo(sun.x + cos(a + 0.13f) * size.width * 1.3f, sun.y + sin(a + 0.13f) * size.width * 1.3f); close() }
                    drawPath(p, Color.White.copy(alpha = if (th.dark) 0.035f else 0.07f))
                }
            }
            for (i in 0 until 5) cloud(((i * 0.27f + t * (1.2f + i * 0.3f)) % 1.3f - 0.15f) * size.width, size.height * (0.12f + (i % 3) * 0.13f), size.height * (0.06f + (i % 2) * 0.025f), Color.White.copy(alpha = if (th.dark) 0.12f else 0.85f))
            for (i in 0 until 24) {
                val x = (i * 97.3f % 100f) / 100f * size.width; val y = (i * 53.7f % 100f) / 100f * size.height * 0.7f
                val tw = (sin(t * 200f + i) + 1f) / 2f
                drawCircle(Color.White.copy(alpha = 0.15f + 0.45f * tw * if (th.dark) 1f else 0.5f), radius = 1.5.dp.toPx() + tw * 1.5.dp.toPx(), center = Offset(x, y))
            }
            if (hills) {
                hill(size.height * 0.72f, size.height * 0.06f, 2.2f, t * 2f, th.hillFar)
                hill(size.height * 0.84f, size.height * 0.05f, 3.1f, -t * 3f + 1.3f, th.hillNear)
            }
        }
        content()
    }
}

private fun DrawScope.cloud(x: Float, y: Float, r: Float, c: Color) {
    drawCircle(c, r, Offset(x, y)); drawCircle(c, r * 1.3f, Offset(x + r * 1.2f, y - r * 0.4f)); drawCircle(c, r * 1.05f, Offset(x + r * 2.5f, y))
    drawRoundRect(c, Offset(x - r * 0.2f, y), Size(r * 3f, r), CornerRadius(r / 2))
}

private fun DrawScope.hill(base: Float, amp: Float, freq: Float, phase: Float, c: Color) {
    val p = Path(); p.moveTo(0f, size.height)
    var x = 0f
    while (x <= size.width + 8f) { p.lineTo(x, base + sin(x / size.width * freq * 2f * PI.toFloat() + phase) * amp); x += 8f }
    p.lineTo(size.width, size.height); p.close()
    drawPath(p, Brush.verticalGradient(listOf(c.lighter(0.15f), c.darker(0.2f)), startY = base - amp, endY = size.height))
    val rim = Path(); rim.moveTo(0f, base + sin(phase) * amp)
    x = 0f; while (x <= size.width + 8f) { rim.lineTo(x, base + sin(x / size.width * freq * 2f * PI.toFloat() + phase) * amp); x += 8f }
    drawPath(rim, Color.White.copy(alpha = 0.35f), style = Stroke(3.dp.toPx()))
}

/** Respect the system font size but cap it so very large settings can't break game layouts. */
@Composable
fun CappedFontScale(content: @Composable () -> Unit) {
    val d = LocalDensity.current
    androidx.compose.runtime.CompositionLocalProvider(LocalDensity provides androidx.compose.ui.unit.Density(d.density, d.fontScale.coerceIn(0.85f, 1.15f)), content = content)
}

object DialogHost {
    class Entry(
        val id: Long,
        onDismiss: () -> Unit,
        dismissible: Boolean,
        content: @Composable BoxScope.() -> Unit,
    ) {
        var onDismiss by androidx.compose.runtime.mutableStateOf(onDismiss)
        var dismissible by androidx.compose.runtime.mutableStateOf(dismissible)
        var content by androidx.compose.runtime.mutableStateOf(content)
    }

    val entries = androidx.compose.runtime.mutableStateListOf<Entry>()
    private var nextId = 0L

    fun nextId(): Long = ++nextId
}

/**
 * In-window modal game dialog with pop-in animation and dimmed backdrop.
 * Rendered inside AppRoot's single ComposeView window so opening/closing dialogs
 * never creates secondary Android Dialog windows over the Godot SurfaceView.
 */
@Composable
fun GameDialog(onDismiss: () -> Unit, dismissible: Boolean = true, content: @Composable BoxScope.() -> Unit) {
    val entry = remember { DialogHost.Entry(DialogHost.nextId(), onDismiss, dismissible, content) }
    entry.onDismiss = onDismiss
    entry.dismissible = dismissible
    entry.content = content
    androidx.compose.runtime.DisposableEffect(entry) {
        DialogHost.entries += entry
        RewardFx.dialogDepth.intValue++
        AudioBus.play("UI_OPEN")
        onDispose {
            DialogHost.entries -= entry
            RewardFx.dialogDepth.intValue--
        }
    }
}

@Composable
fun DialogHostLayer() {
    val list = DialogHost.entries.toList()
    if (list.isEmpty()) return
    val top = list.last()
    BackHandler(enabled = true) { if (top.dismissible) top.onDismiss() }
    val backdrop = ui.ink.copy(alpha = 0.66f)
    for (entry in list) {
        androidx.compose.runtime.key(entry.id) {
            var shown by remember { androidx.compose.runtime.mutableStateOf(false) }
            androidx.compose.runtime.LaunchedEffect(Unit) { shown = true }
            val s by animateFloatAsState(if (shown) 1f else 0.6f, spring(0.55f, Spring.StiffnessMediumLow), label = "dlg")
            Box(
                Modifier
                    .fillMaxSize()
                    .background(backdrop)
                    .clickable(MutableInteractionSource(), null) { if (entry.dismissible) entry.onDismiss() },
                contentAlignment = Alignment.Center,
            ) {
                val maxH = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp.dp - 16.dp
                Box(
                    Modifier
                        .graphicsLayer { scaleX = s; scaleY = s; alpha = ((s - 0.6f) / 0.4f).coerceIn(0f, 1f) }
                        .heightIn(max = maxH)
                        .verticalScroll(androidx.compose.foundation.rememberScrollState())
                        .clickable(MutableInteractionSource(), null) {},
                ) {
                    CappedFontScale { Box(content = entry.content) }
                }
                if (entry === top) RewardFxLayer(inDialog = true)
            }
        }
    }
}

/** Pulsing modifier for call-to-action buttons. */
@Composable
fun Modifier.pulse(amount: Float = 0.05f, ms: Int = 900): Modifier {
    val inf = rememberInfiniteTransition(label = "pulse")
    val s by inf.animateFloat(1f, 1f + amount, infiniteRepeatable(tween(ms, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "p")
    return this.scale(s)
}

@Composable
fun Modifier.bob(amount: Dp = 6.dp, ms: Int = 1400): Modifier {
    val inf = rememberInfiniteTransition(label = "bob")
    val y by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(ms, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "b")
    return this.offset(y = amount * y)
}

@Composable
fun Modifier.spinForever(ms: Int = 8000): Modifier {
    val inf = rememberInfiniteTransition(label = "spin")
    val r by inf.animateFloat(0f, 360f, infiniteRepeatable(tween(ms, easing = LinearEasing)), label = "r")
    return this.rotate(r)
}

@Composable
fun ProgressBar(progress: Float, modifier: Modifier = Modifier, color: Color = ui.primary, height: Dp = 16.dp, animate: Boolean = true) {
    // in-game bars update ~10x/s: animating each change would redraw the UI layer every frame over the 3D view
    val anim by animateFloatAsState(progress.coerceIn(0f, 1f), tween(500), label = "bar")
    val p = if (animate) anim else progress.coerceIn(0f, 1f)
    Box(modifier.height(height).fillMaxWidth().drawBehind {
        val r = CornerRadius(size.height / 2)
        drawRoundRect(Color(0x55000000), cornerRadius = r)
        if (p > 0f) {
            drawRoundRect(Brush.verticalGradient(listOf(color.lighter(0.3f), color)), size = Size(size.width * p, size.height), cornerRadius = r)
            drawRoundRect(Color(0x55FFFFFF), Offset(4f, 3f), Size((size.width * p - 8f).coerceAtLeast(0f), size.height * 0.3f), r)
        }
        drawRoundRect(Color(0x99FFFFFF), cornerRadius = r, style = Stroke(1.5.dp.toPx()))
    })
}

/**
 * Reward feedback: coin / gem icons arc from the centre of the screen into the top-bar counter,
 * which pops as each one lands. Only plays while a counter is on screen (home top bar).
 */
object RewardFx {
    class Fly(val id: Long, val icon: Int, val from: Offset, val to: Offset, val delayMs: Int, val bend: Float, val gem: Boolean)
    val flies = androidx.compose.runtime.mutableStateListOf<Fly>()
    var coinTarget: Offset? = null
    var gemTarget: Offset? = null
    var center = Offset.Zero
    val coinHits = androidx.compose.runtime.mutableIntStateOf(0)
    val gemHits = androidx.compose.runtime.mutableIntStateOf(0)
    /** Open GameDialogs: while one is up the flight is drawn inside it (above its dim backdrop). */
    val dialogDepth = androidx.compose.runtime.mutableIntStateOf(0)
    private var seq = 0L
    private val rnd = java.util.Random()

    fun coins(amount: Int) = burst(R.drawable.ic_coin, coinTarget, (amount / 25).coerceIn(5, 12), false)
    fun gems(amount: Int) = burst(R.drawable.ic_gem, gemTarget, amount.coerceIn(3, 8), true)

    private fun burst(icon: Int, to: Offset?, n: Int, gem: Boolean) {
        if (to == null || center == Offset.Zero) return
        repeat(n) { i ->
            val from = center + Offset((rnd.nextFloat() - 0.5f) * center.x * 0.5f, (rnd.nextFloat() - 0.5f) * center.y * 0.5f)
            flies += Fly(seq++, icon, from, to, 120 + i * 60, (rnd.nextFloat() - 0.5f) * center.x * 0.6f, gem)
        }
    }
    internal fun arrive(f: Fly) {
        flies.remove(f)
        if (f.gem) gemHits.intValue++ else coinHits.intValue++
        AudioBus.play(if (f.gem) "GEM" else "COIN", 0.9f + rnd.nextFloat() * 0.2f)
    }
}

@Composable
fun RewardFxLayer(inDialog: Boolean = false) {
    if (inDialog != (RewardFx.dialogDepth.intValue > 0)) return
    Box(Modifier.fillMaxSize().onGloballyPositioned { RewardFx.center = Offset(it.size.width / 2f, it.size.height / 2f) }) {
        for (f in RewardFx.flies.toList()) androidx.compose.runtime.key(f.id) { FlyingIcon(f) }
    }
}

@Composable
private fun FlyingIcon(f: RewardFx.Fly) {
    val t = remember { androidx.compose.animation.core.Animatable(0f) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(f.delayMs.toLong())
        t.animateTo(1f, tween(620, easing = FastOutSlowInEasing))
        RewardFx.arrive(f)
    }
    val k = t.value
    val ctrl = Offset((f.from.x + f.to.x) / 2f + f.bend, minOf(f.from.y, f.to.y) - 140f)
    val u = 1f - k
    val px = f.from.x * u * u + ctrl.x * 2f * k * u + f.to.x * k * k
    val py = f.from.y * u * u + ctrl.y * 2f * k * u + f.to.y * k * k
    val half = with(LocalDensity.current) { 17.dp.toPx() }
    Image(painterResource(f.icon), null, Modifier
        .offset { androidx.compose.ui.unit.IntOffset((px - half).toInt(), (py - half).toInt()) }
        .size(34.dp)
        .graphicsLayer { val s = if (k == 0f) 0f else 1.25f - 0.55f * k; scaleX = s; scaleY = s; rotationZ = sin(k * 9f) * 18f })
}

/** One-shot confetti burst drawn behind dialog content (respects nothing heavier than ~70 rects). */
@Composable
fun ConfettiBurst(modifier: Modifier = Modifier, pieces: Int = 70) {
    val t = remember { androidx.compose.animation.core.Animatable(0f) }
    androidx.compose.runtime.LaunchedEffect(Unit) { t.animateTo(1f, tween(2600, easing = LinearEasing)) }
    val seeds = remember { val r = java.util.Random(7); List(pieces) { floatArrayOf(r.nextFloat(), r.nextFloat(), r.nextFloat(), r.nextFloat(), r.nextFloat()) } }
    val cols = remember { listOf(Color(0xFFFFD23A), Color(0xFFFF6B8A), Color(0xFF5AC8FF), Color(0xFF8AE85A), Color(0xFFB07AFF), Color(0xFFFF9A3A)) }
    Canvas(modifier) {
        val time = t.value * 2.6f
        if (t.value >= 1f) return@Canvas
        for ((i, s) in seeds.withIndex()) {
            val ang = (-PI / 2 + (s[0] - 0.5f) * 2.2f).toFloat()
            val sp = size.height * (0.9f + s[1] * 0.9f)
            val x = size.width / 2 + cos(ang) * sp * time * 0.55f + sin(time * 4f + s[2] * 6f) * 14f
            val y = size.height * 0.45f + sin(ang) * sp * time + 0.5f * size.height * 1.6f * time * time
            val a = (1f - (time / 2.6f)).coerceIn(0f, 1f)
            rotate(time * 360f * (0.6f + s[3]), Offset(x, y)) {
                drawRect(cols[i % cols.size].copy(alpha = a), Offset(x - 5f, y - 3f), Size(10f + s[4] * 6f, 6f))
            }
        }
    }
}

/** Slowly turning sun-burst glow (used behind result stars). */
@Composable
fun GlowRays(modifier: Modifier = Modifier, color: Color = Color(0xFFFFE07A)) {
    Canvas(modifier.spinForever(16000)) {
        val c = center; val r = size.minDimension / 2
        drawCircle(Brush.radialGradient(listOf(color.copy(alpha = 0.55f), color.copy(alpha = 0.18f), Color.Transparent), c, r), r, c)
        for (i in 0 until 12) {
            val a0 = i * (2 * PI / 12).toFloat(); val a1 = a0 + 0.16f
            val p = Path().apply { moveTo(c.x, c.y); lineTo(c.x + cos(a0) * r, c.y + sin(a0) * r); lineTo(c.x + cos(a1) * r, c.y + sin(a1) * r); close() }
            drawPath(p, Brush.radialGradient(listOf(color.copy(alpha = 0.32f), Color.Transparent), c, r))
        }
    }
}
