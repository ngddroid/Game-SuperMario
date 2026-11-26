package com.ngstudio.lanternleap.game

/** Sound ids used by gameplay code. Mapped to the audio engine in [Sound.sink] (wired in LanternApp). */
enum class Snd { JUMP, TWIRL, LAND, SKID, COIN, GEM, CRATE_BUMP, CRATE_OPEN, BRICK_BREAK, POWERUP, POWERDOWN, STOMP, HURT, DIE, SPRING, BOUNCE, CHECKPOINT, LANTERN, FIREWORK, BOSS_HIT, BOSS_ROAR, THROW, SPARK_HIT, SPLASH, SWIM, WALLJUMP, POUND, PORTAL, ENEMY_SHOOT, ROCK_FALL, HEART, TIMER_WARN, LEVEL_START }

object Sound {
    @Volatile var sink: ((Snd, Float, Float, Float) -> Unit)? = null
    fun play(s: Snd, pitch: Float = 1f, volume: Float = 1f, pan: Float = 0f) { sink?.invoke(s, pitch, volume, pan) }
}

/** Haptic pulses requested by gameplay; the Activity provides the implementation. */
object Haptics {
    @Volatile var sink: ((Int) -> Unit)? = null
    const val LIGHT = 12; const val MEDIUM = 25; const val HEAVY = 45
    fun pulse(ms: Int) { sink?.invoke(ms) }
}
