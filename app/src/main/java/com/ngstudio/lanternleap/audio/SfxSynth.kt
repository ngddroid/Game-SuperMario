package com.ngstudio.lanternleap.audio

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.tan

/** Mixing metadata for one sound effect. */
internal class SfxInfo(val priority: Int, val maxInstances: Int)

/**
 * Offline renderer for all sound effects. Each sound is built from layered oscillators with pitch
 * envelopes, FM, filtered noise and short reverb/echo tails, then trimmed and peak-normalized into
 * a mono float buffer. Pure Kotlin (no Android), runs once at startup on a background thread.
 */
internal object SfxSynth {
    const val F_NONE = 0
    const val F_LP = 1
    const val F_BP = 2
    const val F_HP = 3

    /** Render order: most frequently needed first, so gameplay sounds are ready earliest. */
    val ORDER: Array<Sfx> = arrayOf(
        Sfx.UI_TAP, Sfx.JUMP, Sfx.COIN, Sfx.LAND, Sfx.STOMP, Sfx.UI_BACK, Sfx.UI_OPEN, Sfx.HURT, Sfx.TWIRL,
        Sfx.CRATE_BUMP, Sfx.CRATE_OPEN, Sfx.BRICK_BREAK, Sfx.POWERUP, Sfx.GEM, Sfx.SPRING, Sfx.BOUNCE, Sfx.SKID,
        Sfx.WALLJUMP, Sfx.POUND, Sfx.CHECKPOINT, Sfx.DIE, Sfx.POWERDOWN, Sfx.LEVEL_START, Sfx.HEART, Sfx.THROW,
        Sfx.SPARK_HIT, Sfx.ENEMY_SHOOT, Sfx.SPLASH, Sfx.SWIM, Sfx.TIMER_WARN, Sfx.ROCK_FALL, Sfx.PORTAL,
        Sfx.LANTERN, Sfx.FIREWORK, Sfx.BOSS_HIT, Sfx.BOSS_ROAR, Sfx.STAR, Sfx.COIN_TALLY, Sfx.REWARD,
        Sfx.PURCHASE, Sfx.DENIED, Sfx.SPIN_TICK, Sfx.UNLOCK,
    )

    fun info(s: Sfx): SfxInfo = when (s) {
        Sfx.DIE, Sfx.LANTERN, Sfx.BOSS_ROAR, Sfx.LEVEL_START -> SfxInfo(3, 1)
        Sfx.HURT, Sfx.POWERUP, Sfx.POWERDOWN, Sfx.CHECKPOINT, Sfx.BOSS_HIT, Sfx.GEM, Sfx.HEART,
        Sfx.REWARD, Sfx.STAR, Sfx.UNLOCK, Sfx.PURCHASE, Sfx.DENIED, Sfx.PORTAL, Sfx.TIMER_WARN -> SfxInfo(2, 2)
        Sfx.COIN -> SfxInfo(1, 4)
        Sfx.COIN_TALLY, Sfx.SPIN_TICK -> SfxInfo(0, 3)
        Sfx.FIREWORK -> SfxInfo(1, 4)
        Sfx.STOMP, Sfx.BOUNCE, Sfx.SPARK_HIT, Sfx.BRICK_BREAK, Sfx.ENEMY_SHOOT -> SfxInfo(1, 3)
        Sfx.LAND, Sfx.SKID, Sfx.SWIM -> SfxInfo(0, 1)
        else -> SfxInfo(1, 2)
    }

    private fun hz(midi: Float) = Dsp.midiHz(midi)

