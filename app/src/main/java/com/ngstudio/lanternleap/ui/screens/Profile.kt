package com.ngstudio.lanternleap.ui.screens

import android.content.Intent
import android.net.Uri
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.ngstudio.lanternleap.BuildConfig
import com.ngstudio.lanternleap.R
import com.ngstudio.lanternleap.data.Catalog
import com.ngstudio.lanternleap.data.Save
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
import com.ngstudio.lanternleap.ui.components.RoundIconButton
import com.ngstudio.lanternleap.ui.components.SkyBackground
import com.ngstudio.lanternleap.ui.components.bob
import com.ngstudio.lanternleap.ui.components.formatNum
import com.ngstudio.lanternleap.ui.theme.AudioBus
import com.ngstudio.lanternleap.ui.theme.ui

@Composable
fun ProfileTab() {
    val ver = Save.progressVersion
    Row(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 2.dp)) {
        Panel(Modifier.width(300.dp).fillMaxHeight(), title = "Rufi") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Save.characterPreview(), 104.dp, Modifier.bob(4.dp))
                Column {
                    GameText(Save.characterName(), 17.sp, ui.text, stroke = Color.Transparent, strokeWidth = 0f, align = TextAlign.Start)
                    val clears = remember(ver) { Save.clearedCount() }
                    BodyText("Explorer rank ${1 + clears / 25}", 13.sp, ui.textDim)
                    BodyText("Endless best: ${formatNum(Save.endlessBest)}", 13.sp, ui.textDim)
                }
            }
            val stats = remember(ver, Save.stats) {
                listOf(
                    Triple(R.drawable.ic_flag, "Levels cleared", Save.clearedCount().toLong()), Triple(R.drawable.ic_star, "Stars", Save.totalStars().toLong()),
                    Triple(R.drawable.ic_gem, "Star Gems found", Save.stat("gems")), Triple(R.drawable.ic_coin, "Coins earned", Save.stat("coins")),
                    Triple(R.drawable.ic_skull, "Bosses beaten", Save.stat("bosses")), Triple(R.drawable.ic_bolt, "Enemies stomped", Save.stat("stomps")), Triple(R.drawable.ic_bolt, "Foes blasted", Save.stat("zaps")), Triple(R.drawable.ic_bolt, "Power Cores earned", Save.stat("coresEarned")),
                    Triple(R.drawable.ic_timer, "Minutes played", Save.stat("playSec") / 60),
                    Triple(R.drawable.ic_palette, "Themes found", Save.themesOwned().toLong()),
                    Triple(R.drawable.ic_paw, "Characters owned", (Save.owned.count { it.startsWith("skin:") } + 1).toLong()),
                )
            }
            Column(Modifier.verticalScroll(rememberScrollState())) {
                stats.forEach { (ic, label, v) -> Row(Modifier.padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) { Icon(ic, 22.dp); Spacer(Modifier.width(6.dp)); BodyText(label, 13.sp, modifier = Modifier.weight(1f)); BodyText(formatNum(v.toInt()), 14.sp, bold = true) } }
            }
        }
        Spacer(Modifier.width(12.dp))
        var album by remember { mutableStateOf(false) }
        Panel(Modifier.weight(1f).fillMaxHeight(), title = if (album) "Sticker Album" else "Trophies") {
            Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GameButton("Trophies", { album = false }, Modifier.weight(1f), height = 32.dp, textSize = 13.sp, icon = R.drawable.ic_trophy, iconSize = 18.dp,
                    color = if (!album) ui.accent else Color(0xFF9AA6B4), dark = if (!album) ui.accentDark else Color(0xFF5A6470))
                GameButton("Stickers", { album = true }, Modifier.weight(1f), height = 32.dp, textSize = 13.sp, icon = R.drawable.ic_star, iconSize = 18.dp,
                    color = if (album) ui.accent else Color(0xFF9AA6B4), dark = if (album) ui.accentDark else Color(0xFF5A6470))
            }
            if (album) { StickerAlbum(); return@Panel }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(Catalog.achievements, key = { it.id }) { a ->
                    val prog = Save.achievementProgress(a); val done = prog >= a.goal; val claimed = a.id in Save.achievementsClaimed
                    Row(Modifier.fillMaxWidth().drawBehind { drawRoundRect(Color(0x18000000), cornerRadius = CornerRadius(14.dp.toPx())) }.padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(if (claimed || done) R.drawable.ic_trophy else R.drawable.ic_lock, 34.dp)
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            BodyText(a.title, 14.sp, bold = true); BodyText(a.desc, 11.sp, ui.textDim)
                            ProgressBar((prog.toFloat() / a.goal).coerceAtMost(1f), height = 8.dp)
                        }
                        Spacer(Modifier.width(8.dp))
                        when {
                            claimed -> Icon(R.drawable.ic_check, 30.dp)
                            done -> GameButton("+${a.gems}", { if (Save.claimAchievement(a)) { Toast.show("+${a.gems} gems", R.drawable.ic_gem); com.ngstudio.lanternleap.ui.components.RewardFx.gems(a.gems) } }, height = 38.dp, textSize = 15.sp, icon = R.drawable.ic_gem, iconSize = 20.dp, sound = "REWARD")
                            else -> Row(verticalAlignment = Alignment.CenterVertically) { Icon(R.drawable.ic_gem, 20.dp); BodyText("${a.gems}", 13.sp, bold = true) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GameSwitch(on: Boolean, onChange: (Boolean) -> Unit) {
    val t by animateFloatAsState(if (on) 1f else 0f, label = "sw")
    val th = ui
    Box(Modifier.size(56.dp, 30.dp).clickable(MutableInteractionSource(), null) { AudioBus.tap(); onChange(!on) }.drawBehind {
        val r = CornerRadius(size.height / 2)
        drawRoundRect(androidx.compose.ui.graphics.lerp(Color(0xFFB8B8C8), th.primary, t), cornerRadius = r)
        drawRoundRect(Color(0x55000000), cornerRadius = r, style = Stroke(2.dp.toPx()))
        val cx = size.height / 2 + (size.width - size.height) * t
        drawCircle(Color(0x33000000), size.height / 2 - 2.dp.toPx(), Offset(cx, size.height / 2 + 2.dp.toPx()))
        drawCircle(Color.White, size.height / 2 - 3.dp.toPx(), Offset(cx, size.height / 2))
    })
}

@Composable
private fun SettingRow(icon: Int, label: String, content: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, 28.dp); Spacer(Modifier.width(8.dp)); BodyText(label, 15.sp, modifier = Modifier.weight(1f)); content()
    }
}

/** Game-styled slider: a chunky rounded track and a round, outlined thumb (instead of the stock thin bar + end dot). */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun GameSlider(v: Float, range: ClosedFloatingPointRange<Float> = 0f..1f, onChange: (Float) -> Unit) {
    val fill = ui.primary; val knob = ui.accent; val knobDark = ui.accentDark
    Slider(v, onChange, Modifier.width(190.dp), valueRange = range, onValueChangeFinished = { Save.saveSettings(); AudioBus.tap() },
        thumb = {
            androidx.compose.foundation.Canvas(Modifier.size(28.dp)) {
                drawCircle(Color(0x40000000), size.minDimension / 2, center + androidx.compose.ui.geometry.Offset(0f, 2.dp.toPx()))
                drawCircle(knobDark, size.minDimension / 2)
                drawCircle(knob, size.minDimension / 2 - 3.dp.toPx())
                drawCircle(Color.White.copy(alpha = 0.55f), size.minDimension / 5, center + androidx.compose.ui.geometry.Offset(-3.dp.toPx(), -4.dp.toPx()))
            }
        },
        track = { st ->
            val frac = ((st.value - st.valueRange.start) / (st.valueRange.endInclusive - st.valueRange.start)).coerceIn(0f, 1f)
            androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(12.dp)) {
                val r = androidx.compose.ui.geometry.CornerRadius(size.height / 2)
                drawRoundRect(Color(0x33000000), cornerRadius = r)
                drawRoundRect(fill, size = androidx.compose.ui.geometry.Size(size.width * frac, size.height), cornerRadius = r)
            }
        })
}

