package com.ngstudio.lanternleap.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ngstudio.lanternleap.R
import com.ngstudio.lanternleap.data.Catalog
import com.ngstudio.lanternleap.data.Currency
import com.ngstudio.lanternleap.data.Save
import com.ngstudio.lanternleap.data.WeaponDef
import com.ngstudio.lanternleap.data.Weapons
import androidx.compose.ui.draw.alpha
import com.ngstudio.lanternleap.ui.Toast
import com.ngstudio.lanternleap.ui.components.softGloss
import com.ngstudio.lanternleap.ui.components.BodyText
import com.ngstudio.lanternleap.ui.components.GameButton
import com.ngstudio.lanternleap.ui.components.GameText
import com.ngstudio.lanternleap.ui.components.Icon
import com.ngstudio.lanternleap.ui.components.bob
import com.ngstudio.lanternleap.ui.components.darker
import com.ngstudio.lanternleap.ui.components.lighter
import com.ngstudio.lanternleap.ui.theme.AudioBus
import com.ngstudio.lanternleap.ui.theme.UiTheme
import com.ngstudio.lanternleap.ui.theme.ui

private fun buy(key: String, cur: Currency, price: Int, name: String): Boolean {
    if (Save.spend(cur, price)) {
        Save.grant(key); AudioBus.play("PURCHASE"); Toast.show("$name unlocked!", R.drawable.ic_gift)
        com.ngstudio.lanternleap.analytics.Analytics.purchase(key.substringBefore(':'), key, cur.name, price)
        return true
    }
    AudioBus.play("DENIED"); Toast.show(if (cur == Currency.COINS) "Not enough coins" else "Not enough gems", if (cur == Currency.COINS) R.drawable.ic_coin else R.drawable.ic_gem); return false
}

@Composable
private fun ItemCard(width: Int = 150, highlight: Boolean = false, content: @Composable () -> Unit) {
    val th = ui
    Box(Modifier.width(width.dp).fillMaxHeight().drawBehind {
        val r = CornerRadius(20.dp.toPx())
        drawRoundRect(Color(0x45000000), Offset(0f, 4.dp.toPx()), size, r)
        drawRoundRect(Brush.verticalGradient(listOf(th.panel, th.panelDark)), cornerRadius = r)
        softGloss(th.dark, 5.dp.toPx(), 3.dp.toPx(), size.height * 0.2f, 14.dp.toPx())
        drawRoundRect(if (highlight) th.accent else th.panelBorder, cornerRadius = r, style = Stroke((if (highlight) 4 else 3).dp.toPx()))
    }.padding(8.dp)) { content() }
}

@Composable
private fun PriceButton(cur: Currency, price: Int, onClick: () -> Unit) =
    GameButton(if (price == 0) "Free" else "%,d".format(price), onClick, Modifier.fillMaxWidth(), icon = if (cur == Currency.COINS) R.drawable.ic_coin else R.drawable.ic_gem, height = 40.dp, textSize = 16.sp, iconSize = 22.dp, color = ui.accent, dark = ui.accentDark)

private fun ownsChar(id: String) = Save.owns("skin:$id")

