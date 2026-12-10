package com.ngstudio.lanternleap.data

import android.content.Context
import android.content.SharedPreferences
import android.util.AtomicFile
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.ngstudio.lanternleap.game.RunConfig
import com.ngstudio.lanternleap.game.RunResult
import com.ngstudio.lanternleap.level.LevelCatalog
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.time.LocalDate
import kotlin.math.max
import kotlin.math.min

/**
 * All persistent player state. Settings/economy live in SharedPreferences; per-level progress
 * (cleared, stars, gems for 10,000 levels) lives in a compact binary file written atomically.
 * Fields are Compose state so the UI updates automatically.
 */
object Save {
    private lateinit var prefs: SharedPreferences
    private lateinit var progressFile: AtomicFile
    private const val N = LevelCatalog.TOTAL_LEVELS

    private val cleared = BooleanArray(N + 1)
    private val stars = ByteArray(N + 1)
    private val gemMask = ByteArray(N + 1)
    var progressVersion by mutableIntStateOf(0); private set

    var coins by mutableIntStateOf(0); private set
    var gems by mutableIntStateOf(0); private set
    var onboardingDone by mutableStateOf(false)
    var skin by mutableStateOf("explorer"); private set
    var pet by mutableStateOf(""); private set
    /** Victory pose played at the Sky Lantern shrine (F4). */
    var victoryPose by mutableStateOf("cheer"); private set
    var trail by mutableStateOf(""); private set
    /** Equipped zapper (FIRE button). The Spark Lantern is free and always owned. */
    var weapon by mutableStateOf("pop"); private set
    /** Power Cores: earned on big stages (boss clears and every 10th stage), spent on blaster Lv4 / Lv5. */
    var cores by mutableIntStateOf(0); private set
    var theme by mutableStateOf("meadow"); private set
    var owned by mutableStateOf(setOf("skin:explorer", "theme:meadow")); private set
    var boosters by mutableStateOf(mapOf<String, Int>()); private set
    var upgrades by mutableStateOf(mapOf<String, Int>()); private set
    var adUnlocked by mutableStateOf(setOf<Int>()); private set

    // settings
    var music by mutableStateOf(0.8f)
    var sfx by mutableStateOf(0.9f)
    var vibration by mutableStateOf(true)
    var notificationsEnabled by mutableStateOf(true)
    var controlScale by mutableStateOf(1f)
    var controlOpacity by mutableStateOf(0.55f)
    var leftHanded by mutableStateOf(false)
    var oneThumb by mutableStateOf(false)
    var reduceMotion by mutableStateOf(false)
    /** Android "Remove animations" accessibility setting: treat it as Reduce Motion in levels. */
    private fun systemAnimationsOff(): Boolean = try { !android.animation.ValueAnimator.areAnimatorsEnabled() } catch (_: Throwable) { false }
    var assist by mutableStateOf(false)
    var showFps by mutableStateOf(false)
    /** 0 = High (3D), 1 = Balanced (lighter 3D), 2 = Classic 2D renderer. */
    var graphics by mutableStateOf(0)
    /** Haptic strength 0..1 (F7). */
    var hapticStrength by mutableStateOf(0.8f)
    /** True once the first 3D level measured this phone's frame rate (F2 auto-detect). */
    var gfxChecked = false
    var ctlPositions by mutableStateOf<FloatArray?>(null)  // custom button centres (fractions of screen): L, R, Jump, Action
    var debugAutopilot by mutableStateOf(false)   // debug builds only, not persisted
    var debugFestival: String? = null               // debug builds only: force a festival
    private var maxSeenDay = 0L
    /** True when the device date is earlier than a day the game has already seen (date tampering guard). */
    fun clockRolledBack(): Boolean = System.currentTimeMillis() / 86_400_000L < maxSeenDay - 1
    var dailyPopupShown = false                     // at most one auto popup per app launch

