package com.ngstudio.lanternleap.render

import com.ngstudio.lanternleap.core.MathX
import com.ngstudio.lanternleap.game.Enemy
import com.ngstudio.lanternleap.game.GameWorld
import com.ngstudio.lanternleap.game.Particles
import com.ngstudio.lanternleap.game.Pet
import com.ngstudio.lanternleap.game.Player
import com.ngstudio.lanternleap.game.Projectile
import com.ngstudio.lanternleap.level.Decor
import com.ngstudio.lanternleap.level.E
import com.ngstudio.lanternleap.level.Item
import com.ngstudio.lanternleap.level.Liquid
import com.ngstudio.lanternleap.level.Mod
import com.ngstudio.lanternleap.level.Realm
import com.ngstudio.lanternleap.level.T
import com.ngstudio.lanternleap.level.Variant
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** Colours for one realm + remix variant. */
class Palette(
    val skyTop: Int, val skyBottom: Int, val far: Int, val mid: Int, val near: Int, val haze: Int,
    val sun: Int, val night: Boolean, val worldTint: Int, val water: Int, val stars: Boolean,
) {
    companion object {
        private val BASE = mapOf(
            Realm.MEADOW to intArrayOf(0x5FB8F5, 0xD6F1FF, 0xA9D4EC, 0x7CC26A, 0x4E9E48, 0xFFF4C8),
            Realm.FOREST to intArrayOf(0x6FC6B0, 0xE6F6D6, 0x9BCAB0, 0x4C9A62, 0x2E6E46, 0xFFF0C0),
            Realm.CAVES to intArrayOf(0x1E1640, 0x4E3A86, 0x3A2E6A, 0x2E2456, 0x231B44, 0x9CF5FF),
            Realm.DESERT to intArrayOf(0xF29A4E, 0xFFE4AA, 0xF0C08A, 0xE2A266, 0xC9844A, 0xFFF6D0),
            Realm.FROST to intArrayOf(0x8CC8FF, 0xEEF8FF, 0xC6E0F6, 0xA2C8EA, 0x7EA8D4, 0xFFFFFF),
            Realm.LAGOON to intArrayOf(0x26B2CC, 0xC0F4EE, 0x8CDCD6, 0x46B28E, 0x2E8A6E, 0xFFF6C8),
            Realm.CANDY to intArrayOf(0xF2A8CF, 0xFFF0F8, 0xF8CCE4, 0xEAA8CC, 0xD888B8, 0xFFFFFF),
            Realm.VOLCANO to intArrayOf(0x3A0E14, 0xD44A24, 0x7A2A26, 0x4A1E22, 0x2E1418, 0xFFB050),
            Realm.GROVE to intArrayOf(0x10163A, 0x343A78, 0x2A3062, 0x1E3048, 0x15243A, 0xE8F0FF),
            Realm.CLOCKWORK to intArrayOf(0x3A60A0, 0xB8D0F2, 0x8EA6CC, 0x6A80A6, 0x4E6086, 0xFFF0C0),
        )
        fun of(realm: Realm, variant: Variant): Palette {
            val c = BASE[realm]!!
            var top = c[0]; var bot = c[1]; var far = c[2]; var mid = c[3]; var near = c[4]; val sun = c[5]
            var night = realm == Realm.GROVE || realm == Realm.CAVES
            var tint = 0xFFFFFF; var stars = realm == Realm.GROVE
            fun shift(target: Int, k: Float) { top = Col.lerpHex(top, target, k); bot = Col.lerpHex(bot, target, k); far = Col.lerpHex(far, target, k * 0.8f); mid = Col.lerpHex(mid, target, k * 0.6f); near = Col.lerpHex(near, target, k * 0.5f) }
            when (variant) {
                Variant.DAY -> {}
                Variant.SUNSET -> { top = Col.lerpHex(top, 0x6A3A8A, 0.6f); bot = Col.lerpHex(bot, 0xFFA060, 0.7f); far = Col.lerpHex(far, 0xD88A8A, 0.5f); mid = Col.lerpHex(mid, 0x8A5A6A, 0.3f); tint = 0xFFE8D8 }
                Variant.NIGHT -> { shift(0x101838, 0.65f); night = true; stars = true; tint = 0xB8C4F0 }
                Variant.STORM -> { shift(0x4A5060, 0.55f); tint = 0xC8CCD8 }
                Variant.AUTUMN -> { mid = Col.lerpHex(mid, 0xD07A3A, 0.55f); near = Col.lerpHex(near, 0xA0502A, 0.5f); bot = Col.lerpHex(bot, 0xFFE0B0, 0.4f); tint = 0xFFF0E0 }
                Variant.WINTER -> { shift(0xE8F2FF, 0.4f); tint = 0xF0F6FF }
                Variant.ANCIENT -> { shift(0xC8A878, 0.4f); tint = 0xFFF0D8 }
                Variant.HARVEST -> { top = Col.lerpHex(top, 0xF2A65A, 0.45f); bot = Col.lerpHex(bot, 0xFFE6B4, 0.6f); far = Col.lerpHex(far, 0xE8C890, 0.4f); mid = Col.lerpHex(mid, 0xC8A050, 0.35f); near = Col.lerpHex(near, 0xA07A3A, 0.3f); tint = 0xFFF2DC }
                Variant.ECLIPSE -> { shift(0x200810, 0.7f); night = true; tint = 0xC8A8B8 }
                Variant.CRYSTAL -> { shift(0x9AF0FF, 0.3f); tint = 0xE8FAFF }
            }
            val water = if (realm == Realm.LAGOON) 0x2EC4D8 else 0x3D9EE0
            return Palette(top, bot, far, mid, near, Col.lerpHex(far, bot, 0.5f), sun, night, tint, water, stars)
        }
    }
}

class WorldRenderer(private val main: Atlas, private val realmAtlas: Atlas, val world: GameWorld, private val animals: Atlas? = null, bgTex: Texture? = null) {
    private val level = world.level
    private val realmKey = level.info.realm.name.lowercase()
    val pal = Palette.of(level.info.realm, level.info.variant)
    private val tint = Col.rgb(pal.worldTint)
    private val look = RufiLook.from(world.cfg)
    private val bufX = FloatArray(200); private val bufT = FloatArray(200); private val bufB = FloatArray(200)
    private val seed = level.number * 31