    fun render(s: Sfx, rate: Int = AudioConfig.SAMPLE_RATE): FloatArray {
        val sr = rate.toFloat()
        val seed = 0x9E3779B1.toInt() xor (s.ordinal * 0x45D9F3B)
        return when (s) {
            Sfx.JUMP -> B(sr, 0.3f, seed).apply {
                tone(0f, 0.22f, 270f, 780f, glide = 0.045f, amp = 0.55f, attack = 0.003f, decay = 0.2f, fm = 0.8f, fmRatio = 2f, fmDecay = 0.05f)
                tone(0f, 0.14f, 540f, 1560f, glide = 0.04f, wave = OSC_TRI, amp = 0.16f, decay = 0.12f)
                noise(0f, 0.16f, 0.12f, attack = 0.01f, decay = 0.15f, filter = F_BP, fc0 = 900f, fc1 = 3600f, q = 1.2f)
                noise(0f, 0.008f, 0.18f, filter = F_HP, fc0 = 6000f)
            }.finish(0.72f)

            Sfx.TWIRL -> B(sr, 0.5f, seed).apply {
                tone(0f, 0.34f, 520f, 900f, wave = OSC_SINE, amp = 0.28f, attack = 0.02f, hold = 0.12f, decay = 0.22f, vib = 0.07f, vibRate = 22f)
                tone(0f, 0.3f, 1040f, 1700f, wave = OSC_TRI, amp = 0.08f, attack = 0.03f, decay = 0.25f, vib = 0.05f, vibRate = 22f)
                noise(0f, 0.34f, 0.3f, attack = 0.03f, hold = 0.1f, decay = 0.24f, filter = F_BP, fc0 = 1200f, fc1 = 4200f, q = 2f, am = 0.8f, amRate = 16f)
                echo(0.06f, 0.3f, 0.3f)
            }.finish(0.72f)

            Sfx.LAND -> B(sr, 0.16f, seed).apply {
                tone(0f, 0.14f, 150f, 55f, glide = 0.03f, amp = 0.7f, attack = 0.001f, decay = 0.12f)
                noise(0f, 0.09f, 0.32f, decay = 0.08f, filter = F_LP, fc0 = 900f, fc1 = 300f)
            }.finish(0.55f)

            Sfx.SKID -> B(sr, 0.3f, seed).apply {
                noise(0f, 0.28f, 0.5f, attack = 0.005f, hold = 0.08f, decay = 0.2f, filter = F_BP, fc0 = 2600f, fc1 = 1700f, q = 3f, am = 0.7f, amRate = 55f)
                tone(0f, 0.26f, 190f, 140f, wave = OSC_SAW, amp = 0.06f, decay = 0.25f)
                lowpass(5000f)
            }.finish(0.5f)

            Sfx.COIN -> B(sr, 0.6f, seed).apply {
                // Glassy three-note sparkle (F#6-A#6-C#7 arpeggio, bell timbre) - deliberately not a two-note chime.
                val notes = floatArrayOf(90f, 94f, 97f)
                for ((i, m) in notes.withIndex()) {
                    val f = hz(m)
                    val at = i * 0.042f
                    val dec = if (i == 2) 0.42f else 0.2f
                    tone(at, dec + 0.02f, f * 1.004f, f, glide = 0.01f, amp = 0.3f, attack = 0.001f, decay = dec, fm = 0.9f, fmRatio = 3f, fmDecay = 0.05f)
                    tone(at, dec * 0.6f, f * 2f, amp = 0.06f, attack = 0.001f, decay = dec * 0.5f)
                }
                noise(0f, 0.005f, 0.22f, filter = F_HP, fc0 = 8000f)
                reverb(0.18f, 0.6f, 0.3f)
            }.finish(0.68f)

            Sfx.GEM -> B(sr, 1.2f, seed).apply {
                val notes = floatArrayOf(81f, 83f, 85f, 88f, 90f, 93f)
                for ((i, m) in notes.withIndex()) {
                    tone(i * 0.035f, 0.7f, hz(m), amp = 0.22f, attack = 0.001f, decay = 0.6f, fm = 1.2f, fmRatio = 3.5f, fmDecay = 0.1f)
                }
                noise(0.05f, 0.7f, 0.06f, attack = 0.02f, decay = 0.6f, filter = F_HP, fc0 = 7000f, am = 0.8f, amRate = 18f)
                reverb(0.3f, 1.2f, 0.25f)
            }.finish(0.75f)

            Sfx.CRATE_BUMP -> B(sr, 0.18f, seed).apply {
                tone(0f, 0.14f, 220f, 150f, glide = 0.02f, wave = OSC_TRI, amp = 0.5f, decay = 0.12f)
                tone(0f, 0.08f, 440f, 380f, glide = 0.02f, amp = 0.3f, decay = 0.07f)
                noise(0f, 0.05f, 0.35f, decay = 0.04f, filter = F_BP, fc0 = 1100f, q = 1.5f)
            }.finish(0.7f)

            Sfx.CRATE_OPEN -> B(sr, 0.6f, seed).apply {
                noise(0f, 0.1f, 0.6f, decay = 0.08f, filter = F_BP, fc0 = 900f, q = 0.8f)
                repeat(5) { noise(rand() * 0.06f, 0.015f, 0.3f, decay = 0.015f, filter = F_BP, fc0 = 2000f + rand() * 1500f, q = 2f) }
                tone(0.03f, 0.14f, 300f, 900f, glide = 0.03f, amp = 0.35f, decay = 0.12f)
                tone(0.08f, 0.28f, 1760f, amp = 0.12f, decay = 0.25f, fm = 0.5f, fmRatio = 3f)
                tone(0.12f, 0.3f, 2637f, amp = 0.1f, decay = 0.28f, fm = 0.5f, fmRatio = 3f)
                reverb(0.12f, 0.5f, 0.4f)
            }.finish(0.75f)

            Sfx.BRICK_BREAK -> B(sr, 0.45f, seed).apply {
                tone(0f, 0.16f, 130f, 60f, glide = 0.03f, amp = 0.6f, decay = 0.15f)
                repeat(10) {
                    noise(rand() * 0.12f, 0.03f + rand() * 0.05f, 0.25f + rand() * 0.15f, decay = 0.05f,
                        filter = F_BP, fc0 = 1500f + rand() * 3500f, q = 2f)
                }
                noise(0f, 0.25f, 0.3f, decay = 0.2f, filter = F_LP, fc0 = 2500f, fc1 = 800f)
            }.finish(0.8f)

            Sfx.POWERUP -> B(sr, 1.3f, seed).apply {
                tone(0f, 0.75f, 330f, 1320f, amp = 0.25f, attack = 0.02f, hold = 0.3f, decay = 0.4f, vib = 0.01f, vibRate = 7f, fm = 0.6f, fmRatio = 2f, fmDecay = 0.3f)
                for ((i, m) in floatArrayOf(84f, 88f, 91f, 95f).withIndex()) {
                    tone(0.42f + i * 0.012f, 0.6f, hz(m), amp = 0.16f, decay = 0.5f, fm = 0.8f, fmRatio = 3.5f, fmDecay = 0.15f)
                }
                noise(0.38f, 0.55f, 0.08f, attack = 0.01f, decay = 0.5f, filter = F_HP, fc0 = 6000f, am = 0.9f, amRate = 25f)
                reverb(0.25f, 1.2f, 0.3f)
            }.finish(0.8f)

            Sfx.POWERDOWN -> B(sr, 0.8f, seed).apply {
                tone(0f, 0.7f, 700f, 200f, wave = OSC_TRI, amp = 0.4f, attack = 0.01f, hold = 0.3f, decay = 0.4f, vib = 0.045f, vibRate = 8f)
                tone(0f, 0.7f, 350f, 100f, amp = 0.25f, attack = 0.01f, hold = 0.3f, decay = 0.4f)
                lowpass(3000f)
            }.finish(0.6f)

            Sfx.STOMP -> B(sr, 0.22f, seed).apply {
                tone(0f, 0.18f, 230f, 90f, glide = 0.04f, amp = 0.7f, decay = 0.15f)
                tone(0f, 0.05f, 600f, 1250f, glide = 0.01f, amp = 0.2f, decay = 0.04f)
                noise(0f, 0.07f, 0.35f, decay = 0.06f, filter = F_LP, fc0 = 1200f)
                noise(0f, 0.025f, 0.12f, decay = 0.02f, filter = F_BP, fc0 = 3000f)
            }.finish(0.8f)

            Sfx.HURT -> B(sr, 0.4f, seed).apply {
                tone(0f, 0.32f, 520f, 380f, glide = 0.08f, wave = OSC_PULSE, pw = 0.3f, amp = 0.25f, decay = 0.3f)
                tone(0f, 0.32f, 553f, 402f, glide = 0.08f, wave = OSC_PULSE, pw = 0.3f, amp = 0.2f, decay = 0.3f)
                noise(0f, 0.09f, 0.3f, decay = 0.08f, filter = F_BP, fc0 = 1800f)
                drive(1.5f)
                lowpass(4500f)
            }.finish(0.72f)

            Sfx.DIE -> B(sr, 1.4f, seed).apply {
                tone(0f, 0.05f, 900f, 1300f, glide = 0.01f, amp = 0.25f, decay = 0.04f)
                tone(0.04f, 1.05f, 880f, 110f, amp = 0.32f, attack = 0.02f, hold = 0.5f, decay = 0.5f, vib = 0.03f, vibRate = 7f)
                tone(0.04f, 1.05f, 880f, 110f, wave = OSC_TRI, amp = 0.2f, attack = 0.02f, hold = 0.5f, decay = 0.5f, vib = 0.03f, vibRate = 7f)
                tone(1.0f, 0.25f, 90f, 50f, glide = 0.05f, amp = 0.4f, decay = 0.22f)
                reverb(0.15f, 0.9f, 0.4f)
            }.finish(0.72f)

            Sfx.SPRING -> B(sr, 0.55f, seed).apply {
                tone(0f, 0.48f, 260f, 520f, amp = 0.5f, attack = 0.002f, decay = 0.45f, vib = 0.18f, vibRate = 14f, vibDecay = 0.18f, fm = 0.5f, fmRatio = 1f, fmDecay = 0.2f)
                noise(0f, 0.01f, 0.2f, filter = F_BP, fc0 = 2500f)
            }.finish(0.72f)

            Sfx.BOUNCE -> B(sr, 0.18f, seed).apply {
                tone(0f, 0.16f, 250f, 620f, glide = 0.03f, amp = 0.5f, decay = 0.14f, fm = 0.5f, fmRatio = 1.5f, fmDecay = 0.04f)
                tone(0f, 0.09f, 600f, 1400f, glide = 0.03f, wave = OSC_TRI, amp = 0.14f, decay = 0.08f)
            }.finish(0.65f)

            Sfx.CHECKPOINT -> B(sr, 1.3f, seed).apply {
                for (m in floatArrayOf(79f, 86f)) tone(0f, 0.6f, hz(m), amp = 0.22f, decay = 0.5f, fm = 1.0f, fmRatio = 3.5f, fmDecay = 0.15f)
                for (m in floatArrayOf(84f, 88f, 91f)) tone(0.12f, 0.95f, hz(m), amp = 0.2f, decay = 0.85f, fm = 1.0f, fmRatio = 3.5f, fmDecay = 0.2f)
                noise(0.1f, 0.6f, 0.05f, attack = 0.02f, decay = 0.5f, filter = F_HP, fc0 = 7000f, am = 0.8f, amRate = 20f)
                reverb(0.3f, 1.3f, 0.3f)
            }.finish(0.75f)

            Sfx.LANTERN -> B(sr, 2.3f, seed).apply {
                for (m in floatArrayOf(69f, 73f, 76f, 81f)) {
                    tone(0f, 1.7f, hz(m), wave = OSC_TRI, amp = 0.15f, attack = 0.35f, hold = 0.5f, decay = 0.9f, vib = 0.004f, vibRate = 5f)
                }
                noise(0f, 1.1f, 0.15f, attack = 0.4f, decay = 0.6f, filter = F_BP, fc0 = 400f, fc1 = 2200f, q = 1.2f)
                for ((i, m) in floatArrayOf(88f, 93f, 97f).withIndex()) {
                    tone(0.4f + i * 0.1f, 0.9f, hz(m), amp = 0.12f, decay = 0.8f, fm = 0.7f, fmRatio = 3.5f, fmDecay = 0.2f)
                }
                reverb(0.35f, 1.8f, 0.3f)
            }.finish(0.8f)

            Sfx.FIREWORK -> B(sr, 1.6f, seed).apply {
                tone(0f, 0.36f, 900f, 2200f, amp = 0.15f, attack = 0.02f, hold = 0.25f, decay = 0.1f, vib = 0.01f, vibRate = 20f)
                tone(0.35f, 0.45f, 95f, 45f, glide = 0.06f, amp = 0.6f, decay = 0.4f)
                noise(0.35f, 0.4f, 0.5f, decay = 0.35f, filter = F_LP, fc0 = 1400f, fc1 = 500f)
                noise(0.42f, 0.75f, 0.35f, decay = 0.7f, filter = F_HP, fc0 = 3000f, crackle = 120f)
                reverb(0.25f, 1.1f, 0.35f)
            }.finish(0.85f)

            Sfx.BOSS_HIT -> B(sr, 0.65f, seed).apply {
                tone(0f, 0.4f, 115f, 48f, glide = 0.05f, amp = 0.8f, decay = 0.35f)
                noise(0f, 0.15f, 0.5f, decay = 0.12f, filter = F_LP, fc0 = 3000f)
                tone(0f, 0.45f, 740f, amp = 0.2f, decay = 0.4f, fm = 2f, fmRatio = 1.414f, fmDecay = 0.15f)
                drive(2f)
                reverb(0.12f, 0.8f, 0.4f)
            }.finish(0.9f)

            Sfx.BOSS_ROAR -> B(sr, 1.4f, seed).apply {
                tone(0f, 1.25f, 85f, 68f, wave = OSC_SAW, amp = 0.5f, attack = 0.08f, hold = 0.6f, decay = 0.55f, vib = 0.05f, vibRate = 11f)
                tone(0f, 1.25f, 128f, 100f, wave = OSC_SAW, amp = 0.3f, attack = 0.1f, hold = 0.55f, decay = 0.55f, vib = 0.04f, vibRate = 9f)
                noise(0f, 1.2f, 0.35f, attack = 0.1f, hold = 0.6f, decay = 0.5f, filter = F_BP, fc0 = 500f, fc1 = 350f, q = 1.5f, am = 0.5f, amRate = 30f)
                drive(2.5f)
                lowpass(1600f)
                reverb(0.15f, 1.0f, 0.5f)
            }.finish(0.75f)

            Sfx.THROW -> B(sr, 0.22f, seed).apply {
                noise(0f, 0.18f, 0.4f, attack = 0.01f, decay = 0.15f, filter = F_BP, fc0 = 1700f, fc1 = 800f, q = 1.5f)
                tone(0f, 0.1f, 900f, 500f, glide = 0.03f, amp = 0.15f, decay = 0.08f)
            }.finish(0.6f)

            Sfx.SPARK_HIT -> B(sr, 0.28f, seed).apply {
                tone(0f, 0.22f, 1200f, 600f, glide = 0.06f, amp = 0.35f, decay = 0.18f, fm = 4f, fmRatio = 1.37f, fmDecay = 0.05f)
                noise(0f, 0.1f, 0.3f, decay = 0.06f, filter = F_HP, fc0 = 4000f, am = 0.9f, amRate = 120f)
            }.finish(0.7f)

            Sfx.SPLASH -> B(sr, 0.7f, seed).apply {
                noise(0f, 0.5f, 0.5f, attack = 0.003f, decay = 0.45f, filter = F_LP, fc0 = 6000f, fc1 = 800f)
                noise(0f, 0.12f, 0.2f, decay = 0.1f, filter = F_BP, fc0 = 2500f, q = 0.7f)
                repeat(6) {
                    val f = 500f + rand() * 400f
                    tone(0.05f + rand() * 0.3f, 0.05f, f, f * 2f, glide = 0.02f, amp = 0.12f, decay = 0.045f)
                }
                reverb(0.1f, 0.6f, 0.5f)
            }.finish(0.75f)

            Sfx.SWIM -> B(sr, 0.32f, seed).apply {
                noise(0f, 0.25f, 0.3f, attack = 0.04f, decay = 0.2f, filter = F_LP, fc0 = 1200f, fc1 = 600f)
                tone(0.06f, 0.05f, 600f, 1150f, glide = 0.02f, amp = 0.12f, decay = 0.045f)
                tone(0.14f, 0.05f, 750f, 1400f, glide = 0.02f, amp = 0.1f, decay = 0.045f)
            }.finish(0.45f)

            Sfx.WALLJUMP -> B(sr, 0.24f, seed).apply {
                tone(0f, 0.02f, 1800f, amp = 0.3f, decay = 0.015f)
                noise(0f, 0.012f, 0.2f, filter = F_BP, fc0 = 3000f)
                tone(0.01f, 0.18f, 340f, 860f, glide = 0.04f, amp = 0.45f, decay = 0.15f, fm = 0.6f, fmRatio = 2f, fmDecay = 0.04f)
                noise(0.01f, 0.16f, 0.1f, attack = 0.01f, decay = 0.14f, filter = F_BP, fc0 = 1200f, fc1 = 3200f, q = 1.2f)
            }.finish(0.75f)

            Sfx.POUND -> B(sr, 0.55f, seed).apply {
                tone(0f, 0.4f, 100f, 38f, glide = 0.06f, amp = 0.9f, decay = 0.35f)
                noise(0f, 0.22f, 0.5f, decay = 0.2f, filter = F_LP, fc0 = 900f)
                noise(0.01f, 0.3f, 0.15f, decay = 0.25f, filter = F_BP, fc0 = 2000f)
                drive(1.5f)
            }.finish(0.9f)

            Sfx.PORTAL -> B(sr, 1.3f, seed).apply {
                for ((i, r) in floatArrayOf(1f, 1.5f, 2.01f).withIndex()) {
                    tone(0f, 0.9f, 300f * r, 900f * r, amp = 0.14f, attack = 0.2f, hold = 0.35f, decay = 0.35f, vib = 0.03f, vibRate = 5f + 2.3f * i)
                }
                noise(0f, 0.9f, 0.2f, attack = 0.3f, hold = 0.2f, decay = 0.4f, filter = F_BP, fc0 = 500f, fc1 = 3000f, q = 3f)
                echo(0.09f, 0.4f, 0.35f)
                reverb(0.3f, 1.2f, 0.3f)
            }.finish(0.75f)

            Sfx.ENEMY_SHOOT -> B(sr, 0.2f, seed).apply {
                tone(0f, 0.17f, 1100f, 350f, glide = 0.05f, wave = OSC_PULSE, pw = 0.25f, amp = 0.3f, decay = 0.15f)
                noise(0f, 0.035f, 0.1f, decay = 0.03f, filter = F_HP, fc0 = 3000f)
                lowpass(5000f)
            }.finish(0.6f)

            Sfx.ROCK_FALL -> B(sr, 0.8f, seed).apply {
                noise(0f, 0.7f, 0.5f, attack = 0.05f, decay = 0.6f, filter = F_LP, fc0 = 400f, am = 0.6f, amRate = 15f)
                for (i in 0 until 4) {
                    val at = i * 0.12f + rand() * 0.03f
                    val a = 0.8f.pow(i)
                    tone(at, 0.14f, 160f, 70f, glide = 0.03f, amp = 0.5f * a, decay = 0.12f)
                    noise(at, 0.05f, 0.25f * a, decay = 0.04f, filter = F_BP, fc0 = 1500f)
                }
            }.finish(0.85f)

            Sfx.HEART -> B(sr, 0.8f, seed).apply {
                tone(0f, 0.5f, hz(76f), amp = 0.26f, decay = 0.45f, fm = 1f, fmRatio = 1f, fmDecay = 0.15f)
                tone(0.09f, 0.6f, hz(81f), amp = 0.26f, decay = 0.55f, fm = 1f, fmRatio = 1f, fmDecay = 0.15f)
                tone(0.09f, 0.4f, hz(93f), amp = 0.06f, decay = 0.35f)
                tone(0f, 0.5f, hz(69f), wave = OSC_TRI, amp = 0.1f, attack = 0.05f, decay = 0.4f)
                reverb(0.2f, 0.9f, 0.3f)
            }.finish(0.7f)

            Sfx.TIMER_WARN -> B(sr, 0.4f, seed).apply {
                tone(0f, 0.1f, 1046.5f, wave = OSC_PULSE, amp = 0.25f, decay = 0.2f, hold = 0.06f)
                tone(0.18f, 0.1f, 1046.5f, wave = OSC_PULSE, amp = 0.25f, decay = 0.2f, hold = 0.06f)
                lowpass(3000f)
            }.finish(0.36f)

            Sfx.LEVEL_START -> B(sr, 1.0f, seed).apply {
                noise(0f, 0.28f, 0.25f, attack = 0.2f, decay = 0.08f, filter = F_BP, fc0 = 400f, fc1 = 4000f, q = 1.4f)
                for (m in floatArrayOf(74f, 78f, 81f, 86f)) {
                    tone(0.2f, 0.55f, hz(m), wave = OSC_PULSE, pw = 0.3f, amp = 0.09f, decay = 0.5f)
                    tone(0.2f, 0.55f, hz(m), wave = OSC_TRI, amp = 0.07f, decay = 0.5f)
                }
                tone(0.22f, 0.45f, hz(98f), amp = 0.1f, decay = 0.4f, fm = 0.6f, fmRatio = 3.5f)
                reverb(0.2f, 0.9f, 0.3f)
            }.finish(0.8f)

            Sfx.UI_TAP -> B(sr, 0.07f, seed).apply {
                tone(0f, 0.055f, 1050f, 880f, glide = 0.01f, amp = 0.5f, decay = 0.045f)
                noise(0f, 0.004f, 0.15f, filter = F_HP, fc0 = 5000f)
            }.finish(0.5f)

            Sfx.UI_BACK -> B(sr, 0.1f, seed).apply {
                tone(0f, 0.085f, 700f, 470f, glide = 0.02f, amp = 0.5f, decay = 0.07f)
                noise(0f, 0.004f, 0.12f, filter = F_HP, fc0 = 5000f)
            }.finish(0.5f)

            Sfx.UI_OPEN -> B(sr, 0.25f, seed).apply {
                noise(0f, 0.18f, 0.2f, attack = 0.02f, decay = 0.15f, filter = F_BP, fc0 = 800f, fc1 = 3000f, q = 1.2f)
                tone(0.03f, 0.17f, 500f, 1000f, glide = 0.04f, amp = 0.35f, decay = 0.15f)
            }.finish(0.55f)

            Sfx.PURCHASE -> B(sr, 0.9f, seed).apply {
                tone(0f, 0.3f, 2093f, amp = 0.2f, decay = 0.28f, fm = 1f, fmRatio = 3.5f, fmDecay = 0.05f)
                tone(0.07f, 0.35f, 2637f, amp = 0.2f, decay = 0.32f, fm = 1f, fmRatio = 3.5f, fmDecay = 0.05f)
                for (m in floatArrayOf(72f, 76f, 79f, 84f)) tone(0.1f, 0.5f, hz(m), wave = OSC_TRI, amp = 0.12f, decay = 0.45f)
                noise(0.1f, 0.4f, 0.05f, decay = 0.35f, filter = F_HP, fc0 = 7000f, am = 0.8f, amRate = 22f)
                reverb(0.2f, 0.9f, 0.3f)
            }.finish(0.75f)

            Sfx.DENIED -> B(sr, 0.4f, seed).apply {
                tone(0f, 0.12f, 220f, wave = OSC_PULSE, amp = 0.3f, decay = 0.2f, hold = 0.06f)
                tone(0.14f, 0.18f, 165f, wave = OSC_PULSE, amp = 0.3f, decay = 0.25f, hold = 0.08f)
                tone(0f, 0.1f, 110f, 80f, glide = 0.02f, amp = 0.3f, decay = 0.08f)
                lowpass(1200f)
            }.finish(0.45f)

            Sfx.SPIN_TICK -> B(sr, 0.04f, seed).apply {
                tone(0f, 0.03f, 2200f, amp = 0.4f, decay = 0.02f)
                noise(0f, 0.01f, 0.3f, decay = 0.008f, filter = F_BP, fc0 = 4000f)
            }.finish(0.45f)

            Sfx.REWARD -> B(sr, 1.4f, seed).apply {
                for ((i, m) in floatArrayOf(79f, 83f, 86f, 91f, 95f).withIndex()) {
                    tone(i * 0.04f, 0.9f, hz(m), amp = 0.2f, decay = 0.8f, fm = 1f, fmRatio = 3.5f, fmDecay = 0.15f)
                }
                for (m in floatArrayOf(67f, 71f, 74f)) tone(0f, 0.9f, hz(m), wave = OSC_TRI, amp = 0.1f, attack = 0.05f, decay = 0.8f)
                noise(0.05f, 0.8f, 0.06f, attack = 0.02f, decay = 0.7f, filter = F_HP, fc0 = 7000f, am = 0.8f, amRate = 18f)
                reverb(0.3f, 1.3f, 0.3f)
            }.finish(0.8f)

            Sfx.STAR -> B(sr, 1.0f, seed).apply {
                tone(0f, 0.14f, 180f, 90f, glide = 0.03f, amp = 0.5f, decay = 0.12f)
                noise(0f, 0.06f, 0.3f, decay = 0.05f, filter = F_BP, fc0 = 1500f)
                tone(0.02f, 0.7f, hz(88f), amp = 0.22f, decay = 0.6f, fm = 1f, fmRatio = 3.5f, fmDecay = 0.15f)
                tone(0.02f, 0.7f, hz(95f), amp = 0.18f, decay = 0.6f, fm = 1f, fmRatio = 3.5f, fmDecay = 0.15f)
                noise(0.02f, 0.6f, 0.06f, decay = 0.5f, filter = F_HP, fc0 = 7000f, am = 0.8f, amRate = 20f)
                reverb(0.25f, 1.0f, 0.3f)
            }.finish(0.8f)

            Sfx.COIN_TALLY -> B(sr, 0.06f, seed).apply {
                tone(0f, 0.05f, 1568f, 1760f, glide = 0.005f, amp = 0.4f, decay = 0.04f, fm = 0.5f, fmRatio = 3f, fmDecay = 0.02f)
            }.finish(0.42f)

            Sfx.UNLOCK -> B(sr, 1.2f, seed).apply {
                noise(0f, 0.012f, 0.4f, decay = 0.01f, filter = F_BP, fc0 = 3000f)
                tone(0f, 0.025f, 1400f, amp = 0.3f, decay = 0.02f)
                noise(0.06f, 0.012f, 0.35f, decay = 0.01f, filter = F_BP, fc0 = 2200f)
                tone(0.06f, 0.025f, 1000f, amp = 0.3f, decay = 0.02f)
                for ((i, m) in floatArrayOf(84f, 91f, 96f).withIndex()) {
                    tone(0.15f + i * 0.07f, 0.6f, hz(m), amp = 0.2f, decay = 0.5f, fm = 1f, fmRatio = 3.5f, fmDecay = 0.15f)
                }
                noise(0.12f, 0.4f, 0.1f, attack = 0.1f, decay = 0.25f, filter = F_BP, fc0 = 800f, fc1 = 4000f, q = 1.5f)
                reverb(0.25f, 1.0f, 0.3f)
            }.finish(0.8f)
        }
    }

