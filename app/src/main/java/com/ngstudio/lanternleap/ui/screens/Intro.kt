package com.ngstudio.lanternleap.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ngstudio.lanternleap.R
import com.ngstudio.lanternleap.data.Save
import com.ngstudio.lanternleap.ui.Nav
import com.ngstudio.lanternleap.ui.Screen
import com.ngstudio.lanternleap.ui.components.BodyText
import com.ngstudio.lanternleap.ui.components.GameButton
import com.ngstudio.lanternleap.ui.components.GameText
import com.ngstudio.lanternleap.ui.components.Icon
import com.ngstudio.lanternleap.ui.components.Panel
import com.ngstudio.lanternleap.ui.components.ProgressBar
import com.ngstudio.lanternleap.ui.components.SkyBackground
import com.ngstudio.lanternleap.ui.components.bob
import com.ngstudio.lanternleap.ui.components.pulse
import com.ngstudio.lanternleap.ui.components.spinForever
import com.ngstudio.lanternleap.ui.theme.AudioBus
import com.ngstudio.lanternleap.ui.theme.ui
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun Logo(modifier: Modifier = Modifier, big: Boolean = true) {
    val s = if (big) 1f else 0.62f
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GameText("Lantern", (56 * s).sp, Color(0xFFFFB84A), stroke = Color(0xFF5A2A0A), strokeWidth = 9f * s)
            Icon(R.drawable.ic_lantern, (54 * s).dp, Modifier.padding(horizontal = 2.dp).bob(4.dp))
            GameText("Leap", (56 * s).sp, Color(0xFFFFE45A), stroke = Color(0xFF5A2A0A), strokeWidth = 9f * s)
        }
        GameText("Rufi's Adventure", (20 * s).sp, Color.White, stroke = Color(0xFF2A1A5A), strokeWidth = 5f * s, modifier = Modifier.offset(y = (-6).dp))
    }
}

@Composable
fun SplashScreen() {
    val progress = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.3f) }
    LaunchedEffect(Unit) {
        AudioBus.music?.invoke("MENU")
        launch { logoScale.animateTo(1f, spring(0.45f, Spring.StiffnessLow)) }
        progress.animateTo(1f, tween(1900, easing = FastOutSlowInEasing))
        delay(150)
        Nav.reset(if (Save.onboardingDone) Screen.Main else Screen.Onboarding)
    }
    SkyBackground {
        Row(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.displayCutout).padding(24.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                androidx.compose.foundation.Canvas(Modifier.size(260.dp).pulse(0.06f, 1400)) {
                    drawCircle(androidx.compose.ui.graphics.Brush.radialGradient(listOf(Color(0x88FFE8A0), Color(0x33FFC85A), Color(0x00FFC85A))))
                }
                Icon(R.drawable.rufi_hero_pose, 210.dp, Modifier.bob(10.dp, 900))
            }
            Column(Modifier.weight(1.3f), horizontalAlignment = Alignment.CenterHorizontally) {
                Logo(Modifier.scale(logoScale.value))
                Spacer(Modifier.height(22.dp))
                ProgressBar(progress.value, Modifier.width(300.dp), Color(0xFFFFC23A), 20.dp)
                Spacer(Modifier.height(8.dp))
                GameText(if (progress.value < 0.5f) "Lighting lanterns…" else "Waking up Rufi…", 16.sp)
            }
        }
    }
}