@Composable
private fun CharacterCard(key: String, name: String, preview: Int, badge: String?, badgeColor: Long, price: Int, cur: Currency, secret: Boolean = false) {
    val own = Save.owns("skin:$key") || price == 0
    val eq = Save.skin == key
    ItemCard(132, eq) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopEnd) {
                Icon(preview, if (own) 100.dp else 88.dp, if (eq) Modifier.align(Alignment.Center).bob(4.dp) else Modifier.align(Alignment.Center))
                if (badge != null) Box(Modifier.drawBehind { drawRoundRect(Color(badgeColor), cornerRadius = CornerRadius(8.dp.toPx())) }.padding(horizontal = 6.dp, vertical = 1.dp)) {
                    GameText(badge, 10.sp, strokeWidth = 2.5f, maxLines = 1)
                }
            }
            GameText(name, 13.sp, ui.text, stroke = Color.Transparent, strokeWidth = 0f, maxLines = 1)
            Spacer(Modifier.weight(1f))
            when {
                eq -> GameText("Equipped", 14.sp, ui.primary, stroke = Color.Transparent, strokeWidth = 0f)
                own -> GameButton("Equip", { Save.equipSkin(key) }, Modifier.fillMaxWidth(), height = 38.dp, textSize = 15.sp)
                else -> {
                    if (secret) BodyText("Found in boss levels", 11.sp, ui.textDim, align = TextAlign.Center)
                    else PriceButton(cur, price) { if (buy("skin:$key", cur, price, name)) Save.equipSkin(key) }
                    GameButton("Try", { com.ngstudio.lanternleap.ui.Nav.push(com.ngstudio.lanternleap.ui.Screen.Game(com.ngstudio.lanternleap.ui.GameRequest(com.ngstudio.lanternleap.game.Mode.CAMPAIGN, Save.nextLevel(), trySkin = key))) },
                        Modifier.fillMaxWidth().padding(top = 4.dp), height = 30.dp, textSize = 13.sp, color = Color(0xFF9AA6B4), dark = Color(0xFF5A6470))
                }
            }
        }
    }
}

