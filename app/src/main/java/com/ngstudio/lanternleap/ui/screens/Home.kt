package com.ngstudio.lanternleap.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ngstudio.lanternleap.R
import com.ngstudio.lanternleap.data.Catalog
import com.ngstudio.lanternleap.data.Save
import com.ngstudio.lanternleap.game.Mode
import com.ngstudio.lanternleap.level.LevelInfo
import com.ngstudio.lanternleap.ui.GameRequest
import com.ngstudio.lanternleap.ui.Nav
import com.ngstudio.lanternleap.ui.Screen
import com.ngstudio.lanternleap.ui.Toast
import com.ngstudio.lanternleap.ui.components.BodyText
import com.ngstudio.lanternleap.ui.components.CurrencyPill
import com.ngstudio.lanternleap.ui.components.RewardFx
import com.ngstudio.lanternleap.ui.components.GameButton
import com.ngstudio.lanternleap.ui.components.GameDialog
import com.ngstudio.lanternleap.ui.components.GameText
import com.ngstudio.lanternleap.ui.components.Icon
import com.ngstudio.lanternleap.ui.components.Panel
import com.ngstudio.lanternleap.ui.components.ProgressBar
import com.ngstudio.lanternleap.ui.components.RoundIconButton
import com.ngstudio.lanternleap.ui.components.SkyBackground
import com.ngstudio.lanternleap.ui.components.bob
import com.ngstudio.lanternleap.ui.components.darker
import com.ngstudio.lanternleap.ui.components.lighter
import com.ngstudio.lanternleap.ui.components.pulse
import com.ngstudio.lanternleap.ui.theme.AudioBus
import com.ngstudio.lanternleap.ui.theme.ui
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun sceneRes(realm: com.ngstudio.lanternleap.level.Realm): Int = when (realm) {
    com.ngstudio.lanternleap.level.Realm.MEADOW -> R.drawable.scene_meadow; com.ngstudio.lanternleap.level.Realm.FOREST -> R.drawable.scene_forest
    com.ngstudio.lanternleap.level.Realm.CAVES -> R.drawable.scene_caves; com.ngstudio.lanternleap.level.Realm.DESERT -> R.drawable.scene_desert
    com.ngstudio.lanternleap.level.Realm.FROST -> R.drawable.scene_frost; com.ngstudio.lanternleap.level.Realm.LAGOON -> R.drawable.scene_lagoon
    com.ngstudio.lanternleap.level.Realm.CANDY -> R.drawable.scene_candy; com.ngstudio.lanternleap.level.Realm.VOLCANO -> R.drawable.scene_volcano
    com.ngstudio.lanternleap.level.Realm.GROVE -> R.drawable.scene_grove; com.ngstudio.lanternleap.level.Realm.CLOCKWORK -> R.drawable.scene_clockwork
}

/** Painted realm panorama with slowly drifting clouds and sparkles. */
@Composable
fun SceneBackground(realm: com.ngstudio.lanternleap.level.Realm, modifier: Modifier = Modifier, dim: Float = 0f) {
    val inf = rememberInfiniteTransition(label = "scene")
    val t by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(90000, easing = LinearEasing)), label = "t")
    Box(modifier.fillMaxSize()) {
        androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(sceneRes(realm)), null, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop, alignment = Alignment.BottomCenter)
        Canvas(Modifier.fillMaxSize()) {
            for (i in 0 until 14) {
                val x = ((i * 0.137f + t * (0.6f + i % 3 * 0.25f)) % 1.1f - 0.05f) * size.width
                val y = size.height * (0.15f + (i * 0.29f % 0.55f)) + sin(t * 40f + i) * 6f
                drawCircle(Color.White.copy(alpha = 0.35f + 0.3f * sin(t * 90f + i * 1.7f).coerceAtLeast(0f)), radius = 2.2f + (i % 3), center = Offset(x, y))
            }
            if (dim > 0f) drawRect(Color.Black.copy(alpha = dim))
        }
    }
}

