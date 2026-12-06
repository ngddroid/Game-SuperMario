package com.ngstudio.lanternleap.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ngstudio.lanternleap.R
import com.ngstudio.lanternleap.ads.DebugRewardedAds
import com.ngstudio.lanternleap.data.Save
import com.ngstudio.lanternleap.ui.components.GameButton
import com.ngstudio.lanternleap.ui.components.GameText
import com.ngstudio.lanternleap.ui.components.Icon
import com.ngstudio.lanternleap.ui.components.Panel
import com.ngstudio.lanternleap.ui.components.BodyText
import com.ngstudio.lanternleap.ui.components.ProgressBar
import com.ngstudio.lanternleap.ui.components.bob
import com.ngstudio.lanternleap.ui.screens.GameScreen
import com.ngstudio.lanternleap.ui.screens.LegalScreen
import com.ngstudio.lanternleap.ui.screens.MainScreen
import com.ngstudio.lanternleap.ui.screens.OnboardingScreen
import com.ngstudio.lanternleap.ui.screens.SettingsScreen
import com.ngstudio.lanternleap.ui.screens.SplashScreen
import com.ngstudio.lanternleap.ui.theme.AudioBus
import com.ngstudio.lanternleap.ui.theme.LocalUi
import com.ngstudio.lanternleap.ui.theme.UiTheme
import com.ngstudio.lanternleap.ui.theme.ui
import kotlinx.coroutines.delay

class GameRequest(
    val mode: Int, val level: Int, val boosters: Set<String> = emptySet(), val endlessStage: Int = 0, val carryScore: Int = 0,
    val carryHearts: Int = -1, val salt: Long = 0L, val helping: Boolean = false, val trySkin: String? = null,
)

sealed class Screen {
    data object Splash : Screen()
    data object Onboarding : Screen()
    data object Main : Screen()
    data object Settings : Screen()
    data object ControlsEditor : Screen()
    data object Showroom : Screen()
    data class Legal(val terms: Boolean) : Screen()
    class Game(val req: GameRequest) : Screen()
}

object Nav {
    var stack by mutableStateOf(listOf<Screen>(Screen.Splash))
    var tab by mutableIntStateOf(0)
    val current get() = stack.last()
    fun push(s: Screen) { stack = stack + s }
    fun pop() { if (stack.size > 1) stack = stack.dropLast(1) }
    fun replace(s: Screen) { stack = stack.dropLast(1) + s }
    fun reset(s: Screen) { stack = listOf(s) }
}

object Toast {
    var text by mutableStateOf<String?>(null)
    var icon by mutableIntStateOf(0)
    var id by mutableIntStateOf(0)
    fun show(t: String, ic: Int = 0) { text = t; icon = ic; id++ }
}

@Composable
fun AppRoot() {
    val theme = UiTheme.byId(Save.theme)
    val dens = androidx.compose.ui.platform.LocalDensity.current
    val capped = androidx.compose.ui.unit.Density(dens.density, dens.fontScale.coerceIn(0.85f, 1.15f))  // cap huge system font sizes
    CompositionLocalProvider(LocalUi provides theme, androidx.compose.ui.platform.LocalDensity provides capped) {
        Box(Modifier.fillMaxSize().background(if (com.ngstudio.lanternleap.godot.Godot3D.gameVisible) Color.Transparent else Color(0xFF0F1B3D))) {
            val cur = Nav.current
            AnimatedContent(cur, transitionSpec = { (fadeIn(tween(260)) + scaleIn(tween(260), initialScale = 0.96f)) togetherWith fadeOut(tween(180)) }, label = "nav") { s ->
                when (s) {
                    Screen.Splash -> SplashScreen()
                    Screen.Onboarding -> OnboardingScreen()
                    Screen.Main -> MainScreen()
                    Screen.Settings -> SettingsScreen()
                    Screen.ControlsEditor -> com.ngstudio.lanternleap.ui.screens.ControlsEditorScreen()
                    Screen.Showroom -> com.ngstudio.lanternleap.ui.screens.ShowroomScreen()
                    is Screen.Legal -> LegalScreen(s.terms)
                    is Screen.Game -> GameScreen(s.req)
                }
            }
            BackHandler(enabled = Nav.stack.size > 1 && cur !is Screen.Game) { AudioBus.back(); Nav.pop() }
            BackHandler(enabled = cur == Screen.Main && Nav.tab != 0) { AudioBus.back(); Nav.tab = 0 }
            var confirmExit by androidx.compose.runtime.remember { mutableStateOf(false) }
            BackHandler(enabled = (cur == Screen.Main && Nav.tab == 0 || cur == Screen.Onboarding) && Nav.stack.size == 1) { AudioBus.back(); confirmExit = true }
            if (confirmExit) ExitDialog({ confirmExit = false })
            // music follows the screen
            LaunchedEffect(cur, Nav.tab) {
                if (cur == Screen.Main || cur == Screen.Settings || cur is Screen.Legal || cur == Screen.Onboarding) AudioBus.music?.invoke("MENU")
                val screenName = when (cur) {
                    Screen.Splash -> "Splash"
                    Screen.Onboarding -> "Onboarding"
                    Screen.Main -> listOf("Home", "Levels", "Store", "Profile").getOrElse(Nav.tab) { "Main" }
                    Screen.Settings -> "Settings"
                    Screen.ControlsEditor -> "ControlsEditor"
                    Screen.Showroom -> "Showroom"
                    is Screen.Legal -> if (cur.terms) "Terms" else "Privacy"
                    is Screen.Game -> "Game"
                }
                com.ngstudio.lanternleap.analytics.Analytics.logScreen(screenName)
            }
            com.ngstudio.lanternleap.ui.components.RewardFxLayer()
            com.ngstudio.lanternleap.ui.components.DialogHostLayer()
            ToastHost(Modifier.align(Alignment.BottomCenter).padding(bottom = 86.dp))
            if (com.ngstudio.lanternleap.update.InAppUpdateManager.updateDownloaded) UpdateReadyDialog()
            DebugAdOverlay()
        }
    }
}

