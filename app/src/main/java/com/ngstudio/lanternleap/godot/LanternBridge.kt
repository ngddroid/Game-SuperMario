package com.ngstudio.lanternleap.godot

import android.util.Log
import com.ngstudio.lanternleap.BuildConfig
import org.godotengine.godot.Godot
import org.godotengine.godot.plugin.GodotPlugin
import org.godotengine.godot.plugin.SignalInfo
import org.godotengine.godot.plugin.UsedByGodot

/**
 * Kotlin <-> GDScript bridge (GDScript: Engine.get_singleton("LanternBridge")).
 * Methods annotated @UsedByGodot are called by Godot on its render thread.
 */
class LanternBridge(engine: Godot) : GodotPlugin(engine) {
    override fun getPluginName() = "LanternBridge"
    override fun getPluginSignals(): Set<SignalInfo> = setOf(SignalInfo(SIG_COMMAND, Int::class.javaObjectType))

    @UsedByGodot fun ping(): String = "pong ${BuildConfig.VERSION_NAME}"

    /** GDScript says it is listening; from now on commands can be delivered. */
    @UsedByGodot fun hello(version: Int) {
        Log.i("Lantern3D", "godot side ready (protocol $version)")
        Godot3D.onBridgeReady()
    }

    // ---- level session (all called by GDScript on the render thread)
    @UsedByGodot fun levelBlob(): ByteArray = GameSession.levelBlob()
    @UsedByGodot fun levelReady() = GameSession.levelReady()
    @UsedByGodot fun frame(delta: Double): FloatArray = GameSession.frame(delta.toFloat())
    @UsedByGodot fun particlesAlpha(): FloatArray = GameSession.particles(false)
    @UsedByGodot fun particlesAdd(): FloatArray = GameSession.particles(true)
    @UsedByGodot fun viewport(width: Int, height: Int) = GameSession.viewport(width, height)
    @UsedByGodot fun log(msg: String) { Log.i("Lantern3D", msg) }
    @UsedByGodot fun showroomBlob(): ByteArray = Showroom.blob()
    @UsedByGodot fun photoState(): FloatArray = PhotoMode.state()
    @UsedByGodot fun savePhoto(png: ByteArray) = PhotoMode.save(png)
    @UsedByGodot fun showroomState(): FloatArray = Showroom.state()

    /** Send a command code to GDScript (any thread; delivered on the render thread). */
    fun command(code: Int) { runOnRenderThread { emitSignal(SIG_COMMAND, code) } }

    companion object {
        const val SIG_COMMAND = "command"
        const val PROTOCOL = 1
    }
}