    private fun R(name: String) = realmAtlas["${realmKey}_$name"]
    private fun M(name: String) = main[name]

    private val terrainR = arrayOfNulls<Region>(16).also { for (m in 0 until 16) it[m] = realmAtlas["${realmKey}_t$m"] }
    private val lipR = arrayOf(R("lip_mid"), R("lip_left"), R("lip_right"), R("lip_single"))
    private val oneR = arrayOf(R("one_l"), R("one_m"), R("one_r"))
    private val coinR = M("coin"); private val coinEdge = M("coin_edge")

    // painted parallax panorama (far layer) tinted towards the remix variant's colours
    private val panoR = bgTex?.let { Region(it, 0, 0, it.width, it.height, 0f, 0f) }
    private val panoTint: Float
    private val panoHaze: Float
    init {
        val base = Palette.of(level.info.realm, Variant.DAY)
        fun ch(sh: Int): Float {
            val a = ((pal.far shr sh) and 255) + ((pal.mid shr sh) and 255)
            val b = ((base.far shr sh) and 255) + ((base.mid shr sh) and 255)
            return (a / max(1f, b.toFloat())).coerceIn(0f, 1f)
        }
        val k = when (level.info.variant) { Variant.WINTER -> 0.34f; Variant.CRYSTAL -> 0.24f; Variant.SUNSET, Variant.HARVEST, Variant.AUTUMN -> 0.14f; Variant.STORM -> 0.18f; else -> 0f }
        val tw = Col.lerpHex(0xFFFFFF, pal.worldTint, 0.5f)
        panoTint = Col.pack(ch(16) * ((tw shr 16) and 255) / 255f, ch(8) * ((tw shr 8) and 255) / 255f, ch(0) * (tw and 255) / 255f, 1f)
        panoHaze = k
    }

    // ---------------------------------------------------------------- frame
    fun render(b: Batch, alpha: Float, screenW: Int, screenH: Int, time: Float) {
        val camX = MathX.lerp(world.prevCamX, world.camX, alpha) + world.shakeX
        val camY = MathX.lerp(world.prevCamY, world.camY, alpha) + world.shakeY
        val z = MathX.lerp(world.prevZoom, world.zoom, alpha)
        val vw = world.viewW * z; val vh = world.viewH * z
        val l = camX - vw / 2; val r = camX + vw / 2; val bot = camY - vh / 2; val top = camY + vh / 2
        b.whiteRegion = M("fx_white")

        // ---------- background (screen-ish space using world ortho)
        b.ortho(l, r, bot, top)
        b.gradient(l, bot, r, top, Col.rgb(pal.skyBottom), Col.rgb(pal.skyTop))
        if (pal.stars) drawStars(b, l, bot, vw, vh, time)
        drawSun(b, l, bot, vw, vh, time)
        if (panoR != null) {
            drawClouds(b, camX, camY, vw, vh, time)
            drawPanorama(b, panoR, camX, l, r, bot, vh)
        } else {
            drawHills(b, camX, camY, vw, vh, 0.12f, 5.2f, 2.6f, pal.far, Col.lerpHex(pal.far, pal.skyBottom, 0.35f), 1)
            drawBgFeatures(b, camX, camY, vw, vh)
            drawClouds(b, camX, camY, vw, vh, time)
            drawHills(b, camX, camY, vw, vh, 0.3f, 3.2f, 1.8f, pal.mid, Col.lerpHex(pal.mid, pal.far, 0.4f), 2)
        }
        drawHills(b, camX, camY, vw, vh, 0.5f, 1.4f, 1.3f, pal.near, Col.lerpHex(pal.near, pal.mid, 0.4f), 3)

        // ---------- world
        val x0 = max(0, floor(l).toInt() - 2); val x1 = min(world.w - 1, floor(r).toInt() + 2)
        val y0 = max(0, floor(bot).toInt() - 2); val y1 = min(world.h - 1, floor(top).toInt() + 2)
        drawDecor(b, l, r, false, time)
        drawRealmTiles(b, x0, x1, y0, y1)
        drawMovers(b, alpha)
        drawBoss(b, alpha, time)
        drawMainTiles(b, x0, x1, y0, y1, time)
        drawLevelObjects(b, alpha, time)
        drawCoins(b, x0, x1, y0, y1, time)
        drawParticles(b, front = false)
        drawEnemies(b, alpha, time)
        drawPickups(b, alpha, time)
        drawPlayer(b, alpha, time)
        drawProjectiles(b, alpha, time)
        drawParticles(b, front = true)
        drawLiquids(b, x0, x1, y0, y1, time)
        drawDecor(b, l, r, true, time)
        drawSignBubble(b, time)
        drawDarkness(b, alpha, l, r, bot, top)
        // vignette
        M("fx_vignette")?.let { b.rect(it, l - vw * 0.1f, bot - vh * 0.1f, r + vw * 0.1f, top + vh * 0.1f, Col.pack(0f, 0f, 0.05f, if (pal.night) 0.55f else 0.32f)) }
        // hurt flash
        if (world.player.hurtTimer > 0.25f) b.solid(l, bot, r, top, Col.pack(1f, 0.2f, 0.2f, (world.player.hurtTimer - 0.25f) * 1.2f))
    }

    // ---------------------------------------------------------------- background pieces
    private fun drawStars(b: Batch, l: Float, bot: Float, vw: Float, vh: Float, time: Float) {
        val s = M("fx_glow") ?: return
        for (i in 0 until 60) {
            val fx = MathX.hash01(i, 1, seed); val fy = MathX.hash01(i, 2, seed)
            val tw = 0.5f + 0.5f * sin(time * (1f + fx * 2f) + i)
            b.draw(s, l + fx * vw, bot + vh * (0.35f + fy * 0.65f), 0.05f + fy * 0.05f, 0.05f + fy * 0.05f, 0f, Col.add(1f, 1f, 1f, 0.6f * tw))
        }
    }

