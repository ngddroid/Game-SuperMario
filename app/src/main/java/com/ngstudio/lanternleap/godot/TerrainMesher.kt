package com.ngstudio.lanternleap.godot

import com.ngstudio.lanternleap.level.Level
import com.ngstudio.lanternleap.level.Realm
import com.ngstudio.lanternleap.level.T
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.sqrt

/** Per-realm terrain colours and cap shape (linear 0..1 RGB packed as 0xRRGGBB). */
class TerrainStyle(
    val soilTop: Int, val soilDeep: Int, val capTop: Int, val capFront: Int, val stoneA: Int, val stoneB: Int,
    val capThick: Float, val drip: Float, val capKind: Int,
) {
    companion object {
        const val CAP_GRASS = 0; const val CAP_SNOW = 1; const val CAP_SAND = 2; const val CAP_FROSTING = 3; const val CAP_ROCK = 4; const val CAP_PLATE = 5
        fun of(r: Realm): TerrainStyle = when (r) {
            Realm.MEADOW -> TerrainStyle(0xB7784A, 0x6E4630, 0x7FD34E, 0x4FA83A, 0xB9B4AA, 0x8E8A82, 0.30f, 0.11f, CAP_GRASS)
            Realm.FOREST -> TerrainStyle(0x8A5A3C, 0x4A3024, 0x4FAE5A, 0x2F7E44, 0x8E9A88, 0x66705F, 0.30f, 0.13f, CAP_GRASS)
            Realm.CAVES -> TerrainStyle(0x6E5AA8, 0x352A62, 0x9C7BE0, 0x6F52B8, 0x7A70A8, 0x524878, 0.20f, 0.06f, CAP_ROCK)
            Realm.DESERT -> TerrainStyle(0xE0A866, 0xB0703E, 0xF6D493, 0xE2B26E, 0xD8B888, 0xB08E62, 0.24f, 0.05f, CAP_SAND)
            Realm.FROST -> TerrainStyle(0x8FB2D6, 0x4E6E9C, 0xF6FBFF, 0xD6E6F6, 0xB8C8DC, 0x8898B4, 0.34f, 0.12f, CAP_SNOW)
            Realm.LAGOON -> TerrainStyle(0xE8C68C, 0xA8865A, 0x6CD6A0, 0x3FAE82, 0xC8C0A8, 0x9C9480, 0.26f, 0.09f, CAP_GRASS)
            Realm.CANDY -> TerrainStyle(0xE8A87C, 0xB8744E, 0xFFC4E0, 0xF08CC0, 0xF6D8E8, 0xD8B0C8, 0.30f, 0.16f, CAP_FROSTING)
            Realm.VOLCANO -> TerrainStyle(0x5A3A36, 0x2A1A1C, 0x6A4A44, 0x4A302C, 0x6A5A58, 0x463A3A, 0.20f, 0.05f, CAP_ROCK)
            Realm.GROVE -> TerrainStyle(0x4E4A78, 0x262A48, 0x5AA8B0, 0x3A7A8E, 0x6E7898, 0x4A5270, 0.28f, 0.11f, CAP_GRASS)
            Realm.CLOCKWORK -> TerrainStyle(0x9C8466, 0x5E4E40, 0xD8B45A, 0xA8863A, 0xA8AEB8, 0x7A8290, 0.22f, 0.0f, CAP_PLATE)
        }
    }
}

/**
 * Builds the static playfield terrain (GROUND + STONE tiles) as chunked triangle meshes.
 * World units = tiles, y up, +z towards the camera. Characters walk at z = 0.
 * Bottom-connected columns are deep slabs (back to z = [Z_DEEP]) so trees stand on them and pits read as ravines.
 */
class TerrainMesher(private val level: Level, private val style: TerrainStyle) {
    private val w = level.w; private val h = level.h
    /** Height of the contiguous terrain stack that starts at row 0 (0 = pit column). */
    val deepTop = IntArray(w)

    init {
        for (x in 0 until w) { var y = 0; while (y < h && isTerrain(level.t(x, y))) y++; deepTop[x] = y }
    }