    /** Offline layer builder. */
    internal class B(private val sr: Float, seconds: Float, seed: Int) {
        var buf = FloatArray(maxOf(64, (seconds * sr).toInt()))
            private set
        private var rs = seed or 1

        fun rand(): Float {
            rs = rs xor (rs shl 13); rs = rs xor (rs ushr 17); rs = rs xor (rs shl 5)
            return (rs ushr 8) * (1f / 16777216f)
        }

        private fun noiseSample(): Float {
            rs = rs xor (rs shl 13); rs = rs xor (rs ushr 17); rs = rs xor (rs shl 5)
            return rs * 4.656613e-10f
        }

        fun tone(
            at: Float, dur: Float, f0: Float, f1: Float = f0, glide: Float = 0f,
            wave: Int = OSC_SINE, amp: Float = 0.5f, attack: Float = 0.002f, hold: Float = 0f, decay: Float = dur,
            vib: Float = 0f, vibRate: Float = 6f, vibDecay: Float = 0f,
            fm: Float = 0f, fmRatio: Float = 2f, fmDecay: Float = 0.1f, pw: Float = 0.5f,
            am: Float = 0f, amRate: Float = 0f,
        ) {
            val b = buf
            val n0 = (at * sr).toInt()
            val n = minOf((dur * sr).toInt(), b.size - n0)
            if (n <= 0) return
            var f = f0
            var diff = f0 - f1
            val gc = if (glide > 0f) exp(-1.0 / (glide * sr)).toFloat() else 1f
            val ratio = if (glide <= 0f && f1 != f0) (f1 / f0).toDouble().pow(1.0 / n).toFloat() else 1f
            var ph = 0f
            var mph = 0f
            var idx = fm
            val idxC = if (fmDecay > 0f) exp(-1.0 / (fmDecay * sr)).toFloat() else 1f
            val atkN = maxOf(1f, attack * sr)
            val holdEnd = atkN + hold * sr
            val dc = Dsp.decay60(maxOf(decay, 0.002f), sr)
            var lv = 0f
            var vibPh = 0f
            var vibAmt = vib
            val vibC = if (vibDecay > 0f) exp(-1.0 / (vibDecay * sr)).toFloat() else 1f
            var amPh = 0f
            val fadeN = minOf(0.003f * sr, n / 4f)
            val inv = 1f / sr
            for (i in 0 until n) {
                val fc = if (glide > 0f) f1 + diff else f
                if (glide > 0f) diff *= gc else f *= ratio
                var fr = fc
                if (vibAmt > 0f) {
                    fr *= 1f + vibAmt * Dsp.sine(vibPh)
                    vibPh += vibRate * inv
                    if (vibPh >= 1f) vibPh -= 1f
                    vibAmt *= vibC
                }
                val inc = minOf(fr * inv, 0.45f)
                ph += inc
                if (ph >= 1f) ph -= 1f
                val s = when (wave) {
                    OSC_TRI -> 1f - 4f * abs(ph - 0.5f)
                    OSC_SAW -> 2f * ph - 1f - Dsp.blep(ph, inc)
                    OSC_PULSE -> {
                        var v = if (ph < pw) 1f else -1f
                        v += Dsp.blep(ph, inc)
                        var q = ph - pw
                        if (q < 0f) q += 1f
                        v - Dsp.blep(q, inc) - (2f * pw - 1f)
                    }
                    OSC_NOISE -> noiseSample()
                    else -> if (idx > 0.001f) {
                        mph += inc * fmRatio
                        if (mph >= 1f) mph -= mph.toInt().toFloat()
                        val v = Dsp.sine(ph + idx * Dsp.sine(mph))
                        idx *= idxC
                        v
                    } else Dsp.sine(ph)
                }
                val fi = i.toFloat()
                lv = when {
                    fi < atkN -> fi / atkN
                    fi < holdEnd -> 1f
                    else -> lv * dc
                }
                var e = lv
                if (am > 0f) {
                    e *= 1f - am * 0.5f * (1f + Dsp.sine(amPh))
                    amPh += amRate * inv
                    if (amPh >= 1f) amPh -= 1f
                }
                val left = n - i
                if (left < fadeN) e *= left / fadeN
                b[n0 + i] += s * e * amp
            }
        }