@Composable
fun MainScreen() {
    val next = remember(Save.progressVersion, Save.lastLevelPlayed) { Save.nextLevel() }
    Box(Modifier.fillMaxSize()) {
        if (Nav.tab == 0) SceneBackground(LevelInfo(next).realm) else SkyBackground(hills = false)
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.displayCutout)) {
            TopBar()
            Box(Modifier.weight(1f).fillMaxWidth().padding(bottom = 6.dp)) {
                when (Nav.tab) {
                    0 -> HomeTab()
                    1 -> LevelsTab()
                    2 -> StoreTab()
                    else -> ProfileTab()
                }
            }
            Dock()
        }
    }
}

@Composable
fun TopBar() {
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        val stars = remember(Save.progressVersion) { Save.totalStars() }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable(MutableInteractionSource(), null) { Nav.tab = 3 }) {
            Box(Modifier.size(42.dp).drawBehind { drawCircle(Color(0x55000000), center = center + Offset(0f, 3f)); drawCircle(Color(0xFFFFE8C8)); drawCircle(Color(0xFF8A5A34), style = Stroke(3.dp.toPx())) }, contentAlignment = Alignment.Center) {
                Icon(Save.characterPreview(), 38.dp)
            }
            Spacer(Modifier.width(6.dp))
            CurrencyPill(R.drawable.ic_star, stars)
        }
        Spacer(Modifier.weight(1f))
        CurrencyPill(R.drawable.ic_coin, Save.coins, onPlus = { Nav.tab = 2 }, fxTarget = 1)
        Spacer(Modifier.width(10.dp))
        CurrencyPill(R.drawable.ic_gem, Save.gems, onPlus = { Nav.tab = 2 }, fxTarget = 2)
        Spacer(Modifier.width(10.dp))
        RoundIconButton(R.drawable.ic_gear, { Nav.push(Screen.Settings) }, size = 40.dp)
    }
}

@Composable
fun Dock() {
    val items = listOf(R.drawable.ic_home to "Home", R.drawable.ic_map to "Levels", R.drawable.ic_shop to "Store", R.drawable.ic_profile to "Profile")
    val th = ui
    Row(Modifier.fillMaxWidth().padding(start = 120.dp, end = 120.dp, bottom = 10.dp).height(62.dp).drawBehind {
        val r = CornerRadius(26.dp.toPx(), 26.dp.toPx())
        drawRoundRect(Color(0x55000000), Offset(0f, 4.dp.toPx()), size, r)
        drawRoundRect(Brush.verticalGradient(listOf(th.panel, th.panelDark)), cornerRadius = r)
        drawRoundRect(th.panelBorder, cornerRadius = r, style = Stroke(3.dp.toPx()))
    }, horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
        items.forEachIndexed { i, (icon, label) ->
            val sel = Nav.tab == i
            val lift by animateFloatAsState(if (sel) 1f else 0f, spring(0.5f, Spring.StiffnessMediumLow), label = "dock")
            val badge = when (i) { 3 -> Save.claimableAchievements() > 0; else -> false }
            Box(Modifier.weight(1f).fillMaxHeight().clickable(MutableInteractionSource(), null) { if (!sel) { AudioBus.play("UI_TAP"); Nav.tab = i } }, contentAlignment = Alignment.Center) {
                Box(Modifier.offset(y = (-14).dp * lift).size(46.dp + 8.dp * lift).drawBehind {
                    if (lift > 0.01f) {
                        drawCircle(Color(0x44000000), center = center + Offset(0f, 4f))
                        drawCircle(Brush.verticalGradient(listOf(th.accent.lighter(0.3f), th.accent)), alpha = lift)
                        drawCircle(th.accentDark, style = Stroke(3.dp.toPx()), alpha = lift)
                    }
                }, contentAlignment = Alignment.Center) { Icon(icon, 34.dp + 6.dp * lift) }
                if (lift > 0.5f) GameText(label, 12.sp, Color.White, modifier = Modifier.align(Alignment.BottomCenter).offset(y = (-1).dp), strokeWidth = 3.5f)
                if (badge) Box(Modifier.align(Alignment.TopEnd).padding(top = 6.dp, end = 14.dp).size(11.dp).drawBehind { drawCircle(Color(0xFFF2384E)); drawCircle(Color.White, style = Stroke(1.5.dp.toPx())) })
            }
        }
    }
}