    private fun isTerrain(t: Int) = t == T.GROUND || t == T.STONE
    private fun terr(x: Int, y: Int): Boolean = if (x < 0 || x >= w) y < (if (x < 0) deepTop[0] else deepTop[w - 1]) else if (y < 0) deepTop[x] > 0 else if (y >= h) false else isTerrain(level.t(x, y))
    private fun ground(x: Int, y: Int) = x in 0 until w && y in 0 until h && level.t(x, y) == T.GROUND
    private fun deep(x: Int, y: Int) = x in 0 until w && y < deepTop[x]
    private fun zBack(x: Int, y: Int) = if (deep(x, y)) Z_DEEP else Z_SHALLOW
    private fun topExposed(x: Int, y: Int) = !terr(x, y + 1) && !T.solid(level.t(x, y + 1))

    class Chunk(val x0: Int, val pos: FloatArray, val nrm: FloatArray, val col: FloatArray, val idx: IntArray, val vcount: Int, val icount: Int)

    fun buildChunks(): List<Chunk> {
        val out = ArrayList<Chunk>()
        var x0 = 0
        while (x0 < w) { buildChunk(x0, minOf(w, x0 + CHUNK))?.let { out += it }; x0 += CHUNK }
        return out
    }

    // ------------------------------------------------------------------ mesh buffer
    private var P = FloatArray(1 shl 14); private var N = FloatArray(1 shl 14); private var C = FloatArray(1 shl 15); private var I = IntArray(1 shl 14)
    private var vn = 0; private var inn = 0
    /** Reserve room for one tile's worth of geometry (a cap or a stone block emits up to ~120 vertices). */
    private fun grow() {
        while ((vn + 256) * 3 > P.size) { P = P.copyOf(P.size * 2); N = N.copyOf(N.size * 2) }
        while ((vn + 256) * 4 > C.size) C = C.copyOf(C.size * 2)
        while (inn + 512 > I.size) I = I.copyOf(I.size * 2)
    }
    private fun v(x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float, c: Int, mat: Float, shade: Float = 1f): Int {
        val i = vn
        P[i * 3] = x; P[i * 3 + 1] = y; P[i * 3 + 2] = z
        N[i * 3] = nx; N[i * 3 + 1] = ny; N[i * 3 + 2] = nz
        C[i * 4] = ((c shr 16) and 255) / 255f * shade; C[i * 4 + 1] = ((c shr 8) and 255) / 255f * shade; C[i * 4 + 2] = (c and 255) / 255f * shade; C[i * 4 + 3] = mat
        vn++; return i
    }
    /** Quad a-b-c-d counter-clockwise when seen from the side the normal points to (Godot: CW front faces, so indices are flipped). */
    private fun quad(a: Int, b: Int, c: Int, d: Int) { I[inn++] = a; I[inn++] = c; I[inn++] = b; I[inn++] = a; I[inn++] = d; I[inn++] = c }
    private fun tri(a: Int, b: Int, c: Int) { I[inn++] = a; I[inn++] = c; I[inn++] = b }

    private fun soilColor(x: Float, y: Float, col: Int): Int {
        val top = if (col in 0 until w) maxOf(deepTop[col], 1) else 1
        val depth = ((top - y) / 5.5f).coerceIn(0f, 1f)
        val n = hash(floor(x * 2f).toInt(), floor(y * 2f).toInt()) * 0.10f - 0.05f
        return mix(style.soilTop, style.soilDeep, (depth + n).coerceIn(0f, 1f))
    }

    // ------------------------------------------------------------------ chunk
    private fun buildChunk(cx0: Int, cx1: Int): Chunk? {
        vn = 0; inn = 0
        for (x in cx0 until cx1) for (y in 0 until h) {
            val t = level.t(x, y)
            if (t == T.STONE) { grow(); stoneBlock(x, y) }
            else if (t == T.GROUND) { grow(); soil(x, y); if (topExposed(x, y)) { grow(); cap(x, y) } }
        }
        // the slab continues below the level floor so the screen bottom never shows its edge
        for (x in cx0 until cx1) if (deepTop[x] > 0) { grow(); footing(x) }
        if (vn == 0) return null
        return Chunk(cx0, P.copyOf(vn * 3), N.copyOf(vn * 3), C.copyOf(vn * 4), I.copyOf(inn), vn, inn)
    }

