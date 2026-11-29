package com.ngstudio.lanternleap.data

import java.util.Calendar

/**
 * Offline festival calendar (F9). Fixed windows per year (moon-calendar festivals are listed for 2026-2030),
 * so nothing needs the internet. A clock-rollback guard stops gifts being re-claimed by changing the date.
 */
object Festivals {
    class Fest(val id: String, val name: String, val blurb: String, val trailColors: IntArray)

    val LIGHTS = Fest("lights", "Festival of Lights", "Glowing lamps light every realm!", intArrayOf(0xFFFFB42E.toInt(), 0xFFFF5A3A.toInt(), 0xFFFFE45A.toInt()))
    val COLOURS = Fest("colours", "Colour Festival", "Bright colour bursts everywhere!", intArrayOf(0xFFFF5A8A.toInt(), 0xFF5AD8FF.toInt(), 0xFF8AE05A.toInt(), 0xFFFFE45A.toInt()))
    val EID = Fest("eid", "Eid Festival", "Crescent lanterns glow along the path!", intArrayOf(0xFF5ADFA8.toInt(), 0xFFFFE08A.toInt()))
    val LUNAR = Fest("lunar", "Lunar New Year", "Red lanterns and good luck!", intArrayOf(0xFFE5484D.toInt(), 0xFFFFD24A.toInt()))
    val SPOOKY = Fest("spooky", "Spooky Season", "Gourd lanterns grin in the dark!", intArrayOf(0xFFFF8A2E.toInt(), 0xFF9A6AFF.toInt()))
    val WINTER = Fest("winter", "Winter Festival", "Gifts and twinkly lights in every realm!", intArrayOf(0xFFE5484D.toInt(), 0xFF5BD14A.toInt(), 0xFFFFE45A.toInt(), 0xFFFFFFFF.toInt()))

    // (fest, year, month 1-12, day) centre dates for moon-calendar festivals
    private val MOVING = listOf(
        Triple(LIGHTS, 2026, 11 to 8), Triple(LIGHTS, 2027, 10 to 29), Triple(LIGHTS, 2028, 10 to 17), Triple(LIGHTS, 2029, 11 to 5), Triple(LIGHTS, 2030, 10 to 26),
        Triple(COLOURS, 2027, 3 to 22), Triple(COLOURS, 2028, 3 to 11), Triple(COLOURS, 2029, 3 to 1), Triple(COLOURS, 2030, 3 to 20),
        Triple(EID, 2027, 3 to 10), Triple(EID, 2028, 2 to 27), Triple(EID, 2029, 2 to 15), Triple(EID, 2030, 2 to 5),
        Triple(LUNAR, 2027, 2 to 6), Triple(LUNAR, 2028, 1 to 26), Triple(LUNAR, 2029, 2 to 13), Triple(LUNAR, 2030, 2 to 3),
    )

    private fun dayOf(y: Int, m: Int, d: Int): Long { val c = Calendar.getInstance(); c.clear(); c.set(y, m - 1, d); return c.timeInMillis / 86_400_000L }

    /** The festival running today, if any (debug builds can force one with Save.debugFestival). */
    fun active(nowMs: Long = System.currentTimeMillis()): Fest? {
        Save.debugFestival?.let { id -> return listOf(LIGHTS, COLOURS, EID, LUNAR, SPOOKY, WINTER).firstOrNull { it.id == id } }
        val c = Calendar.getInstance().apply { timeInMillis = nowMs }
        val y = c.get(Calendar.YEAR); val day = nowMs / 86_400_000L
        for ((f, yy, md) in MOVING) if (yy == y || yy == y + 1 || yy == y - 1) {
            val centre = dayOf(yy, md.first, md.second)
            if (day in (centre - 3)..(centre + 5)) return f
        }
        if (day in dayOf(y, 10, 24)..dayOf(y, 11, 2)) return SPOOKY
        if (day >= dayOf(y, 12, 18) || day <= dayOf(y, 1, 3)) return WINTER
        return null
    }

    /** One gift per festival per year; refused if the clock was turned back. */
    fun giftKey(f: Fest): String = "fest:${f.id}:${Calendar.getInstance().get(Calendar.YEAR)}"
    fun canClaim(f: Fest): Boolean = !Save.owns(giftKey(f)) && !Save.clockRolledBack()
    fun claim(f: Fest): Boolean { if (!canClaim(f)) return false; Save.grant(giftKey(f)); Save.addGems(5); Save.addCoins(300); return true }
}
