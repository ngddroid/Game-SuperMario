package com.ngstudio.lanternleap.ui.screens

import android.os.Handler
import android.os.Looper
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.ngstudio.lanternleap.BuildConfig
import com.ngstudio.lanternleap.R
import com.ngstudio.lanternleap.ads.Ads
import com.ngstudio.lanternleap.data.RunExtras
import com.ngstudio.lanternleap.data.Save
import com.ngstudio.lanternleap.game.GameListener
import com.ngstudio.lanternleap.game.GameWorld
import com.ngstudio.lanternleap.game.HudState
import com.ngstudio.lanternleap.game.Mode
import com.ngstudio.lanternleap.game.RunResult
import com.ngstudio.lanternleap.level.Level
import com.ngstudio.lanternleap.level.LevelCatalog
import com.ngstudio.lanternleap.level.LevelGenerator
import com.ngstudio.lanternleap.level.LevelInfo
import com.ngstudio.lanternleap.render.ControlPrefs
import com.ngstudio.lanternleap.render.GameView
import com.ngstudio.lanternleap.render.TouchControls
import com.ngstudio.lanternleap.ui.GameRequest
import com.ngstudio.lanternleap.ui.Nav
import com.ngstudio.lanternleap.ui.Screen
import com.ngstudio.lanternleap.ui.Toast
import com.ngstudio.lanternleap.ui.components.BodyText
import com.ngstudio.lanternleap.ui.components.bumpOn
import com.ngstudio.lanternleap.ui.components.GameButton
import com.ngstudio.lanternleap.ui.components.GameDialog
import com.ngstudio.lanternleap.ui.components.GameText
import com.ngstudio.lanternleap.ui.components.Icon
import com.ngstudio.lanternleap.ui.components.Panel
import com.ngstudio.lanternleap.ui.components.ProgressBar
import com.ngstudio.lanternleap.ui.components.RoundIconButton
import com.ngstudio.lanternleap.ui.components.bob
import com.ngstudio.lanternleap.ui.components.formatNum
import com.ngstudio.lanternleap.ui.components.pulse
import com.ngstudio.lanternleap.ui.theme.AudioBus
import com.ngstudio.lanternleap.ui.theme.ui
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import androidx.compose.foundation.clickable

private fun songFor(info: LevelInfo) = listOf("MEADOW", "FOREST", "CAVES", "DESERT", "FROST", "LAGOON", "CANDY", "VOLCANO", "GROVE", "CLOCKWORK")[info.realm.ordinal]