    private fun drawSun(b: Batch, l: Float, bot: Float, vw: Float, vh: Float, time: Float) {
        val g = M("fx_glow") ?: return
        val sx = l + vw * 0.78f; val sy = bot + vh * 0.78f
        val c = pal.sun
        val cr = ((c shr 16) and 255) / 255f; val cg = ((c shr 8) and 255) / 255f; val cb = (c and 255) / 255f
        b.draw(g, sx, sy, 4.2f, 4.2f, 0f, Col.add(cr, cg, cb, if (pal.night) 0.12f else 0.22f))
        b.draw(g, sx, sy, 1.3f, 1.3f, 0f, Col.add(cr, cg, cb, 0.45f))
        M("fx_circle")?.let { b.draw(it, sx, sy, 0.7f, 0.7f, 0f, Col.rgb(Col.lerpHex(c, 0xFFFFFF, 0.6f), if (pal.night) 0.95f else 0.9f)) }
        if (!pal.night) M("fx_ray")?.let { ray -> for (i in 0 until 4) { val a = 2.3f + i * 0.28f + sin(time * 0.2f + i) * 0.05f; b.draw(ray, sx, sy, 1.4f, 3.2f, a, Col.add(cr, cg, cb, 0.12f)) } }
    }

    private fun drawHills(b: Batch, camX: Float, camY: Float, vw: Float, vh: Float, factor: Float, base: Float, amp: Float, color: Int, topColor: Int, layer: Int) {
        val ox = camX * factor
        val oy = (camY - vh / 2) * (1f - factor * 0.6f)
        val l = camX - vw / 2 - 1f
        val n = min(bufX.size, (vw / 0.5f).toInt() + 4)
        val bottomY = camY - vh / 2 - 1f
        for (i in 0 until n) {
            val wx = l + i * 0.5f
            val hx = (wx - camX) + ox
            val hgt = MathX.noise1(hx * 0.11f, seed + layer * 17) * amp + MathX.noise1(hx * 0.37f, seed + layer * 29) * amp * 0.35f
            bufX[i] = wx; bufT[i] = oy + base + hgt + (camY - vh / 2) * factor * 0.6f; bufB[i] = bottomY
        }
        b.strip(bufX, bufT, bufB, n, Col.rgb(topColor), Col.rgb(color))
        // soft rim light on the crest
        for (i in 0 until n) { bufB[i] = bufT[i] - 0.12f }
        b.strip(bufX, bufT, bufB, n, Col.rgb(Col.lerpHex(topColor, 0xFFFFFF, if (pal.night) 0.1f else 0.3f)), Col.rgb(topColor))
    }

    /** Seamless painted panorama: slow horizontal parallax, gentle vertical parallax, never leaves a gap below. */
    private fun drawPanorama(b: Batch, reg: Region, camX: Float, l: Float, r: Float, bot: Float, vh: Float) {
        val ph = vh * 0.85f; val pw = ph * reg.w / reg.h
        val factor = 0.16f
        val origin = camX - camX * factor
        val yb = bot - 0.35f - (max(0f, bot) * 0.05f).coerceAtMost(2f)
        var k = floor((l - origin) / pw).toInt()
        while (origin + k * pw < r) {
            val x0 = origin + k * pw
            b.rect(reg, x0 - 0.01f, yb, x0 + pw + 0.01f, yb + ph, panoTint)
            k++
        }
        if (panoHaze > 0f) b.gradient(l, yb, r, yb + ph * 0.75f, Col.rgb(pal.skyBottom, panoHaze), Col.rgb(pal.skyBottom, 0f))
    }

    private fun drawBgFeatures(b: Batch, camX: Float, camY: Float, vw: Float, vh: Float) {
        val f0 = R("bgf0") ?: return; val f1 = R("bgf1")
        val factor = 0.2f
        val span = 34f
        val start = floor((camX * factor - vw) / span).toInt()
        val col = Col.rgb(Col.lerpHex(pal.far, pal.mid, 0.25f), 0.85f)
        for (i in start..start + 3) {
            val px = camX - (camX * factor) + i * span + MathX.hash01(i, 5, seed) * 12f
            val sc = 1.7f + MathX.hash01(i, 6, seed) * 1.0f
            val reg = if (MathX.hash01(i, 7, seed) > 0.5f) f0 else (f1 ?: f0)
            b.draw(reg, px, camY - vh / 2 + 1.5f + (camY - vh / 2) * 0.1f, sc, sc, 0f, col)
        }
    }

    private fun drawClouds(b: Batch, camX: Float, camY: Float, vw: Float, vh: Float, time: Float) {
        val c0 = R("cloud0") ?: return
        val clouds = arrayOf(c0, R("cloud1") ?: c0, R("cloud2") ?: c0)
        val factor = 0.08f; val span = 14f
        val drift = time * 0.25f
        val start = floor((camX * factor + drift - vw) / span).toInt()
        val a = if (pal.night) 0.35f else 0.92f
        val tintC = Col.rgb(Col.lerpHex(0xFFFFFF, pal.skyTop, if (pal.night) 0.6f else 0.08f), a)
        for (i in start..start + (vw / span).toInt() + 3) {
            val px = camX - (camX * factor + drift) + i * span + MathX.hash01(i, 11, seed) * 6f
            val py = camY + vh * (0.12f + MathX.hash01(i, 12, seed) * 0.32f) - (camY - vh / 2) * 0.05f
            val sc = 0.9f + MathX.hash01(i, 13, seed) * 0.8f
            b.draw(clouds[i.mod(3)], px, py, sc, sc, 0f, tintC)
        }
    }

    // ---------------------------------------------------------------- tiles
    private fun closed(tx: Int, ty: Int): Boolean { val t = world.tileAt(tx, ty); return T.solid(t) && !T.hazard(t) }
    private fun groundish(tx: Int, ty: Int): Boolean = world.tileAt(tx, ty) == T.GROUND || (tx < 0 || tx >= world.w)

