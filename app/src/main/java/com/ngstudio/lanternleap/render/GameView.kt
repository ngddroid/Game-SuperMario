package com.ngstudio.lanternleap.render

import android.annotation.SuppressLint
import android.content.Context
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.util.Log
import android.view.MotionEvent
import com.ngstudio.lanternleap.game.GameListener
import com.ngstudio.lanternleap.game.GameWorld
import com.ngstudio.lanternleap.game.Player
import com.ngstudio.lanternleap.game.RunConfig
import com.ngstudio.lanternleap.level.Level
import com.ngstudio.lanternleap.physics.Phys
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

/** OpenGL ES 2 game surface with a fixed 60 Hz simulation and interpolated rendering. */
@SuppressLint("ViewConstructor")
class GameView(context: Context, val controls: TouchControls) : GLSurfaceView(context) {
    private val renderer = GameRenderer(context, controls)

    init {
        setEGLContextClientVersion(2)
        setEGLConfigChooser(8, 8, 8, 8, 0, 0)
        preserveEGLContextOnPause = true
        setRenderer(renderer)
        renderMode = RENDERMODE_CONTINUOUSLY
        isFocusable = true
        isFocusableInTouchMode = true
    }

    fun start(level: Level, cfg: RunConfig, listener: GameListener, onReady: () -> Unit) {
        renderer.pendingStart = GameRenderer.StartReq(level, cfg, listener, onReady)
        requestRender()
    }

    fun setGamePaused(p: Boolean) {
        renderer.paused = p
        controls.reset()
        renderMode = if (p) RENDERMODE_WHEN_DIRTY else RENDERMODE_CONTINUOUSLY
        requestRender()
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean = controls.onTouch(event)

    val world: GameWorld? get() = renderer.world
    fun enableDemoPilot() { renderer.pilot = com.ngstudio.lanternleap.game.DemoPilot() }
    var fpsListener: ((Int) -> Unit)? by renderer::fpsListener
}

class GameRenderer(private val context: Context, private val controls: TouchControls) : GLSurfaceView.Renderer {
    @Volatile var world: GameWorld? = null
    @Volatile var paused = false
    @Volatile var pilot: com.ngstudio.lanternleap.game.DemoPilot? = null
    var fpsListener: ((Int) -> Unit)? = null
    private var batch: Batch? = null
    private var main: Atlas? = null
    private var realm: Atlas? = null
    private var realmName: String? = null
    private var animals: Atlas? = null
    private var bg: Texture? = null
    private var worldRenderer: WorldRenderer? = null
    private var screenW = 1; private var screenH = 1
    private var last = 0L
    private var acc = 0f
    private var time = 0f
    private var pendingReady: (() -> Unit)? = null
    private var fpsCount = 0; private var fpsTime = 0f

    class StartReq(val level: Level, val cfg: RunConfig, val listener: GameListener, val onReady: () -> Unit)
    @Volatile var pendingStart: StartReq? = null

    private fun start(level: Level, cfg: RunConfig, listener: GameListener, onReady: () -> Unit) {
        val t0 = System.nanoTime()
        val w = GameWorld(level, cfg, listener)
        world = w
        val rn = "realm_" + level.info.realm.name.lowercase()
        if (realmName != rn || realm == null) {
            realm?.tex?.dispose(); realm = Atlas.load(context.assets, rn); realmName = rn
            bg?.dispose(); bg = loadBg()
        }
        if (cfg.fur.startsWith("an_") && animals == null) animals = Atlas.load(context.assets, "animals")
        val m = main; val r = realm
        worldRenderer = if (m != null && r != null) WorldRenderer(m, r, w, animals, bg) else null
        applyView()
        acc = 0f; last = System.nanoTime()
        if (com.ngstudio.lanternleap.BuildConfig.DEBUG_TOOLS) Log.i("LanternPerf", "world+atlas ready in ${(System.nanoTime() - t0) / 1_000_000} ms")
        pendingReady = onReady
        w.forceHud()
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        try {
            val t0 = System.nanoTime()
            batch = Batch()
            main = Atlas.load(context.assets, "main")
            batch?.whiteRegion = main?.get("fx_white")
            realm = realmName?.let { Atlas.load(context.assets, it) }
            bg = loadBg()
            val w = world; val m = main; val r = realm
            animals = if (w != null && w.cfg.fur.startsWith("an_")) Atlas.load(context.assets, "animals") else null
            if (w != null && m != null && r != null) worldRenderer = WorldRenderer(m, r, w, animals, bg)
            if (com.ngstudio.lanternleap.BuildConfig.DEBUG_TOOLS) Log.i("LanternPerf", "surface created, main atlas in ${(System.nanoTime() - t0) / 1_000_000} ms")
        } catch (e: Exception) { Log.e("Lantern", "surface", e) }
        last = System.nanoTime()
    }

    private fun loadBg(): Texture? = realmName?.let { Texture.load(context.assets, "bg/bg_" + it.removePrefix("realm_") + ".webp") }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        screenW = width; screenH = height
        GLES20.glViewport(0, 0, width, height)
        controls.layout(width, height)
        applyView()
    }

    private fun applyView() {
        val w = world ?: return
        val aspect = screenW / screenH.toFloat()
        val vh = if (aspect > 1.9f) 9.4f else 10.2f
        w.setView(vh * aspect, vh)
    }

    override fun onDrawFrame(gl: GL10?) {
        pendingStart?.let { req -> pendingStart = null; start(req.level, req.cfg, req.listener, req.onReady) }
        val now = System.nanoTime()
        val realDt = ((now - last) / 1e9f).coerceIn(0f, 0.25f)
        var dt = realDt.coerceAtMost(0.1f)
        last = now
        val w = world
        if (paused || w == null) dt = 0f
        if (w != null && w.cfg.assist) dt *= 0.8f
        time += dt
        if (w != null) {
            acc += dt
            var steps = 0
            while (acc >= Phys.DT && steps < 6) {
                w.step(pilot?.input(w) ?: controls.poll())
                acc -= Phys.DT; steps++
            }
            if (steps == 6) acc = 0f
            controls.showAction = false
            controls.showFire = w.armed
        }
        GLES20.glClearColor(0.06f, 0.08f, 0.16f, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
        val b = batch ?: return
        b.beginFrame()
        val wr = worldRenderer
        if (w != null && wr != null) {
            wr.render(b, (acc / Phys.DT).coerceIn(0f, 1f), screenW, screenH, time)
            b.ortho(0f, screenW.toFloat(), 0f, screenH.toFloat())
            main?.let { if (w.state == GameWorld.PLAYING) controls.draw(b, it) }
        }
        b.flush()
        pendingReady?.let { r -> if (wr != null) { pendingReady = null; r() } }
        fpsCount++; fpsTime += realDt
        if (fpsTime >= 1f) { fpsListener?.invoke(fpsCount); fpsCount = 0; fpsTime = 0f }
    }
}