@Composable
fun StoreTab() {
    var tab by remember { mutableIntStateOf(7) }   // open on Blasters
    val tabs = listOf("Skins" to R.drawable.ic_profile, "Animals" to R.drawable.ic_paw, "Pets" to R.drawable.ic_heart, "Trails" to R.drawable.ic_bolt,
        "Boosters" to R.drawable.ic_gift, "Upgrades" to R.drawable.ic_rocket, "Themes" to R.drawable.ic_palette, "Blasters" to R.drawable.weapon_pop)
    val order = listOf(7, 0, 1, 2, 3, 4, 5, 6)   // the Blasters tab sits up front
    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
        Row(Modifier.fillMaxWidth().horizontalScroll(androidx.compose.foundation.rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            GameButton("3D Showroom", { com.ngstudio.lanternleap.ui.Nav.push(com.ngstudio.lanternleap.ui.Screen.Showroom) }, height = 38.dp, textSize = 14.sp, icon = R.drawable.ic_star, iconSize = 20.dp, color = ui.primary, dark = ui.primaryDark)
            order.forEach { i -> val (label, icon) = tabs[i]
                GameButton(label, { tab = i }, height = 38.dp, textSize = 14.sp, icon = icon, iconSize = 20.dp,
                    color = if (tab == i) ui.accent else ui.panelDark, dark = if (tab == i) ui.accentDark else ui.panelBorder)
            }
        }
        Spacer(Modifier.height(6.dp))
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (tab == 6) { ThemesCollection(); return@Box }
            if (tab == 7) { ZapperShelf(); return@Box }
            LazyRow(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(10.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 2.dp, horizontal = 2.dp)) {
                when (tab) {
                    0 -> items(Catalog.skins, key = { it.id }) { s -> CharacterCard(s.id, s.name, s.preview, null, 0, s.price, s.currency) }
                    1 -> {
                        if (com.ngstudio.lanternleap.data.Animals.list.isEmpty()) item { ItemCard(260) { BodyText("New animal friends are on their way!", 15.sp, align = TextAlign.Center) } }
                        items(com.ngstudio.lanternleap.data.Animals.list, key = { it.id }) { a -> CharacterCard("an_" + a.id, a.name, a.preview, a.rarityName, a.rarityColor, a.price, a.currency, a.secret) }
                    }
                2 -> items(Catalog.pets, key = { it.id }) { p ->
                    val own = Save.owns("pet:${p.id}"); val eq = Save.pet == p.id
                    ItemCard(170, eq) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxSize()) {
                            Icon(p.preview, 100.dp, Modifier.bob(6.dp, 900))
                            GameText(p.name, 16.sp, ui.text, stroke = Color.Transparent, strokeWidth = 0f)
                            BodyText(p.perk, 12.sp, ui.textDim, align = TextAlign.Center)
                            Spacer(Modifier.weight(1f))
                            when {
                                own -> GameButton(if (eq) "Unequip" else "Equip", { Save.equipPet(p.id) }, Modifier.fillMaxWidth(), height = 40.dp, textSize = 16.sp, color = if (eq) Color(0xFF9AA6B4) else ui.primary, dark = if (eq) Color(0xFF5A6470) else ui.primaryDark)
                                else -> PriceButton(p.currency, p.price) { if (buy("pet:${p.id}", p.currency, p.price, p.name)) Save.equipPet(p.id) }
                            }
                        }
                    }
                }
                3 -> items(Catalog.trails, key = { it.id }) { t ->
                    val own = Save.owns("trail:${t.id}"); val eq = Save.trail == t.id
                    ItemCard(150, eq) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxSize()) {
                            Canvas(Modifier.size(110.dp, 90.dp)) {
                                for (k in 0 until 12) { val f = k / 12f; drawCircle(Color(t.color).copy(alpha = 1f - f), radius = (14 - k).dp.toPx().coerceAtLeast(2f), center = Offset(size.width * (0.85f - f * 0.75f), size.height * (0.5f + kotlin.math.sin(f * 6f) * 0.25f))) }
                            }
                            GameText(t.name, 16.sp, ui.text, stroke = Color.Transparent, strokeWidth = 0f)
                            Spacer(Modifier.weight(1f))
                            when {
                                own -> GameButton(if (eq) "Unequip" else "Equip", { Save.equipTrail(t.id) }, Modifier.fillMaxWidth(), height = 40.dp, textSize = 16.sp, color = if (eq) Color(0xFF9AA6B4) else ui.primary, dark = if (eq) Color(0xFF5A6470) else ui.primaryDark)
                                else -> PriceButton(t.currency, t.price) { if (buy("trail:${t.id}", t.currency, t.price, t.name)) Save.equipTrail(t.id) }
                            }
                        }
                    }
                }
                4 -> items(Catalog.boosters, key = { it.id }) { b ->
                    ItemCard(170) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxSize()) {
                            Box { Icon(b.icon, 84.dp, Modifier.bob(4.dp)); GameText("x${Save.boosterCount(b.id)}", 18.sp, modifier = Modifier.align(Alignment.BottomEnd)) }
                            GameText(b.name, 16.sp, ui.text, stroke = Color.Transparent, strokeWidth = 0f)
                            BodyText(b.desc, 12.sp, ui.textDim, align = TextAlign.Center)
                            Spacer(Modifier.weight(1f))
                            PriceButton(Currency.COINS, b.price) { if (Save.spend(Currency.COINS, b.price)) { Save.addBooster(b.id); AudioBus.play("PURCHASE"); Toast.show("+1 ${b.name}", b.icon) } else { AudioBus.play("DENIED"); Toast.show("Not enough coins", R.drawable.ic_coin) } }
                        }
                    }
                }
                else -> items(Catalog.upgrades, key = { it.id }) { u ->
                    val lvl = Save.upgradeLevel(u.id); val maxed = lvl >= u.prices.size
                    ItemCard(190) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxSize()) {
                            Icon(u.icon, 76.dp, Modifier.bob(4.dp))
                            GameText(u.name, 16.sp, ui.text, stroke = Color.Transparent, strokeWidth = 0f)
                            BodyText(u.desc, 12.sp, ui.textDim, align = TextAlign.Center)
                            Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) { val pipEmpty = if (ui.dark) Color(0x30FFFFFF) else Color(0x40000000); val pipEdge = if (ui.dark) Color(0x66FFFFFF) else Color(0x33000000)
                                for (k in 0 until u.prices.size) Box(Modifier.size(width = 22.dp, height = 10.dp).drawBehind { val cr = CornerRadius(5.dp.toPx()); drawRoundRect(if (k < lvl) Color(0xFF5BD14A) else pipEmpty, cornerRadius = cr); drawRoundRect(if (k < lvl) Color(0xFF2E8A2A) else pipEdge, cornerRadius = cr, style = Stroke(1.5.dp.toPx())) }) }
                            Spacer(Modifier.weight(1f))
                            if (maxed) GameText("MAX", 18.sp, ui.primary, stroke = Color.Transparent, strokeWidth = 0f)
                            else PriceButton(Currency.COINS, u.prices[lvl]) { if (Save.spend(Currency.COINS, u.prices[lvl])) { Save.setUpgrade(u.id, lvl + 1); AudioBus.play("PURCHASE"); Toast.show("${u.name} upgraded!", u.icon) } else { AudioBus.play("DENIED"); Toast.show("Not enough coins", R.drawable.ic_coin) } }
                        }
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun ThemeSwatch(id: String, modifier: Modifier = Modifier, locked: Boolean = false) {
    val th = UiTheme.byId(id)
    Canvas(modifier) {
        val r = CornerRadius(14.dp.toPx())
        drawRoundRect(Brush.verticalGradient(listOf(th.bgTop, th.bgBottom)), cornerRadius = r)
        val p = Path().apply { moveTo(0f, size.height * 0.72f); quadraticTo(size.width * 0.3f, size.height * 0.52f, size.width * 0.6f, size.height * 0.7f); quadraticTo(size.width * 0.85f, size.height * 0.84f, size.width, size.height * 0.66f); lineTo(size.width, size.height); lineTo(0f, size.height); close() }
        drawPath(p, th.hillNear)
        drawRoundRect(th.primaryDark, Offset(size.width * 0.2f, size.height * 0.34f), Size(size.width * 0.6f, size.height * 0.24f), CornerRadius(14f))
        drawRoundRect(th.primary, Offset(size.width * 0.2f, size.height * 0.3f), Size(size.width * 0.6f, size.height * 0.22f), CornerRadius(14f))
        drawCircle(th.accent, size.height * 0.1f, Offset(size.width * 0.15f, size.height * 0.15f))
        drawRoundRect(th.panel, Offset(size.width * 0.58f, size.height * 0.07f), Size(size.width * 0.34f, size.height * 0.15f), CornerRadius(10f))
        if (locked) drawRoundRect(Color(0xB0202030), cornerRadius = r)
        drawRoundRect(th.panelBorder, cornerRadius = r, style = Stroke(2.dp.toPx()))
    }
}