    // meta
    var lastDailyDay by mutableStateOf(0L); private set
    var dailyStreak by mutableIntStateOf(0); private set
    var lastSpinDay by mutableStateOf(0L); private set
    var dailyChallengeDay by mutableStateOf(0L); private set
    var endlessBest by mutableIntStateOf(0); private set
    var missionDay by mutableStateOf(0L); private set
    var missions by mutableStateOf(listOf<MissionState>()); private set
    var achievementsClaimed by mutableStateOf(setOf<String>()); private set
    var stats by mutableStateOf(mapOf<String, Long>()); private set
    var lastLevelPlayed by mutableIntStateOf(1)

    class MissionState(val id: String, val progress: Int, val claimed: Boolean)

    private var initialized = false

    fun initIfNeeded(ctx: Context) {
        if (!initialized) init(ctx)
    }

    fun init(ctx: Context) {
        prefs = ctx.applicationContext.getSharedPreferences("lantern_save", Context.MODE_PRIVATE)
        val dir = File(ctx.applicationContext.filesDir, "save").apply { mkdirs() }
        progressFile = AtomicFile(File(dir, "progress.bin"))
        // the best-run ghost runner was removed: clear any ghost recordings older versions saved
        File(dir, "ghosts").takeIf { it.exists() }?.deleteRecursively()
        loadPrefs(); loadProgress(); refreshMissions()
        initialized = true
    }

    private fun loadPrefs() {
        val p = prefs
        coins = p.getInt("coins", 150); gems = p.getInt("gems", 5)
        onboardingDone = p.getBoolean("onboarding", false)
        skin = p.getString("skin", "explorer")!!; weapon = Weapons.migrate(p.getString("weapon", "pop")!!).let { w -> if (Weapons.all.any { it.id == w }) w else "pop" }; cores = p.getInt("cores", 0); pet = p.getString("pet", "")!!; trail = p.getString("trail", "")!!; theme = p.getString("theme", "meadow")!!
        owned = p.getStringSet("owned", setOf("skin:explorer", "theme:meadow"))!!.toSet()
        boosters = decodeMap(p.getString("boosters", "")!!).mapValues { it.value.toInt() }
        upgrades = decodeMap(p.getString("upgrades", "")!!).mapValues { it.value.toInt() }
        adUnlocked = p.getStringSet("adUnlocked", emptySet())!!.mapNotNull { it.toIntOrNull() }.toSet()
        music = p.getFloat("music", 0.8f); sfx = p.getFloat("sfx", 0.9f); vibration = p.getBoolean("vibration", true); notificationsEnabled = p.getBoolean("notificationsEnabled", true)
        controlScale = p.getFloat("ctlScale", 1f); controlOpacity = p.getFloat("ctlOpacity", 0.55f); leftHanded = p.getBoolean("leftHanded", false)
        oneThumb = p.getBoolean("oneThumb", false); ctlPositions = p.getString("ctlPos", "")!!.split(',').mapNotNull { it.toFloatOrNull() }.takeIf { it.size == 8 || it.size == 10 }?.toFloatArray(); reduceMotion = p.getBoolean("reduceMotion", false); assist = p.getBoolean("assist", false); showFps = p.getBoolean("showFps", false); graphics = p.getInt("graphics", 0); hapticStrength = p.getFloat("hapStr", 0.8f); gfxChecked = p.getBoolean("gfxChecked", false)
        lastDailyDay = p.getLong("lastDaily", 0); dailyStreak = p.getInt("streak", 0); lastSpinDay = p.getLong("lastSpin", 0)
        dailyChallengeDay = p.getLong("dailyChallenge", 0); endlessBest = p.getInt("endlessBest", 0)
        missionDay = p.getLong("missionDay", 0)
        missions = (p.getString("missions", "") ?: "").split(';').filter { it.isNotBlank() }.mapNotNull { s -> val a = s.split(','); if (a.size == 3) MissionState(a[0], a[1].toInt(), a[2] == "1") else null }
        achievementsClaimed = p.getStringSet("ach", emptySet())!!.toSet()
        stats = decodeMap(p.getString("stats", "")!!)
        lastLevelPlayed = p.getInt("lastLevel", 1)
        victoryPose = p.getString("pose", "cheer") ?: "cheer"
        maxSeenDay = p.getLong("maxSeenDay", 0L)
        val todayDay = System.currentTimeMillis() / 86_400_000L
        if (todayDay > maxSeenDay) { maxSeenDay = todayDay; p.edit().putLong("maxSeenDay", maxSeenDay).apply() }
    }

