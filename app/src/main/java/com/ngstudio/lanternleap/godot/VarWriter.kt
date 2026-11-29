package com.ngstudio.lanternleap.godot

import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Writes Godot 4 binary Variant serialization (the format of `var_to_bytes`), so GDScript can decode a whole
 * level with one native `bytes_to_var` call. Byte layout verified against Godot 4.7.2 (see docs §2).
 */
class VarWriter(initial: Int = 1 shl 16) {
    private var buf: ByteBuffer = ByteBuffer.allocate(initial).order(ByteOrder.LITTLE_ENDIAN)

    private fun ensure(n: Int) {
        if (buf.remaining() >= n) return
        var cap = buf.capacity() * 2
        while (cap - buf.position() < n) cap *= 2
        val nb = ByteBuffer.allocate(cap).order(ByteOrder.LITTLE_ENDIAN)
        buf.flip(); nb.put(buf); buf = nb
    }
    private fun u32(v: Int) { ensure(4); buf.putInt(v) }
    private fun pad(len: Int) { val p = (4 - (len and 3)) and 3; ensure(p); repeat(p) { buf.put(0) } }

    fun nil() = u32(T_NIL)
    fun bool(v: Boolean) { u32(T_BOOL); u32(if (v) 1 else 0) }
    fun int(v: Int) { u32(T_INT); u32(v) }
    fun float(v: Float) { u32(T_FLOAT); ensure(4); buf.putFloat(v) }
    fun string(s: String) {
        val b = s.toByteArray(Charsets.UTF_8)
        u32(T_STRING); u32(b.size); ensure(b.size); buf.put(b); pad(b.size)
    }
    fun bytes(b: ByteArray, len: Int = b.size) { u32(T_PACKED_BYTE); u32(len); ensure(len); buf.put(b, 0, len); pad(len) }
    fun ints(a: IntArray, len: Int = a.size) { u32(T_PACKED_INT32); u32(len); ensure(len * 4); for (i in 0 until len) buf.putInt(a[i]) }
    fun floats(a: FloatArray, len: Int = a.size) { u32(T_PACKED_FLOAT32); u32(len); ensure(len * 4); for (i in 0 until len) buf.putFloat(a[i]) }
    /** [a] holds x,y,z triples; [count] = number of vectors. */
    fun vec3s(a: FloatArray, count: Int = a.size / 3) { u32(T_PACKED_VEC3); u32(count); ensure(count * 12); for (i in 0 until count * 3) buf.putFloat(a[i]) }
    fun vec2s(a: FloatArray, count: Int = a.size / 2) { u32(T_PACKED_VEC2); u32(count); ensure(count * 8); for (i in 0 until count * 2) buf.putFloat(a[i]) }
    /** [a] holds r,g,b,a quadruples (0..1). */
    fun colors(a: FloatArray, count: Int = a.size / 4) { u32(T_PACKED_COLOR); u32(count); ensure(count * 16); for (i in 0 until count * 4) buf.putFloat(a[i]) }
    fun color(argb: Int) {
        u32(T_COLOR); ensure(16)
        buf.putFloat(((argb shr 16) and 255) / 255f); buf.putFloat(((argb shr 8) and 255) / 255f); buf.putFloat((argb and 255) / 255f); buf.putFloat(((argb ushr 24) and 255) / 255f)
    }

    /** Dictionary header; write exactly [count] key/value pairs after it. */
    fun dict(count: Int) { u32(T_DICT); u32(count) }
    /** Array header; write exactly [count] values after it. */
    fun array(count: Int) { u32(T_ARRAY); u32(count) }
    fun key(k: String) = string(k)

    fun toByteArray(): ByteArray { val out = ByteArray(buf.position()); System.arraycopy(buf.array(), 0, out, 0, out.size); return out }
    val size get() = buf.position()

    companion object {
        const val T_NIL = 0; const val T_BOOL = 1; const val T_INT = 2; const val T_FLOAT = 3; const val T_STRING = 4
        const val T_COLOR = 20; const val T_DICT = 27; const val T_ARRAY = 28
        const val T_PACKED_BYTE = 29; const val T_PACKED_INT32 = 30; const val T_PACKED_FLOAT32 = 32
        const val T_PACKED_VEC2 = 35; const val T_PACKED_VEC3 = 36; const val T_PACKED_COLOR = 37
    }
}

/** Builds a Godot Dictionary incrementally (values are written in insertion order). */
class DictBuilder {
    private val entries = ArrayList<Pair<String, (VarWriter) -> Unit>>()
    fun put(k: String, w: (VarWriter) -> Unit): DictBuilder { entries += k to w; return this }
    fun int(k: String, v: Int) = put(k) { it.int(v) }
    fun float(k: String, v: Float) = put(k) { it.float(v) }
    fun bool(k: String, v: Boolean) = put(k) { it.bool(v) }
    fun str(k: String, v: String) = put(k) { it.string(v) }
    fun color(k: String, argb: Int) = put(k) { it.color(argb) }
    fun floats(k: String, v: FloatArray) = put(k) { it.floats(v) }
    fun bytes(k: String, v: ByteArray) = put(k) { it.bytes(v) }
    fun dict(k: String, d: DictBuilder) = put(k) { d.writeTo(it) }
    fun writeTo(w: VarWriter) { w.dict(entries.size); for ((k, f) in entries) { w.key(k); f(w) } }
}
