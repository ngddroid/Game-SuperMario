package com.ngstudio.lanternleap.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ngstudio.lanternleap.BuildConfig
import com.ngstudio.lanternleap.R
import com.ngstudio.lanternleap.ads.Ads
import com.ngstudio.lanternleap.data.Catalog
import com.ngstudio.lanternleap.data.Save
import com.ngstudio.lanternleap.game.Mode
import com.ngstudio.lanternleap.level.LevelCatalog
import com.ngstudio.lanternleap.level.LevelInfo
import com.ngstudio.lanternleap.level.Realm
import com.ngstudio.lanternleap.ui.GameRequest
import com.ngstudio.lanternleap.ui.Nav
import com.ngstudio.lanternleap.ui.Screen
import com.ngstudio.lanternleap.ui.Toast
import com.ngstudio.lanternleap.ui.components.BodyText
import com.ngstudio.lanternleap.ui.components.GameButton
import com.ngstudio.lanternleap.ui.components.GameDialog
import com.ngstudio.lanternleap.ui.components.GameText
import com.ngstudio.lanternleap.ui.components.Icon
import com.ngstudio.lanternleap.ui.components.Panel
import com.ngstudio.lanternleap.ui.components.ProgressBar
import com.ngstudio.lanternleap.ui.components.StarRow
import com.ngstudio.lanternleap.ui.components.bob
import com.ngstudio.lanternleap.ui.components.darker
import com.ngstudio.lanternleap.ui.components.lighter
import com.ngstudio.lanternleap.ui.components.pulse
import com.ngstudio.lanternleap.ui.theme.ui
import kotlinx.coroutines.launch
import kotlin.math.sin

val REALM_COLORS = mapOf(
    Realm.MEADOW to (0xFF6CCB3C to 0xFF3E8A2A), Realm.FOREST to (0xFF3E9A5A to 0xFF1F5A34), Realm.CAVES to (0xFF8C6AC8 to 0xFF4A3A7A),
    Realm.DESERT to (0xFFF2B45A to 0xFFB87A2A), Realm.FROST to (0xFF8CC8F0 to 0xFF3A7AB0), Realm.LAGOON to (0xFF2EC4D8 to 0xFF1A7A8A),
    Realm.CANDY to (0xFFFF8AC8 to 0xFFB84A8A), Realm.VOLCANO to (0xFFE2542A to 0xFF7A1E14), Realm.GROVE to (0xFF4A5AA8 to 0xFF202A5A),
    Realm.CLOCKWORK to (0xFFC8A040 to 0xFF6A5A3A),
)