    fun saveSettings() {
        prefs.edit().putFloat("music", music).putFloat("sfx", sfx).putBoolean("vibration", vibration).putBoolean("notificationsEnabled", notificationsEnabled).putFloat("ctlScale", controlScale)
            .putFloat("ctlOpacity", controlOpacity).putBoolean("leftHanded", leftHanded).putBoolean("oneThumb", oneThumb)
            .putBoolean("reduceMotion", reduceMotion).putBoolean("assist", assist).putBoolean("showFps", showFps).putInt("graphics", graphics).putFloat("hapStr", hapticStrength).putBoolean("gfxChecked", gfxChecked)
            .putString("ctlPos", ctlPositions?.joinToString(",") ?: "").apply()
    }

    private fun saveMeta() {
        prefs.edit().putInt("coins", coins).putInt("gems", gems).putBoolean("onboarding", onboardingDone).putString("skin", skin).putString("weapon", weapon).putInt("cores", cores).putString("pet", pet)
            .putString("trail", trail).putString("theme", theme).putStringSet("owned", owned).putString("boosters", encodeMap(boosters.mapValues { it.value.toLong() }))
            .putString("upgrades", encodeMap(upgrades.mapValues { it.value.toLong() })).putStringSet("adUnlocked", adUnlocked.map { it.toString() }.toSet())
            .putLong("lastDaily", lastDailyDay).putInt("streak", dailyStreak).putLong("lastSpin", lastSpinDay).putLong("dailyChallenge", dailyChallengeDay)
            .putInt("endlessBest", endlessBest).putLong("missionDay", missionDay)
            .putString("missions", missions.joinToString(";") { "${it.id},${it.progress},${if (it.claimed) 1 else 0}" })
            .putStringSet("ach", achievementsClaimed).putString("stats", encodeMap(stats)).putInt("lastLevel", lastLevelPlayed).apply()
    }

    private fun decodeMap(s: String): Map<String, Long> = s.split(';').filter { it.contains('=') }.associate { val (k, v) = it.split('='); k to (v.toLongOrNull() ?: 0L) }
    private fun encodeMap(m: Map<String, Long>) = m.entries.joinToString(";") { "${it.key}=${it.value}" }

    // ------------------------------------------------------------------ level progress
    private fun loadProgress() {
        try {
            progressFile.openRead().use { raw ->
                val inp = DataInputStream(raw.buffered())
                val v = inp.readInt()
                if (v != 1) return
                val count = inp.readInt()
                for (i in 1..min(count, N)) { val b = inp.readByte().toInt(); cleared[i] = b and 0x80 != 0; stars[i] = (b and 0x03).toByte(); gemMask[i] = ((b shr 2) and 0x07).toByte() }
            }
        } catch (_: Exception) { }
        progressVersion++
    }

    private fun saveProgress() {
        val out = progressFile.startWrite()
        try {
            val d = DataOutputStream(out.buffered())
            d.writeInt(1); d.writeInt(N)
            for (i in 1..N) d.writeByte((if (cleared[i]) 0x80 else 0) or (stars[i].toInt() and 3) or ((gemMask[i].toInt() and 7) shl 2))
            d.flush()
            progressFile.finishWrite(out)
        } catch (e: Exception) { progressFile.failWrite(out) }
    }

