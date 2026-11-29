package com.ngstudio.lanternleap.data

import com.ngstudio.lanternleap.R
import com.ngstudio.lanternleap.level.LevelCatalog

/**
 * Sticker album (F8): 10 realm pages × 6 stickers, all earned by playing (no gacha, no purchases).
 * Each page is tied to the realm's first world; a full page pays 10 gems once.
 */
object Stickers {
    class Kind(val name: String, val desc: String, val icon: Int)
    val kinds = listOf(
        Kind("First Steps", "Clear the world's first level", R.drawable.ic_flag),
        Kind("Explorer", "Clear 25 levels in this world", R.drawable.ic_map),
        Kind("Gem Hunter", "All 3 Star Gems in 5 levels", R.drawable.ic_gem),
        Kind("Boss Buster", "Beat the realm boss", R.drawable.ic_skull),
        Kind("Superstar", "3 stars on 10 levels", R.drawable.ic_star),
        Kind("Daredevil", "Clear the Hardcore challenge", R.drawable.ic_bolt),
    )
    const val PAGES = 10
    const val PAGE_REWARD = 10

    fun earned(realm: Int, k: Int): Boolean {
        val base = realm * LevelCatalog.LEVELS_PER_WORLD
        return when (k) {
            0 -> Save.isCleared(base + 1)
            1 -> (1..50).count { Save.isCleared(base + it) } >= 25
            2 -> (1..50).count { Save.gemsOf(base + it) == 7 } >= 5
            3 -> Save.isCleared(base + 50)
            4 -> (1..50).count { Save.starsOf(base + it) >= 3 } >= 10
            else -> Save.hardcoreDone(realm)
        }
    }
    fun count(realm: Int) = kinds.indices.count { earned(realm, it) }
    fun total() = (0 until PAGES).sumOf { count(it) }
    fun pageDone(realm: Int) = count(realm) == kinds.size
    fun claimed(realm: Int) = Save.owns("stickers:$realm")
    fun claim(realm: Int): Boolean {
        if (!pageDone(realm) || claimed(realm)) return false
        Save.grant("stickers:$realm"); Save.addGems(PAGE_REWARD); return true
    }
}