@Composable
fun ThemesCollection() {
    val specs = com.ngstudio.lanternleap.ui.theme.ThemeBook.specs
    LazyRow(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(10.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 4.dp, horizontal = 2.dp)) {
        item(key = "header") {
            ItemCard(170) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center, modifier = Modifier.fillMaxSize()) {
                    Icon(R.drawable.ic_palette, 64.dp)
                    GameText("${Save.themesOwned()} / ${specs.size}", 22.sp, ui.text, stroke = Color.Transparent, strokeWidth = 0f)
                    BodyText("Themes are hidden in levels. Clear new levels to find them, and every 10th level always drops one!", 12.sp, ui.textDim, align = TextAlign.Center)
                }
            }
        }
        items(specs, key = { it.id }) { t ->
            val own = Save.ownsTheme(t.id); val eq = Save.theme == t.id
            ItemCard(170, eq) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxSize()) {
                    Box(contentAlignment = Alignment.Center) {
                        ThemeSwatch(t.id, Modifier.fillMaxWidth().height(110.dp), locked = !own)
                        if (!own) Icon(R.drawable.ic_lock, 40.dp)
                    }
                    Spacer(Modifier.height(6.dp))
                    GameText(if (own) t.name else "???", 16.sp, ui.text, stroke = Color.Transparent, strokeWidth = 0f, maxLines = 1)
                    Spacer(Modifier.weight(1f))
                    when {
                        eq -> GameText("Active", 16.sp, ui.primary, stroke = Color.Transparent, strokeWidth = 0f)
                        own -> GameButton("Apply", { Save.equipTheme(t.id); Toast.show("${t.name} applied!", R.drawable.ic_palette) }, Modifier.fillMaxWidth(), height = 40.dp, textSize = 16.sp)
                        else -> BodyText("Find it in levels", 12.sp, ui.textDim, align = TextAlign.Center)
                    }
                }
            }
        }
    }
}

@Suppress("unused") private fun Color.l() = lighter().darker()

