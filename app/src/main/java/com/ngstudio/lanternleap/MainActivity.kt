package com.ngstudio.lanternleap

import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.ngstudio.lanternleap.audio.Audio
import com.ngstudio.lanternleap.render.InputRouter
import com.ngstudio.lanternleap.ui.AppRoot

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        immersive()
        if (BuildConfig.DEBUG_TOOLS) {
            if (intent.getBooleanExtra("autopilot", false)) com.ngstudio.lanternleap.data.Save.debugAutopilot = true
            intent.getIntExtra("clearTo", 0).takeIf { it > 0 }?.let { com.ngstudio.lanternleap.data.Save.debugClearTo(it) }
            intent.getIntExtra("playLevel", 0).takeIf { it > 0 }?.let { n ->
                com.ngstudio.lanternleap.data.Save.completeOnboarding()
                com.ngstudio.lanternleap.ui.Nav.reset(com.ngstudio.lanternleap.ui.Screen.Main)
                com.ngstudio.lanternleap.ui.Nav.push(com.ngstudio.lanternleap.ui.Screen.Game(com.ngstudio.lanternleap.ui.GameRequest(0, n)))
            }
        }
        setContent { AppRoot() }
        // The GL game surface sits behind the window; Compose draws its own backgrounds.
        window.setBackgroundDrawable(null)
    }

    private fun immersive() {
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

    // ---- audio focus: pause for calls/videos, duck for short prompts, hand focus back when we leave
    private var focusReq: AudioFocusRequest? = null
    private var focusDucked = false
    private val focusListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_GAIN -> { focusDucked = false; Audio.onFocusChange(lost = false, duck = false) }
            AudioManager.AUDIOFOCUS_LOSS, AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> Audio.onFocusChange(lost = true, duck = false)
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> { focusDucked = true; Audio.onFocusChange(lost = false, duck = true) }
        }
    }
    private fun requestAudioFocus() {
        val am = getSystemService(AudioManager::class.java) ?: return
        val req = focusReq ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
            .setOnAudioFocusChangeListener(focusListener)
            .setWillPauseWhenDucked(false)
            .build().also { focusReq = it }
        val granted = try { am.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED } catch (_: Exception) { true }
        focusDucked = false
        Audio.onFocusChange(lost = !granted, duck = false)   // e.g. during a phone call: stay silent
    }
    private fun abandonAudioFocus() { focusReq?.let { r -> try { getSystemService(AudioManager::class.java)?.abandonAudioFocusRequest(r) } catch (_: Exception) {} } }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) immersive()
        // split screen: quieten the music while the other app is focused
        if (isInMultiWindowMode && !focusDucked) Audio.onFocusChange(lost = false, duck = !hasFocus)
    }
    override fun onPause() { super.onPause(); Audio.onPause(); abandonAudioFocus() }
    override fun onResume() { super.onResume(); requestAudioFocus(); Audio.onResume(); immersive() }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean = InputRouter.controls?.onKey(keyCode, true) == true || super.onKeyDown(keyCode, event)
    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean = InputRouter.controls?.onKey(keyCode, false) == true || super.onKeyUp(keyCode, event)
}