@Composable
fun HomeTab() {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var showDaily by remember { mutableStateOf(false) }
    var showSpin by remember { mutableStateOf(false) }
    var showMissions by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        Save.refreshMissions()
        if (Save.canClaimDaily() && !Save.dailyPopupShown) { Save.dailyPopupShown = true; showDaily = true }
        val notifs = com.ngstudio.lanternleap.notifications.Notifications
        if (Save.notificationsEnabled && !notifs.hasPermission(ctx) && !notifs.wasPermissionPrompted(ctx)) {
            (ctx as? com.ngstudio.lanternleap.MainActivity)?.requestNotificationPermissionIfNeeded()
        }
    }
    LaunchedEffect(com.ngstudio.lanternleap.notifications.Notifications.pendingOpenDaily) {
        if (com.ngstudio.lanternleap.notifications.Notifications.pendingOpenDaily) {
            com.ngstudio.lanternleap.notifications.Notifications.pendingOpenDaily = false
            showDaily = true
        }
    }
    LaunchedEffect(Save.progressVersion) { com.ngstudio.lanternleap.level.LevelCache.prefetch(Save.nextLevel()) }
    val next = remember(Save.progressVersion, Save.lastLevelPlayed) { Save.nextLevel() }
    val info = LevelInfo(next)
    val worldCleared = remember(Save.progressVersion, info.world) { (1..50).count { Save.isCleared(info.world * 50 + it) } }
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
        val h = maxHeight; val w = maxWidth
        val feet = h * 0.87f
        // character + pet standing on the scene's ground
        val charSize = (h * 0.56f).coerceAtMost(140.dp)
        Box(Modifier.offset(x = w * 0.29f - charSize / 2, y = feet - charSize * 0.94f)) {
            Icon(Save.characterPreview(), charSize, Modifier.bob(4.dp, 1300))
        }
        Catalog.pets.firstOrNull { it.id == Save.pet }?.let { Icon(it.preview, charSize * 0.42f, Modifier.offset(x = w * 0.29f + charSize * 0.25f, y = feet - charSize * 1.05f).bob(7.dp, 900)) }
        Logo(Modifier.align(Alignment.TopCenter).offset(y = (-4).dp), big = false)
        // play block
        Column(Modifier.offset(x = w * 0.61f - 145.dp, y = h * 0.34f).width(290.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.drawBehind { drawRoundRect(Color(0x77141030), cornerRadius = CornerRadius(14.dp.toPx())) }.padding(horizontal = 12.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                GameText("World ${info.world + 1} · ${info.worldName}", 14.sp, Color.White, strokeWidth = 3f, maxLines = 1)
            }
            Spacer(Modifier.height(6.dp))
            GameButton("PLAY  ·  Level $next", { Nav.push(Screen.Game(GameRequest(Mode.CAMPAIGN, next))) }, Modifier.fillMaxWidth().pulse(0.03f, 1100), color = ui.primary, dark = ui.primaryDark, height = 58.dp, textSize = 24.sp, icon = R.drawable.ic_play)
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                Icon(R.drawable.ic_lantern, 24.dp)
                Spacer(Modifier.width(4.dp))
                ProgressBar(worldCleared / 50f, Modifier.weight(1f), Color(0xFFFFC23A), 12.dp)
                Spacer(Modifier.width(6.dp))
                GameText("$worldCleared/50", 13.sp, strokeWidth = 3f)
            }
            // offline festival (F9): banner + one gift per festival per year
            val fest = remember { com.ngstudio.lanternleap.data.Festivals.active() }
            if (fest != null) {
                var giftTick by remember { mutableStateOf(0) }
                val canGift = remember(giftTick) { com.ngstudio.lanternleap.data.Festivals.canClaim(fest) }
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth().drawBehind { drawRoundRect(Brush.horizontalGradient(listOf(Color(0xCCB0282E), Color(0xCC5B3FB8))), cornerRadius = CornerRadius(14.dp.toPx())) }
                    .clickable(enabled = canGift) { if (com.ngstudio.lanternleap.data.Festivals.claim(fest)) { AudioBus.play("PURCHASE"); Toast.show("Festival gift: +5 gems, +300 coins!", R.drawable.ic_gift); giftTick++ } }
                    .padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(R.drawable.ic_gift, 24.dp, if (canGift) Modifier.pulse(0.12f, 700) else Modifier)
                    Spacer(Modifier.width(6.dp))
                    Column(Modifier.weight(1f)) {
                        GameText(fest.name, 14.sp, Color(0xFFFFE45A), strokeWidth = 3f, maxLines = 1, align = TextAlign.Start)
                        GameText(if (canGift) "Tap for your festival gift!" else fest.blurb, 11.sp, Color.White, strokeWidth = 2.5f, maxLines = 1, align = TextAlign.Start)
                    }
                }
            }
        }
        // side features on soft backplates
        FeatureColumn(Modifier.align(Alignment.CenterStart)) {
            FeatureButton(R.drawable.ic_calendar, "Daily", Save.canClaimDaily()) { showDaily = true }
            FeatureButton(R.drawable.ic_wheel, "Spin", Save.canSpin()) { showSpin = true }
            FeatureButton(R.drawable.ic_mission, "Missions", Save.missions.any { m -> val d = Catalog.missionPool.first { it.id == m.id }; !m.claimed && m.progress >= d.goal }) { showMissions = true }
        }
        FeatureColumn(Modifier.align(Alignment.CenterEnd)) {
            FeatureButton(R.drawable.ic_flag, if (Save.dailyChallengeAvailable()) "Challenge" else "Done", Save.dailyChallengeAvailable()) {
                val day = Save.today()
                Nav.push(Screen.Game(GameRequest(Mode.DAILY, 40 + (day % 600).toInt(), salt = day)))
            }
            FeatureButton(R.drawable.ic_rocket, "Endless", false) { Nav.push(Screen.Game(GameRequest(Mode.ENDLESS, 15, salt = System.currentTimeMillis()))) }
            FeatureButton(R.drawable.ic_trophy, "Trophies", Save.claimableAchievements() > 0) { Nav.tab = 3 }
        }
    }
    if (showDaily) DailyDialog { showDaily = false }
    if (showSpin) SpinDialog { showSpin = false }
    if (showMissions) MissionsDialog { showMissions = false }
}

