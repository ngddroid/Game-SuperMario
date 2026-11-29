package com.ngstudio.lanternleap.data

import com.ngstudio.lanternleap.R
import com.ngstudio.lanternleap.game.Pet

enum class Currency { COINS, GEMS }

class Skin(val id: String, val name: String, val price: Int, val currency: Currency, val fur: String, val hat: String?, val body: String?, val scarf: Int, val patch: Boolean = false, val eyeGlow: Boolean = false, val preview: Int)
class PetItem(val id: String, val kind: Int, val name: String, val perk: String, val price: Int, val currency: Currency, val preview: Int)
class Trail(val id: String, val kind: Int, val name: String, val price: Int, val currency: Currency, val color: Long)
class Booster(val id: String, val name: String, val desc: String, val price: Int, val icon: Int)
class Upgrade(val id: String, val name: String, val desc: String, val prices: IntArray, val icon: Int)

object Catalog {
    val skins = listOf(
        Skin("explorer", "Explorer", 0, Currency.COINS, "amber", "goggles", "satchel", 0x22B5A8, preview = R.drawable.skin_explorer),
        Skin("ninja", "Shadow Ninja", 1200, Currency.COINS, "amber", "hat_ninja", null, 0x2B2F3A, preview = R.drawable.skin_ninja),
        Skin("astronaut", "Star Pilot", 2500, Currency.COINS, "amber", "hat_astro", "suit_astro", 0x3D7BE0, preview = R.drawable.skin_astronaut),
        Skin("pirate", "Sky Pirate", 2000, Currency.COINS, "amber", "hat_pirate", null, 0xD9343A, patch = true, preview = R.drawable.skin_pirate),
        Skin("knight", "Lantern Knight", 3500, Currency.COINS, "amber", "hat_knight", "armor_body", 0x3D7BE0, preview = R.drawable.skin_knight),
        Skin("robo", "Robo Rufi", 4000, Currency.COINS, "snow", "hat_robo", null, 0xFF5A6E, preview = R.drawable.skin_robo),
        Skin("snowy", "Snow Buddy", 1800, Currency.COINS, "snow", "hat_beanie", null, 0x3D7BE0, preview = R.drawable.skin_snowy),
        Skin("wizard", "Star Wizard", 3000, Currency.COINS, "amber", "hat_wizard", null, 0x5B3FB8, preview = R.drawable.skin_wizard),
        Skin("samurai", "Samurai", 45, Currency.GEMS, "amber", "hat_samurai", null, 0xB0282E, preview = R.drawable.skin_samurai),
        Skin("hero", "Night Hero", 60, Currency.GEMS, "shadow", "hat_hero", null, 0xE23A4A, eyeGlow = true, preview = R.drawable.skin_hero),
        Skin("golden", "Golden King", 120, Currency.GEMS, "golden", "hat_crown", null, 0xF6C431, preview = R.drawable.skin_golden),
        Skin("shadow", "Moon Shadow", 80, Currency.GEMS, "shadow", "goggles", null, 0x9A6AFF, eyeGlow = true, preview = R.drawable.skin_shadow),
    )
    val pets = listOf(
        PetItem("firefly", Pet.PET_FIREFLY, "Glimmer", "Lights up dark levels", 2500, Currency.COINS, R.drawable.petui_firefly),
        PetItem("owl", Pet.PET_OWL, "Hoot", "Makes Star Gems shine brighter", 3000, Currency.COINS, R.drawable.petui_owl),
        PetItem("bot", Pet.PET_BOT, "Bolt", "Coin magnet", 4500, Currency.COINS, R.drawable.petui_bot),
        PetItem("dragon", Pet.PET_DRAGON, "Ember", "Zaps nearby enemies", 70, Currency.GEMS, R.drawable.petui_dragon),
    )
    val trails = listOf(
        Trail("leaf", 1, "Leaf Dash", 800, Currency.COINS, 0xFF8CE85A),
        Trail("sparkle", 2, "Stardust", 1200, Currency.COINS, 0xFFFFE45A),
        Trail("bubble", 5, "Bubbles", 1000, Currency.COINS, 0xFF8CE0FF),
        Trail("ember", 4, "Embers", 1500, Currency.COINS, 0xFFFF8A2E),
        Trail("rainbow", 3, "Rainbow", 40, Currency.GEMS, 0xFFFF5A8A),
    )
    val boosters = listOf(
        Booster("shield", "Sprout Shield", "Start the level as Mighty Rufi", 150, R.drawable.ic_shield),
        Booster("magnet", "Coin Magnet", "Pull nearby coins for one level", 120, R.drawable.ic_magnet),
        Booster("heart", "Extra Heart", "+1 heart for one level", 180, R.drawable.ic_heart),
        Booster("double", "Double Coins", "2x coins for one level", 250, R.drawable.ic_double),
    )
    val upgrades = listOf(
        Upgrade("hearts", "Brave Heart", "+1 max heart per level", intArrayOf(1500, 4500), R.drawable.ic_heart),
        Upgrade("magnet", "Lucky Paws", "Small permanent coin magnet", intArrayOf(800, 2000, 4000), R.drawable.ic_magnet),
        Upgrade("comet", "Comet Power", "Comet Charm lasts longer", intArrayOf(1000, 2500), R.drawable.ic_bolt),
    )

