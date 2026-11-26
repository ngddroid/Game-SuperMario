package com.ngstudio.lanternleap.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Process
import android.util.Log

/**
 * The only Android-facing part of the audio system: one streaming 16-bit stereo [AudioTrack]
 * fed by a dedicated THREAD_PRIORITY_AUDIO thread that renders [AudioConfig.BLOCK_FRAMES]-frame
 * blocks from the [AudioEngine]. Pausing fades out, drains, then pauses + flushes the track and
 * parks the thread; resuming fades back in. Every failure is caught and retried, never thrown.
 */
internal class AudioOutput(private val engine: AudioEngine) {
    private val lock = Object()
    @Volatile private var running = false
    @Volatile private var paused = false
    private var thread: Thread? = null

    fun start() {
        if (thread?.isAlive == true) return
        running = true
        thread = Thread({ runLoop() }, "LanternAudio").also {
            it.priority = Thread.MAX_PRIORITY
            it.start()
        }
    }

    fun stop() {
        running = false
        synchronized(lock) { lock.notifyAll() }
        try { thread?.join(800) } catch (_: InterruptedException) { }
        thread = null
    }

    fun setPaused(p: Boolean) {
        if (paused == p) return
        paused = p
        if (!p) {
            engine.discardQueuedSfx()
            synchronized(lock) { lock.notifyAll() }
        }
    }

    private fun createTrack(): AudioTrack? {
        val rate = engine.sampleRate
        val minBuf = AudioTrack.getMinBufferSize(rate, AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_16BIT)
        if (minBuf <= 0) return null
        val bytes = maxOf(minBuf * 5 / 2, AudioConfig.BLOCK_FRAMES * 4 * 3) and 3.inv()
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(rate)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                    .build()
            )
            .setBufferSizeInBytes(bytes)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
            .build()
        if (track.state != AudioTrack.STATE_INITIALIZED) {
            track.release()
            return null
        }
        return track
    }

    private fun convert(f: FloatArray, s: ShortArray, frames: Int, fade: Int) {
        val inv = 1f / frames
        for (fr in 0 until frames) {
            val g = when (fade) {
                FADE_IN -> fr * inv
                FADE_OUT -> 1f - fr * inv
                else -> 1f
            }
            for (c in 0..1) {
                val i = fr * 2 + c
                val v = f[i] * g * 32767f
                s[i] = (if (v >= 32767f) 32767 else if (v <= -32768f) -32768 else v.toInt()).toShort()
            }
        }
    }

    private fun release(t: AudioTrack?) {
        if (t == null) return
        try { t.pause(); t.flush() } catch (_: Throwable) { }
        try { t.release() } catch (_: Throwable) { }
    }

    private fun sleepQuietly(ms: Long) {
        try { Thread.sleep(ms) } catch (_: InterruptedException) { }
    }

    private fun runLoop() {
        try {
            Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
        } catch (_: Throwable) { }
        val frames = AudioConfig.BLOCK_FRAMES
        val fbuf = FloatArray(frames * 2)
        val sbuf = ShortArray(frames * 2)
        val silence = ShortArray(frames * 2)
        var track: AudioTrack? = null
        var playing = false
        var fadeIn = true
        var failures = 0
        while (running) {
            try {
                if (paused) {
                    val t = track
                    if (t != null && playing) {
                        engine.render(fbuf, frames)
                        convert(fbuf, sbuf, frames, FADE_OUT)
                        t.write(sbuf, 0, frames * 2, AudioTrack.WRITE_BLOCKING)
                        // Let the faded block reach the speaker before pausing (no click).
                        var left = maxOf(t.bufferSizeInFrames, frames)
                        while (left > 0) {
                            t.write(silence, 0, frames * 2, AudioTrack.WRITE_BLOCKING)
                            left -= frames
                        }
                        t.pause()
                        t.flush()
                        playing = false
                    }
                    synchronized(lock) {
                        while (paused && running) lock.wait(250)
                    }
                    fadeIn = true
                    continue
                }
                var t = track
                if (t == null) {
                    t = createTrack()
                    if (t == null) {
                        sleepQuietly(if (++failures > 10) 2000 else 300)
                        continue
                    }
                    track = t
                    playing = false
                    fadeIn = true
                }
                if (!playing) {
                    t.play()
                    playing = true
                }
                engine.render(fbuf, frames)
                convert(fbuf, sbuf, frames, if (fadeIn) FADE_IN else NONE)
                fadeIn = false
                val w = t.write(sbuf, 0, frames * 2, AudioTrack.WRITE_BLOCKING)
                if (w < 0) {
                    // Dead track (e.g. audio server restart / route change): rebuild it.
                    release(t)
                    track = null
                    playing = false
                    sleepQuietly(50)
                } else {
                    failures = 0
                }
            } catch (e: Throwable) {
                Log.w(TAG, "audio thread error", e)
                release(track)
                track = null
                playing = false
                sleepQuietly(if (++failures > 10) 2000 else 200)
            }
        }
        release(track)
    }

    private companion object {
        const val TAG = "LanternAudio"
        const val NONE = 0
        const val FADE_IN = 1
        const val FADE_OUT = 2
    }
}