    private fun drawRealmTiles(b: Batch, x0: Int, x1: Int, y0: Int, y1: Int) {
        val wt = world.w
        for (y in y0..y1) for (x in x0..x1) {
            val t = world.tiles[x + y * wt].toInt()
            when (t) {
                T.GROUND -> {
                    val m = (if (closed(x, y + 1)) 0 else 1) or (if (closed(x + 1, y)) 0 else 2) or (if (closed(x, y - 1) || y == 0) 0 else 4) or (if (closed(x - 1, y)) 0 else 8)
                    terrainR[m]?.let { b.rect(it, x - 0.004f, y - 0.004f, x + 1.004f, y + 1.004f, tint) }
                }
                T.STONE -> R("stone")?.let { b.rect(it, x.toFloat(), y.toFloat(), x + 1f, y + 1f, tint) }
                T.BRICK -> R("brick")?.let { val o = bumpOff(x, y); b.rect(it, x.toFloat(), y + o, x + 1f, y + 1f + o, tint) }
                T.CRUMBLE -> R("crumble")?.let { val sh = crumbleShake(x, y); b.rect(it, x + sh, y.toFloat(), x + 1f + sh, y + 1f, tint) }
                T.ONEWAY -> {
                    val lft = world.tileAt(x - 1, y) == T.ONEWAY; val rgt = world.tileAt(x + 1, y) == T.ONEWAY
                    val reg = if (!lft) oneR[0] else if (!rgt) oneR[2] else oneR[1]
                    reg?.let { b.draw(it, x.toFloat(), y + 1f, 1f, 1f, 0f, tint) }
                }
            }
        }
        // lips on top-open ground
        for (y in y0..y1) for (x in x0..x1) {
            if (world.tiles[x + y * wt].toInt() != T.GROUND || closed(x, y + 1)) continue
            val lo = !closed(x - 1, y) || (closed(x - 1, y + 1)); val ro = !closed(x + 1, y) || (closed(x + 1, y + 1))
            val leftEnd = !closed(x - 1, y); val rightEnd = !closed(x + 1, y)
            val v = if (leftEnd && rightEnd) 3 else if (leftEnd) 1 else if (rightEnd) 2 else 0
            if (lo || ro || true) lipR[v]?.let { b.draw(it, x.toFloat(), y + 1f, 1f, 1f, 0f, tint) }
        }
    }

    private fun bumpOff(x: Int, y: Int): Float { val t = world.bump[x + y * world.w] ?: return 0f; return sin((0.18f - t) / 0.18f * Math.PI.toFloat()) * 0.22f }
    private fun crumbleShake(x: Int, y: Int): Float { val t = world.crumble[x + y * world.w] ?: return 0f; return if (t > 0f) sin(t * 80f) * 0.05f else 0f }

    private fun drawMainTiles(b: Batch, x0: Int, x1: Int, y0: Int, y1: Int, time: Float) {
        val wt = world.w
        val conv = (time * 10f).toInt() and 3
        for (y in y0..y1) for (x in x0..x1) {
            when (world.tiles[x + y * wt].toInt()) {
                T.CRATE -> M("crate")?.let { val o = bumpOff(x, y); b.rect(it, x.toFloat(), y + o, x + 1f, y + 1f + o, Col.WHITE); M("fx_glow")?.let { g -> b.draw(g, x + 0.5f, y + 0.5f + o, 0.9f + sin(time * 3f) * 0.08f, 0.9f, 0f, Col.add(0.3f, 0.9f, 1f, 0.22f)) } }
                T.CRATE_USED -> M("crate_used")?.let { val o = bumpOff(x, y); b.rect(it, x.toFloat(), y + o, x + 1f, y + 1f + o, tint) }
                T.ICE -> M("tile_ice")?.let { b.rect(it, x.toFloat(), y.toFloat(), x + 1f, y + 1f, Col.WHITE) }
                T.CONV_R -> M("conveyor_$conv")?.let { b.rect(it, x.toFloat(), y.toFloat(), x + 1f, y + 1f, tint) }
                T.CONV_L -> M("conveyor_$conv")?.let { b.rect(it, x.toFloat(), y.toFloat(), x + 1f, y + 1f, tint, flipX = true) }
                T.BOUNCE -> M("tile_bounce")?.let { val o = bumpOff(x, y); b.rect(it, x - o * 0.3f, y.toFloat(), x + 1f + o * 0.3f, y + 1f - o * 0.6f, Col.WHITE) }
                T.SPIKE -> M("spike_up")?.let { b.rect(it, x.toFloat(), y.toFloat(), x + 1f, y + 1f, tint) }
                T.SPIKE_DOWN -> M("spike_down")?.let { b.rect(it, x.toFloat(), y.toFloat(), x + 1f, y + 1f, tint) }
            }
        }
    }

    private fun drawLiquids(b: Batch, x0: Int, x1: Int, y0: Int, y1: Int, time: Float) {
        val wt = world.w
        val top = M("water_top")
        for (x in x0..x1) for (y in y0..y1) {
            val lq = level.liquid[x + y * wt].toInt()
            if (lq == Liquid.NONE) continue
            val surface = level.liq(x, y + 1) != lq && !T.solid(world.tileAt(x, y + 1))
            if (lq == Liquid.WATER) {
                val c = pal.water
                b.solid(x.toFloat(), y.toFloat(), x + 1f, if (surface) y + 0.88f else y + 1f, Col.rgb(c, 0.5f))
                if (surface) top?.let { val wob = sin(time * 2f + x * 0.9f) * 0.04f; b.rect(it, x.toFloat(), y + 0.7f + wob, x + 1f, y + 0.95f + wob, Col.rgb(Col.lerpHex(c, 0xFFFFFF, 0.6f), 0.8f)) }
            } else {
                b.solid(x.toFloat(), y.toFloat(), x + 1f, if (surface) y + 0.85f else y + 1f, Col.rgb(0xFF5A1E, 1f))
                if (surface) {
                    top?.let { val wob = sin(time * 1.5f + x * 1.3f) * 0.05f; b.rect(it, x.toFloat(), y + 0.68f + wob, x + 1f, y + 0.95f + wob, Col.rgb(0xFFC23A, 1f)) }
                    M("fx_glow")?.let { b.draw(it, x + 0.5f, y + 0.9f, 1.6f, 1.2f, 0f, Col.add(1f, 0.45f, 0.1f, 0.35f)) }
                }
            }
        }
    }

