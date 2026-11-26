package com.ngstudio.lanternleap.render

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.opengl.GLES20
import android.opengl.GLUtils
import android.util.Log
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer
import kotlin.math.cos
import kotlin.math.sin

/** Pixels per tile used by the atlases. World units are tiles. */
const val PPT = 128f
const val PX = 1f / PPT

object Col {
    /** Pack a straight-alpha colour into a premultiplied ABGR float for the batch. */
    fun pack(r: Float, g: Float, b: Float, a: Float): Float {
        val ai = (a.coerceIn(0f, 1f) * 255f).toInt()
        val ri = (r.coerceIn(0f, 1f) * a.coerceIn(0f, 1f) * 255f).toInt()
        val gi = (g.coerceIn(0f, 1f) * a.coerceIn(0f, 1f) * 255f).toInt()
        val bi = (b.coerceIn(0f, 1f) * a.coerceIn(0f, 1f) * 255f).toInt()
        return Float.fromBits(((ai shl 24) or (bi shl 16) or (gi shl 8) or ri) and 0xFEFFFFFF.toInt())
    }
    /** Additive glow colour (alpha 0 in premultiplied space = pure additive). */
    fun add(r: Float, g: Float, b: Float, k: Float = 1f): Float {
        val ri = (r * k * 255f).toInt().coerceIn(0, 255); val gi = (g * k * 255f).toInt().coerceIn(0, 255); val bi = (b * k * 255f).toInt().coerceIn(0, 255)
        return Float.fromBits(((bi shl 16) or (gi shl 8) or ri) and 0xFEFFFFFF.toInt())
    }
    fun rgb(hex: Int, a: Float = 1f) = pack(((hex shr 16) and 255) / 255f, ((hex shr 8) and 255) / 255f, (hex and 255) / 255f, a)
    fun addHex(hex: Int, k: Float = 1f) = add(((hex shr 16) and 255) / 255f, ((hex shr 8) and 255) / 255f, (hex and 255) / 255f, k)
    val WHITE = pack(1f, 1f, 1f, 1f)
    fun white(a: Float) = pack(1f, 1f, 1f, a)
    fun gray(v: Float, a: Float = 1f) = pack(v, v, v, a)
    fun lerpHex(a: Int, b: Int, t: Float): Int {
        val tt = t.coerceIn(0f, 1f)
        fun ch(s: Int) = (((a shr s) and 255) + ((((b shr s) and 255) - ((a shr s) and 255)) * tt)).toInt()
        return (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
    }
}

class Shader(vs: String, fs: String) {
    val program: Int
    val uProj: Int
    val uTex: Int
    init {
        val v = compile(GLES20.GL_VERTEX_SHADER, vs)
        val f = compile(GLES20.GL_FRAGMENT_SHADER, fs)
        program = GLES20.glCreateProgram()
        GLES20.glAttachShader(program, v); GLES20.glAttachShader(program, f)
        GLES20.glBindAttribLocation(program, 0, "a_pos")
        GLES20.glBindAttribLocation(program, 1, "a_uv")
        GLES20.glBindAttribLocation(program, 2, "a_col")
        GLES20.glLinkProgram(program)
        val st = IntArray(1); GLES20.glGetProgramiv(program, GLES20.GL_LINK_STATUS, st, 0)
        if (st[0] == 0) Log.e("Lantern", "link: " + GLES20.glGetProgramInfoLog(program))
        uProj = GLES20.glGetUniformLocation(program, "u_proj")
        uTex = GLES20.glGetUniformLocation(program, "u_tex")
    }
    private fun compile(type: Int, src: String): Int {
        val s = GLES20.glCreateShader(type)
        GLES20.glShaderSource(s, src); GLES20.glCompileShader(s)
        val st = IntArray(1); GLES20.glGetShaderiv(s, GLES20.GL_COMPILE_STATUS, st, 0)
        if (st[0] == 0) Log.e("Lantern", "shader: " + GLES20.glGetShaderInfoLog(s))
        return s
    }
    companion object {
        const val VS = """
            uniform mat4 u_proj;
            attribute vec2 a_pos; attribute vec2 a_uv; attribute vec4 a_col;
            varying vec2 v_uv; varying vec4 v_col;
            void main() { v_uv = a_uv; v_col = a_col; gl_Position = u_proj * vec4(a_pos, 0.0, 1.0); }
        """
        const val FS = """
            precision mediump float;
            uniform sampler2D u_tex; varying vec2 v_uv; varying vec4 v_col;
            void main() { gl_FragColor = texture2D(u_tex, v_uv) * v_col; }
        """
    }
}

class Texture(val id: Int, val width: Int, val height: Int) {
    companion object {
        fun load(assets: AssetManager, path: String): Texture? = try {
            val opts = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888; inScaled = false }
            val bmp = assets.open(path).use { BitmapFactory.decodeStream(it, null, opts) } ?: return null
            val t = fromBitmap(bmp); bmp.recycle(); t
        } catch (e: Exception) { Log.e("Lantern", "texture $path", e); null }

