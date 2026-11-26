package com.ngstudio.lanternleap.audio

import android.content.Context
import android.util.Log

/**
 * Game-wide audio facade.
 *
 * - Call [init] once at startup (Application.onCreate or Activity.onCreate; repeated calls are no-ops).
 * - Call [onPause] / [onResume] from the Activity lifecycle so nothing plays in the background.
 * - Everything else is fire-and-forget: thread-safe, non-blocking and allocation-free, callable from
 *   the GL thread or the UI thread. Calls made before [init] (or after a failed init) are ignored,
 *   except volume settings and the requested music, which are remembered.
 */
object Audio {
    private const val TAG = "LanternAudio"
    private val lock = Any()

    @Volatile private var engine: AudioEngine? = null
    private var output: AudioOutput? = null
    @Volatile private var lifecyclePaused = false

    @Volatile private var pendingMusic: Song? = null
    @Volatile private var musicVol = 0.8f
    @Volatile private var sfxVol = 1f

    /** Music volume 0..1 (perceptual: applied as amplitude v^2), smoothed over ~50 ms. */
    var musicVolume: Float
        get() = musicVol
        set(value) {
            val v = if (value.isNaN()) 0f else value.coerceIn(0f, 1f)
            musicVol = v
            engine?.musicVolume = if (ducked) v * 0.3f else v
        }

    /** SFX volume 0..1 (perceptual: applied as amplitude v^2), smoothed over ~50 ms. */
    var sfxVolume: Float
        get() = sfxVol
        set(value) {
            val v = if (value.isNaN()) 0f else value.coerceIn(0f, 1f)
            sfxVol = v
            engine?.sfxVolume = v
        }

    /** Starts the audio thread and pre-renders all SFX / compiles all songs on background threads. Idempotent. */
    fun init(context: Context) {
        synchronized(lock) {
            if (engine != null) return
            try {
                val e = AudioEngine(AudioConfig.SAMPLE_RATE)
                e.musicVolume = musicVol
                e.sfxVolume = sfxVol
                val cores = Runtime.getRuntime().availableProcessors()
                e.loadAsync(
                    threads = (cores - 1).coerceIn(1, 3),
                    onError = { Log.w(TAG, "audio asset build failed", it) },
                    onDone = { ms -> Log.i(TAG, "audio assets ready in $ms ms") },
                )
                val out = AudioOutput(e)
                if (lifecyclePaused || focusLost) out.setPaused(true)
                out.start()
                engine = e
                output = out
                pendingMusic?.let { e.playMusic(it.ordinal, 0) }
                pendingMusic = null
            } catch (t: Throwable) {
                Log.w(TAG, "audio init failed; continuing without sound", t)
                engine = null
                output = null
            }
        }
    }

    /** Stops the audio thread and frees the AudioTrack. [init] may be called again afterwards. */
    fun release() {
        synchronized(lock) {
            try { output?.stop() } catch (t: Throwable) { Log.w(TAG, "audio release failed", t) }
            output = null
            engine = null
        }
    }

    @Volatile private var focusLost = false
    @Volatile private var ducked = false
    private fun applyPause() { try { output?.setPaused(lifecyclePaused || focusLost) } catch (_: Throwable) { } }

    /** Activity paused / backgrounded: fade out, stop writing and pause the track. */
    fun onPause() {
        lifecyclePaused = true
        applyPause()
    }

    /** Activity resumed: restart the track with a short fade-in. */
    fun onResume() {
        lifecyclePaused = false
        applyPause()
    }

    /** Audio focus: [lost] pauses all sound (call, video), [duck] lowers the music (navigation prompt, unfocused split screen). */
    fun onFocusChange(lost: Boolean, duck: Boolean) {
        focusLost = lost; ducked = duck
        engine?.musicVolume = if (duck) musicVol * 0.3f else musicVol
        applyPause()
    }

    /**
     * Plays a sound effect. [pitch] is a playback-rate multiplier (0.25..4, e.g. 1.0 + 0.06 * comboCount),
     * [volume] 0..2, [pan] -1 (left) .. 1 (right). Never blocks, never allocates.
     */
    fun play(sfx: Sfx, pitch: Float = 1f, volume: Float = 1f, pan: Float = 0f) {
        engine?.playSfx(sfx.ordinal, pitch, volume, pan)
    }

    /** Crossfades to [song] over [fadeMs]. No-op if it is already the current song. */
    fun playMusic(song: Song, fadeMs: Int = 600) {
        val e = engine
        if (e == null) pendingMusic = song else e.playMusic(song.ordinal, fadeMs)
    }

    fun stopMusic(fadeMs: Int = 600) {
        pendingMusic = null
        engine?.stopMusic(fadeMs)
    }

    /** One-shot jingle (VICTORY, FAIL, BOSS_INTRO). Ducks and pauses the current loop, which resumes afterwards. */
    fun playJingle(song: Song) {
        engine?.playJingle(song.ordinal)
    }

    /** Level timer running low: the loop smoothly speeds up ~12%. */
    fun setTempoBoost(on: Boolean) {
        engine?.setTempoBoost(on)
    }

    /** Comet Charm (invincibility): fades in an extra arpeggio + percussion layer in the song's key. */
    fun setCometLayer(on: Boolean) {
        engine?.setCometLayer(on)
    }

    /** In-game pause menu: music gets lowpassed and quieter (SFX/UI sounds are unaffected). */
    fun setPaused(paused: Boolean) {
        engine?.setGamePaused(paused)
    }
}