@Composable
fun LevelsTab() {
    val ver = Save.progressVersion
    val next = remember(ver) { Save.nextLevel() }
    var world by remember { mutableIntStateOf((next - 1) / LevelCatalog.LEVELS_PER_WORLD) }
    var preview by remember { mutableStateOf<Int?>(null) }
    var locked by remember { mutableStateOf<Int?>(null) }
    var finder by remember { mutableStateOf(false) }
    val worldList = rememberLazyListState(initialFirstVisibleItemIndex = (world - 1).coerceAtLeast(0))
    val pathList = rememberLazyListState()
    val scope = rememberCoroutineScope()
    LaunchedEffect(world) { val target = if ((next - 1) / 50 == world) (next - 1) % 50 else 0; pathList.scrollToItem((target - 2).coerceAtLeast(0)) }
    Row(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 2.dp)) {
        // world list
        Column(Modifier.width(214.dp).fillMaxHeight()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GameButton("Current", { world = (next - 1) / 50; scope.launch { worldList.animateScrollToItem((world - 1).coerceAtLeast(0)) } }, Modifier.weight(1f), height = 38.dp, textSize = 14.sp, color = ui.accent, dark = ui.accentDark)
                Spacer(Modifier.width(6.dp))
                GameButton(null, { finder = true }, height = 38.dp, icon = R.drawable.ic_map, iconSize = 24.dp)
            }
            Spacer(Modifier.height(6.dp))
            LazyColumn(state = worldList, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(LevelCatalog.WORLDS) { w -> WorldCard(w, w == world, ver) { world = w } }
            }
        }
        Spacer(Modifier.width(12.dp))
        // level path of the selected world
        Box(Modifier.weight(1f).fillMaxHeight()) {
            val info = LevelInfo(world * 50 + 1)
            val (c1, c2) = REALM_COLORS[info.realm]!!
            Box(Modifier.fillMaxSize().clip(androidx.compose.foundation.shape.RoundedCornerShape(24.dp))) { SceneBackground(info.realm, dim = 0.12f) }
            Box(Modifier.fillMaxSize().drawBehind { drawRoundRect(Color(0xCCFFFFFF), cornerRadius = CornerRadius(24.dp.toPx()), style = Stroke(3.dp.toPx())) })
            Column(Modifier.fillMaxSize()) {
                Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    GameText("World ${world + 1}", 22.sp)
                    Spacer(Modifier.width(10.dp))
                    GameText(info.worldName, 16.sp, Color(0xFFFFF2C0), strokeWidth = 4f)
                    Spacer(Modifier.weight(1f))
                    if (Save.hardcoreOpen(world)) {
                        GameButton(if (Save.hardcoreDone(world)) "Hardcore ✓" else "Hardcore", {
                            com.ngstudio.lanternleap.ui.Nav.push(com.ngstudio.lanternleap.ui.Screen.Game(com.ngstudio.lanternleap.ui.GameRequest(com.ngstudio.lanternleap.game.Mode.HARDCORE, Save.hardcoreLevel(world))))
                        }, height = 32.dp, textSize = 13.sp, color = Color(0xFFE5484D), dark = Color(0xFF9A1E2A))
                        Spacer(Modifier.width(10.dp))
                    }
                    GameText("Difficulty", 13.sp, strokeWidth = 3f)
                    Spacer(Modifier.width(6.dp))
                    ProgressBar(LevelInfo(world * 50 + 25).difficulty * 0.9f + 0.1f, Modifier.width(90.dp), Color(0xFFFF5A6E), 12.dp)
                }
                LazyRow(state = pathList, modifier = Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                    items(50) { i -> LevelNode(world * 50 + i + 1, i, ver, next, onOpen = { n -> preview = n }, onLocked = { n -> locked = n }) }
                }
            }
        }
    }
    preview?.let { n -> LevelPreviewDialog(n) { preview = null } }
    locked?.let { n -> LockedDialog(n, { locked = null }) { preview = it; locked = null } }
    if (finder) FindLevelDialog({ finder = false }) { n -> world = (n - 1) / 50; finder = false; scope.launch { worldList.animateScrollToItem((world - 1).coerceAtLeast(0)) } }
}

@Composable
private fun WorldCard(w: Int, selected: Boolean, ver: Int, onClick: () -> Unit) {
    val info = LevelInfo(w * 50 + 1)
    val (c1, c2) = REALM_COLORS[info.realm]!!
    val cleared = remember(ver, w) { (1..50).count { Save.isCleared(w * 50 + it) } }
    val unlocked = remember(ver, w) { Save.isUnlocked(w * 50 + 1) || (1..50).any { Save.isUnlocked(w * 50 + it) } }
    Box(Modifier.fillMaxWidth().height(62.dp).clickable(MutableInteractionSource(), null) { com.ngstudio.lanternleap.ui.theme.AudioBus.tap(); onClick() }.drawBehind {
        val r = CornerRadius(16.dp.toPx())
        drawRoundRect(Color(0x44000000), Offset(0f, 3.dp.toPx()), size, r)
        drawRoundRect(Brush.horizontalGradient(listOf(Color(c1), Color(c2))), cornerRadius = r, alpha = if (unlocked) 1f else 0.5f)
        drawRoundRect(if (selected) Color(0xFFFFE45A) else Color(0x88FFFFFF), cornerRadius = r, style = Stroke((if (selected) 4 else 2).dp.toPx()))
    }.padding(horizontal = 10.dp, vertical = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(sceneRes(info.realm)), null,
                Modifier.size(width = 54.dp, height = 44.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(10.dp)), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GameText("${w + 1}", 18.sp, strokeWidth = 4f)
                    Spacer(Modifier.width(5.dp))
                    GameText(info.realm.title, 12.sp, strokeWidth = 3.5f, maxLines = 1)
                    Spacer(Modifier.weight(1f))
                    if (!unlocked) Icon(R.drawable.ic_lock, 18.dp) else if (cleared == 50) Icon(R.drawable.ic_lantern, 20.dp)
                }
                ProgressBar(cleared / 50f, height = 8.dp, color = Color(0xFFFFE45A))
            }
        }
    }
}