@Composable
fun SettingsScreen() {
    val ctx = LocalContext.current
    var confirmReset by remember { mutableStateOf(false) }
    SkyBackground(hills = false) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.displayCutout).padding(horizontal = 14.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RoundIconButton(R.drawable.ic_back, { Nav.pop() }, sound = "UI_BACK")
                Spacer(Modifier.width(12.dp)); GameText("Settings", 28.sp)
            }
            Spacer(Modifier.height(8.dp))
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Panel(Modifier.weight(1f), title = "Sound") {
                    SettingRow(R.drawable.ic_music, "Music") { GameSlider(Save.music) { Save.music = it; AudioBus.volumes?.invoke(Save.music, Save.sfx) } }
                    SettingRow(R.drawable.ic_sound, "Sound effects") { GameSlider(Save.sfx) { Save.sfx = it; AudioBus.volumes?.invoke(Save.music, Save.sfx) } }
                    SettingRow(R.drawable.ic_vibrate, "Vibration") { GameSwitch(Save.vibration) { Save.vibration = it; Save.saveSettings() } }
                    if (Save.vibration) SettingRow(R.drawable.ic_vibrate, "Strength") { GameSlider(Save.hapticStrength) { Save.hapticStrength = it; Save.saveSettings(); com.ngstudio.lanternleap.game.Haptics.pulse(com.ngstudio.lanternleap.game.Haptics.MEDIUM) } }
                }
                Panel(Modifier.weight(1f), title = "Controls") {
                    SettingRow(R.drawable.ic_plus, "Button size") { GameSlider(Save.controlScale, 0.7f..1.4f) { Save.controlScale = it } }
                    SettingRow(R.drawable.ic_info, "Button opacity") { GameSlider(Save.controlOpacity, 0.2f..1f) { Save.controlOpacity = it } }
                    SettingRow(R.drawable.ic_paw, "Left-handed") { GameSwitch(Save.leftHanded) { Save.leftHanded = it; Save.saveSettings() } }
                    SettingRow(R.drawable.ic_rocket, "One-thumb (auto-run)") { GameSwitch(Save.oneThumb) { Save.oneThumb = it; Save.saveSettings() } }
                    GameButton("Move buttons", { Nav.push(Screen.ControlsEditor) }, Modifier.fillMaxWidth(), icon = R.drawable.ic_paw, height = 40.dp, textSize = 15.sp, iconSize = 22.dp, color = ui.accent, dark = ui.accentDark)
                }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Panel(Modifier.weight(1f), title = "Comfort") {
                    SettingRow(R.drawable.ic_heart, "Assist mode") { GameSwitch(Save.assist) { Save.assist = it; Save.saveSettings() } }
                    BodyText("80% game speed for a relaxed run.", 11.sp, ui.textDim)
                    SettingRow(R.drawable.ic_shield, "Reduce motion") { GameSwitch(Save.reduceMotion) { Save.reduceMotion = it; Save.saveSettings() } }
                    BodyText("Softer screen shake.", 11.sp, ui.textDim)
                    SettingRow(R.drawable.ic_lantern, "Notifications") {
                        GameSwitch(Save.notificationsEnabled) { enabled ->
                            Save.notificationsEnabled = enabled
                            Save.saveSettings()
                            if (enabled) {
                                (ctx as? com.ngstudio.lanternleap.MainActivity)?.requestNotificationPermissionIfNeeded()
                                com.ngstudio.lanternleap.notifications.Notifications.scheduleReminders(ctx)
                                Toast.show("Reminders enabled")
                            } else {
                                com.ngstudio.lanternleap.notifications.Notifications.cancelReminders(ctx)
                                Toast.show("Reminders turned off")
                            }
                        }
                    }
                    BodyText("Daily rewards, challenges, and game updates.", 11.sp, ui.textDim)
                    SettingRow(R.drawable.ic_star, "Graphics") {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            for ((i, label) in listOf("High", "Balanced", "Classic").withIndex()) {
                                val on = Save.graphics == i
                                GameButton(label, { Save.graphics = i; Save.saveSettings() }, height = 32.dp, textSize = 12.sp, color = if (on) ui.accent else Color(0xFF9AA6B4), dark = if (on) ui.accentDark else Color(0xFF5A6470))
                            }
                        }
                    }
                    BodyText(if (com.ngstudio.lanternleap.godot.Godot3D.failed) "3D isn't available on this phone, so Classic is used." else "High: full 3D. Balanced: lighter 3D for longer battery. Classic: the original 2D look.", 11.sp, ui.textDim)
                    if (BuildConfig.DEBUG_TOOLS) SettingRow(R.drawable.ic_timer, "Show FPS") { GameSwitch(Save.showFps) { Save.showFps = it; Save.saveSettings() } }
                    if (BuildConfig.DEBUG_TOOLS) SettingRow(R.drawable.ic_rocket, "Autopilot (debug)") { GameSwitch(Save.debugAutopilot) { Save.debugAutopilot = it } }
                }
                Panel(Modifier.weight(1f), title = "About") {
                    GameButton("Terms & Conditions", { Nav.push(Screen.Legal(true)) }, Modifier.fillMaxWidth(), icon = R.drawable.ic_doc, height = 44.dp, textSize = 16.sp, iconSize = 24.dp)
                    Spacer(Modifier.height(8.dp))
                    GameButton("Privacy Policy", { Nav.push(Screen.Legal(false)) }, Modifier.fillMaxWidth(), icon = R.drawable.ic_shield, height = 44.dp, textSize = 16.sp, iconSize = 24.dp)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GameButton("Rate", { try { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=${ctx.packageName}"))) } catch (_: Exception) { Toast.show("Play Store not available") } }, Modifier.weight(1f), icon = R.drawable.ic_star, height = 42.dp, textSize = 15.sp, iconSize = 22.dp, color = ui.accent, dark = ui.accentDark)
                        GameButton("Share", { ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, "Help Rufi relight the Sky Lanterns in Lantern Leap! https://play.google.com/store/apps/details?id=${ctx.packageName}"), "Share")) }, Modifier.weight(1f), icon = R.drawable.ic_share, height = 42.dp, textSize = 15.sp, iconSize = 22.dp, color = ui.accent, dark = ui.accentDark)
                    }
                    Spacer(Modifier.height(8.dp))
                    GameButton("Reset progress", { confirmReset = true }, Modifier.fillMaxWidth(), color = ui.danger, dark = ui.dangerDark, height = 40.dp, textSize = 15.sp)
                    BodyText("Version ${BuildConfig.VERSION_NAME}${if (BuildConfig.DEBUG) " (debug)" else ""}", 11.sp, ui.textDim, align = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
                }
                }
                if (BuildConfig.DEBUG_TOOLS) Panel(Modifier.fillMaxWidth(), title = "Debug") {
                    val token = com.ngstudio.lanternleap.notifications.Notifications.fcmToken
                    BodyText(if (token != null) "FCM Token: ${token.take(24)}…${token.takeLast(12)}" else "FCM Token: fetching…", 12.sp, ui.textDim)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GameButton("Copy FCM Token", {
                            val t = com.ngstudio.lanternleap.notifications.Notifications.fcmToken
                            if (t != null) {
                                val cm = ctx.getSystemService(android.content.ClipboardManager::class.java)
                                cm?.setPrimaryClip(android.content.ClipData.newPlainText("FCM Token", t))
                                Toast.show("FCM token copied")
                            } else {
                                com.ngstudio.lanternleap.notifications.Notifications.fetchFcmToken(ctx)
                                Toast.show("Refreshing FCM token…")
                            }
                        }, Modifier.weight(1f), height = 40.dp, textSize = 14.sp, color = ui.accent, dark = ui.accentDark)
                        GameButton("Test local notification", {
                            (ctx as? com.ngstudio.lanternleap.MainActivity)?.requestNotificationPermissionIfNeeded()
                            com.ngstudio.lanternleap.notifications.Notifications.showTestLocalNotification(ctx)
                            Toast.show("Local notification sent")
                        }, Modifier.weight(1f), height = 40.dp, textSize = 14.sp)
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GameButton("Test Crashlytics error", {
                            com.ngstudio.lanternleap.analytics.Analytics.recordNonFatal("DebugTools", "Manual test non-fatal error")
                            Toast.show("Non-fatal logged")
                        }, Modifier.weight(1f), height = 40.dp, textSize = 14.sp)
                        GameButton("Test Crashlytics crash", {
                            com.ngstudio.lanternleap.analytics.Analytics.triggerTestCrash()
                        }, Modifier.weight(1f), height = 40.dp, textSize = 14.sp, color = ui.danger, dark = ui.dangerDark)
                    }
                    Spacer(Modifier.height(6.dp))
                    GameButton("+10,000 coins", { Save.addCoins(10000) }, Modifier.fillMaxWidth(), height = 40.dp, textSize = 15.sp)
                    Spacer(Modifier.height(6.dp))
                    GameButton("+100 gems", { Save.addGems(100) }, Modifier.fillMaxWidth(), height = 40.dp, textSize = 15.sp)
                    Spacer(Modifier.height(6.dp))
                    GameButton("Clear to Level 49", { Save.debugClearTo(49); Toast.show("Levels 1-49 cleared") }, Modifier.fillMaxWidth(), height = 40.dp, textSize = 15.sp)
                    Spacer(Modifier.height(6.dp))
                    GameButton("Show onboarding", { Save.onboardingDone = false; Nav.reset(Screen.Onboarding) }, Modifier.fillMaxWidth(), height = 40.dp, textSize = 15.sp)
                }
            }
        }
    }
    if (confirmReset) GameDialog({ confirmReset = false }) {
        Panel(Modifier.width(440.dp), title = "Reset progress?") {
            BodyText("This permanently erases all cleared levels, stars and trophies. Coins, gems and items you own are kept. This cannot be undone.", 15.sp, align = TextAlign.Center)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GameButton("Cancel", { confirmReset = false }, Modifier.weight(1f), color = Color(0xFF9AA6B4), dark = Color(0xFF5A6470))
                GameButton("Reset", { Save.resetProgress(); confirmReset = false; Toast.show("Progress reset") }, Modifier.weight(1f), color = ui.danger, dark = ui.dangerDark)
            }
        }
    }
}