@Composable
fun GameScreen(req: GameRequest) {
    val ctx = LocalContext.current
    val controls = remember { TouchControls().apply { prefs = ControlPrefs(Save.controlScale, Save.controlOpacity, Save.leftHanded, Save.oneThumb, Save.vibration, Save.ctlPositions) } }
    val gv = remember { GameView(ctx, controls) }
    var level by remember { mutableStateOf<Level?>(null) }
    var hud by remember { mutableStateOf<HudState?>(null) }
    var paused by remember { mutableStateOf(false) }
    var ready by remember { mutableStateOf(false) }
    var intro by remember { mutableStateOf(true) }
    var result by remember { mutableStateOf<RunResult?>(null) }
    var reward by remember { mutableStateOf<Save.Reward?>(null) }
    var helpOffer by remember { mutableStateOf(false) }
    var fps by remember { mutableIntStateOf(0) }
    var banner by remember { mutableStateOf<String?>(null) }
    val main = remember { Handler(Looper.getMainLooper()) }
    val isCampaign = req.mode == Mode.CAMPAIGN

    fun extras(w: GameWorld?) = RunExtras(w?.stomps ?: 0, w?.twirls ?: 0, w?.cratesOpened ?: 0, w?.checkpointsLit ?: 0)

    val listener = remember {
        object : GameListener {
            override fun onHud(h: HudState) { main.post { hud = h } }
            override fun onDeath(deaths: Int, gameOver: Boolean) {
                main.post { if (isCampaign && deaths == 5 && !req.helping) { helpOffer = true; paused = true; gv.setGamePaused(true) } }
            }
            override fun onComplete(r: RunResult) {
                main.post {
                    val w = gv.world
                    when (req.mode) {
                        Mode.CAMPAIGN -> { if (r.completed) {
                            reward = Save.applyResult(r, extras(w)); result = r
                            com.ngstudio.lanternleap.level.LevelCache.prefetch(r.level + 1)
                            w?.let { gw -> val data = gw.ghostRec.copyOf(gw.ghostLen); Thread { com.ngstudio.lanternleap.data.Ghosts.saveIfBetter(r.level, r.timeUsed, data, data.size) }.start() }
                        } }
                        Mode.DAILY -> { val g = Save.applyDaily(r.completed, r.coins, extras(w)); reward = Save.Reward(r.coins, g, false, 0, 0); result = r }
                        Mode.ENDLESS -> {
                            if (r.completed) {
                                Save.addCoins(r.coins)
                                Nav.replace(Screen.Game(GameRequest(Mode.ENDLESS, (req.level + 18).coerceAtMost(LevelCatalog.TOTAL_LEVELS), endlessStage = req.endlessStage + 1, carryScore = r.score, carryHearts = r.heartsLeft, salt = req.salt + 1)))
                            } else { Save.applyEndless(r.score, r.coins, extras(w)); result = r; AudioBus.jingle?.invoke("FAIL") }
                        }
                    }
                }
            }
            override fun onEvent(e: Int) {
                main.post {
                    when (e) {
                        GameWorld.EVT_WIN -> AudioBus.jingle?.invoke("VICTORY")
                        GameWorld.EVT_BOSS_START -> { AudioBus.jingle?.invoke("BOSS_INTRO"); AudioBus.music?.invoke("BOSS") }
                        GameWorld.EVT_BOSS_DEFEATED -> { banner = "Boss defeated!" }
                        GameWorld.EVT_COMET_START -> AudioBus.comet?.invoke(true)
                        GameWorld.EVT_COMET_END -> AudioBus.comet?.invoke(false)
                        GameWorld.EVT_TIME_WARN -> { AudioBus.tempoBoost?.invoke(true); banner = "Hurry up!" }
                        GameWorld.EVT_CHECKPOINT -> banner = "Checkpoint!"
                        GameWorld.EVT_GEM -> banner = "Star Gem!"
                        GameWorld.EVT_COMBO -> banner = "Combo x${gv.world?.combo ?: 3}!"
                    }
                }
            }
        }
    }

    // generate the level off the main thread, then start it
    LaunchedEffect(req) {
        var ghost: FloatArray? = null
        val t0 = System.nanoTime()
        val lvl = withContext(Dispatchers.Default) {
            if (req.mode == Mode.CAMPAIGN) ghost = com.ngstudio.lanternleap.data.Ghosts.load(req.level)?.data
            if (req.mode == Mode.CAMPAIGN) com.ngstudio.lanternleap.level.LevelCache.get(req.level) else LevelGenerator.generateFree(req.level, req.salt)
        }
        level = lvl
        if (BuildConfig.DEBUG_TOOLS) android.util.Log.i("LanternPerf", "level ${req.level} generated in ${(System.nanoTime() - t0) / 1_000_000} ms, attempts=${lvl.generationAttempts}")
        if (isCampaign) Save.lastLevelPlayed = req.level
        val cfg = Save.runConfig(req.level, req.mode, req.boosters, req.endlessStage, req.carryScore, req.carryHearts, req.helping, ghost, req.trySkin)
        if (BuildConfig.DEBUG_TOOLS && Save.debugAutopilot) gv.enableDemoPilot()
        gv.start(lvl, cfg, listener) { main.post { ready = true } }
        AudioBus.tempoBoost?.invoke(false); AudioBus.comet?.invoke(false)
        AudioBus.music?.invoke(songFor(lvl.info))
    }
    LaunchedEffect(ready) { if (ready) { delay(1700); intro = false } }
    LaunchedEffect(banner) { if (banner != null) { delay(1400); banner = null } }
    LaunchedEffect(Unit) { gv.fpsListener = { f -> if (BuildConfig.DEBUG) android.util.Log.i("LanternFPS", "fps=$f"); if (Save.showFps) main.post { fps = f } } }

    fun setPaused(p: Boolean) { paused = p; gv.setGamePaused(p); AudioBus.paused?.invoke(p) }

    DisposableEffect(controls) {
        val router = com.ngstudio.lanternleap.render.InputRouter
        router.controls = controls
        router.onPause = { if (result == null && !helpOffer && !paused) setPaused(true) }
        onDispose { if (router.controls === controls) { router.controls = null; router.onPause = null } }
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val obs = LifecycleEventObserver { _, e ->
            when (e) {
                Lifecycle.Event.ON_PAUSE -> { gv.onPause(); if (result == null && !helpOffer) setPaused(true) }
                Lifecycle.Event.ON_RESUME -> gv.onResume()
                else -> {}
            }
        }
        lifecycle.addObserver(obs)
        onDispose { lifecycle.removeObserver(obs); gv.onPause(); AudioBus.paused?.invoke(false); AudioBus.tempoBoost?.invoke(false); AudioBus.comet?.invoke(false) }
    }
    BackHandler(result == null) { setPaused(!paused) }

    Box(Modifier.fillMaxSize().background(Color(0xFF0F1B3D))) {
        AndroidView({ gv }, Modifier.fillMaxSize())
        // HUD
        hud?.let { h -> if (!intro) Hud(h, req, fps) { setPaused(true) } }
        // floating banner
        AnimatedVisibility(banner != null, Modifier.align(Alignment.TopCenter).padding(top = 64.dp), enter = fadeIn() + androidx.compose.animation.scaleIn(initialScale = 0.7f), exit = fadeOut()) {
            GameText(banner ?: "", 30.sp, Color(0xFFFFE45A))
        }
        // intro card
        AnimatedVisibility(intro, enter = fadeIn(), exit = fadeOut(tween(400)) + slideOutVertically { -it / 3 }) {
            val info = LevelInfo(req.level)
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xEE0F1B3D), Color(0xCC2A1A5A)))), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    GameText(when (req.mode) { Mode.DAILY -> "Daily Challenge"; Mode.ENDLESS -> "Endless Dash · Stage ${req.endlessStage + 1}"; else -> info.title }, 44.sp, Color(0xFFFFE45A))
                    if (req.mode == Mode.CAMPAIGN) GameText("World ${info.world + 1} · ${info.worldName}", 22.sp)
                    if (req.trySkin != null) GameText("Test run: try this character for one level!", 16.sp, Color(0xFF8CFF8A))
                    if (req.mode == Mode.ENDLESS) GameText("Score ${formatNum(req.carryScore)}", 22.sp)
                    Spacer(Modifier.height(12.dp))
                    val introSkin = req.trySkin ?: Save.skin
                    Icon(if (introSkin == "explorer") R.drawable.rufi_jump_pose else (com.ngstudio.lanternleap.data.Animals.list.firstOrNull { "an_" + it.id == introSkin }?.preview ?: com.ngstudio.lanternleap.data.Catalog.skins.firstOrNull { it.id == introSkin }?.preview ?: R.drawable.rufi_jump_pose), 120.dp, Modifier.bob(8.dp, 600))
                    if (!ready) GameText("Building the level…", 16.sp)
                    else if (req.helping) GameText("Helping Hand: you start with a Sprout Shield!", 16.sp, Color(0xFF8CFF8A))
                }
            }
        }
    }

    if (paused && result == null && !helpOffer) PauseDialog(req, onResume = { setPaused(false) }, onRestart = { Nav.replace(Screen.Game(GameRequest(req.mode, req.level, emptySet(), req.endlessStage, req.carryScore, req.carryHearts, req.salt))) })
    if (helpOffer) HelpDialog(req, onKeep = { helpOffer = false; setPaused(false) })
    result?.let { r -> ResultsDialog(req, r, reward) }
}

