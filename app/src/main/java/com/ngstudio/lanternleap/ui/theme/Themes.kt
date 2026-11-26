package com.ngstudio.lanternleap.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/**
 * The theme collection: 58 hand-picked, natural (non-neon) palettes. Sunny Meadow is owned from the start;
 * every other theme is found as a random reward when clearing levels.
 */
object ThemeBook {
    class Spec(val id: String, val name: String, val top: Long, val bottom: Long, val land: Long, val primary: Long, val accent: Long, val panel: Long, val dark: Boolean = false)

    val specs = listOf(
        Spec("meadow", "Sunny Meadow", 0xFF5FB8F5, 0xFFC8EEFF, 0xFF5BB04A, 0xFF5BB84A, 0xFFFF9A3A, 0xFFFFF7E6),
        Spec("ocean", "Ocean Breeze", 0xFF1E9EC8, 0xFFB8F0F0, 0xFF2EA88E, 0xFF2EAFC4, 0xFFFFB84A, 0xFFEFFCFF),
        Spec("candy", "Candy Pop", 0xFFF2A6CF, 0xFFFFE8F4, 0xFFE58AC0, 0xFFE06AAE, 0xFF8A6AE0, 0xFFFFF4FA),
        Spec("frost", "Frost Glow", 0xFF7CC0FF, 0xFFF0FAFF, 0xFF8EC0E8, 0xFF4A9AE0, 0xFF9A7AE0, 0xFFF6FBFF),
        Spec("lava", "Lava Forge", 0xFF3A1418, 0xFFC8542A, 0xFF5A2026, 0xFFE07A2E, 0xFFF2C04A, 0xFF3A2228, true),
        Spec("royal", "Royal Gold", 0xFF3A2A6A, 0xFF9A7AD8, 0xFF4A3488, 0xFFE0B031, 0xFFC8443A, 0xFFFFF7DC),
        Spec("blossom", "Cherry Blossom", 0xFFF4B6C8, 0xFFFFF0F3, 0xFF9CCB7A, 0xFFE57A9A, 0xFF6AA85A, 0xFFFFF6F8),
        Spec("maple", "Autumn Maple", 0xFFF0A060, 0xFFFFE6C0, 0xFFC8702E, 0xFFD9692E, 0xFF8A5A2A, 0xFFFFF3E2),
        Spec("dune", "Desert Dune", 0xFFF2B266, 0xFFFFE8B8, 0xFFE0A85E, 0xFFD08A3A, 0xFF2EA8A0, 0xFFFFF6E2),
        Spec("jungle", "Jungle Canopy", 0xFF4FA87A, 0xFFCFF0C8, 0xFF2E7A4A, 0xFF3E9A4A, 0xFFF2B23A, 0xFFF4FFEE),
        Spec("lavender", "Lavender Field", 0xFFB4A0E0, 0xFFF0E8FF, 0xFF9A88C8, 0xFF8A6AC8, 0xFFE8A23A, 0xFFFAF6FF),
        Spec("mint", "Mint Breeze", 0xFF7ED8C0, 0xFFE8FFF6, 0xFF5ABF9A, 0xFF3EB08A, 0xFFF27A6A, 0xFFF2FFFA),
        Spec("coral", "Coral Reef", 0xFF3EC0D0, 0xFFC8F6F0, 0xFFF09A88, 0xFFF0786A, 0xFF2E9AB8, 0xFFFFF6F2),
        Spec("deepsea", "Deep Sea", 0xFF123A6A, 0xFF2E7AA8, 0xFF1E4A6A, 0xFF2E8AC8, 0xFFF2C04A, 0xFF1A3050, true),
        Spec("sunsetbay", "Sunset Bay", 0xFFF08A5A, 0xFFFFD2A0, 0xFF8A5A7A, 0xFFE86A4A, 0xFF4A7AC8, 0xFFFFF2E8),
        Spec("starry", "Starry Night", 0xFF1A2050, 0xFF3A4A8A, 0xFF2A3460, 0xFF5A7AE0, 0xFFF2D24A, 0xFF222A54, true),
        Spec("aurora", "Aurora Sky", 0xFF1E3A5A, 0xFF4AA89A, 0xFF1E5A5A, 0xFF3EB89A, 0xFFB08AE0, 0xFF1E3446, true),
        Spec("pumpkin", "Pumpkin Patch", 0xFFF2A04A, 0xFFFFE2B0, 0xFF8A6A3A, 0xFFE07A20, 0xFF6A4AA0, 0xFFFFF2E0),
        Spec("honey", "Honeycomb", 0xFFF6C84A, 0xFFFFF0C0, 0xFFD8A030, 0xFFE0A020, 0xFF8A5A2A, 0xFFFFF8E0),
        Spec("bamboo", "Bamboo Grove", 0xFF9AD08A, 0xFFE8F8D8, 0xFF5A9A4A, 0xFF4A9A3A, 0xFFD04A4A, 0xFFF6FFF0),
        Spec("rose", "Rose Garden", 0xFFF2A0B0, 0xFFFFE8EE, 0xFF6AA060, 0xFFD84A6A, 0xFF5A9A4A, 0xFFFFF4F6),
        Spec("lemon", "Lemon Zest", 0xFFF2DC5A, 0xFFFFFAD8, 0xFFA8C84A, 0xFFE0B820, 0xFF3E9AD8, 0xFFFFFCE8),
        Spec("peach", "Peach Sorbet", 0xFFF8B494, 0xFFFFEADE, 0xFFE89A7A, 0xFFF2885A, 0xFF5AA8B8, 0xFFFFF6F0),
        Spec("berry", "Berry Smoothie", 0xFFC86A9A, 0xFFF6D0E4, 0xFF9A4A7A, 0xFFB8487A, 0xFF4AB0A0, 0xFFFFF2F8),
        Spec("blueberry", "Blueberry Hill", 0xFF5A78C8, 0xFFD0DCF8, 0xFF4A62A8, 0xFF4A68C8, 0xFFF2A83A, 0xFFF4F6FF),
        Spec("pine", "Pine Forest", 0xFF4A8A7A, 0xFFC8E8D8, 0xFF2E6A50, 0xFF2E8A5A, 0xFFE8A04A, 0xFFF2FAF4),
        Spec("mist", "Mountain Mist", 0xFF8AA8C0, 0xFFE8F0F6, 0xFF7A9AAA, 0xFF5A8AAA, 0xFFD88A5A, 0xFFF6F9FB),
        Spec("rainy", "Rainy Day", 0xFF6A8098, 0xFFC8D4E0, 0xFF5A7A6A, 0xFF4A8AB8, 0xFFF2C04A, 0xFFF4F7FA),
        Spec("spring", "Spring Garden", 0xFF8ACCF0, 0xFFE6F8FF, 0xFF7AC85A, 0xFF5AB84A, 0xFFF27AA0, 0xFFFAFFF4),
        Spec("beach", "Summer Beach", 0xFF4AB8E8, 0xFFFFF0C8, 0xFFF2D08A, 0xFF2EA8D8, 0xFFF2784A, 0xFFFFFAEE),
        Spec("winter", "Winter Wonder", 0xFFA8D0F0, 0xFFFFFFFF, 0xFFD8E8F4, 0xFF5A9AD8, 0xFFD84A5A, 0xFFFAFDFF),
        Spec("harvest", "Harvest Moon", 0xFF3A3060, 0xFFE08A4A, 0xFF6A4A3A, 0xFFE0943A, 0xFFF2D24A, 0xFF3A2E40, true),
        Spec("ginger", "Gingerbread", 0xFFC88A5A, 0xFFF6E0C8, 0xFF9A6A42, 0xFFB86A3A, 0xFFE84A5A, 0xFFFFF4E8),
        Spec("cocoa", "Chocolate Mill", 0xFF6A4A3A, 0xFFC8A080, 0xFF5A3A2A, 0xFFA0603A, 0xFFF2C24A, 0xFFFFF2E4),
        Spec("cotton", "Cotton Candy", 0xFFB8C8F8, 0xFFFFE8F6, 0xFFF2B8D8, 0xFF8AA0F0, 0xFFF28AB8, 0xFFFFFAFE),
        Spec("icecream", "Ice Cream", 0xFFF8D8B8, 0xFFFFF6EC, 0xFFA8D8C0, 0xFFE88AA0, 0xFF6AB8A8, 0xFFFFFCF8),
        Spec("tropical", "Tropical Lagoon", 0xFF2EC4C8, 0xFFD8FFF0, 0xFF4AB86A, 0xFF2EB0A8, 0xFFF29A3A, 0xFFF2FFFC),
        Spec("savanna", "Savanna", 0xFFE8B060, 0xFFFFF0C8, 0xFFB8A04A, 0xFFC8842E, 0xFF5A8A3A, 0xFFFFF8E6),
        Spec("canyon", "Canyon Red", 0xFFD8703A, 0xFFF8C8A0, 0xFFA84A2A, 0xFFC8562E, 0xFF3E8AA8, 0xFFFFF2EA),
        Spec("emerald", "Emerald Isle", 0xFF3EA87A, 0xFFD8F8E8, 0xFF2E8A5A, 0xFF2E9A6A, 0xFFE8B83A, 0xFFF2FFF8),
        Spec("sapphire", "Sapphire Lake", 0xFF2E5AB8, 0xFFA8C8F0, 0xFF2E4A8A, 0xFF3A6AD0, 0xFFF2C04A, 0xFFF2F6FF),
        Spec("ruby", "Ruby Castle", 0xFF8A2A3A, 0xFFE08A8A, 0xFF6A2A3A, 0xFFC83A4A, 0xFFF2C04A, 0xFFFFF2F2),
        Spec("amethyst", "Amethyst Cave", 0xFF4A2E6A, 0xFFA08AC8, 0xFF3A2A5A, 0xFF8A5AC0, 0xFFE8B84A, 0xFF2E2440, true),
        Spec("jade", "Jade Temple", 0xFF2E8A7A, 0xFFC8EEE0, 0xFF3A7A5A, 0xFF2E9A7A, 0xFFD8A040, 0xFFF4FFFA),
        Spec("copper", "Copper Clock", 0xFF8A5A3A, 0xFFE8C8A0, 0xFF6A4A3A, 0xFFC07A3A, 0xFF3E8A9A, 0xFFFFF4E8),
        Spec("steam", "Steam Works", 0xFF5A6878, 0xFFC8D0D8, 0xFF4A5462, 0xFF7A8A9A, 0xFFE09A3A, 0xFFF4F6F8),
        Spec("pirate", "Pirate Cove", 0xFF2E6A8A, 0xFFA8D8E8, 0xFFC8A060, 0xFFB8402E, 0xFFE8B83A, 0xFFFFF6E6),
        Spec("viking", "Viking Fjord", 0xFF4A6A8A, 0xFFD0E0EA, 0xFF5A7A6A, 0xFF3A6A9A, 0xFFD8A03A, 0xFFF6F8FA),
        Spec("samurai", "Samurai Dawn", 0xFFF2B0A0, 0xFFFFEEE6, 0xFF7A9A5A, 0xFFC83A3A, 0xFF3A3A4A, 0xFFFFF8F4),
        Spec("festival", "Lantern Festival", 0xFF2A1E4A, 0xFFE87A4A, 0xFF3A2A4A, 0xFFE8603A, 0xFFF2C84A, 0xFF3A2A40, true),
        Spec("firefly", "Firefly Night", 0xFF1A2A3A, 0xFF3A5A4A, 0xFF1E3A30, 0xFF6AA85A, 0xFFE8D24A, 0xFF1E2E30, true),
        Spec("moonlight", "Moonlight", 0xFF202A4A, 0xFF5A6A9A, 0xFF2A3458, 0xFF7A8AD0, 0xFFE8E0B0, 0xFF262E4E, true),
        Spec("rainbow", "Rainbow Hills", 0xFF7AC8F8, 0xFFFFF0D0, 0xFF6AC85A, 0xFFF27A4A, 0xFF8A6AE0, 0xFFFFFAF0),
        Spec("sakuranight", "Sakura Night", 0xFF2A2448, 0xFF8A5A8A, 0xFF3A2A48, 0xFFE88AA8, 0xFFF2D0A0, 0xFF302A48, true),
        Spec("goldenhour", "Golden Hour", 0xFFF2A85A, 0xFFFFE0A0, 0xFFC8904A, 0xFFE8902E, 0xFF5A7AB8, 0xFFFFF6E6),
        Spec("marsh", "Misty Marsh", 0xFF7A9A8A, 0xFFD8E8DE, 0xFF5A7A5A, 0xFF5A8A6A, 0xFFC88A4A, 0xFFF4F8F4),
        Spec("snowfox", "Snow Fox", 0xFFC8DCEC, 0xFFFFFFFF, 0xFFE0EAF2, 0xFFE8803A, 0xFF5A8AC8, 0xFFFFFFFF),
        Spec("skycastle", "Sky Castle", 0xFF5AA0F0, 0xFFF0F8FF, 0xFFD8E4F0, 0xFF4A80D8, 0xFFF2B83A, 0xFFFFFFFF),
    )