    fun isCleared(n: Int) = n in 1..N && cleared[n]
    fun starsOf(n: Int) = if (n in 1..N) stars[n].toInt() else 0
    fun gemsOf(n: Int) = if (n in 1..N) gemMask[n].toInt() else 0
    fun isUnlocked(n: Int) = n == 1 || (n in 2..N && (cleared[n - 1] || cleared[n] || n in adUnlocked))
    fun clearedCount(): Int { var c = 0; for (i in 1..N) if (cleared[i]) c++; return c }
    fun totalStars(): Int { var c = 0; for (i in 1..N) c += stars[i]; return c }
    /** The level the big PLAY button starts. */
    fun nextLevel(): Int {
        val last = lastLevelPlayed.coerceIn(1, N)
        if (!cleared[last] && isUnlocked(last)) return last
        for (i in 1..N) if (!cleared[i] && isUnlocked(i)) return i
        return N
    }
    fun highestUnlocked(): Int { var h = 1; for (i in 1..N) if (isUnlocked(i)) h = i; return h }
    fun worldsCleared(): Int { var w = 0; for (k in 1..LevelCatalog.WORLDS) if (cleared[k * LevelCatalog.LEVELS_PER_WORLD]) w = k else break; return w }

    fun unlockByAd(n: Int) { adUnlocked = adUnlocked + n; saveMeta(); progressVersion++ }

    // ------------------------------------------------------------------ economy
    fun addCoins(v: Int) { coins = max(0, coins + v); if (v > 0) bump("coins", v.toLong()); saveMeta() }
    fun addGems(v: Int) { gems = max(0, gems + v); saveMeta() }
    fun spend(cur: Currency, price: Int): Boolean {
        if (cur == Currency.COINS) { if (coins < price) return false; coins -= price } else { if (gems < price) return false; gems -= price }
        saveMeta(); return true
    }
    fun owns(key: String) = key in owned
    fun grant(key: String) { owned = owned + key; if (key.startsWith("skin:")) setStat("skins", owned.count { it.startsWith("skin:") }.toLong()); if (key.startsWith("pet:")) setStat("pets", owned.count { it.startsWith("pet:") }.toLong()); saveMeta() }
    fun equipSkin(id: String) { skin = id; saveMeta() }