        fun fromBitmap(bmp: Bitmap): Texture {
            val ids = IntArray(1); GLES20.glGenTextures(1, ids, 0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, ids[0])
            GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
            GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR_MIPMAP_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
            return Texture(ids[0], bmp.width, bmp.height)
        }
    }
    fun dispose() { GLES20.glDeleteTextures(1, intArrayOf(id), 0) }
}

/** A sub-image of an atlas. Sizes in pixels; pivot (px,py) from the top-left in pixels. */
class Region(val tex: Texture, val x: Int, val y: Int, val w: Int, val h: Int, val px: Float, val py: Float) {
    val u0 = x / tex.width.toFloat()
    val v0 = y / tex.height.toFloat()
    val u1 = (x + w) / tex.width.toFloat()
    val v1 = (y + h) / tex.height.toFloat()
    val wt get() = w * PX
    val ht get() = h * PX
}

class Atlas(val tex: Texture, val regions: Map<String, Region>) {
    operator fun get(name: String): Region? = regions[name]
    companion object {
        fun load(assets: AssetManager, name: String): Atlas? {
            val tex = Texture.load(assets, "atlas/$name.webp") ?: return null
            val map = HashMap<String, Region>()
            assets.open("atlas/$name.txt").bufferedReader().useLines { lines ->
                for (line in lines) {
                    val p = line.trim().split(' ')
                    if (p.size < 7) continue
                    map[p[0]] = Region(tex, p[1].toInt(), p[2].toInt(), p[3].toInt(), p[4].toInt(), p[5].toFloat(), p[6].toFloat())
                }
            }
            return Atlas(tex, map)
        }
    }
}

/**
 * Dynamic triangle batcher: one shader, premultiplied alpha, texture switches flush.
 * Vertex = x, y, u, v, packedColor (5 floats).
 */