    private fun soil(x: Int, y: Int) {
        val L = !terr(x - 1, y); val R = !terr(x + 1, y); val B = !terr(x, y - 1)
        val b = BEVEL
        val fx = x.toFloat(); val fy = y.toFloat()
        val x0 = if (L) fx + b else fx; val x1 = if (R) fx + 1 - b else fx + 1f
        val y0 = if (B) fy + b else fy; val y1 = fy + 1f
        val zf = Z_FRONT; val zb = zBack(x, y)
        // contact shadow under a grass lip: the tile's top edge is darker and fades over one tile
        val lip = topExposed(x, y)
        fun c(px: Float, py: Float) = soilColor(px, py, x).let { if (lip && py > y1 - 0.001f) mix(it, 0x000000, 0.3f) else it }
        // front face
        quad(v(x0, y0, zf, 0f, 0f, 1f, c(x0, y0), MAT_SOIL), v(x1, y0, zf, 0f, 0f, 1f, c(x1, y0), MAT_SOIL), v(x1, y1, zf, 0f, 0f, 1f, c(x1, y1), MAT_SOIL), v(x0, y1, zf, 0f, 0f, 1f, c(x0, y1), MAT_SOIL))
        val d = 0.7071f
        if (L) {
            // chamfer front-left, then the left wall
            quad(v(fx, y0, zf - b, -d, 0f, d, c(fx, y0), MAT_SOIL, 0.93f), v(x0, y0, zf, -d, 0f, d, c(x0, y0), MAT_SOIL, 0.93f), v(x0, y1, zf, -d, 0f, d, c(x0, y1), MAT_SOIL, 0.93f), v(fx, y1, zf - b, -d, 0f, d, c(fx, y1), MAT_SOIL, 0.93f))
            quad(v(fx, y0, zb, -1f, 0f, 0f, c(fx, y0), MAT_SOIL, 0.85f), v(fx, y0, zf - b, -1f, 0f, 0f, c(fx, y0), MAT_SOIL, 0.85f), v(fx, y1, zf - b, -1f, 0f, 0f, c(fx, y1), MAT_SOIL, 0.85f), v(fx, y1, zb, -1f, 0f, 0f, c(fx, y1), MAT_SOIL, 0.85f))
        } else if (zBack(x - 1, y) > zb) {
            // deeper than the neighbour: its back wall shows behind it
            val zn = zBack(x - 1, y)
            quad(v(fx, y0, zb, -1f, 0f, 0f, c(fx, y0), MAT_SOIL, 0.8f), v(fx, y0, zn, -1f, 0f, 0f, c(fx, y0), MAT_SOIL, 0.8f), v(fx, y1, zn, -1f, 0f, 0f, c(fx, y1), MAT_SOIL, 0.8f), v(fx, y1, zb, -1f, 0f, 0f, c(fx, y1), MAT_SOIL, 0.8f))
        }
        if (R) {
            val rx = fx + 1f
            quad(v(x1, y0, zf, d, 0f, d, c(x1, y0), MAT_SOIL, 0.93f), v(rx, y0, zf - b, d, 0f, d, c(rx, y0), MAT_SOIL, 0.93f), v(rx, y1, zf - b, d, 0f, d, c(rx, y1), MAT_SOIL, 0.93f), v(x1, y1, zf, d, 0f, d, c(x1, y1), MAT_SOIL, 0.93f))
            quad(v(rx, y0, zf - b, 1f, 0f, 0f, c(rx, y0), MAT_SOIL, 0.85f), v(rx, y0, zb, 1f, 0f, 0f, c(rx, y0), MAT_SOIL, 0.85f), v(rx, y1, zb, 1f, 0f, 0f, c(rx, y1), MAT_SOIL, 0.85f), v(rx, y1, zf - b, 1f, 0f, 0f, c(rx, y1), MAT_SOIL, 0.85f))
        } else if (zBack(x + 1, y) > zb) {
            val zn = zBack(x + 1, y); val rx = fx + 1f
            quad(v(rx, y0, zn, 1f, 0f, 0f, c(rx, y0), MAT_SOIL, 0.8f), v(rx, y0, zb, 1f, 0f, 0f, c(rx, y0), MAT_SOIL, 0.8f), v(rx, y1, zb, 1f, 0f, 0f, c(rx, y1), MAT_SOIL, 0.8f), v(rx, y1, zn, 1f, 0f, 0f, c(rx, y1), MAT_SOIL, 0.8f))
        }
        if (B) {
            val bx0 = if (L) fx + b else fx; val bx1 = if (R) fx + 1 - b else fx + 1f
            quad(v(bx0, fy, zf - b, 0f, -d, d, c(bx0, fy), MAT_SOIL, 0.8f), v(bx1, fy, zf - b, 0f, -d, d, c(bx1, fy), MAT_SOIL, 0.8f), v(x1, y0, zf, 0f, -d, d, c(x1, y0), MAT_SOIL, 0.8f), v(x0, y0, zf, 0f, -d, d, c(x0, y0), MAT_SOIL, 0.8f))
            quad(v(bx0, fy, zb, 0f, -1f, 0f, c(bx0, fy), MAT_SOIL, 0.7f), v(bx1, fy, zb, 0f, -1f, 0f, c(bx1, fy), MAT_SOIL, 0.7f), v(bx1, fy, zf - b, 0f, -1f, 0f, c(bx1, fy), MAT_SOIL, 0.7f), v(bx0, fy, zf - b, 0f, -1f, 0f, c(bx0, fy), MAT_SOIL, 0.7f))
            if (L) tri(v(fx, y0, zf - b, -0.577f, -0.577f, 0.577f, c(fx, y0), MAT_SOIL, 0.8f), v(x0, y0, zf, -0.577f, -0.577f, 0.577f, c(x0, y0), MAT_SOIL, 0.8f), v(bx0, fy, zf - b, -0.577f, -0.577f, 0.577f, c(bx0, fy), MAT_SOIL, 0.8f))
            if (R) tri(v(x1, y0, zf, 0.577f, -0.577f, 0.577f, c(x1, y0), MAT_SOIL, 0.8f), v(fx + 1f, y0, zf - b, 0.577f, -0.577f, 0.577f, c(fx + 1f, y0), MAT_SOIL, 0.8f), v(bx1, fy, zf - b, 0.577f, -0.577f, 0.577f, c(bx1, fy), MAT_SOIL, 0.8f))
            if (L) quad(v(fx, y0, zb, -d, -d, 0f, c(fx, y0), MAT_SOIL, 0.75f), v(fx, y0, zf - b, -d, -d, 0f, c(fx, y0), MAT_SOIL, 0.75f), v(bx0, fy, zf - b, -d, -d, 0f, c(bx0, fy), MAT_SOIL, 0.75f), v(bx0, fy, zb, -d, -d, 0f, c(bx0, fy), MAT_SOIL, 0.75f))
            if (R) quad(v(bx1, fy, zb, d, -d, 0f, c(bx1, fy), MAT_SOIL, 0.75f), v(bx1, fy, zf - b, d, -d, 0f, c(bx1, fy), MAT_SOIL, 0.75f), v(fx + 1f, y0, zf - b, d, -d, 0f, c(fx + 1f, y0), MAT_SOIL, 0.75f), v(fx + 1f, y0, zb, d, -d, 0f, c(fx + 1f, y0), MAT_SOIL, 0.75f))
        }
        // concave fills where a wall meets the floor of an overhang (bottom-left/right inner corners)
        if (!B && !L && !terr(x - 1, y - 1) && terr(x, y - 1)) { /* covered by the lower tile */ }
    }