    // ---------------------------------------------------------------- decor & objects
    private fun drawDecor(b: Batch, l: Float, r: Float, front: Boolean, time: Float) {
        for (d in level.decor) {
            if (d.x < l - 3f || d.x > r + 3f) continue
            val isFront = d.type == Decor.FG_LEAVES
            if (isFront != front) continue
            val v = d.b.toInt()
            val reg = when (d.type) {
                Decor.TREE -> R("tree${v % 2}"); Decor.BUSH -> R("bush${v % 2}"); Decor.FLOWER -> R("flower${v % 3}"); Decor.ROCK -> R("rock${v % 2}")
                Decor.GRASS -> R("grass${v % 3}"); Decor.SPECIAL -> R("special${v % 2}"); Decor.FG_LEAVES -> R("fg${v % 2}"); else -> null
            } ?: continue
            val sc = d.a * when (d.type) { Decor.TREE -> 1.05f; Decor.FG_LEAVES -> 1.25f; else -> 1f }
            val sway = if (d.type == Decor.GRASS || d.type == Decor.FLOWER || d.type == Decor.FG_LEAVES) sin(time * 1.7f + d.x * 0.7f) * 0.06f else if (d.type == Decor.TREE) sin(time * 0.9f + d.x) * 0.015f else 0f
            val col = if (front) Col.rgb(Col.lerpHex(0x000000, pal.worldTint, 0.55f), 0.95f) else tint
            b.draw(reg, d.x, d.y + if (front) -0.6f else 0f, sc, sc, sway, col, flipX = (v and 1) == 1 && d.type != Decor.SPECIAL)
        }
    }

    private fun drawMovers(b: Batch, a: Float) {
        for (m in world.movers) {
            val mx = MathX.lerp(m.prevX, m.x, a); val my = MathX.lerp(m.prevY, m.y, a)
            val n = m.width.toInt().coerceAtLeast(1)
            for (i in 0 until n) {
                val reg = if (i == 0) oneR[0] else if (i == n - 1) oneR[2] else oneR[1]
                reg?.let { b.draw(it, mx - m.width / 2 + i, my, 1f, 1f, 0f, tint) }
            }
        }
    }

    private fun drawBoss(b: Batch, a: Float, time: Float) {
        val bs = world.boss ?: return
        if (bs.dead) return
        val reg = (if (bs.attackAnim > 0f || bs.state == 2 || bs.state == 5) R("boss_b") else R("boss_a")) ?: return
        val x = MathX.lerp(bs.prevX, bs.x, a); val y = MathX.lerp(bs.prevY, bs.y, a)
        val breathe = 1f + sin(time * 3f) * 0.02f
        val dying = bs.state == 9
        val col = if (bs.invuln > 0f && (time * 20).toInt() % 2 == 0) Col.pack(1f, 0.6f, 0.6f, 1f) else if (dying) Col.white((1f - bs.dying / 1.6f).coerceIn(0f, 1f)) else tint
        M("fx_shadow")?.let { b.draw(it, x, y + 0.05f, 2.2f, 1.4f, 0f, Col.white(0.6f)) }
        b.draw(reg, x, y, 0.85f * (if (bs.state == 2) 1.08f else 1f), 0.85f * breathe * (if (bs.state == 2) 0.9f else 1f), if (dying) sin(bs.dying * 30f) * 0.08f else 0f, col, flipX = bs.facing > 0)
    }

    private fun drawLevelObjects(b: Batch, a: Float, time: Float) {
        val glow = M("fx_glow")
        // goal shrine + lantern
        val gx = level.goalX; val gy = level.goalY
        val open = world.boss == null || world.bossDefeated
        M("shrine")?.let { b.draw(it, gx, gy, 1f, 1f, 0f, tint) }
        val rise = world.lanternRise
        val ly = gy + 1.55f + rise * 7f + sin(time * 2f) * 0.06f
        if (open) glow?.let { b.draw(it, gx, ly, 3.5f + sin(time * 3f) * 0.2f, 3.5f, 0f, Col.add(1f, 0.75f, 0.35f, 0.55f)) }
        M(if (open) "lantern_big" else "lantern_dim")?.let { b.draw(it, gx, ly, 0.8f, 0.8f, sin(time * 1.5f) * 0.05f, Col.WHITE) }
        // checkpoints
        for (c in world.checkpoints) {
            M(if (c.lit) "checkpoint_on" else "checkpoint_off")?.let { b.draw(it, c.x, c.y, 0.95f, 0.95f, 0f, tint) }
            if (c.lit) glow?.let { b.draw(it, c.x + 0.26f, c.y + 1.1f, 1.6f + sin(time * 4f) * 0.1f, 1.6f, 0f, Col.add(1f, 0.75f, 0.3f, 0.4f)) }
        }
        // signs
        for (s in world.signs) M("sign")?.let { b.draw(it, s.x, s.y, 0.9f, 0.9f, 0f, tint) }
        for (s in world.signs) M("hint_" + HINT_NAMES.getOrElse(s.hint) { "move" })?.let { b.draw(it, s.x, s.y + 0.96f, 0.72f, 0.72f, 0f, Col.WHITE) }
        // springs, geysers
        for (s in world.springs) M(if (s.squish > 0f) "spring_b" else "spring_a")?.let { b.draw(it, s.x, s.y, 1f, 1f, 0f, tint) }
        for (g in world.geysers) M("geyser_vent")?.let { b.draw(it, g.x, g.y, 1f, 1f, 0f, tint) }
        // portals
        for (p in world.portals) {
            glow?.let { b.draw(it, p.x, p.y + 0.8f, 2.2f, 2.6f, 0f, Col.add(0.7f, 0.4f, 1f, 0.35f)) }
            M("portal_swirl")?.let { b.draw(it, p.x, p.y + 0.8f, 0.85f, 1f, -time * 4f, Col.white(0.9f)) }
            M("portal_ring")?.let { b.draw(it, p.x, p.y + 0.8f, 0.8f, 1f, time * 0.5f, Col.WHITE) }
        }
        // gems
        for (g in world.gems) {
            if (g.dead) continue
            val by = g.y + sin(time * 2.5f + g.index) * 0.1f
            glow?.let { b.draw(it, g.x, by + 0.3f, 1.4f + sin(time * 4f) * 0.15f, 1.4f, 0f, Col.add(0.5f, 0.95f, 1f, 0.5f)) }
            M("gem")?.let { b.draw(it, g.x, by + 0.3f, 0.95f, 0.95f, sin(time * 2f) * 0.12f, Col.WHITE) }
        }
        // saws and rocks
        for (s in world.saws) M("saw")?.let { b.draw(it, MathX.lerp(s.prevX, s.x, a), MathX.lerp(s.prevY, s.y, a) + s.h / 2, 0.9f, 0.9f, -time * 9f, Col.WHITE) }
        for (r in world.rocks) M("rock_fall")?.let { val sh = if (r.state == 1) sin(time * 70f) * 0.04f else 0f; b.draw(it, MathX.lerp(r.prevX, r.x, a) + sh, MathX.lerp(r.prevY, r.y, a) + r.h, 1f, 1f, 0f, tint) }
    }

