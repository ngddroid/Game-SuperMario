package com.ngstudio.lanternleap.godot

import android.content.Context
import android.util.Log
import com.ngstudio.lanternleap.BuildConfig
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import org.godotengine.godot.Godot

/**
 * Owns the embedded Godot engine (one instance per process: Godot cannot be re-initialised in-process).
 * The engine renders the 3D world; Kotlin keeps the simulation. See docs/GODOT_3D_MASTER_SCRIPT.md §2.
 */
object Godot3D {
    private const val TAG = "Lantern3D"

    /** True once Godot's main loop runs and the bridge answered. */
    @Volatile var ready = false; private set
    /** True if the engine could not start; the game then uses the classic 2D renderer. */
    @Volatile var failed = false; private set
    @Volatile var bridge: LanternBridge? = null; private set
    private val readyListeners = ArrayList<() -> Unit>()

    /** Godot reads res:// from the APK assets (app/godot-assets); only engine flags are needed here. */
    fun commandLine(@Suppress("UNUSED_PARAMETER") ctx: Context): List<String> =
        listOf("--audio-driver", "Dummy")   // all audio stays in the Kotlin synth

    fun createBridge(engine: Godot): LanternBridge = bridge ?: LanternBridge(engine).also { bridge = it }

    internal fun onBridgeReady() {
        ready = true
        val l = synchronized(readyListeners) { readyListeners.toList().also { readyListeners.clear() } }
        l.forEach { it() }
    }

    /** True while a 3D level screen is showing (the Compose root goes transparent so the 3D view shows). */
    var gameVisible by androidx.compose.runtime.mutableStateOf(false)

    /** 3D is used when the engine is up and the player didn't pick the Classic 2D renderer. */
    fun use3D(): Boolean = ready && !failed && com.ngstudio.lanternleap.data.Save.graphics != 2

    fun onFailed(why: String) {
        Log.e(TAG, "Godot unavailable: $why")
        failed = true
        com.ngstudio.lanternleap.analytics.Analytics.recordNonFatal(TAG, "Godot unavailable: $why")
    }

    /** Runs [f] (on the calling thread of [onBridgeReady]) once the engine is up, or immediately if it already is. */
    fun whenReady(f: () -> Unit) {
        synchronized(readyListeners) { if (!ready) { readyListeners += f; return } }
        f()
    }
}
