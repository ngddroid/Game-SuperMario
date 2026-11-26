package com.ngstudio.lanternleap.core

/** Small, fast, deterministic PCG32 random generator. Same seed => same sequence on every device. */
class Pcg32(seed: Long, seq: Long = 0x14057B7EF767814FL) {
    private var state = 0L
    private val inc = (seq shl 1) or 1L

    init {
        nextInt(); state += seed; nextInt()
    }

    fun nextInt(): Int {
        val old = state
        state = old * 6364136223846793005L + inc
        val xorShifted = (((old ushr 18) xor old) ushr 27).toInt()
        val rot = (old ushr 59).toInt()
        return (xorShifted ushr rot) or (xorShifted shl ((-rot) and 31))
    }

    /** Uniform in [0, bound). */
    fun nextInt(bound: Int): Int {
        if (bound <= 1) return 0
        val r = nextInt().toLong() and 0xFFFFFFFFL
        return ((r * bound) ushr 32).toInt()
    }

    /** Uniform in [a, b] inclusive. */
    fun range(a: Int, b: Int): Int = if (b <= a) a else a + nextInt(b - a + 1)

    fun nextFloat(): Float = (nextInt() ushr 8) * (1f / 16777216f)
    fun range(a: Float, b: Float): Float = a + (b - a) * nextFloat()
    fun chance(p: Float): Boolean = nextFloat() < p
    fun sign(): Int = if (nextInt() and 1 == 0) -1 else 1
    fun <T> pick(list: List<T>): T = list[nextInt(list.size)]
    fun pick(arr: IntArray): Int = arr[nextInt(arr.size)]

    fun weighted(weights: FloatArray): Int {
        var total = 0f
        for (w in weights) total += maxOf(0f, w)
        if (total <= 0f) return 0
        var r = nextFloat() * total
        for (i in weights.indices) {
            r -= maxOf(0f, weights[i])
            if (r < 0f) return i
        }
        return weights.size - 1
    }

    companion object {
        fun mix(x: Long): Long {
            var z = x + -0x61c8864680b583ebL
            z = (z xor (z ushr 30)) * -0x40a7b892e31b1a47L
            z = (z xor (z ushr 27)) * -0x6b2fb644ecceee15L
            return z xor (z ushr 31)
        }
        fun forLevel(level: Int, salt: Long = 0L): Pcg32 = Pcg32(mix(level * 7919L + salt * 104729L + 0x5EEDL))
    }
}
