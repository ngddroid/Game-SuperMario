package com.ngstudio.lanternleap.level

/** The 10 realms. A world (50 levels) belongs to one realm; realms cycle every 10 worlds. */
enum class Realm(val title: String, val bossName: String) {
    MEADOW("Sunny Meadow", "Thornback Boar"),
    FOREST("Whispering Forest", "Old Mossjaw"),
    CAVES("Crystal Caves", "Prism Crab"),
    DESERT("Desert Ruins", "Sandscale Serpent"),
    FROST("Frosty Peaks", "Blizzard Yeti"),
    LAGOON("Coral Lagoon", "Captain Clawde"),
    CANDY("Candy Clouds", "Jellybop Queen"),
    VOLCANO("Volcano Forge", "Magma Golem"),
    GROVE("Moonlit Grove", "Gloom Owl"),
    CLOCKWORK("Clockwork Sky", "Gearmind");

    val index get() = ordinal
}

/** Remix variants applied by cycle (every 10 worlds = 500 levels). */
enum class Variant(val title: String) {
    DAY("Dawn"),
    SUNSET("Sunset"),
    NIGHT("Night"),
    STORM("Storm"),
    AUTUMN("Autumn"),
    WINTER("Winter"),
    ANCIENT("Ancient"),
    HARVEST("Harvest"),
    ECLIPSE("Eclipse"),
    CRYSTAL("Crystal");
}

object Mod {
    const val DARK = 1          // lantern light radius
    const val WIND = 2          // gusts
    const val RAIN = 4
    const val SNOW = 8
    const val ICE_FLOORS = 16
    const val FAST_PLATFORMS = 32
    const val EXTRA_TURRETS = 64
    const val BRICKS = 128
    const val TIME_ATTACK = 256
    const val LEAVES = 512
    const val ECLIPSE_DARK = 1024
}

/** Static facts about level n (1..10000). */
class LevelInfo(val number: Int) {
    val index0 = number - 1
    val world = index0 / LevelCatalog.LEVELS_PER_WORLD            // 0..199
    val inWorld = index0 % LevelCatalog.LEVELS_PER_WORLD + 1       // 1..50
    val realm = Realm.entries[world % Realm.entries.size]
    val cycle = world / Realm.entries.size                         // 0..19
    val variant = Variant.entries[cycle % Variant.entries.size]
    val remixPlus = cycle >= Variant.entries.size                  // second pass of remixes
    val tier = index0 / Difficulty.TIER_SIZE                        // 0..1999, difficulty steps up every 5 levels
    val isBoss = number % LevelCatalog.LEVELS_PER_WORLD == 0
    val isGate = number % 10 == 0 && !isBoss
    val difficulty = Difficulty.of(number)

    val modifiers: Int = run {
        var m = 0
        if (realm == Realm.GROVE) m = m or Mod.DARK
        when (variant) {
            Variant.DAY, Variant.SUNSET -> {}
            Variant.NIGHT -> if (realm != Realm.LAGOON) m = m or Mod.DARK
            Variant.STORM -> m = m or Mod.WIND or Mod.RAIN
            Variant.AUTUMN -> m = m or Mod.LEAVES
            Variant.WINTER -> m = m or Mod.SNOW or Mod.ICE_FLOORS
            Variant.ANCIENT -> m = m or Mod.EXTRA_TURRETS
            Variant.HARVEST -> m = m or Mod.FAST_PLATFORMS
            Variant.ECLIPSE -> m = m or Mod.DARK or Mod.ECLIPSE_DARK
            Variant.CRYSTAL -> m = m or Mod.BRICKS
        }
        if (realm == Realm.FROST) m = m or Mod.SNOW
        if (remixPlus && isGate) m = m or Mod.TIME_ATTACK
        m
    }

    val worldName: String get() = if (cycle == 0) realm.title else "${realm.title} · ${variant.title}${if (remixPlus) "+" else ""}"
    val title: String get() = if (isBoss) "Boss: ${realm.bossName}" else "Level $number"
}

object LevelCatalog {
    const val TOTAL_LEVELS = 10_000
    const val LEVELS_PER_WORLD = 50
    const val WORLDS = TOTAL_LEVELS / LEVELS_PER_WORLD

    // Mechanic unlock schedule (level numbers). Keeps early levels fresh, one idea at a time.
    const val UNLOCK_SPIKES = 11
    const val UNLOCK_SPIKESHELL = 11
    const val UNLOCK_SPRINGS = 21
    const val UNLOCK_ONEWAY = 21
    const val UNLOCK_MOVERS = 31
    const val UNLOCK_HOPPER = 31
    const val UNLOCK_SPARK = 41
    const val UNLOCK_TURRET = 41
    const val UNLOCK_CRUMBLE = 51
    const val UNLOCK_FLITBAT = 51
    const val UNLOCK_WALLJUMP = 61
    const val UNLOCK_CONVEYOR = 71
    const val UNLOCK_LEAF = 81
    const val UNLOCK_SAW = 91
    const val UNLOCK_FALLING_ROCK = 101
    const val UNLOCK_GOLEM = 151
    const val UNLOCK_GEYSER = 151
    const val UNLOCK_ICE = 201
    const val UNLOCK_PENGO = 201
    const val UNLOCK_WATER = 251
    const val UNLOCK_BOUNCE = 301
    const val UNLOCK_LAVA = 351
    const val UNLOCK_WISP = 351
    const val UNLOCK_GLOOMLING = 401
    const val UNLOCK_BOMBER = 451

    fun hasWallJump(level: Int) = level >= UNLOCK_WALLJUMP
}