    private fun c(v: Long) = Color(v)
    private fun Color.dk(k: Float) = lerp(this, Color.Black, k)
    private fun Color.lt(k: Float) = lerp(this, Color.White, k)

    fun build(s: Spec): UiTheme {
        val panel = c(s.panel); val primary = c(s.primary); val accent = c(s.accent); val land = c(s.land)
        val border = if (s.dark) accent.lt(0.1f) else lerp(panel, primary, 0.45f).dk(0.55f)
        return UiTheme(
            s.id, c(s.top), c(s.bottom), lerp(land, c(s.bottom), 0.4f), land,
            panel, if (s.dark) panel.lt(0.06f) else lerp(panel, land, 0.12f).dk(0.04f), border,
            primary, primary.dk(0.38f), accent, accent.dk(0.38f), Color(0xFFE5484D), Color(0xFF9A1E2A),
            if (s.dark) Color(0xFFF6F0E6) else Color(0xFF3A2412), if (s.dark) Color(0xFFC8BEB0) else Color(0xFF8A6A4A), c(s.top).dk(0.78f), s.dark,
        )
    }

    val themes: List<UiTheme> by lazy { specs.map { build(it) } }
    fun byId(id: String): UiTheme = themes.firstOrNull { it.id == id } ?: themes[0]
    fun spec(id: String) = specs.firstOrNull { it.id == id } ?: specs[0]
}