    /** Grass / snow / sand / frosting cap over a top-exposed ground tile. Adjacent caps join seamlessly. */
    private fun cap(x: Int, y: Int) {
        val st = style
        val capL = !(ground(x - 1, y) && topExposed(x - 1, y)); val capR = !(ground(x + 1, y) && topExposed(x + 1, y))
        val fx = x.toFloat(); val top = y + 1f + CAP_RAISE; val bot = y + 1f - st.capThick
        val ext = 0.07f
        val xa = if (capL) fx - ext else fx; val xb = if (capR) fx + 1f + ext else fx + 1f
        val zf = Z_FRONT + CAP_OVERHANG; val zb = zBack(x, y) - 0.02f
        val rb = 0.09f // front-top roundness
        val topC = st.capTop; val frontC = st.capFront
        val segs = 4
        // top surface (slight colour variation along x)
        for (s in 0 until segs) {
            val sx0 = xa + (xb - xa) * s / segs; val sx1 = xa + (xb - xa) * (s + 1) / segs
            val c0 = vary(topC, sx0); val c1 = vary(topC, sx1)
            quad(v(sx0, top, zf - rb, 0f, 1f, 0f, c0, MAT_CAP), v(sx1, top, zf - rb, 0f, 1f, 0f, c1, MAT_CAP), v(sx1, top, zb, 0f, 1f, 0f, c1, MAT_CAP, 0.96f), v(sx0, top, zb, 0f, 1f, 0f, c0, MAT_CAP, 0.96f))
            // rounded front-top edge
            quad(v(sx0, top - rb, zf, 0f, 0.7f, 0.7f, c0, MAT_CAP), v(sx1, top - rb, zf, 0f, 0.7f, 0.7f, c1, MAT_CAP), v(sx1, top, zf - rb, 0f, 0.7f, 0.7f, c1, MAT_CAP), v(sx0, top, zf - rb, 0f, 0.7f, 0.7f, c0, MAT_CAP))
            // front lip with drips
            val d0 = bot - drip(sx0); val d1 = bot - drip(sx1)
            quad(v(sx0, d0, zf, 0f, 0f, 1f, mix(frontC, 0x000000, 0.18f), MAT_CAP), v(sx1, d1, zf, 0f, 0f, 1f, mix(frontC, 0x000000, 0.18f), MAT_CAP), v(sx1, top - rb, zf, 0f, 0f, 1f, frontC, MAT_CAP), v(sx0, top - rb, zf, 0f, 0f, 1f, frontC, MAT_CAP))
            // underside of the overhang
            quad(v(sx0, d0, Z_FRONT - 0.02f, 0f, -1f, 0f, mix(frontC, 0x000000, 0.4f), MAT_CAP), v(sx1, d1, Z_FRONT - 0.02f, 0f, -1f, 0f, mix(frontC, 0x000000, 0.4f), MAT_CAP), v(sx1, d1, zf, 0f, -1f, 0f, mix(frontC, 0x000000, 0.35f), MAT_CAP), v(sx0, d0, zf, 0f, -1f, 0f, mix(frontC, 0x000000, 0.35f), MAT_CAP))
        }
        // exposed ends
        if (capL) capEnd(xa, bot - drip(xa), top, zb, zf, rb, -1f, frontC, topC)
        if (capR) capEnd(xb, bot - drip(xb), top, zb, zf, rb, 1f, frontC, topC)
    }

