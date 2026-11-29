package com.ngstudio.lanternleap.godot

import com.ngstudio.lanternleap.data.Save

/**
 * 3D Character Showroom (F3): Godot renders the selected character on a stage behind the Compose store panel.
 * The Compose screen writes the view state; GDScript polls [state] every frame (godot/scripts/showroom.gd).
 */
object Showroom {
    @Volatile var yaw = 0f
    @Volatile var zoom = 1f
    @Volatile var pose = "cheer"
    @Volatile private var poseStart = 0L
    @Volatile private var version = 0
    @Volatile private var skinId = "explorer"
    @Volatile var active = false; private set
    private val st = FloatArray(6)
    private val POSES = listOf("cheer", "wave", "dance", "flip", "bow", "spin")

    fun enter(skin: String) { skinId = skin; version++; yaw = 0f; zoom = 1f; active = true; Godot3D.bridge?.command(GameSession.CMD_SHOWROOM) }
    fun show(skin: String) { skinId = skin; version++ }
    fun playPose(id: String) { pose = id; poseStart = System.nanoTime() }
    fun exit() { active = false; Godot3D.bridge?.command(GameSession.CMD_SHOWROOM_END) }

    /** Called by GDScript when it (re)builds the character. */
    fun blob(): ByteArray {
        val cfg = Save.runConfig(1, trySkin = skinId)
        val w = VarWriter(4096)
        DictBuilder().int("version", version).dict("look", LevelBlob.look(cfg)).int("pet", cfg.pet).writeTo(w)
        return w.toByteArray()
    }

    /** [version, yaw, zoom, pose index, seconds since the pose started (-1 = idle)] */
    fun state(): FloatArray {
        st[0] = version.toFloat(); st[1] = yaw; st[2] = zoom
        st[3] = POSES.indexOf(pose).coerceAtLeast(0).toFloat()
        val t = if (poseStart == 0L) -1f else (System.nanoTime() - poseStart) / 1e9f
        st[4] = if (t > 3.2f) -1f else t
        return st
    }
}