    /** Victory poses: two free, the rest unlock as you progress (levels cleared). */
    val poses = listOf("cheer" to 0, "wave" to 0, "dance" to 10, "bow" to 25, "flip" to 50, "spin" to 100)
    fun poseUnlocked(id: String): Boolean = (poses.firstOrNull { it.first == id }?.second ?: 0) < nextLevel()
    fun equipPose(id: String) { if (poseUnlocked(id)) { victoryPose = id; prefs.edit().putString("pose", id).apply() } }
    /** Preview image + display name of the equipped character (Rufi skin or animal). */
    fun characterPreview(): Int = Animals.list.firstOrNull { "an_" + it.id == skin }?.preview ?: (Catalog.skins.firstOrNull { it.id == skin } ?: Catalog.skins[0]).preview
    fun characterName(): String = Animals.list.firstOrNull { "an_" + it.id == skin }?.name ?: (Catalog.skins.firstOrNull { it.id == skin } ?: Catalog.skins[0]).name
    fun ownsWeapon(id: String) = id == "pop" || "weapon:$id" in owned || "weapon:${legacyOf(id)}" in owned
    private fun legacyOf(id: String) = when (id) { "scatter" -> "puffer"; "disc" -> "leaf"; "seeker" -> "swarm"; "thunder" -> "kite"; else -> id }
    fun weaponLevel(id: String) = 1 + (upgrades["w_$id"] ?: 0)
    /** A blaster appears in the shop once the player has reached its stage. */
    fun weaponUnlocked(d: WeaponDef) = highestUnlocked() >= d.unlock || ownsWeapon(d.id)
    fun equipWeapon(id: String) { if (ownsWeapon(id)) { weapon = id; saveMeta() } }
    fun weaponsOwned() = Weapons.all.count { ownsWeapon(it.id) }
    fun buyWeapon(d: WeaponDef): Boolean {
        if (ownsWeapon(d.id) || !weaponUnlocked(d) || !spend(d.currency, d.price)) return false
        owned = owned + "weapon:${d.id}"; weapon = d.id; setStat("weapons", weaponsOwned().toLong()); saveMeta()
        com.ngstudio.lanternleap.analytics.Analytics.weaponAction("buy", d.id, 1)
        return true
    }
    /** Cost of the next level: (coins or gems, amount) for Lv2-3, cores for Lv4-5, null at max. */
    fun weaponUpgradeCost(d: WeaponDef): Pair<Boolean, Int>? {
        val lvl = weaponLevel(d.id)
        return when { lvl >= Weapons.MAX_LEVEL -> null; lvl <= 2 -> false to d.upgrade[lvl - 1]; else -> true to Weapons.CORE_COST[lvl - 3] }
    }
    fun upgradeWeapon(d: WeaponDef): Boolean {
        if (!ownsWeapon(d.id)) return false
        val (usesCores, cost) = weaponUpgradeCost(d) ?: return false
        if (usesCores) { if (cores < cost) return false; cores -= cost } else if (!spend(d.currency, cost)) return false
        val newLvl = weaponLevel(d.id) + 1
        upgrades = upgrades + ("w_${d.id}" to weaponLevel(d.id)); saveMeta()
        com.ngstudio.lanternleap.analytics.Analytics.weaponAction("upgrade", d.id, newLvl)
        return true
    }
    fun addCores(n: Int) { cores += n; bump("coresEarned", n.toLong()); saveMeta() }
    fun debugGrantWeapon(id: String) { owned = owned + "weapon:$id"; saveMeta() }
    fun equipPet(id: String) { pet = if (pet == id) "" else id; saveMeta() }
    fun equipTrail(id: String) { trail = if (trail == id) "" else id; saveMeta() }
    fun equipTheme(id: String) { theme = id; saveMeta() }
    fun boosterCount(id: String) = boosters[id] ?: 0
    fun addBooster(id: String, n: Int = 1) { boosters = boosters + (id to boosterCount(id) + n); saveMeta() }
    fun useBooster(id: String): Boolean { val c = boosterCount(id); if (c <= 0) return false; boosters = boosters + (id to c - 1); saveMeta(); return true }
    fun upgradeLevel(id: String) = upgrades[id] ?: 0
    fun setUpgrade(id: String, lvl: Int) { upgrades = upgrades + (id to lvl); saveMeta() }
    fun completeOnboarding() { onboardingDone = true; saveMeta(); com.ngstudio.lanternleap.analytics.Analytics.onboardingCompleted() }

    // ------------------------------------------------------------------ stats, missions, achievements
    fun stat(k: String) = stats[k] ?: 0L
    fun bump(k: String, v: Long) { stats = stats + (k to stat(k) + v); missionProgress(k, v.toInt()) }
    fun setStat(k: String, v: Long) { stats = stats + (k to max(stat(k), v)) }

    fun today(): Long = LocalDate.now().toEpochDay()

    fun refreshMissions() {
        val d = today()
        if (missionDay == d && missions.size == 3) return
        val r = java.util.Random(d * 7919)
        val pool = Catalog.missionPool.toMutableList()
        val pick = (0 until 3).map { pool.removeAt(r.nextInt(pool.size)) }
        missions = pick.map { MissionState(it.id, 0, false) }
        missionDay = d; saveMeta()
    }

    private fun missionProgress(stat: String, v: Int) {
        if (missions.none { it.id == stat && !it.claimed }) return
        missions = missions.map { if (it.id == stat && !it.claimed) MissionState(it.id, it.progress + v, false) else it }
    }

    fun claimMission(id: String): Int {
        val m = missions.firstOrNull { it.id == id } ?: return 0
        val def = Catalog.missionPool.first { it.id == id }
        if (m.claimed || m.progress < def.goal) return 0
        missions = missions.map { if (it.id == id) MissionState(id, it.progress, true) else it }
        coins += def.reward; saveMeta()
        com.ngstudio.lanternleap.analytics.Analytics.missionClaimed(id, def.reward)
        return def.reward
    }