// ------------------------------------------------------------------ Blasters (docs/ROUND4_VISUALS_WEAPONS_POLISH.md §C)
private fun weaponPreview(id: String): Int = when (id) {
    "twin" -> R.drawable.weapon_twin; "scatter" -> R.drawable.weapon_scatter; "rapid" -> R.drawable.weapon_rapid
    "bubble" -> R.drawable.weapon_bubble; "frost" -> R.drawable.weapon_frost; "disc" -> R.drawable.weapon_disc
    "seeker" -> R.drawable.weapon_seeker; "thunder" -> R.drawable.weapon_thunder; "nova" -> R.drawable.weapon_nova
    else -> R.drawable.weapon_pop
}

private fun notEnough(cur: Currency) {
    AudioBus.play("DENIED"); Toast.show(if (cur == Currency.COINS) "Not enough coins" else "Not enough gems", if (cur == Currency.COINS) R.drawable.ic_coin else R.drawable.ic_gem)
}

@Composable
fun ZapperShelf() {
    LazyRow(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(10.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 2.dp, horizontal = 2.dp)) {
        item(key = "how") {
            ItemCard(168) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center, modifier = Modifier.fillMaxSize()) {
                    GameText("Blasters", 18.sp, ui.text, stroke = Color.Transparent, strokeWidth = 0f)
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp).drawBehind { drawRoundRect(Color(0xFF6A4AD8), cornerRadius = CornerRadius(12.dp.toPx())) }.padding(horizontal = 10.dp, vertical = 4.dp)) {
                        Icon(R.drawable.ic_bolt, 24.dp); Spacer(Modifier.width(4.dp)); GameText("${Save.cores}", 20.sp, Color.White)
                    }
                    BodyText("Power Cores", 12.sp, ui.text, align = TextAlign.Center, bold = true)
                    BodyText("Boss stages give 2, every 10th stage gives 1. Cores power blasters up to Lv5.", 11.sp, ui.textDim, align = TextAlign.Center)
                    Spacer(Modifier.height(4.dp))
                    BodyText("New blasters unlock as you reach bigger stages.", 11.sp, ui.primary, align = TextAlign.Center)
                }
            }
        }
        items(Weapons.all, key = { it.id }) { d -> WeaponCard(d) }
    }
}

