package com.ngstudio.lanternleap.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ngstudio.lanternleap.R
import com.ngstudio.lanternleap.data.Save
import com.ngstudio.lanternleap.data.Stickers
import com.ngstudio.lanternleap.level.Realm
import com.ngstudio.lanternleap.ui.Toast
import com.ngstudio.lanternleap.ui.components.BodyText
import com.ngstudio.lanternleap.ui.components.GameButton
import com.ngstudio.lanternleap.ui.components.GameText
import com.ngstudio.lanternleap.ui.components.Icon
import com.ngstudio.lanternleap.ui.theme.AudioBus
import com.ngstudio.lanternleap.ui.theme.ui

/** Sticker album page (F8): six die-cut stickers per realm, cut from the realm's own 3D scenery. */
@Composable
fun StickerAlbum() {
    var page by remember { mutableIntStateOf(0) }
    var claimTick by remember { mutableStateOf(0) }
    val realm = Realm.entries[page]
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            GameButton("◀", { page = (page + Stickers.PAGES - 1) % Stickers.PAGES; AudioBus.play("UI_TAP") }, height = 34.dp, textSize = 16.sp)
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                GameText(realm.title, 17.sp, ui.text, stroke = Color.Transparent, strokeWidth = 0f)
                BodyText("${Stickers.count(page)}/6 stickers · album ${Stickers.total()}/60", 11.sp, ui.textDim)
            }
            GameButton("▶", { page = (page + 1) % Stickers.PAGES; AudioBus.play("UI_TAP") }, height = 34.dp, textSize = 16.sp)
        }
        Spacer(Modifier.height(6.dp))
        for (row in 0 until 2) Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.SpaceEvenly) {
            for (c in 0 until 3) {
                val k = row * 3 + c
                Sticker(page, k, Stickers.earned(page, k), Modifier.weight(1f))
            }
        }
        val done = Stickers.pageDone(page); val claimed = remember(claimTick, page) { Stickers.claimed(page) }
        if (done && !claimed) GameButton("Claim +${Stickers.PAGE_REWARD} gems", {
            if (Stickers.claim(page)) { AudioBus.play("PURCHASE"); Toast.show("Page complete! +${Stickers.PAGE_REWARD} gems", R.drawable.ic_gem); claimTick++ }
        }, Modifier.fillMaxWidth(), icon = R.drawable.ic_gem, height = 38.dp, textSize = 15.sp, color = ui.accent, dark = ui.accentDark)
        else BodyText(if (claimed) "Page complete!" else "Fill the page to earn ${Stickers.PAGE_REWARD} gems.", 11.sp, if (claimed) ui.primary else ui.textDim, align = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }
}

private val GREY = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })

@Composable
private fun Sticker(realm: Int, k: Int, earned: Boolean, modifier: Modifier) {
    val kind = Stickers.kinds[k]
    Column(modifier.padding(2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(64.dp).rotate(if (earned) (k * 7 % 11 - 5).toFloat() else 0f), contentAlignment = Alignment.Center) {
            Image(painterResource(sceneRes(Realm.entries[realm])), null,
                Modifier.size(64.dp).clip(CircleShape).border(4.dp, if (earned) Color.White else Color(0xFFB8B8C0), CircleShape).alpha(if (earned) 1f else 0.55f),
                contentScale = ContentScale.Crop, colorFilter = if (earned) null else GREY)
            Box(Modifier.size(34.dp).clip(CircleShape).background(if (earned) Color(0xEEFFFFFF) else Color(0xAA2A2A34)), contentAlignment = Alignment.Center) {
                Icon(if (earned) kind.icon else R.drawable.ic_lock, 24.dp)
            }
        }
        BodyText(kind.name, 11.sp, ui.text, align = TextAlign.Center, bold = true)
        if (!earned) BodyText(kind.desc, 9.sp, ui.textDim, align = TextAlign.Center)
    }
}