    fun achievementProgress(a: Catalog.AchDef): Long = when (a.stat) {
        "clears" -> clearedCount().toLong(); "stars" -> totalStars().toLong(); "streak" -> dailyStreak.toLong(); "endless" -> endlessBest.toLong()
        "perfect" -> { var c = 0L; for (i in 1..N) if (stars[i] >= 3) c++; c }
        "weapons" -> weaponsOwned().toLong()
        else -> stat(a.stat)
    }
    fun claimAchievement(a: Catalog.AchDef): Boolean {
        if (a.id in achievementsClaimed || achievementProgress(a) < a.goal) return false
        achievementsClaimed = achievementsClaimed + a.id; gems += a.gems; saveMeta()
        com.ngstudio.lanternleap.analytics.Analytics.achievementClaimed(a.id, a.gems)
        return true
    }
    fun claimableAchievements() = Catalog.achievements.count { it.id !in achievementsClaimed && achievementProgress(it) >= it.goal }

    // ------------------------------------------------------------------ daily reward & spin
    fun canClaimDaily() = lastDailyDay != today()
    fun dailyIndex(): Int = if (lastDailyDay == today() - 1) dailyStreak % 7 else 0
    fun claimDaily(): Pair<Int, Int> {
        if (!canClaimDaily()) return -1 to 0
        val idx = dailyIndex()
        dailyStreak = if (lastDailyDay == today() - 1) dailyStreak + 1 else 1
        lastDailyDay = today(); setStat("streak", dailyStreak.toLong())
        val (type, amt) = Catalog.daily[idx]
        when (type) { 0 -> coins += amt; 1 -> gems += amt; else -> addBooster(Catalog.boosters[amt].id) }
        saveMeta()
        com.ngstudio.lanternleap.analytics.Analytics.dailyClaimed(dailyStreak, type, amt)
        return type to amt
    }
    fun canSpin() = lastSpinDay != today()
    fun spinNow(): Int {
        val total = Catalog.spin.sumOf { it.weight }
        var r = java.util.Random().nextInt(total)
        var idx = 0
        for ((i, s) in Catalog.spin.withIndex()) { r -= s.weight; if (r < 0) { idx = i; break } }
        val p = Catalog.spin[idx]
        when (p.type) { 0 -> coins += p.amount; 1 -> gems += p.amount; else -> addBooster(if (p.amount == 0) "shield" else "magnet") }
        lastSpinDay = today(); saveMeta()
        com.ngstudio.lanternleap.analytics.Analytics.luckySpin(p.type, p.amount)
        return idx
    }
    fun dailyChallengeAvailable() = dailyChallengeDay != today()

    // ------------------------------------------------------------------ run config & results
    fun runConfig(level: Int, mode: Int = 0, useBoosters: Set<String> = emptySet(), endlessStage: Int = 0, carryScore: Int = 0, carryHearts: Int = -1, helping: Boolean = false, trySkin: String? = null): RunConfig {
        val skin = trySkin ?: this.skin
        val animal = Animals.list.firstOrNull { "an_" + it.id == skin }
        val s = Catalog.skins.firstOrNull { it.id == skin } ?: Catalog.skins[0]
        val p = Catalog.pets.firstOrNull { it.id == pet }
        val t = Catalog.trails.firstOrNull { it.id == trail }
        return RunConfig(
            level = level, mode = mode, fur = animal?.let { "an_" + it.id } ?: s.fur, hat = if (animal != null) null else s.hat, bodyAcc = if (animal != null) null else s.body,
            scarfColor = if (goldScarf && owns("scarf:gold")) 0xF6C431 else if (animal != null) 0x22B5A8 else s.scarf, patch = animal == null && s.patch, eyeGlow = animal == null && s.eyeGlow,
            trail = t?.kind ?: (if (Festivals.active() != null) 6 else 0), pet = p?.kind ?: 0,
            maxHearts = if (mode == com.ngstudio.lanternleap.game.Mode.HARDCORE) 1 else 3 + upgradeLevel("hearts"), magnetRange = when (upgradeLevel("magnet")) { 1 -> 1.1f; 2 -> 1.7f; 3 -> 2.3f; else -> 0f },
            cometDuration = 8f + upgradeLevel("comet") * 1.5f, startBig = "shield" in useBoosters || helping,
            boosterMagnet = "magnet" in useBoosters, boosterHeart = "heart" in useBoosters, boosterDouble = "double" in useBoosters,
            weapon = Weapons.byId(weapon).kind, weaponLevel = weaponLevel(weapon),
            assist = assist, reduceMotion = reduceMotion || systemAnimationsOff(), endlessStage = endlessStage, carryScore = carryScore, carryHearts = carryHearts,
        )
    }

