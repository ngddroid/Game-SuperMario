package com.ngstudio.lanternleap.data

import android.content.Context
import android.util.AtomicFile
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File

/** Best-run ghosts per level (x, y, facing every 2 fixed steps), capped to the 300 most recent levels. */
object Ghosts {
    private lateinit var dir: File
    fun init(ctx: Context) { dir = File(ctx.filesDir, "save/ghosts").apply { mkdirs() } }

    class Ghost(val time: Float, val data: FloatArray)

    fun load(level: Int): Ghost? = try {
        val f = AtomicFile(File(dir, "L$level.bin"))
        f.openRead().use { raw ->
            val d = DataInputStream(raw.buffered())
            val t = d.readFloat(); val n = d.readInt()
            val arr = FloatArray(n) { d.readFloat() }
            Ghost(t, arr)
        }
    } catch (_: Exception) { null }

    fun saveIfBetter(level: Int, time: Float, data: FloatArray, len: Int) {
        try {
            val old = load(level)
            if (old != null && old.time <= time) return
            val f = AtomicFile(File(dir, "L$level.bin"))
            val out = f.startWrite()
            try {
                val d = DataOutputStream(out.buffered())
                d.writeFloat(time); d.writeInt(len)
                for (i in 0 until len) d.writeFloat(data[i])
                d.flush(); f.finishWrite(out)
            } catch (e: Exception) { f.failWrite(out) }
            val files = dir.listFiles() ?: return
            if (files.size > 300) files.sortedBy { it.lastModified() }.take(files.size - 300).forEach { it.delete() }
        } catch (_: Exception) { }
    }
}
