package com.ngstudio.lanternleap.godot

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import java.io.File

/**
 * Photo mode (F5): orbit camera, zoom and filters over a paused level; Godot renders the shot and hands the PNG
 * back, Kotlin saves it to the Gallery (Pictures/Lantern Leap; no permission needed on Android 10+).
 */
object PhotoMode {
    @Volatile var yaw = 0f
    @Volatile var pitch = 0f
    @Volatile var zoom = 1f
    @Volatile var filter = 0
    @Volatile private var shots = 0
    @Volatile var active = false; private set
    var onSaved: ((Boolean) -> Unit)? = null
    lateinit var appContext: Context
    private val st = FloatArray(6)

    val FILTERS = listOf("Normal", "Golden", "Frost", "Vintage", "Mono", "Dream")

    fun enter() { yaw = 0f; pitch = 0f; zoom = 1f; filter = 0; active = true; Godot3D.bridge?.command(GameSession.CMD_PHOTO) }
    fun exit() { active = false; Godot3D.bridge?.command(GameSession.CMD_PHOTO_END) }
    fun capture() { shots++ }

    /** [yaw, pitch, zoom, filter, shot counter] */
    fun state(): FloatArray { st[0] = yaw; st[1] = pitch; st[2] = zoom; st[3] = filter.toFloat(); st[4] = shots.toFloat(); return st }

    /** Called by GDScript (render thread) with the PNG bytes; saving happens off that thread. */
    fun save(png: ByteArray) {
        Thread {
            val ok = try { write(png) } catch (e: Exception) { Log.e("Lantern3D", "photo", e); false }
            android.os.Handler(android.os.Looper.getMainLooper()).post { onSaved?.invoke(ok) }
        }.start()
    }

    private fun write(png: ByteArray): Boolean {
        val name = "LanternLeap_${System.currentTimeMillis()}.png"
        if (Build.VERSION.SDK_INT >= 29) {
            val cr = appContext.contentResolver
            val v = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, name)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Lantern Leap")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val uri = cr.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v) ?: return false
            cr.openOutputStream(uri)?.use { it.write(png) } ?: return false
            v.clear(); v.put(MediaStore.Images.Media.IS_PENDING, 0)
            cr.update(uri, v, null, null)
            return true
        }
        val dir = appContext.getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: return false
        File(dir, name).writeBytes(png)
        return true
    }
}