    class Reward(val coins: Int, val gems: Int, val firstClear: Boolean, val newGems: Int, val newStars: Int, val newTheme: String? = null, val newAnimal: String? = null, val cores: Int = 0)

    /** Boss first-clears reveal a secret (legendary) animal friend while any remain undiscovered. */
    private fun rollSecretAnimal(level: Int): String? {
        if (!com.ngstudio.lanternleap.level.LevelInfo(level).isBoss) return null
        val missing = Animals.list.filter { it.secret && !owns("skin:an_" + it.id) }
        if (missing.isEmpty()) return null
        val pick = missing[java.util.Random(System.nanoTime() xor level.toLong()).nextInt(missing.size)]
        owned = owned + ("skin:an_" + pick.id)
        return pick.id
    }

    fun ownsTheme(id: String) = id == "meadow" || "theme:$id" in owned
    fun themesOwned() = com.ngstudio.lanternleap.ui.theme.ThemeBook.specs.count { ownsTheme(it.id) }

    /** Themes are found, not bought: first clears roll a drop (guaranteed on every 10th level and bosses). */
    private fun rollThemeDrop(level: Int): String? {
        val missing = com.ngstudio.lanternleap.ui.theme.ThemeBook.specs.filter { !ownsTheme(it.id) }
        if (missing.isEmpty()) return null
        val info = com.ngstudio.lanternleap.level.LevelInfo(level)
        val rnd = java.util.Random(System.nanoTime() xor (level * 7919L))
        val guaranteed = info.isGate || info.isBoss || themesOwned() <= 1
        if (!guaranteed && rnd.nextFloat() > 0.14f) return null
        val pick = missing[rnd.nextInt(missing.size)].id
        owned = owned + "theme:$pick"
        bump("themes", 1)
        return pick
    }

    /** Apply a finished campaign run. Returns what was awarded. */
    fun applyResult(r: RunResult, extra: RunExtras): Reward {
        val n = r.level
        bump("stomps", extra.stomps.toLong()); bump("twirls", extra.twirls.toLong()); bump("crates", extra.crates.toLong()); bump("checkpoints", extra.checkpoints.toLong())
        if (extra.zaps > 0) bump("zaps", extra.zaps.toLong())
        bump("deaths", r.deaths.toLong()); bump("playSec", r.timeUsed.toLong())
        if (!r.completed || n !in 1..N) { addCoins(r.coins); return Reward(r.coins, 0, false, 0, 0) }
        val first = !cleared[n]
        val oldMask = gemMask[n].toInt(); val newMask = oldMask or r.gemsMask
        val newGems = Integer.bitCount(newMask) - Integer.bitCount(oldMask)
        val newStars = max(0, r.stars - stars[n])
        cleared[n] = true; stars[n] = max(stars[n].toInt(), r.stars).toByte(); gemMask[n] = newMask.toByte()
        saveProgress(); progressVersion++
        val bonus = 20 + 10 * r.stars + if (first) 30 else 0
        val coinsWon = r.coins + bonus
        var gemsWon = newGems
        val info = com.ngstudio.lanternleap.level.LevelInfo(n)
        if (first && info.isBoss) { gemsWon += 5; bump("bosses", 1) }
        // big stages power up the blasters: boss = 2 Power Cores, every 10th stage = 1 (first clear only)
        val coresWon = if (!first) 0 else if (info.isBoss) 2 else if (info.isGate) 1 else 0
        if (coresWon > 0) { cores += coresWon; bump("coresEarned", coresWon.toLong()) }
        if (first) bump("clears", 1)
        bump("stars", newStars.toLong()); bump("gems", newGems.toLong())
        coins += coinsWon; gems += gemsWon; bump("coins", coinsWon.toLong())
        lastLevelPlayed = if (n < N) n + 1 else n
        val animal = if (first) rollSecretAnimal(n) else null
        val drop = if (first && animal == null) rollThemeDrop(n) else null
        saveMeta()
        return Reward(coinsWon, gemsWon, first, newGems, newStars, drop, animal, coresWon)
    }