@Composable
private fun LevelNode(n: Int, i: Int, ver: Int, next: Int, onOpen: (Int) -> Unit, onLocked: (Int) -> Unit) {
    val info = LevelInfo(n)
    val unlocked = remember(ver, n) { Save.isUnlocked(n) }
    val cleared = remember(ver, n) { Save.isCleared(n) }
    val stars = remember(ver, n) { Save.starsOf(n) }
    val yOff = (sin(i * 0.9f) * 46f).dp
    val big = info.isBoss
    val size = if (big) 78.dp else if (info.isGate) 64.dp else 58.dp
    val isNext = n == next
    val th = ui
    Box(Modifier.width(84.dp).fillMaxHeight(), contentAlignment = Alignment.Center) {
        // dotted path to the next node
        if (i < 49) Canvas(Modifier.fillMaxSize()) {
            val y0 = size.toPx() * 0 + this.size.height / 2 + (sin(i * 0.9f) * 46f).dp.toPx()
            val y1 = this.size.height / 2 + (sin((i + 1) * 0.9f) * 46f).dp.toPx()
            drawLine(Color(0xCCFFFFFF), Offset(this.size.width / 2, y0), Offset(this.size.width * 1.5f, y1), 5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f)))
        }
        Column(Modifier.offset(y = yOff).then(if (isNext) Modifier.bob(5.dp, 700) else Modifier), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(size).clickable(MutableInteractionSource(), null) {
                com.ngstudio.lanternleap.ui.theme.AudioBus.tap(); if (unlocked) onOpen(n) else onLocked(n)
            }.drawBehind {
                val col = when { !unlocked -> Color(0xFF8A8A9A); cleared -> Color(0xFFFFC23A); big -> Color(0xFFE23A4A); else -> th.primary }
                drawCircle(Color(0x55000000), center = center + Offset(0f, 4.dp.toPx()))
                drawCircle(col.darker(0.3f))
                drawCircle(Brush.verticalGradient(listOf(col.lighter(0.35f), col)), radius = this.size.minDimension / 2 - 3.dp.toPx(), center = center - Offset(0f, 2.dp.toPx()))
                drawCircle(Color(0x66FFFFFF), radius = this.size.minDimension * 0.2f, center = center - Offset(this.size.width * 0.14f, this.size.height * 0.18f))
                drawCircle(if (isNext) Color(0xFFFFF27A) else col.darker(0.45f), style = Stroke((if (isNext) 4f else 2.5f).dp.toPx()))
            }, contentAlignment = Alignment.Center) {
                when {
                    !unlocked -> Icon(R.drawable.ic_lock, size * 0.5f)
                    big -> Column(horizontalAlignment = Alignment.CenterHorizontally) { Icon(R.drawable.ic_skull, 30.dp); GameText("$n", 12.sp, strokeWidth = 3f) }
                    else -> GameText("$n", if (n >= 1000) 15.sp else 19.sp, strokeWidth = 4f)
                }
            }
            if (cleared) StarRow(stars, 16.dp)
            else if (info.isGate) Icon(R.drawable.ic_flag, 20.dp)
            else Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