private class OnboardPage(val title: String, val text: String, val image: Int)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OnboardingScreen() {
    val pages = listOf(
        OnboardPage("Meet Rufi!", "The Gloom has swallowed the Sky Lanterns of all ten realms. Help Rufi the red panda leap through every level and light them up again!", R.drawable.rufi_wave),
        OnboardPage("Easy Controls", "Move with the arrows. Tap JUMP to jump, hold it to jump higher, and tap again in mid-air for a Tail Twirl. Power up with a Sprout to get your blaster, then tap the crosshair to fire!", R.drawable.rufi_jump_pose),
        OnboardPage("Collect & Customize", "Grab coins and hidden Star Gems for skins, 10 blasters, 50+ animal friends, pets and trails. Clear levels to discover 58 hidden app themes!", R.drawable.skin_wizard),
        OnboardPage("10,000 Levels", "Ten realms, 200 worlds, a boss every 50 levels, and it gets harder every 5 levels. Can you relight them all?", R.drawable.rufi_hero_pose),
    )
    val pager = rememberPagerState { pages.size }
    val scope = rememberCoroutineScope()
    var triedJump by remember { mutableStateOf(false) }
    SkyBackground {
        HorizontalPager(pager, userScrollEnabled = false, modifier = Modifier.fillMaxSize()) { i ->
            val pg = pages[i]
            Row(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.displayCutout).padding(horizontal = 28.dp, vertical = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                    when (i) {
                        1 -> JumpDemo { triedJump = true }
                        2 -> Box(contentAlignment = Alignment.Center) {
                            Row(horizontalArrangement = Arrangement.spacedBy((-30).dp)) {
                                Icon(R.drawable.skin_pirate, 130.dp, Modifier.bob(6.dp, 1100)); Icon(R.drawable.skin_wizard, 160.dp, Modifier.bob(8.dp, 1300)); Icon(R.drawable.skin_robo, 130.dp, Modifier.bob(6.dp, 1000))
                            }
                            Row(Modifier.align(Alignment.BottomCenter).offset(y = 30.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Icon(R.drawable.ic_coin, 46.dp, Modifier.pulse(0.1f)); Icon(R.drawable.ic_gem, 46.dp, Modifier.pulse(0.1f, 700)); Icon(R.drawable.petui_dragon, 56.dp, Modifier.bob(5.dp))
                            }
                        }
                        3 -> Box(contentAlignment = Alignment.Center) { Icon(R.drawable.ic_map, 200.dp, Modifier.graphicsLayer { alpha = 0.9f }); Icon(pg.image, 150.dp, Modifier.bob(8.dp)) }
                        else -> Icon(pg.image, 200.dp, Modifier.bob(10.dp, 1000))
                    }
                }
                Column(Modifier.weight(1.2f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Panel(Modifier.fillMaxWidth(), title = pg.title) {
                        BodyText(pg.text, 17.sp, align = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(6.dp))
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (k in pages.indices) Box(Modifier.size(if (k == i) 14.dp else 10.dp).background(if (k == i) ui.accent else Color(0x88FFFFFF), CircleShape))
                    }
                    Spacer(Modifier.height(14.dp))
                    val last = i == pages.lastIndex
                    val canNext = i != 1 || triedJump
                    if (canNext) GameButton(if (last) "Let's Go!" else "Next", {
                        if (last) { Save.completeOnboarding(); Nav.reset(Screen.Main) } else scope.launch { pager.animateScrollToPage(i + 1) }
                    }, Modifier.width(220.dp).pulse(0.04f), color = if (last) ui.accent else ui.primary, dark = if (last) ui.accentDark else ui.primaryDark, height = 56.dp, textSize = 24.sp)
                    else GameText("Tap JUMP to try it!", 20.sp, Color(0xFFFFE45A), modifier = Modifier.pulse(0.06f))
                }
            }
        }
    }
}

@Composable
private fun JumpDemo(onJump: () -> Unit) {
    val y = remember { Animatable(0f) }
    val spin = remember { Animatable(1f) }
    var jumps by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.height(190.dp), contentAlignment = Alignment.BottomCenter) {
            Icon(if (y.value < -5f) R.drawable.rufi_jump_pose else R.drawable.rufi_wave, 130.dp, Modifier.offset(y = y.value.dp).graphicsLayer { scaleX = spin.value })
        }
        Box(Modifier.width(220.dp).height(10.dp).background(Color(0xFF5BB04A), CircleShape))
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            DemoArrow(-1f); DemoArrow(1f)
            GameButton("JUMP", {
                onJump(); jumps++
                AudioBus.play(if (y.value < -10f) "TWIRL" else "JUMP")
                scope.launch {
                    if (y.value < -10f) { spin.animateTo(-1f, tween(150)); spin.animateTo(1f, tween(150)) }
                    else { y.animateTo(-60f, tween(260, easing = FastOutSlowInEasing)); y.animateTo(0f, tween(320)); AudioBus.play("LAND") }
                }
            }, Modifier.width(130.dp).pulse(0.06f), color = ui.accent, dark = ui.accentDark, sound = "")
        }
    }
}

/** The same glassy round arrow buttons the game uses, so the demo matches what players will see in levels. */
@Composable
private fun DemoArrow(dir: Float) {
    androidx.compose.foundation.Canvas(Modifier.size(48.dp)) {
        val r = size.minDimension / 2; val c = center
        drawCircle(Color(0x33000000), r, c + androidx.compose.ui.geometry.Offset(0f, r * 0.08f))
        drawCircle(Color(0xFF2A2350).copy(alpha = 0.75f), r, c)
        drawCircle(Color.White.copy(alpha = 0.85f), r, c, style = androidx.compose.ui.graphics.drawscope.Stroke(r * 0.08f))
        val p = androidx.compose.ui.graphics.Path().apply {
            moveTo(c.x + dir * r * 0.42f, c.y); lineTo(c.x - dir * r * 0.26f, c.y - r * 0.45f); lineTo(c.x - dir * r * 0.26f, c.y + r * 0.45f); close()
        }
        drawPath(p, Color.White)
    }
}