    private fun drawCoins(b: Batch, x0: Int, x1: Int, y0: Int, y1: Int, time: Float) {
        val wt = world.w
        val c = coinR ?: return
        for (y in y0..y1) for (x in x0..x1) {
            if (!world.coins[x + y * wt]) continue
            val ph = time * 3.2f + x * 0.35f
            val sx = cos(ph)
            if (abs(sx) < 0.18f && coinEdge != null) b.draw(coinEdge, x + 0.5f, y + 0.5f, 0.85f, 0.85f, 0f, Col.WHITE)
            else b.draw(c, x + 0.5f, y + 0.5f, 0.85f * abs(sx), 0.85f, 0f, Col.WHITE, flipX = sx < 0f)
        }
        for (fc in world.flyCoins) b.draw(c, fc.x, fc.y, 0.7f, 0.7f, 0f, Col.WHITE)
    }

    private fun enemyRegion(e: Enemy, time: Float): Region? {
        val f = ((time * 6f + e.homeX).toInt() and 1) == 0
        val n = when (e.type) {
            E.BUMBLEEN -> if (e.squashed > 0f) "en_bumbleen_flat" else if (f) "en_bumbleen_a" else "en_bumbleen_b"
            E.SPIKESHELL -> if (f) "en_spikeshell_a" else "en_spikeshell_b"
            E.HOPPER -> if (!e.grounded) "en_hopper_jump" else "en_hopper_a"
            E.FLITBAT -> if (((time * 10f).toInt() and 1) == 0) "en_flitbat_a" else "en_flitbat_b"
            E.TURRET -> if (e.state == 1) "en_turret_b" else "en_turret_a"
            E.GOLEM -> if (e.hp < 2) "en_golem_crack" else if (f) "en_golem_a" else "en_golem_b"
            E.WISP -> if (f) "en_wisp_a" else "en_wisp_b"
            E.PENGO -> if (e.state == 1) "en_pengo_slide" else if (f) "en_pengo_a" else "en_pengo_b"
            E.BOMBER -> if (e.state == 1) (if (((time * 8f).toInt() and 1) == 0) "en_bomber_armed" else "en_bomber_a") else if (f) "en_bomber_a" else "en_bomber_b"
            E.GLOOMLING -> if (f) "en_gloomling_a" else "en_gloomling_b"
            else -> "en_bumbleen_a"
        }
        return M(n)
    }

    private fun drawEnemies(b: Batch, a: Float, time: Float) {
        val sh = M("fx_shadow"); val glow = M("fx_glow")
        for (e in world.enemies) {
            if (e.dead && e.squashed <= 0f) continue
            val x = MathX.lerp(e.prevX, e.x, a); val y = MathX.lerp(e.prevY, e.y, a)
            if (abs(x - world.camX) > world.viewW) continue
            val reg = enemyRegion(e, time) ?: continue
            if (!e.flying && sh != null) b.draw(sh, x, y + 0.03f, 0.7f, 0.8f, 0f, Col.white(0.45f))
            if (e.type == E.WISP && glow != null) b.draw(glow, x, y + 0.35f, 1.6f, 1.6f, 0f, Col.add(1f, 0.55f, 0.15f, 0.5f))
            val alpha = if (e.type == E.GLOOMLING && !e.solidPhase) 0.35f else 1f
            val col = if (e.hurtFlash > 0f) Col.pack(1f, 0.6f, 0.6f, 1f) else Col.pack(1f, 1f, 1f, alpha)
            val bob = if (e.type == E.BUMBLEEN || e.type == E.SPIKESHELL) abs(sin(time * 8f + e.homeX)) * 0.03f else 0f
            val sq = if (e.squashed > 0f) 1f else 1f + sin(time * 9f + e.homeX) * 0.03f
            val rotTilt = if (e.type == E.PENGO && e.state == 1) 0f else 0f
            b.draw(reg, x, y + bob, 0.82f * (2f - sq), 0.82f * sq, rotTilt, col, flipX = e.facing > 0)
        }
    }

    private fun drawPickups(b: Batch, a: Float, time: Float) {
        val glow = M("fx_glow")
        for (pk in world.pickups) {
            val n = when (pk.item) { Item.SPROUT -> "pw_sprout"; Item.SPARK -> "pw_spark"; Item.LEAF -> "pw_leaf"; Item.COMET -> "pw_comet"; Item.HEART -> "heart"; else -> "coin" }
            val x = MathX.lerp(pk.prevX, pk.x, a); val y = MathX.lerp(pk.prevY, pk.y, a)
            glow?.let { b.draw(it, x, y + 0.35f, 1.3f + sin(time * 5f) * 0.1f, 1.3f, 0f, Col.add(1f, 1f, 0.7f, 0.45f)) }
            M(n)?.let { b.draw(it, x, y + 0.35f, 0.85f, 0.85f, sin(time * 3f) * 0.1f, Col.WHITE) }
        }
    }