fun LevelPreviewDialog(n: Int, onClose: () -> Unit) {
    val info = LevelInfo(n)
    val sel = remember { mutableStateOf(setOf<String>()) }
    GameDialog(onClose) {
        Panel(Modifier.width(560.dp), title = info.title) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    GameText(info.worldName, 18.sp, ui.text, stroke = Color.Transparent, strokeWidth = 0f, align = TextAlign.Start)
                    BodyText("World ${info.world + 1} · Level ${info.inWorld} of 50", 13.sp, ui.textDim)
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) { BodyText("Difficulty ", 13.sp, bold = true); ProgressBar(info.difficulty * 0.9f + 0.1f, Modifier.width(140.dp), Color(0xFFFF5A6E), 12.dp) }
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StarRow(Save.starsOf(n), 26.dp); Spacer(Modifier.width(12.dp))
                        val gm = Save.gemsOf(n)
                        for (k in 0 until 3) Icon(R.drawable.ic_gem, 24.dp, Modifier.alpha(if (gm and (1 shl k) != 0) 1f else 0.28f))
                    }
                    BodyText(if (info.isBoss) "Defeat ${info.realm.bossName} to free the lantern!" else "★ finish · ★ 80% coins · ★ all 3 Star Gems", 12.sp, ui.textDim)
                }
                Icon(Save.characterPreview(), 110.dp, Modifier.bob(4.dp))
            }
            Spacer(Modifier.height(6.dp))
            BodyText("Boosters (one use each):", 13.sp, bold = true)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Catalog.boosters.forEach { b ->
                    val have = Save.boosterCount(b.id)
                    val on = b.id in sel.value
                    Box(Modifier.size(58.dp).clickable(MutableInteractionSource(), null, enabled = have > 0) {
                        com.ngstudio.lanternleap.ui.theme.AudioBus.tap(); sel.value = if (on) sel.value - b.id else sel.value + b.id
                    }.drawBehind {
                        val r = CornerRadius(14.dp.toPx())
                        drawRoundRect(if (on) Color(0xFF5BD14A) else Color(0x33000000), cornerRadius = r)
                        drawRoundRect(if (on) Color(0xFF2E8A2A) else Color(0x66FFFFFF), cornerRadius = r, style = Stroke(2.5.dp.toPx()))
                    }, contentAlignment = Alignment.Center) {
                        Icon(b.icon, 36.dp, Modifier.then(if (have == 0) Modifier.padding(4.dp) else Modifier))
                        GameText("x$have", 12.sp, strokeWidth = 3f, modifier = Modifier.align(Alignment.BottomEnd).padding(2.dp))
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GameButton("Close", onClose, Modifier.weight(1f), color = Color(0xFF9AA6B4), dark = Color(0xFF5A6470), sound = "UI_BACK")
                GameButton("Play!", {
                    sel.value.forEach { Save.useBooster(it) }
                    onClose(); Nav.push(Screen.Game(GameRequest(Mode.CAMPAIGN, n, sel.value)))
                }, Modifier.weight(1.6f).pulse(0.03f), icon = R.drawable.ic_play)
            }
        }
    }
}

@Composable
fun LockedDialog(n: Int, onClose: () -> Unit, openLevel: (Int) -> Unit) {
    val ads = Ads.rewarded
    GameDialog(onClose) {
        Panel(Modifier.width(520.dp), title = "Level $n is Locked") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(R.drawable.ic_lock, 80.dp, Modifier.bob(4.dp))
                Spacer(Modifier.width(12.dp))
                Column {
                    if (ads.available) {
                        BodyText("Watch a short video to unlock Level $n right now!", 16.sp, bold = true)
                        BodyText("Reward: Level $n unlocked forever.", 13.sp, ui.textDim)
                        if (BuildConfig.DEBUG) BodyText("Debug build: the video is simulated.", 11.sp, ui.textDim)
                    } else {
                        BodyText("Finish Level ${n - 1} to unlock this level.", 16.sp, bold = true)
                        BodyText("Levels unlock one by one as you clear them.", 13.sp, ui.textDim)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val prevOk = Save.isUnlocked(n - 1)
                GameButton(if (prevOk) "Play ${n - 1}" else "Close", { if (prevOk) openLevel(n - 1) else onClose() }, Modifier.weight(1f), color = ui.accent, dark = ui.accentDark)
                if (ads.available) GameButton("Watch Ad", {
                    ads.show("unlock_level", onReward = { Save.unlockByAd(n); Toast.show("Level $n unlocked!", R.drawable.ic_lock); com.ngstudio.lanternleap.ui.theme.AudioBus.play("UNLOCK") })
                    onClose()
                }, Modifier.weight(1.3f).pulse(0.04f), icon = R.drawable.ic_ad)
            }
        }
    }
}

@Composable
private fun FindLevelDialog(onClose: () -> Unit, onFind: (Int) -> Unit) {
    var text by remember { mutableStateOf("") }
    GameDialog(onClose) {
        Panel(Modifier.width(380.dp), title = "Find Level") {
            OutlinedTextField(text, { text = it.filter { c -> c.isDigit() }.take(5) }, singleLine = true, label = { BodyText("Level 1 - 10000", 12.sp) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(10.dp))
            GameButton("Go", { val n = text.toIntOrNull(); if (n != null && n in 1..LevelCatalog.TOTAL_LEVELS) onFind(n) else Toast.show("Enter 1 to 10000") }, Modifier.fillMaxWidth())
        }
    }
}