@Composable
private fun WeaponCard(d: WeaponDef) {
    val unlocked = Save.weaponUnlocked(d)
    val own = Save.ownsWeapon(d.id); val eq = Save.weapon == d.id; val lvl = Save.weaponLevel(d.id)
    val tint = Color(d.color)
    // pale blasters get a deeper bar colour so the pips read on the cream card
    val bar = if (tint.luminance() > 0.7f) androidx.compose.ui.graphics.lerp(tint, Color(0xFF2F5F8F), 0.5f) else tint
    val cost = if (own) Save.weaponUpgradeCost(d) else null
    // landscape phones have ~190 dp of shelf height: picture left, stats right, buttons along the bottom
    ItemCard(300, eq) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.weight(1f).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.width(100.dp), contentAlignment = Alignment.Center) {
                    Icon(weaponPreview(d.id), 92.dp, (if (eq) Modifier.bob(4.dp, 1000) else Modifier).alpha(if (unlocked) 1f else 0.28f))
                    if (!unlocked) Icon(R.drawable.ic_lock, 34.dp)
                    if (own) GameText("Lv $lvl", 12.sp, Color.White, modifier = Modifier.align(Alignment.TopEnd).drawBehind { drawRoundRect(bar, cornerRadius = CornerRadius(8.dp.toPx())) }.padding(horizontal = 5.dp, vertical = 1.dp))
                }
                Spacer(Modifier.width(6.dp))
                Column(Modifier.weight(1f)) {
                    GameText(d.name, 15.sp, ui.text, stroke = Color.Transparent, strokeWidth = 0f, maxLines = 1)
                    BodyText(d.verb, 11.sp, ui.textDim)
                    Spacer(Modifier.height(3.dp))
                    val pl = if (own) lvl else 1
                    StatPips("Power", Weapons.powerBar(d, pl), if (own && (lvl == 3 || lvl == 4)) 1 else 0, bar, max = 7)
                    StatPips("Speed", Weapons.speedBarAt(d, pl), if (own && lvl == 1) 1 else 0, bar, max = 6)
                    StatPips("Range", d.range, 0, bar)
                    StatPips("Glow use", d.glow, 0, Color(0xFF8CC63A), max = 3)
                    if (own && lvl < Weapons.MAX_LEVEL) BodyText(when (lvl) { 1 -> "Next: faster"; 2 -> "Next: ${d.lv3}"; else -> "Next: more power" }, 10.sp, ui.primary)
                }
            }
            Spacer(Modifier.height(4.dp))
            when {
                !unlocked -> Box(Modifier.fillMaxWidth().height(40.dp).drawBehind { drawRoundRect(Color(0x22000000), cornerRadius = CornerRadius(12.dp.toPx())) }, contentAlignment = Alignment.Center) {
                    GameText("Unlocks at Stage ${d.unlock}", 14.sp, ui.textDim, stroke = Color.Transparent, strokeWidth = 0f)
                }
                !own -> PriceButton(d.currency, d.price) {
                    if (Save.buyWeapon(d)) { AudioBus.play("PURCHASE"); Toast.show("${d.name} equipped!", R.drawable.ic_bolt) } else notEnough(d.currency)
                }
                else -> Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (eq) Box(Modifier.weight(1f).height(40.dp), contentAlignment = Alignment.Center) { GameText("Equipped", 14.sp, ui.primary, stroke = Color.Transparent, strokeWidth = 0f) }
                    else GameButton("Equip", { Save.equipWeapon(d.id); AudioBus.play("UNLOCK"); Toast.show("${d.name} ready!", R.drawable.ic_bolt) }, Modifier.weight(1f), height = 40.dp, textSize = 15.sp)
                    when {
                        cost == null -> Box(Modifier.weight(1f).height(40.dp), contentAlignment = Alignment.Center) { GameText("MAX LEVEL", 13.sp, ui.accent, stroke = Color.Transparent, strokeWidth = 0f) }
                        cost.first -> GameButton("Lv ${lvl + 1}  ${cost.second}", {
                            if (Save.upgradeWeapon(d)) { AudioBus.play("PURCHASE"); Toast.show("${d.name} is now Lv ${lvl + 1}!", R.drawable.ic_bolt) }
                            else { AudioBus.play("DENIED"); Toast.show("Need ${cost.second} Power Core" + (if (cost.second > 1) "s" else "") + ": clear boss and 10th stages", R.drawable.ic_bolt) }
                        }, Modifier.weight(1.3f), icon = R.drawable.ic_bolt, height = 40.dp, textSize = 14.sp, iconSize = 18.dp, color = Color(0xFF7A5AF0), dark = Color(0xFF4A32A8))
                        else -> GameButton("Lv ${lvl + 1}  %,d".format(cost.second), {
                            if (Save.upgradeWeapon(d)) { AudioBus.play("PURCHASE"); Toast.show("${d.name} is now Lv ${lvl + 1}!", R.drawable.ic_rocket) } else notEnough(d.currency)
                        }, Modifier.weight(1.3f), icon = if (d.currency == Currency.COINS) R.drawable.ic_coin else R.drawable.ic_gem, height = 40.dp, textSize = 14.sp, iconSize = 18.dp, color = ui.accent, dark = ui.accentDark)
                    }
                }
            }
        }
    }
}

/** One stat line: label + 5 pips (ghost pips preview the next upgrade). Numbers are not needed: pips read in greyscale. */
@Composable
private fun StatPips(label: String, value: Int, ghost: Int, tint: Color, max: Int = 5) {
    Row(Modifier.fillMaxWidth().padding(vertical = 1.dp), verticalAlignment = Alignment.CenterVertically) {
        BodyText(label, 10.sp, ui.textDim, modifier = Modifier.width(52.dp))
        val empty = if (ui.dark) Color(0x30FFFFFF) else Color(0x30000000)
        Canvas(Modifier.weight(1f).height(8.dp)) {
            val gap = 3.dp.toPx(); val pw = (size.width - gap * (max - 1)) / max
            for (i in 0 until max) {
                val c = when { i < value -> tint; i < value + ghost -> Color(0xFF5BD14A).copy(alpha = 0.6f); else -> empty }
                drawRoundRect(c, Offset(i * (pw + gap), 0f), Size(pw, size.height), CornerRadius(4.dp.toPx()))
            }
        }
    }
}
