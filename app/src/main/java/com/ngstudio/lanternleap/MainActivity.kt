package com.ngstudio.lanternleap

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.ComposeView
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.fragment.app.FragmentActivity
import com.ngstudio.lanternleap.analytics.Analytics
import com.ngstudio.lanternleap.audio.Audio
import com.ngstudio.lanternleap.data.Save
import com.ngstudio.lanternleap.godot.Godot3D
import com.ngstudio.lanternleap.notifications.Notifications
import com.ngstudio.lanternleap.render.InputRouter
import com.ngstudio.lanternleap.ui.AppRoot
import com.ngstudio.lanternleap.update.InAppUpdateManager
import org.godotengine.godot.Godot
import org.godotengine.godot.GodotFragment
import org.godotengine.godot.GodotHost
import org.godotengine.godot.plugin.GodotPlugin

class MainActivity : FragmentActivity(), GodotHost {
    private var godotFragment: GodotFragment? = null
    private val inAppUpdate = InAppUpdateManager(this)
    private val notifPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            Analytics.notificationEvent("permission", "push", if (granted) "granted" else "denied")
            if (granted) {
                Save.notificationsEnabled = true
                Save.saveSettings()
                Notifications.scheduleReminders(this)
            }
        }

    fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !Notifications.hasPermission(this)) {
            Notifications.markPermissionPrompted(this)
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        inAppUpdate.onCreate()
        Notifications.handleLaunchIntent(intent)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        immersive()
        if (BuildConfig.DEBUG_TOOLS) {
            if (intent.getBooleanExtra("autopilot", false)) com.ngstudio.lanternleap.data.Save.debugAutopilot = true
            intent.getIntExtra("clearTo", 0).takeIf { it > 0 }?.let { com.ngstudio.lanternleap.data.Save.debugClearTo(it) }
            intent.getStringExtra("festival")?.let { com.ngstudio.lanternleap.data.Save.debugFestival = it }
            // test-device helpers: grant currency / Power Cores, or equip a blaster (debug builds only)
            intent.getIntExtra("addCoins", 0).takeIf { it > 0 }?.let { com.ngstudio.lanternleap.data.Save.addCoins(it) }
            intent.getIntExtra("addGems", 0).takeIf { it > 0 }?.let { com.ngstudio.lanternleap.data.Save.addGems(it) }
            intent.getIntExtra("addCores", 0).takeIf { it > 0 }?.let { com.ngstudio.lanternleap.data.Save.addCores(it) }
            intent.getStringExtra("blaster")?.let { id -> com.ngstudio.lanternleap.data.Weapons.all.firstOrNull { it.id == id }?.let { d -> if (!com.ngstudio.lanternleap.data.Save.ownsWeapon(d.id)) com.ngstudio.lanternleap.data.Save.debugGrantWeapon(d.id); com.ngstudio.lanternleap.data.Save.equipWeapon(d.id) } }
            intent.getIntExtra("playLevel", 0).takeIf { it > 0 }?.let { n ->
                com.ngstudio.lanternleap.data.Save.completeOnboarding()
                com.ngstudio.lanternleap.ui.Nav.reset(com.ngstudio.lanternleap.ui.Screen.Main)
                com.ngstudio.lanternleap.ui.Nav.push(com.ngstudio.lanternleap.ui.Screen.Game(com.ngstudio.lanternleap.ui.GameRequest(0, n)))
            }
        }
        // Layering: the Godot 3D view (one engine for the whole process) sits under the Compose UI.
        // Menus are opaque; the in-game screen is transparent so the 3D world shows through.
        val root = FrameLayout(this)
        // Godot only draws; input stays in Kotlin. Blocking focus keeps gamepad / keyboard keys flowing to the
        // Activity (Godot's render view would otherwise take focus and consume them).
        val godotBox = FrameLayout(this).apply { id = R.id.godot_container; descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS; isFocusable = false }
        root.addView(godotBox, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        root.addView(ComposeView(this).apply { setContent { AppRoot() } }, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        setContentView(root)
        // The game surfaces sit behind the window; Compose draws its own backgrounds.
        window.setBackgroundDrawable(null)
        // Start the 3D engine after the first frames so the app opens instantly; it warms up behind the menus.
        if (supportFragmentManager.findFragmentById(R.id.godot_container) != null) startGodot()
        else root.postDelayed({ if (!isFinishing) startGodot() }, 700)
    }

    // ---- embedded Godot engine (3D renderer) ----
    private fun startGodot() {
        if (Godot3D.failed) return
        val existing = supportFragmentManager.findFragmentById(R.id.godot_container) as? GodotFragment
        if (existing != null) { godotFragment = existing; return }
        try {
            val f = GodotFragment()
            godotFragment = f
            supportFragmentManager.beginTransaction().replace(R.id.godot_container, f).commitNowAllowingStateLoss()
        } catch (e: Throwable) { Godot3D.onFailed("fragment: $e") }
    }

    override fun getActivity(): Activity = this
    override fun getGodot(): Godot? = godotFragment?.godot
    override fun getCommandLine(): MutableList<String> = Godot3D.commandLine(this).toMutableList()
    override fun getHostPlugins(engine: Godot): Set<GodotPlugin> = setOf(Godot3D.createBridge(engine))
    override fun onGodotForceQuit(instance: Godot) { Godot3D.onFailed("force quit") }
    override fun onGodotRestartRequested(instance: Godot) { Godot3D.onFailed("restart requested") }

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
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        Notifications.handleLaunchIntent(intent)
    }

    override fun onPause() { super.onPause(); Audio.onPause(); abandonAudioFocus() }
    override fun onResume() { super.onResume(); inAppUpdate.onResume(); requestAudioFocus(); Audio.onResume(); immersive() }
    override fun onStop() { super.onStop(); Notifications.scheduleReminders(this) }
    override fun onDestroy() { inAppUpdate.onDestroy(); super.onDestroy() }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean = InputRouter.controls?.onKey(keyCode, true) == true || super.onKeyDown(keyCode, event)
    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean = InputRouter.controls?.onKey(keyCode, false) == true || super.onKeyUp(keyCode, event)
}
