package com.ngstudio.lanternleap.godot

import com.ngstudio.lanternleap.game.GameWorld
import com.ngstudio.lanternleap.game.RunConfig
import com.ngstudio.lanternleap.level.E
import com.ngstudio.lanternleap.level.Mod
import com.ngstudio.lanternleap.render.Palette

/** Everything static about a level, packed as one Godot Dictionary (decoded by godot/scripts/world.gd). */
object LevelBlob {
    /** The character look shared by levels and the showroom (decoded by godot/scripts/char_spec.gd). */
    fun look(cfg: RunConfig): DictBuilder = DictBuilder().str("fur", cfg.fur).str("hat", cfg.hat ?: "").str("body", cfg.bodyAcc ?: "")
        .color("scarf", 0xFF000000.toInt() or cfg.scarfColor).bool("patch", cfg.patch).bool("eye_glow", cfg.eyeGlow)
        .int("trail", cfg.trail).int("pet", cfg.pet).bool("ghost", cfg.ghost != null).str("emote", GameSession.victoryPose)

    fun build(w: GameWorld): ByteArray {
        val lv = w.level
        val info = lv.info
        val pal = Palette.of(info.realm, info.variant)
        val style = TerrainStyle.of(info.realm)
        val mesher = TerrainMesher(lv, style)
        val chunks = mesher.buildChunks()
        val cfg = w.cfg

        val coins = ByteArray(w.coins.size) { if (w.coins[it]) 1 else 0 }
        val deep = ByteArray(lv.w) { mesher.deepTop[it].toByte() }
        val decor = FloatArray(lv.decor.size * 5).also { a -> lv.decor.forEachIndexed { i, d -> a[i * 5] = d.type.toFloat(); a[i * 5 + 1] = d.x; a[i * 5 + 2] = d.y; a[i * 5 + 3] = d.a; a[i * 5 + 4] = d.b } }
        val bossKind = lv.spawns.firstOrNull { it.type == E.BOSS }?.a?.toInt() ?: -1

        val vw = VarWriter(1 shl 20)
        val d = DictBuilder()
            .int("v", GameSession.PROTOCOL)
            .int("num", lv.number).int("w", lv.w).int("h", lv.h)
            .int("realm", info.realm.ordinal).int("variant", info.variant.ordinal).int("mods", lv.modifiers)
            .bool("boss_level", info.isBoss).int("boss", bossKind)
            .bool("night", pal.night).bool("stars", pal.stars)
            .bool("dark", lv.modifiers and Mod.DARK != 0)
            .bytes("tiles", w.tiles).bytes("liquid", lv.liquid).bytes("coins", coins).bytes("deep", deep)
            .floats("decor", decor)
            .floats("start", floatArrayOf(lv.startX, lv.startY)).floats("goal", floatArrayOf(lv.goalX, lv.goalY))
            .floats("bonus", floatArrayOf(lv.bonusX0.toFloat(), lv.bonusX1.toFloat(), lv.mainEndX.toFloat(), lv.bonusDesign.toFloat()))
            .float("view_h", GameSession.VIEW_H)
            .int("quality", com.ngstudio.lanternleap.data.Save.graphics.coerceIn(0, 1))
            .str("festival", com.ngstudio.lanternleap.data.Festivals.active()?.id ?: "")
            .put("pal") { it.dict(9)
                it.key("sky_top"); it.color(0xFF000000.toInt() or pal.skyTop); it.key("sky_bottom"); it.color(0xFF000000.toInt() or pal.skyBottom)
                it.key("far"); it.color(0xFF000000.toInt() or pal.far); it.key("mid"); it.color(0xFF000000.toInt() or pal.mid)
                it.key("near"); it.color(0xFF000000.toInt() or pal.near); it.key("haze"); it.color(0xFF000000.toInt() or pal.haze)
                it.key("sun"); it.color(0xFF000000.toInt() or pal.sun); it.key("tint"); it.color(0xFF000000.toInt() or pal.worldTint)
                it.key("water"); it.color(0xFF000000.toInt() or pal.water) }
            .dict("look", look(cfg))
            .put("terrain") { wr ->
                wr.array(chunks.size)
                for (c in chunks) {
                    wr.dict(5)
                    wr.key("x0"); wr.int(c.x0)
                    wr.key("v"); wr.vec3s(c.pos, c.vcount)
                    wr.key("n"); wr.vec3s(c.nrm, c.vcount)
                    wr.key("c"); wr.colors(c.col, c.vcount)
                    wr.key("i"); wr.ints(c.idx, c.icount)
                }
            }
        d.writeTo(vw)
        return vw.toByteArray()
    }
}