    /** 7-day login calendar rewards: (type, amount). type 0 = coins, 1 = gems, 2 = booster id index. */
    val daily = listOf(0 to 100, 0 to 150, 1 to 2, 0 to 250, 2 to 0, 0 to 400, 1 to 10)

    /** Lucky Spin segments (free once a day, earned rewards only). weight shown as odds on screen. */
    class SpinPrize(val label: String, val type: Int, val amount: Int, val weight: Int, val color: Long)
    val spin = listOf(
        SpinPrize("50", 0, 50, 26, 0xFFFFD23A), SpinPrize("1", 1, 1, 12, 0xFF56E0F5), SpinPrize("100", 0, 100, 20, 0xFFFF8A3A),
        SpinPrize("Magnet", 2, 1, 10, 0xFF5BD14A), SpinPrize("200", 0, 200, 14, 0xFF9A6AFF), SpinPrize("3", 1, 3, 6, 0xFF3DB6F0),
        SpinPrize("Shield", 2, 0, 8, 0xFFFF5A8A), SpinPrize("500", 0, 500, 4, 0xFFF6C431),
    )

    class MissionDef(val id: String, val text: String, val goal: Int, val reward: Int)
    val missionPool = listOf(
        MissionDef("coins", "Collect %d coins", 150, 120), MissionDef("stomps", "Stomp %d enemies", 20, 120), MissionDef("clears", "Clear %d levels", 3, 150),
        MissionDef("gems", "Find %d Star Gems", 3, 200), MissionDef("stars", "Earn %d stars", 6, 150), MissionDef("crates", "Open %d rune crates", 6, 100),
        MissionDef("endless", "Play Endless Dash %d time", 1, 100), MissionDef("twirls", "Tail-twirl %d times", 25, 100), MissionDef("checkpoints", "Light %d checkpoints", 4, 100),
        MissionDef("zaps", "Blast %d foes", 15, 120),
    )

    class AchDef(val id: String, val title: String, val desc: String, val stat: String, val goal: Long, val gems: Int)
    val achievements = listOf(
        AchDef("clear1", "First Light", "Clear your first level", "clears", 1, 2),
        AchDef("clear10", "Lantern Lighter", "Clear 10 levels", "clears", 10, 3),
        AchDef("clear50", "Realm Runner", "Clear 50 levels", "clears", 50, 5),
        AchDef("clear100", "Sky Walker", "Clear 100 levels", "clears", 100, 8),
        AchDef("clear500", "Realm Master", "Clear 500 levels", "clears", 500, 15),
        AchDef("clear1000", "Legend of Light", "Clear 1,000 levels", "clears", 1000, 25),
        AchDef("clear5000", "Eternal Lantern", "Clear 5,000 levels", "clears", 5000, 50),
        AchDef("clear10000", "All Ten Thousand", "Clear every level", "clears", 10000, 200),
        AchDef("boss1", "Gloom Breaker", "Defeat your first boss", "bosses", 1, 5),
        AchDef("boss10", "Boss Hunter", "Defeat 10 bosses", "bosses", 10, 15),
        AchDef("boss50", "Gloom's Nightmare", "Defeat 50 bosses", "bosses", 50, 40),
        AchDef("coins1k", "Pocket Change", "Collect 1,000 coins", "coins", 1000, 2),
        AchDef("coins10k", "Coin Collector", "Collect 10,000 coins", "coins", 10000, 5),
        AchDef("coins100k", "Treasure Tail", "Collect 100,000 coins", "coins", 100000, 15),
        AchDef("gems10", "Shiny Eyes", "Find 10 Star Gems", "gems", 10, 3),
        AchDef("gems100", "Gem Seeker", "Find 100 Star Gems", "gems", 100, 10),
        AchDef("gems1000", "Starlight Vault", "Find 1,000 Star Gems", "gems", 1000, 30),
        AchDef("stomp100", "Bounce Boss", "Stomp 100 enemies", "stomps", 100, 3),
        AchDef("stomp1000", "Gloom Sweeper", "Stomp 1,000 enemies", "stomps", 1000, 10),
        AchDef("stars30", "Shooting Star", "Earn 30 stars", "stars", 30, 3),
        AchDef("stars300", "Constellation", "Earn 300 stars", "stars", 300, 10),
        AchDef("perfect10", "Perfectionist", "3-star 10 levels", "perfect", 10, 5),
        AchDef("streak7", "Faithful Friend", "7-day login streak", "streak", 7, 5),
        AchDef("skin1", "New Look", "Buy your first skin", "skins", 2, 2),
        AchDef("skinAll", "Wardrobe Legend", "Own every skin", "skins", 12, 30),
        AchDef("pet1", "Best Buddy", "Adopt a pet", "pets", 1, 3),
        AchDef("endless5k", "Dash Rookie", "Score 5,000 in Endless Dash", "endless", 5000, 3),
        AchDef("endless25k", "Dash Pro", "Score 25,000 in Endless Dash", "endless", 25000, 10),
        AchDef("daily5", "Challenger", "Finish 5 Daily Challenges", "dailies", 5, 5),
        AchDef("twirl500", "Spin Doctor", "Tail-twirl 500 times", "twirls", 500, 5),
        AchDef("zap100", "Sharp Shooter", "Blast 100 foes", "zaps", 100, 5),
        AchDef("zap1000", "Blaster Hero", "Blast 1,000 foes", "zaps", 1000, 15),
        AchDef("arsenal", "Full Arsenal", "Own all 10 blasters", "weapons", 10, 25),
    )
}
