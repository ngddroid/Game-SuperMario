package com.ngstudio.lanternleap.data

/**
 * Blasters for the FIRE button (docs/ROUND4_VISUALS_WEAPONS_POLISH.md §C, revised in round 4b).
 * Toy sci-fi blasters: proper gun silhouettes (grip, body, barrel, energy cell) in bright toy colours, firing
 * energy bolts. Foes still poof into sparkles (no gore), which keeps the game in the cartoon-action rating band.
 *
 * Progression ("more power on big stages"):
 *  - each blaster unlocks when you reach its stage, then is bought with coins (the Nova Cannon with gems);
 *  - Lv2 and Lv3 cost coins, Lv4 and Lv5 cost Power Cores, which only boss clears and every 10th stage give;
 *  - foes get tougher on later stages (see GameWorld.toughness), so upgrades and bigger blasters really matter.
 */
class WeaponDef(
    val id: String, val kind: Int, val name: String, val verb: String,
    val unlock: Int, val price: Int, val currency: Currency, val upgrade: IntArray,
    val pips: Int, val rate: Float, val speed: Float, val life: Float, val dmg: Float,
    val power: Int, val speedBar: Int, val range: Int, val glow: Int,
    val color: Long, val lv3: String,
)

object Weapons {
    const val POP = 0; const val TWIN = 1; const val SCATTER = 2; const val RAPID = 3; const val BUBBLE = 4
    const val FROST = 5; const val DISC = 6; const val SEEKER = 7; const val THUNDER = 8; const val NOVA = 9
    const val MAX_LEVEL = 5
    const val GLOW_MAX = 10f
    /** Power Cores for Lv4 and Lv5. */
    val CORE_COST = intArrayOf(1, 2)

    val all = listOf(
        WeaponDef("pop", POP, "Pop Pistol", "Quick bolts, never runs dry", 1, 0, Currency.COINS, intArrayOf(250, 600), 0, 3.2f, 16f, 0.55f, 1f, 1, 4, 3, 0, 0xFFFF8A3A, "Double tap"),
        WeaponDef("twin", TWIN, "Twin Blasters", "Two bolts side by side", 6, 450, Currency.COINS, intArrayOf(300, 700), 0, 2.8f, 16f, 0.55f, 1f, 2, 4, 3, 0, 0xFF3DB6F0, "Triple bolts"),
        WeaponDef("scatter", SCATTER, "Scatter Blaster", "A wide burst up close", 12, 800, Currency.COINS, intArrayOf(400, 900), 1, 1.6f, 14f, 0.3f, 1f, 4, 2, 1, 1, 0xFFFF5A6E, "Seven pellets"),
        WeaponDef("rapid", RAPID, "Rapid Repeater", "Hold FIRE for a bolt stream", 20, 1100, Currency.COINS, intArrayOf(550, 1100), 0, 7.5f, 18f, 0.5f, 0.55f, 2, 5, 3, 0, 0xFF5BD14A, "Even faster"),
        WeaponDef("bubble", BUBBLE, "Bubble Bazooka", "Traps foes in big bubbles", 30, 1400, Currency.COINS, intArrayOf(700, 1400), 1, 1.2f, 6f, 1.3f, 1f, 2, 2, 3, 1, 0xFF8CE0FF, "Giant bubbles"),
        WeaponDef("frost", FROST, "Frost Ray", "Freezes foes into ice blocks", 45, 1800, Currency.COINS, intArrayOf(900, 1800), 1, 2.2f, 15f, 0.5f, 1f, 3, 3, 3, 1, 0xFF9AE8FF, "Longer freeze"),
        WeaponDef("disc", DISC, "Disc Launcher", "Pierces and grabs coins", 60, 2300, Currency.COINS, intArrayOf(1100, 2300), 1, 1.5f, 13f, 1.2f, 1.5f, 3, 3, 4, 1, 0xFFB8F04A, "Two discs"),
        WeaponDef("seeker", SEEKER, "Seeker Rockets", "Mini rockets that home in", 80, 2900, Currency.COINS, intArrayOf(1400, 2900), 2, 1.1f, 9f, 1.8f, 1.2f, 4, 2, 5, 2, 0xFFFFB42E, "Four rockets"),
        WeaponDef("thunder", THUNDER, "Thunder Rifle", "Lightning that chains between foes", 110, 3600, Currency.COINS, intArrayOf(1800, 3600), 2, 1.1f, 22f, 0.45f, 2f, 4, 2, 4, 2, 0xFFB48AFF, "Chains to 5"),
        WeaponDef("nova", NOVA, "Nova Cannon", "A huge orb that blasts through everything", 150, 90, Currency.GEMS, intArrayOf(40, 90), 3, 0.7f, 11f, 1.0f, 4f, 5, 1, 4, 3, 0xFFFF6AD5, "Bigger nova"),
    )

    /** Ids used by the first zapper build, mapped to their blaster successors. */
    private val legacy = mapOf("spark" to "pop", "puffer" to "scatter", "leaf" to "disc", "swarm" to "seeker", "kite" to "thunder")
    fun migrate(id: String) = legacy[id] ?: id
    fun byId(id: String) = all.firstOrNull { it.id == migrate(id) } ?: all[0]
    fun byKind(k: Int) = all.getOrElse(k) { all[0] }
    fun rateAt(d: WeaponDef, lvl: Int) = d.rate * (if (lvl >= 2) 1.25f else 1f) * (if (lvl >= 3 && d.kind == RAPID) 1.3f else 1f)
    fun lifeAt(d: WeaponDef, lvl: Int) = d.life * if (lvl >= 2) 1.15f else 1f
    /** Damage per hit: Lv4 and Lv5 are the Power Core boosts. */
    fun dmgAt(d: WeaponDef, lvl: Int) = d.dmg * when { lvl >= 5 -> 1.9f; lvl >= 4 -> 1.45f; else -> 1f }
    /** 1..5 bar values the shop shows for a given level (ghost pips preview the next one). */
    fun powerBar(d: WeaponDef, lvl: Int) = (d.power + (if (lvl >= 4) 1 else 0) + (if (lvl >= 5) 1 else 0)).coerceAtMost(7)
    fun speedBarAt(d: WeaponDef, lvl: Int) = (d.speedBar + if (lvl >= 2) 1 else 0).coerceAtMost(6)
}