@Composable
fun LegalScreen(terms: Boolean) {
    SkyBackground(hills = false) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.displayCutout).padding(horizontal = 14.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RoundIconButton(R.drawable.ic_back, { Nav.pop() }, sound = "UI_BACK")
                Spacer(Modifier.width(12.dp)); GameText(if (terms) "Terms & Conditions" else "Privacy Policy", 26.sp)
            }
            Spacer(Modifier.height(8.dp))
            Box(Modifier.fillMaxSize().drawBehind {
                drawRoundRect(Color(0x55000000), Offset(0f, 4.dp.toPx()), size, CornerRadius(22.dp.toPx()))
                drawRoundRect(Color(0xFF8A5A34), cornerRadius = CornerRadius(22.dp.toPx()))
            }.padding(4.dp)) {
                AndroidView(factory = { c ->
                    WebView(c).apply {
                        settings.javaScriptEnabled = false
                        settings.allowFileAccess = false
                        settings.allowContentAccess = false
                        webViewClient = WebViewClient()
                        setBackgroundColor(0xFFFFF7E6.toInt())
                        loadUrl(if (terms) "file:///android_asset/legal/terms_conditions.html" else "file:///android_asset/legal/privacy_policy.html")
                    }
                }, modifier = Modifier.fillMaxSize())
            }
        }
    }
}