    private fun capEnd(ex: Float, bot: Float, top: Float, zb: Float, zf: Float, rb: Float, dir: Float, frontC: Int, topC: Int) {
        val c = mix(frontC, 0x000000, 0.08f)
        if (dir < 0) {
            quad(v(ex, bot, zb, -1f, 0f, 0f, c, MAT_CAP, 0.9f), v(ex, bot, zf, -1f, 0f, 0f, c, MAT_CAP, 0.9f), v(ex, top - rb, zf, -1f, 0f, 0f, c, MAT_CAP, 0.9f), v(ex, top, zb, -1f, 0f, 0f, topC, MAT_CAP, 0.9f))
            tri(v(ex, top - rb, zf, -1f, 0f, 0f, c, MAT_CAP, 0.9f), v(ex, top, zf - rb, -1f, 0f, 0f, topC, MAT_CAP, 0.9f), v(ex, top, zb, -1f, 0f, 0f, topC, MAT_CAP, 0.9f))
        } else {
            quad(v(ex, bot, zf, 1f, 0f, 0f, c, MAT_CAP, 0.9f), v(ex, bot, zb, 1f, 0f, 0f, c, MAT_CAP, 0.9f), v(ex, top, zb, 1f, 0f, 0f, topC, MAT_CAP, 0.9f), v(ex, top - rb, zf, 1f, 0f, 0f, c, MAT_CAP, 0.9f))
            tri(v(ex, top - rb, zf, 1f, 0f, 0f, c, MAT_CAP, 0.9f), v(ex, top, zb, 1f, 0f, 0f, topC, MAT_CAP, 0.9f), v(ex, top, zf - rb, 1f, 0f, 0f, topC, MAT_CAP, 0.9f))
        }
    }