@Composable
private fun FeatureColumn(modifier: Modifier, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Column(modifier.padding(horizontal = 4.dp).drawBehind {
        drawRoundRect(Color(0x55141030), cornerRadius = CornerRadius(30.dp.toPx()))
    }.padding(horizontal = 6.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(2.dp), horizontalAlignment = Alignment.CenterHorizontally, content = content)
}

@Composable
fun FeatureButton(icon: Int, label: String, badge: Boolean, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box {
            RoundIconButton(icon, onClick, size = 50.dp, modifier = if (badge) Modifier.pulse(0.05f, 1200) else Modifier)
            if (badge) Box(Modifier.align(Alignment.TopEnd).size(14.dp).drawBehind { drawCircle(Color(0xFFF2384E)); drawCircle(Color.White, style = Stroke(2.dp.toPx())) })
        }
        GameText(label, 12.sp, Color.White, strokeWidth = 3.5f, modifier = Modifier.offset(y = (-4).dp))
    }
}

// ------------------------------------------------------------------ dialogs
@Composable
fun DailyDialog(onClose: () -> Unit) {
    val can = Save.canClaimDaily()
    val idx = Save.dailyIndex()
    GameDialog(onClose) {
        Panel(Modifier.width(620.dp), title = "Daily Reward") {
            BodyText("Log in every day. Day 7 gives a big gem bonus! Streak: ${Save.dailyStreak} " + if (Save.dailyStreak == 1) "day" else "days", 14.sp, align = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                Catalog.daily.forEachIndexed { i, (type, amt) ->
                    val claimedUpTo = if (can) idx - 1 else (Save.dailyStreak - 1).mod(7)
                    val claimed = i <= claimedUpTo
                    val today = can && i == idx
                    val th = ui
                    Column(Modifier.weight(1f).height(100.dp).then(if (today) Modifier.pulse(0.04f, 1100) else Modifier).drawBehind {
                        val r = CornerRadius(14.dp.toPx())
                        drawRoundRect(if (today) th.accent else if (claimed) Color(0xFF9AD88A) else th.panelDark, cornerRadius = r)
                        drawRoundRect(if (today) th.accentDark else th.panelBorder, cornerRadius = r, style = Stroke(2.5.dp.toPx()))
                    }.padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
                        GameText("Day ${i + 1}", 13.sp, Color.White, strokeWidth = 3f)
                        Icon(when (type) { 0 -> R.drawable.ic_coin; 1 -> R.drawable.ic_gem; else -> Catalog.boosters[amt].icon }, if (i == 6) 46.dp else 36.dp)
                        if (claimed) Icon(R.drawable.ic_check, 22.dp) else GameText(when (type) { 2 -> "Boost"; else -> "$amt" }, 15.sp, Color.White, strokeWidth = 3f)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                if (can) GameButton("Claim!", {
                    val (type, amt) = Save.claimDaily()
                    AudioBus.play("REWARD")
                    Toast.show(when (type) { 0 -> "+$amt coins"; 1 -> "+$amt gems"; else -> "Booster added!" }, when (type) { 0 -> R.drawable.ic_coin; 1 -> R.drawable.ic_gem; else -> R.drawable.ic_gift })
                    if (type == 0) RewardFx.coins(amt) else if (type == 1) RewardFx.gems(amt)
                    onClose()
                }, Modifier.width(200.dp).pulse(0.04f), icon = R.drawable.ic_gift, sound = "")
                else GameButton("Come back tomorrow", onClose, Modifier.width(280.dp), color = ui.accent, dark = ui.accentDark)
            }
        }
    }
}

@Composable
fun SpinDialog(onClose: () -> Unit) {
    val prizes = Catalog.spin
    val rot = remember { Animatable(0f) }
    var spinning by remember { mutableStateOf(false) }
    var result by remember { mutableIntStateOf(-1) }
    val scope = rememberCoroutineScope()
    val total = prizes.sumOf { it.weight }
    GameDialog(onClose, dismissible = !spinning) {
        Panel(Modifier.width(640.dp), title = "Lucky Spin") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(250.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.size(236.dp).rotate(rot.value)) {
                        val n = prizes.size; val sweep = 360f / n
                        for (i in 0 until n) {
                            drawArc(Color(prizes[i].color), -90f + i * sweep - sweep / 2, sweep, true)
                            drawArc(Color(0x55FFFFFF), -90f + i * sweep - sweep / 2, sweep, true, style = Stroke(2.dp.toPx()))
                        }
                        drawCircle(Color(0xFF3A2412), style = Stroke(6.dp.toPx()))
                        for (i in 0 until 24) { val a = i / 24f * 2 * PI.toFloat(); drawCircle(if (i % 2 == 0) Color(0xFFFFF4C0) else Color(0xFFFFB84A), 3.5.dp.toPx(), center + Offset(cos(a), sin(a)) * (size.minDimension / 2 - 3.dp.toPx())) }
                    }
                    // labels
                    prizes.forEachIndexed { i, p ->
                        val a = (rot.value + i * 360f / prizes.size - 90f) / 180f * PI.toFloat()
                        Box(Modifier.offset(x = (cos(a) * 78).dp, y = (sin(a) * 78).dp), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(when (p.type) { 0 -> R.drawable.ic_coin; 1 -> R.drawable.ic_gem; else -> if (p.amount == 0) R.drawable.ic_shield else R.drawable.ic_magnet }, 26.dp)
                                GameText(if (p.type == 2) "" else p.label, 12.sp, strokeWidth = 3f)
                            }
                        }
                    }
                    Icon(R.drawable.ic_lantern, 56.dp)
                    Canvas(Modifier.size(250.dp)) {
                        val p = Path().apply { moveTo(size.width / 2 - 14.dp.toPx(), 0f); lineTo(size.width / 2 + 14.dp.toPx(), 0f); lineTo(size.width / 2, 26.dp.toPx()); close() }
                        drawPath(p, Color(0xFFF2384E)); drawPath(p, Color(0xFF3A0A10), style = Stroke(3.dp.toPx()))
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    BodyText("One free spin every day. Rewards are in-game only.", 14.sp)
                    Spacer(Modifier.height(6.dp))
                    BodyText("Odds:", 13.sp, bold = true)
                    Column(Modifier.height(120.dp).verticalScroll(rememberScrollState())) {
                        prizes.forEach { p -> BodyText("• " + (when (p.type) { 0 -> "${p.amount} coins"; 1 -> "${p.amount} gem" + if (p.amount > 1) "s" else ""; else -> p.label + " booster" }) + " - " + "%.0f%%".format(p.weight * 100f / total), 12.sp, ui.textDim) }
                    }
                    Spacer(Modifier.height(8.dp))
                    if (result >= 0) GameText("You won ${prizes[result].let { if (it.type == 2) it.label else it.label + if (it.type == 0) " coins" else " gems" }}!", 18.sp, Color(0xFFFFE45A))
                    else if (Save.canSpin()) GameButton(if (spinning) "Spinning…" else "SPIN!", {
                        if (spinning) return@GameButton
                        spinning = true
                        val idx = Save.spinNow()
                        val target = 360f * 6 - idx * 360f / prizes.size
                        scope.launch {
                            var lastTick = 0
                            rot.animateTo(rot.value + target - rot.value % 360f, tween(4200, easing = CubicBezierEasing(0.1f, 0.7f, 0.2f, 1f))) {
                                val tick = (value / (360f / prizes.size)).toInt(); if (tick != lastTick) { lastTick = tick; AudioBus.play("SPIN_TICK") }
                            }
                            result = idx; spinning = false; AudioBus.play("REWARD")
                            prizes[idx].let { p -> if (p.type == 0) RewardFx.coins(p.amount) else if (p.type == 1) RewardFx.gems(p.amount) }
                        }
                    }, Modifier.fillMaxWidth().pulse(0.04f), color = ui.accent, dark = ui.accentDark, enabled = !spinning)
                    else GameText("Come back tomorrow!", 16.sp)
                }
            }
        }
    }
}