@Composable
private fun Hud(h: HudState, req: GameRequest, fps: Int, onPause: () -> Unit) {
    Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.displayCutout).padding(horizontal = 12.dp, vertical = 6.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.hudPill().padding(horizontal = 8.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                for (i in 0 until h.maxHearts) Icon(R.drawable.ic_heart, 26.dp, Modifier.bumpOn(i < h.hearts, 0.35f).alpha(if (i < h.hearts) 1f else 0.25f))
            }
            Spacer(Modifier.width(8.dp))
            Row(Modifier.hudPill().padding(horizontal = 8.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(R.drawable.ic_coin, 26.dp, Modifier.bumpOn(h.coins, 0.25f)); Spacer(Modifier.width(4.dp)); GameText("${h.coins}", 18.sp, strokeWidth = 3f)
            }
            Spacer(Modifier.width(8.dp))
            if (req.mode != Mode.ENDLESS) Row(Modifier.hudPill().padding(horizontal = 8.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                for (k in 0 until 3) { val got = h.gems and (1 shl k) != 0; Icon(R.drawable.ic_gem, 24.dp, Modifier.bumpOn(got, 0.7f).alpha(if (got) 1f else 0.22f)) }
            }
            Spacer(Modifier.weight(1f))
            if (fps > 0) GameText("$fps fps", 14.sp, Color(0xFF8CFF8A), strokeWidth = 3f)
            Spacer(Modifier.width(8.dp))
            Row(Modifier.hudPill().padding(horizontal = 8.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(R.drawable.ic_timer, 24.dp); Spacer(Modifier.width(4.dp))
                GameText("${h.time}", 18.sp, if (h.timeWarn) Color(0xFFFF6A6A) else Color.White, strokeWidth = 3f, modifier = if (h.timeWarn) Modifier.pulse(0.08f, 700) else Modifier)
            }
            Spacer(Modifier.width(8.dp))
            Row(Modifier.hudPill().padding(horizontal = 10.dp, vertical = 5.dp)) { GameText(formatNum(h.score), 16.sp, Color(0xFFFFE45A), strokeWidth = 3f) }
            Spacer(Modifier.width(8.dp))
            RoundIconButton(R.drawable.ic_pause, onPause, size = 42.dp)
        }
        if (h.bossName == null && req.mode != Mode.ENDLESS) Box(Modifier.align(Alignment.TopCenter).padding(top = 50.dp).width(260.dp).height(20.dp)) {
            ProgressBar(h.progress, Modifier.align(Alignment.Center), Color(0xFFFFC23A), 10.dp)
            androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
                Icon(req.trySkin?.let { k -> com.ngstudio.lanternleap.data.Animals.list.firstOrNull { "an_" + it.id == k }?.preview ?: com.ngstudio.lanternleap.data.Catalog.skins.firstOrNull { it.id == k }?.preview } ?: com.ngstudio.lanternleap.data.Save.characterPreview(), 24.dp, Modifier.offset(x = maxWidth * h.progress - 12.dp, y = (-4).dp))
            }
            Icon(R.drawable.ic_lantern, 22.dp, Modifier.align(Alignment.CenterEnd).offset(x = 14.dp))
        }
        if (h.bossName != null) Column(Modifier.align(Alignment.TopCenter).padding(top = 48.dp).width(320.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            GameText(h.bossName, 18.sp, Color(0xFFFF8A8A), strokeWidth = 4f)
            ProgressBar(h.bossHp / h.bossMax.coerceAtLeast(1).toFloat(), Modifier.fillMaxWidth(), Color(0xFFF2384E), 14.dp)
        }
        if (h.combo >= 2) GameText("x${h.combo}", 26.sp, Color(0xFFFFB84A), modifier = Modifier.align(Alignment.CenterStart).padding(start = 8.dp))
    }
}

private fun Modifier.hudPill() = this.drawBehind {
    val r = CornerRadius(size.height / 2)
    drawRoundRect(Color(0x99141030), cornerRadius = r)
    drawRoundRect(Color(0x55FFFFFF), cornerRadius = r, style = Stroke(1.5.dp.toPx()))
}

@Composable
private fun PauseDialog(req: GameRequest, onResume: () -> Unit, onRestart: () -> Unit) {
    GameDialog(onResume) {
        Panel(Modifier.width(420.dp), title = "Paused") {
            GameButton("Resume", onResume, Modifier.fillMaxWidth().pulse(0.03f), icon = R.drawable.ic_play, height = 54.dp, textSize = 22.sp)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GameButton("Restart", onRestart, Modifier.weight(1f), icon = R.drawable.ic_replay, color = ui.accent, dark = ui.accentDark, height = 46.dp, textSize = 17.sp, iconSize = 24.dp)
                GameButton("Home", { Nav.reset(Screen.Main) }, Modifier.weight(1f), icon = R.drawable.ic_home, color = Color(0xFF9AA6B4), dark = Color(0xFF5A6470), height = 46.dp, textSize = 17.sp, iconSize = 24.dp)
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                Icon(R.drawable.ic_music, 26.dp)
                GameSwitch(Save.music > 0.01f) { Save.music = if (it) 0.8f else 0f; Save.saveSettings(); AudioBus.volumes?.invoke(Save.music, Save.sfx) }
                Spacer(Modifier.width(24.dp))
                Icon(R.drawable.ic_sound, 26.dp)
                GameSwitch(Save.sfx > 0.01f) { Save.sfx = if (it) 0.9f else 0f; Save.saveSettings(); AudioBus.volumes?.invoke(Save.music, Save.sfx) }
            }
            if (req.mode == Mode.CAMPAIGN) BodyText("Tip: tap JUMP in mid-air for a Tail Twirl!", 12.sp, ui.textDim, align = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
        }
    }
}

@Composable
private fun HelpDialog(req: GameRequest, onKeep: () -> Unit) {
    GameDialog(onKeep, dismissible = false) {
        Panel(Modifier.width(480.dp), title = "Helping Hand") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(R.drawable.ic_shield, 72.dp, Modifier.bob(4.dp)); Spacer(Modifier.width(10.dp))
                BodyText("This one is tricky! Restart with a free Sprout Shield? (Mighty Rufi can take an extra hit.)", 15.sp)
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GameButton("Keep trying", onKeep, Modifier.weight(1f), color = Color(0xFF9AA6B4), dark = Color(0xFF5A6470), height = 46.dp, textSize = 16.sp)
                GameButton("Yes, help me!", { Nav.replace(Screen.Game(GameRequest(req.mode, req.level, req.boosters, helping = true))) }, Modifier.weight(1.3f).pulse(0.03f), height = 46.dp, textSize = 17.sp)
            }
            if (Ads.rewarded.available && req.level < LevelCatalog.TOTAL_LEVELS) {
                Spacer(Modifier.height(8.dp))
                GameButton("Skip level (watch ad)", {
                    Ads.rewarded.show("skip_level", onReward = { Save.unlockByAd(req.level + 1); Toast.show("Level ${req.level + 1} unlocked!"); Nav.replace(Screen.Game(GameRequest(Mode.CAMPAIGN, req.level + 1))) })
                }, Modifier.fillMaxWidth(), icon = R.drawable.ic_ad, color = ui.accent, dark = ui.accentDark, height = 42.dp, textSize = 15.sp, iconSize = 22.dp)
            }
        }
    }
}