    private fun drawProjectiles(b: Batch, a: Float, time: Float) {
        val glow = M("fx_glow")
        for (p in world.projectiles) {
            val x = MathX.lerp(p.prevX, p.x, a); val y = MathX.lerp(p.prevY, p.y, a) + p.h / 2
            when (p.type) {
                Projectile.ACORN -> { glow?.let { b.draw(it, x, y, 0.8f, 0.8f, 0f, Col.add(1f, 0.85f, 0.3f, 0.6f)) }; M("proj_acorn")?.let { b.draw(it, x, y, 0.8f, 0.8f, time * 12f, Col.WHITE) } }
                Projectile.SEED -> M("proj_seed")?.let { b.draw(it, x, y, 0.9f, 0.9f, time * 8f, Col.WHITE) }
                Projectile.DRAGON -> { glow?.let { b.draw(it, x, y, 0.9f, 0.9f, 0f, Col.add(1f, 0.5f, 0.2f, 0.8f)) }; M("fx_sparkle")?.let { b.draw(it, x, y, 0.4f, 0.4f, time * 10f, Col.add(1f, 0.9f, 0.5f, 1f)) } }
                Projectile.BOSS_SHOT -> { glow?.let { b.draw(it, x, y, 1.2f, 1.2f, 0f, Col.add(1f, 0.4f, 0.6f, 0.6f)) }; M("fx_circle")?.let { b.draw(it, x, y, 0.55f, 0.55f, 0f, Col.rgb(0xFF5A8A)) } }
                // zappers in the Classic renderer: a tinted glow + sparkle per shot (the 3D view has full models)
                in Projectile.W_FIRST..Projectile.W_LAST -> {
                    val c = com.ngstudio.lanternleap.data.Weapons.byKind(p.type - Projectile.W_FIRST).color.toInt()
                    val r = ((c shr 16) and 255) / 255f; val g = ((c shr 8) and 255) / 255f; val bl = (c and 255) / 255f
                    val sz = when (p.type) { Projectile.W_BUBBLE -> 1.3f; Projectile.W_NOVA -> 1.6f; else -> 0.8f }
                    glow?.let { b.draw(it, x, y, sz, sz, 0f, Col.add(r, g, bl, 0.7f)) }
                    M(if (p.type == Projectile.W_BUBBLE) "fx_circle" else "fx_sparkle")?.let { b.draw(it, x, y, sz * 0.5f, sz * 0.5f, time * 10f, Col.add(r, g, bl, 1f)) }
                }
            }
        }
    }

    private fun drawPlayer(b: Batch, a: Float, time: Float) {
        val p = world.player; val s = p.sim
        val x = MathX.lerp(p.prevX, s.x, a); val y = MathX.lerp(p.prevY, s.y, a)
        val glow = M("fx_glow")
        // pet behind
        world.pet?.let { pet ->
            val n = when (pet.kind) { Pet.PET_FIREFLY -> "pet_firefly_"; Pet.PET_BOT -> "pet_bot_"; Pet.PET_OWL -> "pet_owl_"; else -> "pet_dragon_" } + (((time * 6f).toInt()) and 1)
            if (pet.kind == Pet.PET_FIREFLY) glow?.let { b.draw(it, pet.x, pet.y, 1.8f, 1.8f, 0f, Col.add(0.85f, 1f, 0.4f, 0.5f)) }
            M(n)?.let { b.draw(it, pet.x, pet.y, 0.75f, 0.75f, 0f, Col.WHITE, flipX = pet.facing < 0) }
        }
        val state = when (world.state) { GameWorld.DYING -> 1; GameWorld.WON, GameWorld.OVER -> if (world.state == GameWorld.OVER && world.deaths > 0 && world.lanternRise == 0f) 1 else 2; else -> 0 }
        if (world.state == GameWorld.DYING || state == 1) { /* falling off screen */ }
        if (p.invuln > 0f && world.state == GameWorld.PLAYING && ((time * 18f).toInt() and 1) == 0) return
        if (state == 0) M("fx_shadow")?.let { if (s.grounded) b.draw(it, x, y + 0.03f, 0.7f * p.visualScale, 0.8f, 0f, Col.white(0.45f)) }
        if (p.comet > 0f) glow?.let { val c = GameWorld.RAINBOW[(time * 10f).toInt() % 6]; b.draw(it, x, y + 0.6f * p.visualScale, 2.4f, 2.4f, 0f, Col.addHex(c, 0.55f)) }
        if (p.power == Player.SPARK) glow?.let { b.draw(it, x, y + 0.6f * p.visualScale, 1.6f + sin(time * 6f) * 0.15f, 1.6f, 0f, Col.add(1f, 0.85f, 0.3f, 0.35f)) }
        if (p.growFlash > 0f) glow?.let { b.draw(it, x, y + 0.7f, 3f * p.growFlash, 3f * p.growFlash, 0f, Col.add(1f, 1f, 0.8f, p.growFlash)) }
        // ghost of the best previous run
        world.cfg.ghost?.let { g ->
            val n = g.size / 3
            if (n > 2 && world.state == GameWorld.PLAYING) {
                val f = (world.stepCount / 2f).coerceAtMost(n - 1f)
                val i0 = f.toInt().coerceIn(0, n - 2); val k = f - i0
                val gx = g[i0 * 3] + (g[i0 * 3 + 3] - g[i0 * 3]) * k; val gy = g[i0 * 3 + 1] + (g[i0 * 3 + 4] - g[i0 * 3 + 1]) * k
                val moving = kotlin.math.abs(g[i0 * 3 + 3] - g[i0 * 3]) > 0.01f
                RufiRig.draw(b, rigAtlas, ghostLook, RufiRig.ghostPose(time, moving, g[i0 * 3 + 4] > g[i0 * 3 + 1] + 0.02f), gx, gy, if (g[i0 * 3 + 2] < 0f) -1 else 1, 1f, 1f, 1f, Col.pack(0.55f, 0.8f, 1f, 0.38f), null, time)
            }
        }
        if (world.pet?.kind == Pet.PET_OWL) drawGemPointer(b, x, y, time)
        val pose = RufiRig.poseFor(p, time, state, a)
        val tintC = if (p.comet > 0f) Col.rgb(Col.lerpHex(0xFFFFFF, GameWorld.RAINBOW[(time * 12f).toInt() % 6], 0.35f)) else Col.WHITE
        RufiRig.draw(b, rigAtlas, look, pose, x, y, s.facing, p.visualScale, p.squashX, p.squashY, tintC, p, time)
    }

