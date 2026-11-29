package com.ngstudio.lanternleap.ui.screens

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ngstudio.lanternleap.R
import com.ngstudio.lanternleap.data.Save
import com.ngstudio.lanternleap.ui.Nav
import com.ngstudio.lanternleap.ui.Toast
import com.ngstudio.lanternleap.ui.components.GameButton
import com.ngstudio.lanternleap.ui.components.GameText
import com.ngstudio.lanternleap.ui.components.Icon
import com.ngstudio.lanternleap.ui.components.SkyBackground
import com.ngstudio.lanternleap.ui.theme.ui
import kotlin.math.roundToInt

/** Drag each control button to where your thumbs like it. Saved as fractions of the screen. */
@Composable
fun ControlsEditorScreen() {
    val defaults = floatArrayOf(0.085f, 0.86f, 0.19f, 0.86f, 0.915f, 0.86f, 0.80f, 0.70f, 0.905f, 0.58f)
    // older saves have 4 buttons (8 floats): FIRE starts at its default spot
    val pos = remember { mutableStateListOf(*(Save.ctlPositions?.let { if (it.size >= 10) it else it + defaults.copyOfRange(8, 10) } ?: defaults).toTypedArray()) }
    SkyBackground(hills = true) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val wPx = constraints.maxWidth.toFloat(); val hPx = constraints.maxHeight.toFloat()
            val density = LocalDensity.current
            val diameter = with(density) { (hPx * 0.19f * Save.controlScale).toDp() }
            val icons = listOf(R.drawable.ic_back, R.drawable.ic_play, R.drawable.ic_bolt, R.drawable.ic_star, R.drawable.ic_lantern)
            Column(Modifier.align(Alignment.TopCenter).padding(top = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                GameText("Drag the buttons where you like them", 24.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 10.dp)) {
                    GameButton("Reset", { for (i in defaults.indices) pos[i] = defaults[i] }, color = ui.accent, dark = ui.accentDark, height = 44.dp, textSize = 16.sp)
                    GameButton("Save", { Save.ctlPositions = pos.toFloatArray(); Save.saveSettings(); Toast.show("Controls saved!"); Nav.pop() }, height = 44.dp, textSize = 16.sp)
                    GameButton("Cancel", { Nav.pop() }, color = Color(0xFF9AA6B4), dark = Color(0xFF5A6470), height = 44.dp, textSize = 16.sp, sound = "UI_BACK")
                }
            }
            for (k in 0 until 5) {
                val d = if (k >= 3) diameter * 0.85f else diameter
                val dPx = with(density) { d.toPx() }
                Box(Modifier.offset { IntOffset((pos[k * 2] * wPx - dPx / 2).roundToInt(), (pos[k * 2 + 1] * hPx - dPx / 2).roundToInt()) }
                    .size(d).alpha(Save.controlOpacity.coerceAtLeast(0.5f))
                    .pointerInput(k) { detectDragGestures { ch, drag -> ch.consume(); pos[k * 2] = (pos[k * 2] + drag.x / wPx).coerceIn(0.04f, 0.96f); pos[k * 2 + 1] = (pos[k * 2 + 1] + drag.y / hPx).coerceIn(0.1f, 0.95f) } }
                    .drawBehind { drawCircle(Color(0x66FFFFFF)); drawCircle(Color.White, style = Stroke(4.dp.toPx())); drawCircle(Color(0x33000000), center = center + Offset(0f, 4f)) },
                    contentAlignment = Alignment.Center) { Icon(icons[k], d * 0.5f) }
            }
        }
    }
}