@Composable
private fun ResultsDialog(req: GameRequest, r: RunResult, reward: Save.Reward?) {
    val starAnims = remember { List(3) { Animatable(0f) } }
    val tally = remember { Animatable(0f) }
    var doubled by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(350)
        for (i in 0 until r.stars) { starAnims[i].animateTo(1f, spring(0.4f, Spring.StiffnessMediumLow)); AudioBus.play("STAR", 1f + i * 0.12f); delay(160) }
        val target = (reward?.coins ?: r.coins).toFloat()
        var lastTick = -1
        // at most ~10 tally ticks however many coins, so it never turns into a buzz
        tally.animateTo(target, tween(1000)) { val tick = (value / target.coerceAtLeast(1f) * 10f).toInt(); if (tick != lastTick) { lastTick = tick; AudioBus.play("COIN_TALLY", 1f + tick * 0.04f) } }
    }
    val endless = req.mode == Mode.ENDLESS
    val skipScope = androidx.compose.runtime.rememberCoroutineScope()
    GameDialog({}, dismissible = false) {
        Panel(Modifier.width(560.dp), title = if (endless) "Game Over" else if (req.mode == Mode.DAILY) "Challenge Complete!" else "Lantern Lit!") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(if (Save.skin != "explorer") Save.characterPreview() else if (endless) R.drawable.rufi_wave else R.drawable.rufi_hero_pose, 130.dp, Modifier.bob(6.dp, 800))
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (!endless) Box(contentAlignment = Alignment.Center) {
                        if (r.completed) com.ngstudio.lanternleap.ui.components.GlowRays(Modifier.size(width = 200.dp, height = 120.dp).alpha((starAnims[0].value).coerceIn(0f, 1f)))
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (i in 0 until 3) Box(contentAlignment = Alignment.Center) {
                            Icon(R.drawable.ic_star_empty, 56.dp)
                            Icon(R.drawable.ic_star, 56.dp, Modifier.scale(starAnims[i].value).alpha(starAnims[i].value.coerceIn(0f, 1f)))
                        }
                        }
                    } else {
                        GameText("Score ${formatNum(r.score)}", 30.sp, Color(0xFFFFE45A))
                        GameText("Best ${formatNum(Save.endlessBest)}", 18.sp)
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, null) {
                        // tap to skip the count-up
                        skipScope.launch { tally.snapTo((reward?.coins ?: r.coins).toFloat()) }
                    }) {
                        Icon(R.drawable.ic_coin, 34.dp); GameText("+${tally.value.toInt()}" + if (doubled) " x2" else "", 26.sp)
                        if ((reward?.gems ?: 0) > 0) { Spacer(Modifier.width(14.dp)); Icon(R.drawable.ic_gem, 32.dp); GameText("+${reward!!.gems}", 26.sp) }
                    }
                    if (!endless) Row(verticalAlignment = Alignment.CenterVertically) {
                        for (k in 0 until 3) Icon(R.drawable.ic_gem, 24.dp, Modifier.alpha(if (r.gemsMask and (1 shl k) != 0) 1f else 0.25f))
                        Spacer(Modifier.width(8.dp)); BodyText("Coins ${r.coins}/${r.totalCoins} · ${r.timeUsed.toInt()}s", 13.sp, ui.textDim)
                    }
                    if (reward?.firstClear == true && LevelInfo(r.level).isBoss) GameText("Boss bonus +5 gems!", 16.sp, Color(0xFF8CF0FF))
                    reward?.newAnimal?.let { aid ->
                        val an = com.ngstudio.lanternleap.data.Animals.list.firstOrNull { it.id == aid }
                        if (an != null) {
                            var equipped by remember { mutableStateOf(false) }
                            Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(an.preview, 46.dp)
                                Column { GameText("Secret friend found!", 15.sp, Color(0xFFFFC23A), strokeWidth = 3.5f); BodyText(an.name, 13.sp, bold = true) }
                                Spacer(Modifier.width(8.dp))
                                if (!equipped) GameButton("Play as", { Save.equipSkin("an_" + an.id); equipped = true }, height = 38.dp, textSize = 14.sp, color = ui.accent, dark = ui.accentDark)
                            }
                        }
                    }
                    reward?.newTheme?.let { tid ->
                        val spec = com.ngstudio.lanternleap.ui.theme.ThemeBook.spec(tid)
                        var applied by remember { mutableStateOf(false) }
                        Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(R.drawable.ic_palette, 30.dp)
                            Spacer(Modifier.width(6.dp))
                            Column { GameText("New theme found!", 15.sp, Color(0xFFFFE45A), strokeWidth = 3.5f); BodyText(spec.name, 13.sp, bold = true) }
                            Spacer(Modifier.width(8.dp))
                            if (!applied) GameButton("Apply", { Save.equipTheme(tid); applied = true }, height = 38.dp, textSize = 14.sp, color = ui.accent, dark = ui.accentDark)
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GameButton(null, { Nav.reset(Screen.Main) }, height = 50.dp, icon = R.drawable.ic_home, color = Color(0xFF9AA6B4), dark = Color(0xFF5A6470))
                GameButton(null, { Nav.replace(Screen.Game(GameRequest(req.mode, if (endless) 15 else req.level, salt = if (endless) System.currentTimeMillis() else req.salt))) }, height = 50.dp, icon = R.drawable.ic_replay, color = ui.accent, dark = ui.accentDark)
                if (Ads.rewarded.available && !doubled && (reward?.coins ?: 0) > 0) GameButton("x2", {
                    Ads.rewarded.show("double_coins", onReward = { Save.addCoins(reward?.coins ?: r.coins); doubled = true; Toast.show("Coins doubled!", R.drawable.ic_double) })
                }, height = 50.dp, icon = R.drawable.ic_ad, color = Color(0xFF9A6AFF), dark = Color(0xFF4A2AB8))
                if (req.mode == Mode.CAMPAIGN && r.level < LevelCatalog.TOTAL_LEVELS) GameButton("Next", { Nav.replace(Screen.Game(GameRequest(Mode.CAMPAIGN, r.level + 1))) }, Modifier.weight(1f).pulse(0.03f), icon = R.drawable.ic_play, height = 50.dp, textSize = 22.sp)
                else GameButton("Home", { Nav.reset(Screen.Main) }, Modifier.weight(1f), height = 50.dp, textSize = 22.sp)
            }
            if (BuildConfig.DEBUG && Ads.rewarded.available) BodyText("Debug: ad buttons use a simulated video.", 10.sp, ui.textDim, align = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
        if (r.completed && !endless) com.ngstudio.lanternleap.ui.components.ConfettiBurst(Modifier.matchParentSize())
    }
}

@Suppress("unused") private val unusedSize = Modifier.size(1.dp)