        fun noise(
            at: Float, dur: Float, amp: Float, attack: Float = 0.001f, hold: Float = 0f, decay: Float = dur,
            filter: Int = F_NONE, fc0: Float = 1000f, fc1: Float = fc0, q: Float = 0.8f,
            am: Float = 0f, amRate: Float = 0f, crackle: Float = 0f,
        ) {
            val b = buf
            val n0 = (at * sr).toInt()
            val n = minOf((dur * sr).toInt(), b.size - n0)
            if (n <= 0) return
            val k = 1f / q
            var s1 = 0f
            var s2 = 0f
            var a1 = 0f
            var a2 = 0f
            var a3 = 0f
            val ratio = if (fc1 != fc0) (fc1 / fc0).toDouble().pow(1.0 / n).toFloat() else 1f
            var fc = fc0
            val atkN = maxOf(1f, attack * sr)
            val holdEnd = atkN + hold * sr
            val dc = Dsp.decay60(maxOf(decay, 0.002f), sr)
            var lv = 0f
            var amPh = 0f
            val inv = 1f / sr
            val fadeN = minOf(0.003f * sr, n / 4f)
            var cenv = if (crackle > 0f) 0f else 1f
            val cp = crackle * inv
            val cc = Dsp.decay60(0.004f, sr)
            for (i in 0 until n) {
                if (filter != F_NONE && (i and 15) == 0) {
                    val g = tan(PI.toFloat() * fc.coerceIn(20f, sr * 0.45f) / sr)
                    a1 = 1f / (1f + g * (g + k))
                    a2 = g * a1
                    a3 = g * a2
                }
                fc *= ratio
                val x = noiseSample()
                var y = x
                if (filter != F_NONE) {
                    val v3 = x - s2
                    val v1 = a1 * s1 + a2 * v3
                    val v2 = s2 + a2 * s1 + a3 * v3
                    s1 = 2f * v1 - s1
                    s2 = 2f * v2 - s2
                    y = when (filter) {
                        F_LP -> v2
                        F_BP -> v1 * k
                        else -> x - k * v1 - v2
                    }
                }
                if (crackle > 0f) {
                    if (rand() < cp) cenv = 0.3f + 0.7f * rand()
                    y *= cenv
                    cenv *= cc
                }
                val fi = i.toFloat()
                lv = when {
                    fi < atkN -> fi / atkN
                    fi < holdEnd -> 1f
                    else -> lv * dc
                }
                var e = lv
                if (am > 0f) {
                    e *= 1f - am * 0.5f * (1f + Dsp.sine(amPh))
                    amPh += amRate * inv
                    if (amPh >= 1f) amPh -= 1f
                }
                val left = n - i
                if (left < fadeN) e *= left / fadeN
                b[n0 + i] += y * e * amp
            }
        }