    /** STONE: an individual rounded block (reads as masonry, distinct from the realm soil). */
    private fun stoneBlock(x: Int, y: Int) {
        val st = style
        val inset = 0.03f; val b = 0.12f
        val x0 = x + inset; val x1 = x + 1 - inset; val y0 = y + inset; val y1 = y + 1 - inset
        val zf = Z_FRONT - 0.02f; val zb = STONE_BACK
        val c = mix(st.stoneA, st.stoneB, hash(x, y) * 0.6f)
        val ct = mix(c, 0xFFFFFF, 0.12f)
        val d = 0.7071f
        // front, top, sides (bevelled ring)
        quad(v(x0 + b, y0 + b, zf, 0f, 0f, 1f, c, MAT_STONE), v(x1 - b, y0 + b, zf, 0f, 0f, 1f, c, MAT_STONE), v(x1 - b, y1 - b, zf, 0f, 0f, 1f, ct, MAT_STONE), v(x0 + b, y1 - b, zf, 0f, 0f, 1f, ct, MAT_STONE))
        quad(v(x0 + b, y1 - b, zf, 0f, d, d, ct, MAT_STONE), v(x1 - b, y1 - b, zf, 0f, d, d, ct, MAT_STONE), v(x1 - b, y1, zf - b, 0f, d, d, ct, MAT_STONE), v(x0 + b, y1, zf - b, 0f, d, d, ct, MAT_STONE))
        quad(v(x0 + b, y0, zf - b, 0f, -d, d, c, MAT_STONE, 0.75f), v(x1 - b, y0, zf - b, 0f, -d, d, c, MAT_STONE, 0.75f), v(x1 - b, y0 + b, zf, 0f, -d, d, c, MAT_STONE, 0.75f), v(x0 + b, y0 + b, zf, 0f, -d, d, c, MAT_STONE, 0.75f))
        quad(v(x0, y0 + b, zf - b, -d, 0f, d, c, MAT_STONE, 0.88f), v(x0 + b, y0 + b, zf, -d, 0f, d, c, MAT_STONE, 0.88f), v(x0 + b, y1 - b, zf, -d, 0f, d, ct, MAT_STONE, 0.88f), v(x0, y1 - b, zf - b, -d, 0f, d, ct, MAT_STONE, 0.88f))
        quad(v(x1 - b, y0 + b, zf, d, 0f, d, c, MAT_STONE, 0.88f), v(x1, y0 + b, zf - b, d, 0f, d, c, MAT_STONE, 0.88f), v(x1, y1 - b, zf - b, d, 0f, d, ct, MAT_STONE, 0.88f), v(x1 - b, y1 - b, zf, d, 0f, d, ct, MAT_STONE, 0.88f))
        // corners
        tri(v(x0, y1 - b, zf - b, -0.577f, 0.577f, 0.577f, ct, MAT_STONE, 0.9f), v(x0 + b, y1 - b, zf, -0.577f, 0.577f, 0.577f, ct, MAT_STONE, 0.9f), v(x0 + b, y1, zf - b, -0.577f, 0.577f, 0.577f, ct, MAT_STONE, 0.9f))
        tri(v(x1 - b, y1 - b, zf, 0.577f, 0.577f, 0.577f, ct, MAT_STONE, 0.9f), v(x1, y1 - b, zf - b, 0.577f, 0.577f, 0.577f, ct, MAT_STONE, 0.9f), v(x1 - b, y1, zf - b, 0.577f, 0.577f, 0.577f, ct, MAT_STONE, 0.9f))
        tri(v(x0, y0 + b, zf - b, -0.577f, -0.577f, 0.577f, c, MAT_STONE, 0.75f), v(x0 + b, y0, zf - b, -0.577f, -0.577f, 0.577f, c, MAT_STONE, 0.75f), v(x0 + b, y0 + b, zf, -0.577f, -0.577f, 0.577f, c, MAT_STONE, 0.75f))
        tri(v(x1 - b, y0 + b, zf, 0.577f, -0.577f, 0.577f, c, MAT_STONE, 0.75f), v(x1 - b, y0, zf - b, 0.577f, -0.577f, 0.577f, c, MAT_STONE, 0.75f), v(x1, y0 + b, zf - b, 0.577f, -0.577f, 0.577f, c, MAT_STONE, 0.75f))
        if (!T.solid(level.t(x, y + 1))) quad(v(x0 + b, y1, zf - b, 0f, 1f, 0f, ct, MAT_STONE), v(x1 - b, y1, zf - b, 0f, 1f, 0f, ct, MAT_STONE), v(x1 - b, y1, zb, 0f, 1f, 0f, ct, MAT_STONE, 0.9f), v(x0 + b, y1, zb, 0f, 1f, 0f, ct, MAT_STONE, 0.9f))
        if (!T.solid(level.t(x - 1, y))) quad(v(x0, y0 + b, zb, -1f, 0f, 0f, c, MAT_STONE, 0.8f), v(x0, y0 + b, zf - b, -1f, 0f, 0f, c, MAT_STONE, 0.8f), v(x0, y1 - b, zf - b, -1f, 0f, 0f, ct, MAT_STONE, 0.8f), v(x0, y1 - b, zb, -1f, 0f, 0f, ct, MAT_STONE, 0.8f))
        if (!T.solid(level.t(x + 1, y))) quad(v(x1, y0 + b, zf - b, 1f, 0f, 0f, c, MAT_STONE, 0.8f), v(x1, y0 + b, zb, 1f, 0f, 0f, c, MAT_STONE, 0.8f), v(x1, y1 - b, zb, 1f, 0f, 0f, ct, MAT_STONE, 0.8f), v(x1, y1 - b, zf - b, 1f, 0f, 0f, ct, MAT_STONE, 0.8f))
        if (!T.solid(level.t(x, y - 1))) quad(v(x0 + b, y0, zb, 0f, -1f, 0f, c, MAT_STONE, 0.6f), v(x1 - b, y0, zb, 0f, -1f, 0f, c, MAT_STONE, 0.6f), v(x1 - b, y0, zf - b, 0f, -1f, 0f, c, MAT_STONE, 0.6f), v(x0 + b, y0, zf - b, 0f, -1f, 0f, c, MAT_STONE, 0.6f))
    }

