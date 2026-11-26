package com.ngstudio.lanternleap.audio

/**
 * Every sound effect in the game. All of them are synthesized at startup by [SfxSynth]
 * (no audio files ship in the APK).
 */
enum class Sfx {
    JUMP, TWIRL, LAND, SKID, COIN, GEM, CRATE_BUMP, CRATE_OPEN, BRICK_BREAK, POWERUP, POWERDOWN,
    STOMP, HURT, DIE, SPRING, BOUNCE, CHECKPOINT, LANTERN, FIREWORK, BOSS_HIT, BOSS_ROAR, THROW,
    SPARK_HIT, SPLASH, SWIM, WALLJUMP, POUND, PORTAL, ENEMY_SHOOT, ROCK_FALL, HEART, TIMER_WARN,
    LEVEL_START, UI_TAP, UI_BACK, UI_OPEN, PURCHASE, DENIED, SPIN_TICK, REWARD, STAR, COIN_TALLY, UNLOCK
}

/**
 * Music. Loops are played with [Audio.playMusic]; the three jingles ([isJingle]) with [Audio.playJingle].
 * Every piece is an original composition stored as note data in [SongBook].
 */
enum class Song(val isJingle: Boolean = false) {
    MENU, MEADOW, FOREST, CAVES, DESERT, FROST, LAGOON, CANDY, VOLCANO, GROVE, CLOCKWORK, BOSS,
    VICTORY(true), FAIL(true), BOSS_INTRO(true);

    companion object {
        private val REALM_SONGS = arrayOf(MEADOW, FOREST, CAVES, DESERT, FROST, LAGOON, CANDY, VOLCANO, GROVE, CLOCKWORK)

        /** Realm index 0..9 -> MEADOW..CLOCKWORK. Out-of-range indices wrap (endless / remix cycles). */
        fun forRealm(index: Int): Song = REALM_SONGS[Math.floorMod(index, REALM_SONGS.size)]
    }
}

internal object AudioConfig {
    const val SAMPLE_RATE = 44100
    /** Frames rendered per audio-thread block. */
    const val BLOCK_FRAMES = 256
    /** Largest block the engine accepts in one internal pass (bigger requests are split). */
    const val MAX_BLOCK = 512
}