@Composable
fun MissionsDialog(onClose: () -> Unit) {
    GameDialog(onClose) {
        Panel(Modifier.width(560.dp), title = "Daily Missions") {
            Save.missions.forEach { m ->
                val def = Catalog.missionPool.first { it.id == m.id }
                Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(R.drawable.ic_mission, 38.dp)
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        BodyText(def.text.format(def.goal), 15.sp, bold = true)
                        ProgressBar(m.progress / def.goal.toFloat(), height = 12.dp)
                        BodyText("${m.progress.coerceAtMost(def.goal)} / ${def.goal}", 11.sp, ui.textDim)
                    }
                    Spacer(Modifier.width(8.dp))
                    when {
                        m.claimed -> Icon(R.drawable.ic_check, 36.dp)
                        m.progress >= def.goal -> GameButton("+${def.reward}", { val r = Save.claimMission(m.id); if (r > 0) { Toast.show("+$r coins", R.drawable.ic_coin); RewardFx.coins(r) } }, height = 40.dp, textSize = 16.sp, icon = R.drawable.ic_coin, iconSize = 22.dp, sound = "REWARD")
                        else -> Row(verticalAlignment = Alignment.CenterVertically) { Icon(R.drawable.ic_coin, 22.dp); BodyText("${def.reward}", 14.sp, bold = true) }
                    }
                }
            }
            BodyText("New missions every day.", 12.sp, ui.textDim, align = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
    }
}