    /** Front face continuing below row 0, so the slab never shows a floating bottom edge. */
    private fun footing(x: Int) {
        val L = deepTop.getOrElse(x - 1) { 1 } == 0; val R = deepTop.getOrElse(x + 1) { 1 } == 0
        val fx = x.toFloat(); val b = BEVEL
        val x0 = if (L) fx + b else fx; val x1 = if (R) fx + 1 - b else fx + 1f
        val yb = -FOOT
        quad(v(x0, yb, Z_FRONT, 0f, 0f, 1f, style.soilDeep, MAT_SOIL, 0.8f), v(x1, yb, Z_FRONT, 0f, 0f, 1f, style.soilDeep, MAT_SOIL, 0.8f), v(x1, 0f, Z_FRONT, 0f, 0f, 1f, soilColor(x1, 0f, x), MAT_SOIL), v(x0, 0f, Z_FRONT, 0f, 0f, 1f, soilColor(x0, 0f, x), MAT_SOIL))
        if (L) quad(v(fx, yb, Z_DEEP, -1f, 0f, 0f, style.soilDeep, MAT_SOIL, 0.7f), v(fx, yb, Z_FRONT - b, -1f, 0f, 0f, style.soilDeep, MAT_SOIL, 0.7f), v(fx, 0f, Z_FRONT - b, -1f, 0f, 0f, style.soilDeep, MAT_SOIL, 0.8f), v(fx, 0f, Z_DEEP, -1f, 0f, 0f, style.soilDeep, MAT_SOIL, 0.8f))
        if (R) quad(v(fx + 1f, yb, Z_FRONT - b, 1f, 0f, 0f, style.soilDeep, MAT_SOIL, 0.7f), v(fx + 1f, yb, Z_DEEP, 1f, 0f, 0f, style.soilDeep, MAT_SOIL, 0.7f), v(fx + 1f, 0f, Z_DEEP, 1f, 0f, 0f, style.soilDeep, MAT_SOIL, 0.8f), v(fx + 1f, 0f, Z_FRONT - b, 1f, 0f, 0f, style.soilDeep, MAT_SOIL, 0.8f))
        if (L) quad(v(fx, yb, Z_FRONT - b, -0.7f, 0f, 0.7f, style.soilDeep, MAT_SOIL, 0.75f), v(x0, yb, Z_FRONT, -0.7f, 0f, 0.7f, style.soilDeep, MAT_SOIL, 0.75f), v(x0, 0f, Z_FRONT, -0.7f, 0f, 0.7f, style.soilDeep, MAT_SOIL, 0.85f), v(fx, 0f, Z_FRONT - b, -0.7f, 0f, 0.7f, style.soilDeep, MAT_SOIL, 0.85f))
        if (R) quad(v(x1, yb, Z_FRONT, 0.7f, 0f, 0.7f, style.soilDeep, MAT_SOIL, 0.75f), v(fx + 1f, yb, Z_FRONT - b, 0.7f, 0f, 0.7f, style.soilDeep, MAT_SOIL, 0.75f), v(fx + 1f, 0f, Z_FRONT - b, 0.7f, 0f, 0.7f, style.soilDeep, MAT_SOIL, 0.85f), v(x1, 0f, Z_FRONT, 0.7f, 0f, 0.7f, style.soilDeep, MAT_SOIL, 0.85f))
    }

