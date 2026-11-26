package com.ngstudio.lanternleap.audio

import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicLongArray

/**
 * Bounded lock-free multi-producer / single-consumer command ring (Vyukov sequence-number queue).
 * Commands are stored in parallel primitive arrays, so posting never allocates and never blocks:
 * when the ring is full the command is dropped and [offer] returns false.
 */
internal class CommandQueue(capacity: Int) {
    private val cap: Int
    private val mask: Int
    private val seq: AtomicLongArray
    private val tail = AtomicLong(0)
    private var head = 0L
    private val types: IntArray
    private val ints: IntArray
    private val fa: FloatArray
    private val fb: FloatArray
    private val fc: FloatArray

    init {
        var c = 2
        while (c < capacity) c = c shl 1
        cap = c
        mask = c - 1
        seq = AtomicLongArray(c)
        for (i in 0 until c) seq.set(i, i.toLong())
        types = IntArray(c); ints = IntArray(c); fa = FloatArray(c); fb = FloatArray(c); fc = FloatArray(c)
    }

    // Fields of the most recently polled command (consumer thread only).
    var type = 0; private set
    var arg = 0; private set
    var a = 0f; private set
    var b = 0f; private set
    var c = 0f; private set

    fun offer(type: Int, arg: Int, a: Float, b: Float, c: Float): Boolean {
        var pos = tail.get()
        while (true) {
            val idx = (pos and mask.toLong()).toInt()
            val s = seq.get(idx)
            val dif = s - pos
            if (dif == 0L) {
                if (tail.compareAndSet(pos, pos + 1)) {
                    types[idx] = type; ints[idx] = arg; fa[idx] = a; fb[idx] = b; fc[idx] = c
                    seq.set(idx, pos + 1)
                    return true
                }
                pos = tail.get()
            } else if (dif < 0L) {
                return false // full
            } else {
                pos = tail.get()
            }
        }
    }

    /** Consumer side: pops one command into [type]/[arg]/[a]/[b]/[c]; false if empty. */
    fun poll(): Boolean {
        val idx = (head and mask.toLong()).toInt()
        val s = seq.get(idx)
        if (s != head + 1) return false
        type = types[idx]; arg = ints[idx]; a = fa[idx]; b = fb[idx]; c = fc[idx]
        seq.set(idx, head + cap)
        head++
        return true
    }
}