class Batch(private val maxVerts: Int = 12000) {
    private val shader = Shader(Shader.VS, Shader.FS)
    private val verts = FloatArray(maxVerts * 5)
    private val idx = ShortArray(maxVerts * 3)
    private val vbuf: FloatBuffer = ByteBuffer.allocateDirect(verts.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
    private val ibuf: ShortBuffer = ByteBuffer.allocateDirect(idx.size * 2).order(ByteOrder.nativeOrder()).asShortBuffer()
    private var vi = 0      // floats written
    private var ii = 0      // indices written
    private var vcount = 0
    private var tex: Texture? = null
    private val proj = FloatArray(16)
    private val vbo = IntArray(2)
    var drawCalls = 0; private set
    var whiteRegion: Region? = null

    init {
        GLES20.glGenBuffers(2, vbo, 0)
    }

    fun ortho(l: Float, r: Float, b: Float, t: Float) {
        flush()
        java.util.Arrays.fill(proj, 0f)
        proj[0] = 2f / (r - l); proj[5] = 2f / (t - b); proj[10] = -1f
        proj[12] = -(r + l) / (r - l); proj[13] = -(t + b) / (t - b); proj[15] = 1f
        GLES20.glUseProgram(shader.program)
        GLES20.glUniformMatrix4fv(shader.uProj, 1, false, proj, 0)
    }

    fun beginFrame() {
        drawCalls = 0
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_ONE, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glUseProgram(shader.program)
        GLES20.glUniform1i(shader.uTex, 0)
    }

    private fun use(t: Texture, nv: Int, ni: Int) {
        if (tex !== t) { flush(); tex = t }
        if (vcount + nv > maxVerts || ii + ni > idx.size) flush()
    }

    fun flush() {
        if (ii == 0 || tex == null) { vi = 0; ii = 0; vcount = 0; return }
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, tex!!.id)
        vbuf.clear(); vbuf.put(verts, 0, vi); vbuf.flip()
        ibuf.clear(); ibuf.put(idx, 0, ii); ibuf.flip()
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vbo[0])
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, vi * 4, vbuf, GLES20.GL_STREAM_DRAW)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, vbo[1])
        GLES20.glBufferData(GLES20.GL_ELEMENT_ARRAY_BUFFER, ii * 2, ibuf, GLES20.GL_STREAM_DRAW)
        GLES20.glEnableVertexAttribArray(0); GLES20.glEnableVertexAttribArray(1); GLES20.glEnableVertexAttribArray(2)
        GLES20.glVertexAttribPointer(0, 2, GLES20.GL_FLOAT, false, 20, 0)
        GLES20.glVertexAttribPointer(1, 2, GLES20.GL_FLOAT, false, 20, 8)
        GLES20.glVertexAttribPointer(2, 4, GLES20.GL_UNSIGNED_BYTE, true, 20, 16)
        GLES20.glDrawElements(GLES20.GL_TRIANGLES, ii, GLES20.GL_UNSIGNED_SHORT, 0)
        drawCalls++
        vi = 0; ii = 0; vcount = 0
    }

    private fun vert(x: Float, y: Float, u: Float, v: Float, c: Float) {
        verts[vi++] = x; verts[vi++] = y; verts[vi++] = u; verts[vi++] = v; verts[vi++] = c
    }

    private fun quadIdx() {
        val b = vcount.toShort()
        idx[ii++] = b; idx[ii++] = (vcount + 1).toShort(); idx[ii++] = (vcount + 2).toShort()
        idx[ii++] = b; idx[ii++] = (vcount + 2).toShort(); idx[ii++] = (vcount + 3).toShort()
        vcount += 4
    }

    /**
     * Draw a region with its pivot at (x, y) in world units. scale multiplies the native size
     * (1 px = 1/128 tile). rot in radians counter-clockwise. flipX mirrors around the pivot.
     */
    fun draw(r: Region, x: Float, y: Float, scaleX: Float = 1f, scaleY: Float = 1f, rot: Float = 0f, color: Float = Col.WHITE, flipX: Boolean = false, pxScale: Float = PX) {
        use(r.tex, 4, 6)
        val sx = scaleX * pxScale; val sy = scaleY * pxScale
        // local corners relative to pivot (y up)
        var lx0 = -r.px; var lx1 = r.w - r.px
        val ly1 = r.py; val ly0 = r.py - r.h
        if (flipX) { val t = -lx0; lx0 = -lx1; lx1 = t }
        val ax0 = lx0 * sx; val ax1 = lx1 * sx; val ay0 = ly0 * sy; val ay1 = ly1 * sy
        val u0 = if (flipX) r.u1 else r.u0; val u1 = if (flipX) r.u0 else r.u1
        if (rot == 0f) {
            vert(x + ax0, y + ay0, u0, r.v1, color)
            vert(x + ax1, y + ay0, u1, r.v1, color)
            vert(x + ax1, y + ay1, u1, r.v0, color)
            vert(x + ax0, y + ay1, u0, r.v0, color)
        } else {
            val c = cos(rot); val s = sin(rot)
            vert(x + ax0 * c - ay0 * s, y + ax0 * s + ay0 * c, u0, r.v1, color)
            vert(x + ax1 * c - ay0 * s, y + ax1 * s + ay0 * c, u1, r.v1, color)
            vert(x + ax1 * c - ay1 * s, y + ax1 * s + ay1 * c, u1, r.v0, color)
            vert(x + ax0 * c - ay1 * s, y + ax0 * s + ay1 * c, u0, r.v0, color)
        }
        quadIdx()
    }

    /** Stretch a region into the axis-aligned rectangle (x0,y0)-(x1,y1). */
    fun rect(r: Region, x0: Float, y0: Float, x1: Float, y1: Float, color: Float = Col.WHITE, flipX: Boolean = false) {
        use(r.tex, 4, 6)
        val u0 = if (flipX) r.u1 else r.u0; val u1 = if (flipX) r.u0 else r.u1
        vert(x0, y0, u0, r.v1, color); vert(x1, y0, u1, r.v1, color); vert(x1, y1, u1, r.v0, color); vert(x0, y1, u0, r.v0, color)
        quadIdx()
    }

    /** Vertical gradient rectangle using the white texel. */
    fun gradient(x0: Float, y0: Float, x1: Float, y1: Float, bottom: Float, top: Float) {
        val r = whiteRegion ?: return
        use(r.tex, 4, 6)
        val u = (r.u0 + r.u1) / 2; val v = (r.v0 + r.v1) / 2
        vert(x0, y0, u, v, bottom); vert(x1, y0, u, v, bottom); vert(x1, y1, u, v, top); vert(x0, y1, u, v, top)
        quadIdx()
    }

    fun solid(x0: Float, y0: Float, x1: Float, y1: Float, color: Float) = gradient(x0, y0, x1, y1, color, color)

    /** A triangle strip (pairs of top/bottom points) filled with per-vertex colour, using the white texel. */
    fun strip(xs: FloatArray, ysTop: FloatArray, ysBottom: FloatArray, n: Int, topColor: Float, bottomColor: Float) {
        val r = whiteRegion ?: return
        if (n < 2) return
        use(r.tex, n * 2, (n - 1) * 6)
        val u = (r.u0 + r.u1) / 2; val v = (r.v0 + r.v1) / 2
        val base = vcount
        for (i in 0 until n) { vert(xs[i], ysTop[i], u, v, topColor); vert(xs[i], ysBottom[i], u, v, bottomColor) }
        for (i in 0 until n - 1) {
            val a = (base + i * 2).toShort(); val b = (base + i * 2 + 1).toShort(); val c = (base + i * 2 + 2).toShort(); val d = (base + i * 2 + 3).toShort()
            idx[ii++] = a; idx[ii++] = b; idx[ii++] = c
            idx[ii++] = b; idx[ii++] = d; idx[ii++] = c
        }
        vcount += n * 2
    }

    /** A textured ribbon through points (used for the scarf and trails). */
    fun ribbon(px: FloatArray, py: FloatArray, n: Int, widthStart: Float, widthEnd: Float, color: Float, colorEnd: Float) {
        val r = whiteRegion ?: return
        if (n < 2) return
        use(r.tex, n * 2, (n - 1) * 6)
        val u = (r.u0 + r.u1) / 2; val v = (r.v0 + r.v1) / 2
        val base = vcount
        for (i in 0 until n) {
            val i0 = if (i == 0) 0 else i - 1; val i1 = if (i == n - 1) n - 1 else i + 1
            var dx = px[i1] - px[i0]; var dy = py[i1] - py[i0]
            val len = kotlin.math.sqrt(dx * dx + dy * dy).coerceAtLeast(1e-4f); dx /= len; dy /= len
            val t = i / (n - 1f)
            val w = (widthStart + (widthEnd - widthStart) * t) * 0.5f
            val c = if (t < 0.5f) color else colorEnd
            vert(px[i] - dy * w, py[i] + dx * w, u, v, c); vert(px[i] + dy * w, py[i] - dx * w, u, v, c)
        }
        for (i in 0 until n - 1) {
            val a = (base + i * 2).toShort(); val b = (base + i * 2 + 1).toShort(); val c = (base + i * 2 + 2).toShort(); val d = (base + i * 2 + 3).toShort()
            idx[ii++] = a; idx[ii++] = b; idx[ii++] = c
            idx[ii++] = b; idx[ii++] = d; idx[ii++] = c
        }
        vcount += n * 2
    }
}