    private val ghostLook = RufiLook(look.fur, null, null, 0xAADDFF)
    private val rigAtlas: Atlas get() = if (look.fur.startsWith("an_") && animals != null) animals else main

    /** Owl pet perk: an arrow near Rufi pointing at the nearest Star Gem not yet collected. */
    private fun drawGemPointer(b: Batch, x: Float, y: Float, time: Float) {
        val g = world.gems.filter { !it.dead }.minByOrNull { kotlin.math.abs(it.x - x) + kotlin.math.abs(it.y - y) } ?: return
        val dx = g.x - x; val dy = g.y - (y + 1f)
        if (kotlin.math.abs(dx) < world.viewW * 0.4f && kotlin.math.abs(dy) < world.viewH * 0.4f) return
        val ang = kotlin.math.atan2(dy, dx)
        val px = x + kotlin.math.cos(ang) * 1.6f; val py = y + 1f + kotlin.math.sin(ang) * 1.6f
        M("fx_glow")?.let { b.draw(it, px, py, 0.9f, 0.9f, 0f, Col.add(0.5f, 0.95f, 1f, 0.5f + 0.2f * kotlin.math.sin(time * 6f))) }
        M("gem")?.let { b.draw(it, px, py, 0.4f, 0.4f, ang, Col.WHITE) }
    }

    private fun drawParticles(b: Batch, front: Boolean) {
        val ps = world.particles
        val regs = PARTICLE_REGIONS
        for (i in 0 until ps.n) {
            if (!ps.alive[i] || ps.front[i] != front) continue
            val t = 1f - ps.life[i] / ps.maxLife[i]
            val size = ps.size[i] + (ps.size1[i] - ps.size[i]) * t
            val reg = main[regs[ps.kind[i]]] ?: continue
            val c = ps.color[i]
            val ca = ((c ushr 24) and 255) / 255f
            val fade = if (t > 0.6f) (1f - t) / 0.4f else 1f
            val col = if (ps.additive[i]) Col.add(((c shr 16) and 255) / 255f, ((c shr 8) and 255) / 255f, (c and 255) / 255f, ca * fade)
            else Col.pack(((c shr 16) and 255) / 255f, ((c shr 8) and 255) / 255f, (c and 255) / 255f, ca * fade)
            val sc = size / (reg.w * PX).coerceAtLeast(0.01f)
            if (ps.kind[i] == Particles.K_RAIN) b.draw(reg, ps.x[i], ps.y[i], 0.5f, 0.5f, 0.12f, col)
            else b.draw(reg, ps.x[i], ps.y[i], sc, sc, ps.rot[i], col)
        }
    }

    private fun drawSignBubble(b: Batch, time: Float) {
        val s = world.nearSign ?: return
        val reg = M("hint_" + HINT_NAMES.getOrElse(s.hint) { "move" }) ?: return
        val y = s.y + 2.6f + sin(time * 3f) * 0.08f
        M("fx_circle")?.let { b.draw(it, s.x, y, 1.6f, 1.6f, 0f, Col.white(0.95f)) }
        b.draw(reg, s.x, y, 1.25f, 1.25f, 0f, Col.WHITE)
    }

    private fun drawDarkness(b: Batch, a: Float, l: Float, r: Float, bot: Float, top: Float) {
        if (level.modifiers and Mod.DARK == 0) return
        val hole = M("fx_hole") ?: return
        val p = world.player
        val px = MathX.lerp(p.prevX, p.sim.x, a); val py = MathX.lerp(p.prevY, p.sim.y, a) + 0.6f
        var rad = if (level.modifiers and Mod.ECLIPSE_DARK != 0) 4.2f else 5.6f
        if (world.pet?.kind == Pet.PET_FIREFLY) rad += 1.6f
        if (p.comet > 0f) rad += 1.5f
        // the hole texture is pure black, so the surrounding quads must be pure black too (no visible box edge)
        val dark = Col.pack(0f, 0f, 0f, 0.9f)
        val x0 = px - rad; val x1 = px + rad; val y0 = py - rad; val y1 = py + rad
        b.rect(hole, x0, y0, x1, y1, dark)
        val o = 0f // the hole sprite is edge-extruded in the atlas, so its border texels are solid black
        b.solid(l - 1f, bot - 1f, x0 + o, top + 1f, dark); b.solid(x1 - o, bot - 1f, r + 1f, top + 1f, dark)
        b.solid(x0 + o, bot - 1f, x1 - o, y0 + o, dark); b.solid(x0 + o, y1 - o, x1 - o, top + 1f, dark)
        // light sources shine through
        M("fx_glow")?.let { g ->
            for (c in world.checkpoints) if (c.lit) b.draw(g, c.x + 0.26f, c.y + 1.1f, 3f, 3f, 0f, Col.add(1f, 0.7f, 0.3f, 0.55f))
            b.draw(g, level.goalX, level.goalY + 1.6f, 4f, 4f, 0f, Col.add(1f, 0.75f, 0.35f, 0.5f))
            for (gm in world.gems) if (!gm.dead) b.draw(g, gm.x, gm.y + 0.3f, 1.6f, 1.6f, 0f, Col.add(0.5f, 0.95f, 1f, 0.6f))
        }
    }

    companion object {
        val HINT_NAMES = arrayOf("move", "jump", "crate", "stomp", "twirl", "gems", "checkpoint", "lantern", "walljump", "spring", "oneway", "spark", "leaf", "pound", "spikes",
            "movers", "crumble", "conveyor", "saws", "ice", "water", "bounce", "lava", "dark", "geyser", "rocks")
        val PARTICLE_REGIONS = arrayOf("fx_dust", "fx_sparkle", "fx_ring", "fx_glow", "fx_smoke", "fx_circle", "fx_confetti", "fx_leaf", "fx_snow", "fx_rain", "fx_bubble", "fx_ember", "fx_star", "coin", "fx_streak")
    }
}