        /** Small Schroeder reverb (4 damped combs + 2 allpasses) mixed in place. */
        fun reverb(mix: Float, time: Float, damp: Float) {
            val b = buf
            val scale = sr / 44100f
            val combs = intArrayOf(1116, 1188, 1277, 1356).map { maxOf(8, (it * scale).toInt()) }
            val wet = FloatArray(b.size)
            for (len in combs) {
                val line = FloatArray(len)
                val g = 10.0.pow(-3.0 * len / (time * sr)).toFloat()
                var p = 0
                var lp = 0f
                for (i in b.indices) {
                    val y = line[p]
                    lp = y + (lp - y) * damp
                    line[p] = b[i] + lp * g
                    if (++p >= len) p = 0
                    wet[i] += y
                }
            }
            for (len0 in intArrayOf(556, 441)) {
                val len = maxOf(8, (len0 * scale).toInt())
                val line = FloatArray(len)
                var p = 0
                for (i in wet.indices) {
                    val bv = line[p]
                    val x = wet[i]
                    val y = bv - 0.5f * x
                    line[p] = x + 0.5f * y
                    if (++p >= len) p = 0
                    wet[i] = y
                }
            }
            val m = mix * 0.25f
            for (i in b.indices) b[i] += wet[i] * m
        }

        fun echo(delay: Float, fb: Float, mix: Float) {
            val b = buf
            val d = maxOf(1, (delay * sr).toInt())
            val line = FloatArray(d)
            var p = 0
            for (i in b.indices) {
                val y = line[p]
                line[p] = b[i] + y * fb
                if (++p >= d) p = 0
                b[i] += y * mix
            }
        }

        fun lowpass(hz: Float) {
            val c = Dsp.lpCoef(hz, sr)
            var s = 0f
            val b = buf
            for (i in b.indices) { s += (b[i] - s) * c; b[i] = s }
        }

        fun drive(amount: Float) {
            val b = buf
            val d = 1f + amount
            for (i in b.indices) b[i] = Dsp.tanhApprox(b[i] * d)
        }

        /** Trims the silent tail, fades the end and normalizes to [peak]. */
        fun finish(peak: Float): FloatArray {
            val b = buf
            var mx = 0f
            for (v in b) { val a = abs(v); if (a > mx) mx = a }
            if (mx <= 1e-9f) return FloatArray(64)
            val thr = mx * 0.0005f
            var end = b.size
            while (end > 64 && abs(b[end - 1]) < thr) end--
            val out = b.copyOf(minOf(b.size, end + 32))
            val fade = minOf((0.006f * sr).toInt(), out.size / 4)
            for (i in 0 until fade) out[out.size - 1 - i] *= i / fade.toFloat()
            val g = peak / mx
            for (i in out.indices) out[i] *= g
            return out
        }
    }
}
