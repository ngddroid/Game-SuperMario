package com.ngstudio.lanternleap.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ngstudio.lanternleap.R
import com.ngstudio.lanternleap.data.Animals
import com.ngstudio.lanternleap.data.Catalog
import com.ngstudio.lanternleap.data.Save
import com.ngstudio.lanternleap.godot.Godot3D
import com.ngstudio.lanternleap.godot.Showroom
import com.ngstudio.lanternleap.ui.Nav
import com.ngstudio.lanternleap.ui.components.BodyText
import com.ngstudio.lanternleap.ui.components.GameButton
import com.ngstudio.lanternleap.ui.components.GameText
import com.ngstudio.lanternleap.ui.components.Icon
import com.ngstudio.lanternleap.ui.components.Panel
import com.ngstudio.lanternleap.ui.components.RoundIconButton
import com.ngstudio.lanternleap.ui.components.bob
import com.ngstudio.lanternleap.ui.theme.AudioBus
import com.ngstudio.lanternleap.ui.theme.ui

private class CharEntry(val id: String, val name: String, val preview: Int)

private fun ownedCharacters(): List<CharEntry> {
    val out = ArrayList<CharEntry>()
    for (s in Catalog.skins) if (s.price == 0 || Save.owns("skin:${s.id}")) out += CharEntry(s.id, s.name, s.preview)
    for (a in Animals.list) if (Save.owns("skin:an_${a.id}")) out += CharEntry("an_${a.id}", a.name, a.preview)
    return out
}

private val POSE_NAMES = mapOf("cheer" to "Cheer", "wave" to "Wave", "dance" to "Dance", "bow" to "Bow", "flip" to "Flip", "spin" to "Spin")

/** 3D Character Showroom (F3) + victory poses (F4). Godot draws the stage under this transparent screen. */
@Composable
fun ShowroomScreen() {
    val live = remember { Godot3D.ready && !Godot3D.failed }
    val chars = remember { ownedCharacters() }
    var sel by remember { mutableStateOf(Save.skin) }
    var zoom by remember { mutableStateOf(1f) }
    DisposableEffect(Unit) {
        if (live) { Showroom.enter(Save.skin); Godot3D.gameVisible = true }
        onDispose { if (live) { Showroom.exit(); Godot3D.gameVisible = false } }
    }
    val entry = chars.firstOrNull { it.id == sel } ?: CharEntry(sel, "Rufi", R.drawable.skin_explorer)
    Box(Modifier.fillMaxSize().background(if (live) Color.Transparent else ui.bgBottom)) {
        // drag anywhere on the stage to turn the character
        Box(Modifier.fillMaxHeight().fillMaxWidth(0.58f).pointerInput(Unit) {
            detectDragGestures { _, d -> Showroom.yaw += d.x * 0.011f }
        }) {
            if (!live) Icon(entry.preview, 260.dp, Modifier.align(Alignment.Center).bob(6.dp))
            BodyText(if (live) "Drag to turn" else "3D view is starting…", 12.sp, Color.White, align = TextAlign.Center,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 14.dp).alpha(0.85f))
        }
        Row(Modifier.windowInsetsPadding(WindowInsets.displayCutout).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            RoundIconButton(R.drawable.ic_back, { Nav.pop() }, sound = "UI_BACK")
            Spacer(Modifier.width(10.dp)); GameText("Showroom", 26.sp)
        }
        Panel(Modifier.align(Alignment.CenterEnd).windowInsetsPadding(WindowInsets.displayCutout).padding(10.dp).width(380.dp).fillMaxHeight(), title = entry.name) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BodyText("Zoom", 13.sp, ui.textDim)
                GameButton("−", { zoom = (zoom - 0.2f).coerceAtLeast(0.6f); Showroom.zoom = zoom }, height = 34.dp, textSize = 18.sp)
                GameButton("+", { zoom = (zoom + 0.2f).coerceAtMost(1.8f); Showroom.zoom = zoom }, height = 34.dp, textSize = 18.sp)
                Spacer(Modifier.weight(1f))
                if (sel != Save.skin) GameButton("Equip", { Save.equipSkin(sel); AudioBus.play("PURCHASE") }, height = 34.dp, textSize = 15.sp, color = ui.accent, dark = ui.accentDark)
                else BodyText("Equipped", 13.sp, ui.primary, bold = true)
            }
            Spacer(Modifier.height(8.dp))
            GameText("Victory pose", 16.sp, ui.text, stroke = Color.Transparent, strokeWidth = 0f)
            for (row in Save.poses.chunked(3)) Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for ((id, need) in row) {
                    val open = Save.poseUnlocked(id)
                    val on = Save.victoryPose == id
                    GameButton(if (open) POSE_NAMES[id] ?: id else "Lv $need+", {
                        if (open) { Save.equipPose(id); Showroom.playPose(id) } else com.ngstudio.lanternleap.ui.Toast.show("Clear $need levels to unlock ${POSE_NAMES[id]}")
                    }, Modifier.weight(1f), height = 34.dp, textSize = 13.sp,
                        color = if (on) ui.accent else if (open) ui.primary else Color(0xFF9AA6B4), dark = if (on) ui.accentDark else if (open) ui.primaryDark else Color(0xFF5A6470))
                }
            }
            BodyText("Your pose plays when you light the Sky Lantern.", 11.sp, ui.textDim)
            Spacer(Modifier.height(8.dp))
            GameText("Characters", 16.sp, ui.text, stroke = Color.Transparent, strokeWidth = 0f)
            LazyRow(Modifier.fillMaxWidth().height(92.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(chars, key = { it.id }) { c ->
                    Box(Modifier.size(80.dp, 90.dp).clip(RoundedCornerShape(14.dp))
                        .background(if (c.id == sel) ui.accent.copy(alpha = 0.55f) else Color(0x33000000))
                        .clickable { sel = c.id; Showroom.show(c.id); AudioBus.play("UI_TAP") }, contentAlignment = Alignment.Center) {
                        Icon(c.preview, 76.dp)
                    }
                }
            }
        }
    }
}