    fun applyEndless(score: Int, coinsGot: Int, extra: RunExtras) {
        if (score > endlessBest) endlessBest = score
        bump("endless", 0); bump("stomps", extra.stomps.toLong()); bump("twirls", extra.twirls.toLong()); if (extra.zaps > 0) bump("zaps", extra.zaps.toLong())
        missionProgress("endless", 1)
        addCoins(coinsGot)
    }

    fun applyDaily(completed: Boolean, coinsGot: Int, extra: RunExtras): Int {
        addCoins(coinsGot); bump("stomps", extra.stomps.toLong()); if (extra.zaps > 0) bump("zaps", extra.zaps.toLong())
        if (completed && dailyChallengeAvailable()) { dailyChallengeDay = today(); gems += 3; coins += 300; bump("dailies", 1); saveMeta(); return 3 }
        return 0
    }

    // ---- Hardcore realm challenge (F10): the world's level 40 with 1 heart and no checkpoints
    var goldScarf by mutableStateOf(true)
    fun hardcoreLevel(world: Int) = world * com.ngstudio.lanternleap.level.LevelCatalog.LEVELS_PER_WORLD + 40
    fun hardcoreOpen(world: Int) = isCleared(hardcoreLevel(world))
    fun hardcoreDone(world: Int) = owns("hardcore:$world")
    /** Returns gems awarded; the first ever clear also grants the Golden Scarf. */
    fun applyHardcore(world: Int, completed: Boolean, coinsGot: Int): Reward {
        addCoins(coinsGot)
        if (!completed || hardcoreDone(world)) return Reward(coinsGot, 0, false, 0, 0)
        owned = owned + "hardcore:$world" + "scarf:gold"
        gems += 15; cores += 2; bump("hardcore", 1); bump("coresEarned", 2); saveMeta()
        return Reward(coinsGot, 15, true, 0, 0, cores = 2)
    }

    fun resetProgress() {
        java.util.Arrays.fill(cleared, false); java.util.Arrays.fill(stars, 0); java.util.Arrays.fill(gemMask, 0)
        saveProgress(); adUnlocked = emptySet(); lastLevelPlayed = 1; stats = emptyMap(); achievementsClaimed = emptySet()
        saveMeta(); progressVersion++
    }

    /** Debug only. */
    fun debugUnlockAll() { for (i in 1..N) if (!cleared[i]) { adUnlocked = adUnlocked + i; if (adUnlocked.size > 2000) break }; saveMeta(); progressVersion++ }
    fun debugClearTo(n: Int) { for (i in 1..min(n, N)) { cleared[i] = true; if (stars[i] < 1) stars[i] = 1 }; saveProgress(); lastLevelPlayed = min(n + 1, N); saveMeta(); progressVersion++ }
}

class RunExtras(val stomps: Int, val twirls: Int, val crates: Int, val checkpoints: Int, val zaps: Int = 0)