    // ------------------------------------------------------------------ helpers
    private fun drip(xw: Float): Float {
        if (style.drip <= 0f) return 0f
        val a = sin(xw * 3.1f) * 0.5f + sin(xw * 7.3f + 1.7f) * 0.35f + sin(xw * 1.3f + 0.4f) * 0.25f
        return style.drip * (0.55f + 0.45f * a).coerceIn(0f, 1.2f)
    }
    private fun vary(c: Int, xw: Float): Int { val k = sin(xw * 1.7f) * 0.5f + sin(xw * 4.3f + 2f) * 0.5f; return mix(c, if (k > 0) 0xFFFFFF else 0x000000, abs(k) * 0.07f) }

    companion object {
        const val CHUNK = 16
        const val Z_FRONT = 0.95f
        const val Z_SHALLOW = -1.45f
        const val Z_DEEP = -7.5f
        const val BEVEL = 0.13f
        const val CAP_RAISE = 0.05f
        const val CAP_OVERHANG = 0.10f
        const val FOOT = 5f
        const val STONE_BACK = -0.45f
        const val MAT_SOIL = 1f; const val MAT_CAP = 0.5f; const val MAT_STONE = 0.25f

        fun hash(x: Int, y: Int): Float { var h = x * 374761393 + y * 668265263; h = (h xor (h ushr 13)) * 1274126177; return ((h xor (h ushr 16)) and 0xFFFF) / 65535f }
        fun mix(a: Int, b: Int, k: Float): Int {
            val t = k.coerceIn(0f, 1f)
            val r = ((a shr 16) and 255) + (((b shr 16) and 255) - ((a shr 16) and 255)) * t
            val g = ((a shr 8) and 255) + (((b shr 8) and 255) - ((a shr 8) and 255)) * t
            val bl = (a and 255) + ((b and 255) - (a and 255)) * t
            return (r.toInt() shl 16) or (g.toInt() shl 8) or bl.toInt()
        }
        @Suppress("unused") fun len(x: Float, y: Float, z: Float) = sqrt(x * x + y * y + z * z)
    }
}