@Composable
private fun UpdateReadyDialog() {
    com.ngstudio.lanternleap.ui.components.GameDialog({ com.ngstudio.lanternleap.update.InAppUpdateManager.dismissDownloadedPrompt() }) {
        Panel(Modifier.width(440.dp), title = "Update ready!") {
            BodyText("A new version of Lantern Leap has finished downloading. Restart to apply the update.", 15.sp, align = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.padding(6.dp))
            Spacer(Modifier.height(10.dp))
            androidx.compose.foundation.layout.Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GameButton("Later", { com.ngstudio.lanternleap.update.InAppUpdateManager.dismissDownloadedPrompt() }, Modifier.weight(1f), color = Color(0xFF9AA6B4), dark = Color(0xFF5A6470), sound = "UI_BACK")
                GameButton("Restart", { com.ngstudio.lanternleap.update.InAppUpdateManager.completeUpdate() }, Modifier.weight(1.3f))
            }
        }
    }
}

@Composable
private fun ExitDialog(onStay: () -> Unit) {
    val act = androidx.compose.ui.platform.LocalContext.current as? android.app.Activity
    val th = ui
    val preview = if (Save.onboardingDone) Save.characterPreview() else R.drawable.rufi_wave
    com.ngstudio.lanternleap.ui.components.GameDialog(onStay) {
        Panel(Modifier.width(460.dp), title = "Leave already?") {
            Row(
                Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    Modifier
                        .height(104.dp)
                        .width(104.dp)
                        .drawBehind {
                            val r = CornerRadius(20.dp.toPx())
                            drawRoundRect(
                                Brush.verticalGradient(listOf(th.bgTop, th.bgBottom)),
                                cornerRadius = r,
                            )
                            drawCircle(
                                th.accent.copy(alpha = if (th.dark) 0.28f else 0.22f),
                                radius = size.minDimension * 0.38f,
                                center = Offset(size.width * 0.5f, size.height * 0.45f),
                            )
                            drawRoundRect(
                                th.hillNear,
                                topLeft = Offset(0f, size.height * 0.72f),
                                size = Size(size.width, size.height * 0.28f),
                                cornerRadius = r,
                            )
                            drawRoundRect(
                                th.panelBorder,
                                cornerRadius = r,
                                style = Stroke(2.5.dp.toPx()),
                            )
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(preview, 84.dp, Modifier.bob(4.dp, 1200))
                    Icon(R.drawable.ic_lantern, 28.dp, Modifier.align(Alignment.TopEnd).padding(6.dp))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    GameText(
                        "Rufi will wait at the next lantern!",
                        17.sp,
                        color = th.text,
                        stroke = Color.Transparent,
                        strokeWidth = 0f,
                        align = TextAlign.Start,
                    )
                    BodyText(
                        "Your progress is saved. Come back anytime to keep leaping!",
                        13.sp,
                        color = th.textDim,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GameButton(
                    "Exit",
                    { act?.finish() },
                    Modifier.weight(1f),
                    color = th.danger,
                    dark = th.dangerDark,
                    icon = R.drawable.ic_close,
                    iconSize = 22.dp,
                    sound = "UI_BACK",
                )
                GameButton(
                    "Keep playing",
                    onStay,
                    Modifier.weight(1.4f),
                    color = th.primary,
                    dark = th.primaryDark,
                    icon = R.drawable.ic_play,
                    iconSize = 24.dp,
                )
            }
        }
    }
}

@Composable
private fun ToastHost(modifier: Modifier) {
    val t = Toast.text ?: return
    val id = Toast.id
    LaunchedEffect(id) { delay(2200); if (Toast.id == id) Toast.text = null }
    Box(modifier) {
        Panel {
            androidx.compose.foundation.layout.Row(verticalAlignment = Alignment.CenterVertically) {
                if (Toast.icon != 0) { Icon(Toast.icon, 28.dp); Spacer(Modifier.width(8.dp)) }
                BodyText(t, 15.sp, bold = true)
            }
        }
    }
}

/** Debug-only simulated rewarded ad (5 s countdown, reward stated up front, closeable after it ends). */
@Composable
private fun DebugAdOverlay() {
    val req = DebugRewardedAds.request ?: return
    var leftState by androidx.compose.runtime.remember(req) { mutableIntStateOf(5) }
    LaunchedEffect(req) { leftState = 5; while (leftState > 0) { delay(1000); leftState-- } }
    Box(Modifier.fillMaxSize().background(Color(0xF0101828)), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            GameText("SPONSORED (DEBUG AD)", 26.sp, Color(0xFFFFD23A))
            BodyText("This simulates a rewarded video. Real ads are added later.", 14.sp, Color.White)
            Icon(R.drawable.ic_ad, 90.dp, Modifier.bob(8.dp))
            ProgressBar(1f - leftState / 5f, Modifier.width(260.dp))
            Spacer(Modifier.height(4.dp))
            if (leftState > 0) GameText("Reward in $leftState…", 20.sp)
            else GameButton("Claim Reward", {
                DebugRewardedAds.request = null; req.onReward(); req.onClosed()
            }, icon = R.drawable.ic_gift, sound = "REWARD")
            if (leftState > 0) GameButton("Close (no reward)", { DebugRewardedAds.request = null; req.onClosed() }, color = Color(0xFF8A8AA0), dark = Color(0xFF4A4A5A), height = 40.dp, textSize = 15.sp)
        }
    }
}
