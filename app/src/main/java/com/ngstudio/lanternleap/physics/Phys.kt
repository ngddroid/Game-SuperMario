package com.ngstudio.lanternleap.physics

/** Tuned movement constants (1 unit = 1 tile, seconds). Shared by the game and the level validator. */
object Phys {
    const val DT = 1f / 60f

    const val RUN_MAX = 5.8f
    const val RUN_ACCEL = 30f
    const val RUN_TURN = 55f
    const val RUN_FRICTION = 55f
    const val AIR_ACCEL = 26f
    const val AIR_FRICTION = 9f
    const val ICE_ACCEL = 10f
    const val ICE_FRICTION = 3f

    const val JUMP_V = 18f
    const val G_UP = 38f
    const val G_DOWN = 64f
    const val APEX_THRESHOLD = 2.2f
    const val APEX_GRAVITY_MUL = 0.6f
    const val JUMP_CUT = 0.45f
    const val TERMINAL = 20f

    const val COYOTE = 0.10f
    const val WALL_COYOTE = 0.10f
    const val BUFFER = 0.12f
    const val CORNER = 0.26f

    const val TWIRL_V = 4.5f
    const val TWIRL_TIME = 0.30f
    const val TWIRL_GRAVITY_MUL = 0.30f

    const val WALL_SLIDE_MAX = 3f
    const val WALL_JUMP_VX = 6.6f
    const val WALL_JUMP_VY = 15.5f
    const val WALL_JUMP_LOCK = 0.16f

    const val SPRING_V = 24f
    const val BOUNCE_V = 17f
    const val BOUNCE_V_HELD = 21.5f
    const val STOMP_BOUNCE = 11f
    const val STOMP_BOUNCE_HELD = 16f
    const val GEYSER_V = 14f

    const val SWIM_GRAVITY = 14f
    const val SWIM_TERMINAL = 4.5f
    const val SWIM_STROKE = 6.5f
    const val SWIM_MAX = 4f
    const val WATER_EXIT_V = 13.5f

    const val GLIDE_FALL = 2.4f
    const val CONVEYOR_V = 2.2f
    const val POUND_V = 24f

    const val SMALL_W = 0.62f
    const val SMALL_H = 0.9f
    const val BIG_W = 0.72f
    const val BIG_H = 1.36f

    const val EPS = 0.001f
}

interface CollisionMap {
    fun tileAt(tx: Int, ty: Int): Int
    fun liquidAt(tx: Int, ty: Int): Int
    val mapWidth: Int
    val mapHeight: Int
}

/** Input bits for one fixed step. */
object In {
    const val LEFT = 1
    const val RIGHT = 2
    const val JUMP = 4          // held
    const val JUMP_PRESSED = 8  // edge this step
    const val ACTION = 16       // held
    const val ACTION_PRESSED = 32
    const val DOWN = 64
    const val FIRE = 128         // held (zapper auto-repeats at its fire rate)
    const val FIRE_PRESSED = 256
}
